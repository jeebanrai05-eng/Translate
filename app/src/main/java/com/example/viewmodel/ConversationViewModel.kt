package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LanguageCatalog
import com.example.database.ConversationEntity
import com.example.models.SpeakerSide
import com.example.models.SupportedLanguage
import com.example.models.TranslationMode
import com.example.repository.ConversationRepository
import com.example.repository.PreferencesRepository
import com.example.repository.TranslationRepository
import com.example.speech.SpeechRecognitionManager
import com.example.speech.SpeechRecognitionState
import com.example.speech.TtsManager
import com.example.translation.EngineTranslationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ConversationViewModel(
    application: Application,
    private val translationRepository: TranslationRepository,
    private val conversationRepository: ConversationRepository,
    private val preferencesRepository: PreferencesRepository,
    private val ttsManager: TtsManager
) : ViewModel() {

    private val speechManager = SpeechRecognitionManager(application)

    private val _personALangCode = MutableStateFlow("en")
    val personALangCode: StateFlow<String> = _personALangCode.asStateFlow()

    private val _personBLangCode = MutableStateFlow("es")
    val personBLangCode: StateFlow<String> = _personBLangCode.asStateFlow()

    private val _activeSpeaker = MutableStateFlow<SpeakerSide?>(null)
    val activeSpeaker: StateFlow<SpeakerSide?> = _activeSpeaker.asStateFlow()

    private val _isTranslating = MutableStateFlow(false)
    val isTranslating: StateFlow<Boolean> = _isTranslating.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _autoSpeak = MutableStateFlow(true)
    val autoSpeak: StateFlow<Boolean> = _autoSpeak.asStateFlow()

    val messages: StateFlow<List<ConversationEntity>> = conversationRepository.messages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val speechState: StateFlow<SpeechRecognitionState> = speechManager.state
    val isSpeaking: StateFlow<Boolean> = ttsManager.isSpeaking
    val ttsError: StateFlow<String?> = ttsManager.errorMessage

    init {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferences.first()
            val langA = if (prefs.defaultSourceLang == SupportedLanguage.AUTO_DETECT_CODE) "en" else prefs.defaultSourceLang
            val langB = if (prefs.defaultTargetLang == langA) "es" else prefs.defaultTargetLang
            _personALangCode.value = langA
            _personBLangCode.value = langB
            _autoSpeak.value = prefs.autoSpeakTranslation
            ttsManager.setSpeechSpeed(prefs.speechSpeed)
        }
    }

    fun selectLanguage(side: SpeakerSide, code: String) {
        if (code == SupportedLanguage.AUTO_DETECT_CODE) return
        if (side == SpeakerSide.PERSON_A) {
            if (code == _personBLangCode.value) {
                _personBLangCode.value = _personALangCode.value
            }
            _personALangCode.value = code
        } else {
            if (code == _personALangCode.value) {
                _personALangCode.value = _personBLangCode.value
            }
            _personBLangCode.value = code
        }
    }

    fun startTurn(side: SpeakerSide) {
        ttsManager.stop()
        _errorMessage.value = null
        _activeSpeaker.value = side
        val sourceCode = if (side == SpeakerSide.PERSON_A) _personALangCode.value else _personBLangCode.value
        val targetCode = if (side == SpeakerSide.PERSON_A) _personBLangCode.value else _personALangCode.value
        val localeTag = LanguageCatalog.findByCode(sourceCode)?.speechLocaleTag ?: sourceCode

        speechManager.startListening(localeTag) { transcript ->
            processTurnInput(side, transcript, sourceCode, targetCode)
        }
    }

    fun stopListening() {
        speechManager.stopListening()
        _activeSpeaker.value = null
    }

    fun submitTypedTurn(side: SpeakerSide, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val sourceCode = if (side == SpeakerSide.PERSON_A) _personALangCode.value else _personBLangCode.value
        val targetCode = if (side == SpeakerSide.PERSON_A) _personBLangCode.value else _personALangCode.value
        processTurnInput(side, clean, sourceCode, targetCode)
    }

    private fun processTurnInput(
        side: SpeakerSide,
        text: String,
        sourceCode: String,
        targetCode: String
    ) {
        viewModelScope.launch {
            _isTranslating.value = true
            _errorMessage.value = null
            val (result, _) = translationRepository.translate(
                text = text,
                sourceLanguageCode = sourceCode,
                targetLanguageCode = targetCode,
                mode = TranslationMode.CONVERSATION,
                saveToHistory = true,
                autoDownloadIfOnline = true
            )
            _isTranslating.value = false
            _activeSpeaker.value = null

            when (result) {
                is EngineTranslationResult.Success -> {
                    conversationRepository.addMessage(
                        speakerSide = side,
                        sourceText = result.output.sourceText,
                        translatedText = result.output.translatedText,
                        sourceLanguageCode = result.output.sourceLanguageCode,
                        targetLanguageCode = result.output.targetLanguageCode
                    )
                    if (_autoSpeak.value) {
                        speakText(result.output.translatedText, result.output.targetLanguageCode)
                    }
                }
                is EngineTranslationResult.ModelMissing -> {
                    val missingNames = result.missingLanguageCodes.joinToString(", ") {
                        LanguageCatalog.displayName(it)
                    }
                    _errorMessage.value = if (result.isOnline) {
                        "Language model required for $missingNames. Try again once downloaded."
                    } else {
                        "Offline: please download $missingNames model(s) before translating."
                    }
                }
                is EngineTranslationResult.Failure -> {
                    _errorMessage.value = result.message
                }
            }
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

    fun setAutoSpeak(enabled: Boolean) {
        _autoSpeak.value = enabled
        viewModelScope.launch { preferencesRepository.updateAutoSpeak(enabled) }
    }

    fun clearConversation() {
        viewModelScope.launch {
            conversationRepository.clearConversation()
        }
    }

    fun clearError() {
        _errorMessage.value = null
        speechManager.clearError()
        ttsManager.clearError()
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.destroy()
    }
}
