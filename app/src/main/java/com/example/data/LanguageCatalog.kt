package com.example.data

import com.example.models.OcrScript
import com.example.models.SupportedLanguage
import com.google.mlkit.nl.translate.TranslateLanguage
import java.util.Locale

object LanguageCatalog {

    private data class LanguageMeta(
        val name: String,
        val nativeName: String,
        val speechLocaleTag: String,
        val ocrScript: OcrScript = OcrScript.LATIN,
        val flagEmoji: String = "🏳️"
    )

    private val metadataMap: Map<String, LanguageMeta> = mapOf(
        TranslateLanguage.ENGLISH to LanguageMeta("English", "English", "en-US", OcrScript.LATIN, "🇺🇸"),
        TranslateLanguage.ARABIC to LanguageMeta("Arabic", "العربية", "ar-SA", OcrScript.LATIN, "🇸🇦"),
        TranslateLanguage.HINDI to LanguageMeta("Hindi", "हिन्दी", "hi-IN", OcrScript.DEVANAGARI, "🇮🇳"),
        TranslateLanguage.URDU to LanguageMeta("Urdu", "اردو", "ur-PK", OcrScript.LATIN, "🇵🇰"),
        TranslateLanguage.BENGALI to LanguageMeta("Bengali", "বাংলা", "bn-BD", OcrScript.LATIN, "🇧🇩"),
        TranslateLanguage.CHINESE to LanguageMeta("Chinese", "中文", "zh-CN", OcrScript.CHINESE, "🇨🇳"),
        TranslateLanguage.JAPANESE to LanguageMeta("Japanese", "日本語", "ja-JP", OcrScript.JAPANESE, "🇯🇵"),
        TranslateLanguage.KOREAN to LanguageMeta("Korean", "한국어", "ko-KR", OcrScript.KOREAN, "🇰🇷"),
        TranslateLanguage.FRENCH to LanguageMeta("French", "Français", "fr-FR", OcrScript.LATIN, "🇫🇷"),
        TranslateLanguage.GERMAN to LanguageMeta("German", "Deutsch", "de-DE", OcrScript.LATIN, "🇩🇪"),
        TranslateLanguage.SPANISH to LanguageMeta("Spanish", "Español", "es-ES", OcrScript.LATIN, "🇪🇸"),
        TranslateLanguage.PORTUGUESE to LanguageMeta("Portuguese", "Português", "pt-PT", OcrScript.LATIN, "🇵🇹"),
        TranslateLanguage.RUSSIAN to LanguageMeta("Russian", "Русский", "ru-RU", OcrScript.LATIN, "🇷🇺"),
        TranslateLanguage.ITALIAN to LanguageMeta("Italian", "Italiano", "it-IT", OcrScript.LATIN, "🇮🇹"),
        TranslateLanguage.TURKISH to LanguageMeta("Turkish", "Türkçe", "tr-TR", OcrScript.LATIN, "🇹🇷"),
        TranslateLanguage.PERSIAN to LanguageMeta("Persian", "فارسی", "fa-IR", OcrScript.LATIN, "🇮🇷"),
        TranslateLanguage.INDONESIAN to LanguageMeta("Indonesian", "Bahasa Indonesia", "id-ID", OcrScript.LATIN, "🇮🇩"),
        TranslateLanguage.THAI to LanguageMeta("Thai", "ไทย", "th-TH", OcrScript.LATIN, "🇹🇭"),
        TranslateLanguage.VIETNAMESE to LanguageMeta("Vietnamese", "Tiếng Việt", "vi-VN", OcrScript.LATIN, "🇻🇳"),
        TranslateLanguage.AFRIKAANS to LanguageMeta("Afrikaans", "Afrikaans", "af-ZA", OcrScript.LATIN, "🇿🇦"),
        TranslateLanguage.ALBANIAN to LanguageMeta("Albanian", "Shqip", "sq-AL", OcrScript.LATIN, "🇦🇱"),
        TranslateLanguage.BELARUSIAN to LanguageMeta("Belarusian", "Беларуская", "be-BY", OcrScript.LATIN, "🇧🇾"),
        TranslateLanguage.BULGARIAN to LanguageMeta("Bulgarian", "Български", "bg-BG", OcrScript.LATIN, "🇧🇬"),
        TranslateLanguage.CATALAN to LanguageMeta("Catalan", "Català", "ca-ES", OcrScript.LATIN, "🇪🇸"),
        TranslateLanguage.CROATIAN to LanguageMeta("Croatian", "Hrvatski", "hr-HR", OcrScript.LATIN, "🇭🇷"),
        TranslateLanguage.CZECH to LanguageMeta("Czech", "Čeština", "cs-CZ", OcrScript.LATIN, "🇨🇿"),
        TranslateLanguage.DANISH to LanguageMeta("Danish", "Dansk", "da-DK", OcrScript.LATIN, "🇩🇰"),
        TranslateLanguage.DUTCH to LanguageMeta("Dutch", "Nederlands", "nl-NL", OcrScript.LATIN, "🇳🇱"),
        TranslateLanguage.ESPERANTO to LanguageMeta("Esperanto", "Esperanto", "eo", OcrScript.LATIN, "🌐"),
        TranslateLanguage.ESTONIAN to LanguageMeta("Estonian", "Eesti", "et-EE", OcrScript.LATIN, "🇪🇪"),
        TranslateLanguage.FINNISH to LanguageMeta("Finnish", "Suomi", "fi-FI", OcrScript.LATIN, "🇫🇮"),
        TranslateLanguage.GALICIAN to LanguageMeta("Galician", "Galego", "gl-ES", OcrScript.LATIN, "🇪🇸"),
        TranslateLanguage.GEORGIAN to LanguageMeta("Georgian", "ქართული", "ka-GE", OcrScript.LATIN, "🇬🇪"),
        TranslateLanguage.GREEK to LanguageMeta("Greek", "Ελληνικά", "el-GR", OcrScript.LATIN, "🇬🇷"),
        TranslateLanguage.GUJARATI to LanguageMeta("Gujarati", "ગુજરાતી", "gu-IN", OcrScript.LATIN, "🇮🇳"),
        TranslateLanguage.HAITIAN_CREOLE to LanguageMeta("Haitian Creole", "Kreyòl Ayisyen", "ht-HT", OcrScript.LATIN, "🇭🇹"),
        TranslateLanguage.HEBREW to LanguageMeta("Hebrew", "עברית", "he-IL", OcrScript.LATIN, "🇮🇱"),
        TranslateLanguage.HUNGARIAN to LanguageMeta("Hungarian", "Magyar", "hu-HU", OcrScript.LATIN, "🇭🇺"),
        TranslateLanguage.ICELANDIC to LanguageMeta("Icelandic", "Íslenska", "is-IS", OcrScript.LATIN, "🇮🇸"),
        TranslateLanguage.IRISH to LanguageMeta("Irish", "Gaeilge", "ga-IE", OcrScript.LATIN, "🇮🇪"),
        TranslateLanguage.KANNADA to LanguageMeta("Kannada", "ಕನ್ನಡ", "kn-IN", OcrScript.LATIN, "🇮🇳"),
        TranslateLanguage.LATVIAN to LanguageMeta("Latvian", "Latviešu", "lv-LV", OcrScript.LATIN, "🇱🇻"),
        TranslateLanguage.LITHUANIAN to LanguageMeta("Lithuanian", "Lietuvių", "lt-LT", OcrScript.LATIN, "🇱🇹"),
        TranslateLanguage.MACEDONIAN to LanguageMeta("Macedonian", "Македонски", "mk-MK", OcrScript.LATIN, "🇲🇰"),
        TranslateLanguage.MALAY to LanguageMeta("Malay", "Bahasa Melayu", "ms-MY", OcrScript.LATIN, "🇲🇾"),
        TranslateLanguage.MALTESE to LanguageMeta("Maltese", "Malti", "mt-MT", OcrScript.LATIN, "🇲🇹"),
        TranslateLanguage.MARATHI to LanguageMeta("Marathi", "मराठी", "mr-IN", OcrScript.DEVANAGARI, "🇮🇳"),
        TranslateLanguage.NORWEGIAN to LanguageMeta("Norwegian", "Norsk", "nb-NO", OcrScript.LATIN, "🇳🇴"),
        TranslateLanguage.POLISH to LanguageMeta("Polish", "Polski", "pl-PL", OcrScript.LATIN, "🇵🇱"),
        TranslateLanguage.ROMANIAN to LanguageMeta("Romanian", "Română", "ro-RO", OcrScript.LATIN, "🇷🇴"),
        TranslateLanguage.SLOVAK to LanguageMeta("Slovak", "Slovenčina", "sk-SK", OcrScript.LATIN, "🇸🇰"),
        TranslateLanguage.SLOVENIAN to LanguageMeta("Slovenian", "Slovenščina", "sl-SI", OcrScript.LATIN, "🇸🇮"),
        TranslateLanguage.SWAHILI to LanguageMeta("Swahili", "Kiswahili", "sw-KE", OcrScript.LATIN, "🇰🇪"),
        TranslateLanguage.SWEDISH to LanguageMeta("Swedish", "Svenska", "sv-SE", OcrScript.LATIN, "🇸🇪"),
        TranslateLanguage.TAGALOG to LanguageMeta("Tagalog", "Tagalog", "fil-PH", OcrScript.LATIN, "🇵🇭"),
        TranslateLanguage.TAMIL to LanguageMeta("Tamil", "தமிழ்", "ta-IN", OcrScript.LATIN, "🇮🇳"),
        TranslateLanguage.TELUGU to LanguageMeta("Telugu", "తెలుగు", "te-IN", OcrScript.LATIN, "🇮🇳"),
        TranslateLanguage.UKRAINIAN to LanguageMeta("Ukrainian", "Українська", "uk-UA", OcrScript.LATIN, "🇺🇦"),
        TranslateLanguage.WELSH to LanguageMeta("Welsh", "Cymraeg", "cy-GB", OcrScript.LATIN, "🏴󠁧󠁢󠁷󠁬󠁳󠁿")
    )

