package com.example

import android.app.Application
import com.example.camera.OcrProcessor
import com.example.data.DictionaryApiService
import com.example.database.AppDatabase
import com.example.repository.ConversationRepository
import com.example.repository.DictionaryRepository
import com.example.repository.PreferencesRepository
import com.example.repository.SelfUpdateRepository
import com.example.repository.TranslationRepository
import com.example.speech.TtsManager
import com.example.translation.MlKitTranslationEngine
import com.example.utils.NetworkMonitor
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(application: Application) {

    val database: AppDatabase by lazy { AppDatabase.getInstance(application) }

    val networkMonitor: NetworkMonitor by lazy { NetworkMonitor(application) }

    val translationEngine: MlKitTranslationEngine by lazy {
        MlKitTranslationEngine(networkMonitor)
    }

    val ttsManager: TtsManager by lazy { TtsManager(application) }

    val ocrProcessor: OcrProcessor by lazy { OcrProcessor(application) }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                }
            )
            .build()
    }

    private val dictionaryApiService: DictionaryApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.dictionaryapi.dev/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(DictionaryApiService::class.java)
    }

    val translationRepository: TranslationRepository by lazy {
        TranslationRepository(database.translationDao(), translationEngine)
    }

    val preferencesRepository: PreferencesRepository by lazy {
        PreferencesRepository(database.preferencesDao())
    }

    val conversationRepository: ConversationRepository by lazy {
        ConversationRepository(database.conversationDao())
    }

    val dictionaryRepository: DictionaryRepository by lazy {
        DictionaryRepository(dictionaryApiService, networkMonitor)
    }

    val selfUpdateRepository: SelfUpdateRepository by lazy {
        SelfUpdateRepository(okHttpClient, moshi, networkMonitor)
    }
}

class TranslatorApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun onTerminate() {
        super.onTerminate()
        container.ttsManager.shutdown()
        container.translationEngine.close()
    }
}
