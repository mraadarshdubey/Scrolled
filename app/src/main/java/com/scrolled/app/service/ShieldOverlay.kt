package com.scrolled.app.service

import android.content.Context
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
import kotlinx.coroutines.launch

/** Which apps/feeds are guarded right now, shared by both shield implementations. */
object ShieldRules {
    fun isTarget(pkg: String): Boolean =
        pkg == Targets.INSTAGRAM || pkg == Targets.YOUTUBE || pkg in Targets.TIKTOK

    fun shouldBlock(pkg: String): Boolean {
        val s = Prefs.settings.value
        val appEnabled = when {
            pkg == Targets.INSTAGRAM -> s.blockInstagram
            pkg == Targets.YOUTUBE -> s.blockYoutube
            pkg in Targets.TIKTOK -> s.blockTiktok
            else -> false
        }
        return appEnabled && !Prefs.isUnlocked() && Prefs.isFocusTime(s)
    }
}

/**
 * Full-screen lock card drawn over a guarded feed with WindowManager.
 * [windowType] is TYPE_ACCESSIBILITY_OVERLAY (full build) or TYPE_APPLICATION_OVERLAY (Lite build).
 * [goBack] leaves the feed: a Back press in the full build, the home screen in Lite.
 */
class ShieldOverlay(
    private val context: Context,
    private val windowType: Int,
    private val wholeApp: Boolean,
    private val goBack: () -> Unit,
) {
    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val main = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var view: View? = null
    private var suppressUntil = 0L

    val isShowing: Boolean get() = view != null
    fun isSuppressed(): Boolean = System.currentTimeMillis() < suppressUntil

    fun show(pkg: String) {
        if (view != null || isSuppressed()) return
        val v = build(pkg)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            windowType,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        )
        try {
            wm.addView(v, params)
            view = v
            v.alpha = 0f
            v.animate().alpha(1f).setDuration(180).start()
            scope.launch {
                AppDatabase.get(context).dao()
                    .insertBlockEvent(BlockEventEntity(packageName = pkg, createdAt = System.currentTimeMillis()))
            }
        } catch (e: Exception) {
            view = null
        }
    }

    fun hide() {
        val v = view ?: return
        view = null
        main.post {
            try {
                wm.removeView(v)
            } catch (_: Exception) {
            }
        }
    }

    private fun leave(then: (() -> Unit)? = null) {
        suppressUntil = System.currentTimeMillis() + 2000
        hide()
        goBack()
        then?.let { main.postDelayed(it, 200) }
    }

    private fun openApp(route: String) {
        context.startActivity(
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(MainActivity.EXTRA_ROUTE, route)
        )
    }

    private fun build(pkg: String): View {
        val label = Targets.labelOf(pkg)
        val feed = when {
            wholeApp -> label
            pkg == Targets.YOUTUBE -> "Shorts"
            pkg in Targets.TIKTOK -> "the For You feed"
            else -> "Reels"
        }
        val minutes = Prefs.settings.value.unlockMinutes

        val root = FrameLayout(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#F21B1240"), Color.parseColor("#F70E0B1A"), Color.parseColor("#F2082F2B")),
            )
            isClickable = true // swallow touches so the feed underneath can't be scrolled
        }
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(28), dp(24), dp(28), dp(24))
        }
        val badge = FrameLayout(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                colors = intArrayOf(Color.parseColor("#FF6C4DF6"), Color.parseColor("#FF14B8A6"))
                gradientType = GradientDrawable.LINEAR_GRADIENT
            }
            addView(
                ImageView(context).apply { setImageResource(R.drawable.ic_shield) },
                FrameLayout.LayoutParams(dp(44), dp(44), Gravity.CENTER),
            )
        }
        column.addView(badge, LinearLayout.LayoutParams(dp(88), dp(88)).apply { bottomMargin = dp(24) })
        column.addView(text("$feed paused", 28f, Color.WHITE, bold = true))
        val sub = if (wholeApp) {
            "ScrollEd is guarding $label during your focus time. Earn time by proving you studied."
        } else {
            "ScrollEd is guarding $label. Your chats and profile still work — only $feed is locked."
        }
        column.addView(text(sub, 15f, Color.parseColor("#CCD9D4F2")).apply { setPadding(0, dp(10), 0, dp(28)) })
        column.addView(button("Scan notes · earn $minutes min", filled = true) { leave { openApp(MainActivity.ROUTE_SCAN) } })
        if (Prefs.settings.value.studyReelsOnIntercept) {
            column.addView(button("Watch Study Reels instead", filled = false) { leave { openApp(MainActivity.ROUTE_REELS) } })
        }
        column.addView(text(if (wholeApp) "Not now — close $label" else "Not now — go back", 14f, Color.parseColor("#B3FFFFFF")).apply {
            setPadding(dp(16), dp(18), dp(16), dp(8))
            setOnClickListener { leave() }
        })
        root.addView(
            column,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER),
        )
        return root
    }

    private fun text(value: String, sizeSp: Float, color: Int, bold: Boolean = false) = TextView(context).apply {
        text = value
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        setTextColor(color)
        gravity = Gravity.CENTER
        if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
        setLineSpacing(0f, 1.15f)
    }

    private fun button(label: String, filled: Boolean, onClick: () -> Unit) = TextView(context).apply {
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
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56)).apply { topMargin = dp(12) }
        setOnClickListener { onClick() }
    }

    private fun dp(v: Int): Int = (v * context.resources.displayMetrics.density).toInt()
}