    private val priorityOrder = listOf(
        TranslateLanguage.ENGLISH,
        TranslateLanguage.SPANISH,
        TranslateLanguage.FRENCH,
        TranslateLanguage.GERMAN,
        TranslateLanguage.HINDI,
        TranslateLanguage.ARABIC,
        TranslateLanguage.CHINESE,
        TranslateLanguage.JAPANESE,
        TranslateLanguage.KOREAN,
        TranslateLanguage.PORTUGUESE,
        TranslateLanguage.RUSSIAN,
        TranslateLanguage.ITALIAN,
        TranslateLanguage.URDU,
        TranslateLanguage.BENGALI,
        TranslateLanguage.TURKISH,
        TranslateLanguage.PERSIAN,
        TranslateLanguage.INDONESIAN,
        TranslateLanguage.THAI,
        TranslateLanguage.VIETNAMESE
    )

    /**
     * Dynamically queries ML Kit TranslateLanguage.getAllLanguages() so only
     * languages genuinely supported by the on-device ML Kit engine are displayed.
     */
    val supportedLanguages: List<SupportedLanguage> by lazy {
        val engineCodes = TranslateLanguage.getAllLanguages()
        engineCodes.mapNotNull { code ->
            val mlKitTag = TranslateLanguage.fromLanguageTag(code) ?: return@mapNotNull null
            val meta = metadataMap[mlKitTag]
            if (meta != null) {
                SupportedLanguage(
                    code = mlKitTag,
                    name = meta.name,
                    nativeName = meta.nativeName,
                    speechLocaleTag = meta.speechLocaleTag,
                    ocrScript = meta.ocrScript,
                    flagEmoji = meta.flagEmoji
                )
            } else {
                val locale = Locale.forLanguageTag(mlKitTag)
                val displayName = locale.getDisplayLanguage(Locale.ENGLISH)
                    .replaceFirstChar { it.uppercase() }
                    .ifBlank { mlKitTag.uppercase() }
                val nativeName = locale.getDisplayLanguage(locale)
                    .replaceFirstChar { it.uppercase() }
                    .ifBlank { displayName }
                SupportedLanguage(
                    code = mlKitTag,
                    name = displayName,
                    nativeName = nativeName,
                    speechLocaleTag = mlKitTag,
                    ocrScript = OcrScript.LATIN,
                    flagEmoji = "🌐"
                )
            }
        }.sortedWith(
            compareBy<SupportedLanguage> {
                val idx = priorityOrder.indexOf(it.code)
                if (idx >= 0) idx else Int.MAX_VALUE
            }.thenBy { it.name }
        )
    }

    fun findByCode(code: String): SupportedLanguage? {
        if (code == SupportedLanguage.AUTO_DETECT_CODE) return SupportedLanguage.AutoDetect
        val normalized = TranslateLanguage.fromLanguageTag(code) ?: code
        return supportedLanguages.firstOrNull { it.code == normalized }
    }

    fun isSupported(code: String): Boolean {
        return TranslateLanguage.fromLanguageTag(code) != null
    }

    fun displayName(code: String): String {
        return findByCode(code)?.name ?: code.uppercase()
    }
}
