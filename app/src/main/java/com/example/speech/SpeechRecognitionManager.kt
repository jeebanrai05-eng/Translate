package com.example.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SpeechRecognitionState(
    val isAvailable: Boolean = true,
    val isListening: Boolean = false,
    val partialText: String = "",
    val finalText: String = "",
    val rmsLevel: Float = 0f,
    val errorMessage: String? = null
)

class SpeechRecognitionManager(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null
    private var onFinalResultCallback: ((String) -> Unit)? = null

    private val _state = MutableStateFlow(
        SpeechRecognitionState(isAvailable = SpeechRecognizer.isRecognitionAvailable(context))
    )
    val state: StateFlow<SpeechRecognitionState> = _state.asStateFlow()

    fun refreshAvailability(): Boolean {
        val available = SpeechRecognizer.isRecognitionAvailable(context)
        _state.value = _state.value.copy(isAvailable = available)
        return available
    }

    fun startListening(
        localeTag: String,
        onResult: (String) -> Unit
    ) {
        if (!refreshAvailability()) {
            _state.value = _state.value.copy(
                isListening = false,
                errorMessage = "Speech recognition service is not installed on this device."
            )
            return
        }

        stopListeningInternal()
        onFinalResultCallback = onResult

        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.value = _state.value.copy(
                    isListening = true,
                    partialText = "",
                    errorMessage = null
                )
            }

            override fun onBeginningOfSpeech() {
                _state.value = _state.value.copy(isListening = true)
            }

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _state.value = _state.value.copy(rmsLevel = normalized)
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                _state.value = _state.value.copy(isListening = false, rmsLevel = 0f)
            }

            override fun onError(error: Int) {
                val message = mapSpeechError(error)
                _state.value = _state.value.copy(
                    isListening = false,
                    rmsLevel = 0f,
                    errorMessage = message
                )
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val transcript = matches?.firstOrNull()?.trim().orEmpty()
                _state.value = _state.value.copy(
                    isListening = false,
                    rmsLevel = 0f,
                    partialText = "",
                    finalText = transcript,
                    errorMessage = if (transcript.isEmpty()) "No speech was recognized." else null
                )
                if (transcript.isNotEmpty()) {
                    onFinalResultCallback?.invoke(transcript)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val partial = matches?.firstOrNull()?.trim().orEmpty()
                if (partial.isNotEmpty()) {
                    _state.value = _state.value.copy(partialText = partial)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        _state.value = _state.value.copy(
            isListening = true,
            partialText = "",
            errorMessage = null
        )
        runCatching {
            recognizer.startListening(intent)
        }.onFailure { throwable ->
            _state.value = _state.value.copy(
                isListening = false,
                errorMessage = throwable.localizedMessage ?: "Unable to start speech recognition."
            )
        }
    }

    fun stopListening() {
        runCatching { speechRecognizer?.stopListening() }
        _state.value = _state.value.copy(isListening = false, rmsLevel = 0f)
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    private fun stopListeningInternal() {
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    fun destroy() {
        stopListeningInternal()
    }

    private fun mapSpeechError(errorCode: Int): String {
        return when (errorCode) {
            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
            SpeechRecognizer.ERROR_CLIENT -> "Speech recognizer client error."
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
            SpeechRecognizer.ERROR_NETWORK -> "Network error during speech recognition."
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech recognition network timeout."
            SpeechRecognizer.ERROR_NO_MATCH -> "No matching speech detected. Try speaking closer to the mic."
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Please try again."
            SpeechRecognizer.ERROR_SERVER -> "Speech recognition server error."
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input detected."
            else -> "Speech recognition unavailable (code $errorCode)."
        }
    }
}
