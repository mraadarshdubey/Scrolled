package com.scrolled.app.ai

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await

/** On-device OCR with Google ML Kit Text Recognition v2. */
object NoteScanner {
    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    suspend fun recognize(context: Context, uri: Uri): String {
        val image = InputImage.fromFilePath(context, uri)
        val result = recognizer.process(image).await()
        // Keep block structure so sentences on separate lines stay separate.
        return result.textBlocks.joinToString("\n") { block ->
            block.lines.joinToString(" ") { it.text }
        }.trim()
    }
}
