package com.example.core.widgets

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

enum class BuiltinWidgetKind(
    val kindKey: String,
    val title: String,
    val subtitle: String,
    val defaultWidthSpan: Int,
    val defaultHeightDp: Int,
    val accentHex: String,
    val icon: ImageVector
) {
    FINANCE_SNAPSHOT(
        kindKey = "BUILTIN_FINANCE",
        title = "Finance Balance & Quick Log",
        subtitle = "Live net balance, income vs expense, and instant log",
        defaultWidthSpan = 2,
        defaultHeightDp = 152,
        accentHex = "#22D3EE",
        icon = Icons.Rounded.AccountBalanceWallet
    ),
    ACTIVITY_STREAKS(
        kindKey = "BUILTIN_ACTIVITY",
        title = "Today's Activities & Check-In",
        subtitle = "Live progress bar and 1-tap completion toggles",
        defaultWidthSpan = 2,
        defaultHeightDp = 156,
        accentHex = "#34D399",
        icon = Icons.Rounded.TaskAlt
    ),
    MUSIC_NOW_PLAYING(
        kindKey = "BUILTIN_MUSIC",
        title = "Music Now Playing",
        subtitle = "External-first live track, artwork, and transport",
        defaultWidthSpan = 2,
        defaultHeightDp = 136,
        accentHex = "#8B5CF6",
        icon = Icons.Rounded.MusicNote
    ),
    AUDIO_VISUALIZER(
        kindKey = "BUILTIN_VISUALIZER",
        title = "Live Audio Visualizer",
        subtitle = "Real-time spectrum bars with full-screen trigger",
        defaultWidthSpan = 2,
        defaultHeightDp = 150,
        accentHex = "#EC4899",
        icon = Icons.Rounded.GraphicEq
    ),
    AI_QUICK_PROMPT(
        kindKey = "BUILTIN_AI_PROMPT",
        title = "AI Coach & Quick Launch",
        subtitle = "Ask Gemini Coach or jump to pinned AI tools",
        defaultWidthSpan = 2,
        defaultHeightDp = 144,
        accentHex = "#38BDF8",
        icon = Icons.Rounded.AutoAwesome
    ),
    FOCUS_TIMER(
        kindKey = "BUILTIN_TIMER",
        title = "Focus Stopwatch",
        subtitle = "Interactive live timer with instant Start/Pause/Reset",
        defaultWidthSpan = 1,
        defaultHeightDp = 132,
        accentHex = "#F59E0B",
        icon = Icons.Rounded.Timer
    ),
    DIARY_GOALS(
        kindKey = "BUILTIN_DIARY_GOALS",
        title = "Diary & Dream Goals",
        subtitle = "Today's mood pulse and top pinned Dream Goal",
        defaultWidthSpan = 2,
        defaultHeightDp = 148,
        accentHex = "#FB7185",
        icon = Icons.Rounded.Book
    );

    companion object {
        fun fromKey(key: String?): BuiltinWidgetKind? = entries.firstOrNull { it.kindKey == key }
    }
}

enum class WidgetDensityMode {
    COMPACT,
    STANDARD,
    EXPANDED;

    companion object {
        fun resolve(widthSpan: Int, heightDp: Int): WidgetDensityMode = when {
            widthSpan <= 1 || heightDp < 140 -> COMPACT
            heightDp >= 220 -> EXPANDED
            else -> STANDARD
        }
    }
}

@Immutable
data class BuiltinWidgetActionCallbacks(
    val onOpenSection: ((String) -> Unit)? = null,
    val onOpenFullscreenVisualizer: (() -> Unit)? = null,
    val onToggleMusicPlayPause: (() -> Unit)? = null,
    val onSkipMusicNext: (() -> Unit)? = null,
    val onSkipMusicPrev: (() -> Unit)? = null
)
