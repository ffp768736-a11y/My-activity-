package com.example.core.navigation.dock

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.core.navigation.DockPinnedShortcut
import com.example.features.launcher.InstalledAppItem

@Immutable
sealed interface DockFeature {
    val id: String
    val category: String
    val title: String
    val subtitle: String
    val iconKey: String
    val accentHex: String
    val requiresPermissionHint: String?

    @Immutable
    data class InstalledApp(
        override val id: String,
        override val title: String,
        override val subtitle: String,
        val packageName: String,
        override val accentHex: String = "#38BDF8"
    ) : DockFeature {
        override val category: String = "Apps"
        override val iconKey: String = "app"
        override val requiresPermissionHint: String? = null
    }

    @Immutable
    data class PinnedWebsite(
        override val id: String,
        override val title: String,
        override val subtitle: String,
        val url: String,
        override val iconKey: String = "globe",
        override val accentHex: String = "#22D3EE"
    ) : DockFeature {
        override val category: String = "Websites"
        override val requiresPermissionHint: String? = null
    }

    @Immutable
    data class AiShortcut(
        override val id: String,
        override val title: String,
        override val subtitle: String,
        val actionKey: String,
        val url: String = "",
        val packageName: String = "",
        override val accentHex: String = "#A855F7"
    ) : DockFeature {
        override val category: String = "AI"
        override val iconKey: String = "ai"
        override val requiresPermissionHint: String? = null
    }

    @Immutable
    data class MusicControl(
        override val id: String,
        override val title: String,
        override val subtitle: String,
        val actionKey: String,
        override val iconKey: String = "music",
        override val accentHex: String = "#00F5FF"
    ) : DockFeature {
        override val category: String = "Music"
        override val requiresPermissionHint: String? = null
    }

    @Immutable
    data class QuickAction(
        override val id: String,
        override val title: String,
        override val subtitle: String,
        val actionKey: String,
        override val iconKey: String = "bolt",
        override val accentHex: String = "#FBBF24",
        override val requiresPermissionHint: String? = null
    ) : DockFeature {
        override val category: String = "Quick Actions"
    }

    @Immutable
    data class VisualEffect(
        override val id: String,
        override val title: String,
        override val subtitle: String,
        val effectKey: String,
        override val iconKey: String = "effect",
        override val accentHex: String = "#EC4899"
    ) : DockFeature {
        override val category: String = "Visual Effects"
        override val requiresPermissionHint: String? = null
    }

    @Immutable
    data class CustomControl(
        override val id: String,
        override val title: String,
        override val subtitle: String,
        val actionKey: String,
        override val iconKey: String = "tune",
        override val accentHex: String = "#34D399"
    ) : DockFeature {
        override val category: String = "Custom Controls"
        override val requiresPermissionHint: String? = null
    }

    fun toPinnedShortcut(): DockPinnedShortcut = when (this) {
        is InstalledApp -> DockPinnedShortcut(
            id = id, kind = "APP", title = title, subtitle = subtitle,
            iconKey = iconKey, targetPackage = packageName, accentHex = accentHex
        )
        is PinnedWebsite -> DockPinnedShortcut(
            id = id, kind = "WEBSITE", title = title, subtitle = subtitle,
            iconKey = iconKey, targetUrl = url, accentHex = accentHex
        )
        is AiShortcut -> DockPinnedShortcut(
            id = id, kind = "AI", title = title, subtitle = subtitle,
            iconKey = iconKey, targetPackage = packageName, targetUrl = url,
            actionKey = actionKey, accentHex = accentHex
        )
        is MusicControl -> DockPinnedShortcut(
            id = id, kind = "MUSIC", title = title, subtitle = subtitle,
            iconKey = iconKey, actionKey = actionKey, accentHex = accentHex
        )
        is QuickAction -> DockPinnedShortcut(
            id = id, kind = "QUICK_ACTION", title = title, subtitle = subtitle,
            iconKey = iconKey, actionKey = actionKey, accentHex = accentHex
        )
        is VisualEffect -> DockPinnedShortcut(
            id = id, kind = "VISUAL_EFFECT", title = title, subtitle = subtitle,
            iconKey = iconKey, actionKey = effectKey, accentHex = accentHex
        )
        is CustomControl -> DockPinnedShortcut(
            id = id, kind = "CUSTOM", title = title, subtitle = subtitle,
            iconKey = iconKey, actionKey = actionKey, accentHex = accentHex
        )
    }
}

object DockFeatureRegistry {

