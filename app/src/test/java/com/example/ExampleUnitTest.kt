package com.example

import com.example.data.LanguageCatalog
import com.example.models.AppThemeMode
import com.example.models.OcrScript
import com.example.models.SupportedLanguage
import com.example.repository.AppPreferences
import com.example.repository.AppVersionManifest
import com.example.utils.TimeFormatter
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `language catalog exposes ML Kit supported languages`() {
        val languages = LanguageCatalog.supportedLanguages
        assertTrue(languages.isNotEmpty())
        assertTrue(languages.any { it.code == "en" })
        assertTrue(languages.any { it.code == "es" })
        assertTrue(languages.any { it.code == "hi" })
        assertTrue(languages.any { it.code == "ar" })
        assertTrue(languages.any { it.code == "zh" })
    }

    @Test
    fun `language catalog maps OCR scripts accurately`() {
        assertEquals(OcrScript.DEVANAGARI, LanguageCatalog.findByCode("hi")?.ocrScript)
        assertEquals(OcrScript.CHINESE, LanguageCatalog.findByCode("zh")?.ocrScript)
        assertEquals(OcrScript.JAPANESE, LanguageCatalog.findByCode("ja")?.ocrScript)
        assertEquals(OcrScript.KOREAN, LanguageCatalog.findByCode("ko")?.ocrScript)
        assertEquals(OcrScript.LATIN, LanguageCatalog.findByCode("fr")?.ocrScript)
    }

    @Test
    fun `language catalog handles auto detect and unsupported codes`() {
        assertEquals(SupportedLanguage.AutoDetect, LanguageCatalog.findByCode("auto"))
        assertFalse(LanguageCatalog.isSupported("xx_invalid"))
        assertTrue(LanguageCatalog.isSupported("en"))
    }

    @Test
    fun `default preferences use light mode and valid values`() {
        val prefs = AppPreferences()
        assertEquals(AppThemeMode.LIGHT, prefs.themeMode)
        assertEquals("auto", prefs.defaultSourceLang)
        assertEquals("es", prefs.defaultTargetLang)
        assertEquals(1.0f, prefs.speechSpeed, 0.001f)
        assertEquals("", prefs.updateManifestUrl)
        assertNotNull(TimeFormatter.formatTimestamp(1700000000000L))
        assertNotNull(TimeFormatter.formatTimeOnly(1700000000000L))
    }

    @Test
    fun `version json manifest parses cleanly with Moshi`() {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val adapter = moshi.adapter(AppVersionManifest::class.java)
        val json = """
            {
              "versionCode": 2,
              "versionName": "1.0.1",
              "releaseDate": "2026-12-01",
              "changelog": ["Light mode default", "Self update"],
              "updateUrl": ""
            }
        """.trimIndent()
        val parsed = adapter.fromJson(json)
        assertNotNull(parsed)
        assertEquals(2, parsed?.versionCode)
        assertEquals("1.0.1", parsed?.versionName)
        assertEquals(2, parsed?.changelog?.size)
    }
}
