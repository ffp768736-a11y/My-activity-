package com.example.core.navigation

import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.LocalLiquidGlassConfig
import com.example.core.designsystem.parseHexColor
import com.example.core.feedback.LocalFeedbackManager
import com.example.core.navigation.dock.DockFeatureRegistry
import com.example.core.navigation.dock.DockShapeSpec
import com.example.core.navigation.dock.LiquidDockMorphShape
import com.example.core.navigation.dock.computePerimeterSeekFraction
import com.example.core.navigation.dock.createGlassRefractionRenderEffect
import com.example.core.navigation.dock.dockItemTapGestures
import com.example.core.navigation.dock.dockNeonBorder
import com.example.core.navigation.dock.dockPressSlideScrub
import com.example.core.navigation.dock.rememberForegroundTiltOffset
import com.example.core.navigation.dock.rememberIsSystemPowerSaveMode
import com.example.core.navigation.dock.resolveDockCapabilities
import com.example.core.navigation.dock.resolveDockPalette
import com.example.core.navigation.dock.resolveScrubbedItemIndex
import com.example.core.navigation.dock.resolveSwipeSlot
import com.example.features.music.ui.formatMusicDuration
import com.example.features.visualizer.model.AudioSpectrumFrame
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

internal data class ScrollStepResult(
    val nextVisible: Boolean,
    val nextAccumulatedDelta: Float,
    val transitioned: Boolean
)

/**
 * Pure, testable hysteresis state transition for Liquid Bar scroll hiding/showing.
 * Negative dy = finger swiping UP (scrolling down through content -> hides bar).
 * Positive dy = finger swiping DOWN (scrolling back up -> reveals bar).
 */
internal fun computeScrollVisibilityTransition(
    dy: Float,
    currentlyVisible: Boolean,
    accumulatedDelta: Float,
    swipeSensitivity: Float,
    elapsedSinceLastFlipMs: Long,
    cooldownMs: Long = 30L
): ScrollStepResult {
    val sens = swipeSensitivity.coerceIn(0.5f, 2.0f)
    val hideThreshold = -20f / sens
    val showThreshold = 10f / sens

    // Small dead-band to ignore micro-jitter
    if (dy in -1.5f..1.5f) {
        return ScrollStepResult(currentlyVisible, accumulatedDelta, transitioned = false)
    }

    // Direction change detection: reset accumulator if scrolling direction reverses
    val nextAccum = if ((accumulatedDelta > 0f && dy < 0f) || (accumulatedDelta < 0f && dy > 0f)) {
        dy
    } else {
        accumulatedDelta + dy
    }

    if (dy < 0f) {
        // Scrolling down (content moving up, finger moving up) -> hide bar instantly
        if (currentlyVisible && nextAccum <= hideThreshold && elapsedSinceLastFlipMs >= cooldownMs) {
            return ScrollStepResult(nextVisible = false, nextAccumulatedDelta = 0f, transitioned = true)
        }
        return ScrollStepResult(currentlyVisible, nextAccum.coerceAtLeast(-200f), transitioned = false)
    } else {
        // Scrolling up (content moving down, finger moving down) -> show bar instantly
        if (!currentlyVisible && nextAccum >= showThreshold && elapsedSinceLastFlipMs >= cooldownMs) {
            return ScrollStepResult(nextVisible = true, nextAccumulatedDelta = 0f, transitioned = true)
        }
        return ScrollStepResult(currentlyVisible, nextAccum.coerceAtMost(200f), transitioned = false)
    }
}

@Stable
class LiquidBarScrollState(
    var autoHideEnabled: Boolean = false,
    var swipeSensitivity: Float = 1.0f,
    var autoHideShowDelayMs: Int = 700,
    var isContextualExpanded: Boolean = true,
    var onCollapseContextualFirst: (() -> Unit)? = null
) {
    var isBarVisible: Boolean by mutableStateOf(true)
        private set

    var lastScrollEventTimeMs: Long by mutableStateOf(0L)
        private set

    private var accumulatedDelta: Float = 0f
    private var lastFlipTimeMs: Long = 0L

    fun show() {
        isBarVisible = true
        accumulatedDelta = 0f
    }

    fun hide() {
        if (autoHideEnabled) {
            isBarVisible = false
            lastFlipTimeMs = SystemClock.uptimeMillis()
            accumulatedDelta = 0f
        }
    }

    val nestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (!autoHideEnabled || source != NestedScrollSource.UserInput) return Offset.Zero
            val dy = available.y
            if (kotlin.math.abs(dy) < 0.5f) return Offset.Zero
            val now = SystemClock.uptimeMillis()
            lastScrollEventTimeMs = now

            val result = computeScrollVisibilityTransition(
                dy = dy,
                currentlyVisible = isBarVisible,
                accumulatedDelta = accumulatedDelta,
                swipeSensitivity = swipeSensitivity,
                elapsedSinceLastFlipMs = (now - lastFlipTimeMs).coerceAtLeast(0L),
                cooldownMs = 80L
            )
            accumulatedDelta = result.nextAccumulatedDelta
            if (result.transitioned) {
                isBarVisible = result.nextVisible
                lastFlipTimeMs = now
            }
            return Offset.Zero
        }
    }
}

