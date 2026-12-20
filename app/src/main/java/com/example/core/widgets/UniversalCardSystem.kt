package com.example.core.widgets

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.data.local.db.PlacedWidgetEntity
import com.example.core.designsystem.CardVisualOverride
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.LocalCardBorderColorOverride
import com.example.core.designsystem.LocalCardVisualOverride
import com.example.core.designsystem.LocalLiquidGlassConfig
import com.example.core.designsystem.parseHexColor
import com.example.core.feedback.LocalFeedbackManager
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

@Serializable
@Immutable
data class UniversalCardLayoutItem(
    val id: String,
    val title: String,
    val visible: Boolean = true,
    val widthSpan: Int = 2, // 1 = Half Width, 2 = Full Width
    val heightMode: String = "STANDARD", // COMPACT, STANDARD, EXPANDED, CUSTOM
    val order: Int = 0,
    val customTitle: String = "",
    val borderColorHex: String = "",
    val customHeightDp: Int? = null,
    val removed: Boolean = false,
    val transparencyOverride: Float? = null,
    val blurOverride: Float? = null,
    val borderThicknessDp: Float? = null,
    val borderGlowOverride: Float? = null,
    val paddingDp: Int? = null,
    val itemSpacingDp: Int? = null
)

@Serializable
@Immutable
data class SectionCardLayoutConfig(
    val version: Int = 4,
    val items: List<UniversalCardLayoutItem> = emptyList()
)

object UniversalCardLayoutEngine {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun decodeOrDefault(
        rawJson: String?,
        defaults: List<UniversalCardLayoutItem>
    ): List<UniversalCardLayoutItem> {
        if (!rawJson.isNullOrBlank()) {
            val parsed = runCatching {
                json.decodeFromString(SectionCardLayoutConfig.serializer(), rawJson)
            }.getOrNull()
            if (parsed != null && parsed.items.isNotEmpty()) {
                val map = parsed.items.associateBy { it.id }
                val merged = defaults.mapIndexed { idx, def ->
                    map[def.id]?.copy(order = map[def.id]?.order ?: idx) ?: def.copy(order = idx)
                }.sortedBy { it.order }
                return merged.mapIndexed { i, item -> item.copy(order = i) }
            }
        }
        return defaults.mapIndexed { idx, item -> item.copy(order = idx) }
    }

    fun encode(items: List<UniversalCardLayoutItem>): String {
        val normalized = items.mapIndexed { idx, item -> item.copy(order = idx) }
        return json.encodeToString(
            SectionCardLayoutConfig.serializer(),
            SectionCardLayoutConfig(version = 4, items = normalized)
        )
    }

    fun updateCard(
        items: List<UniversalCardLayoutItem>,
        cardId: String,
        transform: (UniversalCardLayoutItem) -> UniversalCardLayoutItem
    ): List<UniversalCardLayoutItem> = items.map {
        if (it.id == cardId) transform(it) else it
    }

    fun moveCard(
        items: List<UniversalCardLayoutItem>,
        cardId: String,
        delta: Int
    ): List<UniversalCardLayoutItem> {
        val mutable = items.sortedBy { it.order }.toMutableList()
        val index = mutable.indexOfFirst { it.id == cardId }
        if (index < 0) return items
        val target = (index + delta).coerceIn(0, mutable.lastIndex)
        if (target == index) return items
        val moved = mutable.removeAt(index)
        mutable.add(target, moved)
        return mutable.mapIndexed { idx, item -> item.copy(order = idx) }
    }

    fun toggleWidth(
        items: List<UniversalCardLayoutItem>,
        cardId: String
    ): List<UniversalCardLayoutItem> = items.map {
        if (it.id == cardId) it.copy(widthSpan = if (it.widthSpan == 2) 1 else 2) else it
    }

    fun setWidthSpan(
        items: List<UniversalCardLayoutItem>,
        cardId: String,
        span: Int
    ): List<UniversalCardLayoutItem> = items.map {
        if (it.id == cardId) it.copy(widthSpan = span.coerceIn(1, 2)) else it
    }

