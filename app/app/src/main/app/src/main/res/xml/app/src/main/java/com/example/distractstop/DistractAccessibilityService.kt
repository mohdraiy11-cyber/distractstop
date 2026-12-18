package com.example.distractstop

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DistractAccessibilityService : AccessibilityService() {

    private var lastBlockTimeMs = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val prefs = getSharedPreferences("distract_stop_prefs", Context.MODE_PRIVATE)
        val shieldEnabled = prefs.getBoolean("shield_enabled", true)
        val examLockEnabled = prefs.getBoolean("exam_lock_enabled", false)
        val examEndDate = prefs.getString("exam_end_date", "2027-02-28") ?: "2027-02-28"
        val examActive = examLockEnabled && isDateOnOrBefore(examEndDate)

        if (!shieldEnabled && !examActive) return

        val root = rootInActiveWindow ?: return
        val pkg = event?.packageName?.toString() ?: root.packageName?.toString() ?: return

        val blockYtShorts = prefs.getBoolean("block_yt_shorts", true)
        val blockIgReels = prefs.getBoolean("block_ig_reels", true)
        val blockChrome = prefs.getBoolean("block_chrome", false)
        val blockAdultBrowser = prefs.getBoolean("block_adult_browser", true)

        val shouldBlock = when (pkg) {
            "com.android.chrome" -> blockChrome || (blockAdultBrowser && hasBlockedBrowserText(root))
            "com.instagram.android" -> blockIgReels && hasInstagramReels(root)
            "com.google.android.youtube" -> blockYtShorts && hasYouTubeShorts(root)
            else -> false
        }

        if (shouldBlock) {
            val now = System.currentTimeMillis()
            if (now - lastBlockTimeMs > 1200L) {
                lastBlockTimeMs = now
                val currentCount = prefs.getInt("blocked_count", 0)
                prefs.edit().putInt("blocked_count", currentCount + 1).apply()
                goHome()
            }
        }
    }

    private fun hasYouTubeShorts(root: android.view.accessibility.AccessibilityNodeInfo): Boolean {
        val ids = listOf(
            "com.google.android.youtube:id/reel_player_page_container",
            "com.google.android.youtube:id/shorts_player"
        )
        return ids.any { root.findAccessibilityNodeInfosByViewId(it).isNotEmpty() }
    }

    private fun hasInstagramReels(root: android.view.accessibility.AccessibilityNodeInfo): Boolean {
        val ids = listOf(
            "com.instagram.android:id/clips_video_container",
            "com.instagram.android:id/reel_viewer_root"
        )
        return ids.any { root.findAccessibilityNodeInfosByViewId(it).isNotEmpty() }
    }

    private fun hasBlockedBrowserText(root: android.view.accessibility.AccessibilityNodeInfo): Boolean {
        val keywords = listOf("porn", "xxx", "nsfw", "xvideos", "xnxx")
        val text = root.text?.toString()?.lowercase(Locale.getDefault()) ?: ""
        return keywords.any { text.contains(it) }
    }

    private fun isDateOnOrBefore(endDateStr: String): Boolean {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val endDate = sdf.parse(endDateStr) ?: return false
            val today = sdf.parse(sdf.format(Date())) ?: return false
            !today.after(endDate)
        } catch (_: Exception) {
            false
        }
    }

    private fun goHome() {
        performGlobalAction(GLOBAL_ACTION_HOME)
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
    }

    override fun onInterrupt() = Unit
}
