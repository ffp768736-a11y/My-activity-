package com.example.core.navigation

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.core.designsystem.parseHexColor
import kotlinx.serialization.Serializable

@Serializable
enum class LiquidBarPosition(val displayName: String) {
    BOTTOM_FLOATING("Floating Pill"),
    BOTTOM_DOCKED("Edge Docked"),
    BOTTOM_COMPACT("Compact Center")
}

@Serializable
enum class LiquidGlassBarStyle(val displayName: String) {
    NEON_LIQUID("Neon Liquid"),
    CRYSTAL_FROST("Crystal Frost"),
    OBSIDIAN_MIRROR("Obsidian Mirror"),
    AURORA_PRISM("Aurora Prism")
}

@Serializable
enum class LiquidBarIconStyle(val displayName: String) {
    FILLED_ACTIVE("Filled Active"),
    ALWAYS_FILLED("Always Filled"),
    ALWAYS_OUTLINED("Outlined"),
    ICON_ONLY("Icons Only")
}

@Serializable
enum class LauncherBarVisualizerStyle(val displayName: String) {
    MINI_EQ_AND_WAVE("EQ Bars + Wave"),
    MINI_EQ_BARS("Mini Equalizer"),
    GLOWING_WAVE("Glowing Wave")
}

@Serializable
enum class LiquidBarFeatureType(val displayName: String) {
    SHORTCUT("Quick Shortcut"),
    VISUAL_EFFECT("Bar Visual Effect")
}

@Serializable
enum class DockShapeType(val displayName: String) {
    CAPSULE("Capsule / Pill"),
    FLOATING_ISLAND("Floating Island"),
    ROUNDED_RECTANGLE("Rounded Rect"),
    CURVED_DOCK("Curved Dock"),
    CUSTOM("Custom Shape")
}

