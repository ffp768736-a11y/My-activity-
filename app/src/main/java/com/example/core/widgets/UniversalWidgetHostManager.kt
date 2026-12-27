package com.example.core.widgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.FrameLayout
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.data.local.db.PlacedWidgetEntity
import com.example.core.designsystem.CardVisualOverride
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.LocalCardBorderColorOverride
import com.example.core.designsystem.LocalCardVisualOverride
import com.example.core.designsystem.LocalLiquidGlassConfig
import com.example.core.designsystem.parseHexColor
import com.example.core.feedback.LocalFeedbackManager
import com.example.features.launcher.InstalledAppsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

@Serializable
@Immutable
data class WidgetStyleConfig(
    val borderColorHex: String = "",
    val transparencyOverride: Float? = null,
    val blurOverride: Float? = null,
    val borderThicknessDp: Float? = null,
    val borderGlowOverride: Float? = null,
    val paddingDp: Int? = null
) {
    companion object {
        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun decode(raw: String?): WidgetStyleConfig {
            if (raw.isNullOrBlank()) return WidgetStyleConfig()
            return runCatching { json.decodeFromString(serializer(), raw) }
                .getOrDefault(WidgetStyleConfig())
        }

        fun encode(cfg: WidgetStyleConfig): String = json.encodeToString(serializer(), cfg)
    }
}

@Immutable
data class InstalledWidgetProviderItem(
    val providerPackage: String,
    val providerClass: String,
    val appLabel: String,
    val widgetLabel: String,
    val minWidthDp: Int,
    val minHeightDp: Int,
    val hasConfigure: Boolean,
    val isMusicApp: Boolean = false,
    val icon: ImageBitmap?,
    val providerInfo: AppWidgetProviderInfo
) {
    val componentName: ComponentName
        get() = ComponentName(providerPackage, providerClass)
}

class UniversalWidgetHostManager(private val context: Context) {

    val appWidgetManager: AppWidgetManager by lazy {
        AppWidgetManager.getInstance(context.applicationContext)
    }

    val appWidgetHost: AppWidgetHost by lazy {
        AppWidgetHost(context.applicationContext, WIDGET_HOST_ID)
    }

    @Volatile
    private var listening = false

    fun startListening() {
        if (!listening) {
            runCatching {
                appWidgetHost.startListening()
                listening = true
            }.onFailure {
                Log.w(TAG, "AppWidgetHost startListening failed: ${it.message}")
            }
        }
    }

    fun stopListening() {
        if (listening) {
            runCatching {
                appWidgetHost.stopListening()
            }.onFailure {
                Log.w(TAG, "AppWidgetHost stopListening failed: ${it.message}")
            }
            listening = false
        }
    }

    fun allocateWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteWidgetId(appWidgetId: Int) {
        if (appWidgetId > 0) {
            runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
        }
    }

