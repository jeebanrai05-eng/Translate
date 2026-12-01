package com.example.models

enum class OcrScript {
    LATIN,
    DEVANAGARI,
    CHINESE,
    JAPANESE,
    KOREAN
}

data class SupportedLanguage(
    val code: String,
    val name: String,
    val nativeName: String,
    val speechLocaleTag: String,
    val ocrScript: OcrScript = OcrScript.LATIN,
    val flagEmoji: String = ""
) {
    companion object {
        const val AUTO_DETECT_CODE = "auto"

        val AutoDetect = SupportedLanguage(
            code = AUTO_DETECT_CODE,
            name = "Auto Detect",
            nativeName = "Detect Language",
            speechLocaleTag = "en-US",
            ocrScript = OcrScript.LATIN,
            flagEmoji = "🌐"
        )
    }
}

enum class TranslationMode(val label: String) {
    TEXT("Text"),
    VOICE("Voice"),
    CONVERSATION("Conversation"),
    CAMERA("Camera"),
    IMAGE("Image")
}

data class TranslationOutput(
    val sourceText: String,
    val translatedText: String,
    val sourceLanguageCode: String,
    val sourceLanguageName: String,
    val targetLanguageCode: String,
    val targetLanguageName: String,
    val detectedSourceLanguage: Boolean = false,
    val translatedOffline: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

sealed interface TranslationUiState {
    data object Idle : TranslationUiState
    data class Loading(val message: String) : TranslationUiState
    data class Success(val output: TranslationOutput) : TranslationUiState
    data class ModelDownloadRequired(
        val missingLanguageCodes: List<String>,
        val missingLanguageNames: List<String>,
        val isOnline: Boolean
    ) : TranslationUiState
    data class Error(val message: String) : TranslationUiState
}

sealed interface ModelDownloadState {
    data object NotDownloaded : ModelDownloadState
    data object Downloading : ModelDownloadState
    data object Downloaded : ModelDownloadState
    data class Failed(val reason: String) : ModelDownloadState
}

enum class AppThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light Mode"),
    DARK("AMOLED Dark")
}

enum class TextSizeOption(val label: String, val scaleFactor: Float) {
    SMALL("Compact", 0.90f),
    MEDIUM("Standard", 1.00f),
    LARGE("Large", 1.15f)
}

enum class SpeakerSide {
    PERSON_A,
    PERSON_B
}

data class DictionaryDefinition(
    val definition: String,
    val example: String?
)

data class DictionaryMeaning(
    val partOfSpeech: String,
    val definitions: List<DictionaryDefinition>,
    val synonyms: List<String>
)

data class DictionaryEntry(
    val word: String,
    val phonetic: String?,
    val audioUrl: String?,
    val meanings: List<DictionaryMeaning>,
    val sourceNote: String
)

sealed interface DictionaryUiState {
    data object Idle : DictionaryUiState
    data object Loading : DictionaryUiState
    data class Success(val entry: DictionaryEntry) : DictionaryUiState
    data class Unavailable(val word: String, val message: String) : DictionaryUiState
}

data class OcrBlock(
    val text: String,
    val isSelected: Boolean = true
)

data class TtsVoiceOption(
    val name: String,
    val localeDisplay: String,
    val isNetworkRequired: Boolean
)
