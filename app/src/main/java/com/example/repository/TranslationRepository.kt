package com.example.repository

import com.example.database.TranslationDao
import com.example.database.TranslationEntity
import com.example.models.ModelDownloadState
import com.example.models.TranslationMode
import com.example.models.TranslationOutput
import com.example.translation.EngineTranslationResult
import com.example.translation.MlKitTranslationEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

class TranslationRepository(
    private val translationDao: TranslationDao,
    private val engine: MlKitTranslationEngine
) {
    val downloadedLanguages: StateFlow<Set<String>> = engine.downloadedLanguages
    val modelStates: StateFlow<Map<String, ModelDownloadState>> = engine.modelStates

    fun observeAllHistory(): Flow<List<TranslationEntity>> = translationDao.observeAllHistory()

    fun observeRecentHistory(limit: Int = 8): Flow<List<TranslationEntity>> =
        translationDao.observeRecentHistory(limit)

    fun observeFavorites(): Flow<List<TranslationEntity>> = translationDao.observeFavorites()

    fun searchHistory(query: String): Flow<List<TranslationEntity>> =
        if (query.isBlank()) translationDao.observeAllHistory() else translationDao.searchHistory(query.trim())

    fun searchFavorites(query: String): Flow<List<TranslationEntity>> =
        if (query.isBlank()) translationDao.observeFavorites() else translationDao.searchFavorites(query.trim())

    suspend fun refreshDownloadedModels(): Set<String> = engine.refreshDownloadedModels()

    suspend fun downloadModel(languageCode: String): Result<Unit> =
        engine.downloadModel(languageCode)

    suspend fun deleteModel(languageCode: String): Result<Unit> =
        engine.deleteModel(languageCode)

    suspend fun translate(
        text: String,
        sourceLanguageCode: String,
        targetLanguageCode: String,
        mode: TranslationMode,
        saveToHistory: Boolean = true,
        autoDownloadIfOnline: Boolean = true,
        onStatusUpdate: ((String) -> Unit)? = null
    ): Pair<EngineTranslationResult, Long?> {
        val result = engine.translate(
            text = text,
            sourceLanguageCode = sourceLanguageCode,
            targetLanguageCode = targetLanguageCode,
            autoDownloadIfOnline = autoDownloadIfOnline,
            onStatusUpdate = onStatusUpdate
        )

        var insertedId: Long? = null
        if (result is EngineTranslationResult.Success && saveToHistory) {
            insertedId = saveTranslation(result.output, mode, isFavorite = false)
        }
        return result to insertedId
    }

    suspend fun saveTranslation(
        output: TranslationOutput,
        mode: TranslationMode,
        isFavorite: Boolean = false
    ): Long {
        val existing = translationDao.findMatchingRecord(
            sourceText = output.sourceText,
            translatedText = output.translatedText,
            sourceCode = output.sourceLanguageCode,
            targetCode = output.targetLanguageCode
        )
        if (existing != null) {
            if (isFavorite && !existing.isFavorite) {
                translationDao.setFavorite(existing.id, true)
            }
            return existing.id
        }

        return translationDao.insertTranslation(
            TranslationEntity(
                sourceText = output.sourceText,
                translatedText = output.translatedText,
                sourceLanguageCode = output.sourceLanguageCode,
                sourceLanguageName = output.sourceLanguageName,
                targetLanguageCode = output.targetLanguageCode,
                targetLanguageName = output.targetLanguageName,
                mode = mode.name,
                isFavorite = isFavorite,
                translatedOffline = output.translatedOffline,
                timestamp = output.timestamp
            )
        )
    }

    suspend fun toggleFavorite(id: Long, isFavorite: Boolean) {
        translationDao.setFavorite(id, isFavorite)
    }

    suspend fun deleteHistoryItem(id: Long) {
        translationDao.deleteById(id)
    }

    suspend fun clearAllHistory() {
        translationDao.clearAllHistory()
    }
}
