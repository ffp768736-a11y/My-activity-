package com.example.features.tools

import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.features.launcher.InstalledAppsRepository
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

/**
 * Real millisecond-accurate Stopwatch with lap recording.
 */
@Composable
internal fun StopwatchToolCard(
    title: String,
    modifier: Modifier = Modifier
) {
    var running by remember { mutableStateOf(false) }
    var startRealtimeMs by remember { mutableLongStateOf(0L) }
    var accumulatedMs by remember { mutableLongStateOf(0L) }
    var displayElapsedMs by remember { mutableLongStateOf(0L) }
    val laps = remember { mutableStateListOf<Long>() }

    LaunchedEffect(running, startRealtimeMs, accumulatedMs) {
        while (running) {
            displayElapsedMs = accumulatedMs + (SystemClock.elapsedRealtime() - startRealtimeMs)
            delay(33L)
        }
    }

    val totalMs = displayElapsedMs.coerceAtLeast(0L)
    val mins = (totalMs / 60_000L)
    val secs = (totalMs % 60_000L) / 1_000L
    val centis = (totalMs % 1_000L) / 10L
    val formatted = String.format(Locale.US, "%02d:%02d.%02d", mins, secs, centis)

    LiquidGlassCard(modifier = modifier.testTag("tool_stopwatch_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }

            Text(
                text = formatted,
                style = MaterialTheme.typography.displayMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("tools_stopwatch_display")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (running) {
                            accumulatedMs += (SystemClock.elapsedRealtime() - startRealtimeMs)
                            displayElapsedMs = accumulatedMs
                            running = false
                        } else {
                            startRealtimeMs = SystemClock.elapsedRealtime()
                            running = true
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.testTag("tools_stopwatch_start_pause")
                ) {
                    Icon(
                        if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (running) "Pause" else "Start")
                }

                OutlinedButton(
                    onClick = {
                        if (totalMs > 0L) laps.add(0, totalMs)
                    },
                    enabled = running || totalMs > 0L,
                    shape = CircleShape,
                    modifier = Modifier.testTag("tools_stopwatch_lap")
                ) {
                    Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Lap")
                }

                OutlinedButton(
                    onClick = {
                        running = false
                        accumulatedMs = 0L
                        displayElapsedMs = 0L
                        startRealtimeMs = 0L
                        laps.clear()
                    },
                    shape = CircleShape,
                    modifier = Modifier.testTag("tools_stopwatch_reset")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset")
                }
            }

            if (laps.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Laps (${laps.size})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    laps.take(8).forEachIndexed { idx, lapMs ->
                        val lapNum = laps.size - idx
                        val lm = lapMs / 60_000L
                        val ls = (lapMs % 60_000L) / 1_000L
                        val lc = (lapMs % 1_000L) / 10L
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Lap #$lapNum", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                String.format(Locale.US, "%02d:%02d.%02d", lm, ls, lc),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Real Date Calculator: difference between two dates + add/subtract days offset.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DateCalculatorToolCard(
    title: String,
    modifier: Modifier = Modifier
) {
    val formatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false } }
    val displayFmt = remember { SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()) }
    val todayStr = remember { formatter.format(Calendar.getInstance().time) }

    var mode by remember { mutableIntStateOf(0) } // 0 = diff, 1 = add/sub
    var startDateText by remember { mutableStateOf(todayStr) }
    var endDateText by remember { mutableStateOf(todayStr) }
    var offsetDaysText by remember { mutableStateOf("30") }
    var subtractMode by remember { mutableStateOf(false) }

    val diffResult = remember(startDateText, endDateText) {
        val d1 = runCatching { formatter.parse(startDateText.trim()) }.getOrNull()
        val d2 = runCatching { formatter.parse(endDateText.trim()) }.getOrNull()
        if (d1 == null || d2 == null) {
            null
        } else {
            val c1 = Calendar.getInstance().apply { time = if (d1.before(d2)) d1 else d2 }
            val c2 = Calendar.getInstance().apply { time = if (d1.before(d2)) d2 else d1 }
            val totalDays = abs((c2.timeInMillis - c1.timeInMillis) / 86_400_000L)
            var years = c2.get(Calendar.YEAR) - c1.get(Calendar.YEAR)
            var months = c2.get(Calendar.MONTH) - c1.get(Calendar.MONTH)
            var days = c2.get(Calendar.DAY_OF_MONTH) - c1.get(Calendar.DAY_OF_MONTH)
            if (days < 0) {
                months -= 1
                val prev = (c2.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
                days += prev.getActualMaximum(Calendar.DAY_OF_MONTH)
            }
            if (months < 0) {
                years -= 1
                months += 12
            }
            "$years yr, $months mo, $days day ($totalDays total days)"
        }
    }

    val offsetResult = remember(startDateText, offsetDaysText, subtractMode) {
        val d1 = runCatching { formatter.parse(startDateText.trim()) }.getOrNull()
        val days = offsetDaysText.toIntOrNull()
        if (d1 == null || days == null) {
            null
        } else {
            val cal = Calendar.getInstance().apply {
                time = d1
                add(Calendar.DAY_OF_YEAR, if (subtractMode) -days else days)
            }
            displayFmt.format(cal.time)
        }
    }

    LiquidGlassCard(modifier = modifier.testTag("tool_date_calc_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.DateRange, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassPill(label = "Difference", selected = mode == 0, onClick = { mode = 0 })
                LiquidGlassPill(label = "Add / Subtract", selected = mode == 1, onClick = { mode = 1 })
            }

            OutlinedTextField(
                value = startDateText,
                onValueChange = { startDateText = it },
                label = { Text("Start Date (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (mode == 0) {
                OutlinedTextField(
                    value = endDateText,
                    onValueChange = { endDateText = it },
                    label = { Text("End Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = diffResult ?: "Enter valid dates in YYYY-MM-DD format",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (diffResult != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = offsetDaysText,
                        onValueChange = { offsetDaysText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassPill(
                        label = "+",
                        selected = !subtractMode,
                        onClick = { subtractMode = false }
                    )
                    LiquidGlassPill(
                        label = "−",
                        selected = subtractMode,
                        onClick = { subtractMode = true }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = offsetResult ?: "Enter valid start date and days",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (offsetResult != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

/**
 * Real Android device utility shortcuts: Notification Shade, Settings, Wi-Fi, Display, App Info.
 */
@Composable
internal fun DeviceShortcutsToolCard(
    title: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var shadeHint by remember { mutableStateOf<String?>(null) }

    fun openSystemSettings(action: String, fallbackUri: Uri? = null) {
        val intent = Intent(action, fallbackUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val ok = runCatching { context.startActivity(intent); true }.getOrDefault(false)
        if (!ok) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    LiquidGlassCard(modifier = modifier.testTag("tool_device_shortcuts_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }

            DeviceShortcutRow(
                label = "Open Notification Shade",
                subtitle = "Pull down quick settings & alerts",
                icon = Icons.Rounded.Notifications,
                onClick = {
                    val ok = InstalledAppsRepository.expandNotificationShade(context)
                    shadeHint = if (ok) null else "Restricted by this Android ROM — swipe down from the top bar."
                }
            )
            if (shadeHint != null) {
                Text(shadeHint!!, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            DeviceShortcutRow(
                label = "System Settings",
                subtitle = "Open Android main settings",
                icon = Icons.Rounded.Settings,
                onClick = { openSystemSettings(Settings.ACTION_SETTINGS) }
            )
            DeviceShortcutRow(
                label = "Wi-Fi & Internet",
                subtitle = "Manage network connections",
                icon = Icons.Rounded.Wifi,
                onClick = { openSystemSettings(Settings.ACTION_WIFI_SETTINGS) }
            )
            DeviceShortcutRow(
                label = "Display Settings",
                subtitle = "Brightness, dark mode & refresh rate",
                icon = Icons.Rounded.DisplaySettings,
                onClick = { openSystemSettings(Settings.ACTION_DISPLAY_SETTINGS) }
            )
            DeviceShortcutRow(
                label = "App Permissions & Info",
                subtitle = "Manage this app's Android settings",
                icon = Icons.Rounded.Info,
                onClick = {
                    openSystemSettings(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    )
                }
            )
        }
    }
}

@Composable
private fun DeviceShortcutRow(
    label: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
