package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.LanguageCatalog
import com.example.database.AppDatabase
import com.example.database.AppPreferencesEntity
import com.example.database.TranslationEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var database: AppDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun `app name matches Language Translator Pro`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Language Translator Pro", appName)
    }

    @Test
    fun `language catalog exposes ML Kit supported languages`() {
        val languages = LanguageCatalog.supportedLanguages
        assertTrue(languages.isNotEmpty())
        assertNotNull(LanguageCatalog.findByCode("en"))
        assertNotNull(LanguageCatalog.findByCode("es"))
        assertNotNull(LanguageCatalog.findByCode("hi"))
    }

    @Test
    fun `room history favorites and preferences persist correctly`() = runTest {
        val translationDao = database.translationDao()
        val id = translationDao.insertTranslation(
            TranslationEntity(
                sourceText = "Hello",
                translatedText = "Hola",
                sourceLanguageCode = "en",
                sourceLanguageName = "English",
                targetLanguageCode = "es",
                targetLanguageName = "Spanish",
                mode = "TEXT",
                isFavorite = false
            )
        )

        val history = translationDao.observeAllHistory().first()
        assertEquals(1, history.size)
        assertFalse(history.first().isFavorite)

        translationDao.setFavorite(id, true)
        val favorites = translationDao.observeFavorites().first()
        assertEquals(1, favorites.size)
        assertEquals("Hola", favorites.first().translatedText)

        val prefsDao = database.preferencesDao()
        prefsDao.savePreferences(
            AppPreferencesEntity(
                themeMode = "DARK",
                defaultSourceLang = "en",
                defaultTargetLang = "fr",
                speechSpeed = 1.2f,
                textSize = "LARGE"
            )
        )
        val loadedPrefs = prefsDao.observePreferences().first()
        assertEquals("DARK", loadedPrefs?.themeMode)
        assertEquals("fr", loadedPrefs?.defaultTargetLang)
    }
}
