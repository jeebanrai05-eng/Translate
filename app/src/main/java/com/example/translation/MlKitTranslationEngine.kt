package com.example.translation

import com.example.data.LanguageCatalog
import com.example.models.ModelDownloadState
import com.example.models.SupportedLanguage
import com.example.models.TranslationOutput
import com.example.utils.NetworkMonitor
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.languageid.LanguageIdentificationOptions
import com.google.mlkit.nl.languageid.LanguageIdentifier
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface EngineTranslationResult {
    data class Success(val output: TranslationOutput) : EngineTranslationResult
    data class ModelMissing(
        val missingLanguageCodes: List<String>,
        val isOnline: Boolean
    ) : EngineTranslationResult
    data class Failure(val message: String) : EngineTranslationResult
}

class MlKitTranslationEngine(
    private val networkMonitor: NetworkMonitor
) {
    private val remoteModelManager: RemoteModelManager by lazy { RemoteModelManager.getInstance() }
    private val translatorMutex = Mutex()
    private val cachedTranslators = LinkedHashMap<String, Translator>(4, 0.75f, true)

    @Volatile
    private var languageIdentifierInstance: LanguageIdentifier? = null
    private val languageIdMutex = Mutex()

    private val _downloadedLanguages = MutableStateFlow<Set<String>>(emptySet())
    val downloadedLanguages: StateFlow<Set<String>> = _downloadedLanguages.asStateFlow()

    private val _modelStates = MutableStateFlow<Map<String, ModelDownloadState>>(emptyMap())
    val modelStates: StateFlow<Map<String, ModelDownloadState>> = _modelStates.asStateFlow()

    private suspend fun getLanguageIdentifier(): LanguageIdentifier {
        languageIdentifierInstance?.let { return it }
        return languageIdMutex.withLock {
            languageIdentifierInstance ?: LanguageIdentification.getClient(
                LanguageIdentificationOptions.Builder()
                    .setConfidenceThreshold(0.35f)
                    .build()
            ).also { languageIdentifierInstance = it }
        }
    }

    private suspend fun getOrCreateTranslator(
        sourceMlCode: String,
        targetMlCode: String
    ): Translator {
        val key = "$sourceMlCode->$targetMlCode"
        return translatorMutex.withLock {
            cachedTranslators[key] ?: run {
                if (cachedTranslators.size >= 3) {
                    val eldestKey = cachedTranslators.entries.firstOrNull()?.key
                    if (eldestKey != null) {
                        runCatching { cachedTranslators.remove(eldestKey)?.close() }
                    }
                }
                val options = TranslatorOptions.Builder()
                    .setSourceLanguage(sourceMlCode)
                    .setTargetLanguage(targetMlCode)
                    .build()
                Translation.getClient(options).also { cachedTranslators[key] = it }
            }
        }
    }

    suspend fun refreshDownloadedModels(): Set<String> = withContext(Dispatchers.IO) {
        val downloaded = runCatching {
            remoteModelManager.getDownloadedModels(TranslateRemoteModel::class.java)
                .await()
                .mapNotNull { TranslateLanguage.fromLanguageTag(it.language) }
                .toSet()
        }.getOrElse { emptySet() }

        _downloadedLanguages.value = downloaded
        _modelStates.update { current ->
            val next = current.toMutableMap()
            LanguageCatalog.supportedLanguages.forEach { lang ->
                val existing = next[lang.code]
                if (existing !is ModelDownloadState.Downloading) {
                    next[lang.code] = if (lang.code in downloaded) {
                        ModelDownloadState.Downloaded
                    } else {
                        ModelDownloadState.NotDownloaded
                    }
                }
            }
            next
        }
        downloaded
    }

    suspend fun downloadModel(languageCode: String): Result<Unit> = withContext(Dispatchers.IO) {
        val mlCode = TranslateLanguage.fromLanguageTag(languageCode)
            ?: return@withContext Result.failure(
                IllegalArgumentException("Language '$languageCode' is not supported by ML Kit.")
            )

        val currentDownloaded = refreshDownloadedModels()
        if (mlCode in currentDownloaded) {
            return@withContext Result.success(Unit)
        }

        if (!networkMonitor.isOnline()) {
            val name = LanguageCatalog.displayName(mlCode)
            val err = "Internet connection required to download the $name offline model."
            _modelStates.update { it + (mlCode to ModelDownloadState.Failed(err)) }
            return@withContext Result.failure(IllegalStateException(err))
        }

        _modelStates.update { it + (mlCode to ModelDownloadState.Downloading) }
        return@withContext runCatching {
            val model = TranslateRemoteModel.Builder(mlCode).build()
            val conditions = DownloadConditions.Builder().build()
            remoteModelManager.download(model, conditions).await()
            refreshDownloadedModels()
            Unit
        }.onFailure { throwable ->
            val msg = throwable.localizedMessage ?: "Failed to download language model."
            _modelStates.update { it + (mlCode to ModelDownloadState.Failed(msg)) }
        }
    }

    suspend fun deleteModel(languageCode: String): Result<Unit> = withContext(Dispatchers.IO) {
        val mlCode = TranslateLanguage.fromLanguageTag(languageCode)
            ?: return@withContext Result.failure(IllegalArgumentException("Unsupported language code."))

        // Close any cached translators referencing the deleted model
        translatorMutex.withLock {
            val toRemove = cachedTranslators.keys.filter { key ->
                val parts = key.split("->")
                parts.size == 2 && (parts[0] == mlCode || parts[1] == mlCode)
            }
            toRemove.forEach { key ->
                runCatching { cachedTranslators.remove(key)?.close() }
            }
        }

        return@withContext runCatching {
            val model = TranslateRemoteModel.Builder(mlCode).build()
            remoteModelManager.deleteDownloadedModel(model).await()
            refreshDownloadedModels()
            Unit
        }
    }

    suspend fun identifyLanguage(text: String): String? = withContext(Dispatchers.IO) {
        if (text.isBlank()) return@withContext null
        val identifier = getLanguageIdentifier()
        val tag = runCatching { identifier.identifyLanguage(text).await() }.getOrNull()
        if (tag.isNullOrBlank() || tag == "und") return@withContext null
        TranslateLanguage.fromLanguageTag(tag)
    }

    suspend fun translate(
        text: String,
        sourceLanguageCode: String,
        targetLanguageCode: String,
        autoDownloadIfOnline: Boolean = true,
        onStatusUpdate: ((String) -> Unit)? = null
    ): EngineTranslationResult = withContext(Dispatchers.IO) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            return@withContext EngineTranslationResult.Failure("Please enter text to translate.")
        }

        val targetMlCode = TranslateLanguage.fromLanguageTag(targetLanguageCode)
            ?: return@withContext EngineTranslationResult.Failure(
                "Target language '$targetLanguageCode' is not supported by ML Kit."
            )

        var detectedAuto = false
        val sourceMlCode = if (sourceLanguageCode == SupportedLanguage.AUTO_DETECT_CODE) {
            onStatusUpdate?.invoke("Detecting source language...")
            val identified = identifyLanguage(cleanText)
            if (identified == null) {
                return@withContext EngineTranslationResult.Failure(
                    "Could not detect a supported language. Please select the source language manually."
                )
            }
            detectedAuto = true
            identified
        } else {
            TranslateLanguage.fromLanguageTag(sourceLanguageCode)
                ?: return@withContext EngineTranslationResult.Failure(
                    "Source language '$sourceLanguageCode' is not supported by ML Kit."
                )
        }

        if (sourceMlCode == targetMlCode) {
            val langName = LanguageCatalog.displayName(sourceMlCode)
            return@withContext EngineTranslationResult.Failure(
                "Detected/source language and target language are both $langName. Choose a different target language."
            )
        }

        val downloaded = refreshDownloadedModels()
        val missing = buildList {
            if (sourceMlCode !in downloaded) add(sourceMlCode)
            if (targetMlCode !in downloaded) add(targetMlCode)
        }.distinct()

        if (missing.isNotEmpty()) {
            val online = networkMonitor.isOnline()
            if (!autoDownloadIfOnline || !online) {
                return@withContext EngineTranslationResult.ModelMissing(
                    missingLanguageCodes = missing,
                    isOnline = online
                )
            }

            for (code in missing) {
                val langName = LanguageCatalog.displayName(code)
                onStatusUpdate?.invoke("Downloading $langName offline model...")
                val dlResult = downloadModel(code)
                if (dlResult.isFailure) {
                    return@withContext EngineTranslationResult.Failure(
                        dlResult.exceptionOrNull()?.localizedMessage
                            ?: "Unable to download $langName model."
                    )
                }
            }
        }

        onStatusUpdate?.invoke("Translating...")
        return@withContext try {
            val translator = getOrCreateTranslator(sourceMlCode, targetMlCode)
            translator.downloadModelIfNeeded(DownloadConditions.Builder().build()).await()
            val translated = translator.translate(cleanText).await()
            if (translated.isBlank()) {
                EngineTranslationResult.Failure("Translation engine returned an empty result.")
            } else {
                EngineTranslationResult.Success(
                    TranslationOutput(
                        sourceText = cleanText,
                        translatedText = translated,
                        sourceLanguageCode = sourceMlCode,
                        sourceLanguageName = LanguageCatalog.displayName(sourceMlCode),
                        targetLanguageCode = targetMlCode,
                        targetLanguageName = LanguageCatalog.displayName(targetMlCode),
                        detectedSourceLanguage = detectedAuto,
                        translatedOffline = !networkMonitor.isOnline()
                    )
                )
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            EngineTranslationResult.Failure(
                t.localizedMessage ?: "Translation failed. Please verify language models and try again."
            )
        }
    }

    fun close() {
        runCatching { languageIdentifierInstance?.close() }
        languageIdentifierInstance = null
        cachedTranslators.values.forEach { translator ->
            runCatching { translator.close() }
        }
        cachedTranslators.clear()
    }
}
