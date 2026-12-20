package com.example.core.navigation.dock

import android.graphics.Path as AndroidPath
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import com.example.core.navigation.DockShapeType
import com.example.core.navigation.LiquidBarConfig
import com.example.core.navigation.LiquidBarPosition

@Immutable
data class DockShapeSpec(
    val shapeType: DockShapeType,
    val topStartDp: Float,
    val topEndDp: Float,
    val bottomStartDp: Float,
    val bottomEndDp: Float,
    val squircleSmoothness: Float,
    val centerNotchDepthDp: Float,
    val curvedArchDp: Float
) {
    companion object {
        fun fromConfig(config: LiquidBarConfig): DockShapeSpec {
            val baseCorner = config.cornerRadiusDp.coerceIn(8f, 36f)
            return when (config.dockShape) {
                DockShapeType.CAPSULE -> DockShapeSpec(
                    shapeType = DockShapeType.CAPSULE,
                    topStartDp = 34f,
                    topEndDp = 34f,
                    bottomStartDp = 34f,
                    bottomEndDp = 34f,
                    squircleSmoothness = config.squircleSmoothness.coerceIn(0.25f, 1f),
                    centerNotchDepthDp = 0f,
                    curvedArchDp = 0f
                )
                DockShapeType.FLOATING_ISLAND -> DockShapeSpec(
                    shapeType = DockShapeType.FLOATING_ISLAND,
                    topStartDp = baseCorner.coerceIn(18f, 32f),
                    topEndDp = baseCorner.coerceIn(18f, 32f),
                    bottomStartDp = baseCorner.coerceIn(18f, 32f),
                    bottomEndDp = baseCorner.coerceIn(18f, 32f),
                    squircleSmoothness = 0.72f,
                    centerNotchDepthDp = config.centerNotchDepthDp.coerceIn(0f, 10f),
                    curvedArchDp = 0f
                )
                DockShapeType.ROUNDED_RECTANGLE -> {
                    val bottomFlat = if (config.position == LiquidBarPosition.BOTTOM_DOCKED) 6f else baseCorner.coerceIn(10f, 20f)
                    DockShapeSpec(
                        shapeType = DockShapeType.ROUNDED_RECTANGLE,
                        topStartDp = baseCorner.coerceIn(12f, 24f),
                        topEndDp = baseCorner.coerceIn(12f, 24f),
                        bottomStartDp = bottomFlat,
                        bottomEndDp = bottomFlat,
                        squircleSmoothness = 0.25f,
                        centerNotchDepthDp = 0f,
                        curvedArchDp = 0f
                    )
                }
                DockShapeType.CURVED_DOCK -> DockShapeSpec(
                    shapeType = DockShapeType.CURVED_DOCK,
                    topStartDp = 30f,
                    topEndDp = 30f,
                    bottomStartDp = 16f,
                    bottomEndDp = 16f,
                    squircleSmoothness = 0.75f,
                    centerNotchDepthDp = config.centerNotchDepthDp.coerceIn(0f, 12f),
                    curvedArchDp = 5f
                )
                DockShapeType.CUSTOM -> DockShapeSpec(
                    shapeType = DockShapeType.CUSTOM,
                    topStartDp = config.customTopStartRadiusDp.coerceIn(6f, 40f),
                    topEndDp = config.customTopEndRadiusDp.coerceIn(6f, 40f),
                    bottomStartDp = config.customBottomStartRadiusDp.coerceIn(6f, 40f),
                    bottomEndDp = config.customBottomEndRadiusDp.coerceIn(6f, 40f),
                    squircleSmoothness = config.squircleSmoothness.coerceIn(0f, 1f),
                    centerNotchDepthDp = config.centerNotchDepthDp.coerceIn(0f, 14f),
                    curvedArchDp = 0f
                )
            }
        }
    }
}

/**
 * Pure Compose Shape built with androidx.graphics.shapes.RoundedPolygon + Morph so switching
 * shapes or adjusting radii/squircle/center-notch smoothly interpolates at 60/120Hz.
 */
