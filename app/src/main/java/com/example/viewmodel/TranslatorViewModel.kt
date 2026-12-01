package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LanguageCatalog
import com.example.database.TranslationEntity
import com.example.models.ModelDownloadState
import com.example.models.SupportedLanguage
import com.example.models.TranslationMode
import com.example.models.TranslationOutput
import com.example.models.TranslationUiState
import com.example.repository.PreferencesRepository
import com.example.repository.TranslationRepository
import com.example.speech.TtsManager
import com.example.translation.EngineTranslationResult
import com.example.utils.NetworkMonitor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TranslatorViewModel(
    private val translationRepository: TranslationRepository,
    private val preferencesRepository: PreferencesRepository,
    private val ttsManager: TtsManager,
    networkMonitor: NetworkMonitor
) : ViewModel() {

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private val _sourceLangCode = MutableStateFlow(SupportedLanguage.AUTO_DETECT_CODE)
    val sourceLangCode: StateFlow<String> = _sourceLangCode.asStateFlow()

    private val _targetLangCode = MutableStateFlow("es")
    val targetLangCode: StateFlow<String> = _targetLangCode.asStateFlow()

    private val _uiState = MutableStateFlow<TranslationUiState>(TranslationUiState.Idle)
    val uiState: StateFlow<TranslationUiState> = _uiState.asStateFlow()

    private val _currentHistoryId = MutableStateFlow<Long?>(null)
    val currentHistoryId: StateFlow<Long?> = _currentHistoryId.asStateFlow()

    private val _isCurrentFavorite = MutableStateFlow(false)
    val isCurrentFavorite: StateFlow<Boolean> = _isCurrentFavorite.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor.observeOnlineState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), networkMonitor.isOnline())

    val downloadedLanguages: StateFlow<Set<String>> = translationRepository.downloadedLanguages
    val modelStates: StateFlow<Map<String, ModelDownloadState>> = translationRepository.modelStates

    val recentHistory: StateFlow<List<TranslationEntity>> = translationRepository
        .observeRecentHistory(6)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isSpeaking: StateFlow<Boolean> = ttsManager.isSpeaking
    val ttsError: StateFlow<String?> = ttsManager.errorMessage

    private var instantTranslateJob: Job? = null
    private var translateJob: Job? = null

    init {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferences.first()
            _sourceLangCode.value = prefs.defaultSourceLang
            _targetLangCode.value = prefs.defaultTargetLang
            ttsManager.setSpeechSpeed(prefs.speechSpeed)
            translationRepository.refreshDownloadedModels()
        }
    }

    fun onInputTextChanged(text: String) {
        _inputText.value = text
        _currentHistoryId.value = null
        _isCurrentFavorite.value = false

        instantTranslateJob?.cancel()
        if (text.isBlank()) {
            _uiState.value = TranslationUiState.Idle
            return
        }

        // Instant translation (does not spam history until explicitly translated or saved)
        instantTranslateJob = viewModelScope.launch {
            delay(550)
            executeTranslation(text = text, saveToHistory = false, autoDownload = false)
        }
    }

    fun translateNow() {
        instantTranslateJob?.cancel()
        val currentText = _inputText.value
        if (currentText.isBlank()) {
            _uiState.value = TranslationUiState.Error("Enter text to translate.")
            return
        }
        translateJob?.cancel()
        translateJob = viewModelScope.launch {
            executeTranslation(text = currentText, saveToHistory = true, autoDownload = true)
        }
    }

    fun downloadMissingAndTranslate(missingCodes: List<String>) {
        translateJob?.cancel()
        translateJob = viewModelScope.launch {
            for (code in missingCodes) {
                val name = LanguageCatalog.displayName(code)
                _uiState.value = TranslationUiState.Loading("Downloading $name offline model...")
                val dl = translationRepository.downloadModel(code)
                if (dl.isFailure) {
                    _uiState.value = TranslationUiState.Error(
                        dl.exceptionOrNull()?.localizedMessage
                            ?: "Failed to download $name model."
                    )
                    return@launch
                }
            }
            executeTranslation(text = _inputText.value, saveToHistory = true, autoDownload = true)
        }
    }

    private suspend fun executeTranslation(
        text: String,
        saveToHistory: Boolean,
        autoDownload: Boolean
    ) {
        _uiState.value = TranslationUiState.Loading("Translating...")
        val (result, insertedId) = translationRepository.translate(
            text = text,
            sourceLanguageCode = _sourceLangCode.value,
            targetLanguageCode = _targetLangCode.value,
            mode = TranslationMode.TEXT,
            saveToHistory = saveToHistory,
            autoDownloadIfOnline = autoDownload,
            onStatusUpdate = { status ->
                _uiState.value = TranslationUiState.Loading(status)
            }
        )

        when (result) {
            is EngineTranslationResult.Success -> {
                _currentHistoryId.value = insertedId
                _uiState.value = TranslationUiState.Success(result.output)
            }
            is EngineTranslationResult.ModelMissing -> {
                _uiState.value = TranslationUiState.ModelDownloadRequired(
                    missingLanguageCodes = result.missingLanguageCodes,
                    missingLanguageNames = result.missingLanguageCodes.map {
                        LanguageCatalog.displayName(it)
                    },
                    isOnline = result.isOnline
                )
            }
            is EngineTranslationResult.Failure -> {
                _uiState.value = TranslationUiState.Error(result.message)
            }
        }
    }

    fun selectSourceLanguage(code: String) {
        if (code == _targetLangCode.value && code != SupportedLanguage.AUTO_DETECT_CODE) {
            // Swap if user picks same language as target
            val previousSource = if (_sourceLangCode.value == SupportedLanguage.AUTO_DETECT_CODE) {
                "en"
            } else {
                _sourceLangCode.value
            }
            _targetLangCode.value = previousSource
        }
        _sourceLangCode.value = code
        if (_inputText.value.isNotBlank()) {
            translateNow()
        }
    }

    fun selectTargetLanguage(code: String) {
        if (code == SupportedLanguage.AUTO_DETECT_CODE) return
        if (code == _sourceLangCode.value) {
            _sourceLangCode.value = _targetLangCode.value
        }
        _targetLangCode.value = code
        if (_inputText.value.isNotBlank()) {
            translateNow()
        }
    }

    fun swapLanguages() {
        val currentSuccess = (_uiState.value as? TranslationUiState.Success)?.output
        val resolvedSource = if (_sourceLangCode.value == SupportedLanguage.AUTO_DETECT_CODE) {
            currentSuccess?.sourceLanguageCode ?: if (_targetLangCode.value == "en") "es" else "en"
        } else {
            _sourceLangCode.value
        }
        val oldTarget = _targetLangCode.value
        if (resolvedSource == oldTarget) return

        _sourceLangCode.value = oldTarget
        _targetLangCode.value = resolvedSource

        if (currentSuccess != null) {
            _inputText.value = currentSuccess.translatedText
            translateNow()
        } else if (_inputText.value.isNotBlank()) {
            translateNow()
        }
    }

    fun clearInput() {
        instantTranslateJob?.cancel()
        translateJob?.cancel()
        _inputText.value = ""
        _currentHistoryId.value = null
        _isCurrentFavorite.value = false
        _uiState.value = TranslationUiState.Idle
    }

    fun loadFromHistory(entity: TranslationEntity) {
        instantTranslateJob?.cancel()
        _sourceLangCode.value = entity.sourceLanguageCode
        _targetLangCode.value = entity.targetLanguageCode
        _inputText.value = entity.sourceText
        _currentHistoryId.value = entity.id
        _isCurrentFavorite.value = entity.isFavorite
        _uiState.value = TranslationUiState.Success(
            TranslationOutput(
                sourceText = entity.sourceText,
                translatedText = entity.translatedText,
                sourceLanguageCode = entity.sourceLanguageCode,
                sourceLanguageName = entity.sourceLanguageName,
                targetLanguageCode = entity.targetLanguageCode,
                targetLanguageName = entity.targetLanguageName,
                detectedSourceLanguage = false,
                translatedOffline = entity.translatedOffline,
                timestamp = entity.timestamp
            )
        )
    }

    fun toggleFavoriteCurrent() {
        val output = (_uiState.value as? TranslationUiState.Success)?.output ?: return
        viewModelScope.launch {
            val nextFav = !_isCurrentFavorite.value
            val existingId = _currentHistoryId.value
            if (existingId != null) {
                translationRepository.toggleFavorite(existingId, nextFav)
                _isCurrentFavorite.value = nextFav
            } else {
                val newId = translationRepository.saveTranslation(
                    output = output,
                    mode = TranslationMode.TEXT,
                    isFavorite = nextFav
                )
                _currentHistoryId.value = newId
                _isCurrentFavorite.value = nextFav
            }
        }
    }

    fun speakTranslation() {
        val output = (_uiState.value as? TranslationUiState.Success)?.output ?: return
        val localeTag = LanguageCatalog.findByCode(output.targetLanguageCode)?.speechLocaleTag
            ?: output.targetLanguageCode
        if (ttsManager.isSpeaking.value) {
            ttsManager.stop()
        } else {
            ttsManager.speak(output.translatedText, localeTag)
        }
    }

    fun speakText(text: String, languageCode: String) {
        val localeTag = LanguageCatalog.findByCode(languageCode)?.speechLocaleTag ?: languageCode
        if (ttsManager.isSpeaking.value) {
            ttsManager.stop()
        } else {
            ttsManager.speak(text, localeTag)
        }
    }

    fun stopSpeaking() {
        ttsManager.stop()
    }

    fun clearTtsError() {
        ttsManager.clearError()
    }

    fun refreshModels() {
        viewModelScope.launch {
            translationRepository.refreshDownloadedModels()
        }
    }
}