    fun cycleHeight(
        items: List<UniversalCardLayoutItem>,
        cardId: String
    ): List<UniversalCardLayoutItem> = items.map {
        if (it.id == cardId) {
            val nextMode = when (it.heightMode) {
                "COMPACT" -> "STANDARD"
                "STANDARD" -> "EXPANDED"
                else -> "COMPACT"
            }
            val nextDp = when (nextMode) {
                "COMPACT" -> 110
                "EXPANDED" -> 280
                else -> null
            }
            it.copy(heightMode = nextMode, customHeightDp = nextDp)
        } else it
    }

    fun setHeightDp(
        items: List<UniversalCardLayoutItem>,
        cardId: String,
        heightDp: Int?
    ): List<UniversalCardLayoutItem> = items.map {
        if (it.id == cardId) {
            if (heightDp == null) {
                it.copy(heightMode = "STANDARD", customHeightDp = null)
            } else {
                it.copy(
                    heightMode = "CUSTOM",
                    customHeightDp = heightDp.coerceIn(96, 560)
                )
            }
        } else it
    }

    fun setVisible(
        items: List<UniversalCardLayoutItem>,
        cardId: String,
        visible: Boolean
    ): List<UniversalCardLayoutItem> = items.map {
        if (it.id == cardId) {
            it.copy(visible = visible, removed = if (visible) false else it.removed)
        } else it
    }

    fun removeCard(
        items: List<UniversalCardLayoutItem>,
        cardId: String
    ): List<UniversalCardLayoutItem> = items.map {
        if (it.id == cardId) it.copy(removed = true, visible = false) else it
    }

    fun restoreCard(
        items: List<UniversalCardLayoutItem>,
        cardId: String
    ): List<UniversalCardLayoutItem> = items.map {
        if (it.id == cardId) it.copy(removed = false, visible = true) else it
    }

    fun renameCard(
        items: List<UniversalCardLayoutItem>,
        cardId: String,
        customTitle: String
    ): List<UniversalCardLayoutItem> = items.map {
        if (it.id == cardId) it.copy(customTitle = customTitle.trim()) else it
    }

    fun buildRows(items: List<UniversalCardLayoutItem>): List<List<UniversalCardLayoutItem>> {
        val rows = mutableListOf<List<UniversalCardLayoutItem>>()
        var bufferHalf: UniversalCardLayoutItem? = null
        items.filter { it.visible && !it.removed }.sortedBy { it.order }.forEach { item ->
            if (item.widthSpan >= 2) {
                if (bufferHalf != null) {
                    rows.add(listOf(bufferHalf!!))
                    bufferHalf = null
                }
                rows.add(listOf(item))
            } else {
                if (bufferHalf == null) {
                    bufferHalf = item
                } else {
                    rows.add(listOf(bufferHalf!!, item))
                    bufferHalf = null
                }
            }
        }
        if (bufferHalf != null) {
            rows.add(listOf(bufferHalf!!))
        }
        return rows
    }

