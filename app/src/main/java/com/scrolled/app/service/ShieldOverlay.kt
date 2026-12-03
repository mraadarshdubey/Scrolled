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
import android.widget.Toast
import androidx.core.content.res.ResourcesCompat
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
        return appEnabled && !Prefs.isUnlocked() && !Prefs.isQuickPassActive(pkg) && Prefs.isFocusTime(s)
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
            pkg in Targets.TIKTOK -> "TikTok"
            else -> "Reels"
        }
        val minutes = Prefs.settings.value.unlockMinutes

        val root = FrameLayout(context).apply {
            setBackgroundColor(Color.parseColor("#F5121110"))
            isClickable = true // swallow touches so the feed underneath can't be scrolled
        }
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.START
            setPadding(dp(28), dp(24), dp(28), dp(24))
        }
        val badge = FrameLayout(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#FFE0482D"))
            }
            addView(
                ImageView(context).apply { setImageResource(R.drawable.ic_shield) },
                FrameLayout.LayoutParams(dp(30), dp(30), Gravity.CENTER),
            )
        }
        column.addView(badge, LinearLayout.LayoutParams(dp(56), dp(56)).apply { bottomMargin = dp(28) })
        column.addView(text("PAUSED BY SCROLLED", 11f, Color.parseColor("#FFA59E90"), font = textFontBold).apply {
            letterSpacing = 0.12f
        })
        column.addView(text("$feed can wait.", 36f, Color.parseColor("#FFEDE7DC"), font = displayFont).apply {
            setPadding(0, dp(8), 0, 0)
            letterSpacing = -0.02f
        })
        val sub = if (wholeApp) {
            "It's focus time, so $label is on hold. Show you've studied and it opens right back up."
        } else if (pkg in Targets.TIKTOK) {
            "TikTok's feed is all short video, so it's on hold until you've studied."
        } else {
            "Only $feed is on hold — your chats and profile in $label still work."
        }
        column.addView(text(sub, 16f, Color.parseColor("#FFB9B2A5")).apply { setPadding(0, dp(12), 0, dp(32)) })
        column.addView(button("Scan notes · earn $minutes min", filled = true) { leave { openApp(MainActivity.ROUTE_SCAN) } })
        if (wholeApp && Prefs.settings.value.quickPassEnabled) {
            val left = Prefs.quickPassesLeftToday()
            val mins = Prefs.settings.value.quickPassMinutes
            if (left > 0) {
                val what = if (pkg == Targets.INSTAGRAM) "Just checking DMs" else "Quick check"
                column.addView(button("$what · $mins min  ($left left today)", filled = false) {
                    val granted = Prefs.useQuickPass(pkg)
                    if (granted > 0) {
                        suppressUntil = System.currentTimeMillis() + 1500
                        hide()
                        Toast.makeText(
                            context,
                            "$label is open for $granted min. Closing it ends the pass.",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                })
            } else {
                column.addView(text("No quick checks left today — they reset at midnight.", 13f, Color.parseColor("#FF8A8377")).apply {
                    setPadding(0, dp(12), 0, 0)
                })
            }
        }
        if (Prefs.settings.value.studyReelsOnIntercept) {
            column.addView(button("Watch Study Reels instead", filled = false) { leave { openApp(MainActivity.ROUTE_REELS) } })
        }
        column.addView(text(if (wholeApp) "Not now — close $label" else "Not now — go back", 14f, Color.parseColor("#FFA59E90"), font = textFontMedium).apply {
            setPadding(0, dp(20), dp(16), dp(8))
            setOnClickListener { leave() }
        })
        root.addView(
            column,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER),
        )
        return root
    }

    private val displayFont: Typeface? by lazy { font(R.font.fraunces_semibold) }
    private val textFont: Typeface? by lazy { font(R.font.figtree_regular) }
    private val textFontMedium: Typeface? by lazy { font(R.font.figtree_medium) }
    private val textFontBold: Typeface? by lazy { font(R.font.figtree_bold) }

    private fun font(id: Int): Typeface? = try {
        ResourcesCompat.getFont(context, id)
    } catch (_: Exception) {
        null
    }

    private fun text(value: String, sizeSp: Float, color: Int, font: Typeface? = textFont) = TextView(context).apply {
        text = value
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        setTextColor(color)
        gravity = Gravity.START
        if (font != null) typeface = font
        setLineSpacing(0f, 1.12f)
    }

    private fun button(label: String, filled: Boolean, onClick: () -> Unit) = TextView(context).apply {
        text = label
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        textFontBold?.let { typeface = it }
        gravity = Gravity.CENTER
        setTextColor(if (filled) Color.parseColor("#FFFFF8F3") else Color.parseColor("#FFEDE7DC"))
        background = GradientDrawable().apply {
            cornerRadius = dp(14).toFloat()
            if (filled) {
                setColor(Color.parseColor("#FFE0482D"))
            } else {
                setColor(Color.TRANSPARENT)
                setStroke(dp(1), Color.parseColor("#FF575146"))
            }
        }
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56)).apply { topMargin = dp(12) }
        setOnClickListener { onClick() }
    }

    private fun dp(v: Int): Int = (v * context.resources.displayMetrics.density).toInt()
}
