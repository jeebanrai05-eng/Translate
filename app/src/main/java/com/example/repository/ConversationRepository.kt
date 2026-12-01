package com.example.repository

import com.example.database.ConversationDao
import com.example.database.ConversationEntity
import com.example.models.SpeakerSide
import kotlinx.coroutines.flow.Flow

class ConversationRepository(private val conversationDao: ConversationDao) {

    val messages: Flow<List<ConversationEntity>> = conversationDao.observeConversation()

    suspend fun addMessage(
        speakerSide: SpeakerSide,
        sourceText: String,
        translatedText: String,
        sourceLanguageCode: String,
        targetLanguageCode: String
    ) {
        conversationDao.insertMessage(
            ConversationEntity(
                speakerSide = speakerSide.name,
                sourceText = sourceText,
                translatedText = translatedText,
                sourceLanguageCode = sourceLanguageCode,
                targetLanguageCode = targetLanguageCode
            )
        )
    }

    suspend fun deleteMessage(id: Long) {
        conversationDao.deleteMessage(id)
    }

    suspend fun clearConversation() {
        conversationDao.clearConversation()
    }
}
