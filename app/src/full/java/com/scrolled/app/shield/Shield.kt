package com.scrolled.app.shield

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.scrolled.app.service.ScrollGuardService

/** Full build: selective Reels/Shorts blocking through an AccessibilityService. */
object Shield {
    const val IS_LITE = false
    const val SETUP_TITLE = "Reels Shield (Accessibility)"
    const val SETUP_SUBTITLE = "Required. Detects when a Reels/Shorts feed is on screen so only that part is paused."
    const val OFF_MESSAGE = "Turn on the ScrollEd Reels Shield in Accessibility settings so Reels and Shorts can be paused."
    const val DISCLOSURE =
        "The Reels Shield looks only at the layout IDs of Instagram, YouTube and TikTok screens to recognise " +
            "a short-video feed. It never reads messages, passwords or anything you type, stores nothing from " +
            "the screen, and sends nothing off your phone. In Accessibility settings, open " +
            "\"Installed apps\" → \"ScrollEd Reels Shield\" and switch it on. If it is greyed out, open " +
            "App info → ⋮ → \"Allow restricted settings\" first."

    fun isReady(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val me = ComponentName(context, ScrollGuardService::class.java)
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    fun openSetup(context: Context) {
        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    const val HAS_BATTERY_STEP = false

    fun status(context: Context): String = if (isReady(context)) "Running" else "Off — tap to turn on"

    fun isBatteryUnrestricted(context: Context): Boolean = true

    fun openBatterySettings(context: Context) = Unit

    /** The accessibility service is started by the system; nothing to do. */
    fun ensureRunning(context: Context) = Unit
}
