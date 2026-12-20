package com.example.core.navigation.dock

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import com.example.core.navigation.DockGestureAction
import com.example.core.navigation.DockGestureSlot
import com.example.core.navigation.LiquidBarConfig
import kotlin.math.abs

/**
 * Pure scrub index helper: converts horizontal finger X inside a row of N equal-width items into
 * a safe 0..itemCount-1 item index for Press & Slide Scrubbing.
 */
fun resolveScrubbedItemIndex(
    localX: Float,
    containerWidth: Float,
    itemCount: Int
): Int {
    if (itemCount <= 1 || containerWidth <= 1f) return 0
    val fraction = (localX / containerWidth).coerceIn(0f, 0.9999f)
    return (fraction * itemCount).toInt().coerceIn(0, itemCount - 1)
}

/**
 * Resolves a directional drag offset (dx, dy) into the corresponding DockGestureSlot once it
 * exceeds the configured sensitivity threshold. Returns null while within deadzone.
 */
fun resolveSwipeSlot(
    dx: Float,
    dy: Float,
    swipeSensitivity: Float
): DockGestureSlot? {
    val threshold = (44f / swipeSensitivity.coerceIn(0.5f, 2.0f)).coerceIn(20f, 90f)
    val absX = abs(dx)
    val absY = abs(dy)
    if (absX < threshold && absY < threshold) return null
    return if (absY >= absX) {
        if (dy < 0f) DockGestureSlot.SWIPE_UP else DockGestureSlot.SWIPE_DOWN
    } else {
        if (dx < 0f) DockGestureSlot.SWIPE_LEFT else DockGestureSlot.SWIPE_RIGHT
    }
}

/**
 * Zero-delay item tap modifier: only enables double-tap waiting if DOUBLE_TAP is assigned in config.
 */
fun Modifier.dockItemTapGestures(
    config: LiquidBarConfig,
    onPressChanged: (Boolean) -> Unit = {},
    onSingleTap: () -> Unit,
    onDoubleTap: () -> Unit,
    onLongPress: () -> Unit
): Modifier {
    val doubleTapAssigned = config.isDoubleTapEnabled()
    val longPressAssigned = config.gestureActionFor(DockGestureSlot.LONG_PRESS) != DockGestureAction.NONE
    return this.pointerInput(doubleTapAssigned, longPressAssigned) {
        detectTapGestures(
            onPress = {
                onPressChanged(true)
                try {
                    tryAwaitRelease()
                } finally {
                    onPressChanged(false)
                }
            },
            onTap = { onSingleTap() },
            onDoubleTap = if (doubleTapAssigned) { _ -> onDoubleTap() } else null,
            onLongPress = if (longPressAssigned) { _ -> onLongPress() } else null
        )
    }
}

/**
 * Press-and-slide scrubbing across dock items without fighting vertical swipe triggers.
 */
fun Modifier.dockPressSlideScrub(
    enabled: Boolean,
    itemCount: Int,
    onScrubStart: () -> Unit,
    onScrubItemIndex: (Int) -> Unit,
    onScrubEnd: () -> Unit
): Modifier {
    if (!enabled || itemCount <= 1) return this
    return this.pointerInput(enabled, itemCount) {
        var lastIndex = -1
        detectDragGesturesAfterLongPress(
            onDragStart = { startOffset ->
                lastIndex = resolveScrubbedItemIndex(startOffset.x, size.width.toFloat(), itemCount)
                onScrubStart()
                onScrubItemIndex(lastIndex)
            },
            onDrag = { change, _ ->
                change.consume()
                val idx = resolveScrubbedItemIndex(change.position.x, size.width.toFloat(), itemCount)
                if (idx != lastIndex) {
                    lastIndex = idx
                    onScrubItemIndex(idx)
                }
            },
            onDragEnd = {
                lastIndex = -1
                onScrubEnd()
            },
            onDragCancel = {
                lastIndex = -1
                onScrubEnd()
            }
        )
    }
}

/**
 * Pure evaluation helper for Gesture Tester & unit tests.
 */
data class DockGestureEventPreview(
    val slot: DockGestureSlot,
    val action: DockGestureAction,
    val zeroDelayTap: Boolean
)

fun evaluateGestureEvent(
    slot: DockGestureSlot,
    config: LiquidBarConfig
): DockGestureEventPreview = DockGestureEventPreview(
    slot = slot,
    action = config.gestureActionFor(slot),
    zeroDelayTap = slot == DockGestureSlot.TAP && !config.isDoubleTapEnabled()
)
