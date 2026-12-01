package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.AppContainer
import com.example.TranslatorApplication

class AppViewModelFactory(
    private val application: Application,
    private val container: AppContainer
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(TranslatorViewModel::class.java) -> {
                TranslatorViewModel(
                    translationRepository = container.translationRepository,
                    preferencesRepository = container.preferencesRepository,
                    ttsManager = container.ttsManager,
                    networkMonitor = container.networkMonitor
                ) as T
            }
            modelClass.isAssignableFrom(VoiceViewModel::class.java) -> {
                VoiceViewModel(
                    application = application,
                    translationRepository = container.translationRepository,
                    preferencesRepository = container.preferencesRepository,
                    ttsManager = container.ttsManager,
                    networkMonitor = container.networkMonitor
                ) as T
            }
            modelClass.isAssignableFrom(ConversationViewModel::class.java) -> {
                ConversationViewModel(
                    application = application,
                    translationRepository = container.translationRepository,
                    conversationRepository = container.conversationRepository,
                    preferencesRepository = container.preferencesRepository,
                    ttsManager = container.ttsManager
                ) as T
            }
            modelClass.isAssignableFrom(CameraOcrViewModel::class.java) -> {
                CameraOcrViewModel(
                    ocrProcessor = container.ocrProcessor,
                    translationRepository = container.translationRepository,
                    preferencesRepository = container.preferencesRepository,
                    ttsManager = container.ttsManager
                ) as T
            }
            modelClass.isAssignableFrom(HistoryViewModel::class.java) -> {
                HistoryViewModel(
                    translationRepository = container.translationRepository,
                    ttsManager = container.ttsManager
                ) as T
            }
            modelClass.isAssignableFrom(DictionaryViewModel::class.java) -> {
                DictionaryViewModel(
                    dictionaryRepository = container.dictionaryRepository,
                    translationRepository = container.translationRepository,
                    ttsManager = container.ttsManager,
                    networkMonitor = container.networkMonitor
                ) as T
            }
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> {
                SettingsViewModel(
                    translationRepository = container.translationRepository,
                    preferencesRepository = container.preferencesRepository,
                    selfUpdateRepository = container.selfUpdateRepository,
                    ttsManager = container.ttsManager,
                    networkMonitor = container.networkMonitor
                ) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }

    companion object {
        fun from(application: Application): AppViewModelFactory {
            val app = application as TranslatorApplication
            return AppViewModelFactory(application, app.container)
        }
    }
}
