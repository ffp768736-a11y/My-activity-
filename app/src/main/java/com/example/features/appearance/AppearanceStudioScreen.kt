package com.example.features.appearance

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassConfig
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.LocalLiquidGlassConfig
import com.example.core.designsystem.isValidHexColor
import com.example.core.designsystem.parseHexColor
import com.example.core.feedback.LocalFeedbackManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private data class ThemePreviewOption(
    val title: String,
    val subtitle: String,
    val swatchA: Color,
    val swatchB: Color,
    val isDark: Boolean,
    val buildConfig: (LiquidGlassConfig) -> LiquidGlassConfig
)

private data class WallpaperPresetOption(
    val id: String,
    val label: String,
    val colors: List<Color>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceStudioScreen(
    currentConfig: LiquidGlassConfig,
    onApplyAndSave: (LiquidGlassConfig) -> Unit,
    onResetDefault: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val feedback = LocalFeedbackManager.current

    var draft by remember(currentConfig) { mutableStateOf(currentConfig) }
    var customAccentInput by remember(draft.accentHex) { mutableStateOf(draft.accentHex) }
    var customSecondaryInput by remember(draft.secondaryHex) { mutableStateOf(draft.secondaryHex) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val savedPath = copyWallpaperToInternalStorage(context, uri)
                if (savedPath != null) {
                    draft = draft.copy(
                        wallpaperPreset = "CUSTOM_IMAGE",
                        customWallpaperPath = savedPath
                    )
                    statusMessage = "Custom wallpaper loaded into Live Preview. Tap Apply & Save to commit."
                } else {
                    statusMessage = "Unable to import selected image."
                }
            }
        }
    }

    val themeCards = remember {
        listOf(
            ThemePreviewOption(
                title = "Minimal Black",
                subtitle = "Pure OLED black monochrome & crisp contrast",
                swatchA = Color(0xFF000000),
                swatchB = Color(0xFF1E293B),
                isDark = true,
                buildConfig = { prev ->
                    LiquidGlassConfig.minimalBlackPreset().copy(
                        customWallpaperPath = prev.customWallpaperPath,
                        animationSpeed = prev.animationSpeed,
                        reduceMotion = prev.reduceMotion
                    )
                }
            ),
            ThemePreviewOption(
                title = "Minimal White",
                subtitle = "Clean pure white light minimal & high clarity",
                swatchA = Color(0xFFFFFFFF),
                swatchB = Color(0xFFE2E8F0),
                isDark = false,
                buildConfig = { prev ->
                    LiquidGlassConfig.minimalWhitePreset().copy(
                        customWallpaperPath = prev.customWallpaperPath,
                        animationSpeed = prev.animationSpeed,
                        reduceMotion = prev.reduceMotion
                    )
                }
            ),
            ThemePreviewOption(
                title = "Aurora Obsidian",
                subtitle = "Cyan & violet cyber liquid glass",
                swatchA = Color(0xFF22D3EE),
                swatchB = Color(0xFF8B5CF6),
                isDark = true,
                buildConfig = { prev ->
                    LiquidGlassConfig(
                        themeMode = "DARK",
                        presetName = "Aurora Obsidian",
                        wallpaperPreset = prev.wallpaperPreset,
                        customWallpaperPath = prev.customWallpaperPath,
                        accentHex = "#22D3EE",
                        secondaryHex = "#8B5CF6",
                        borderColorHex = "#22D3EE",
                        borderSecondaryHex = "#8B5CF6",
                        cardBorderOverrides = prev.cardBorderOverrides
                    )
                }
            ),
            ThemePreviewOption(
                title = "Rose Petal Silk",
                subtitle = "Blush pink floating petals & warm glass",
                swatchA = Color(0xFFFB7185),
                swatchB = Color(0xFFF472B6),
                isDark = true,
                buildConfig = { prev ->
                    LiquidGlassConfig.rosePetalPreset().copy(
                        customWallpaperPath = prev.customWallpaperPath,
                        cardBorderOverrides = prev.cardBorderOverrides
                    )
                }
            ),
            ThemePreviewOption(
                title = "Emerald Pulse",
                subtitle = "Mint glass with cool ocean depth",
                swatchA = Color(0xFF34D399),
                swatchB = Color(0xFF0EA5E9),
                isDark = true,
                buildConfig = { prev ->
                    prev.copy(
                        themeMode = "DARK",
                        isMinimalMode = false,
                        presetName = "Emerald Pulse",
                        wallpaperPreset = "EMERALD_NIGHT",
                        accentHex = "#34D399",
                        secondaryHex = "#0EA5E9",
                        borderColorHex = "#34D399",
                        borderSecondaryHex = "#0EA5E9",
                        useGradient = true
                    )
                }
            )
        )
    }

    val wallpapers = remember {
        listOf(
            WallpaperPresetOption("DEFAULT_AURA", "Obsidian Aura", listOf(Color(0xFF060913), Color(0xFF141B36))),
            WallpaperPresetOption("PURE_BLACK", "Minimal Black", listOf(Color(0xFF000000), Color(0xFF09090B))),
            WallpaperPresetOption("PURE_WHITE", "Minimal White", listOf(Color(0xFFFFFFFF), Color(0xFFE2E8F0))),
            WallpaperPresetOption("ROSE_SILK", "Rose Silk", listOf(Color(0xFF280D1F), Color(0xFFFB7185))),
            WallpaperPresetOption("CYBER_GRID", "Cyber Violet", listOf(Color(0xFF050714), Color(0xFF4C1D95))),
            WallpaperPresetOption("EMERALD_NIGHT", "Emerald Mist", listOf(Color(0xFF031412), Color(0xFF047857)))
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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
                                .testTag("appearance_back_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.nav_back))
                        }
                        Column {
                            Text(
                                text = "Appearance Studio",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Live preview, Minimal Black/White & Liquid Glass",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Button(
                        onClick = {
                            feedback.confirm()
                            onApplyAndSave(draft)
                            statusMessage = "Appearance applied and saved."
                        },
                        shape = CircleShape,
                        modifier = Modifier.testTag("appearance_apply_save_btn")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Apply")
                    }
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                item {
                    LiquidGlassCard(contentPadding = 12.dp) {
                        Text(
                            text = statusMessage ?: "",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Live Interactive Preview Window
            item {
                CompositionLocalProvider(LocalLiquidGlassConfig provides draft) {
                    val previewBg = when (draft.themeMode) {
                        "MINIMAL_BLACK" -> Brush.verticalGradient(listOf(Color(0xFF000000), Color(0xFF09090B)))
                        "MINIMAL_WHITE" -> Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF1F5F9)))
                        else -> Brush.linearGradient(
                            listOf(
                                parseHexColor(draft.accentHex, Color.Cyan).copy(alpha = 0.20f),
                                parseHexColor(draft.secondaryHex, Color.Magenta).copy(alpha = 0.18f)
                            )
                        )
                    }
                    val previewTextPrimary = if (draft.themeMode == "MINIMAL_WHITE" || draft.themeMode == "LIGHT") {
                        Color(0xFF0F172A)
                    } else {
                        Color(0xFFF8FAFC)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(draft.cornerRadiusDp.dp))
                            .background(previewBg)
                            .border(
                                1.dp,
                                parseHexColor(draft.borderColorHex, Color.Cyan).copy(alpha = 0.4f),
                                RoundedCornerShape(draft.cornerRadiusDp.dp)
                            )
                            .padding(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "LIVE PREVIEW • ${draft.presetName} • ${draft.borderStyle.replace('_', ' ')}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = previewTextPrimary
                            )
                            LiquidGlassCard(contentPadding = 12.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Global RGB Border Preview",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = previewTextPrimary
                                        )
                                        Text(
                                            text = "${String.format("%.1fdp", draft.borderThicknessDp)} • Opacity ${(draft.borderOpacity * 100).toInt()}% • Glow ${(draft.borderGlowIntensity * 100).toInt()}%",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = parseHexColor(draft.borderColorHex, MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(parseHexColor(draft.borderColorHex, Color.Cyan))
                                        )
                                        if (draft.borderGradientEnabled) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(parseHexColor(draft.borderSecondaryHex, Color.Magenta))
                                            )
                                        }
                                    }
                                }
                            }
                            if (draft.cardBorderOverrides.isNotEmpty()) {
                                val firstEntry = draft.cardBorderOverrides.entries.first()
                                LiquidGlassCard(cardId = firstEntry.key, contentPadding = 10.dp) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Custom Card Preview (${firstEntry.key})",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = previewTextPrimary
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(parseHexColor(firstEntry.value, Color.Cyan))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Primary Theme Mode Switcher
            item {
                LiquidGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Theme Mode", style = MaterialTheme.typography.titleMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "MINIMAL_BLACK" to "Minimal Black",
                                "MINIMAL_WHITE" to "Minimal White",
                                "SYSTEM" to "System Default",
                                "DARK" to "Dark Glass",
                                "LIGHT" to "Light Glass"
                            ).forEach { (mode, label) ->
                                LiquidGlassPill(
                                    label = label,
                                    selected = draft.themeMode == mode,
                                    onClick = {
                                        draft = when (mode) {
                                            "MINIMAL_BLACK" -> LiquidGlassConfig.minimalBlackPreset().copy(
                                                customWallpaperPath = draft.customWallpaperPath
                                            )
                                            "MINIMAL_WHITE" -> LiquidGlassConfig.minimalWhitePreset().copy(
                                                customWallpaperPath = draft.customWallpaperPath
                                            )
                                            else -> draft.copy(
                                                themeMode = mode,
                                                isMinimalMode = false,
                                                isDarkEffective = mode == "DARK"
                                            )
                                        }
                                    },
                                    modifier = Modifier.testTag("theme_mode_$mode")
                                )
                            }
                        }
                    }
                }
            }

            // Curated Theme Preview Cards
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Curated Theme Presets",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(themeCards, key = { it.title }) { card ->
                            val selected = draft.presetName == card.title
                            LiquidGlassCard(
                                onClick = {
                                    draft = card.buildConfig(draft)
                                    statusMessage = "${card.title} loaded in preview."
                                },
                                modifier = Modifier
                                    .width(190.dp)
                                    .testTag("theme_preset_${card.title}"),
                                contentPadding = 12.dp
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Brush.horizontalGradient(listOf(card.swatchA, card.swatchB)))
                                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected",
                                                tint = if (card.isDark) Color.White else Color.Black,
                                                modifier = Modifier
                                                    .align(Alignment.Center)
                                                    .size(20.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = card.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = card.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Manual Wallpapers & Custom Image Background (decoupled from theme & RGB border colors)
            item {
                LiquidGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Wallpaper & Background", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Manual wallpaper only — never forces or overrides your theme or RGB border colors.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(wallpapers, key = { it.id }) { wp ->
                                val selected = draft.wallpaperPreset == wp.id
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            feedback.selection()
                                            draft = draft.copy(wallpaperPreset = wp.id)
                                        }
                                        .padding(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp, 84.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Brush.verticalGradient(wp.colors))
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                shape = RoundedCornerShape(12.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = "Selected wallpaper",
                                                tint = if (wp.id == "PURE_WHITE") Color.Black else Color.White
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(wp.label, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    feedback.tap()
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pick_custom_wallpaper_btn")
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Choose Photo")
                            }
                            if (draft.customWallpaperPath.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        draft = draft.copy(
                                            wallpaperPreset = "DEFAULT_AURA",
                                            customWallpaperPath = ""
                                        )
                                    },
                                    shape = CircleShape
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Clear Photo")
                                }
                            }
                        }
                    }
                }
            }

            // Interactive RGB Color Picker & Per-Card Border Customization
            item {
                BorderCustomizationCard(
                    draft = draft,
                    onUpdateDraft = { updated ->
                        draft = updated
                        customAccentInput = updated.accentHex
                        customSecondaryInput = updated.secondaryHex
                    }
                )
            }

            // Glass, Blur, Shadows, Glow, Corner Radius
            item {
                LiquidGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Liquid Glass Surface & Geometry", style = MaterialTheme.typography.titleMedium)
                        LabeledSlider(
                            label = "Card Transparency / Opacity",
                            valueText = "${(draft.cardTransparency * 100).toInt()}%",
                            value = draft.cardTransparency,
                            range = 0.05f..0.48f,
                            onValueChange = { draft = draft.copy(cardTransparency = it) }
                        )
                        LabeledSlider(
                            label = "Backdrop Blur Intensity",
                            valueText = "${(draft.blurIntensity * 100).toInt()}%",
                            value = draft.blurIntensity,
                            range = 0f..1f,
                            onValueChange = { draft = draft.copy(blurIntensity = it) }
                        )
                        LabeledSlider(
                            label = "Background Dim / Contrast",
                            valueText = "${(draft.backgroundDarkness * 100).toInt()}%",
                            value = draft.backgroundDarkness,
                            range = 0.2f..1.0f,
                            onValueChange = { draft = draft.copy(backgroundDarkness = it) }
                        )
                        LabeledSlider(
                            label = "Corner Radius",
                            valueText = "${draft.cornerRadiusDp.toInt()}dp",
                            value = draft.cornerRadiusDp,
                            range = 8f..34f,
                            onValueChange = { draft = draft.copy(cornerRadiusDp = it) }
                        )
                        LabeledSlider(
                            label = "Shadow Depth",
                            valueText = "${draft.shadowElevationDp.toInt()}dp",
                            value = draft.shadowElevationDp,
                            range = 0f..24f,
                            onValueChange = { draft = draft.copy(shadowElevationDp = it) }
                        )
                        LabeledSlider(
                            label = "Ambient Glow Intensity",
                            valueText = "${(draft.glowIntensity * 100).toInt()}%",
                            value = draft.glowIntensity,
                            range = 0f..1f,
                            onValueChange = { draft = draft.copy(glowIntensity = it) }
                        )
                    }
                }
            }

            // Colors, Custom HEX, Gradients & Rose Petal Visual Effect
            item {
                LiquidGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Accent Colors, Gradients & Rose Petal Effect", style = MaterialTheme.typography.titleMedium)
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Triple("Cyber Cyan", "#22D3EE", "#8B5CF6"),
                                Triple("Rose Blush", "#FB7185", "#F472B6"),
                                Triple("Pure Mono", "#FFFFFF", "#94A3B8"),
                                Triple("Mint Aura", "#34D399", "#0EA5E9"),
                                Triple("Solar Gold", "#FBBF24", "#F97316"),
                                Triple("Electric Blue", "#3B82F6", "#6366F1")
                            ).forEach { (name, a, s) ->
                                LiquidGlassPill(
                                    label = name,
                                    selected = draft.accentHex.equals(a, ignoreCase = true),
                                    onClick = {
                                        draft = draft.copy(accentHex = a, secondaryHex = s)
                                        customAccentInput = a
                                        customSecondaryInput = s
                                    }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = customAccentInput,
                                onValueChange = {
                                    customAccentInput = it
                                    if (isValidHexColor(it)) {
                                        draft = draft.copy(accentHex = if (it.startsWith("#")) it else "#$it")
                                    }
                                },
                                label = { Text("Accent HEX") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customSecondaryInput,
                                onValueChange = {
                                    customSecondaryInput = it
                                    if (isValidHexColor(it)) {
                                        draft = draft.copy(secondaryHex = if (it.startsWith("#")) it else "#$it")
                                    }
                                },
                                label = { Text("Gradient HEX") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Enable Dual-Tone Gradients", style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = draft.useGradient,
                                onCheckedChange = { draft = draft.copy(useGradient = it) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFFB7185), modifier = Modifier.size(18.dp))
                                    Text("Rose Petal / Pink Visual Effect", style = MaterialTheme.typography.bodyLarge)
                                }
                                Text(
                                    text = "Floating luminous blush rose petals across background",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = draft.rosePetalEffectEnabled,
                                onCheckedChange = { draft = draft.copy(rosePetalEffectEnabled = it) },
                                modifier = Modifier.testTag("rose_petal_switch")
                            )
                        }

                        if (draft.rosePetalEffectEnabled) {
                            LabeledSlider(
                                label = "Rose Petal Intensity",
                                valueText = "${(draft.rosePetalIntensity * 100).toInt()}%",
                                value = draft.rosePetalIntensity,
                                range = 0.1f..1.0f,
                                onValueChange = { draft = draft.copy(rosePetalIntensity = it) }
                            )
                        }

                        LabeledSlider(
                            label = "Animation Speed",
                            valueText = String.format("%.1fx", draft.animationSpeed),
                            value = draft.animationSpeed,
                            range = 0.5f..2.0f,
                            onValueChange = { draft = draft.copy(animationSpeed = it) }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Reduce Motion", style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = draft.reduceMotion,
                                onCheckedChange = { draft = draft.copy(reduceMotion = it) }
                            )
                        }
                    }
                }
            }

            // Save / Apply / Reset Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            feedback.confirm()
                            onResetDefault()
                            draft = LiquidGlassConfig()
                            statusMessage = "Appearance reset to default."
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("appearance_reset_btn")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset Default")
                    }
                    Button(
                        onClick = {
                            feedback.confirm()
                            onApplyAndSave(draft)
                            statusMessage = "Appearance applied and saved."
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("appearance_save_bottom_btn")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Apply & Save")
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valueText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onValueChange, valueRange = range)
    }
}

private suspend fun copyWallpaperToInternalStorage(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
        val dest = File(dir, "custom_wallpaper_${System.currentTimeMillis()}.jpg")
        // Clean older custom wallpaper copies
        dir.listFiles()?.forEach { old -> if (old.isFile) old.delete() }
        context.contentResolver.openInputStream(uri)?.use { input ->
            dest.outputStream().use { output -> input.copyTo(output) }
        }
        dest.takeIf { it.exists() && it.length() > 0L }?.absolutePath
    }.getOrNull()
}