    val BUILT_IN_FEATURES: List<DockFeature> = listOf(
        DockFeature.AiShortcut(
            id = "dock_ai_day",
            title = "AI Coach",
            subtitle = "Ask Gemini AI to analyze your day",
            actionKey = "ai_day"
        ),
        DockFeature.AiShortcut(
            id = "dock_ai_chatgpt",
            title = "ChatGPT",
            subtitle = "Quick-launch ChatGPT app or web",
            actionKey = "open_url_or_pkg",
            url = "https://chatgpt.com",
            packageName = "com.openai.chatgpt"
        ),
        DockFeature.AiShortcut(
            id = "dock_ai_perplexity",
            title = "Perplexity",
            subtitle = "Quick-launch Perplexity AI search",
            actionKey = "open_url_or_pkg",
            url = "https://www.perplexity.ai",
            packageName = "ai.perplexity.app.android"
        ),
        DockFeature.MusicControl(
            id = "dock_music_play",
            title = "Play/Pause",
            subtitle = "Toggle internal or active audio playback",
            actionKey = "music_toggle_play",
            iconKey = "play"
        ),
        DockFeature.MusicControl(
            id = "dock_music_next",
            title = "Next Track",
            subtitle = "Skip to next song in queue",
            actionKey = "music_next",
            iconKey = "next"
        ),
        DockFeature.MusicControl(
            id = "dock_music_eq",
            title = "Equalizer",
            subtitle = "Open Music Studio DSP & 10-band EQ",
            actionKey = "action_open_eq",
            iconKey = "eq"
        ),
        DockFeature.QuickAction(
            id = "dock_qa_flashlight",
            title = "Flashlight",
            subtitle = "Toggle device camera torch",
            actionKey = "action_flashlight",
            iconKey = "flash",
            requiresPermissionHint = "Uses CameraManager torch API when flash hardware exists"
        ),
        DockFeature.QuickAction(
            id = "dock_qa_timer",
            title = "Quick Timer",
            subtitle = "Jump directly to Tools focus timer",
            actionKey = "tools_timer",
            iconKey = "timer"
        ),
        DockFeature.QuickAction(
            id = "dock_qa_search",
            title = "Quick Search",
            subtitle = "Jump directly to Apps & Web search",
            actionKey = "action_quick_search",
            iconKey = "search"
        ),
        DockFeature.QuickAction(
            id = "dock_qa_shade",
            title = "Notif Shade",
            subtitle = "Expand system notification shade",
            actionKey = "action_notif_shade",
            iconKey = "notif"
        ),
        DockFeature.QuickAction(
            id = "dock_qa_mic_vis",
            title = "Mic Vis",
            subtitle = "Toggle foreground live mic visualizer",
            actionKey = "action_toggle_mic",
            iconKey = "mic",
            requiresPermissionHint = "Requires RECORD_AUDIO microphone permission (foreground only)"
        ),
        DockFeature.CustomControl(
            id = "dock_ctrl_live_editor",
            title = "Live Studio",
            subtitle = "Open Real-Time Liquid Dock Editor",
            actionKey = "action_live_editor",
            iconKey = "tune"
        ),
        DockFeature.CustomControl(
            id = "dock_ctrl_bar_settings",
            title = "Dock Config",
            subtitle = "Open 13-Category Dock Settings",
            actionKey = "action_bar_settings",
            iconKey = "tune"
        ),
        DockFeature.VisualEffect(
            id = "dock_fx_neon_rim",
            title = "Neon Rim Glow",
            subtitle = "Luminous neon aura along the dock border",
            effectKey = "effect_neon_rim"
        ),
        DockFeature.VisualEffect(
            id = "dock_fx_beat_border",
            title = "Beat Border Pulse",
            subtitle = "Sync dock rim glow with music bass energy",
            effectKey = "effect_beat_border"
        )
    )

    fun catalogWithAppsAndWebsites(
        installedApps: List<InstalledAppItem>,
        savedWebsites: List<DockFeature.PinnedWebsite> = emptyList(),
        query: String = "",
        categoryFilter: String = "ALL"
    ): List<DockFeature> {
        val appFeatures = installedApps.map { app ->
            DockFeature.InstalledApp(
                id = "dock_app_${app.packageName}",
                title = app.label,
                subtitle = app.packageName,
                packageName = app.packageName
            )
        }
        val all = BUILT_IN_FEATURES + savedWebsites + appFeatures
        val q = query.trim()
        return all.filter { feat ->
            val catOk = categoryFilter == "ALL" || feat.category.equals(categoryFilter, ignoreCase = true)
            val queryOk = q.isEmpty() ||
                feat.title.contains(q, ignoreCase = true) ||
                feat.subtitle.contains(q, ignoreCase = true) ||
                feat.category.contains(q, ignoreCase = true)
            catOk && queryOk
        }
    }

    fun iconForKey(iconKey: String): ImageVector = when (iconKey) {
        "app" -> Icons.Rounded.Apps
        "globe" -> Icons.Rounded.Language
        "ai" -> Icons.Rounded.AutoAwesome
        "music" -> Icons.Rounded.MusicNote
        "play" -> Icons.Rounded.PlayArrow
        "next" -> Icons.Rounded.SkipNext
        "eq" -> Icons.Rounded.Equalizer
        "flash" -> Icons.Rounded.FlashlightOn
        "timer" -> Icons.Rounded.Timer
        "search" -> Icons.Rounded.Search
        "notif" -> Icons.Rounded.Notifications
        "mic" -> Icons.Rounded.Mic
        "effect" -> Icons.Rounded.GraphicEq
        "folder" -> Icons.Rounded.Folder
        "tune" -> Icons.Rounded.Tune
        else -> Icons.Rounded.Bolt
    }

    /**
     * Toggles the rear camera torch safely via CameraManager without requesting full CAMERA permission
     * (supported natively since Android 6.0+). Returns new state message for snackbar feedback.
     */
    fun toggleFlashlight(context: Context, currentlyEnabled: Boolean): Pair<Boolean, String> {
        val hasFlash = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
        if (!hasFlash) {
            return false to "Device reports no camera flash hardware"
        }
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return false to "Camera service unavailable"
        return runCatching {
            val backFlashId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val flashAvail = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facingBack = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                flashAvail && facingBack
            } ?: cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }

            if (backFlashId == null) {
                false to "No controllable torch found"
            } else {
                val targetState = !currentlyEnabled
                cameraManager.setTorchMode(backFlashId, targetState)
                targetState to if (targetState) "Flashlight turned ON" else "Flashlight turned OFF"
            }
        }.getOrElse { err ->
            false to "Flashlight unavailable: ${err.localizedMessage ?: "hardware busy"}"
        }
    }
}
