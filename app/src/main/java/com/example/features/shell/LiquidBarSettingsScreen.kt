package com.example.features.shell

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.parseHexColor
import com.example.core.feedback.LocalFeedbackManager
import com.example.core.navigation.DockBorderMode
import com.example.core.navigation.DockContextualAnimStyle
import com.example.core.navigation.DockHorizontalAlignment
import com.example.core.navigation.DockIconRenderStyle
import com.example.core.navigation.DockPerformanceMode
import com.example.core.navigation.DockShapeType
import com.example.core.navigation.DockThemeMode
import com.example.core.navigation.DockWidthMode
import com.example.core.navigation.LauncherBarVisualizerStyle
import com.example.core.navigation.LiquidBarConfig
import com.example.core.navigation.LiquidBarIconStyle
import com.example.core.navigation.LiquidBarPosition
import com.example.core.navigation.LiquidGlassBarStyle
import com.example.core.navigation.dock.DockProfileManager
import com.example.features.launcher.InstalledAppItem
import com.example.features.shell.dockstudio.DockColorPickerDialog
import com.example.features.shell.dockstudio.DockContextualCustomizerRow
import com.example.features.shell.dockstudio.DockGesturesSectionContent
import com.example.features.shell.dockstudio.DockLayoutEditorPanel
import com.example.features.shell.dockstudio.DockMicFallbackToggleRow
import com.example.features.shell.dockstudio.DockProfilesSectionContent
import com.example.features.shell.dockstudio.DockSettingsCategoryCard
import com.example.features.shell.dockstudio.DockSliderRow
import com.example.features.shell.dockstudio.DockSwitchRow
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiquidBarSettingsScreen(
    uiState: OsShellUiState,
    viewModel: OsShellViewModel,
    installedApps: List<InstalledAppItem> = emptyList(),
    onOpenLiveStudio: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val feedback = LocalFeedbackManager.current
    val cfg = uiState.preferences.navBar
    val fb = uiState.preferences.feedback

    var searchQuery by remember { mutableStateOf("") }
    var isAdvancedMode by remember { mutableStateOf(false) }
    var addFeatureDialogOpen by remember { mutableStateOf(false) }
    var colorPickerTarget by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val payload = DockProfileManager.exportProfileToJson(cfg)
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(payload.toByteArray()) }
            }.onSuccess {
                Toast.makeText(context, "Dock profile exported to JSON", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
            }.getOrDefault("")
            val result = DockProfileManager.importProfileFromJson(cfg, raw)
            result.onSuccess { (nextCfg, profile) ->
                viewModel.updateLiquidBar { nextCfg }
                Toast.makeText(context, "Imported \"${profile.name}\"", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Invalid dock profile JSON", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun matchesSearch(vararg keywords: String): Boolean {
        val q = searchQuery.trim()
        if (q.isEmpty()) return true
        return keywords.any { it.contains(q, ignoreCase = true) }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(
                            onClick = {
                                feedback.tap()
                                onBack()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("liquid_bar_settings_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.nav_back),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Liquid Glass Dock Studio",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "13 customization categories • Real-time engine",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            feedback.confirm()
                            viewModel.resetLiquidBarDefaults()
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset all dock defaults")
                    }
                }
            }

            // Search + Basic/Advanced + Launch Live Preview Studio CTA
            item {
                LiquidGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search 13 dock categories (border, shape, gestures...)") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("liquid_bar_settings_search")
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                LiquidGlassPill(
                                    label = "Basic",
                                    selected = !isAdvancedMode,
                                    onClick = { isAdvancedMode = false }
                                )
                                LiquidGlassPill(
                                    label = "Advanced",
                                    selected = isAdvancedMode,
                                    onClick = { isAdvancedMode = true }
                                )
                            }
                            Button(
                                onClick = {
                                    feedback.confirm()
                                    onOpenLiveStudio()
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("open_live_dock_studio_btn")
                            ) {
                                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Live Preview")
                            }
                        }
                    }
                }
            }

            // 1. Profiles & Presets
            if (matchesSearch("profile", "preset", "neon", "minimal", "export", "import", "auto switch")) {
                item {
                    DockSettingsCategoryCard(
                        title = "1. Profiles & Presets",
                        subtitle = "1-tap themes, custom saves, smart auto-switch & JSON backup",
                        onResetCategory = {
                            viewModel.updateLiquidBar {
                                DockProfileManager.activateProfile(it, "neon_rgb", isManualUserChoice = true)
                            }
                        }
                    ) {
                        DockProfilesSectionContent(
                            cfg = cfg,
                            isAdvanced = isAdvancedMode,
                            onUpdateConfig = { transform -> viewModel.updateLiquidBar(transform) },
                            onExportJson = { exportLauncher.launch("liquid_dock_profile.json") },
                            onImportJson = { importLauncher.launch(arrayOf("application/json", "text/plain")) }
                        )
                    }
                }
            }

            // 2. Layout & Dimensions
            if (matchesSearch("layout", "size", "width", "height", "elevation", "spacing", "margin", "alignment")) {
                item {
                    DockSettingsCategoryCard(
                        title = "2. Dock Layout & Dimensions",
                        subtitle = "Position, alignment, width, scale, height & spacing",
                        onResetCategory = {
                            viewModel.updateLiquidBar {
                                it.copy(
                                    position = LiquidBarPosition.BOTTOM_FLOATING,
                                    barAlignment = DockHorizontalAlignment.CENTER,
                                    widthMode = DockWidthMode.FIT_MAX,
                                    barScale = 1.0f,
                                    barHeightDp = 62f,
                                    bottomElevationDp = 8f,
                                    itemSpacingDp = 4f,
                                    horizontalMarginDp = 12f,
                                    paddingHorizontalDp = 8f,
                                    paddingVerticalDp = 7f
                                )
                            }
                        }
                    ) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidBarPosition.entries.forEach { pos ->
                                LiquidGlassPill(
                                    label = pos.displayName,
                                    selected = cfg.position == pos,
                                    onClick = { viewModel.updateLiquidBar { it.copy(position = pos) } }
                                )
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DockHorizontalAlignment.entries.forEach { align ->
                                LiquidGlassPill(
                                    label = "Align ${align.displayName}",
                                    selected = cfg.barAlignment == align,
                                    onClick = { viewModel.updateLiquidBar { it.copy(barAlignment = align) } }
                                )
                            }
                            DockWidthMode.entries.forEach { wm ->
                                LiquidGlassPill(
                                    label = wm.displayName,
                                    selected = cfg.widthMode == wm,
                                    onClick = { viewModel.updateLiquidBar { it.copy(widthMode = wm) } }
                                )
                            }
                        }
                        DockSliderRow("Bar Scale (${(cfg.barScale * 100).roundToInt()}%)", cfg.barScale, 0.85f..1.20f) { v ->
                            viewModel.updateLiquidBar { it.copy(barScale = v) }
                        }
                        DockSliderRow("Dock Height (${cfg.barHeightDp.roundToInt()}dp)", cfg.barHeightDp, 52f..84f) { v ->
                            viewModel.updateLiquidBar { it.copy(barHeightDp = v) }
                        }
                        DockSliderRow("Bottom Elevation (${cfg.bottomElevationDp.roundToInt()}dp)", cfg.bottomElevationDp, 0f..36f) { v ->
                            viewModel.updateLiquidBar { it.copy(bottomElevationDp = v) }
                        }
                        DockSliderRow("Item Spacing (${cfg.itemSpacingDp.roundToInt()}dp)", cfg.itemSpacingDp, 0f..14f) { v ->
                            viewModel.updateLiquidBar { it.copy(itemSpacingDp = v) }
                        }
                        if (isAdvancedMode) {
                            DockSliderRow("Edge Margin (${cfg.horizontalMarginDp.roundToInt()}dp)", cfg.horizontalMarginDp, 4f..28f) { v ->
                                viewModel.updateLiquidBar { it.copy(horizontalMarginDp = v) }
                            }
                            DockSliderRow("Inner Padding (${cfg.paddingHorizontalDp.roundToInt()}dp)", cfg.paddingHorizontalDp, 4f..20f) { v ->
                                viewModel.updateLiquidBar { it.copy(paddingHorizontalDp = v) }
                            }
                        }
                    }
                }
            }

            // 3. Dock Shapes & Corners
            if (matchesSearch("shape", "capsule", "island", "curved", "squircle", "notch", "corner", "radius")) {
                item {
                    DockSettingsCategoryCard(
                        title = "3. Dock Shapes & Morphing",
                        subtitle = "Capsule, Island, Curved Dock, Squircle smoothing & Center Notch",
                        onResetCategory = {
                            viewModel.updateLiquidBar {
                                it.copy(
                                    dockShape = DockShapeType.CAPSULE,
                                    cornerRadiusDp = 28f,
                                    squircleSmoothness = 0.55f,
                                    centerNotchDepthDp = 0f,
                                    customTopStartRadiusDp = 26f,
                                    customTopEndRadiusDp = 26f,
                                    customBottomStartRadiusDp = 26f,
                                    customBottomEndRadiusDp = 26f
                                )
                            }
                        }
                    ) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DockShapeType.entries.forEach { shape ->
                                LiquidGlassPill(
                                    label = shape.displayName,
                                    selected = cfg.dockShape == shape,
                                    onClick = { viewModel.updateLiquidBar { it.copy(dockShape = shape) } }
                                )
                            }
                        }
                        DockSliderRow("Corner Radius (${cfg.cornerRadiusDp.roundToInt()}dp)", cfg.cornerRadiusDp, 8f..36f) { v ->
                            viewModel.updateLiquidBar { it.copy(cornerRadiusDp = v) }
                        }
                        DockSliderRow("Squircle Smoothness (${(cfg.squircleSmoothness * 100).roundToInt()}%)", cfg.squircleSmoothness, 0f..1f) { v ->
                            viewModel.updateLiquidBar { it.copy(squircleSmoothness = v) }
                        }
                        if (isAdvancedMode || cfg.dockShape == DockShapeType.CUSTOM || cfg.dockShape == DockShapeType.CURVED_DOCK) {
                            DockSliderRow("Center Notch Depth (${cfg.centerNotchDepthDp.roundToInt()}dp)", cfg.centerNotchDepthDp, 0f..14f) { v ->
                                viewModel.updateLiquidBar { it.copy(centerNotchDepthDp = v) }
                            }
                        }
                        if (cfg.dockShape == DockShapeType.CUSTOM) {
                            DockSliderRow("Top-Left (${cfg.customTopStartRadiusDp.roundToInt()}dp)", cfg.customTopStartRadiusDp, 6f..40f) { v ->
                                viewModel.updateLiquidBar { it.copy(customTopStartRadiusDp = v) }
                            }
                            DockSliderRow("Top-Right (${cfg.customTopEndRadiusDp.roundToInt()}dp)", cfg.customTopEndRadiusDp, 6f..40f) { v ->
                                viewModel.updateLiquidBar { it.copy(customTopEndRadiusDp = v) }
                            }
                            DockSliderRow("Bottom-Left (${cfg.customBottomStartRadiusDp.roundToInt()}dp)", cfg.customBottomStartRadiusDp, 6f..40f) { v ->
                                viewModel.updateLiquidBar { it.copy(customBottomStartRadiusDp = v) }
                            }
                            DockSliderRow("Bottom-Right (${cfg.customBottomEndRadiusDp.roundToInt()}dp)", cfg.customBottomEndRadiusDp, 6f..40f) { v ->
                                viewModel.updateLiquidBar { it.copy(customBottomEndRadiusDp = v) }
                            }
                        }
                    }
                }
            }

            // 4. Glass, Blur & Theme
            if (matchesSearch("glass", "blur", "transparency", "refraction", "tilt", "material you", "theme", "contrast")) {
                item {
                    DockSettingsCategoryCard(
                        title = "4. Liquid Glass, Blur & Theme",
                        subtitle = "Frosted transparency, Material You, AGSL refraction & tilt sheen",
                        onResetCategory = {
                            viewModel.updateLiquidBar {
                                it.copy(
                                    dockThemeMode = DockThemeMode.SYSTEM,
                                    glassStyle = LiquidGlassBarStyle.NEON_LIQUID,
                                    transparency = 0.88f,
                                    blurIntensity = 0.72f,
                                    useGradientFill = true,
                                    useMaterialYouDynamic = false,
                                    refractionEnabled = true,
                                    tiltReflectionEnabled = false,
                                    contrastAutoProtect = true
                                )
                            }
                        }
                    ) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DockThemeMode.entries.forEach { tm ->
                                LiquidGlassPill(
                                    label = tm.displayName,
                                    selected = cfg.dockThemeMode == tm,
                                    onClick = { viewModel.updateLiquidBar { it.copy(dockThemeMode = tm) } }
                                )
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassBarStyle.entries.forEach { gs ->
                                LiquidGlassPill(
                                    label = gs.displayName,
                                    selected = cfg.glassStyle == gs,
                                    onClick = { viewModel.updateLiquidBar { it.copy(glassStyle = gs) } }
                                )
                            }
                        }
                        DockSwitchRow("Gradient Glass Fill", checked = cfg.useGradientFill) { v ->
                            viewModel.updateLiquidBar { it.copy(useGradientFill = v) }
                        }
                        DockSliderRow("Transparency (${(cfg.transparency * 100).roundToInt()}%)", cfg.transparency, 0.35f..0.98f) { v ->
                            viewModel.updateLiquidBar { it.copy(transparency = v) }
                        }
                        DockSliderRow("Frost Blur (${(cfg.blurIntensity * 100).roundToInt()}%)", cfg.blurIntensity, 0f..1f) { v ->
                            viewModel.updateLiquidBar { it.copy(blurIntensity = v) }
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            DockSwitchRow("Material You Dynamic Colors (API 31+)", checked = cfg.useMaterialYouDynamic) { v ->
                                viewModel.updateLiquidBar { it.copy(useMaterialYouDynamic = v) }
                            }
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            DockSwitchRow("AGSL Rim Refraction (API 33+)", checked = cfg.refractionEnabled) { v ->
                                viewModel.updateLiquidBar { it.copy(refractionEnabled = v) }
                            }
                        }
                        DockSwitchRow("Foreground Tilt Reflection", checked = cfg.tiltReflectionEnabled) { v ->
                            viewModel.updateLiquidBar { it.copy(tiltReflectionEnabled = v) }
                        }
                        if (isAdvancedMode) {
                            DockSwitchRow("Auto Contrast Label Protection", checked = cfg.contrastAutoProtect) { v ->
                                viewModel.updateLiquidBar { it.copy(contrastAutoProtect = v) }
                            }
                        }
                    }
                }
            }

            // 5. RGB Border & Neon Editor
            if (matchesSearch("border", "rgb", "rainbow", "comet", "neon", "glow", "color", "pulse")) {
                item {
                    DockSettingsCategoryCard(
                        title = "5. RGB Border & Neon Studio",
                        subtitle = "Gradient flow, comet sweep, HSV color picker & glow halo",
                        onResetCategory = {
                            viewModel.updateLiquidBar {
                                it.copy(
                                    borderMode = DockBorderMode.DUAL_GRADIENT,
                                    borderThicknessDp = 1.2f,
                                    borderOpacity = 0.85f,
                                    borderGlowRadiusDp = 10f,
                                    borderAnimationSpeed = 1.0f,
                                    borderClockwise = true,
                                    borderPrimaryHex = "#00F5FF",
                                    borderSecondaryHex = "#8B5CF6",
                                    glowIntensity = 0.65f
                                )
                            }
                        }
                    ) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DockBorderMode.entries.forEach { mode ->
                                LiquidGlassPill(
                                    label = mode.displayName,
                                    selected = cfg.borderMode == mode,
                                    onClick = { viewModel.updateLiquidBar { it.copy(borderMode = mode) } }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SettingsColorButton("Border Primary", cfg.borderPrimaryHex, Modifier.weight(1f)) {
                                colorPickerTarget = "BORDER_PRIMARY"
                            }
                            SettingsColorButton("Border Secondary", cfg.borderSecondaryHex, Modifier.weight(1f)) {
                                colorPickerTarget = "BORDER_SECONDARY"
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SettingsColorButton("Glass Primary", cfg.primaryColorHex, Modifier.weight(1f)) {
                                colorPickerTarget = "GLASS_PRIMARY"
                            }
                            SettingsColorButton("Glass Secondary", cfg.secondaryColorHex, Modifier.weight(1f)) {
                                colorPickerTarget = "GLASS_SECONDARY"
                            }
                        }
                        DockSliderRow("Border Thickness (${String.format("%.1f", cfg.borderThicknessDp)}dp)", cfg.borderThicknessDp, 0f..4f) { v ->
                            viewModel.updateLiquidBar { it.copy(borderThicknessDp = v) }
                        }
                        DockSliderRow("Border Opacity (${(cfg.borderOpacity * 100).roundToInt()}%)", cfg.borderOpacity, 0f..1f) { v ->
                            viewModel.updateLiquidBar { it.copy(borderOpacity = v) }
                        }
                        DockSliderRow("Neon Glow Blur (${cfg.borderGlowRadiusDp.roundToInt()}dp)", cfg.borderGlowRadiusDp, 0f..24f) { v ->
                            viewModel.updateLiquidBar { it.copy(borderGlowRadiusDp = v) }
                        }
                        DockSliderRow("Dock Shadow Glow (${(cfg.glowIntensity * 100).roundToInt()}%)", cfg.glowIntensity, 0f..1.4f) { v ->
                            viewModel.updateLiquidBar { it.copy(glowIntensity = v) }
                        }
                        if (isAdvancedMode) {
                            DockSliderRow("RGB Speed (${String.format("%.2fx", cfg.borderAnimationSpeed)})", cfg.borderAnimationSpeed, 0.25f..3f) { v ->
                                viewModel.updateLiquidBar { it.copy(borderAnimationSpeed = v) }
                            }
                            DockSwitchRow("Clockwise Flow Direction", checked = cfg.borderClockwise) { v ->
                                viewModel.updateLiquidBar { it.copy(borderClockwise = v) }
                            }
                        }
                    }
                }
            }

            // 6. Icons, Size, Order & Folders
            if (matchesSearch("icon", "order", "drag", "folder", "label", "overflow", "size", "monochrome")) {
                item {
                    DockSettingsCategoryCard(
                        title = "6. Icons, Order, Size & Folders",
                        subtitle = "Reorder with wiggle, resize individually, hide items & group into folders",
                        onResetCategory = {
                            viewModel.updateLiquidBar {
                                it.copy(
                                    iconStyle = LiquidBarIconStyle.FILLED_ACTIVE,
                                    iconRenderStyle = DockIconRenderStyle.ORIGINAL,
                                    showLabels = true,
                                    iconSizeDp = 20f,
                                    maxVisibleItemsBeforeOverflow = 8,
                                    orderedItemIds = LiquidBarConfig.DEFAULT_SECTION_ORDER,
                                    hiddenSectionKeys = emptyList(),
                                    perItemScaleMap = emptyMap()
                                )
                            }
                        }
                    ) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DockIconRenderStyle.entries.forEach { rs ->
                                LiquidGlassPill(
                                    label = rs.displayName,
                                    selected = cfg.iconRenderStyle == rs,
                                    onClick = { viewModel.updateLiquidBar { it.copy(iconRenderStyle = rs) } }
                                )
                            }
                            LiquidBarIconStyle.entries.forEach { st ->
                                LiquidGlassPill(
                                    label = st.displayName,
                                    selected = cfg.iconStyle == st,
                                    onClick = { viewModel.updateLiquidBar { it.copy(iconStyle = st) } }
                                )
                            }
                        }
                        DockSwitchRow("Show Icon Labels", checked = cfg.showLabels) { v ->
                            viewModel.updateLiquidBar { it.copy(showLabels = v) }
                        }
                        DockSliderRow("Icon Size (${cfg.iconSizeDp.roundToInt()}dp)", cfg.iconSizeDp, 16f..26f) { v ->
                            viewModel.updateLiquidBar { it.copy(iconSizeDp = v) }
                        }
                        DockLayoutEditorPanel(
                            config = cfg,
                            installedApps = installedApps,
                            onUpdateConfig = { transform -> viewModel.updateLiquidBar(transform) }
                        )
                    }
                }
            }

            // 7. Gestures & Swipe
            if (matchesSearch("gesture", "tap", "double", "long press", "swipe", "scrub", "pager")) {
                item {
                    DockSettingsCategoryCard(
                        title = "7. Gestures, Scrubbing & Swipe",
                        subtitle = "Zero-delay taps, custom gestures, whole-screen swipe & tester",
                        onResetCategory = {
                            viewModel.updateLiquidBar {
                                it.copy(
                                    gestureBindings = LiquidBarConfig.DEFAULT_GESTURES,
                                    swipeSensitivity = 1.0f,
                                    pressSlideScrubEnabled = true,
                                    wholeScreenHorizontalSwipeEnabled = true
                                )
                            }
                        }
                    ) {
                        DockGesturesSectionContent(
                            cfg = cfg,
                            isAdvanced = isAdvancedMode,
                            onUpdateConfig = { transform -> viewModel.updateLiquidBar(transform) }
                        )
                    }
                }
            }

            // 8. Contextual Expansion Row
            if (matchesSearch("contextual", "expansion", "row", "morph", "collapse", "shortcuts")) {
                item {
                    DockSettingsCategoryCard(
                        title = "8. Contextual Two-Level Row",
                        subtitle = "Section-aware quick chips, animation & auto-collapse",
                        onResetCategory = {
                            viewModel.updateLiquidBar {
                                it.copy(
                                    contextualRowEnabled = true,
                                    contextualAnimationStyle = DockContextualAnimStyle.LIQUID_MORPH,
                                    contextualAutoCollapseSeconds = 0,
                                    customContextualBySection = emptyMap()
                                )
                            }
                        }
                    ) {
                        DockSwitchRow("Enable Contextual Row", checked = cfg.contextualRowEnabled) { v ->
                            viewModel.setContextualRowEnabled(v)
                        }
                        if (cfg.contextualRowEnabled) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DockContextualAnimStyle.entries.forEach { st ->
                                    LiquidGlassPill(
                                        label = st.displayName,
                                        selected = cfg.contextualAnimationStyle == st,
                                        onClick = { viewModel.updateLiquidBar { it.copy(contextualAnimationStyle = st) } }
                                    )
                                }
                            }
                            DockSliderRow(
                                label = if (cfg.contextualAutoCollapseSeconds == 0) "Auto-Collapse: Manual / Scroll" else "Auto-Collapse: ${cfg.contextualAutoCollapseSeconds}s",
                                value = cfg.contextualAutoCollapseSeconds.toFloat(),
                                range = 0f..20f
                            ) { v ->
                                viewModel.updateLiquidBar { it.copy(contextualAutoCollapseSeconds = v.roundToInt()) }
                            }
                            if (isAdvancedMode) {
                                DockContextualCustomizerRow(
                                    cfg = cfg,
                                    onUpdateConfig = { transform -> viewModel.updateLiquidBar(transform) }
                                )
                            }
                        }
                    }
                }
            }

            // 9. Scroll Hide & Show
            if (matchesSearch("scroll", "hide", "show", "music player", "visibility")) {
                item {
                    DockSettingsCategoryCard(
                        title = "9. Scroll Hide & Show Behavior",
                        subtitle = "Collapses contextual row first, then slides dock cleanly",
                        onResetCategory = {
                            viewModel.updateLiquidBar {
                                it.copy(
                                    autoHideOnScroll = true,
                                    scrollHideSpeed = 1.0f,
                                    scrollHideSensitivity = 1.0f,
                                    autoHideShowDelayMs = 700,
                                    hideDockOnMusicPlayer = false
                                )
                            }
                        }
                    ) {
                        DockSwitchRow("Auto-Hide on Scroll Up", checked = cfg.autoHideOnScroll) { v ->
                            viewModel.setAutoHideBar(v)
                        }
                        DockSliderRow("Animation Speed (${String.format("%.2fx", cfg.scrollHideSpeed)})", cfg.scrollHideSpeed, 0.5f..2.0f) { v ->
                            viewModel.updateLiquidBar { it.copy(scrollHideSpeed = v) }
                        }
                        DockSliderRow("Scroll Sensitivity (${String.format("%.2fx", cfg.scrollHideSensitivity)})", cfg.scrollHideSensitivity, 0.5f..2.0f) { v ->
                            viewModel.updateLiquidBar { it.copy(scrollHideSensitivity = v) }
                        }
                        DockSliderRow("Show Delay After Stop (${String.format("%.2fs", cfg.autoHideShowDelayMs / 1000f)})", cfg.autoHideShowDelayMs.toFloat(), 250f..3000f) { v ->
                            viewModel.updateLiquidBar { it.copy(autoHideShowDelayMs = v.roundToInt()) }
                        }
                        DockSwitchRow("Minimize Dock Inside Music Player", checked = cfg.hideDockOnMusicPlayer) { v ->
                            viewModel.updateLiquidBar { it.copy(hideDockOnMusicPlayer = v) }
                        }
                    }
                }
            }

            // 10. Music Reactive & Now Playing
            if (matchesSearch("music", "visualizer", "album", "palette", "now playing", "mic", "beat")) {
                item {
                    DockSettingsCategoryCard(
                        title = "10. Real Music Reactive & Now Playing",
                        subtitle = "Audio FFT, Palette album art sync, floating bubble & foreground mic mode",
                        onResetCategory = {
                            viewModel.updateLiquidBar {
                                it.copy(
                                    launcherVisualizerEnabled = true,
                                    launcherVisualizerStyle = LauncherBarVisualizerStyle.MINI_EQ_AND_WAVE,
                                    musicEffectModes = listOf("BORDER_PULSE", "BAR_WAVE"),
                                    albumArtPaletteSync = true,
                                    nowPlayingBubbleEnabled = true,
                                    micFallbackEnabled = false
                                )
                            }
                        }
                    ) {
                        DockSwitchRow("Dock Music Visualizer", checked = cfg.launcherVisualizerEnabled) { v ->
                            viewModel.updateLiquidBar { it.copy(launcherVisualizerEnabled = v) }
                        }
                        if (cfg.launcherVisualizerEnabled) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                LauncherBarVisualizerStyle.entries.forEach { vis ->
                                    LiquidGlassPill(
                                        label = vis.displayName,
                                        selected = cfg.launcherVisualizerStyle == vis,
                                        onClick = { viewModel.updateLiquidBar { it.copy(launcherVisualizerStyle = vis) } }
                                    )
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("BORDER_PULSE" to "Border Pulse", "BAR_WAVE" to "Dock Wave").forEach { (key, label) ->
                                    val on = cfg.musicEffectModes.contains(key)
                                    LiquidGlassPill(
                                        label = label,
                                        selected = on,
                                        onClick = {
                                            viewModel.updateLiquidBar { cur ->
                                                val next = cur.musicEffectModes.toMutableList()
                                                if (on) next.remove(key) else next.add(key)
                                                cur.copy(musicEffectModes = next)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                        DockSwitchRow("Album Art Palette Sync", checked = cfg.albumArtPaletteSync) { v ->
                            viewModel.updateLiquidBar { it.copy(albumArtPaletteSync = v) }
                        }
                        DockSwitchRow("Floating Now Playing Dock Bubble", checked = cfg.nowPlayingBubbleEnabled) { v ->
                            viewModel.updateLiquidBar { it.copy(nowPlayingBubbleEnabled = v) }
                        }
                        DockMicFallbackToggleRow(
                            cfg = cfg,
                            onUpdateConfig = { transform -> viewModel.updateLiquidBar(transform) }
                        )
                    }
                }
            }

            // 11. Sound & Haptic Feedback
            if (matchesSearch("sound", "click", "haptic", "vibration", "tick", "pack", "feedback")) {
                item {
                    DockSettingsCategoryCard(
                        title = "11. Sound & Haptic Feedback",
                        subtitle = "Low-latency SoundPool packs & Android 11+ Composition haptics"
                    ) {
                        DockSwitchRow("Click & Tick Sounds", subtitle = "Automatically muted when device ringer is Silent/Vibrate", checked = fb.clickSoundsEnabled) { v ->
                            viewModel.setClickSoundsEnabled(v)
                            feedback.toggle()
                        }
                        if (fb.clickSoundsEnabled) {
                            DockSliderRow("Sound Volume (${(fb.clickSoundVolume * 100).roundToInt()}%)", fb.clickSoundVolume, 0.05f..1.0f) { v ->
                                viewModel.setClickSoundVolume(v)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("GLASS", "TICK", "POP", "CHIME", "SYSTEM").forEach { style ->
                                    LiquidGlassPill(
                                        label = style,
                                        selected = fb.clickSoundStyle == style,
                                        onClick = {
                                            viewModel.setClickSoundStyle(style)
                                            feedback.tap()
                                        }
                                    )
                                }
                            }
                        }
                        DockSwitchRow("Haptic Feedback", checked = fb.hapticsEnabled) { v ->
                            viewModel.setHapticsEnabled(v)
                            feedback.toggle()
                        }
                        if (fb.hapticsEnabled) {
                            DockSliderRow("Haptic Intensity (${(fb.hapticIntensity * 100).roundToInt()}%)", fb.hapticIntensity, 0.1f..1.0f) { v ->
                                viewModel.setHapticIntensity(v)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("CRISP", "SOFT", "DEEP").forEach { style ->
                                    LiquidGlassPill(
                                        label = style,
                                        selected = fb.hapticStyle == style,
                                        onClick = {
                                            viewModel.setHapticStyle(style)
                                            feedback.tap()
                                        }
                                    )
                                }
                            }
                        }
                        OutlinedButton(onClick = { feedback.confirm() }, shape = CircleShape) {
                            Icon(Icons.Rounded.Vibration, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Test Sound & Haptic")
                        }
                    }
                }
            }

            // 12. + Add Quick Contextual Features & Bar Effects
            if (matchesSearch("feature", "shortcut", "effect", "add", "rim", "beat", "shade")) {
                item {
                    DockSettingsCategoryCard(
                        title = "12. Quick Features & Effects",
                        subtitle = "Manage quick contextual chips & visual effects"
                    ) {
                        Button(
                            onClick = {
                                feedback.tap()
                                addFeatureDialogOpen = true
                            },
                            shape = CircleShape,
                            modifier = Modifier.testTag("liquid_bar_add_feature_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("+ Add Feature")
                        }
                        if (cfg.customFeatures.isEmpty()) {
                            Text("No legacy contextual features active.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                cfg.customFeatures.forEach { feat ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White.copy(alpha = 0.05f))
                                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(feat.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                Text("${feat.featureType.displayName} • ${feat.subtitle}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Switch(checked = feat.enabled, onCheckedChange = { viewModel.toggleLiquidBarFeature(feat.id) })
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            IconButton(onClick = { viewModel.moveLiquidBarFeature(feat.id, -1) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { viewModel.moveLiquidBarFeature(feat.id, 1) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { viewModel.removeLiquidBarFeature(feat.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove ${feat.title}", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 13. Performance & Accessibility
            if (matchesSearch("performance", "battery", "accessibility", "animation", "speed", "reduce motion")) {
                item {
                    DockSettingsCategoryCard(
                        title = "13. Performance & Accessibility",
                        subtitle = "GPU tiering, Battery Saver & Android Reduce Motion compliance",
                        onResetCategory = {
                            viewModel.updateLiquidBar {
                                it.copy(
                                    performanceMode = DockPerformanceMode.BALANCED,
                                    honorSystemBatterySaver = true,
                                    honorReduceMotion = true,
                                    animationSpeed = 1.0f
                                )
                            }
                        }
                    ) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DockPerformanceMode.entries.forEach { mode ->
                                LiquidGlassPill(
                                    label = mode.displayName,
                                    selected = cfg.performanceMode == mode,
                                    onClick = { viewModel.updateLiquidBar { it.copy(performanceMode = mode) } }
                                )
                            }
                        }
                        DockSliderRow("Global Animation Speed (${String.format("%.2fx", cfg.animationSpeed)})", cfg.animationSpeed, 0.5f..2.0f) { v ->
                            viewModel.updateLiquidBar { it.copy(animationSpeed = v) }
                        }
                        DockSwitchRow(
                            label = "Auto-Simplify on Battery Saver",
                            subtitle = "Pauses continuous border & shader loops when OS Power Saver is active",
                            checked = cfg.honorSystemBatterySaver
                        ) { v -> viewModel.updateLiquidBar { it.copy(honorSystemBatterySaver = v) } }
                        DockSwitchRow(
                            label = "Honor Android Reduce Motion",
                            subtitle = "Minimizes spring morphs & loops when OS animations are disabled",
                            checked = cfg.honorReduceMotion
                        ) { v -> viewModel.updateLiquidBar { it.copy(honorReduceMotion = v) } }
                    }
                }
            }
        }
    }

    colorPickerTarget?.let { target ->
        val (title, hex, opacity) = when (target) {
            "BORDER_PRIMARY" -> Triple("Border Primary Color", cfg.borderPrimaryHex, cfg.borderOpacity)
            "BORDER_SECONDARY" -> Triple("Border Secondary Color", cfg.borderSecondaryHex, cfg.borderOpacity)
            "GLASS_PRIMARY" -> Triple("Dock Primary Tint", cfg.primaryColorHex, 1f)
            else -> Triple("Dock Secondary Tint", cfg.secondaryColorHex, 1f)
        }
        DockColorPickerDialog(
            title = title,
            initialHex = hex,
            initialOpacity = opacity,
            showOpacitySlider = target.startsWith("BORDER"),
            onConfirm = { newHex, newAlpha ->
                viewModel.updateLiquidBar { cur ->
                    when (target) {
                        "BORDER_PRIMARY" -> cur.copy(borderPrimaryHex = newHex, borderOpacity = newAlpha)
                        "BORDER_SECONDARY" -> cur.copy(borderSecondaryHex = newHex, borderOpacity = newAlpha)
                        "GLASS_PRIMARY" -> cur.copy(primaryColorHex = newHex)
                        else -> cur.copy(secondaryColorHex = newHex)
                    }
                }
                colorPickerTarget = null
            },
            onDismiss = { colorPickerTarget = null }
        )
    }

    if (addFeatureDialogOpen) {
        AlertDialog(
            onDismissRequest = { addFeatureDialogOpen = false },
            title = { Text("+ Add Contextual Bar Feature") },
            text = {
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(LiquidBarConfig.FEATURE_CATALOG, key = { it.id }) { catalogItem ->
                        val alreadyAdded = cfg.customFeatures.any { it.id == catalogItem.id }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .clickable {
                                    feedback.selection()
                                    viewModel.addLiquidBarFeature(catalogItem)
                                    addFeatureDialogOpen = false
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(catalogItem.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${catalogItem.featureType.displayName} • ${catalogItem.subtitle}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (alreadyAdded) "Added" else "Add",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { addFeatureDialogOpen = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsColorButton(
    label: String,
    hex: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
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
