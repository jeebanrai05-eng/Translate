package com.example.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.models.TtsVoiceOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

class TtsManager(context: Context) {

    private var tts: TextToSpeech? = null
    private var selectedVoice: Voice? = null
    private var currentSpeechSpeed: Float = 1.0f

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<TtsVoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<TtsVoiceOption>> = _availableVoices.asStateFlow()

    private val _selectedVoiceName = MutableStateFlow<String?>(null)
    val selectedVoiceName: StateFlow<String?> = _selectedVoiceName.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                _isReady.value = true
                tts?.setSpeechRate(currentSpeechSpeed)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        _isSpeaking.value = false
                        _errorMessage.value = "Text-to-speech playback failed."
                    }
                })
                refreshVoicesForLocale(Locale.getDefault().toLanguageTag())
            } else {
                _isReady.value = false
                _errorMessage.value = "Text-to-speech engine initialization failed on this device."
            }
        }
    }

    fun setSpeechSpeed(speed: Float) {
        currentSpeechSpeed = speed.coerceIn(0.5f, 2.0f)
        tts?.setSpeechRate(currentSpeechSpeed)
    }

    fun refreshVoicesForLocale(localeTag: String) {
        val engine = tts ?: return
        if (!_isReady.value) return
        val targetLocale = Locale.forLanguageTag(localeTag)
        val voices = runCatching { engine.voices }.getOrNull().orEmpty()
        val matching = voices.filter { voice ->
            voice.locale.language.equals(targetLocale.language, ignoreCase = true)
        }.sortedBy { it.name }

        _availableVoices.value = matching.map { voice ->
            TtsVoiceOption(
                name = voice.name,
                localeDisplay = voice.locale.displayName,
                isNetworkRequired = voice.isNetworkConnectionRequired
            )
        }
        if (selectedVoice != null && !selectedVoice!!.locale.language.equals(targetLocale.language, true)) {
            selectedVoice = null
            _selectedVoiceName.value = null
        }
    }

    fun selectVoice(voiceName: String?) {
        val engine = tts ?: return
        if (voiceName == null) {
            selectedVoice = null
            _selectedVoiceName.value = null
            return
        }
        val match = runCatching { engine.voices }.getOrNull()?.firstOrNull { it.name == voiceName }
        if (match != null) {
            selectedVoice = match
            engine.voice = match
            _selectedVoiceName.value = match.name
        }
    }

    fun speak(text: String, localeTag: String) {
        val engine = tts
        if (engine == null || !_isReady.value) {
            _errorMessage.value = "Text-to-speech engine is not ready."
            return
        }
        if (text.isBlank()) return

        _errorMessage.value = null
        val targetLocale = Locale.forLanguageTag(localeTag)
        val availability = engine.isLanguageAvailable(targetLocale)
        if (availability == TextToSpeech.LANG_MISSING_DATA ||
            availability == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            _errorMessage.value =
                "Voice pack for ${targetLocale.displayLanguage.ifBlank { localeTag }} is not installed on this device."
            return
        }

        engine.language = targetLocale
        val activeSelected = selectedVoice
        if (activeSelected != null &&
            activeSelected.locale.language.equals(targetLocale.language, ignoreCase = true)
        ) {
            engine.voice = activeSelected
        }
        engine.setSpeechRate(currentSpeechSpeed)

        val utteranceId = UUID.randomUUID().toString()
        val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (result == TextToSpeech.ERROR) {
            _isSpeaking.value = false
            _errorMessage.value = "Could not play audio for this text."
        }
    }

    fun stop() {
        runCatching { tts?.stop() }
        _isSpeaking.value = false
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
