package com.example.repository

import com.example.database.AppPreferencesEntity
import com.example.database.PreferencesDao
import com.example.models.AppThemeMode
import com.example.models.TextSizeOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class AppPreferences(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val defaultSourceLang: String = "auto",
    val defaultTargetLang: String = "es",
    val speechSpeed: Float = 1.0f,
    val textSize: TextSizeOption = TextSizeOption.MEDIUM,
    val autoSpeakTranslation: Boolean = true,
    val updateManifestUrl: String = ""
)

class PreferencesRepository(private val preferencesDao: PreferencesDao) {

    val preferences: Flow<AppPreferences> = preferencesDao.observePreferences().map { entity ->
        entity?.toDomain() ?: AppPreferences()
    }

    suspend fun updateThemeMode(mode: AppThemeMode) {
        update { it.copy(themeMode = mode.name) }
    }

    suspend fun updateDefaultSourceLanguage(code: String) {
        update { it.copy(defaultSourceLang = code) }
    }

    suspend fun updateDefaultTargetLanguage(code: String) {
        update { it.copy(defaultTargetLang = code) }
    }

    suspend fun updateSpeechSpeed(speed: Float) {
        update { it.copy(speechSpeed = speed.coerceIn(0.5f, 2.0f)) }
    }

    suspend fun updateTextSize(option: TextSizeOption) {
        update { it.copy(textSize = option.name) }
    }

    suspend fun updateAutoSpeak(enabled: Boolean) {
        update { it.copy(autoSpeakTranslation = enabled) }
    }

    suspend fun updateManifestUrl(url: String) {
        update { it.copy(updateManifestUrl = url.trim()) }
    }

    private suspend fun update(transform: (AppPreferencesEntity) -> AppPreferencesEntity) {
        val current = preferencesDao.getPreferencesOnce() ?: AppPreferencesEntity()
        preferencesDao.savePreferences(transform(current))
    }

    private fun AppPreferencesEntity.toDomain(): AppPreferences {
        return AppPreferences(
            themeMode = runCatching { AppThemeMode.valueOf(themeMode) }
                .getOrDefault(AppThemeMode.LIGHT),
            defaultSourceLang = defaultSourceLang,
            defaultTargetLang = defaultTargetLang,
            speechSpeed = speechSpeed.coerceIn(0.5f, 2.0f),
            textSize = runCatching { TextSizeOption.valueOf(textSize) }
                .getOrDefault(TextSizeOption.MEDIUM),
            autoSpeakTranslation = autoSpeakTranslation,
            updateManifestUrl = updateManifestUrl
        )
    }
}
