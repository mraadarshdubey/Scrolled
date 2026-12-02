package com.scrolled.app.util

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Process
import android.provider.Settings
import com.scrolled.app.service.ScrollGuardService
import java.security.MessageDigest
import java.util.Calendar
import java.util.TimeZone

data class TargetApp(val packageName: String, val label: String)

object Targets {
    const val INSTAGRAM = "com.instagram.android"
    const val YOUTUBE = "com.google.android.youtube"
    val TIKTOK = setOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go")

    val all = listOf(
        TargetApp(INSTAGRAM, "Instagram"),
        TargetApp(YOUTUBE, "YouTube"),
        TargetApp("com.zhiliaoapp.musically", "TikTok"),
        TargetApp("com.ss.android.ugc.trill", "TikTok"),
    )

    fun labelOf(pkg: String): String = all.firstOrNull { it.packageName == pkg }?.label ?: pkg
}

object Permissions {
    fun isAccessibilityEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val me = ComponentName(context, ScrollGuardService::class.java)
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    fun hasUsageAccess(context: Context): Boolean {
        val ops = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = ops.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openAccessibilitySettings(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openUsageSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            context.startActivity(
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openAppSettings(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

object UsageHelper {
    /** Foreground time today per short-video app label (merged across package variants). */
    fun todayUsage(context: Context): List<Pair<String, Long>> {
        if (!Permissions.hasUsageAccess(context)) return emptyList()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val stats = usm.queryAndAggregateUsageStats(TimeUtil.startOfToday(), System.currentTimeMillis())
        val byLabel = linkedMapOf<String, Long>()
        Targets.all.forEach { t ->
            val ms = stats[t.packageName]?.totalTimeInForeground ?: 0L
            byLabel[t.label] = (byLabel[t.label] ?: 0L) + ms
        }
        return byLabel.entries.map { it.key to it.value }.sortedByDescending { it.second }
    }
}

object TimeUtil {
    fun startOfToday(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun tzOffset(): Long = TimeZone.getDefault().getOffset(System.currentTimeMillis()).toLong()

    fun localDay(ms: Long = System.currentTimeMillis()): Long = (ms + tzOffset()) / 86_400_000L

    /** Consecutive days (ending today or yesterday) that have at least one passed quiz. */
    fun streak(daysDesc: List<Long>): Int {
        if (daysDesc.isEmpty()) return 0
        val today = localDay()
        var expected = if (daysDesc.first() == today) today else today - 1
        var count = 0
        for (d in daysDesc) {
            if (d == expected) {
                count++
                expected--
            } else if (d < expected) {
                break
            }
        }
        return count
    }

    fun formatDuration(ms: Long): String {
        val totalMin = ms / 60_000
        val h = totalMin / 60
        val m = totalMin % 60
        return if (h > 0) "${h}h ${m}m" else "${m}m"
    }

    fun formatCountdown(ms: Long): String {
        val s = (ms / 1000).coerceAtLeast(0)
        return "%02d:%02d".format(s / 60, s % 60)
    }
}

object Hashing {
    fun normalize(text: String): String =
        text.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

    fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray())
            .joinToString("") { "%02x".format(it) }
}
