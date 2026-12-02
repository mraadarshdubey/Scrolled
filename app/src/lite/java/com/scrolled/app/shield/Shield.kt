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
            "off your phone. Lite locks the whole app during focus time; the full ScrollEd build can pause " +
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
