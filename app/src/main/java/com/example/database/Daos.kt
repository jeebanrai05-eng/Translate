package com.example.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TranslationDao {

    @Query("SELECT * FROM translation_history ORDER BY timestamp DESC")
    fun observeAllHistory(): Flow<List<TranslationEntity>>

    @Query("SELECT * FROM translation_history ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecentHistory(limit: Int): Flow<List<TranslationEntity>>

    @Query("SELECT * FROM translation_history WHERE isFavorite = 1 ORDER BY timestamp DESC")
    fun observeFavorites(): Flow<List<TranslationEntity>>

    @Query(
        """
        SELECT * FROM translation_history 
        WHERE sourceText LIKE '%' || :query || '%' 
           OR translatedText LIKE '%' || :query || '%' 
           OR sourceLanguageName LIKE '%' || :query || '%' 
           OR targetLanguageName LIKE '%' || :query || '%'
        ORDER BY timestamp DESC
        """
    )
    fun searchHistory(query: String): Flow<List<TranslationEntity>>

    @Query(
        """
        SELECT * FROM translation_history 
        WHERE isFavorite = 1 AND (
            sourceText LIKE '%' || :query || '%' 
            OR translatedText LIKE '%' || :query || '%' 
            OR sourceLanguageName LIKE '%' || :query || '%' 
            OR targetLanguageName LIKE '%' || :query || '%'
        )
        ORDER BY timestamp DESC
        """
    )
    fun searchFavorites(query: String): Flow<List<TranslationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTranslation(entity: TranslationEntity): Long

    @Query("UPDATE translation_history SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: Long, isFavorite: Boolean)

    @Query(
        """
        SELECT * FROM translation_history 
        WHERE sourceText = :sourceText 
          AND translatedText = :translatedText 
          AND sourceLanguageCode = :sourceCode 
          AND targetLanguageCode = :targetCode 
        ORDER BY timestamp DESC LIMIT 1
        """
    )
    suspend fun findMatchingRecord(
        sourceText: String,
        translatedText: String,
        sourceCode: String,
        targetCode: String
    ): TranslationEntity?

    @Query("DELETE FROM translation_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM translation_history")
    suspend fun clearAllHistory()

    @Query("DELETE FROM translation_history WHERE isFavorite = 0")
    suspend fun clearNonFavoriteHistory()
}

@Dao
interface ConversationDao {

    @Query("SELECT * FROM conversation_messages ORDER BY timestamp ASC")
    fun observeConversation(): Flow<List<ConversationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(entity: ConversationEntity): Long

    @Query("DELETE FROM conversation_messages WHERE id = :id")
    suspend fun deleteMessage(id: Long)

    @Query("DELETE FROM conversation_messages")
    suspend fun clearConversation()
}

@Dao
interface PreferencesDao {

    @Query("SELECT * FROM app_preferences WHERE id = 1")
    fun observePreferences(): Flow<AppPreferencesEntity?>

    @Query("SELECT * FROM app_preferences WHERE id = 1")
    suspend fun getPreferencesOnce(): AppPreferencesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePreferences(preferences: AppPreferencesEntity)
}
