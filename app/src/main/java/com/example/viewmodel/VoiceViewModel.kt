package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LanguageCatalog
import com.example.models.SupportedLanguage
import com.example.models.TranslationMode
import com.example.models.TranslationUiState
import com.example.models.TtsVoiceOption
import com.example.repository.PreferencesRepository
import com.example.repository.TranslationRepository
import com.example.speech.SpeechRecognitionManager
import com.example.speech.SpeechRecognitionState
import com.example.speech.TtsManager
import com.example.translation.EngineTranslationResult
import com.example.utils.NetworkMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VoiceViewModel(
    application: Application,
    private val translationRepository: TranslationRepository,
    private val preferencesRepository: PreferencesRepository,
    private val ttsManager: TtsManager,
    networkMonitor: NetworkMonitor
) : ViewModel() {

    private val speechManager = SpeechRecognitionManager(application)

    private val _sourceLangCode = MutableStateFlow("en")
    val sourceLangCode: StateFlow<String> = _sourceLangCode.asStateFlow()

    private val _targetLangCode = MutableStateFlow("es")
    val targetLangCode: StateFlow<String> = _targetLangCode.asStateFlow()

    private val _recognizedText = MutableStateFlow("")
    val recognizedText: StateFlow<String> = _recognizedText.asStateFlow()

    private val _translationState = MutableStateFlow<TranslationUiState>(TranslationUiState.Idle)
    val translationState: StateFlow<TranslationUiState> = _translationState.asStateFlow()

    private val _speechSpeed = MutableStateFlow(1.0f)
    val speechSpeed: StateFlow<Float> = _speechSpeed.asStateFlow()

    private val _autoSpeak = MutableStateFlow(true)
    val autoSpeak: StateFlow<Boolean> = _autoSpeak.asStateFlow()

    val speechState: StateFlow<SpeechRecognitionState> = speechManager.state
    val isSpeaking: StateFlow<Boolean> = ttsManager.isSpeaking
    val availableVoices: StateFlow<List<TtsVoiceOption>> = ttsManager.availableVoices
    val selectedVoiceName: StateFlow<String?> = ttsManager.selectedVoiceName
    val ttsError: StateFlow<String?> = ttsManager.errorMessage
    val isOnline: StateFlow<Boolean> = networkMonitor.observeOnlineState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), networkMonitor.isOnline())

    init {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferences.first()
            val resolvedSource = if (prefs.defaultSourceLang == SupportedLanguage.AUTO_DETECT_CODE) {
                "en"
            } else {
                prefs.defaultSourceLang
            }
            _sourceLangCode.value = resolvedSource
            _targetLangCode.value = if (prefs.defaultTargetLang == resolvedSource) "es" else prefs.defaultTargetLang
            _speechSpeed.value = prefs.speechSpeed
            _autoSpeak.value = prefs.autoSpeakTranslation
            ttsManager.setSpeechSpeed(prefs.speechSpeed)
            refreshVoicesForTarget()
        }
    }

    fun selectSourceLanguage(code: String) {
        if (code == SupportedLanguage.AUTO_DETECT_CODE) return
        if (code == _targetLangCode.value) {
            _targetLangCode.value = _sourceLangCode.value
        }
        _sourceLangCode.value = code
        refreshVoicesForTarget()
    }

    fun selectTargetLanguage(code: String) {
        if (code == SupportedLanguage.AUTO_DETECT_CODE) return
        if (code == _sourceLangCode.value) {
            _sourceLangCode.value = _targetLangCode.value
        }
        _targetLangCode.value = code
        refreshVoicesForTarget()
    }

    fun swapLanguages() {
        val oldSource = _sourceLangCode.value
        _sourceLangCode.value = _targetLangCode.value
        _targetLangCode.value = oldSource
        refreshVoicesForTarget()
        if (_recognizedText.value.isNotBlank()) {
            translateText(_recognizedText.value)
        }
    }

    fun startVoiceRecognition() {
        ttsManager.stop()
        val localeTag = LanguageCatalog.findByCode(_sourceLangCode.value)?.speechLocaleTag
            ?: _sourceLangCode.value
        speechManager.startListening(localeTag) { transcript ->
            _recognizedText.value = transcript
            translateText(transcript)
        }
    }

    fun stopVoiceRecognition() {
        speechManager.stopListening()
    }

    fun onManualTextChanged(text: String) {
        _recognizedText.value = text
        if (text.isBlank()) {
            _translationState.value = TranslationUiState.Idle
        }
    }

    fun translateText(text: String = _recognizedText.value) {
        if (text.isBlank()) {
            _translationState.value = TranslationUiState.Error("Speak or enter text to translate.")
            return
        }
        viewModelScope.launch {
            _translationState.value = TranslationUiState.Loading("Translating speech...")
            val (result, _) = translationRepository.translate(
                text = text,
                sourceLanguageCode = _sourceLangCode.value,
                targetLanguageCode = _targetLangCode.value,
                mode = TranslationMode.VOICE,
                saveToHistory = true,
                autoDownloadIfOnline = true,
                onStatusUpdate = { _translationState.value = TranslationUiState.Loading(it) }
            )

            when (result) {
                is EngineTranslationResult.Success -> {
                    _translationState.value = TranslationUiState.Success(result.output)
                    if (_autoSpeak.value) {
                        playTranslatedAudio()
                    }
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

    fun playTranslatedAudio() {
        val output = (_translationState.value as? TranslationUiState.Success)?.output ?: return
        val localeTag = LanguageCatalog.findByCode(output.targetLanguageCode)?.speechLocaleTag
            ?: output.targetLanguageCode
        ttsManager.refreshVoicesForLocale(localeTag)
        ttsManager.speak(output.translatedText, localeTag)
    }

    fun stopAudio() {
        ttsManager.stop()
    }

    fun setSpeechSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _speechSpeed.value = clamped
        ttsManager.setSpeechSpeed(clamped)
        viewModelScope.launch {
            preferencesRepository.updateSpeechSpeed(clamped)
        }
    }

    fun setAutoSpeak(enabled: Boolean) {
        _autoSpeak.value = enabled
        viewModelScope.launch {
            preferencesRepository.updateAutoSpeak(enabled)
        }
    }

    fun selectVoice(voiceName: String?) {
        ttsManager.selectVoice(voiceName)
    }

    fun refreshVoicesForTarget() {
        val localeTag = LanguageCatalog.findByCode(_targetLangCode.value)?.speechLocaleTag
            ?: _targetLangCode.value
        ttsManager.refreshVoicesForLocale(localeTag)
    }

    fun clearErrors() {
        speechManager.clearError()
        ttsManager.clearError()
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.destroy()
    }
}
