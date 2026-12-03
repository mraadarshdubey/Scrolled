package com.scrolled.app.shield

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.scrolled.app.data.Prefs
import com.scrolled.app.service.LiteGuardService
import com.scrolled.app.util.Permissions

/**
 * Lite build: no Accessibility, so it installs from a browser even where Play Protect blocks
 * sideloaded accessibility apps. Guards whole apps using Usage access + "Display over other apps".
 */
object Shield {
    const val IS_LITE = true
    const val SETUP_TITLE = "Display over other apps"
    const val SETUP_SUBTITLE = "Required, with Usage access. Lets ScrollEd show the lock card over Instagram, YouTube and TikTok."
    const val OFF_MESSAGE = "Allow \"Display over other apps\" and Usage access so ScrollEd can lock short-video apps during focus time."
    const val DISCLOSURE =
        "ScrollEd Lite checks only which app is open (Usage access) and draws the lock card on top " +
            "(Display over other apps). It never sees what is on screen, reads no messages, and sends nothing " +
            "off your phone. Lite locks the whole app during focus time, with a short \"Just checking DMs\" pass when you need it. The full ScrollEd build can pause " +
            "only Reels/Shorts but needs Accessibility."

    fun isReady(context: Context): Boolean =
        Settings.canDrawOverlays(context) && Permissions.hasUsageAccess(context)

    fun openSetup(context: Context) {
        if (!Settings.canDrawOverlays(context)) {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } else {
            Permissions.openUsageSettings(context)
        }
    }

    const val HAS_BATTERY_STEP = true

    /** One-line live status for Settings, e.g. "Running · last app: Instagram". */
    fun status(context: Context): String {
        if (!isReady(context)) return "Waiting for permissions"
        if (!LiteGuardService.running) return "Not running — tap to start"
        val seen = LiteGuardService.lastSeen?.let { com.scrolled.app.util.Targets.labelOf(it) }
        val fresh = System.currentTimeMillis() - LiteGuardService.lastTick < 15_000
        return when {
            !fresh -> "Paused by the system — check battery settings"
            seen == null -> "Running · waiting for the first app switch"
            else -> "Running · last app seen: $seen"
        }
    }

    fun isBatteryUnrestricted(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    @android.annotation.SuppressLint("BatteryLife")
    fun openBatterySettings(context: Context) {
        val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(direct)
        } catch (_: Exception) {
            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    /** Starts the foreground shield service when its permissions are in place. */
    fun ensureRunning(context: Context) {
        if (!isReady(context) || !Prefs.settings.value.onboardingDone) return
        try {
            ContextCompat.startForegroundService(context, Intent(context, LiteGuardService::class.java))
        } catch (_: Exception) {
            // Background start not allowed right now; it will start next time the app opens.
        }
    }
}
