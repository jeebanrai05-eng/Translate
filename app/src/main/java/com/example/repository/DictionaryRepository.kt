package com.example.repository

import com.example.data.DictionaryApiService
import com.example.models.DictionaryDefinition
import com.example.models.DictionaryEntry
import com.example.models.DictionaryMeaning
import com.example.models.DictionaryUiState
import com.example.utils.NetworkMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DictionaryRepository(
    private val apiService: DictionaryApiService,
    private val networkMonitor: NetworkMonitor
) {
    suspend fun lookupWord(rawWord: String): DictionaryUiState = withContext(Dispatchers.IO) {
        val word = rawWord.trim()
        if (word.isEmpty()) {
            return@withContext DictionaryUiState.Idle
        }

        if (!networkMonitor.isOnline()) {
            return@withContext DictionaryUiState.Unavailable(
                word = word,
                message = "Internet connection is required for dictionary lookup. On-device translation remains available offline for downloaded languages."
            )
        }

        val normalizedQuery = word.split(Regex("\\s+")).firstOrNull().orEmpty()
        if (normalizedQuery.isEmpty()) {
            return@withContext DictionaryUiState.Unavailable(
                word = word,
                message = "Enter a valid word to look up."
            )
        }

        return@withContext try {
            val response = apiService.lookupEnglishWord(normalizedQuery)
            if (!response.isSuccessful) {
                val msg = if (response.code() == 404) {
                    "No English dictionary entry was found for \"$normalizedQuery\". Dictionary definitions are retrieved from Free Dictionary API for English headwords."
                } else {
                    "Dictionary service returned HTTP ${response.code()}. Please try again later."
                }
                return@withContext DictionaryUiState.Unavailable(word = normalizedQuery, message = msg)
            }

            val entries = response.body().orEmpty()
            val first = entries.firstOrNull()
            if (first == null || first.meanings.isEmpty()) {
                return@withContext DictionaryUiState.Unavailable(
                    word = normalizedQuery,
                    message = "No definitions are available for \"$normalizedQuery\"."
                )
            }

            val phoneticText = first.phonetic?.takeIf { it.isNotBlank() }
                ?: first.phonetics.firstOrNull { !it.text.isNullOrBlank() }?.text
            val audioUrl = first.phonetics.firstOrNull { !it.audio.isNullOrBlank() }?.audio

            val meanings = first.meanings.mapNotNull { meaningDto ->
                val defs = meaningDto.definitions.mapNotNull { defDto ->
                    val text = defDto.definition.trim()
                    if (text.isEmpty()) null
                    else DictionaryDefinition(
                        definition = text,
                        example = defDto.example?.trim()?.takeIf { it.isNotEmpty() }
                    )
                }
                if (defs.isEmpty()) null
                else DictionaryMeaning(
                    partOfSpeech = meaningDto.partOfSpeech.ifBlank { "term" },
                    definitions = defs,
                    synonyms = meaningDto.synonyms.filter { it.isNotBlank() }.distinct().take(8)
                )
            }

            if (meanings.isEmpty()) {
                DictionaryUiState.Unavailable(
                    word = normalizedQuery,
                    message = "No definitions are available for \"$normalizedQuery\"."
                )
            } else {
                DictionaryUiState.Success(
                    DictionaryEntry(
                        word = first.word,
                        phonetic = phoneticText,
                        audioUrl = audioUrl,
                        meanings = meanings,
                        sourceNote = "Source: Free Dictionary API (dictionaryapi.dev)"
                    )
                )
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            DictionaryUiState.Unavailable(
                word = normalizedQuery,
                message = t.localizedMessage ?: "Unable to fetch dictionary entry. Check your connection."
            )
        }
    }
}
