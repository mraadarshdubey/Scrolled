package com.scrolled.app.ai

import android.graphics.Bitmap
import android.util.Base64
import com.scrolled.app.data.AiProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Calls Gemini or OpenAI to turn OCR text into a micro-quiz plus Study Reel scripts. */
object LlmClient {

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val json = "application/json; charset=utf-8".toMediaType()

    suspend fun generate(notes: String, provider: String, apiKey: String, model: String): StudyPack =
        withContext(Dispatchers.IO) {
            val prompt = buildPrompt(notes.take(6000))
            val content = when (provider) {
                AiProvider.GEMINI -> callGemini(prompt, apiKey, model)
                AiProvider.OPENAI -> callOpenAi(prompt, apiKey, model)
                else -> throw IOException("No AI provider selected")
            }
            parsePack(content)
        }

    /** Transcribes a photo of notes (handwriting included) with a vision-capable model. */
    suspend fun transcribe(bitmap: Bitmap, provider: String, apiKey: String, model: String): String =
        withContext(Dispatchers.IO) {
            val scale = minOf(1f, 1600f / maxOf(bitmap.width, bitmap.height))
            val small = if (scale < 1f) {
                Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
            } else bitmap
            val bytes = ByteArrayOutputStream().use { out ->
                small.compress(Bitmap.CompressFormat.JPEG, 85, out)
                out.toByteArray()
            }
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            val prompt = "Transcribe all readable text in this photo of a student's study notes, including handwriting. " +
                "Keep the original wording, headings and line breaks. Do not summarise, correct or add anything. " +
                "Skip drawings and diagrams. Reply with the plain text only."
            when (provider) {
                AiProvider.GEMINI -> {
                    val parts = JSONArray()
                        .put(JSONObject().put("text", prompt))
                        .put(JSONObject().put("inline_data", JSONObject().put("mime_type", "image/jpeg").put("data", b64)))
                    val body = JSONObject()
                        .put("contents", JSONArray().put(JSONObject().put("parts", parts)))
                        .put("generationConfig", JSONObject().put("temperature", 0))
                    val req = Request.Builder()
                        .url("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
                        .header("x-goog-api-key", apiKey)
                        .post(body.toString().toRequestBody(json))
                        .build()
                    val candidates = JSONObject(execute(req)).getJSONArray("candidates")
                    val outParts = candidates.getJSONObject(0).getJSONObject("content").getJSONArray("parts")
                    (0 until outParts.length()).joinToString("") { outParts.getJSONObject(it).optString("text") }.trim()
                }
                AiProvider.OPENAI -> {
                    val content = JSONArray()
                        .put(JSONObject().put("type", "text").put("text", prompt))
                        .put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$b64")))
                    val body = JSONObject()
                        .put("model", model)
                        .put("temperature", 0)
                        .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", content)))
                    val req = Request.Builder()
                        .url("https://api.openai.com/v1/chat/completions")
                        .header("Authorization", "Bearer $apiKey")
                        .post(body.toString().toRequestBody(json))
                        .build()
                    JSONObject(execute(req)).getJSONArray("choices").getJSONObject(0)
                        .getJSONObject("message").getString("content").trim()
                }
                else -> throw IOException("No AI provider selected")
            }
        }

    private fun buildPrompt(notes: String): String = """
        You are ScrollEd, a study assistant. A student scanned the notes below to prove they studied.
        1) Write exactly 3 multiple-choice questions that check real understanding of these notes
           (not trivia about formatting). Each has exactly 4 short options and one correct answer.
           Add a one-sentence explanation for each.
        2) Write 4 to 6 "Study Reels": bite-sized revision scripts for a vertical video feed.
           Each reel has a title of at most 6 words and 3 or 4 lines, each line at most 18 words,
           written in a friendly, punchy tone a student would enjoy hearing.
        Use only facts from the notes. Reply with JSON only, in this exact shape:
        {"questions":[{"question":"...","options":["...","...","...","..."],"answer":0,"explanation":"..."}],
         "reels":[{"title":"...","lines":["...","...","..."]}]}
        "answer" is the zero-based index of the correct option.

        NOTES:
        $notes
    """.trimIndent()

    private fun callGemini(prompt: String, key: String, model: String): String {
        val body = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
            .put("generationConfig", JSONObject().put("responseMimeType", "application/json").put("temperature", 0.4))
        val req = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
            .header("x-goog-api-key", key)
            .post(body.toString().toRequestBody(json))
            .build()
        val text = execute(req)
        return JSONObject(text)
            .getJSONArray("candidates").getJSONObject(0)
            .getJSONObject("content").getJSONArray("parts").getJSONObject(0)
            .getString("text")
    }

    private fun callOpenAi(prompt: String, key: String, model: String): String {
        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", "You reply with valid JSON only."))
            .put(JSONObject().put("role", "user").put("content", prompt))
        val body = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("temperature", 0.4)
            .put("response_format", JSONObject().put("type", "json_object"))
        val req = Request.Builder()
            .url("https://api.openai.com/v1/chat/completions")
            .header("Authorization", "Bearer $key")
            .post(body.toString().toRequestBody(json))
            .build()
        val text = execute(req)
        return JSONObject(text)
            .getJSONArray("choices").getJSONObject(0)
            .getJSONObject("message").getString("content")
    }

    private fun execute(req: Request): String = http.newCall(req).execute().use { resp ->
        val text = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
            val msg = runCatching {
                JSONObject(text).optJSONObject("error")?.optString("message")
            }.getOrNull()
            throw IOException("HTTP ${resp.code}${if (!msg.isNullOrBlank()) ": $msg" else ""}")
        }
        text
    }

    internal fun parsePack(content: String): StudyPack {
        val start = content.indexOf('{')
        val end = content.lastIndexOf('}')
        if (start < 0 || end <= start) throw IOException("AI reply was not JSON")
        val root = JSONObject(content.substring(start, end + 1))

        val qs = root.optJSONArray("questions") ?: throw IOException("AI reply had no questions")
        val questions = (0 until qs.length()).mapNotNull { i ->
            val q = qs.optJSONObject(i) ?: return@mapNotNull null
            val opts = q.optJSONArray("options") ?: return@mapNotNull null
            val options = (0 until opts.length()).map { opts.optString(it).trim() }.filter { it.isNotEmpty() }
            val answer = q.optInt("answer", -1)
            if (options.size < 2 || answer !in options.indices) return@mapNotNull null
            // Shuffle so the correct option is not always in the same slot.
            val correct = options[answer]
            val shuffled = options.shuffled()
            QuizQuestion(
                question = q.optString("question").trim(),
                options = shuffled,
                answerIndex = shuffled.indexOf(correct),
                explanation = q.optString("explanation").trim(),
            )
        }.filter { it.question.isNotEmpty() }
        if (questions.size < 3) throw IOException("AI returned too few questions")

        val rs = root.optJSONArray("reels") ?: JSONArray()
        val reels = (0 until rs.length()).mapNotNull { i ->
            val r = rs.optJSONObject(i) ?: return@mapNotNull null
            val ls = r.optJSONArray("lines") ?: return@mapNotNull null
            val lines = (0 until ls.length()).map { ls.optString(it).trim() }.filter { it.isNotEmpty() }
            if (lines.isEmpty()) null else ReelScript(r.optString("title").ifBlank { "Quick recap" }, lines)
        }
        return StudyPack(questions.take(3), reels)
    }
}