    fun buildWidgetRows(widgets: List<PlacedWidgetEntity>): List<List<PlacedWidgetEntity>> {
        val rows = mutableListOf<List<PlacedWidgetEntity>>()
        var bufferHalf: PlacedWidgetEntity? = null
        widgets.sortedWith(compareByDescending<PlacedWidgetEntity> { it.isPinned }.thenBy { it.sortOrder }).forEach { w ->
            if (w.widthSpan >= 2) {
                if (bufferHalf != null) {
                    rows.add(listOf(bufferHalf!!))
                    bufferHalf = null
                }
                rows.add(listOf(w))
            } else {
                if (bufferHalf == null) {
                    bufferHalf = w
                } else {
                    rows.add(listOf(bufferHalf!!, w))
                    bufferHalf = null
                }
            }
        }
        if (bufferHalf != null) {
            rows.add(listOf(bufferHalf!!))
        }
        return rows
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SectionCustomizeToolbar(
    sectionId: String,
    isEditMode: Boolean,
    hiddenCount: Int,
    onToggleEditMode: () -> Unit,
    onAddWidgetOrShortcut: () -> Unit,
    onShowHiddenSheet: () -> Unit,
    onResetLayout: () -> Unit,
    onCancelEditMode: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val feedback = LocalFeedbackManager.current
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LiquidGlassPill(
            label = if (isEditMode) "Save" else "Edit",
            selected = isEditMode,
            onClick = {
                feedback.confirm()
                onToggleEditMode()
            },
            icon = if (isEditMode) Icons.Rounded.Check else Icons.Rounded.DashboardCustomize,
            modifier = Modifier.testTag("section_edit_cards_$sectionId")
        )
        if (isEditMode && onCancelEditMode != null) {
            LiquidGlassPill(
                label = "Cancel",
                selected = false,
                onClick = {
                    feedback.tap()
                    onCancelEditMode()
                },
                icon = Icons.Rounded.Close,
                modifier = Modifier.testTag("section_cancel_edit_$sectionId")
            )
        }
        LiquidGlassPill(
            label = "+ Widget",
            selected = false,
            onClick = {
                feedback.tap()
                onAddWidgetOrShortcut()
            },
            icon = Icons.Rounded.Widgets,
            modifier = Modifier.testTag("section_add_widget_$sectionId")
        )
        if (hiddenCount > 0) {
            LiquidGlassPill(
                label = "Restore ($hiddenCount)",
                selected = false,
                onClick = {
                    feedback.tap()
                    onShowHiddenSheet()
                },
                icon = Icons.Rounded.Visibility,
                modifier = Modifier.testTag("section_restore_hidden_$sectionId")
            )
        }
        if (isEditMode) {
            LiquidGlassPill(
                label = "Reset",
                selected = false,
                onClick = {
                    feedback.confirm()
                    onResetLayout()
                },
                icon = Icons.Rounded.RestartAlt,
                modifier = Modifier.testTag("section_reset_layout_$sectionId")
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UniversalEditableCardHost(
    item: UniversalCardLayoutItem,
    isEditMode: Boolean,
    onEnterEditMode: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleWidth: () -> Unit,
    onCycleHeight: () -> Unit,
    onRename: (String) -> Unit,
    onHide: () -> Unit,
    onRemove: (() -> Unit)? = null,
    onResizeHeightDp: ((Int) -> Unit)? = null,
    onUpdateItem: ((UniversalCardLayoutItem) -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable (displayTitle: String, minHeightModifier: Modifier) -> Unit
) {
    val feedback = LocalFeedbackManager.current
    val density = LocalDensity.current
    var showInspector by remember { mutableStateOf(false) }
    val displayTitle = item.customTitle.ifBlank { item.title }

    val baseHeightDp = item.customHeightDp ?: when (item.heightMode) {
        "COMPACT" -> 110
        "EXPANDED" -> 260
        else -> 0
    }
    var dragPreviewHeightDp by remember(item.id, item.customHeightDp, item.heightMode, isEditMode) {
        mutableIntStateOf(baseHeightDp)
    }
    var dragAccumPx by remember { mutableFloatStateOf(0f) }

    val effectiveHeightDp = if (isEditMode && dragPreviewHeightDp > 0) dragPreviewHeightDp else baseHeightDp
    val minHeight = if (effectiveHeightDp > 0) {
        Modifier.heightIn(min = effectiveHeightDp.coerceIn(96, 560).dp)
    } else {
        Modifier
    }

    val config = LocalLiquidGlassConfig.current
    val resolvedCardBorderOverride = remember(item.borderColorHex, item.id, config.cardBorderOverrides) {
        val hex = item.borderColorHex.ifBlank { config.cardBorderOverrides[item.id].orEmpty() }
        if (hex.isNotBlank()) parseHexColor(hex, config.borderColor) else null
    }
    val resolvedVisualOverride = remember(
        item.transparencyOverride,
        item.blurOverride,
        item.borderThicknessDp,
        item.borderGlowOverride,
        item.paddingDp
    ) {
        if (item.transparencyOverride == null &&
            item.blurOverride == null &&
            item.borderThicknessDp == null &&
            item.borderGlowOverride == null &&
            item.paddingDp == null
        ) null
        else CardVisualOverride(
            transparency = item.transparencyOverride,
            blurIntensity = item.blurOverride,
            borderThicknessDp = item.borderThicknessDp,
            borderGlowIntensity = item.borderGlowOverride,
            contentPaddingDp = item.paddingDp
        )
    }

    Column(
        modifier = modifier
            .combinedClickable(
                onClick = {},
                onLongClick = {
                    feedback.confirm()
                    onEnterEditMode()
                    showInspector = true
                }
            ),
        verticalArrangement = Arrangement.spacedBy(item.itemSpacingDp?.coerceIn(2, 16)?.dp ?: 4.dp)
    ) {
        if (isEditMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val sizeLabel = buildString {
                    append(if (item.widthSpan == 1) "1x" else "2x")
                    if (effectiveHeightDp > 0) append(" • ${effectiveHeightDp}dp")
                }
                Text(
                    text = "$displayTitle ($sizeLabel)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showInspector = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("card_inspector_open_${item.id}")
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = "Customize $displayTitle",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onHide, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.VisibilityOff, contentDescription = "Hide $displayTitle", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth()) {
            CompositionLocalProvider(
                LocalCardBorderColorOverride provides resolvedCardBorderOverride,
                LocalCardVisualOverride provides resolvedVisualOverride
            ) {
                content(displayTitle, minHeight)
            }

            if (isEditMode) {
                // Right-edge horizontal drag handle to snap width 1x <-> 2x
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 2.dp)
                        .size(width = 18.dp, height = 44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f), CircleShape)
                        .pointerInput(item.id, item.widthSpan) {
                            var accumX = 0f
                            var flipped = false
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    accumX = 0f
                                    flipped = false
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    accumX += dragAmount
                                    if (!flipped && kotlin.math.abs(accumX) > 42f) {
                                        flipped = true
                                        feedback.selection()
                                        onToggleWidth()
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 3.dp, height = 20.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }

                // Bottom-edge drag handle for smooth continuous height resizing
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f), CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), CircleShape)
                        .pointerInput(item.id, baseHeightDp) {
                            detectVerticalDragGestures(
                                onDragStart = {
                                    dragAccumPx = 0f
                                    if (dragPreviewHeightDp <= 0) dragPreviewHeightDp = 160
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    dragAccumPx += dragAmount
                                    val deltaDp = with(density) { dragAccumPx.toDp().value }.roundToInt()
                                    val anchor = if (baseHeightDp > 0) baseHeightDp else 160
                                    dragPreviewHeightDp = (anchor + deltaDp).coerceIn(96, 560)
                                },
                                onDragEnd = {
                                    feedback.selection()
                                    onResizeHeightDp?.invoke(dragPreviewHeightDp.coerceIn(96, 560))
                                }
                            )
                        }
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("card_resize_handle_${item.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragHandle,
                        contentDescription = "Drag to resize $displayTitle height",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (effectiveHeightDp > 0) "${effectiveHeightDp}dp" else "Resize",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }

    if (showInspector) {
        UniversalCardInspectorSheet(
            item = item,
            onUpdateItem = { next ->
                if (onUpdateItem != null) {
                    onUpdateItem(next)
                } else {
                    if (next.customTitle != item.customTitle) onRename(next.customTitle)
                    if (next.widthSpan != item.widthSpan) onToggleWidth()
                    if (next.customHeightDp != item.customHeightDp && next.customHeightDp != null) {
                        onResizeHeightDp?.invoke(next.customHeightDp)
                    }
                }
            },
            onMoveUp = onMoveUp,
            onMoveDown = onMoveDown,
            onHide = {
                showInspector = false
                onHide()
            },
            onRemove = onRemove?.let { rem ->
                {
                    showInspector = false
                    rem()
                }
            },
            onDismiss = { showInspector = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UniversalCardInspectorSheet(
    item: UniversalCardLayoutItem,
    onUpdateItem: (UniversalCardLayoutItem) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onHide: () -> Unit,
    onRemove: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val globalCfg = LocalLiquidGlassConfig.current
    var draft by remember(item.id, item) { mutableStateOf(item) }
    val borderSwatches = remember {
        listOf(
            "" to "Default",
            "#22D3EE" to "Cyan",
            "#8B5CF6" to "Violet",
            "#FB7185" to "Rose",
            "#34D399" to "Emerald",
            "#FBBF24" to "Gold",
            "#FFFFFF" to "White"
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .padding(bottom = 28.dp)
                .testTag("universal_card_inspector_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Customize Card",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                TextButton(
                    onClick = {
                        val reset = draft.copy(
                            widthSpan = 2,
                            heightMode = "STANDARD",
                            customHeightDp = null,
                            borderColorHex = "",
                            transparencyOverride = null,
                            blurOverride = null,
                            borderThicknessDp = null,
                            borderGlowOverride = null,
                            paddingDp = null,
                            itemSpacingDp = null
                        )
                        draft = reset
                        onUpdateItem(reset)
                    }
                ) {
                    Text("Reset Style")
                }
            }

            OutlinedTextField(
                value = draft.customTitle.ifBlank { draft.title },
                onValueChange = { v ->
                    draft = draft.copy(customTitle = v)
                    onUpdateItem(draft)
                },
                label = { Text("Card Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Position & Width", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassPill(label = "Move Up", selected = false, onClick = onMoveUp, icon = Icons.Rounded.ArrowUpward)
                LiquidGlassPill(label = "Move Down", selected = false, onClick = onMoveDown, icon = Icons.Rounded.ArrowDownward)
                LiquidGlassPill(
                    label = "Half (1x)",
                    selected = draft.widthSpan == 1,
                    onClick = {
                        draft = draft.copy(widthSpan = 1)
                        onUpdateItem(draft)
                    }
                )
                LiquidGlassPill(
                    label = "Full (2x)",
                    selected = draft.widthSpan >= 2,
                    onClick = {
                        draft = draft.copy(widthSpan = 2)
                        onUpdateItem(draft)
                    }
                )
            }

            val curHeight = draft.customHeightDp ?: when (draft.heightMode) {
                "COMPACT" -> 110
                "EXPANDED" -> 270
                else -> 160
            }
            Text("Height (${draft.customHeightDp?.let { "${it}dp" } ?: "Auto"})", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LiquidGlassPill(
                    label = "Auto",
                    selected = draft.customHeightDp == null,
                    onClick = {
                        draft = draft.copy(heightMode = "STANDARD", customHeightDp = null)
                        onUpdateItem(draft)
                    }
                )
                LiquidGlassPill(
                    label = "Compact",
                    selected = draft.customHeightDp == 110,
                    onClick = {
                        draft = draft.copy(heightMode = "COMPACT", customHeightDp = 110)
                        onUpdateItem(draft)
                    }
                )
                LiquidGlassPill(
                    label = "Standard",
                    selected = draft.customHeightDp == 170,
                    onClick = {
                        draft = draft.copy(heightMode = "STANDARD", customHeightDp = 170)
                        onUpdateItem(draft)
                    }
                )
                LiquidGlassPill(
                    label = "Expanded",
                    selected = draft.customHeightDp == 280,
                    onClick = {
                        draft = draft.copy(heightMode = "EXPANDED", customHeightDp = 280)
                        onUpdateItem(draft)
                    }
                )
            }
            Slider(
                value = curHeight.toFloat(),
                onValueChange = {
                    val next = it.roundToInt().coerceIn(96, 540)
                    draft = draft.copy(heightMode = "CUSTOM", customHeightDp = next)
                    onUpdateItem(draft)
                },
                valueRange = 96f..540f
            )

            val curPad = draft.paddingDp ?: 14
            Text("Padding (${curPad}dp)", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = curPad.toFloat(),
                onValueChange = {
                    draft = draft.copy(paddingDp = it.roundToInt().coerceIn(6, 24))
                    onUpdateItem(draft)
                },
                valueRange = 6f..24f
            )

            val curTrans = draft.transparencyOverride ?: globalCfg.cardTransparency
            Text("Transparency (${(curTrans * 100).roundToInt()}%)", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = curTrans,
                onValueChange = {
                    draft = draft.copy(transparencyOverride = it.coerceIn(0.04f, 0.50f))
                    onUpdateItem(draft)
                },
                valueRange = 0.04f..0.50f
            )

            val curBlur = draft.blurOverride ?: globalCfg.blurIntensity
            Text("Frost & Reflection (${(curBlur * 100).roundToInt()}%)", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = curBlur,
                onValueChange = {
                    draft = draft.copy(blurOverride = it.coerceIn(0f, 1f))
                    onUpdateItem(draft)
                },
                valueRange = 0f..1f
            )

            val curBorder = draft.borderThicknessDp ?: globalCfg.borderThicknessDp
            val curGlow = draft.borderGlowOverride ?: globalCfg.borderGlowIntensity
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Border (${String.format("%.1f", curBorder)}dp)", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = curBorder,
                        onValueChange = {
                            draft = draft.copy(borderThicknessDp = it.coerceIn(0.5f, 4.0f))
                            onUpdateItem(draft)
                        },
                        valueRange = 0.5f..4.0f
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Glow (${(curGlow * 100).roundToInt()}%)", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = curGlow,
                        onValueChange = {
                            draft = draft.copy(borderGlowOverride = it.coerceIn(0f, 1f))
                            onUpdateItem(draft)
                        },
                        valueRange = 0f..1f
                    )
                }
            }

            Text("Border Color", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                borderSwatches.forEach { (hex, label) ->
                    val swatchColor = if (hex.isBlank()) globalCfg.borderColor else parseHexColor(hex, Color.Cyan)
                    LiquidGlassPill(
                        label = label,
                        selected = draft.borderColorHex.equals(hex, ignoreCase = true),
                        accentColor = swatchColor,
                        onClick = {
                            draft = draft.copy(borderColorHex = hex)
                            onUpdateItem(draft)
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onHide,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Hide Card")
                }
                if (onRemove != null) {
                    OutlinedButton(
                        onClick = onRemove,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Remove", color = MaterialTheme.colorScheme.error)
                    }
                }
                Button(
                    onClick = onDismiss,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text("Done")
                }
            }
        }
    }
}

@Composable
fun HiddenCardsRestoreDialog(
    hiddenItems: List<UniversalCardLayoutItem>,
    onRestore: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hidden & Removed Cards") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hiddenItems.isEmpty()) {
                    Text("All cards in this section are active and visible.")
                } else {
                    hiddenItems.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.customTitle.ifBlank { item.title },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = if (item.removed) "Removed" else "Hidden",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(onClick = { onRestore(item.id) }, shape = CircleShape) {
                                Text("Restore")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun EmptyWidgetDropSlotCard(
    title: String = "Space for Widgets & Shortcuts",
    subtitle: String = "Pin smart in-app widgets, Android widgets, or shortcuts here.",
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val feedback = LocalFeedbackManager.current
    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = 12.dp,
        onClick = {
            feedback.tap()
            onAddClick()
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(onClick = {
                feedback.tap()
                onAddClick()
            }, shape = CircleShape) {
                Text("Add")
            }
        }
    }
}