@Composable
fun rememberLiquidBarScrollState(
    autoHideEnabled: Boolean,
    swipeSensitivity: Float,
    autoHideShowDelayMs: Int = 700,
    isContextualExpanded: Boolean = true,
    onCollapseContextualFirst: (() -> Unit)? = null
): LiquidBarScrollState {
    val state = remember {
        LiquidBarScrollState(
            autoHideEnabled = autoHideEnabled,
            swipeSensitivity = swipeSensitivity,
            autoHideShowDelayMs = autoHideShowDelayMs,
            isContextualExpanded = isContextualExpanded,
            onCollapseContextualFirst = onCollapseContextualFirst
        )
    }
    LaunchedEffect(autoHideEnabled, swipeSensitivity, autoHideShowDelayMs, isContextualExpanded, onCollapseContextualFirst) {
        state.autoHideEnabled = autoHideEnabled
        state.swipeSensitivity = swipeSensitivity
        state.autoHideShowDelayMs = autoHideShowDelayMs.coerceIn(250, 3000)
        state.isContextualExpanded = isContextualExpanded
        state.onCollapseContextualFirst = onCollapseContextualFirst
        if (!autoHideEnabled) state.show()
    }
    LaunchedEffect(state.lastScrollEventTimeMs, state.isBarVisible, autoHideEnabled, autoHideShowDelayMs) {
        if (autoHideEnabled && !state.isBarVisible && state.lastScrollEventTimeMs > 0L) {
            delay(autoHideShowDelayMs.coerceIn(250, 3000).toLong())
            state.show()
        }
    }
    return state
}

@Immutable
private sealed interface DockRenderEntry {
    val id: String
    val label: String

    data class SectionEntry(val section: MainSection) : DockRenderEntry {
        override val id: String = section.key
        override val label: String = section.label
    }

    data class ShortcutEntry(val shortcut: DockPinnedShortcut) : DockRenderEntry {
        override val id: String = shortcut.id
        override val label: String = shortcut.title
    }

