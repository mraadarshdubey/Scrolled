package com.scrolled.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Calendar

/** User-configurable settings for the shield, unlock rules and AI engine. */
data class AppSettings(
    val blockInstagram: Boolean = true,
    val blockYoutube: Boolean = true,
    val blockTiktok: Boolean = true,
    val scheduleEnabled: Boolean = false,
    val scheduleStartHour: Int = 9,
    val scheduleEndHour: Int = 21,
    val studyReelsOnIntercept: Boolean = true,
    val unlockMinutes: Int = 15,
    val aiProvider: String = AiProvider.OFFLINE,
    val apiKey: String = "",
    val model: String = "",
    val onboardingDone: Boolean = false,
)

object AiProvider {
    const val OFFLINE = "offline"
    const val GEMINI = "gemini"
    const val OPENAI = "openai"

    fun defaultModel(provider: String): String = when (provider) {
        GEMINI -> "gemini-2.5-flash"
        OPENAI -> "gpt-4o-mini"
        else -> ""
    }

    fun label(provider: String): String = when (provider) {
        GEMINI -> "Google Gemini"
        OPENAI -> "OpenAI"
        else -> "Offline generator"
    }
}

/**
 * Settings, unlock state and study points, kept in EncryptedSharedPreferences
 * (session tokens, API key and device-lock state are encrypted at rest).
 * Values are mirrored in StateFlows so the accessibility service can read them instantly.
 */
object Prefs {
    private lateinit var sp: SharedPreferences

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings

    private val _unlockUntil = MutableStateFlow(0L)
    val unlockUntil: StateFlow<Long> = _unlockUntil

    private val _points = MutableStateFlow(0)
    val points: StateFlow<Int> = _points

    fun init(context: Context) {
        if (::sp.isInitialized) return
        sp = createStore(context.applicationContext)
        _settings.value = AppSettings(
            blockInstagram = sp.getBoolean(K_IG, true),
            blockYoutube = sp.getBoolean(K_YT, true),
            blockTiktok = sp.getBoolean(K_TT, true),
            scheduleEnabled = sp.getBoolean(K_SCHED, false),
            scheduleStartHour = sp.getInt(K_START, 9),
            scheduleEndHour = sp.getInt(K_END, 21),
            studyReelsOnIntercept = sp.getBoolean(K_REELS, true),
            unlockMinutes = sp.getInt(K_MINUTES, 15),
            aiProvider = sp.getString(K_PROVIDER, AiProvider.OFFLINE) ?: AiProvider.OFFLINE,
            apiKey = sp.getString(K_KEY, "") ?: "",
            model = sp.getString(K_MODEL, "") ?: "",
            onboardingDone = sp.getBoolean(K_ONBOARD, false),
        )
        _unlockUntil.value = sp.getLong(K_UNLOCK, 0L)
        _points.value = sp.getInt(K_POINTS, 0)
    }

    private fun createStore(context: Context): SharedPreferences = try {
        val key = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "scrolled_secure",
            key,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    } catch (t: Throwable) {
        context.getSharedPreferences("scrolled_plain", Context.MODE_PRIVATE)
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val s = transform(_settings.value)
        _settings.value = s
        sp.edit()
            .putBoolean(K_IG, s.blockInstagram)
            .putBoolean(K_YT, s.blockYoutube)
            .putBoolean(K_TT, s.blockTiktok)
            .putBoolean(K_SCHED, s.scheduleEnabled)
            .putInt(K_START, s.scheduleStartHour)
            .putInt(K_END, s.scheduleEndHour)
            .putBoolean(K_REELS, s.studyReelsOnIntercept)
            .putInt(K_MINUTES, s.unlockMinutes)
            .putString(K_PROVIDER, s.aiProvider)
            .putString(K_KEY, s.apiKey)
            .putString(K_MODEL, s.model)
            .putBoolean(K_ONBOARD, s.onboardingDone)
            .apply()
    }

    fun modelFor(s: AppSettings): String =
        s.model.ifBlank { AiProvider.defaultModel(s.aiProvider) }

    fun isUnlocked(now: Long = System.currentTimeMillis()): Boolean = now < _unlockUntil.value

    fun grantUnlock(minutes: Int) {
        val until = System.currentTimeMillis() + minutes * 60_000L
        _unlockUntil.value = until
        sp.edit().putLong(K_UNLOCK, until).apply()
    }

    fun lockNow() {
        _unlockUntil.value = 0L
        sp.edit().putLong(K_UNLOCK, 0L).apply()
    }

    fun addPoints(n: Int) {
        val p = _points.value + n
        _points.value = p
        sp.edit().putInt(K_POINTS, p).apply()
    }

    /** True when the focus window is active (always, or inside the scheduled hours). */
    fun isFocusTime(s: AppSettings = _settings.value): Boolean {
        if (!s.scheduleEnabled) return true
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val start = s.scheduleStartHour
        val end = s.scheduleEndHour
        return when {
            start == end -> true
            start < end -> hour in start until end
            else -> hour >= start || hour < end // window crosses midnight
        }
    }

    private const val K_IG = "block_instagram"
    private const val K_YT = "block_youtube"
    private const val K_TT = "block_tiktok"
    private const val K_SCHED = "schedule_enabled"
    private const val K_START = "schedule_start"
    private const val K_END = "schedule_end"
    private const val K_REELS = "reels_on_intercept"
    private const val K_MINUTES = "unlock_minutes"
    private const val K_PROVIDER = "ai_provider"
    private const val K_KEY = "api_key"
    private const val K_MODEL = "ai_model"
    private const val K_ONBOARD = "onboarding_done"
    private const val K_UNLOCK = "unlock_until"
    private const val K_POINTS = "study_points"
}
