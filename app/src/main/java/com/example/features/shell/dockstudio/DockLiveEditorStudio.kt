package com.example.features.shell.dockstudio

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.parseHexColor
import com.example.core.feedback.LocalFeedbackManager
import com.example.core.navigation.ContextualLiquidBar
import com.example.core.navigation.DockBorderMode
import com.example.core.navigation.DockHorizontalAlignment
import com.example.core.navigation.DockIconRenderStyle
import com.example.core.navigation.DockShapeType
import com.example.core.navigation.DockThemeMode
import com.example.core.navigation.DockWidthMode
import com.example.core.navigation.LiquidBarConfig
import com.example.core.navigation.LiquidBarIconStyle
import com.example.core.navigation.LiquidBarPosition
import com.example.core.navigation.LiquidGlassBarStyle
import com.example.core.navigation.MainSection
import com.example.core.navigation.rememberLiquidBarScrollState
import com.example.features.launcher.InstalledAppItem
import com.example.features.visualizer.model.AudioSpectrumFrame
import kotlin.math.roundToInt

private enum class StudioPreviewBg(val label: String) {
    NEON_DARK("Dark Glass"),
    MINIMAL_LIGHT("Minimal White"),
    AURORA_WALLPAPER("Aurora Gradient"),
    SIMULATED_SCROLL("Feed Contrast")
}

