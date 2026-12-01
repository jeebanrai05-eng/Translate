package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.models.AppThemeMode
import com.example.models.ModelDownloadState
import com.example.models.TextSizeOption
import com.example.repository.AppPreferences
import com.example.repository.PreferencesRepository
import com.example.repository.SelfUpdateRepository
import com.example.repository.SelfUpdateState
import com.example.repository.TranslationRepository
import com.example.speech.TtsManager
import com.example.utils.NetworkMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val translationRepository: TranslationRepository,
    private val preferencesRepository: PreferencesRepository,
    private val selfUpdateRepository: SelfUpdateRepository,
    private val ttsManager: TtsManager,
    networkMonitor: NetworkMonitor
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    val downloadedLanguages: StateFlow<Set<String>> = translationRepository.downloadedLanguages
    val modelStates: StateFlow<Map<String, ModelDownloadState>> = translationRepository.modelStates

    val isOnline: StateFlow<Boolean> = networkMonitor.observeOnlineState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), networkMonitor.isOnline())

    val historyCount: StateFlow<Int> = translationRepository.observeAllHistory()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _selfUpdateState = MutableStateFlow<SelfUpdateState>(SelfUpdateState.Idle)
    val selfUpdateState: StateFlow<SelfUpdateState> = _selfUpdateState.asStateFlow()

    init {
        refreshModels()
    }

    fun refreshModels() {
        viewModelScope.launch {
            translationRepository.refreshDownloadedModels()
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { preferencesRepository.updateThemeMode(mode) }
    }

    fun setDefaultSourceLanguage(code: String) {
        viewModelScope.launch { preferencesRepository.updateDefaultSourceLanguage(code) }
    }

    fun setDefaultTargetLanguage(code: String) {
        viewModelScope.launch { preferencesRepository.updateDefaultTargetLanguage(code) }
    }

    fun setSpeechSpeed(speed: Float) {
        ttsManager.setSpeechSpeed(speed)
        viewModelScope.launch { preferencesRepository.updateSpeechSpeed(speed) }
    }

    fun setTextSize(option: TextSizeOption) {
        viewModelScope.launch { preferencesRepository.updateTextSize(option) }
    }

    fun setAutoSpeak(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.updateAutoSpeak(enabled) }
    }

    fun checkForSelfUpdate(manifestUrl: String) {
        val cleanUrl = manifestUrl.trim()
        viewModelScope.launch {
            preferencesRepository.updateManifestUrl(cleanUrl)
            _selfUpdateState.value = SelfUpdateState.Checking
            _selfUpdateState.value = selfUpdateRepository.checkForUpdate(cleanUrl)
        }
    }

    fun resetSelfUpdateState() {
        _selfUpdateState.value = SelfUpdateState.Idle
    }

    fun downloadModel(code: String) {
        viewModelScope.launch {
            val result = translationRepository.downloadModel(code)
            if (result.isFailure) {
                _statusMessage.value = result.exceptionOrNull()?.localizedMessage
                    ?: "Failed to download model."
            }
        }
    }

    fun deleteModel(code: String) {
        viewModelScope.launch {
            val result = translationRepository.deleteModel(code)
            if (result.isSuccess) {
                _statusMessage.value = "Offline model removed."
            } else {
                _statusMessage.value = result.exceptionOrNull()?.localizedMessage
                    ?: "Failed to delete model."
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            translationRepository.clearAllHistory()
            _statusMessage.value = "Translation history cleared."
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }
}
