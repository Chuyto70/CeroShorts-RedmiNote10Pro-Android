package com.ceroshorts.blocker

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.util.Calendar

/**
 * Servicio de Accesibilidad de CeroShorts optimizado para Redmi Note 10 Pro (MIUI 13/14).
 * Detecta los contenedores nativos de YouTube Shorts y ejecuta la expulsión inmediata.
 */
class ShortsBlockerService : AccessibilityService() {

    private var lastActionTimeMs: Long = 0L

    companion object {
        private const val MIN_ACTION_INTERVAL_MS = 450L
        private const val YOUTUBE_PKG = "com.google.android.youtube"
        private const val INSTAGRAM_PKG = "com.instagram.android"
        private val TIKTOK_PKGS = setOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")
        private val SETTINGS_PKGS = setOf("com.android.settings", "com.miui.securitycenter")

        private val YOUTUBE_SHORTS_IDS = listOf(
            "com.google.android.youtube:id/reel_recycler",
            "com.google.android.youtube:id/reel_watch_fragment_root",
            "com.google.android.youtube:id/reel_player_page_container",
            "com.google.android.youtube:id/reel_progress_bar",
            "com.google.android.youtube:id/shorts_player_container",
            "com.google.android.youtube:id/reel_shelf",
            "com.google.android.youtube:id/shorts_shelf"
        )

        private val INSTAGRAM_REELS_IDS = listOf(
            "com.instagram.android:id/clips_viewer_view_pager",
            "com.instagram.android:id/clips_video_container"
        )
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (!isWithinBlockingSchedule()) return

        val root = rootInActiveWindow ?: return

        try {
            when {
                pkg == YOUTUBE_PKG -> handleYouTube(root)
                // Bloqueo de Instagram Reels desactivado en tu configuración
                // Bloqueo de TikTok desactivado en tu configuración
                pkg in SETTINGS_PKGS -> handleMiuiSettingsGuard(root)
            }
        } finally {
            // Limpieza segura en Android 12/13 (Redmi Note 10 Pro)
        }
    }

    private fun handleYouTube(root: AccessibilityNodeInfo) {
        // 1. Detectar reproductor activo o estante de Shorts por View ID nativo
        for (viewId in YOUTUBE_SHORTS_IDS) {
            val matches = root.findAccessibilityNodeInfosByViewId(viewId)
            if (!matches.isNullOrEmpty()) {
                triggerBlock("YouTube Shorts ($viewId)")
                return
            }
        }

        // 2. Detectar si el usuario tocó la pestaña inferior "Shorts"
        val shortsTabNodes = root.findAccessibilityNodeInfosByText("Shorts")
        if (!shortsTabNodes.isNullOrEmpty()) {
            for (node in shortsTabNodes) {
                val desc = node.contentDescription?.toString()?.lowercase() ?: ""
                val isSelectedTab = node.isSelected && (desc.contains("shorts") || node.text?.toString()?.equals("Shorts", ignoreCase = true) == true)
                if (isSelectedTab) {
                    triggerBlock("Pestaña YouTube Shorts")
                    return
                }
            }
        }
    }

    

    private fun handleMiuiSettingsGuard(root: AccessibilityNodeInfo) {
        val prefs = getSharedPreferences("ceroshorts_prefs", Context.MODE_PRIVATE)
        val unlockedUntil = prefs.getLong("strict_unlocked_until", 0L)
        if (System.currentTimeMillis() < unlockedUntil) return

        val guardNodes = root.findAccessibilityNodeInfosByText("CeroShorts")
        val dangerNodes = (root.findAccessibilityNodeInfosByText("Desinstalar") ?: emptyList()) +
            (root.findAccessibilityNodeInfosByText("Forzar detención") ?: emptyList()) +
            (root.findAccessibilityNodeInfosByText("Usar CeroShorts") ?: emptyList())

        if (!guardNodes.isNullOrEmpty() && dangerNodes.isNotEmpty()) {
            performGlobalAction(GLOBAL_ACTION_HOME)
        }
    }

    private fun triggerBlock(source: String) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastActionTimeMs < MIN_ACTION_INTERVAL_MS) return
        lastActionTimeMs = now

        incrementBlockedCounter()

        when ("BACK") {
            "HOME" -> {
                performGlobalAction(GLOBAL_ACTION_HOME)
            }
            "OVERLAY" -> {
                performGlobalAction(GLOBAL_ACTION_BACK)
                val intent = Intent(this, BlockedActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    putExtra("BLOCK_SOURCE", source)
                    putExtra("PERSONAL_WHY", "Quiero recuperar mi atención, dejar de perder horas en scroll infinito y dormir mejor.")
                }
                startActivity(intent)
            }
            else -> {
                // Acción por defecto: salir inmediatamente de la pantalla de Shorts
                performGlobalAction(GLOBAL_ACTION_BACK)
            }
        }
    }

    private fun isWithinBlockingSchedule(): Boolean {
        return true // Bloqueo permanente 24/7 activo
    }

    private fun incrementBlockedCounter() {
        val prefs = getSharedPreferences("ceroshorts_prefs", Context.MODE_PRIVATE)
        val current = prefs.getInt("blocked_count", 0)
        prefs.edit().putInt("blocked_count", current + 1).apply()
    }

    override fun onInterrupt() {
        // Requerido por AccessibilityService
    }
}
