package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.models.DictionaryUiState
import com.example.repository.DictionaryRepository
import com.example.repository.TranslationRepository
import com.example.speech.TtsManager
import com.example.translation.EngineTranslationResult
import com.example.utils.NetworkMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DictionaryViewModel(
    private val dictionaryRepository: DictionaryRepository,
    private val translationRepository: TranslationRepository,
    private val ttsManager: TtsManager,
    networkMonitor: NetworkMonitor
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _uiState = MutableStateFlow<DictionaryUiState>(DictionaryUiState.Idle)
    val uiState: StateFlow<DictionaryUiState> = _uiState.asStateFlow()

    private val _quickTranslation = MutableStateFlow<String?>(null)
    val quickTranslation: StateFlow<String?> = _quickTranslation.asStateFlow()

    private val _quickTargetLangCode = MutableStateFlow("es")
    val quickTargetLangCode: StateFlow<String> = _quickTargetLangCode.asStateFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor.observeOnlineState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), networkMonitor.isOnline())

    val isSpeaking: StateFlow<Boolean> = ttsManager.isSpeaking

    fun onQueryChanged(value: String) {
        _query.value = value
        if (value.isBlank()) {
            _uiState.value = DictionaryUiState.Idle
            _quickTranslation.value = null
        }
    }

    fun selectQuickTargetLanguage(code: String) {
        _quickTargetLangCode.value = code
        if (_query.value.isNotBlank()) {
            translateHeadword(_query.value.trim())
        }
    }

    fun lookup(word: String = _query.value) {
        val clean = word.trim()
        if (clean.isEmpty()) {
            _uiState.value = DictionaryUiState.Idle
            return
        }
        _query.value = clean
        _quickTranslation.value = null

        viewModelScope.launch {
            _uiState.value = DictionaryUiState.Loading
            _uiState.value = dictionaryRepository.lookupWord(clean)
            translateHeadword(clean)
        }
    }

    private fun translateHeadword(word: String) {
        viewModelScope.launch {
            val (result, _) = translationRepository.translate(
                text = word,
                sourceLanguageCode = "en",
                targetLanguageCode = _quickTargetLangCode.value,
                mode = com.example.models.TranslationMode.TEXT,
                saveToHistory = false,
                autoDownloadIfOnline = false
            )
            _quickTranslation.value = when (result) {
                is EngineTranslationResult.Success -> result.output.translatedText
                else -> null
            }
        }
    }

    fun speakWord(text: String) {
        if (ttsManager.isSpeaking.value) {
            ttsManager.stop()
        } else {
            ttsManager.speak(text, "en-US")
        }
    }
}
