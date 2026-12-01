package com.example.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.camera.OcrProcessor
import com.example.data.LanguageCatalog
import com.example.models.OcrBlock
import com.example.models.OcrScript
import com.example.models.SupportedLanguage
import com.example.models.TranslationMode
import com.example.models.TranslationUiState
import com.example.repository.PreferencesRepository
import com.example.repository.TranslationRepository
import com.example.speech.TtsManager
import com.example.translation.EngineTranslationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class CameraOcrViewModel(
    private val ocrProcessor: OcrProcessor,
    private val translationRepository: TranslationRepository,
    private val preferencesRepository: PreferencesRepository,
    private val ttsManager: TtsManager
) : ViewModel() {

    private val _selectedImageUri = MutableStateFlow<Uri?>(null)
    val selectedImageUri: StateFlow<Uri?> = _selectedImageUri.asStateFlow()

    private val _sourceLangCode = MutableStateFlow(SupportedLanguage.AUTO_DETECT_CODE)
    val sourceLangCode: StateFlow<String> = _sourceLangCode.asStateFlow()

    private val _targetLangCode = MutableStateFlow("es")
    val targetLangCode: StateFlow<String> = _targetLangCode.asStateFlow()

    private val _selectedScript = MutableStateFlow(OcrScript.LATIN)
    val selectedScript: StateFlow<OcrScript> = _selectedScript.asStateFlow()

    private val _isExtracting = MutableStateFlow(false)
    val isExtracting: StateFlow<Boolean> = _isExtracting.asStateFlow()

    private val _ocrBlocks = MutableStateFlow<List<OcrBlock>>(emptyList())
    val ocrBlocks: StateFlow<List<OcrBlock>> = _ocrBlocks.asStateFlow()

    private val _editableExtractedText = MutableStateFlow("")
    val editableExtractedText: StateFlow<String> = _editableExtractedText.asStateFlow()

    private val _ocrError = MutableStateFlow<String?>(null)
    val ocrError: StateFlow<String?> = _ocrError.asStateFlow()

    private val _translationState = MutableStateFlow<TranslationUiState>(TranslationUiState.Idle)
    val translationState: StateFlow<TranslationUiState> = _translationState.asStateFlow()

    private val _savedRecordId = MutableStateFlow<Long?>(null)
    val savedRecordId: StateFlow<Long?> = _savedRecordId.asStateFlow()

    private val _isFavorite = MutableStateFlow(false)
    val isFavorite: StateFlow<Boolean> = _isFavorite.asStateFlow()

    private var currentMode: TranslationMode = TranslationMode.CAMERA

    val isSpeaking: StateFlow<Boolean> = ttsManager.isSpeaking

    init {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferences.first()
            _sourceLangCode.value = prefs.defaultSourceLang
            _targetLangCode.value = prefs.defaultTargetLang
            val lang = LanguageCatalog.findByCode(prefs.defaultSourceLang)
            if (lang != null && lang.code != SupportedLanguage.AUTO_DETECT_CODE) {
                _selectedScript.value = lang.ocrScript
            }
        }
    }

    fun selectSourceLanguage(code: String) {
        _sourceLangCode.value = code
        val lang = LanguageCatalog.findByCode(code)
        if (lang != null && code != SupportedLanguage.AUTO_DETECT_CODE) {
            _selectedScript.value = lang.ocrScript
        }
        val uri = _selectedImageUri.value
        if (uri != null) {
            extractFromImage(uri, currentMode)
        }
    }

    fun selectTargetLanguage(code: String) {
        if (code == SupportedLanguage.AUTO_DETECT_CODE) return
        _targetLangCode.value = code
        if (_editableExtractedText.value.isNotBlank()) {
            translateExtractedText()
        }
    }

    fun selectScript(script: OcrScript) {
        _selectedScript.value = script
        val uri = _selectedImageUri.value
        if (uri != null) {
            extractFromImage(uri, currentMode)
        }
    }

    fun extractFromImage(uri: Uri, mode: TranslationMode) {
        currentMode = mode
        _selectedImageUri.value = uri
        _ocrError.value = null
        _savedRecordId.value = null
        _isFavorite.value = false
        _translationState.value = TranslationUiState.Idle

        viewModelScope.launch {
            _isExtracting.value = true
            val result = ocrProcessor.extractTextBlocks(uri, _selectedScript.value)
            _isExtracting.value = false

            result.onSuccess { blocks ->
                _ocrBlocks.value = blocks
                val combined = blocks.joinToString("\n") { it.text }
                _editableExtractedText.value = combined
                if (combined.isBlank()) {
                    _ocrError.value = "No readable text detected in this image. Try switching the OCR script or retaking the photo."
                } else {
                    translateExtractedText(autoSave = false)
                }
            }.onFailure { throwable ->
                _ocrError.value = throwable.localizedMessage ?: "Failed to extract text from image."
            }
        }
    }

    fun toggleBlockSelection(index: Int) {
        val updated = _ocrBlocks.value.mapIndexed { i, block ->
            if (i == index) block.copy(isSelected = !block.isSelected) else block
        }
        _ocrBlocks.value = updated
        _editableExtractedText.value = updated.filter { it.isSelected }.joinToString("\n") { it.text }
    }

    fun selectAllBlocks(selectAll: Boolean) {
        val updated = _ocrBlocks.value.map { it.copy(isSelected = selectAll) }
        _ocrBlocks.value = updated
        _editableExtractedText.value = if (selectAll) updated.joinToString("\n") { it.text } else ""
    }

    fun onExtractedTextEdited(newText: String) {
        _editableExtractedText.value = newText
        _savedRecordId.value = null
        _isFavorite.value = false
    }

    fun translateExtractedText(autoSave: Boolean = true) {
        val text = _editableExtractedText.value.trim()
        if (text.isEmpty()) {
            _translationState.value = TranslationUiState.Error("Select or enter extracted text to translate.")
            return
        }

        viewModelScope.launch {
            _translationState.value = TranslationUiState.Loading("Translating extracted text...")
            val (result, insertedId) = translationRepository.translate(
                text = text,
                sourceLanguageCode = _sourceLangCode.value,
                targetLanguageCode = _targetLangCode.value,
                mode = currentMode,
                saveToHistory = autoSave,
                autoDownloadIfOnline = true,
                onStatusUpdate = { _translationState.value = TranslationUiState.Loading(it) }
            )

            when (result) {
                is EngineTranslationResult.Success -> {
                    if (insertedId != null) {
                        _savedRecordId.value = insertedId
                    }
                    _translationState.value = TranslationUiState.Success(result.output)
                }
                is EngineTranslationResult.ModelMissing -> {
                    _translationState.value = TranslationUiState.ModelDownloadRequired(
                        missingLanguageCodes = result.missingLanguageCodes,
                        missingLanguageNames = result.missingLanguageCodes.map {
                            LanguageCatalog.displayName(it)
                        },
                        isOnline = result.isOnline
                    )
                }
                is EngineTranslationResult.Failure -> {
                    _translationState.value = TranslationUiState.Error(result.message)
                }
            }
        }
    }

    fun downloadMissingAndTranslate(missingCodes: List<String>) {
        viewModelScope.launch {
            for (code in missingCodes) {
                val name = LanguageCatalog.displayName(code)
                _translationState.value = TranslationUiState.Loading("Downloading $name offline model...")
                val dl = translationRepository.downloadModel(code)
                if (dl.isFailure) {
                    _translationState.value = TranslationUiState.Error(
                        dl.exceptionOrNull()?.localizedMessage ?: "Failed to download $name model."
                    )
                    return@launch
                }
            }
            translateExtractedText(autoSave = true)
        }
    }

    fun saveResult(asFavorite: Boolean = false) {
        val output = (_translationState.value as? TranslationUiState.Success)?.output ?: return
        viewModelScope.launch {
            val existing = _savedRecordId.value
            if (existing != null) {
                if (asFavorite) {
                    val nextFav = !_isFavorite.value
                    translationRepository.toggleFavorite(existing, nextFav)
                    _isFavorite.value = nextFav
                }
            } else {
                val newId = translationRepository.saveTranslation(
                    output = output,
                    mode = currentMode,
                    isFavorite = asFavorite
                )
                _savedRecordId.value = newId
                _isFavorite.value = asFavorite
            }
        }
    }

    fun speakTranslatedText() {
        val output = (_translationState.value as? TranslationUiState.Success)?.output ?: return
        val localeTag = LanguageCatalog.findByCode(output.targetLanguageCode)?.speechLocaleTag
            ?: output.targetLanguageCode
        if (ttsManager.isSpeaking.value) {
            ttsManager.stop()
        } else {
            ttsManager.speak(output.translatedText, localeTag)
        }
    }

    fun clearSelection() {
        _selectedImageUri.value = null
        _ocrBlocks.value = emptyList()
        _editableExtractedText.value = ""
        _ocrError.value = null
        _savedRecordId.value = null
        _isFavorite.value = false
        _translationState.value = TranslationUiState.Idle
    }
}
