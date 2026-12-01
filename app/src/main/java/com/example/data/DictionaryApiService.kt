package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

@JsonClass(generateAdapter = true)
data class DictionaryApiResponseDto(
    @Json(name = "word") val word: String,
    @Json(name = "phonetic") val phonetic: String? = null,
    @Json(name = "phonetics") val phonetics: List<PhoneticDto> = emptyList(),
    @Json(name = "meanings") val meanings: List<MeaningDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PhoneticDto(
    @Json(name = "text") val text: String? = null,
    @Json(name = "audio") val audio: String? = null
)

@JsonClass(generateAdapter = true)
data class MeaningDto(
    @Json(name = "partOfSpeech") val partOfSpeech: String = "",
    @Json(name = "definitions") val definitions: List<DefinitionDto> = emptyList(),
    @Json(name = "synonyms") val synonyms: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DefinitionDto(
    @Json(name = "definition") val definition: String = "",
    @Json(name = "example") val example: String? = null
)

interface DictionaryApiService {
    @GET("api/v2/entries/en/{word}")
    suspend fun lookupEnglishWord(
        @Path("word") word: String
    ): Response<List<DictionaryApiResponseDto>>
}