class LiquidDockMorphShape(
    private val fromSpec: DockShapeSpec,
    private val toSpec: DockShapeSpec,
    private val morphProgress: Float = 1f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        if (size.width <= 4f || size.height <= 4f) {
            return Outline.Rectangle(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
        }
        val t = morphProgress.coerceIn(0f, 1f)
        val activeSpec = if (t >= 0.999f) toSpec else if (t <= 0.001f) fromSpec else null

        if (activeSpec != null &&
            activeSpec.centerNotchDepthDp <= 0.3f &&
            activeSpec.curvedArchDp <= 0.3f &&
            activeSpec.squircleSmoothness <= 0.15f
        ) {
            val maxR = (size.height / 2f).coerceAtLeast(2f)
            return Outline.Rounded(
                RoundRect(
                    left = 0f,
                    top = 0f,
                    right = size.width,
                    bottom = size.height,
                    topLeftCornerRadius = CornerRadius(with(density) { activeSpec.topStartDp.dp.toPx() }.coerceAtMost(maxR)),
                    topRightCornerRadius = CornerRadius(with(density) { activeSpec.topEndDp.dp.toPx() }.coerceAtMost(maxR)),
                    bottomLeftCornerRadius = CornerRadius(with(density) { activeSpec.bottomStartDp.dp.toPx() }.coerceAtMost(maxR)),
                    bottomRightCornerRadius = CornerRadius(with(density) { activeSpec.bottomEndDp.dp.toPx() }.coerceAtMost(maxR))
                )
            )
        }

        val androidPath = AndroidPath()
        val result = runCatching {
            if (activeSpec != null) {
                val poly = buildDockPolygon(size.width, size.height, activeSpec, density)
                poly.toPath(androidPath)
            } else {
                val polyStart = buildDockPolygon(size.width, size.height, fromSpec, density)
                val polyEnd = buildDockPolygon(size.width, size.height, toSpec, density)
                Morph(polyStart, polyEnd).toPath(t, androidPath)
            }
            Outline.Generic(androidPath.asComposePath())
        }

        return result.getOrElse {
            val fallbackR = with(density) { toSpec.topStartDp.dp.toPx() }.coerceAtMost(size.height / 2f)
            Outline.Rounded(
                RoundRect(0f, 0f, size.width, size.height, CornerRadius(fallbackR, fallbackR))
            )
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is LiquidDockMorphShape) return false
        return fromSpec == other.fromSpec && toSpec == other.toSpec && morphProgress == other.morphProgress
    }

    override fun hashCode(): Int {
        var result = fromSpec.hashCode()
        result = 31 * result + toSpec.hashCode()
        result = 31 * result + morphProgress.hashCode()
        return result
    }
}

internal fun buildDockPolygon(
    width: Float,
    height: Float,
    spec: DockShapeSpec,
    density: Density
): RoundedPolygon {
    val maxR = (height * 0.49f).coerceAtLeast(2f)
    val tl = with(density) { spec.topStartDp.dp.toPx() }.coerceIn(2f, maxR)
    val tr = with(density) { spec.topEndDp.dp.toPx() }.coerceIn(2f, maxR)
    val br = with(density) { spec.bottomEndDp.dp.toPx() }.coerceIn(2f, maxR)
    val bl = with(density) { spec.bottomStartDp.dp.toPx() }.coerceIn(2f, maxR)
    val smooth = spec.squircleSmoothness.coerceIn(0f, 1f)

    val notchPx = with(density) { spec.centerNotchDepthDp.dp.toPx() }.coerceIn(0f, height * 0.24f)
    val archPx = with(density) { spec.curvedArchDp.dp.toPx() }.coerceIn(0f, height * 0.14f)

    if (notchPx <= 0.5f && archPx <= 0.5f) {
        val vertices = floatArrayOf(
            0f, 0f,
            width, 0f,
            width, height,
            0f, height
        )
        val roundings = listOf(
            CornerRounding(tl, smooth),
            CornerRounding(tr, smooth),
            CornerRounding(br, smooth),
            CornerRounding(bl, smooth)
        )
        return RoundedPolygon(
            vertices = vertices,
            perVertexRounding = roundings,
            centerX = width / 2f,
            centerY = height / 2f
        )
    }

    val notchHalfW = (width * 0.11f).coerceIn(24f, 64f)
    val cx = width / 2f
    val shoulderY = 0f
    val edgeDipY = archPx
    val centerY = notchPx.coerceAtLeast(0.5f)

    val vertices = floatArrayOf(
        0f, edgeDipY,
        (cx - notchHalfW).coerceAtLeast(tl + 6f), shoulderY,
        cx, centerY,
        (cx + notchHalfW).coerceAtMost(width - tr - 6f), shoulderY,
        width, edgeDipY,
        width, height,
        0f, height
    )
    val notchCorner = (notchHalfW * 0.45f).coerceAtLeast(8f)
    val roundings = listOf(
        CornerRounding(tl, smooth),
        CornerRounding(notchCorner, 0.7f),
        CornerRounding(notchCorner * 0.85f, 0.8f),
        CornerRounding(notchCorner, 0.7f),
        CornerRounding(tr, smooth),
        CornerRounding(br, smooth),
        CornerRounding(bl, smooth)
    )
    return RoundedPolygon(
        vertices = vertices,
        perVertexRounding = roundings,
        centerX = cx,
        centerY = height / 2f
    )
}

fun buildPreviewOutlinePath(
    spec: DockShapeSpec,
    size: Size,
    density: Density
): Path {
    val shape = LiquidDockMorphShape(spec, spec, 1f)
    return when (val outline = shape.createOutline(size, LayoutDirection.Ltr, density)) {
        is Outline.Generic -> outline.path
        is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
        is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
    }
}