private enum class StudioEditTab(val label: String) {
    SHAPE("Shape & Size"),
    BORDER("RGB Border"),
    GLASS("Glass & Theme"),
    ICONS("Icons & Order"),
    GESTURES("Motion & Scroll"),
    MUSIC("Music Sync")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DockLiveEditorStudioScreen(
    initialConfig: LiquidBarConfig,
    installedApps: List<InstalledAppItem>,
    liveSpectrum: AudioSpectrumFrame,
    isMusicPlaying: Boolean,
    onSaveConfig: (LiquidBarConfig) -> Unit,
    onBack: () -> Unit
) {
    val feedback = LocalFeedbackManager.current
    var draft by remember(initialConfig) { mutableStateOf(initialConfig) }
    val undoStack = remember(initialConfig) { mutableStateListOf<LiquidBarConfig>() }
    val redoStack = remember(initialConfig) { mutableStateListOf<LiquidBarConfig>() }

    var previewBg by remember { mutableStateOf(StudioPreviewBg.NEON_DARK) }
    var activeTab by remember { mutableStateOf(StudioEditTab.SHAPE) }
    var previewSection by remember { mutableStateOf(MainSection.HOME) }
    var previewContextual by remember { mutableStateOf(true) }
    var comparingBefore by remember { mutableStateOf(false) }
    var showUnsavedDialog by remember { mutableStateOf(false) }
    var colorPickerTarget by remember { mutableStateOf<String?>(null) }

    val isDirty = draft != initialConfig
    val previewScrollState = rememberLiquidBarScrollState(
        autoHideEnabled = false,
        swipeSensitivity = draft.swipeSensitivity
    )

    fun pushDraft(transform: (LiquidBarConfig) -> LiquidBarConfig) {
        val next = transform(draft).validated()
        if (next != draft) {
            undoStack.add(draft)
            if (undoStack.size > 25) undoStack.removeAt(0)
            redoStack.clear()
            draft = next
        }
    }

    fun handleBackAttempt() {
        if (isDirty) showUnsavedDialog = true else onBack()
    }

    BackHandler { handleBackAttempt() }

    val bgBrush = when (previewBg) {
        StudioPreviewBg.NEON_DARK -> Brush.verticalGradient(listOf(Color(0xFF060913), Color(0xFF0E172E)))
        StudioPreviewBg.MINIMAL_LIGHT -> Brush.verticalGradient(listOf(Color(0xFFF1F5F9), Color(0xFFE2E8F0)))
        StudioPreviewBg.AURORA_WALLPAPER -> Brush.linearGradient(
            listOf(Color(0xFF0F172A), Color(0xFF312E81), Color(0xFF0D9488))
        )
        StudioPreviewBg.SIMULATED_SCROLL -> Brush.verticalGradient(listOf(Color(0xFF111827), Color(0xFF1F2937)))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Action Toolbar: Row 1 (Back, Title, Save) + Row 2 (Undo, Redo, Hold Before/After)
        val headerContentColor = if (previewBg == StudioPreviewBg.MINIMAL_LIGHT) Color(0xFF0F172A) else Color.White
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = { handleBackAttempt() },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("live_studio_back_btn")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Cancel",
                        tint = headerContentColor
                    )
                }
                Text(
                    text = "Live Dock Studio",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = headerContentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        feedback.confirm()
                        onSaveConfig(draft)
                        onBack()
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("live_studio_save_btn")
                ) {
                    Text("Save")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = {
                            if (undoStack.isNotEmpty()) {
                                feedback.tap()
                                redoStack.add(draft)
                                draft = undoStack.removeAt(undoStack.lastIndex)
                            }
                        },
                        enabled = undoStack.isNotEmpty(),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = headerContentColor)
                    }
                    IconButton(
                        onClick = {
                            if (redoStack.isNotEmpty()) {
                                feedback.tap()
                                undoStack.add(draft)
                                draft = redoStack.removeAt(redoStack.lastIndex)
                            }
                        },
                        enabled = redoStack.isNotEmpty(),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", tint = headerContentColor)
                    }
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    comparingBefore = true
                                    try {
                                        tryAwaitRelease()
                                    } finally {
                                        comparingBefore = false
                                    }
                                }
                            )
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Compare, contentDescription = "Hold for Before/After", modifier = Modifier.size(16.dp))
                        Text(if (comparingBefore) "Showing Original" else "Hold Compare", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Background Switcher Pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(StudioPreviewBg.entries) { _, bg ->
                LiquidGlassPill(
                    label = bg.label,
                    selected = previewBg == bg,
                    onClick = { previewBg = bg }
                )
            }
        }

        // LIVE STAGE PREVIEW rendering the EXACT SAME ContextualLiquidBar composable
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(22.dp))
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (comparingBefore) "PREVIEWING SAVED ORIGINAL" else "REAL-TIME INTERACTIVE PREVIEW",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (previewBg == StudioPreviewBg.MINIMAL_LIGHT) Color(0xFF475569) else Color.White.copy(alpha = 0.65f)
                )
                ContextualLiquidBar(
                    activeSection = previewSection,
                    barConfig = if (comparingBefore) initialConfig else draft,
                    isMusicPlayerTab = false,
                    isLauncherActive = true,
                    onExpandNotificationShade = {},
                    isMusicPlayingForBar = isMusicPlaying,
                    spectrum = liveSpectrum,
                    scrollState = previewScrollState,
                    onSelectSection = { previewSection = it },
                    onContextualAction = {},
                    contextualExpanded = previewContextual,
                    onSetContextualExpanded = { previewContextual = it },
                    applyNavigationBarsPadding = false,
                    musicSeekProgress = if (isMusicPlaying) 0.42f else null,
                    musicDurationMs = 180_000L,
                    canSeekMusic = isMusicPlaying
                )
            }
        }

        // Category Quick Tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(StudioEditTab.entries) { _, tab ->
                LiquidGlassPill(
                    label = tab.label,
                    selected = activeTab == tab,
                    onClick = {
                        feedback.selection()
                        activeTab = tab
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Editable Controls Panel
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (activeTab) {
                StudioEditTab.SHAPE -> item {
                    LiquidGlassCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Dock Shape & Placement", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                DockShapeType.entries.forEach { shape ->
                                    LiquidGlassPill(
                                        label = shape.displayName,
                                        selected = draft.dockShape == shape,
                                        onClick = { pushDraft { it.copy(dockShape = shape) } }
                                    )
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LiquidBarPosition.entries.forEach { pos ->
                                    LiquidGlassPill(
                                        label = pos.displayName,
                                        selected = draft.position == pos,
                                        onClick = { pushDraft { it.copy(position = pos) } }
                                    )
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                DockHorizontalAlignment.entries.forEach { align ->
                                    LiquidGlassPill(
                                        label = "Align ${align.displayName}",
                                        selected = draft.barAlignment == align,
                                        onClick = { pushDraft { it.copy(barAlignment = align) } }
                                    )
                                }
                                DockWidthMode.entries.forEach { wm ->
                                    LiquidGlassPill(
                                        label = wm.displayName,
                                        selected = draft.widthMode == wm,
                                        onClick = { pushDraft { it.copy(widthMode = wm) } }
                                    )
                                }
                            }
                            StudioSlider("Scale (${(draft.barScale * 100).roundToInt()}%)", draft.barScale, 0.85f..1.20f) { v ->
                                pushDraft { it.copy(barScale = v) }
                            }
                            StudioSlider("Height (${draft.barHeightDp.roundToInt()}dp)", draft.barHeightDp, 52f..84f) { v ->
                                pushDraft { it.copy(barHeightDp = v) }
                            }
                            StudioSlider("Bottom Elevation (${draft.bottomElevationDp.roundToInt()}dp)", draft.bottomElevationDp, 0f..36f) { v ->
                                pushDraft { it.copy(bottomElevationDp = v) }
                            }
                            StudioSlider("Corner Radius (${draft.cornerRadiusDp.roundToInt()}dp)", draft.cornerRadiusDp, 8f..36f) { v ->
                                pushDraft { it.copy(cornerRadiusDp = v) }
                            }
                            StudioSlider("Squircle Smoothness (${(draft.squircleSmoothness * 100).roundToInt()}%)", draft.squircleSmoothness, 0f..1f) { v ->
                                pushDraft { it.copy(squircleSmoothness = v) }
                            }
                            StudioSlider("Center Notch Depth (${draft.centerNotchDepthDp.roundToInt()}dp)", draft.centerNotchDepthDp, 0f..14f) { v ->
                                pushDraft { it.copy(centerNotchDepthDp = v) }
                            }
                            if (draft.dockShape == DockShapeType.CUSTOM) {
                                StudioSlider("Top-Left Radius (${draft.customTopStartRadiusDp.roundToInt()}dp)", draft.customTopStartRadiusDp, 6f..40f) { v ->
                                    pushDraft { it.copy(customTopStartRadiusDp = v) }
                                }
                                StudioSlider("Top-Right Radius (${draft.customTopEndRadiusDp.roundToInt()}dp)", draft.customTopEndRadiusDp, 6f..40f) { v ->
                                    pushDraft { it.copy(customTopEndRadiusDp = v) }
                                }
                                StudioSlider("Bottom-Left Radius (${draft.customBottomStartRadiusDp.roundToInt()}dp)", draft.customBottomStartRadiusDp, 6f..40f) { v ->
                                    pushDraft { it.copy(customBottomStartRadiusDp = v) }
                                }
                                StudioSlider("Bottom-Right Radius (${draft.customBottomEndRadiusDp.roundToInt()}dp)", draft.customBottomEndRadiusDp, 6f..40f) { v ->
                                    pushDraft { it.copy(customBottomEndRadiusDp = v) }
                                }
                            }
                        }
                    }
                }

                StudioEditTab.BORDER -> item {
                    LiquidGlassCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("RGB Border & Neon Editor", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                DockBorderMode.entries.forEach { mode ->
                                    LiquidGlassPill(
                                        label = mode.displayName,
                                        selected = draft.borderMode == mode,
                                        onClick = { pushDraft { it.copy(borderMode = mode) } }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ColorChipButton("Border A", draft.borderPrimaryHex, Modifier.weight(1f)) {
                                    colorPickerTarget = "BORDER_PRIMARY"
                                }
                                ColorChipButton("Border B", draft.borderSecondaryHex, Modifier.weight(1f)) {
                                    colorPickerTarget = "BORDER_SECONDARY"
                                }
                            }
                            StudioSlider("Thickness (${String.format("%.1f", draft.borderThicknessDp)}dp)", draft.borderThicknessDp, 0f..4f) { v ->
                                pushDraft { it.copy(borderThicknessDp = v) }
                            }
                            StudioSlider("Opacity (${(draft.borderOpacity * 100).roundToInt()}%)", draft.borderOpacity, 0f..1f) { v ->
                                pushDraft { it.copy(borderOpacity = v) }
                            }
                            StudioSlider("Glow Blur (${draft.borderGlowRadiusDp.roundToInt()}dp)", draft.borderGlowRadiusDp, 0f..24f) { v ->
                                pushDraft { it.copy(borderGlowRadiusDp = v) }
                            }
                            StudioSlider("Speed (${String.format("%.2fx", draft.borderAnimationSpeed)})", draft.borderAnimationSpeed, 0.25f..3f) { v ->
                                pushDraft { it.copy(borderAnimationSpeed = v) }
                            }
                            StudioSwitchRow("Clockwise Direction", draft.borderClockwise) { c ->
                                pushDraft { it.copy(borderClockwise = c) }
                            }
                        }
                    }
                }

                StudioEditTab.GLASS -> item {
                    LiquidGlassCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Liquid Glass & Theme", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                DockThemeMode.entries.forEach { tm ->
                                    LiquidGlassPill(
                                        label = tm.displayName,
                                        selected = draft.dockThemeMode == tm,
                                        onClick = { pushDraft { it.copy(dockThemeMode = tm) } }
                                    )
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LiquidGlassBarStyle.entries.forEach { gs ->
                                    LiquidGlassPill(
                                        label = gs.displayName,
                                        selected = draft.glassStyle == gs,
                                        onClick = { pushDraft { it.copy(glassStyle = gs) } }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ColorChipButton("Primary Tint", draft.primaryColorHex, Modifier.weight(1f)) {
                                    colorPickerTarget = "GLASS_PRIMARY"
                                }
                                ColorChipButton("Secondary Tint", draft.secondaryColorHex, Modifier.weight(1f)) {
                                    colorPickerTarget = "GLASS_SECONDARY"
                                }
                            }
                            StudioSlider("Transparency (${(draft.transparency * 100).roundToInt()}%)", draft.transparency, 0.35f..0.98f) { v ->
                                pushDraft { it.copy(transparency = v) }
                            }
                            StudioSlider("Frost Blur (${(draft.blurIntensity * 100).roundToInt()}%)", draft.blurIntensity, 0f..1f) { v ->
                                pushDraft { it.copy(blurIntensity = v) }
                            }
                            StudioSwitchRow("Material You Dynamic (API 31+)", draft.useMaterialYouDynamic) { v ->
                                pushDraft { it.copy(useMaterialYouDynamic = v) }
                            }
                            StudioSwitchRow("AGSL Rim Refraction (API 33+)", draft.refractionEnabled) { v ->
                                pushDraft { it.copy(refractionEnabled = v) }
                            }
                            StudioSwitchRow("Tilt Sheen Reflection", draft.tiltReflectionEnabled) { v ->
                                pushDraft { it.copy(tiltReflectionEnabled = v) }
                            }
                            StudioSwitchRow("Auto Contrast Protection", draft.contrastAutoProtect) { v ->
                                pushDraft { it.copy(contrastAutoProtect = v) }
                            }
                        }
                    }
                }

                StudioEditTab.ICONS -> item {
                    LiquidGlassCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Icons, Order, Size & Folders", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                DockIconRenderStyle.entries.forEach { rs ->
                                    LiquidGlassPill(
                                        label = rs.displayName,
                                        selected = draft.iconRenderStyle == rs,
                                        onClick = { pushDraft { it.copy(iconRenderStyle = rs) } }
                                    )
                                }
                                LiquidBarIconStyle.entries.forEach { st ->
                                    LiquidGlassPill(
                                        label = st.displayName,
                                        selected = draft.iconStyle == st,
                                        onClick = { pushDraft { it.copy(iconStyle = st) } }
                                    )
                                }
                            }
                            StudioSwitchRow("Show Labels", draft.showLabels) { v ->
                                pushDraft { it.copy(showLabels = v) }
                            }
                            StudioSlider("Global Icon Size (${draft.iconSizeDp.roundToInt()}dp)", draft.iconSizeDp, 16f..26f) { v ->
                                pushDraft { it.copy(iconSizeDp = v) }
                            }
                            DockLayoutEditorPanel(
                                config = draft,
                                installedApps = installedApps,
                                onUpdateConfig = { transform -> pushDraft(transform) }
                            )
                        }
                    }
                }

                StudioEditTab.GESTURES -> item {
                    LiquidGlassCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Motion, Scrubbing & Scroll Behavior", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            StudioSwitchRow("Whole-Screen Horizontal Swipe", draft.wholeScreenHorizontalSwipeEnabled) { v ->
                                pushDraft { it.copy(wholeScreenHorizontalSwipeEnabled = v) }
                            }
                            StudioSwitchRow("Press & Slide Scrubbing", draft.pressSlideScrubEnabled) { v ->
                                pushDraft { it.copy(pressSlideScrubEnabled = v) }
                            }
                            StudioSwitchRow("Auto-Hide on Scroll", draft.autoHideOnScroll) { v ->
                                pushDraft { it.copy(autoHideOnScroll = v) }
                            }
                            StudioSwitchRow("Contextual Expansion Row", draft.contextualRowEnabled) { v ->
                                pushDraft { it.copy(contextualRowEnabled = v) }
                            }
                            StudioSlider("Animation Speed (${String.format("%.2fx", draft.animationSpeed)})", draft.animationSpeed, 0.5f..2f) { v ->
                                pushDraft { it.copy(animationSpeed = v) }
                            }
                            StudioSlider("Swipe Sensitivity (${String.format("%.2fx", draft.swipeSensitivity)})", draft.swipeSensitivity, 0.5f..2f) { v ->
                                pushDraft { it.copy(swipeSensitivity = v) }
                            }
                            OutlinedButton(
                                onClick = {
                                    feedback.confirm()
                                    pushDraft { LiquidBarConfig(lastSelectedSection = it.lastSelectedSection) }
                                },
                                shape = CircleShape
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reset All Draft Settings")
                            }
                        }
                    }
                }

                StudioEditTab.MUSIC -> item {
                    LiquidGlassCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Real Music Reactive Sync", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            StudioSwitchRow("Dock Music Visualizer", draft.launcherVisualizerEnabled) { v ->
                                pushDraft { it.copy(launcherVisualizerEnabled = v) }
                            }
                            StudioSwitchRow("Album Art Color Sync (Palette)", draft.albumArtPaletteSync) { v ->
                                pushDraft { it.copy(albumArtPaletteSync = v) }
                            }
                            StudioSwitchRow("Floating Now Playing Bubble", draft.nowPlayingBubbleEnabled) { v ->
                                pushDraft { it.copy(nowPlayingBubbleEnabled = v) }
                            }
                            StudioSwitchRow("Hide Dock in Music Player", draft.hideDockOnMusicPlayer) { v ->
                                pushDraft { it.copy(hideDockOnMusicPlayer = v) }
                            }
                        }
                    }
                }
            }
        }
    }

    colorPickerTarget?.let { target ->
        val (title, hex, opacity) = when (target) {
            "BORDER_PRIMARY" -> Triple("Border Primary Color", draft.borderPrimaryHex, draft.borderOpacity)
            "BORDER_SECONDARY" -> Triple("Border Secondary Color", draft.borderSecondaryHex, draft.borderOpacity)
            "GLASS_PRIMARY" -> Triple("Dock Primary Tint", draft.primaryColorHex, 1f)
            else -> Triple("Dock Secondary Tint", draft.secondaryColorHex, 1f)
        }
        DockColorPickerDialog(
            title = title,
            initialHex = hex,
            initialOpacity = opacity,
            showOpacitySlider = target.startsWith("BORDER"),
            onConfirm = { newHex, newAlpha ->
                pushDraft { cfg ->
                    when (target) {
                        "BORDER_PRIMARY" -> cfg.copy(borderPrimaryHex = newHex, borderOpacity = newAlpha)
                        "BORDER_SECONDARY" -> cfg.copy(borderSecondaryHex = newHex, borderOpacity = newAlpha)
                        "GLASS_PRIMARY" -> cfg.copy(primaryColorHex = newHex)
                        else -> cfg.copy(secondaryColorHex = newHex)
                    }
                }
                colorPickerTarget = null
            },
            onDismiss = { colorPickerTarget = null }
        )
    }

    if (showUnsavedDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedDialog = false },
            title = { Text("Save Dock Changes?") },
            text = { Text("You have unsaved edits in Live Dock Studio. Apply them before leaving?") },
            confirmButton = {
                Button(onClick = {
                    showUnsavedDialog = false
                    onSaveConfig(draft)
                    onBack()
                }) { Text("Save & Exit") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        showUnsavedDialog = false
                        onBack()
                    }) { Text("Discard") }
                    TextButton(onClick = { showUnsavedDialog = false }) { Text("Keep Editing") }
                }
            }
        )
    }
}

@Composable
private fun StudioSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun StudioSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ColorChipButton(
    label: String,
    hex: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(parseHexColor(hex, Color.Cyan))
                .border(1.dp, Color.White, CircleShape)
        )
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text(hex, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
