package com.example.features.music.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LocalLiquidGlassConfig
import com.example.features.music.MusicStudioUiState
import com.example.features.music.model.EqualizerPresetProfile
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun MusicEqualizerTab(
    uiState: MusicStudioUiState,
    onSetEnabled: (Boolean) -> Unit,
    onSetBandLevel: (Int, Int) -> Unit,
    onApplyHardwarePreset: (Int) -> Unit,
    onSetBassBoost: (Int) -> Unit,
    onSetVolumeBoostPercent: (Int) -> Unit,
    onSetSpeedAndPitch: (Float, Float) -> Unit,
    onResetFlat: () -> Unit,
    onSaveCustomProfile: (String) -> Unit,
    onApplySavedProfile: (EqualizerPresetProfile) -> Unit
) {
    val eq = uiState.equalizer
    val support = eq.support
    val accent = LocalLiquidGlassConfig.current.accentColor
    val secondary = LocalLiquidGlassConfig.current.secondaryColor

    var saveDialogOpen by remember { mutableStateOf(false) }
    var profileName by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Master DSP & Hardware Support Status
        item {
            LiquidGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Studio Equalizer & DSP",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = support.statusNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = accent
                        )
                    }
                    Switch(
                        checked = eq.enabled,
                        onCheckedChange = onSetEnabled,
                        modifier = Modifier.testTag("eq_master_switch")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SupportBadge("EQ", support.equalizerSupported)
                    SupportBadge("BassBoost", support.bassBoostSupported)
                    SupportBadge("VolBoost", support.loudnessEnhancerSupported)
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onResetFlat,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset Flat")
                    }
                    OutlinedButton(
                        onClick = { saveDialogOpen = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Preset")
                    }
                }
            }
        }

        // Hardware & Saved Presets
        if (eq.hardwarePresets.isNotEmpty() || eq.savedProfiles.isNotEmpty()) {
            item {
                LiquidGlassCard {
                    if (eq.hardwarePresets.isNotEmpty()) {
                        Text("Hardware Presets", style = MaterialTheme.typography.labelLarge, color = accent)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(eq.hardwarePresets) { idx, name ->
                                val selected = eq.selectedHardwarePresetIndex == idx
                                PresetPill(
                                    label = name,
                                    selected = selected,
                                    accent = accent,
                                    onClick = { onApplyHardwarePreset(idx) }
                                )
                            }
                        }
                    }
                    if (eq.savedProfiles.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Saved Custom Profiles", style = MaterialTheme.typography.labelLarge, color = secondary)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(eq.savedProfiles, key = { it.id }) { profile ->
                                PresetPill(
                                    label = profile.name,
                                    selected = false,
                                    accent = secondary,
                                    onClick = { onApplySavedProfile(profile) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Frequency Bands
        item {
            LiquidGlassCard {
                Text(
                    text = "Frequency Bands",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (eq.bands.isEmpty()) {
                    Text(
                        text = "Play a local track to read device hardware frequency bands.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    eq.bands.forEach { band ->
                        val db = band.levelMillibels / 100f
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(band.label, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = String.format(Locale.US, "%+.1f dB", db),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent
                                )
                            }
                            Slider(
                                value = band.levelMillibels.toFloat(),
                                onValueChange = { v -> onSetBandLevel(band.bandIndex, v.roundToInt()) },
                                valueRange = band.minMillibels.toFloat()..band.maxMillibels.toFloat(),
                                enabled = eq.enabled && support.equalizerSupported,
                                colors = SliderDefaults.colors(
                                    thumbColor = accent,
                                    activeTrackColor = accent
                                )
                            )
                        }
                    }
                }
            }
        }

        // Separate Safe Volume Boost (100% - 200%) & Bass Boost
        item {
            LiquidGlassCard {
                Text(
                    text = "Volume Boost & Bass Engine",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Volume Boost (LoudnessEnhancer)", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "${eq.volumeBoostPercent}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (eq.volumeBoostPercent > 150) Color(0xFFF59E0B) else accent
                    )
                }
                Slider(
                    value = eq.volumeBoostPercent.toFloat(),
                    onValueChange = { v -> onSetVolumeBoostPercent(v.roundToInt()) },
                    valueRange = 100f..200f,
                    enabled = eq.enabled && support.loudnessEnhancerSupported,
                    modifier = Modifier.testTag("eq_volume_boost_slider")
                )
                Text(
                    text = if (support.loudnessEnhancerSupported) {
                        "Hardware-bounded 100%–200% gain limiter to avoid distortion."
                    } else {
                        "LoudnessEnhancer requires an active playback audio session supported by this device."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Bass Boost", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "${(eq.bassBoostStrength / 10)}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = secondary
                    )
                }
                Slider(
                    value = eq.bassBoostStrength.toFloat(),
                    onValueChange = { v -> onSetBassBoost(v.roundToInt()) },
                    valueRange = 0f..1000f,
                    enabled = eq.enabled && support.bassBoostSupported
                )
            }
        }

        // Speed & Pitch (ExoPlayer PlaybackParameters)
        item {
            LiquidGlassCard {
                Text(
                    text = "Playback Speed & Pitch",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Speed", style = MaterialTheme.typography.bodyMedium)
                    Text(String.format(Locale.US, "%.2fx", eq.playbackSpeed), color = accent)
                }
                Slider(
                    value = eq.playbackSpeed,
                    onValueChange = { s -> onSetSpeedAndPitch(s, eq.playbackPitch) },
                    valueRange = 0.5f..2.0f
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Pitch", style = MaterialTheme.typography.bodyMedium)
                    Text(String.format(Locale.US, "%.2fx", eq.playbackPitch), color = secondary)
                }
                Slider(
                    value = eq.playbackPitch,
                    onValueChange = { p -> onSetSpeedAndPitch(eq.playbackSpeed, p) },
                    valueRange = 0.5f..2.0f
                )
            }
        }
    }

    if (saveDialogOpen) {
        AlertDialog(
            onDismissRequest = { saveDialogOpen = false },
            title = { Text("Save Equalizer Profile") },
            text = {
                OutlinedTextField(
                    value = profileName,
                    onValueChange = { profileName = it },
                    label = { Text("Profile Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveCustomProfile(profileName)
                        profileName = ""
                        saveDialogOpen = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { saveDialogOpen = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SupportBadge(label: String, supported: Boolean) {
    val color = if (supported) Color(0xFF34D399) else Color(0xFF94A3B8)
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.5f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = if (supported) "$label: Active" else "$label: Unavailable",
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

@Composable
private fun PresetPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(if (selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.07f))
            .border(1.dp, if (selected) accent else Color.White.copy(alpha = 0.16f), CircleShape)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurface
        )
    }
}
