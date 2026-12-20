package com.example.core.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
    @Serializable data object Home : AppRoute
    @Serializable data object Activity : AppRoute
    @Serializable data object Finance : AppRoute
    @Serializable data object Diary : AppRoute
    @Serializable data object AiHub : AppRoute
    @Serializable data object MusicStudio : AppRoute
    @Serializable data object AppsHub : AppRoute
    @Serializable data object Tools : AppRoute
    @Serializable data object Settings : AppRoute
    @Serializable data object AppearanceStudio : AppRoute
    @Serializable data object LiquidBarSettings : AppRoute
    @Serializable data object DockLiveEditorStudio : AppRoute
    @Serializable data object PrivateSpace : AppRoute
}

enum class MainSection(
    val key: String,
    val label: String,
    val route: AppRoute,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", AppRoute.Home, Icons.Filled.Home, Icons.Outlined.Home),
    ACTIVITY("activity", "Activity", AppRoute.Activity, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    FINANCE("finance", "Finance", AppRoute.Finance, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    DIARY("diary", "Diary", AppRoute.Diary, Icons.Filled.Book, Icons.Outlined.Book),
    AI_HUB("ai_hub", "AI Hub", AppRoute.AiHub, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    MUSIC("music", "Music", AppRoute.MusicStudio, Icons.Filled.MusicNote, Icons.Outlined.MusicNote),
    APPS("apps", "Apps", AppRoute.AppsHub, Icons.Filled.Apps, Icons.Outlined.Apps),
    TOOLS("tools", "Tools", AppRoute.Tools, Icons.Filled.Build, Icons.Outlined.Build),
    PRIVATE_SPACE("private_space", "Private Space", AppRoute.PrivateSpace, Icons.Filled.Lock, Icons.Outlined.Lock);

    companion object {
        fun fromKey(key: String): MainSection =
            entries.firstOrNull { it.key == key } ?: HOME
    }
}

data class ContextualShortcut(
    val id: String,
    val label: String
)

val ALL_CONTEXTUAL_SHORTCUT_CATALOG: List<ContextualShortcut> = listOf(
    ContextualShortcut("home_appearance", "Appearance"),
    ContextualShortcut("action_live_editor", "Live Dock Studio"),
    ContextualShortcut("home_layout", "Sync Layout"),
    ContextualShortcut("home_settings", "Settings"),
    ContextualShortcut("action_bar_settings", "Dock Settings"),
    ContextualShortcut("action_open_apps_hub", "Apps Hub"),
    ContextualShortcut("action_notif_shade", "Notif Shade"),
    ContextualShortcut("action_flashlight", "Torch"),
    ContextualShortcut("action_quick_search", "Search"),
    ContextualShortcut("act_work", "Work"),
    ContextualShortcut("act_gym", "Gym"),
    ContextualShortcut("act_skincare", "Skin Care"),
    ContextualShortcut("act_skill", "Skill Dev"),
    ContextualShortcut("act_calendar", "Calendar"),
    ContextualShortcut("fin_income", "Income"),
    ContextualShortcut("fin_expense", "Expense"),
    ContextualShortcut("fin_sync", "Work Sync"),
    ContextualShortcut("diary_today", "Today"),
    ContextualShortcut("diary_mood", "AI Reflection"),
    ContextualShortcut("diary_fullscreen", "Focus Write"),
    ContextualShortcut("diary_dreams", "Dream Goals"),
    ContextualShortcut("ai_day", "Understand My Day"),
    ContextualShortcut("ai_reflect", "Daily Reflection"),
    ContextualShortcut("ai_plan", "Smart Plan"),
    ContextualShortcut("ai_directory", "AI Directory"),
    ContextualShortcut("music_player", "Player"),
    ContextualShortcut("music_vis", "Visualizer"),
    ContextualShortcut("music_fullscreen", "Full Screen"),
    ContextualShortcut("action_open_eq", "Equalizer"),
    ContextualShortcut("action_toggle_mic", "Mic Vis"),
    ContextualShortcut("apps_pinned", "Pinned"),
    ContextualShortcut("apps_recent", "Recent"),
    ContextualShortcut("apps_widgets", "Widgets"),
    ContextualShortcut("apps_add", "+ Add"),
    ContextualShortcut("tools_qr", "QR Scanner"),
    ContextualShortcut("tools_age", "Age Calc"),
    ContextualShortcut("tools_torch", "Torch"),
    ContextualShortcut("tools_calc", "Calculator"),
    ContextualShortcut("tools_timer", "Timer"),
    ContextualShortcut("tools_converter", "Unit Conv"),
    ContextualShortcut("tools_plan", "Life Plan")
)

fun contextualShortcutsFor(
    section: MainSection,
    isMusicPlayerTab: Boolean = true,
    liquidBarConfig: LiquidBarConfig = LiquidBarConfig()
): List<ContextualShortcut> {
    if (section == MainSection.MUSIC && isMusicPlayerTab) {
        // Keep single-row Liquid Bar inside Music Player since controls are already on screen
        return emptyList()
    }

    val customOverrideIds = liquidBarConfig.customContextualBySection[section.key]
    if (!customOverrideIds.isNullOrEmpty()) {
        val byId = ALL_CONTEXTUAL_SHORTCUT_CATALOG.associateBy { it.id }
        val resolved = customOverrideIds.mapNotNull { byId[it] }
        if (resolved.isNotEmpty()) return resolved
    }

    val base = when (section) {
        MainSection.HOME -> listOf(
            ContextualShortcut("home_appearance", "Appearance"),
            ContextualShortcut("action_live_editor", "Live Studio"),
            ContextualShortcut("home_layout", "Sync Layout"),
            ContextualShortcut("home_settings", "Settings"),
            ContextualShortcut("action_open_apps_hub", "Apps Hub"),
            ContextualShortcut("action_flashlight", "Torch")
        )
        MainSection.ACTIVITY -> listOf(
            ContextualShortcut("act_work", "Work"),
            ContextualShortcut("act_gym", "Gym"),
            ContextualShortcut("act_skincare", "Skin Care"),
            ContextualShortcut("act_skill", "Skill Dev"),
            ContextualShortcut("act_calendar", "Calendar")
        )
        MainSection.FINANCE -> listOf(
            ContextualShortcut("fin_income", "Income"),
            ContextualShortcut("fin_expense", "Expense"),
            ContextualShortcut("fin_sync", "Work Sync")
        )
        MainSection.DIARY -> listOf(
            ContextualShortcut("diary_today", "Today"),
            ContextualShortcut("diary_mood", "AI Reflection"),
            ContextualShortcut("diary_fullscreen", "Focus Write"),
            ContextualShortcut("diary_dreams", "Dream Goals")
        )
        MainSection.AI_HUB -> listOf(
            ContextualShortcut("ai_day", "Understand My Day"),
            ContextualShortcut("ai_reflect", "Daily Reflection"),
            ContextualShortcut("ai_plan", "Smart Plan"),
            ContextualShortcut("ai_directory", "AI Directory")
        )
        MainSection.MUSIC -> listOf(
            ContextualShortcut("music_player", "Player"),
            ContextualShortcut("music_vis", "Visualizer"),
            ContextualShortcut("music_fullscreen", "Full Screen"),
            ContextualShortcut("action_open_eq", "Equalizer")
        )
        MainSection.APPS -> listOf(
            ContextualShortcut("apps_pinned", "Pinned"),
            ContextualShortcut("apps_recent", "Recent"),
            ContextualShortcut("apps_widgets", "Widgets"),
            ContextualShortcut("apps_add", "+ Add"),
            ContextualShortcut("action_quick_search", "Search"),
            ContextualShortcut("action_notif_shade", "Notif Shade")
        )
        MainSection.TOOLS -> listOf(
            ContextualShortcut("tools_qr", "QR Scanner"),
            ContextualShortcut("tools_age", "Age Calc"),
            ContextualShortcut("tools_torch", "Torch"),
            ContextualShortcut("tools_calc", "Calculator"),
            ContextualShortcut("tools_timer", "Timer"),
            ContextualShortcut("tools_converter", "Unit Conv"),
            ContextualShortcut("tools_plan", "Life Plan")
        )
        MainSection.PRIVATE_SPACE -> emptyList()
    }

    if (section == MainSection.HOME || section == MainSection.APPS) {
        val customShortcuts = liquidBarConfig.customFeatures
            .filter { it.enabled && it.featureType == LiquidBarFeatureType.SHORTCUT }
            .map { ContextualShortcut(it.actionKey, it.title) }
        val combined = LinkedHashMap<String, ContextualShortcut>()
        customShortcuts.forEach { combined[it.id] = it }
        base.forEach { combined[it.id] = it }
        return combined.values.toList()
    }

    return base
}
