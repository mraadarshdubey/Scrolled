package com.scrolled.app.service

import android.accessibilityservice.AccessibilityService
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.scrolled.app.data.Prefs
import com.scrolled.app.util.Targets

/**
 * Element-specific UI interception (full build): watches the view tree of short-video apps and
 * covers only the Reels / Shorts surfaces. DMs, profiles and search keep working.
 */
class ScrollGuardService : AccessibilityService() {

    private lateinit var overlay: ShieldOverlay
    private var lastCheck = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        Prefs.init(this)
        overlay = ShieldOverlay(
            context = this,
            windowType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            wholeApp = false,
            goBack = { performGlobalAction(GLOBAL_ACTION_BACK) },
        )
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        if (!::overlay.isInitialized) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return

        if (!ShieldRules.isTarget(pkg)) {
            // User moved to another app (launcher, chat app…): never leave the overlay behind.
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) overlay.hide()
            return
        }

        val now = System.currentTimeMillis()
        if (overlay.isSuppressed()) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && now - lastCheck < 300) return
        lastCheck = now

        if (!ShieldRules.shouldBlock(pkg)) {
            overlay.hide()
            return
        }

        val root = rootInActiveWindow ?: return
        if (root.packageName?.toString() != pkg) return

        if (isShortFormOnScreen(pkg, root)) {
            overlay.show(pkg)
        } else if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            overlay.hide()
        }
    }

    private fun isShortFormOnScreen(pkg: String, root: AccessibilityNodeInfo): Boolean = when {
        pkg in Targets.TIKTOK -> true // the whole TikTok feed is short-form video
        pkg == Targets.INSTAGRAM ->
            hasAnyId(root, pkg, INSTAGRAM_REEL_IDS) || isTabSelected(root, pkg, "clips_tab")
        pkg == Targets.YOUTUBE -> hasAnyId(root, pkg, YOUTUBE_SHORTS_IDS)
        else -> false
    }

    private fun hasAnyId(root: AccessibilityNodeInfo, pkg: String, ids: List<String>): Boolean =
        ids.any { id -> root.findAccessibilityNodeInfosByViewId("$pkg:id/$id").any { it.isVisibleToUser } }

    private fun isTabSelected(root: AccessibilityNodeInfo, pkg: String, id: String): Boolean =
        root.findAccessibilityNodeInfosByViewId("$pkg:id/$id").any { it.isSelected }

    override fun onInterrupt() {
        if (::overlay.isInitialized) overlay.hide()
    }

    override fun onDestroy() {
        if (::overlay.isInitialized) overlay.hide()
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
