package com.example.camera

import android.content.Context
import android.net.Uri
import com.example.models.OcrBlock
import com.example.models.OcrScript
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class OcrProcessor(private val context: Context) {

    suspend fun extractTextBlocks(
        imageUri: Uri,
        script: OcrScript
    ): Result<List<OcrBlock>> = withContext(Dispatchers.IO) {
        runCatching {
            val inputImage = InputImage.fromFilePath(context, imageUri)
            val recognizer = createRecognizer(script)
            try {
                val visionText = recognizer.process(inputImage).await()
                val blocks = visionText.textBlocks
                    .map { it.text.trim() }
                    .filter { it.isNotEmpty() }
                    .map { OcrBlock(text = it, isSelected = true) }

                if (blocks.isEmpty() && visionText.text.isNotBlank()) {
                    listOf(OcrBlock(text = visionText.text.trim(), isSelected = true))
                } else {
                    blocks
                }
            } finally {
                recognizer.close()
            }
        }
    }

    private fun createRecognizer(script: OcrScript) = when (script) {
        OcrScript.LATIN -> TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        OcrScript.DEVANAGARI -> TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
        OcrScript.CHINESE -> TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
        OcrScript.JAPANESE -> TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build())
        OcrScript.KOREAN -> TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
    }
}