    data class FolderEntry(val folder: DockIconFolder) : DockRenderEntry {
        override val id: String = folder.id
        override val label: String = folder.title
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContextualLiquidBar(
    activeSection: MainSection,
    barConfig: LiquidBarConfig,
    isMusicPlayerTab: Boolean,
    isLauncherActive: Boolean,
    onExpandNotificationShade: () -> Unit,
    isMusicPlayingForBar: Boolean,
    spectrum: AudioSpectrumFrame,
    scrollState: LiquidBarScrollState,
    onSelectSection: (MainSection) -> Unit,
    onContextualAction: (ContextualShortcut) -> Unit,
    modifier: Modifier = Modifier,
    pagerOffsetFraction: Float = 0f,
    contextualExpanded: Boolean = true,
    onSetContextualExpanded: (Boolean) -> Unit = {},
    onExecuteGestureAction: (DockGestureAction, MainSection?) -> Unit = { action, targetSection ->
        when (action) {
            DockGestureAction.OPEN_SECTION -> targetSection?.let(onSelectSection)
            DockGestureAction.OPEN_APPS_HUB -> onSelectSection(MainSection.APPS)
            DockGestureAction.OPEN_AI_HUB -> onSelectSection(MainSection.AI_HUB)
            DockGestureAction.EXPAND_SHADE -> onExpandNotificationShade()
            else -> Unit
        }
    },
    onExecutePinnedShortcut: (DockPinnedShortcut) -> Unit = {},
    albumPrimaryOverride: Color? = null,
    albumSecondaryOverride: Color? = null,
    isForegroundActive: Boolean = true,
    applyNavigationBarsPadding: Boolean = true,
    musicSeekProgress: Float? = null,
    musicDurationMs: Long = 0L,
    canSeekMusic: Boolean = false,
    onSeekMusicFraction: ((Float) -> Unit)? = null
) {
    val appAppearance = LocalLiquidGlassConfig.current
    val feedback = LocalFeedbackManager.current
    val isPowerSave = rememberIsSystemPowerSaveMode()
    val capabilities = remember(barConfig, isPowerSave, appAppearance.reduceMotion) {
        resolveDockCapabilities(barConfig, isPowerSave, appAppearance.reduceMotion)
    }

    val palette = resolveDockPalette(
        config = barConfig,
        systemIsDark = appAppearance.isDarkEffective,
        colorScheme = MaterialTheme.colorScheme,
        albumPrimaryOverride = albumPrimaryOverride,
        albumSecondaryOverride = albumSecondaryOverride
    )

    val tiltOffset by rememberForegroundTiltOffset(enabled = capabilities.allowTiltReflection && isForegroundActive)

    // Smooth shape morphing whenever DockShapeType or radii change
    val targetShapeSpec = remember(barConfig) { DockShapeSpec.fromConfig(barConfig) }
    var previousShapeSpec by remember { mutableStateOf(targetShapeSpec) }
    val shapeMorphProgress = remember { Animatable(1f) }
    LaunchedEffect(targetShapeSpec) {
        if (targetShapeSpec != previousShapeSpec) {
            shapeMorphProgress.snapTo(0f)
            shapeMorphProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            previousShapeSpec = targetShapeSpec
        }
    }
    val barShape = remember(previousShapeSpec, targetShapeSpec, shapeMorphProgress.value) {
        LiquidDockMorphShape(previousShapeSpec, targetShapeSpec, shapeMorphProgress.value)
    }

    // Build ordered entries (sections + pinned dock shortcuts + icon folders).
    // Private Space is always a permanent entry inside the Main Navigation Bar.
    val allOrderedEntries = remember(
        barConfig.orderedItemIds,
        barConfig.hiddenSectionKeys,
        barConfig.pinnedDockShortcuts,
        barConfig.iconFolders
    ) {
        val hidden = barConfig.hiddenSectionKeys.toSet() - MainSection.PRIVATE_SPACE.key
        val folderMemberIds = barConfig.iconFolders.flatMap { it.memberIds }.toSet()
        val byId = buildMap<String, DockRenderEntry> {
            MainSection.entries.forEach { put(it.key, DockRenderEntry.SectionEntry(it)) }
            barConfig.pinnedDockShortcuts.forEach { put(it.id, DockRenderEntry.ShortcutEntry(it)) }
            barConfig.iconFolders.forEach { put(it.id, DockRenderEntry.FolderEntry(it)) }
        }
        val list = barConfig.orderedItemIds.mapNotNull { id ->
            if (hidden.contains(id) || folderMemberIds.contains(id)) null else byId[id]
        }.toMutableList()
        if (list.none { it is DockRenderEntry.SectionEntry && it.section == MainSection.PRIVATE_SPACE }) {
            list.add(DockRenderEntry.SectionEntry(MainSection.PRIVATE_SPACE))
        }
        // Guarantee at least HOME if user hid all other MainSections
        if (list.none { it is DockRenderEntry.SectionEntry && it.section != MainSection.PRIVATE_SPACE }) {
            list.add(0, DockRenderEntry.SectionEntry(MainSection.HOME))
        }
        list.toList()
    }

    var activeFolderDialog by remember { mutableStateOf<DockIconFolder?>(null) }

    val shortcuts = remember(
        activeSection,
        barConfig.contextualRowEnabled,
        isMusicPlayerTab,
        barConfig.customFeatures,
        barConfig.customContextualBySection
    ) {
        if (barConfig.contextualRowEnabled) {
            contextualShortcutsFor(
                section = activeSection,
                isMusicPlayerTab = isMusicPlayerTab,
                liquidBarConfig = barConfig
            )
        } else {
            emptyList()
        }
    }

    // Auto-collapse timer for contextual row when configured (> 0s)
    LaunchedEffect(contextualExpanded, barConfig.contextualAutoCollapseSeconds, activeSection) {
        val sec = barConfig.contextualAutoCollapseSeconds
        if (contextualExpanded && sec > 0) {
            delay(sec * 1000L)
            onSetContextualExpanded(false)
        }
    }

    val effectiveAnimSpeed = barConfig.animationSpeed.coerceIn(0.5f, 2.0f)
    val animDurationMs = if (capabilities.effectivePerformanceMode == DockPerformanceMode.BATTERY_SAVER || appAppearance.reduceMotion) {
        120
    } else {
        (260f / effectiveAnimSpeed).toInt().coerceIn(110, 520)
    }
    val hideAnimDurationMs = (240f / barConfig.scrollHideSpeed.coerceIn(0.5f, 2.0f)).toInt().coerceIn(100, 480)

    val scale = barConfig.barScale.coerceIn(0.85f, 1.20f)
    val activeSlotIndex = allOrderedEntries.indexOfFirst {
        it is DockRenderEntry.SectionEntry && it.section == activeSection
    }

    val dockScope = rememberCoroutineScope()
    val dockListState = rememberLazyListState()
    LaunchedEffect(activeSlotIndex, allOrderedEntries.size) {
        if (activeSlotIndex >= 0) {
            val info = dockListState.layoutInfo
            val visibleItem = info.visibleItemsInfo.firstOrNull { it.index == activeSlotIndex }
            val fullyVisible = visibleItem != null &&
                visibleItem.offset >= info.viewportStartOffset &&
                visibleItem.offset + visibleItem.size <= info.viewportEndOffset
            if (!fullyVisible) {
                dockListState.animateScrollToItem(activeSlotIndex)
            }
        }
    }

    val dockEdgeHiddenCounts by remember(allOrderedEntries.size) {
        derivedStateOf {
            val info = dockListState.layoutInfo
            val visible = info.visibleItemsInfo
            if (visible.isEmpty()) {
                0 to 0
            } else {
                val start = info.viewportStartOffset
                val end = info.viewportEndOffset
                val firstIdx = visible.firstOrNull { it.offset + it.size * 0.5f >= start }?.index
                    ?: dockListState.firstVisibleItemIndex
                val lastIdx = visible.lastOrNull { it.offset + it.size * 0.5f <= end }?.index
                    ?: visible.last().index
                val left = firstIdx.coerceIn(0, allOrderedEntries.size)
                val right = (allOrderedEntries.size - 1 - lastIdx).coerceIn(0, allOrderedEntries.size)
                left to right
            }
        }
    }

    val horizontalAlign = when (barConfig.barAlignment) {
        DockHorizontalAlignment.LEFT -> Alignment.BottomStart
        DockHorizontalAlignment.RIGHT -> Alignment.BottomEnd
        DockHorizontalAlignment.CENTER -> Alignment.BottomCenter
    }
    val containerMaxWidth = when {
        barConfig.position == LiquidBarPosition.BOTTOM_DOCKED || barConfig.widthMode == DockWidthMode.FULL_WIDTH -> 960.dp
        barConfig.position == LiquidBarPosition.BOTTOM_COMPACT -> 560.dp
        else -> 720.dp
    }
    val outerHorizontalPadding = when {
        barConfig.position == LiquidBarPosition.BOTTOM_DOCKED || barConfig.widthMode == DockWidthMode.FULL_WIDTH -> 0.dp
        else -> barConfig.horizontalMarginDp.coerceIn(4f, 28f).dp
    }
    val outerBottomPadding = when {
        barConfig.position == LiquidBarPosition.BOTTOM_DOCKED -> 0.dp
        else -> barConfig.bottomElevationDp.coerceIn(0f, 36f).dp
    }

    val effectiveBarVisible = scrollState.isBarVisible &&
        !(barConfig.hideDockOnMusicPlayer && activeSection == MainSection.MUSIC && isMusicPlayerTab)

    val musicReactiveEnabled = isForegroundActive &&
        barConfig.launcherVisualizerEnabled &&
        isMusicPlayingForBar &&
        capabilities.effectivePerformanceMode != DockPerformanceMode.BATTERY_SAVER &&
        spectrum.overallEnergy > 0.005f

    val beatBoost = if (musicReactiveEnabled &&
        (barConfig.musicEffectModes.contains("BORDER_PULSE") || barConfig.hasVisualEffect("effect_beat_border"))
    ) {
        (spectrum.bassEnergy * 0.45f + spectrum.beatPulse * 0.35f).coerceIn(0f, 1f)
    } else 0f

    var barSizePx by remember { mutableStateOf(IntSize.Zero) }
    var isScrubbingBorder by remember { mutableStateOf(false) }
    var scrubBorderFraction by remember { mutableFloatStateOf(0f) }
    val effectiveBorderSeekProgress = when {
        isScrubbingBorder -> scrubBorderFraction
        musicSeekProgress != null -> musicSeekProgress.coerceIn(0f, 1f)
        else -> null
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (applyNavigationBarsPadding) Modifier.navigationBarsPadding() else Modifier)
            .padding(start = outerHorizontalPadding, end = outerHorizontalPadding, bottom = outerBottomPadding),
        contentAlignment = horizontalAlign
    ) {
        AnimatedVisibility(
            visible = effectiveBarVisible,
            enter = slideInVertically(tween(hideAnimDurationMs)) { it } + fadeIn(tween(hideAnimDurationMs)),
            exit = slideOutVertically(tween(hideAnimDurationMs)) { it } + fadeOut(tween(hideAnimDurationMs))
        ) {
            val widthMod = when (barConfig.widthMode) {
                DockWidthMode.FIT_CONTENT -> Modifier.wrapContentWidth().widthIn(max = containerMaxWidth)
                else -> Modifier.widthIn(max = containerMaxWidth).fillMaxWidth()
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Separate, permanent Contextual Pills row directly above the Main Navigation Bar
                AnimatedVisibility(
                    visible = shortcuts.isNotEmpty(),
                    enter = expandVertically(tween(animDurationMs)) + fadeIn(tween(animDurationMs)),
                    exit = shrinkVertically(tween(animDurationMs)) + fadeOut(tween(animDurationMs))
                ) {
                    AnimatedContent(
                        targetState = activeSection,
                        transitionSpec = {
                            sectionContextualTransitionSpec(
                                targetSection = targetState,
                                durationMs = animDurationMs,
                                reduceMotion = appAppearance.reduceMotion
                            )
                        },
                        label = "sectionContextualPillsAnimation",
                        modifier = widthMod.testTag("contextual_pills_row_${activeSection.key}")
                    ) { animSection ->
                        val sectionShortcuts = remember(
                            animSection,
                            barConfig.contextualRowEnabled,
                            isMusicPlayerTab,
                            barConfig.customFeatures,
                            barConfig.customContextualBySection
                        ) {
                            contextualShortcutsFor(
                                section = animSection,
                                isMusicPlayerTab = isMusicPlayerTab,
                                liquidBarConfig = barConfig
                            )
                        }
                        if (sectionShortcuts.isNotEmpty()) {
                            val pillListState = rememberLazyListState()
                            val pillEdgeCounts by remember(sectionShortcuts.size) {
                                derivedStateOf {
                                    val info = pillListState.layoutInfo
                                    val visible = info.visibleItemsInfo
                                    if (visible.isEmpty()) {
                                        0 to 0
                                    } else {
                                        val start = info.viewportStartOffset
                                        val end = info.viewportEndOffset
                                        val firstIdx = visible.firstOrNull { it.offset + it.size * 0.5f >= start }?.index
                                            ?: pillListState.firstVisibleItemIndex
                                        val lastIdx = visible.lastOrNull { it.offset + it.size * 0.5f <= end }?.index
                                            ?: visible.last().index
                                        firstIdx.coerceIn(0, sectionShortcuts.size) to
                                            (sectionShortcuts.size - 1 - lastIdx).coerceIn(0, sectionShortcuts.size)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .background(
                                        palette.glassFill,
                                        CircleShape
                                    )
                                    .border(
                                        width = 0.9.dp,
                                        brush = Brush.horizontalGradient(
                                            listOf(
                                                palette.primaryAccent.copy(alpha = 0.50f),
                                                Color.White.copy(alpha = if (palette.isDarkGlass) 0.22f else 0.72f),
                                                palette.secondaryAccent.copy(alpha = 0.45f)
                                            )
                                        ),
                                        shape = CircleShape
                                    )
                                    .padding(horizontal = 6.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AnimatedVisibility(visible = pillEdgeCounts.first > 0) {
                                    DockHiddenCountChip(
                                        count = pillEdgeCounts.first,
                                        isLeft = true,
                                        accent = palette.primaryAccent,
                                        textColor = palette.activeContentColor,
                                        onClick = {
                                            dockScope.launch {
                                                pillListState.animateScrollToItem(
                                                    (pillListState.firstVisibleItemIndex - 2).coerceAtLeast(0)
                                                )
                                            }
                                        },
                                        modifier = Modifier.testTag("contextual_pills_hidden_left")
                                    )
                                }
                                LazyRow(
                                    state = pillListState,
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    contentPadding = PaddingValues(horizontal = 4.dp)
                                ) {
                                    items(sectionShortcuts.distinctBy { it.id }, key = { "${animSection.key}_${it.id}" }) { shortcut ->
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(palette.chipFill, CircleShape)
                                                .border(
                                                    width = 0.8.dp,
                                                    color = palette.primaryAccent.copy(alpha = 0.45f),
                                                    shape = CircleShape
                                                )
                                                .clickable {
                                                    feedback.selection()
                                                    onContextualAction(shortcut)
                                                }
                                                .testTag("contextual_${shortcut.id}")
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = shortcut.label,
                                                style = MaterialTheme.typography.labelLarge.copy(fontSize = (11.5f * scale).sp),
                                                color = palette.activeContentColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                AnimatedVisibility(visible = pillEdgeCounts.second > 0) {
                                    DockHiddenCountChip(
                                        count = pillEdgeCounts.second,
                                        isLeft = false,
                                        accent = palette.secondaryAccent,
                                        textColor = palette.activeContentColor,
                                        onClick = {
                                            dockScope.launch {
                                                pillListState.animateScrollToItem(
                                                    (pillListState.firstVisibleItemIndex + 2).coerceAtMost(sectionShortcuts.lastIndex.coerceAtLeast(0))
                                                )
                                            }
                                        },
                                        modifier = Modifier.testTag("contextual_pills_hidden_right")
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = isScrubbingBorder && musicDurationMs > 0L,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    val previewMs = (musicDurationMs * scrubBorderFraction.coerceIn(0f, 1f)).toLong()
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF0A1024).copy(alpha = 0.90f), CircleShape)
                            .border(1.dp, palette.primaryAccent.copy(alpha = 0.75f), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .testTag("liquid_border_seek_tooltip")
                    ) {
                        Text(
                            text = "${formatMusicDuration(previewMs)} / ${formatMusicDuration(musicDurationMs)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }

                // Main Liquid Navigation Bar (horizontally swipeable inside fixed dock frame, zero "More" menu)
                Box(
                    modifier = widthMod
                        .onSizeChanged { barSizePx = it }
                        .semantics {
                            customActions = listOf(
                                CustomAccessibilityAction("Toggle Contextual Shortcuts") {
                                    onSetContextualExpanded(!contextualExpanded)
                                    true
                                },
                                CustomAccessibilityAction("Hide Dock") {
                                    scrollState.hide()
                                    true
                                }
                            )
                        }
                        .then(
                            if (barConfig.glowIntensity > 0.12f || barConfig.hasVisualEffect("effect_neon_rim") || effectiveBorderSeekProgress != null) {
                                Modifier.shadow(
                                    elevation = (8f * barConfig.glowIntensity + beatBoost * 10f).dp,
                                    shape = barShape,
                                    ambientColor = palette.primaryAccent.copy(alpha = 0.45f),
                                    spotColor = palette.secondaryAccent.copy(alpha = 0.45f)
                                )
                            } else Modifier
                        )
                        .clip(barShape)
                        .dockNeonBorder(
                            config = barConfig,
                            shape = barShape,
                            primaryColor = palette.primaryAccent,
                            secondaryColor = palette.secondaryAccent,
                            allowContinuousAnimation = capabilities.allowContinuousBorderAnim && isForegroundActive,
                            musicEnergy = if (musicReactiveEnabled) spectrum.overallEnergy else 0f,
                            musicBeat = if (musicReactiveEnabled) spectrum.beatPulse else 0f,
                            musicSeekProgress = effectiveBorderSeekProgress,
                            isMusicSeeking = isScrubbingBorder,
                            musicSeekAccent = albumPrimaryOverride ?: palette.primaryAccent
                        )
                        .pointerInput(barConfig.swipeSensitivity, barConfig.gestureBindings, activeSection) {
                            var accumX = 0f
                            var accumY = 0f
                            var handled = false
                            detectDragGestures(
                                onDragStart = {
                                    accumX = 0f
                                    accumY = 0f
                                    handled = false
                                },
                                onDrag = { _, dragAmount ->
                                    if (handled) return@detectDragGestures
                                    accumX += dragAmount.x
                                    accumY += dragAmount.y
                                    val slot = resolveSwipeSlot(accumX, accumY, barConfig.swipeSensitivity)
                                    if (slot == DockGestureSlot.SWIPE_UP || slot == DockGestureSlot.SWIPE_DOWN) {
                                        val action = barConfig.gestureActionFor(slot)
                                        if (action != DockGestureAction.NONE) {
                                            handled = true
                                            feedback.selection()
                                            onExecuteGestureAction(action, activeSection)
                                        }
                                    }
                                }
                            )
                        }
                ) {
                    // Dedicated Glass / Refraction / Tilt Sheen background layer (keeps icons & text crisp)
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(palette.glassFill, barShape)
                            .then(
                                if (capabilities.allowBackdropBlur) {
                                    Modifier
                                        .blur((barConfig.blurIntensity * 14f).dp)
                                        .background(palette.primaryAccent.copy(alpha = 0.04f))
                                } else Modifier
                            )
                            .then(
                                if (capabilities.allowAgslRefraction && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && barSizePx.width > 10) {
                                    Modifier.graphicsLayer {
                                        renderEffect = createGlassRefractionRenderEffect(
                                            widthPx = barSizePx.width.toFloat(),
                                            heightPx = barSizePx.height.toFloat(),
                                            tiltX = tiltOffset.x,
                                            tiltY = tiltOffset.y,
                                            intensity = barConfig.blurIntensity.coerceIn(0.2f, 0.9f)
                                        )
                                    }
                                } else Modifier
                            )
                    )

                    if (capabilities.allowTiltReflection) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = if (palette.isDarkGlass) 0.08f else 0.20f),
                                            Color.Transparent
                                        ),
                                        start = Offset(
                                            x = (0.25f + tiltOffset.x * 0.35f) * barSizePx.width,
                                            y = 0f
                                        ),
                                        end = Offset(
                                            x = (0.75f + tiltOffset.x * 0.35f) * barSizePx.width,
                                            y = barSizePx.height.toFloat()
                                        )
                                    )
                                )
                        )
                    }

                    // Real Music Reactive Wave / EQ Canvas inside Dock
                    val visAlpha by animateFloatAsState(
                        targetValue = if (musicReactiveEnabled && barConfig.musicEffectModes.contains("BAR_WAVE")) 1f else 0f,
                        animationSpec = tween(durationMillis = 320),
                        label = "launcherBarVisAlpha"
                    )
                    if (visAlpha > 0.01f) {
                        LauncherLiquidBarVisualizerCanvas(
                            spectrum = spectrum,
                            style = barConfig.launcherVisualizerStyle,
                            primaryColor = palette.primaryAccent,
                            secondaryColor = palette.secondaryAccent,
                            alphaScale = visAlpha,
                            modifier = Modifier.matchParentSize()
                        )
                    }

                    // Top-border Seek Scrub Strip (ONLY top border acts as seek bar; supports touch & drag)
                    if (effectiveBorderSeekProgress != null && canSeekMusic && onSeekMusicFraction != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(16.dp)
                                .zIndex(5f)
                                .testTag("liquid_border_seek_strip")
                                .pointerInput(musicDurationMs, canSeekMusic) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = true)
                                        down.consume()
                                        isScrubbingBorder = true
                                        scrubBorderFraction = computePerimeterSeekFraction(
                                            down.position.x,
                                            size.width.toFloat()
                                        )
                                        feedback.selection()
                                        try {
                                            var activeId = down.id
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == activeId }
                                                    ?: event.changes.firstOrNull()
                                                    ?: break
                                                activeId = change.id
                                                if (!change.pressed) {
                                                    scrubBorderFraction = computePerimeterSeekFraction(
                                                        change.position.x,
                                                        size.width.toFloat()
                                                    )
                                                    change.consume()
                                                    onSeekMusicFraction(scrubBorderFraction)
                                                    feedback.tap()
                                                    break
                                                } else {
                                                    change.consume()
                                                    scrubBorderFraction = computePerimeterSeekFraction(
                                                        change.position.x,
                                                        size.width.toFloat()
                                                    )
                                                }
                                            }
                                        } finally {
                                            isScrubbingBorder = false
                                        }
                                    }
                                }
                        )
                    }

                    val rowHeightDp = (barConfig.barHeightDp.coerceIn(52f, 84f) * scale).dp
                    val itemSpacing = barConfig.itemSpacingDp.coerceIn(0f, 14f).dp
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = barConfig.paddingHorizontalDp.coerceIn(4f, 20f).dp,
                                vertical = (barConfig.paddingVerticalDp.coerceIn(4f, 16f) * scale).dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AnimatedVisibility(visible = dockEdgeHiddenCounts.first > 0) {
                            DockHiddenCountChip(
                                count = dockEdgeHiddenCounts.first,
                                isLeft = true,
                                accent = palette.primaryAccent,
                                textColor = palette.activeContentColor,
                                onClick = {
                                    dockScope.launch {
                                        dockListState.animateScrollToItem(
                                            (dockListState.firstVisibleItemIndex - 2).coerceAtLeast(0)
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("dock_hidden_left_count")
                            )
                        }

                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .height(rowHeightDp)
                        ) {
                            val totalCount = allOrderedEntries.size.coerceAtLeast(1)
                            val slotTarget = if (totalCount <= 5) totalCount.toFloat() else 4.85f
                            val slotSpacing = itemSpacing * (slotTarget - 1f).coerceAtLeast(0f)
                            val cellWidthDp = ((maxWidth - slotSpacing) / slotTarget).coerceIn(58.dp, 88.dp)

                            LazyRow(
                                state = dockListState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("main_dock_swipe_row"),
                                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                items(allOrderedEntries, key = { it.id }) { entry ->
                                    val selected = entry is DockRenderEntry.SectionEntry && entry.section == activeSection
                                    val itemScale = (barConfig.perItemScaleMap[entry.id] ?: 1f).coerceIn(0.75f, 1.30f)
                                    DockItemCell(
                                        entry = entry,
                                        selected = selected,
                                        config = barConfig,
                                        scale = scale * itemScale,
                                        palette = palette,
                                        onSingleTap = {
                                            feedback.tap()
                                            when (entry) {
                                                is DockRenderEntry.SectionEntry -> onSelectSection(entry.section)
                                                is DockRenderEntry.ShortcutEntry -> onExecutePinnedShortcut(entry.shortcut)
                                                is DockRenderEntry.FolderEntry -> activeFolderDialog = entry.folder
                                            }
                                        },
                                        onDoubleTap = {
                                            feedback.selection()
                                            val action = barConfig.gestureActionFor(DockGestureSlot.DOUBLE_TAP)
                                            val targetSec = (entry as? DockRenderEntry.SectionEntry)?.section
                                            onExecuteGestureAction(action, targetSec)
                                        },
                                        onLongPress = {
                                            feedback.longPress()
                                            val action = barConfig.gestureActionFor(DockGestureSlot.LONG_PRESS)
                                            if (action == DockGestureAction.EXPAND_CONTEXTUAL) {
                                                onSetContextualExpanded(!contextualExpanded)
                                            } else {
                                                onExecuteGestureAction(action, (entry as? DockRenderEntry.SectionEntry)?.section)
                                            }
                                        },
                                        modifier = Modifier
                                            .width(cellWidthDp)
                                            .height(rowHeightDp)
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = dockEdgeHiddenCounts.second > 0) {
                            DockHiddenCountChip(
                                count = dockEdgeHiddenCounts.second,
                                isLeft = false,
                                accent = palette.secondaryAccent,
                                textColor = palette.activeContentColor,
                                onClick = {
                                    dockScope.launch {
                                        dockListState.animateScrollToItem(
                                            (dockListState.firstVisibleItemIndex + 2).coerceAtMost(allOrderedEntries.lastIndex.coerceAtLeast(0))
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("dock_hidden_right_count")
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = !effectiveBarVisible,
            enter = fadeIn(tween(hideAnimDurationMs)),
            exit = fadeOut(tween(hideAnimDurationMs))
        ) {
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(palette.restorePillBg, CircleShape)
                    .border(1.dp, palette.primaryAccent.copy(alpha = 0.55f), CircleShape)
                    .clickable {
                        feedback.tap()
                        scrollState.show()
                    }
                    .testTag("liquid_bar_restore_pill")
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Show navigation bar",
                    tint = palette.primaryAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = activeSection.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.activeContentColor
                )
            }
        }
    }

    activeFolderDialog?.let { folder ->
        val folderEntries = remember(folder, barConfig.pinnedDockShortcuts) {
            val secMap = MainSection.entries.associateBy { it.key }
            val shortcutMap = barConfig.pinnedDockShortcuts.associateBy { it.id }
            folder.memberIds.mapNotNull { id ->
                secMap[id]?.let { DockRenderEntry.SectionEntry(it) }
                    ?: shortcutMap[id]?.let { DockRenderEntry.ShortcutEntry(it) }
            }
        }
        AlertDialog(
            onDismissRequest = { activeFolderDialog = null },
            title = { Text(folder.title) },
            text = {
                if (folderEntries.isEmpty()) {
                    Text("This dock folder is empty. Add shortcuts in Dock Layout Editor.")
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        folderEntries.forEach { entry ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.chipFill)
                                    .clickable {
                                        feedback.tap()
                                        activeFolderDialog = null
                                        when (entry) {
                                            is DockRenderEntry.SectionEntry -> onSelectSection(entry.section)
                                            is DockRenderEntry.ShortcutEntry -> onExecutePinnedShortcut(entry.shortcut)
                                            is DockRenderEntry.FolderEntry -> activeFolderDialog = entry.folder
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(entry.label, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeFolderDialog = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun DockItemCell(
    entry: DockRenderEntry,
    selected: Boolean,
    config: LiquidBarConfig,
    scale: Float,
    palette: com.example.core.navigation.dock.ResolvedDockPalette,
    onSingleTap: () -> Unit,
    onDoubleTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1.0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 550f),
        label = "dockItemSquish"
    )

    val iconVec = when (entry) {
        is DockRenderEntry.SectionEntry -> when (config.iconStyle) {
            LiquidBarIconStyle.ALWAYS_FILLED -> entry.section.selectedIcon
            LiquidBarIconStyle.ALWAYS_OUTLINED -> entry.section.unselectedIcon
            LiquidBarIconStyle.FILLED_ACTIVE, LiquidBarIconStyle.ICON_ONLY ->
                if (selected) entry.section.selectedIcon else entry.section.unselectedIcon
        }
        is DockRenderEntry.ShortcutEntry -> DockFeatureRegistry.iconForKey(entry.shortcut.iconKey)
        is DockRenderEntry.FolderEntry -> Icons.Rounded.Folder
    }

    val iconTint = when (config.iconRenderStyle) {
        DockIconRenderStyle.MONOCHROME ->
            if (selected) palette.activeContentColor else palette.inactiveContentColor
        DockIconRenderStyle.GLASS_TINTED ->
            if (selected) palette.primaryAccent else palette.primaryAccent.copy(alpha = 0.62f)
        DockIconRenderStyle.ORIGINAL -> when {
            selected -> palette.primaryAccent
            entry is DockRenderEntry.ShortcutEntry -> parseHexColor(entry.shortcut.accentHex, palette.inactiveContentColor)
            entry is DockRenderEntry.FolderEntry -> parseHexColor(entry.folder.accentHex, palette.primaryAccent)
            else -> palette.inactiveContentColor
        }
    }

    val showLabel = config.showLabels && config.iconStyle != LiquidBarIconStyle.ICON_ONLY
    val tag = when (entry) {
        is DockRenderEntry.SectionEntry -> "nav_tab_${entry.section.key}"
        else -> "nav_dock_${entry.id}"
    }

    val itemShape = RoundedCornerShape((18f * scale).dp)
    val pillBg by animateColorAsState(
        targetValue = if (selected) palette.activePillFill else Color.Transparent,
        animationSpec = tween(180),
        label = "dockCellActiveBg"
    )
    val pillBorder by animateColorAsState(
        targetValue = if (selected) palette.primaryAccent.copy(alpha = 0.60f) else Color.Transparent,
        animationSpec = tween(180),
        label = "dockCellActiveBorder"
    )

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(itemShape)
            .background(pillBg, itemShape)
            .then(
                if (selected) Modifier.border(1.dp, pillBorder, itemShape)
                else Modifier
            )
            .dockItemTapGestures(
                config = config,
                onPressChanged = { pressed = it },
                onSingleTap = onSingleTap,
                onDoubleTap = onDoubleTap,
                onLongPress = onLongPress
            )
            .testTag(tag)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = iconVec,
            contentDescription = entry.label,
            tint = iconTint,
            modifier = Modifier.size((config.iconSizeDp * scale).coerceIn(14f, 28f).dp)
        )
        if (showLabel) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = entry.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = (9.5f * scale).coerceIn(8f, 13f).sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) palette.activeContentColor else palette.inactiveContentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DockHiddenCountChip(
    count: Int,
    isLeft: Boolean,
    accent: Color,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.18f), CircleShape)
            .border(0.9.dp, accent.copy(alpha = 0.55f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        if (isLeft) {
            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = "$count hidden items on left",
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = textColor
            )
        } else {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = textColor
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "$count hidden items on right",
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

private fun sectionContextualTransitionSpec(
    targetSection: MainSection,
    durationMs: Int,
    reduceMotion: Boolean
): ContentTransform {
    if (reduceMotion) {
        return fadeIn(tween(80)) togetherWith fadeOut(tween(80))
    }
    return when (targetSection) {
        MainSection.HOME -> (scaleIn(
            initialScale = 0.88f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f)
        ) + fadeIn(tween(durationMs))) togetherWith (fadeOut(tween(110)) + scaleOut(targetScale = 0.94f))

        MainSection.ACTIVITY -> (slideInVertically(
            animationSpec = spring(dampingRatio = 0.65f, stiffness = 440f)
        ) { it / 2 } + fadeIn(tween(durationMs))) togetherWith (slideOutVertically(tween(110)) { -it / 3 } + fadeOut(tween(110)))

        MainSection.DIARY -> (expandHorizontally(
            expandFrom = Alignment.CenterHorizontally,
            animationSpec = spring(dampingRatio = 0.75f, stiffness = 360f)
        ) + fadeIn(tween(durationMs))) togetherWith (shrinkHorizontally(
            shrinkTowards = Alignment.CenterHorizontally,
            animationSpec = tween(110)
        ) + fadeOut(tween(100)))

        MainSection.AI_HUB -> (scaleIn(
            initialScale = 0.80f,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = 380f)
        ) + fadeIn(tween(durationMs))) togetherWith (scaleOut(targetScale = 1.06f, animationSpec = tween(110)) + fadeOut(tween(100)))

        MainSection.MUSIC -> (slideInVertically(
            animationSpec = spring(dampingRatio = 0.68f, stiffness = 400f)
        ) { it / 3 } + scaleIn(initialScale = 0.90f) + fadeIn(tween(durationMs))) togetherWith fadeOut(tween(100))

        MainSection.APPS -> (slideInHorizontally(
            animationSpec = spring(dampingRatio = 0.70f, stiffness = 420f)
        ) { it / 4 } + scaleIn(initialScale = 0.92f) + fadeIn(tween(durationMs))) togetherWith (slideOutHorizontally(tween(110)) { -it / 4 } + fadeOut(tween(100)))

        MainSection.TOOLS -> (slideInVertically(
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f)
        ) { -it / 3 } + scaleIn(initialScale = 0.92f) + fadeIn(tween(durationMs))) togetherWith fadeOut(tween(100))

        MainSection.PRIVATE_SPACE -> fadeIn(tween(100)) togetherWith fadeOut(tween(100))
    }
}

@Composable
private fun LauncherLiquidBarVisualizerCanvas(
    spectrum: AudioSpectrumFrame,
    style: LauncherBarVisualizerStyle,
    primaryColor: Color,
    secondaryColor: Color,
    alphaScale: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val bands = spectrum.bands
        if (bands.isEmpty()) return@Canvas

        if (style == LauncherBarVisualizerStyle.MINI_EQ_BARS || style == LauncherBarVisualizerStyle.MINI_EQ_AND_WAVE) {
            val barCount = 32
            val stepX = w / barCount
            val barW = (stepX * 0.45f).coerceAtLeast(2f)
            for (i in 0 until barCount) {
                val mirrorIdx = if (i < barCount / 2) {
                    (barCount / 2 - 1 - i)
                } else {
                    (i - barCount / 2)
                }
                val bIdx = ((mirrorIdx.toFloat() / (barCount / 2)) * bands.lastIndex).toInt().coerceIn(0, bands.lastIndex)
                val mag = bands[bIdx].coerceIn(0f, 1f)
                if (mag > 0.01f) {
                    val barH = (h * 0.42f * mag).coerceAtLeast(2f)
                    val color = lerp(primaryColor, secondaryColor, i.toFloat() / barCount)
                        .copy(alpha = (0.28f + mag * 0.45f) * alphaScale)
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(i * stepX + (stepX - barW) / 2f, h - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }
        }

        if (style == LauncherBarVisualizerStyle.GLOWING_WAVE || style == LauncherBarVisualizerStyle.MINI_EQ_AND_WAVE) {
            val wf = spectrum.waveform
            if (wf.isNotEmpty() && w > 2f && h > 8f) {
                val pts = 40
                val path = Path()
                val amp = (h * 0.24f) * (0.35f + spectrum.overallEnergy * 1.15f)
                val baseY = h * 0.72f
                val maxY = (h - 4f).coerceAtLeast(4f)
                for (i in 0 until pts) {
                    val t = i.toFloat() / (pts - 1)
                    val wfIdx = (t * (wf.size - 1)).toInt().coerceIn(0, wf.lastIndex)
                    val bandIdx = (t * (bands.size - 1)).toInt().coerceIn(0, bands.lastIndex)
                    val sample = wf[wfIdx] * 0.65f + bands[bandIdx] * sin(t * PI.toFloat() * 4f) * 0.5f
                    val y = (baseY + sample * amp).coerceIn(4f, maxY)
                    val x = t * w
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(
                        listOf(
                            primaryColor.copy(alpha = 0.55f * alphaScale),
                            secondaryColor.copy(alpha = 0.65f * alphaScale),
                            primaryColor.copy(alpha = 0.55f * alphaScale)
                        )
                    ),
                    style = Stroke(width = (1.8f + spectrum.beatPulse * 1.8f).dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}