    fun tryBindWidgetId(appWidgetId: Int, provider: ComponentName): Boolean {
        return runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, provider)
        }.getOrDefault(false)
    }

    fun createBindIntent(appWidgetId: Int, provider: ComponentName): Intent {
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
        }
    }

    fun getProviderInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        if (appWidgetId <= 0) return null
        return runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()
    }

    fun createHostView(
        hostContext: Context,
        appWidgetId: Int,
        info: AppWidgetProviderInfo,
        widthDp: Int,
        heightDp: Int
    ): AppWidgetHostView? {
        return runCatching {
            appWidgetHost.createView(hostContext, appWidgetId, info).apply {
                setAppWidget(appWidgetId, info)
                updateWidgetSizeOptions(this, widthDp, heightDp)
            }
        }.onFailure {
            Log.w(TAG, "Unable to create AppWidgetHostView: ${it.message}")
        }.getOrNull()
    }

    fun updateWidgetSizeOptions(
        hostView: AppWidgetHostView,
        widthDp: Int,
        heightDp: Int
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
            val opts = Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp.coerceAtLeast(100))
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp.coerceAtLeast(100))
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp.coerceAtLeast(80))
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp.coerceAtLeast(80))
            }
            runCatching { hostView.updateAppWidgetOptions(opts) }
        }
    }

    suspend fun loadInstalledWidgetProviders(): List<InstalledWidgetProviderItem> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val providers = runCatching { appWidgetManager.installedProviders }.getOrDefault(emptyList())
        providers.mapNotNull { info ->
            val cmp = info.provider ?: return@mapNotNull null
            val widgetLabel = runCatching { info.loadLabel(pm) }.getOrDefault(cmp.shortClassName)
            val appInfo = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(cmp.packageName, PackageManager.ApplicationInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(cmp.packageName, 0)
                }
            }.getOrNull()
            val appLabel = appInfo?.let { runCatching { pm.getApplicationLabel(it).toString() }.getOrNull() }
                ?: cmp.packageName
            val iconBmp = runCatching {
                val drawable = info.loadPreviewImage(context, 0) ?: info.loadIcon(context, 0)
                ?: appInfo?.let { pm.getApplicationIcon(it) }
                drawable?.let { drawableToBitmap(it)?.asImageBitmap() }
            }.getOrNull()

            InstalledWidgetProviderItem(
                providerPackage = cmp.packageName,
                providerClass = cmp.className,
                appLabel = appLabel,
                widgetLabel = widgetLabel.ifBlank { appLabel },
                minWidthDp = info.minWidth.coerceAtLeast(60),
                minHeightDp = info.minHeight.coerceAtLeast(60),
                hasConfigure = info.configure != null,
                isMusicApp = InstalledAppsRepository.isMusicPackageOrLabel(cmp.packageName, "$appLabel $widgetLabel"),
                icon = iconBmp,
                providerInfo = info
            )
        }.sortedWith(compareBy<InstalledWidgetProviderItem> { it.appLabel.lowercase() }.thenBy { it.widgetLabel.lowercase() })
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap? {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val w = (drawable.intrinsicWidth.takeIf { it > 0 } ?: 120).coerceAtMost(240)
        val h = (drawable.intrinsicHeight.takeIf { it > 0 } ?: 120).coerceAtMost(240)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bmp
    }

    companion object {
        const val WIDGET_HOST_ID = 1024
        private const val TAG = "UniversalWidgetHost"
    }
}

val LocalWidgetHostManager = staticCompositionLocalOf<UniversalWidgetHostManager?> { null }

