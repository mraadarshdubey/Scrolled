package com.scrolled.app.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.scrolled.app.ai.LlmClient
import com.scrolled.app.ai.NoteScanner
import com.scrolled.app.ai.OfflineGenerator
import com.scrolled.app.ai.StudyPack
import com.scrolled.app.data.AiProvider
import com.scrolled.app.data.AppDatabase
import com.scrolled.app.data.NoteEntity
import com.scrolled.app.data.Prefs
import com.scrolled.app.data.QuizAttemptEntity
import com.scrolled.app.data.StudyReelEntity
import com.scrolled.app.util.Hashing
import kotlinx.coroutines.launch

data class QuizResult(val score: Int, val total: Int, val passed: Boolean, val minutes: Int)

/** Drives the proof-of-study flow: scan → OCR → review text → quiz → unlock. */
class StudyViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = AppDatabase.get(app).dao()

    var notesText by mutableStateOf("")
    var appendNextScan by mutableStateOf(false)
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
    var notice by mutableStateOf<String?>(null)
        private set
    /** Which engine read the last photo ("On-device OCR", "Google Gemini", ...). */
    var scanEngine by mutableStateOf<String?>(null)
        private set

    var pack by mutableStateOf<StudyPack?>(null)
        private set
    var usedAi by mutableStateOf(false)
        private set
    var current by mutableIntStateOf(0)
    val answers = mutableStateListOf<Int?>()
    var result by mutableStateOf<QuizResult?>(null)
        private set

    private var noteId: Long = 0

    fun startFresh() {
        notesText = ""
        scanEngine = null
        appendNextScan = false
        error = null
        notice = null
    }

    fun processImage(uri: Uri, onDone: () -> Unit) {
        if (busy) return
        viewModelScope.launch {
            busy = true
            error = null
            try {
                val scan = NoteScanner.recognize(getApplication(), uri)
                val text = scan.text
                scanEngine = scan.engine
                if (text.length < 10) {
                    error = "Couldn't read any text. Hold the page flat, fill the frame and try again in good light."
                } else {
                    notesText = if (appendNextScan && notesText.isNotBlank()) notesText.trim() + "\n\n" + text else text
                    appendNextScan = false
                    onDone()
                }
            } catch (e: Exception) {
                error = "Scan failed: ${e.message ?: "unknown error"}"
            } finally {
                busy = false
            }
        }
    }

    fun generateQuiz(onReady: () -> Unit) {
        if (busy) return
        val text = notesText.trim()
        if (text.length < 80) {
            error = "Add a bit more — at least a few lines of notes (80+ characters) so the quiz is meaningful."
            return
        }
        viewModelScope.launch {
            busy = true
            error = null
            notice = null
            try {
                val now = System.currentTimeMillis()
                val hash = Hashing.sha256(Hashing.normalize(text))
                if (dao.passedWithHashSince(hash, now - 24 * 60 * 60 * 1000L) > 0) {
                    error = "You already earned an unlock with these exact notes today. Scan new pages to earn more time."
                    return@launch
                }
                val existing = dao.noteByHash(hash)
                noteId = existing?.id ?: dao.insertNote(NoteEntity(text = text, hash = hash, createdAt = now))

                val s = Prefs.settings.value
                var ai = false
                val generated = if (s.aiProvider != AiProvider.OFFLINE && s.apiKey.isNotBlank()) {
                    try {
                        LlmClient.generate(text, s.aiProvider, s.apiKey.trim(), Prefs.modelFor(s)).also { ai = true }
                    } catch (e: Exception) {
                        notice = "${AiProvider.label(s.aiProvider)} unavailable (${e.message?.take(90)}). Used the offline generator."
                        OfflineGenerator.generate(text)
                    }
                } else {
                    OfflineGenerator.generate(text)
                }
                val reels = generated.reels.ifEmpty { OfflineGenerator.generate(text).reels }
                val finalPack = generated.copy(reels = reels)

                if (existing == null && reels.isNotEmpty()) {
                    dao.insertReels(reels.map {
                        StudyReelEntity(noteId = noteId, title = it.title, body = it.lines.joinToString("\n"), createdAt = now)
                    })
                }

                pack = finalPack
                usedAi = ai
                current = 0
                answers.clear()
                repeat(finalPack.questions.size) { answers.add(null) }
                result = null
                onReady()
            } catch (e: Exception) {
                error = "Couldn't build the quiz: ${e.message ?: "unknown error"}"
            } finally {
                busy = false
            }
        }
    }

    fun select(option: Int) {
        if (current in answers.indices) answers[current] = option
    }

    fun submit() {
        val p = pack ?: return
        val score = p.questions.indices.count { answers.getOrNull(it) == p.questions[it].answerIndex }
        val total = p.questions.size
        val passed = score * 100 >= PASS_PERCENT * total
        val minutes = Prefs.settings.value.unlockMinutes
        if (passed) {
            Prefs.grantUnlock(minutes)
            Prefs.addPoints(10 + score * 2)
        }
        result = QuizResult(score, total, passed, minutes)
        val ai = usedAi
        val id = noteId
        viewModelScope.launch {
            dao.insertAttempt(
                QuizAttemptEntity(
                    noteId = id,
                    score = score,
                    total = total,
                    passed = passed,
                    usedAi = ai,
                    createdAt = System.currentTimeMillis(),
                )
            )
        }
    }

    companion object {
        const val PASS_PERCENT = 80
    }
}
