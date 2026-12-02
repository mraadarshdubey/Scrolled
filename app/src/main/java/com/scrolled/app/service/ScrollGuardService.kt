package com.scrolled.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.scrolled.app.MainActivity
import com.scrolled.app.R
import com.scrolled.app.data.AppDatabase
import com.scrolled.app.data.BlockEventEntity
import com.scrolled.app.data.Prefs
import com.scrolled.app.util.Targets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Element-specific UI interception: watches the view tree of short-video apps and covers only
 * the Reels / Shorts surfaces with a lock overlay. DMs, profiles and search keep working.
 */
class ScrollGuardService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val main = Handler(Looper.getMainLooper())
    private lateinit var windowManager: WindowManager

    private var overlay: View? = null
    private var lastCheck = 0L
    private var suppressUntil = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        Prefs.init(this)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return

        val isTarget = pkg == Targets.INSTAGRAM || pkg == Targets.YOUTUBE || pkg in Targets.TIKTOK
        if (!isTarget) {
            // User moved to another app (launcher, chat app…): never leave the overlay behind.
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) hideOverlay()
            return
        }

        val now = System.currentTimeMillis()
        if (now < suppressUntil) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && now - lastCheck < 300) return
        lastCheck = now

        if (!shouldBlock(pkg)) {
            hideOverlay()
            return
        }

        val root = rootInActiveWindow ?: return
        if (root.packageName?.toString() != pkg) return

        if (isShortFormOnScreen(pkg, root)) {
            showOverlay(pkg)
        } else if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            hideOverlay()
        }
    }

    private fun shouldBlock(pkg: String): Boolean {
        val s = Prefs.settings.value
        val appEnabled = when {
            pkg == Targets.INSTAGRAM -> s.blockInstagram
            pkg == Targets.YOUTUBE -> s.blockYoutube
            pkg in Targets.TIKTOK -> s.blockTiktok
            else -> false
        }
        return appEnabled && !Prefs.isUnlocked() && Prefs.isFocusTime(s)
    }

    private fun isShortFormOnScreen(pkg: String, root: AccessibilityNodeInfo): Boolean = when {
        pkg in Targets.TIKTOK -> true // the whole TikTok feed is short-form video
        pkg == Targets.INSTAGRAM ->
            hasAnyId(root, pkg, INSTAGRAM_REEL_IDS) || isTabSelected(root, pkg, "clips_tab")
        pkg == Targets.YOUTUBE ->
            hasAnyId(root, pkg, YOUTUBE_SHORTS_IDS)
        else -> false
    }

    private fun hasAnyId(root: AccessibilityNodeInfo, pkg: String, ids: List<String>): Boolean =
        ids.any { id ->
            root.findAccessibilityNodeInfosByViewId("$pkg:id/$id")
                .any { it.isVisibleToUser }
        }

    private fun isTabSelected(root: AccessibilityNodeInfo, pkg: String, id: String): Boolean =
        root.findAccessibilityNodeInfosByViewId("$pkg:id/$id").any { it.isSelected }

    // ---------------------------------------------------------------- overlay

    private fun showOverlay(pkg: String) {
        if (overlay != null) return
        val view = buildOverlay(pkg)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        )
        try {
            windowManager.addView(view, params)
            overlay = view
            view.alpha = 0f
            view.animate().alpha(1f).setDuration(180).start()
            scope.launch {
                AppDatabase.get(this@ScrollGuardService).dao()
                    .insertBlockEvent(BlockEventEntity(packageName = pkg, createdAt = System.currentTimeMillis()))
            }
        } catch (e: Exception) {
            overlay = null
        }
    }

    private fun hideOverlay() {
        val v = overlay ?: return
        overlay = null
        main.post {
            try {
                windowManager.removeView(v)
            } catch (_: Exception) {
            }
        }
    }

    private fun leave(then: (() -> Unit)? = null) {
        suppressUntil = System.currentTimeMillis() + 1500
        hideOverlay()
        performGlobalAction(GLOBAL_ACTION_BACK)
        then?.let { main.postDelayed(it, 150) }
    }

    private fun openApp(route: String) {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(MainActivity.EXTRA_ROUTE, route)
        )
    }

    private fun buildOverlay(pkg: String): View {
        val ctx = this
        val label = Targets.labelOf(pkg)
        val feed = when {
            pkg == Targets.YOUTUBE -> "Shorts"
            pkg in Targets.TIKTOK -> "the For You feed"
            else -> "Reels"
        }
        val minutes = Prefs.settings.value.unlockMinutes

        val root = FrameLayout(ctx).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#F21B1240"), Color.parseColor("#F70E0B1A"), Color.parseColor("#F2082F2B")),
            )
            isClickable = true // swallow touches so the feed underneath can't be scrolled
        }

        val column = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(28), dp(24), dp(28), dp(24))
        }

        val badge = FrameLayout(ctx).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                colors = intArrayOf(Color.parseColor("#FF6C4DF6"), Color.parseColor("#FF14B8A6"))
                gradientType = GradientDrawable.LINEAR_GRADIENT
            }
            addView(ImageView(ctx).apply { setImageResource(R.drawable.ic_shield) },
                FrameLayout.LayoutParams(dp(44), dp(44), Gravity.CENTER))
        }
        column.addView(badge, LinearLayout.LayoutParams(dp(88), dp(88)).apply { bottomMargin = dp(24) })

        column.addView(text("$feed paused", 28f, Color.WHITE, bold = true))
        column.addView(text(
            "ScrollEd is guarding $label. Your chats and profile still work — only $feed is locked.",
            15f, Color.parseColor("#CCD9D4F2"),
        ).apply { setPadding(0, dp(10), 0, dp(28)) })

        column.addView(button(
            "Scan notes · earn $minutes min",
            filled = true,
        ) { leave { openApp(MainActivity.ROUTE_SCAN) } })

        if (Prefs.settings.value.studyReelsOnIntercept) {
            column.addView(button("Watch Study Reels instead", filled = false) {
                leave { openApp(MainActivity.ROUTE_REELS) }
            })
        }

        column.addView(text("Not now — go back", 14f, Color.parseColor("#B3FFFFFF")).apply {
            setPadding(dp(16), dp(18), dp(16), dp(8))
            setOnClickListener { leave() }
        })

        root.addView(column, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER,
        ))
        return root
    }

    private fun text(value: String, sizeSp: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = value
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        setTextColor(color)
        gravity = Gravity.CENTER
        if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
        setLineSpacing(0f, 1.15f)
    }

    private fun button(label: String, filled: Boolean, onClick: () -> Unit) = TextView(this).apply {
        text = label
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        gravity = Gravity.CENTER
        setTextColor(if (filled) Color.WHITE else Color.parseColor("#FFE6E0FF"))
        background = GradientDrawable().apply {
            cornerRadius = dp(18).toFloat()
            if (filled) {
                orientation = GradientDrawable.Orientation.LEFT_RIGHT
                colors = intArrayOf(Color.parseColor("#FF6C4DF6"), Color.parseColor("#FF8B5CF6"))
            } else {
                setColor(Color.parseColor("#22FFFFFF"))
                setStroke(dp(1), Color.parseColor("#44FFFFFF"))
            }
        }
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56)).apply {
            topMargin = dp(12)
        }
        setOnClickListener { onClick() }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onInterrupt() = hideOverlay()

    override fun onDestroy() {
        hideOverlay()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private val INSTAGRAM_REEL_IDS = listOf(
            "clips_viewer_view_pager",
            "clips_viewer_container",
            "clips_video_container",
            "reel_viewer_media_container",
        )
        private val YOUTUBE_SHORTS_IDS = listOf(
            "reel_recycler",
            "reel_player_page_container",
            "reel_watch_player",
            "shorts_container",
        )
    }
}