@Composable
fun PlacedWidgetCard(
    widget: PlacedWidgetEntity,
    isEditMode: Boolean,
    onEnterEditMode: () -> Unit = {},
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleWidth: () -> Unit,
    onCycleHeight: () -> Unit,
    onResizeHeightDp: ((Int) -> Unit)? = null,
    onRename: () -> Unit,
    onRemove: () -> Unit,
    onLaunchApp: () -> Unit,
    onConfigureWidget: (() -> Unit)? = null,
    onTogglePin: (() -> Unit)? = null,
    onCyclePlacement: (() -> Unit)? = null,
    placementLabel: String? = null,
    onUpdateWidget: ((PlacedWidgetEntity) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val hostManager = LocalWidgetHostManager.current
    val feedback = LocalFeedbackManager.current
    val globalCfg = LocalLiquidGlassConfig.current

    val builtinKind = remember(widget.widgetKind) { BuiltinWidgetKind.fromKey(widget.widgetKind) }
    val isBuiltin = builtinKind != null
    val displayTitle = widget.customTitle.ifBlank { widget.label }
    val styleCfg = remember(widget.styleConfigJson) { WidgetStyleConfig.decode(widget.styleConfigJson) }

    var showInspector by remember { mutableStateOf(false) }

    var dragHeightDp by remember(widget.id, widget.heightDp, isEditMode) {
        mutableIntStateOf(widget.heightDp.coerceIn(100, 440))
    }
    var dragAccumPx by remember { mutableFloatStateOf(0f) }
    val effectiveHeightDp = if (isEditMode) dragHeightDp else widget.heightDp.coerceIn(100, 440)
    val densityMode = remember(widget.widthSpan, effectiveHeightDp) {
        WidgetDensityMode.resolve(widget.widthSpan, effectiveHeightDp)
    }

    val workShortcut = remember(widget.providerClass, widget.widgetKind) {
        com.example.features.launcher.WorkShortcutCodec.decode(widget.providerClass)
    }
    val isWorkShortcut = workShortcut != null || widget.widgetKind == "WORK_SHORTCUT"

    val isAppInstalled = remember(widget.providerPackage, widget.providerClass, isBuiltin, isWorkShortcut) {
        when {
            isBuiltin -> true
            workShortcut != null -> InstalledAppsRepository.isWorkAppInstalled(context, widget.providerPackage, workShortcut.first)
            else -> InstalledAppsRepository.isPackageInstalled(context, widget.providerPackage)
        }
    }

    val providerInfo = remember(widget.appWidgetId, widget.isShortcutOnly, isBuiltin, hostManager) {
        if (!isBuiltin && !widget.isShortcutOnly && widget.appWidgetId > 0) {
            hostManager?.getProviderInfo(widget.appWidgetId)
        } else null
    }

    val appIcon = remember(widget.providerPackage, widget.providerClass, isBuiltin, isWorkShortcut) {
        if (isBuiltin || widget.providerPackage.isBlank()) null
        else if (workShortcut != null) {
            InstalledAppsRepository.loadWorkAppIcon(context, widget.providerPackage, workShortcut.first)
        } else runCatching {
            val pm = context.packageManager
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(widget.providerPackage, PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(widget.providerPackage, 0)
            }
            val drawable = pm.getApplicationIcon(appInfo)
            val bmp = if (drawable is BitmapDrawable && drawable.bitmap != null) {
                drawable.bitmap
            } else {
                val b = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
                val c = Canvas(b)
                drawable.setBounds(0, 0, 96, 96)
                drawable.draw(c)
                b
            }
            bmp.asImageBitmap()
        }.getOrNull()
    }

    val borderOverrideColor = remember(styleCfg.borderColorHex, builtinKind, globalCfg.borderColor) {
        when {
            styleCfg.borderColorHex.isNotBlank() -> parseHexColor(styleCfg.borderColorHex, globalCfg.borderColor)
            builtinKind != null -> parseHexColor(builtinKind.accentHex, globalCfg.borderColor)
            else -> null
        }
    }
    val visualOverride = remember(styleCfg) {
        if (styleCfg.transparencyOverride == null &&
            styleCfg.blurOverride == null &&
            styleCfg.borderThicknessDp == null &&
            styleCfg.borderGlowOverride == null &&
            styleCfg.paddingDp == null
        ) null
        else CardVisualOverride(
            transparency = styleCfg.transparencyOverride,
            blurIntensity = styleCfg.blurOverride,
            borderThicknessDp = styleCfg.borderThicknessDp,
            borderGlowIntensity = styleCfg.borderGlowOverride,
            contentPaddingDp = styleCfg.paddingDp
        )
    }

    val isNativeAndroidWidget = !isBuiltin &&
        !widget.isShortcutOnly &&
        isAppInstalled &&
        providerInfo != null &&
        hostManager != null

    CompositionLocalProvider(
        LocalCardBorderColorOverride provides borderOverrideColor,
        LocalCardVisualOverride provides visualOverride
    ) {
        if (isNativeAndroidWidget) {
            Column(
                modifier = modifier.testTag("placed_widget_${widget.id}"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(effectiveHeightDp.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        factory = { ctx ->
                            val container = FrameLayout(ctx).apply {
                                isLongClickable = true
                                setOnLongClickListener {
                                    feedback.longPress()
                                    onEnterEditMode()
                                    true
                                }
                            }
                            val hostView = hostManager!!.createHostView(
                                hostContext = ctx,
                                appWidgetId = widget.appWidgetId,
                                info = providerInfo!!,
                                widthDp = if (widget.widthSpan == 1) 160 else 340,
                                heightDp = effectiveHeightDp
                            )
                            if (hostView != null) {
                                hostView.setOnLongClickListener {
                                    feedback.longPress()
                                    onEnterEditMode()
                                    true
                                }
                                container.addView(
                                    hostView,
                                    FrameLayout.LayoutParams(
                                        FrameLayout.LayoutParams.MATCH_PARENT,
                                        FrameLayout.LayoutParams.MATCH_PARENT
                                    )
                                )
                            }
                            container
                        },
                        update = { container ->
                            val child = container.getChildAt(0) as? AppWidgetHostView
                            if (child != null) {
                                hostManager!!.updateWidgetSizeOptions(
                                    hostView = child,
                                    widthDp = if (widget.widthSpan == 1) 160 else 340,
                                    heightDp = effectiveHeightDp
                                )
                            }
                        }
                    )

                    if (isEditMode) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), CircleShape),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { showInspector = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("placed_widget_inspector_${widget.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Customize $displayTitle",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = onRemove,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove $displayTitle",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Right-edge width resize handle
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 2.dp)
                                .size(width = 18.dp, height = 40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), CircleShape)
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), CircleShape)
                                .pointerInput(widget.id, widget.widthSpan) {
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
                                            if (!flipped && kotlin.math.abs(accumX) > 40f) {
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
                                    .size(width = 3.dp, height = 18.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }

                if (isEditMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f), CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), CircleShape)
                            .pointerInput(widget.id, widget.heightDp) {
                                detectVerticalDragGestures(
                                    onDragStart = { dragAccumPx = 0f },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        dragAccumPx += dragAmount
                                        val deltaDp = with(density) { dragAccumPx.toDp().value }.roundToInt()
                                        dragHeightDp = (widget.heightDp + deltaDp).coerceIn(100, 440)
                                    },
                                    onDragEnd = {
                                        feedback.selection()
                                        onResizeHeightDp?.invoke(dragHeightDp.coerceIn(100, 440))
                                    }
                                )
                            }
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .testTag("placed_widget_resize_${widget.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragHandle,
                            contentDescription = "Drag to resize $displayTitle height",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Drag edge (${effectiveHeightDp}dp)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.OpenInFull,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        } else if (builtinKind == BuiltinWidgetKind.AUDIO_VISUALIZER && !isEditMode) {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .testTag("placed_widget_${widget.id}")
            ) {
                BuiltinWidgetContent(
                    widget = widget,
                    densityMode = densityMode,
                    modifier = Modifier.fillMaxWidth(),
                    onVisualizerLongClick = {
                        feedback.longPress()
                        onEnterEditMode()
                    }
                )
            }
        } else {
            LiquidGlassCard(
                modifier = modifier.testTag("placed_widget_${widget.id}"),
                contentPadding = 12.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (builtinKind != null) {
                                Icon(
                                    imageVector = builtinKind.icon,
                                    contentDescription = displayTitle,
                                    tint = parseHexColor(builtinKind.accentHex, MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.size(20.dp)
                                )
                            } else if (appIcon != null) {
                                Image(
                                    bitmap = appIcon,
                                    contentDescription = displayTitle,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                            } else {
                                Icon(
                                    imageVector = if (widget.isShortcutOnly) Icons.Rounded.Apps else Icons.Rounded.Widgets,
                                    contentDescription = displayTitle,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = displayTitle,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (widget.isPinned) {
                                        Icon(
                                            imageVector = Icons.Rounded.PushPin,
                                            contentDescription = "Pinned widget",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                                if (isEditMode || !placementLabel.isNullOrBlank() || isWorkShortcut) {
                                    val sub = buildString {
                                        if (isBuiltin) append("Smart Widget")
                                        else if (!isAppInstalled) append(if (isWorkShortcut) "Work Unavailable" else "Uninstalled")
                                        else if (isWorkShortcut) append("Work Profile")
                                        else if (widget.isShortcutOnly) append("Shortcut")
                                        else append("Live Widget")
                                        if (!placementLabel.isNullOrBlank()) append(" • $placementLabel")
                                        if (isEditMode) append(" • ${if (widget.widthSpan == 1) "1x" else "2x"} • ${effectiveHeightDp}dp")
                                    }
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            !isAppInstalled -> MaterialTheme.colorScheme.error
                                            isWorkShortcut -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isEditMode) {
                                IconButton(
                                    onClick = { showInspector = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("placed_widget_inspector_${widget.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = "Customize $displayTitle",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onRemove,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove $displayTitle",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = {
                                        feedback.tap()
                                        onEnterEditMode()
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("placed_widget_edit_${widget.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = "Edit $displayTitle",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (!isBuiltin && isAppInstalled) {
                                    IconButton(
                                        onClick = {
                                            feedback.tap()
                                            onLaunchApp()
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = "Open $displayTitle",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        when {
                            isBuiltin -> {
                                BuiltinWidgetContent(
                                    widget = widget,
                                    densityMode = densityMode,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            !isAppInstalled -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${widget.providerPackage} was uninstalled from this device.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = onLaunchApp, shape = CircleShape) {
                                            Text("Play Store")
                                        }
                                        Button(onClick = onRemove, shape = CircleShape) {
                                            Text("Remove")
                                        }
                                    }
                                }
                            }

                            !widget.isShortcutOnly -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Widget provider unavailable on this device. Open app directly or remove.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = onLaunchApp, shape = CircleShape) {
                                            Text("Open App")
                                        }
                                        Button(onClick = onRemove, shape = CircleShape) {
                                            Text("Remove")
                                        }
                                    }
                                }
                            }

                            else -> {
                                Button(
                                    onClick = {
                                        feedback.tap()
                                        onLaunchApp()
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .let { m ->
                                            if (effectiveHeightDp > 140) m.height((effectiveHeightDp - 56).coerceAtLeast(48).dp)
                                            else m
                                        }
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open $displayTitle", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }

                        if (isEditMode) {
                            // Right-edge width resize handle
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 2.dp)
                                    .size(width = 18.dp, height = 40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), CircleShape)
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), CircleShape)
                                    .pointerInput(widget.id, widget.widthSpan) {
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
                                                if (!flipped && kotlin.math.abs(accumX) > 40f) {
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
                                        .size(width = 3.dp, height = 18.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                    }

                    if (isEditMode) {
                        // Bottom-edge vertical drag resize handle
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), CircleShape)
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), CircleShape)
                                .pointerInput(widget.id, widget.heightDp) {
                                    detectVerticalDragGestures(
                                        onDragStart = { dragAccumPx = 0f },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            dragAccumPx += dragAmount
                                            val deltaDp = with(density) { dragAccumPx.toDp().value }.roundToInt()
                                            dragHeightDp = (widget.heightDp + deltaDp).coerceIn(100, 440)
                                        },
                                        onDragEnd = {
                                            feedback.selection()
                                            onResizeHeightDp?.invoke(dragHeightDp.coerceIn(100, 440))
                                        }
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .testTag("placed_widget_resize_${widget.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DragHandle,
                                contentDescription = "Drag to resize $displayTitle height",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Drag edge (${effectiveHeightDp}dp)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(6.dp))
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
        }
    }

    if (showInspector) {
        PlacedWidgetInspectorSheet(
            widget = widget,
            styleCfg = styleCfg,
            hasConfigure = providerInfo?.configure != null,
            placementLabel = placementLabel,
            onUpdateWidget = { updated ->
                onUpdateWidget?.invoke(updated)
            },
            onMoveUp = onMoveUp,
            onMoveDown = onMoveDown,
            onTogglePin = onTogglePin,
            onCyclePlacement = onCyclePlacement,
            onConfigureWidget = onConfigureWidget,
            onRemove = {
                showInspector = false
                onRemove()
            },
            onDismiss = { showInspector = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlacedWidgetInspectorSheet(
    widget: PlacedWidgetEntity,
    styleCfg: WidgetStyleConfig,
    hasConfigure: Boolean,
    placementLabel: String?,
    onUpdateWidget: (PlacedWidgetEntity) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onTogglePin: (() -> Unit)?,
    onCyclePlacement: (() -> Unit)?,
    onConfigureWidget: (() -> Unit)?,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val globalCfg = LocalLiquidGlassConfig.current
    var draftWidget by remember(widget.id, widget) { mutableStateOf(widget) }
    var draftStyle by remember(widget.id, styleCfg) { mutableStateOf(styleCfg) }

    val swatches = remember {
        listOf(
            "" to "Auto",
            "#22D3EE" to "Cyan",
            "#8B5CF6" to "Violet",
            "#FB7185" to "Rose",
            "#34D399" to "Emerald",
            "#FBBF24" to "Gold",
            "#FFFFFF" to "White"
        )
    }

    fun emitStyle(nextStyle: WidgetStyleConfig) {
        draftStyle = nextStyle
        val updated = draftWidget.copy(
            styleConfigJson = WidgetStyleConfig.encode(nextStyle),
            updatedAtMillis = System.currentTimeMillis()
        )
        draftWidget = updated
        onUpdateWidget(updated)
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
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Widget Settings",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                TextButton(
                    onClick = {
                        val resetStyle = WidgetStyleConfig()
                        draftStyle = resetStyle
                        val resetWidget = draftWidget.copy(
                            widthSpan = 2,
                            heightDp = 160,
                            styleConfigJson = "",
                            updatedAtMillis = System.currentTimeMillis()
                        )
                        draftWidget = resetWidget
                        onUpdateWidget(resetWidget)
                    }
                ) { Text("Reset Style") }
            }

            OutlinedTextField(
                value = draftWidget.customTitle.ifBlank { draftWidget.label },
                onValueChange = { v ->
                    draftWidget = draftWidget.copy(customTitle = v, updatedAtMillis = System.currentTimeMillis())
                    onUpdateWidget(draftWidget)
                },
                label = { Text("Widget Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Position, Pin & Width", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassPill(label = "Move Up", selected = false, onClick = onMoveUp, icon = Icons.Rounded.ArrowUpward)
                LiquidGlassPill(label = "Move Down", selected = false, onClick = onMoveDown, icon = Icons.Rounded.ArrowDownward)
                if (onTogglePin != null) {
                    LiquidGlassPill(
                        label = if (draftWidget.isPinned) "Pinned" else "Pin",
                        selected = draftWidget.isPinned,
                        onClick = {
                            draftWidget = draftWidget.copy(isPinned = !draftWidget.isPinned)
                            onTogglePin()
                        },
                        icon = Icons.Rounded.PushPin
                    )
                }
                if (onCyclePlacement != null && !placementLabel.isNullOrBlank()) {
                    LiquidGlassPill(
                        label = placementLabel,
                        selected = false,
                        onClick = onCyclePlacement,
                        icon = Icons.Rounded.Place
                    )
                }
                if (hasConfigure && onConfigureWidget != null) {
                    LiquidGlassPill(
                        label = "App Config",
                        selected = false,
                        onClick = onConfigureWidget,
                        icon = Icons.Rounded.Settings
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassPill(
                    label = "Half (1x)",
                    selected = draftWidget.widthSpan == 1,
                    onClick = {
                        draftWidget = draftWidget.copy(widthSpan = 1, updatedAtMillis = System.currentTimeMillis())
                        onUpdateWidget(draftWidget)
                    }
                )
                LiquidGlassPill(
                    label = "Full (2x)",
                    selected = draftWidget.widthSpan >= 2,
                    onClick = {
                        draftWidget = draftWidget.copy(widthSpan = 2, updatedAtMillis = System.currentTimeMillis())
                        onUpdateWidget(draftWidget)
                    }
                )
            }

            Text("Height (${draftWidget.heightDp}dp)", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = draftWidget.heightDp.toFloat().coerceIn(100f, 440f),
                onValueChange = {
                    draftWidget = draftWidget.copy(
                        heightDp = it.roundToInt().coerceIn(100, 440),
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    onUpdateWidget(draftWidget)
                },
                valueRange = 100f..440f
            )

            val curPad = draftStyle.paddingDp ?: 12
            Text("Padding (${curPad}dp)", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = curPad.toFloat(),
                onValueChange = { emitStyle(draftStyle.copy(paddingDp = it.roundToInt().coerceIn(6, 22))) },
                valueRange = 6f..22f
            )

            val curTrans = draftStyle.transparencyOverride ?: globalCfg.cardTransparency
            Text("Transparency (${(curTrans * 100).roundToInt()}%)", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = curTrans,
                onValueChange = { emitStyle(draftStyle.copy(transparencyOverride = it.coerceIn(0.04f, 0.50f))) },
                valueRange = 0.04f..0.50f
            )

            val curBorder = draftStyle.borderThicknessDp ?: globalCfg.borderThicknessDp
            val curGlow = draftStyle.borderGlowOverride ?: globalCfg.borderGlowIntensity
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Border (${String.format("%.1f", curBorder)}dp)", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = curBorder,
                        onValueChange = { emitStyle(draftStyle.copy(borderThicknessDp = it.coerceIn(0.5f, 4.0f))) },
                        valueRange = 0.5f..4.0f
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Glow (${(curGlow * 100).roundToInt()}%)", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = curGlow,
                        onValueChange = { emitStyle(draftStyle.copy(borderGlowOverride = it.coerceIn(0f, 1f))) },
                        valueRange = 0f..1f
                    )
                }
            }

            Text("Border Color", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                swatches.forEach { (hex, label) ->
                    val swatchColor = if (hex.isBlank()) globalCfg.borderColor else parseHexColor(hex, Color.Cyan)
                    LiquidGlassPill(
                        label = label,
                        selected = draftStyle.borderColorHex.equals(hex, ignoreCase = true),
                        accentColor = swatchColor,
                        onClick = { emitStyle(draftStyle.copy(borderColorHex = hex)) }
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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

fun launchInstalledOrPlayStore(context: Context, packageName: String, fallbackUrl: String? = null): Boolean {
    if (packageName.isNotBlank() && InstalledAppsRepository.launchApp(context, packageName)) return true
    val targetUrl = fallbackUrl?.takeIf { it.isNotBlank() }
        ?: "https://play.google.com/store/apps/details?id=$packageName"
    return runCatching {
        val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(targetUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
