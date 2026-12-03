package com.scrolled.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.scrolled.app.MainActivity
import com.scrolled.app.R
import com.scrolled.app.data.Prefs
import com.scrolled.app.shield.Shield

/**
 * Lite build: no Accessibility. Polls UsageStatsManager events once a second to learn which app
 * is in the foreground and covers guarded apps with a "Display over other apps" overlay.
 */
class LiteGuardService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var overlay: ShieldOverlay
    private lateinit var usm: UsageStatsManager
    private lateinit var power: PowerManager
    /** Events older than this are ignored (set when the user leaves a guarded app via the overlay). */
    private var ignoreBefore = 0L
    private var foreground: String? = null

    private val tick = object : Runnable {
        override fun run() {
            try {
                check()
            } catch (_: Exception) {
            }
            handler.postDelayed(this, if (power.isInteractive) 800L else 5000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        power = getSystemService(Context.POWER_SERVICE) as PowerManager
        overlay = ShieldOverlay(
            context = this,
            windowType = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            wholeApp = true,
            goBack = {
                // We just sent the user away from the guarded app: forget it until a newer event arrives.
                foreground = null
                ignoreBefore = System.currentTimeMillis()
                startActivity(
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            },
        )
        running = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground()
        handler.removeCallbacks(tick)
        handler.post(tick)
        return START_STICKY
    }

    private fun startAsForeground() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Reels Shield", NotificationManager.IMPORTANCE_MIN).apply {
                    description = "Keeps the ScrollEd Lite shield running"
                    setShowBadge(false)
                }
            )
        }
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_shield)
            .setContentTitle("ScrollEd shield is on")
            .setContentText("Short-video apps are guarded during focus time")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setContentIntent(open)
            .build()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
    }

    private fun check() {
        if (!power.isInteractive) {
            overlay.hide()
            return
        }
        val now = System.currentTimeMillis()
        lastTick = now
        // Usage events are often written a second or two late, with their original timestamp.
        // Re-reading a sliding window (instead of "since last tick") makes sure none are missed.
        val events = usm.queryEvents(maxOf(now - WINDOW_MS, ignoreBefore), now + 1_000)
        val e = UsageEvents.Event()
        var latestTime = -1L
        var latestPkg: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            if (e.eventType == UsageEvents.Event.ACTIVITY_RESUMED && e.timeStamp >= latestTime) {
                latestTime = e.timeStamp
                latestPkg = e.packageName
            }
        }
        if (latestPkg != null) foreground = latestPkg
        lastSeen = foreground

        val pkg = foreground ?: run {
            overlay.hide()
            return
        }
        // A quick-check pass only lives while the user stays in that app.
        Prefs.activeQuickPassPackage()?.let { passPkg ->
            if (pkg != passPkg && pkg != packageName && pkg != "android" && !pkg.startsWith("com.android.systemui")) Prefs.endQuickPass()
        }
        when {
            pkg == packageName -> overlay.hide()
            !ShieldRules.isTarget(pkg) -> overlay.hide()
            overlay.isSuppressed() -> Unit
            ShieldRules.shouldBlock(pkg) -> overlay.show(pkg)
            else -> overlay.hide()
        }
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacks(tick)
        overlay.hide()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL = "shield"
        private const val NOTIFICATION_ID = 42
        private const val WINDOW_MS = 10 * 60 * 1000L

        /** Diagnostics shown in Settings. */
        @Volatile var running = false
        @Volatile var lastSeen: String? = null
        @Volatile var lastTick = 0L
    }
}

/** Restarts the Lite shield after a reboot or app update. */
class ShieldBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Prefs.init(context)
        Shield.ensureRunning(context)
    }
}
