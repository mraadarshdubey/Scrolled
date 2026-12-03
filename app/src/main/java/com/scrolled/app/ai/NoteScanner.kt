package com.scrolled.app.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.scrolled.app.data.AiProvider
import com.scrolled.app.data.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class ScanResult(val text: String, val engine: String)

/**
 * Reads a photo of notes.
 * 1. Decodes the photo upright (CameraX stores rotation in EXIF instead of rotating pixels) and
 *    scales it to a size OCR handles well.
 * 2. If a Gemini/OpenAI key is set, the AI model transcribes it first — far better on handwriting.
 * 3. Otherwise (or if that fails) Google ML Kit Text Recognition v2 runs on-device.
 */
object NoteScanner {
    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    suspend fun recognize(context: Context, uri: Uri): ScanResult {
        val bitmap = withContext(Dispatchers.IO) { loadUpright(context, uri, MAX_SIDE) }
            ?: throw IllegalStateException("Couldn't open that photo")

        val s = Prefs.settings.value
        if (s.aiProvider != AiProvider.OFFLINE && s.apiKey.isNotBlank()) {
            try {
                val text = LlmClient.transcribe(bitmap, s.aiProvider, s.apiKey.trim(), Prefs.modelFor(s))
                if (text.length >= 20) return ScanResult(text, AiProvider.label(s.aiProvider))
            } catch (_: Exception) {
                // fall back to on-device OCR
            }
        }

        val result = recognizer.process(InputImage.fromBitmap(bitmap, 0)).await()
        return ScanResult(toReadableText(result), "On-device OCR")
    }

    /** Orders blocks top-to-bottom, left-to-right and drops tiny noise fragments. */
    private fun toReadableText(result: Text): String =
        result.textBlocks
            .sortedWith(compareBy({ it.boundingBox?.top ?: 0 }, { it.boundingBox?.left ?: 0 }))
            .map { block -> block.lines.joinToString(" ") { it.text.trim() } }
            .filter { line -> line.count { it.isLetterOrDigit() } >= 3 }
            .joinToString("\n")
            .trim()

    fun loadUpright(context: Context, uri: Uri, maxSide: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null

        val rotation = try {
            resolver.openInputStream(uri)?.use { ExifInterface(it).rotationDegrees } ?: 0
        } catch (_: Exception) {
            0
        }
        val scale = minOf(1f, maxSide.toFloat() / maxOf(decoded.width, decoded.height))
        if (rotation == 0 && scale == 1f) return decoded
        val m = Matrix().apply {
            if (scale != 1f) postScale(scale, scale)
            if (rotation != 0) postRotate(rotation.toFloat())
        }
        return Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, m, true)
    }

    private const val MAX_SIDE = 2400
}