@Serializable
enum class DockHorizontalAlignment(val displayName: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

@Serializable
enum class DockWidthMode(val displayName: String) {
    FIT_MAX("Responsive Max"),
    FIT_CONTENT("Wrap Content"),
    FULL_WIDTH("Full Width")
}

@Serializable
enum class DockThemeMode(val displayName: String) {
    SYSTEM("System"),
    DARK("Dark Glass"),
    LIGHT("Light Frost"),
    MINIMAL_BW("Minimal B&W")
}

@Serializable
enum class DockBorderMode(val displayName: String) {
    NONE("No Border"),
    SINGLE("Single Color"),
    DUAL_GRADIENT("Dual Gradient"),
    RGB_CYCLE("RGB Cycle"),
    RAINBOW_FLOW("Rainbow Flow"),
    MULTI_STOP("Multi-Stop"),
    COMET("Comet Sweep"),
    PULSE("Neon Pulse"),
    MUSIC_REACTIVE("Music Reactive")
}

@Serializable
enum class DockIconRenderStyle(val displayName: String) {
    ORIGINAL("Original"),
    MONOCHROME("Monochrome"),
    GLASS_TINTED("Glass Tinted")
}

@Serializable
enum class DockContextualAnimStyle(val displayName: String) {
    LIQUID_MORPH("Liquid Morph"),
    SLIDE_FADE("Slide & Fade")
}

@Serializable
enum class DockPerformanceMode(val displayName: String) {
    HIGH_QUALITY("High Quality"),
    BALANCED("Balanced"),
    BATTERY_SAVER("Battery Saver")
}

@Serializable
enum class DockGestureSlot(val displayName: String) {
    TAP("Single Tap"),
    DOUBLE_TAP("Double Tap"),
    LONG_PRESS("Long Press"),
    SWIPE_UP("Swipe Up"),
    SWIPE_DOWN("Swipe Down"),
    SWIPE_LEFT("Swipe Left"),
    SWIPE_RIGHT("Swipe Right")
}

@Serializable
enum class DockGestureAction(val displayName: String) {
    NONE("Unassigned"),
    OPEN_SECTION("Switch to Item"),
    EXPAND_CONTEXTUAL("Toggle Quick Row"),
    OPEN_APPS_HUB("Open Apps Hub"),
    OPEN_AI_HUB("Open AI Hub"),
    TOGGLE_PLAY_PAUSE("Play / Pause Music"),
    NEXT_TRACK("Next Track"),
    PREV_TRACK("Previous Track"),
    EXPAND_SHADE("Notification Shade"),
    TOGGLE_FLASHLIGHT("Toggle Flashlight"),
    OPEN_LIVE_EDITOR("Open Live Studio"),
    OPEN_BAR_SETTINGS("Open Dock Settings"),
    OPEN_SEARCH("Quick Search"),
    HIDE_BAR("Minimize Dock")
}

@Serializable
@Immutable
data class LiquidBarCustomFeature(
    val id: String,
    val title: String,
    val subtitle: String,
    val actionKey: String,
    val featureType: LiquidBarFeatureType = LiquidBarFeatureType.SHORTCUT,
    val enabled: Boolean = true
)

@Serializable
@Immutable
data class DockPinnedShortcut(
    val id: String,
    val kind: String, // APP, WEBSITE, AI, MUSIC, QUICK_ACTION, CUSTOM
    val title: String,
    val subtitle: String = "",
    val iconKey: String = "spark",
    val targetPackage: String = "",
    val targetUrl: String = "",
    val actionKey: String = "",
    val accentHex: String = "#00F5FF"
)

@Serializable
@Immutable
data class DockIconFolder(
    val id: String,
    val title: String,
    val iconKey: String = "folder",
    val accentHex: String = "#22D3EE",
    val memberIds: List<String> = emptyList()
)

@Serializable
@Immutable
data class DockProfile(
    val id: String,
    val name: String,
    val isBuiltIn: Boolean = false,
    val configSnapshot: LiquidBarConfigSnapshot = LiquidBarConfigSnapshot()
)

/**
 * Lightweight snapshot stored inside profiles so profiles do not nest recursively.
 */
@Serializable
@Immutable
data class LiquidBarConfigSnapshot(
    val barScale: Float = 1.0f,
    val barHeightDp: Float = 62f,
    val bottomElevationDp: Float = 8f,
    val cornerRadiusDp: Float = 28f,
    val itemSpacingDp: Float = 4f,
    val horizontalMarginDp: Float = 12f,
    val position: LiquidBarPosition = LiquidBarPosition.BOTTOM_FLOATING,
    val dockShape: DockShapeType = DockShapeType.CAPSULE,
    val glassStyle: LiquidGlassBarStyle = LiquidGlassBarStyle.NEON_LIQUID,
    val dockThemeMode: DockThemeMode = DockThemeMode.SYSTEM,
    val transparency: Float = 0.88f,
    val blurIntensity: Float = 0.72f,
    val useGradientFill: Boolean = true,
    val primaryColorHex: String = "#00F5FF",
    val secondaryColorHex: String = "#8B5CF6",
    val glowIntensity: Float = 0.65f,
    val borderMode: DockBorderMode = DockBorderMode.DUAL_GRADIENT,
    val borderThicknessDp: Float = 1.2f,
    val borderOpacity: Float = 0.85f,
    val borderGlowRadiusDp: Float = 10f,
    val borderAnimationSpeed: Float = 1.0f,
    val borderClockwise: Boolean = true,
    val borderPrimaryHex: String = "#00F5FF",
    val borderSecondaryHex: String = "#8B5CF6",
    val borderExtraStopsHex: List<String> = listOf("#EC4899", "#34D399"),
    val iconStyle: LiquidBarIconStyle = LiquidBarIconStyle.FILLED_ACTIVE,
    val iconRenderStyle: DockIconRenderStyle = DockIconRenderStyle.ORIGINAL,
    val showLabels: Boolean = true,
    val iconSizeDp: Float = 20f,
    val launcherVisualizerEnabled: Boolean = true,
    val musicEffectModes: List<String> = listOf("BORDER_PULSE", "BAR_WAVE"),
    val albumArtPaletteSync: Boolean = true,
    val refractionEnabled: Boolean = true,
    val useMaterialYouDynamic: Boolean = false
)

@Serializable
@Immutable
data class LiquidBarConfig(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val autoHideOnScroll: Boolean = true,
    val contextualRowEnabled: Boolean = true,
    val lastSelectedSection: String = "home",

    // Dimensions & Placement
    val barScale: Float = 1.0f, // 0.85..1.20
    val barHeightDp: Float = 62f, // 52..84
    val bottomElevationDp: Float = 8f, // 0..36
    val barAlignment: DockHorizontalAlignment = DockHorizontalAlignment.CENTER,
    val widthMode: DockWidthMode = DockWidthMode.FIT_MAX,
    val paddingHorizontalDp: Float = 8f, // 4..20
    val paddingVerticalDp: Float = 7f, // 4..16
    val cornerRadiusDp: Float = 28f, // 8..36
    val itemSpacingDp: Float = 4f, // 0..14
    val horizontalMarginDp: Float = 12f, // 4..28
    val position: LiquidBarPosition = LiquidBarPosition.BOTTOM_FLOATING,

    // Shape & Morphing
    val dockShape: DockShapeType = DockShapeType.CAPSULE,
    val customTopStartRadiusDp: Float = 26f,
    val customTopEndRadiusDp: Float = 26f,
    val customBottomStartRadiusDp: Float = 26f,
    val customBottomEndRadiusDp: Float = 26f,
    val squircleSmoothness: Float = 0.55f, // 0..1
    val centerNotchDepthDp: Float = 0f, // 0..14

    // Glass, Theme & Optical Effects
    val glassStyle: LiquidGlassBarStyle = LiquidGlassBarStyle.NEON_LIQUID,
    val dockThemeMode: DockThemeMode = DockThemeMode.SYSTEM,
    val useMaterialYouDynamic: Boolean = false,
    val transparency: Float = 0.88f, // 0.35..0.98
    val blurIntensity: Float = 0.72f, // 0.0..1.0
    val useGradientFill: Boolean = true,
    val refractionEnabled: Boolean = true,
    val tiltReflectionEnabled: Boolean = false,
    val contrastAutoProtect: Boolean = true,
    val primaryColorHex: String = "#00F5FF",
    val secondaryColorHex: String = "#8B5CF6",
    val glowIntensity: Float = 0.65f, // 0.0..1.4

    // RGB Border & Neon
    val borderMode: DockBorderMode = DockBorderMode.DUAL_GRADIENT,
    val borderThicknessDp: Float = 1.2f, // 0..4
    val borderOpacity: Float = 0.85f, // 0..1
    val borderGlowRadiusDp: Float = 10f, // 0..24
    val borderAnimationSpeed: Float = 1.0f, // 0.25..3.0
    val borderClockwise: Boolean = true,
    val borderPrimaryHex: String = "#00F5FF",
    val borderSecondaryHex: String = "#8B5CF6",
    val borderExtraStopsHex: List<String> = listOf("#EC4899", "#34D399"),

    // Icons, Ordering, Labels, Folders & Custom Shortcuts
    val iconStyle: LiquidBarIconStyle = LiquidBarIconStyle.FILLED_ACTIVE,
    val iconRenderStyle: DockIconRenderStyle = DockIconRenderStyle.ORIGINAL,
    val showLabels: Boolean = true,
    val iconSizeDp: Float = 20f, // 16..26
    val orderedItemIds: List<String> = DEFAULT_SECTION_ORDER,
    val hiddenSectionKeys: List<String> = emptyList(),
    val perItemScaleMap: Map<String, Float> = emptyMap(),
    val maxVisibleItemsBeforeOverflow: Int = 8, // 4..8
    val iconFolders: List<DockIconFolder> = emptyList(),
    val pinnedDockShortcuts: List<DockPinnedShortcut> = emptyList(),

    // Motion & Gestures
    val animationSpeed: Float = 1.0f, // 0.5..2.0
    val swipeSensitivity: Float = 1.0f, // 0.5..2.0
    val scrollHideSpeed: Float = 1.0f, // 0.5..2.0
    val scrollHideSensitivity: Float = 1.0f, // 0.5..2.0
    val autoHideShowDelayMs: Int = 700, // 250..3000ms auto-reappear after scrolling stops
    val pressSlideScrubEnabled: Boolean = true,
    val wholeScreenHorizontalSwipeEnabled: Boolean = true,
    val gestureBindings: Map<String, String> = DEFAULT_GESTURES,

    // Contextual Expansion
    val contextualAnimationStyle: DockContextualAnimStyle = DockContextualAnimStyle.LIQUID_MORPH,
    val contextualAutoCollapseSeconds: Int = 0, // 0 = manual/scroll/outside tap
    val customContextualBySection: Map<String, List<String>> = emptyMap(),
    val hideDockOnMusicPlayer: Boolean = false,

    // Music Reactive
    val launcherVisualizerEnabled: Boolean = true,
    val launcherVisualizerStyle: LauncherBarVisualizerStyle = LauncherBarVisualizerStyle.MINI_EQ_AND_WAVE,
    val musicEffectModes: List<String> = listOf("BORDER_PULSE", "BAR_WAVE"),
    val albumArtPaletteSync: Boolean = true,
    val nowPlayingBubbleEnabled: Boolean = true,
    val micFallbackEnabled: Boolean = false,

    // Profiles & Auto-Switch
    val activeProfileId: String = "neon_rgb",
    val customProfiles: List<DockProfile> = emptyList(),
    val smartAutoSwitchEnabled: Boolean = false,
    val autoSwitchMusicProfileId: String = "music_reactive",
    val autoSwitchDarkProfileId: String = "neon_rgb",
    val autoSwitchLightProfileId: String = "transparent_glass",
    val manualProfileOverrideUntilMs: Long = 0L,

    // Performance & Accessibility
    val performanceMode: DockPerformanceMode = DockPerformanceMode.BALANCED,
    val honorSystemBatterySaver: Boolean = true,
    val honorReduceMotion: Boolean = true,

    // Legacy / Quick Contextual Features
    val customFeatures: List<LiquidBarCustomFeature> = DEFAULT_FEATURES
) {
    fun primaryColor(): Color = parseHexColor(primaryColorHex, Color(0xFF00F5FF))
    fun secondaryColor(): Color = parseHexColor(secondaryColorHex, Color(0xFF8B5CF6))
    fun borderPrimaryColor(): Color = parseHexColor(borderPrimaryHex, primaryColor())
    fun borderSecondaryColor(): Color = parseHexColor(borderSecondaryHex, secondaryColor())

    fun hasVisualEffect(actionKey: String): Boolean =
        customFeatures.any { it.enabled && it.featureType == LiquidBarFeatureType.VISUAL_EFFECT && it.actionKey == actionKey }

    fun gestureActionFor(slot: DockGestureSlot): DockGestureAction {
        val raw = gestureBindings[slot.name] ?: DEFAULT_GESTURES[slot.name] ?: DockGestureAction.NONE.name
        return DockGestureAction.entries.firstOrNull { it.name == raw } ?: DockGestureAction.NONE
    }

    fun isDoubleTapEnabled(): Boolean = gestureActionFor(DockGestureSlot.DOUBLE_TAP) != DockGestureAction.NONE

    fun orderedVisibleSections(): List<MainSection> {
        val hidden = hiddenSectionKeys.toSet() - MainSection.PRIVATE_SPACE.key
        val byKey = MainSection.entries.associateBy { it.key }
        val ordered = orderedItemIds.mapNotNull { byKey[it] }.toMutableList()
        MainSection.entries.forEach { sec ->
            if (!ordered.contains(sec)) ordered.add(sec)
        }
        val visible = ordered.filter { !hidden.contains(it.key) }
        return if (visible.isNotEmpty()) visible else listOf(MainSection.HOME, MainSection.PRIVATE_SPACE)
    }

    fun toSnapshot(): LiquidBarConfigSnapshot = LiquidBarConfigSnapshot(
        barScale = barScale,
        barHeightDp = barHeightDp,
        bottomElevationDp = bottomElevationDp,
        cornerRadiusDp = cornerRadiusDp,
        itemSpacingDp = itemSpacingDp,
        horizontalMarginDp = horizontalMarginDp,
        position = position,
        dockShape = dockShape,
        glassStyle = glassStyle,
        dockThemeMode = dockThemeMode,
        transparency = transparency,
        blurIntensity = blurIntensity,
        useGradientFill = useGradientFill,
        primaryColorHex = primaryColorHex,
        secondaryColorHex = secondaryColorHex,
        glowIntensity = glowIntensity,
        borderMode = borderMode,
        borderThicknessDp = borderThicknessDp,
        borderOpacity = borderOpacity,
        borderGlowRadiusDp = borderGlowRadiusDp,
        borderAnimationSpeed = borderAnimationSpeed,
        borderClockwise = borderClockwise,
        borderPrimaryHex = borderPrimaryHex,
        borderSecondaryHex = borderSecondaryHex,
        borderExtraStopsHex = borderExtraStopsHex,
        iconStyle = iconStyle,
        iconRenderStyle = iconRenderStyle,
        showLabels = showLabels,
        iconSizeDp = iconSizeDp,
        launcherVisualizerEnabled = launcherVisualizerEnabled,
        musicEffectModes = musicEffectModes,
        albumArtPaletteSync = albumArtPaletteSync,
        refractionEnabled = refractionEnabled,
        useMaterialYouDynamic = useMaterialYouDynamic
    )

    fun applySnapshot(snapshot: LiquidBarConfigSnapshot, profileId: String): LiquidBarConfig = copy(
        activeProfileId = profileId,
        barScale = snapshot.barScale,
        barHeightDp = snapshot.barHeightDp,
        bottomElevationDp = snapshot.bottomElevationDp,
        cornerRadiusDp = snapshot.cornerRadiusDp,
        itemSpacingDp = snapshot.itemSpacingDp,
        horizontalMarginDp = snapshot.horizontalMarginDp,
        position = snapshot.position,
        dockShape = snapshot.dockShape,
        glassStyle = snapshot.glassStyle,
        dockThemeMode = snapshot.dockThemeMode,
        transparency = snapshot.transparency,
        blurIntensity = snapshot.blurIntensity,
        useGradientFill = snapshot.useGradientFill,
        primaryColorHex = snapshot.primaryColorHex,
        secondaryColorHex = snapshot.secondaryColorHex,
        glowIntensity = snapshot.glowIntensity,
        borderMode = snapshot.borderMode,
        borderThicknessDp = snapshot.borderThicknessDp,
        borderOpacity = snapshot.borderOpacity,
        borderGlowRadiusDp = snapshot.borderGlowRadiusDp,
        borderAnimationSpeed = snapshot.borderAnimationSpeed,
        borderClockwise = snapshot.borderClockwise,
        borderPrimaryHex = snapshot.borderPrimaryHex,
        borderSecondaryHex = snapshot.borderSecondaryHex,
        borderExtraStopsHex = snapshot.borderExtraStopsHex,
        iconStyle = snapshot.iconStyle,
        iconRenderStyle = snapshot.iconRenderStyle,
        showLabels = snapshot.showLabels,
        iconSizeDp = snapshot.iconSizeDp,
        launcherVisualizerEnabled = snapshot.launcherVisualizerEnabled,
        musicEffectModes = snapshot.musicEffectModes,
        albumArtPaletteSync = snapshot.albumArtPaletteSync,
        refractionEnabled = snapshot.refractionEnabled,
        useMaterialYouDynamic = snapshot.useMaterialYouDynamic
    ).validated()

    fun validated(): LiquidBarConfig {
        val cleanedOrder = normalizeOrderedIds(orderedItemIds, pinnedDockShortcuts, iconFolders)
        return copy(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            barScale = barScale.coerceIn(0.85f, 1.20f),
            barHeightDp = barHeightDp.coerceIn(52f, 84f),
            bottomElevationDp = bottomElevationDp.coerceIn(0f, 36f),
            paddingHorizontalDp = paddingHorizontalDp.coerceIn(4f, 20f),
            paddingVerticalDp = paddingVerticalDp.coerceIn(4f, 16f),
            cornerRadiusDp = cornerRadiusDp.coerceIn(8f, 36f),
            itemSpacingDp = itemSpacingDp.coerceIn(0f, 14f),
            horizontalMarginDp = horizontalMarginDp.coerceIn(4f, 28f),
            customTopStartRadiusDp = customTopStartRadiusDp.coerceIn(6f, 40f),
            customTopEndRadiusDp = customTopEndRadiusDp.coerceIn(6f, 40f),
            customBottomStartRadiusDp = customBottomStartRadiusDp.coerceIn(6f, 40f),
            customBottomEndRadiusDp = customBottomEndRadiusDp.coerceIn(6f, 40f),
            squircleSmoothness = squircleSmoothness.coerceIn(0f, 1f),
            centerNotchDepthDp = centerNotchDepthDp.coerceIn(0f, 14f),
            transparency = transparency.coerceIn(0.35f, 0.98f),
            blurIntensity = blurIntensity.coerceIn(0f, 1f),
            glowIntensity = glowIntensity.coerceIn(0f, 1.4f),
            borderThicknessDp = borderThicknessDp.coerceIn(0f, 4f),
            borderOpacity = borderOpacity.coerceIn(0f, 1f),
            borderGlowRadiusDp = borderGlowRadiusDp.coerceIn(0f, 24f),
            borderAnimationSpeed = borderAnimationSpeed.coerceIn(0.25f, 3.0f),
            iconSizeDp = iconSizeDp.coerceIn(16f, 26f),
            maxVisibleItemsBeforeOverflow = maxVisibleItemsBeforeOverflow.coerceIn(4, 8),
            animationSpeed = animationSpeed.coerceIn(0.5f, 2.0f),
            swipeSensitivity = swipeSensitivity.coerceIn(0.5f, 2.0f),
            scrollHideSpeed = scrollHideSpeed.coerceIn(0.5f, 2.0f),
            scrollHideSensitivity = scrollHideSensitivity.coerceIn(0.5f, 2.0f),
            autoHideShowDelayMs = autoHideShowDelayMs.coerceIn(250, 3000),
            contextualAutoCollapseSeconds = contextualAutoCollapseSeconds.coerceIn(0, 20),
            orderedItemIds = cleanedOrder
        )
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 2

        val DEFAULT_SECTION_ORDER: List<String> = MainSection.entries.map { it.key }

        val DEFAULT_GESTURES: Map<String, String> = mapOf(
            DockGestureSlot.TAP.name to DockGestureAction.OPEN_SECTION.name,
            DockGestureSlot.DOUBLE_TAP.name to DockGestureAction.NONE.name,
            DockGestureSlot.LONG_PRESS.name to DockGestureAction.EXPAND_CONTEXTUAL.name,
            DockGestureSlot.SWIPE_UP.name to DockGestureAction.OPEN_APPS_HUB.name,
            DockGestureSlot.SWIPE_DOWN.name to DockGestureAction.EXPAND_SHADE.name,
            DockGestureSlot.SWIPE_LEFT.name to DockGestureAction.NEXT_TRACK.name,
            DockGestureSlot.SWIPE_RIGHT.name to DockGestureAction.PREV_TRACK.name
        )

        fun normalizeOrderedIds(
            orderedIds: List<String>,
            shortcuts: List<DockPinnedShortcut>,
            folders: List<DockIconFolder>
        ): List<String> {
            val validIds = buildSet {
                MainSection.entries.forEach { add(it.key) }
                shortcuts.forEach { add(it.id) }
                folders.forEach { add(it.id) }
            }
            val cleaned = orderedIds.filter { validIds.contains(it) }.distinct().toMutableList()
            MainSection.entries.forEach { sec ->
                if (!cleaned.contains(sec.key)) cleaned.add(sec.key)
            }
            shortcuts.forEach { s ->
                if (!cleaned.contains(s.id)) cleaned.add(s.id)
            }
            folders.forEach { f ->
                if (!cleaned.contains(f.id)) cleaned.add(f.id)
            }
            return cleaned
        }

        fun migrateV1ToV2(decoded: LiquidBarConfig): LiquidBarConfig {
            val migratedBorderPrimary = if (decoded.borderPrimaryHex.isBlank()) decoded.primaryColorHex else decoded.borderPrimaryHex
            val migratedBorderSecondary = if (decoded.borderSecondaryHex.isBlank()) decoded.secondaryColorHex else decoded.borderSecondaryHex
            val migratedLabels = decoded.showLabels && decoded.iconStyle != LiquidBarIconStyle.ICON_ONLY
            val migratedShape = when {
                decoded.position == LiquidBarPosition.BOTTOM_DOCKED -> DockShapeType.ROUNDED_RECTANGLE
                decoded.position == LiquidBarPosition.BOTTOM_COMPACT -> DockShapeType.FLOATING_ISLAND
                else -> decoded.dockShape
            }
            return decoded.copy(
                schemaVersion = CURRENT_SCHEMA_VERSION,
                borderPrimaryHex = migratedBorderPrimary,
                borderSecondaryHex = migratedBorderSecondary,
                showLabels = migratedLabels,
                dockShape = migratedShape,
                gestureBindings = DEFAULT_GESTURES + decoded.gestureBindings
            ).validated()
        }

        val DEFAULT_FEATURES = listOf(
            LiquidBarCustomFeature(
                id = "feat_apps_hub",
                title = "Apps Hub",
                subtitle = "Jump directly to central Apps Hub",
                actionKey = "action_open_apps_hub",
                featureType = LiquidBarFeatureType.SHORTCUT,
                enabled = true
            ),
            LiquidBarCustomFeature(
                id = "feat_bar_settings",
                title = "Liquid Bar",
                subtitle = "Customize dock style, blur & sounds",
                actionKey = "action_bar_settings",
                featureType = LiquidBarFeatureType.SHORTCUT,
                enabled = true
            )
        )

        val FEATURE_CATALOG = listOf(
            LiquidBarCustomFeature(
                id = "feat_apps_hub",
                title = "Apps Hub",
                subtitle = "Jump directly to central Apps Hub",
                actionKey = "action_open_apps_hub",
                featureType = LiquidBarFeatureType.SHORTCUT
            ),
            LiquidBarCustomFeature(
                id = "feat_bar_settings",
                title = "Liquid Bar",
                subtitle = "Open Liquid Bar Customization Studio",
                actionKey = "action_bar_settings",
                featureType = LiquidBarFeatureType.SHORTCUT
            ),
            LiquidBarCustomFeature(
                id = "feat_notif_shade",
                title = "Shade",
                subtitle = "Pull down Android Notification Shade",
                actionKey = "action_notif_shade",
                featureType = LiquidBarFeatureType.SHORTCUT
            ),
            LiquidBarCustomFeature(
                id = "feat_fullscreen_vis",
                title = "Visualizer",
                subtitle = "Launch Full-Screen Cyberpunk Visualizer",
                actionKey = "action_fullscreen_vis",
                featureType = LiquidBarFeatureType.SHORTCUT
            ),
            LiquidBarCustomFeature(
                id = "feat_equalizer",
                title = "Equalizer",
                subtitle = "Jump directly to Audio DSP & Equalizer",
                actionKey = "action_open_eq",
                featureType = LiquidBarFeatureType.SHORTCUT
            ),
            LiquidBarCustomFeature(
                id = "feat_mic_mode",
                title = "Mic Vis",
                subtitle = "Toggle live microphone audio visualizer",
                actionKey = "action_toggle_mic",
                featureType = LiquidBarFeatureType.SHORTCUT
            ),
            LiquidBarCustomFeature(
                id = "feat_sync_cloud",
                title = "Cloud Sync",
                subtitle = "Sync layouts when signed in",
                actionKey = "action_sync_cloud",
                featureType = LiquidBarFeatureType.SHORTCUT
            ),
            LiquidBarCustomFeature(
                id = "effect_neon_rim",
                title = "Neon Rim Glow",
                subtitle = "Add luminous neon rim aura to the bar",
                actionKey = "effect_neon_rim",
                featureType = LiquidBarFeatureType.VISUAL_EFFECT
            ),
            LiquidBarCustomFeature(
                id = "effect_beat_pulse_border",
                title = "Beat Border Pulse",
                subtitle = "Sync bar border luminance to music bass",
                actionKey = "effect_beat_border",
                featureType = LiquidBarFeatureType.VISUAL_EFFECT
            )
        )
    }
}
