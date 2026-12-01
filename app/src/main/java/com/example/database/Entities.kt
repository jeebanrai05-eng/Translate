package com.example.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "translation_history")
data class TranslationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceText: String,
    val translatedText: String,
    val sourceLanguageCode: String,
    val sourceLanguageName: String,
    val targetLanguageCode: String,
    val targetLanguageName: String,
    val mode: String,
    val isFavorite: Boolean = false,
    val translatedOffline: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "conversation_messages")
data class ConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val speakerSide: String,
    val sourceText: String,
    val translatedText: String,
    val sourceLanguageCode: String,
    val targetLanguageCode: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_preferences")
data class AppPreferencesEntity(
    @PrimaryKey val id: Int = 1,
    val themeMode: String = "LIGHT",
    val defaultSourceLang: String = "auto",
    val defaultTargetLang: String = "es",
    val speechSpeed: Float = 1.0f,
    val textSize: String = "MEDIUM",
    val autoSpeakTranslation: Boolean = true,
    val updateManifestUrl: String = ""
)
