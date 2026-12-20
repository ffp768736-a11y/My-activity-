package com.example.features.tools

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.feedback.LocalFeedbackManager
import com.example.features.launcher.InstalledAppItem
import com.example.features.launcher.InstalledAppsRepository
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Calendar

@Immutable
data class AgeBreakdown(
    val years: Int,
    val months: Int,
    val days: Int,
    val totalDays: Long,
    val totalWeeks: Long,
    val totalMonths: Int,
    val daysUntilNextBirthday: Int,
    val nextBirthdayAge: Int,
    val isValid: Boolean,
    val errorMessage: String? = null
)

fun calculateAgeBreakdown(
    birthYear: Int,
    birthMonth1Based: Int,
    birthDay: Int,
    targetYear: Int,
    targetMonth1Based: Int,
    targetDay: Int
): AgeBreakdown {
    if (birthYear !in 1900..2200 || targetYear !in 1900..2200 ||
        birthMonth1Based !in 1..12 || targetMonth1Based !in 1..12
    ) {
        return AgeBreakdown(0, 0, 0, 0L, 0L, 0, 0, 0, isValid = false, errorMessage = "Enter a valid year and month.")
    }

    val dob = Calendar.getInstance().apply {
        isLenient = false
        clear()
        set(Calendar.YEAR, birthYear)
        set(Calendar.MONTH, birthMonth1Based - 1)
        set(Calendar.DAY_OF_MONTH, birthDay)
    }
    val target = Calendar.getInstance().apply {
        isLenient = false
        clear()
        set(Calendar.YEAR, targetYear)
        set(Calendar.MONTH, targetMonth1Based - 1)
        set(Calendar.DAY_OF_MONTH, targetDay)
    }

    val dobMillis = runCatching { dob.timeInMillis }.getOrNull()
        ?: return AgeBreakdown(0, 0, 0, 0L, 0L, 0, 0, 0, isValid = false, errorMessage = "Invalid birth day for selected month.")
    val targetMillis = runCatching { target.timeInMillis }.getOrNull()
        ?: return AgeBreakdown(0, 0, 0, 0L, 0L, 0, 0, 0, isValid = false, errorMessage = "Invalid target date.")

    if (dobMillis > targetMillis) {
        return AgeBreakdown(0, 0, 0, 0L, 0L, 0, 0, 0, isValid = false, errorMessage = "Date of birth cannot be after target date.")
    }

    var years = targetYear - birthYear
    var months = targetMonth1Based - birthMonth1Based
    var days = targetDay - birthDay

    if (days < 0) {
        months -= 1
        val prevMonthCal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, targetYear)
            set(Calendar.MONTH, targetMonth1Based - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -1)
        }
        days += prevMonthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
    if (months < 0) {
        years -= 1
        months += 12
    }

    val diffDays = ((targetMillis - dobMillis) / (24L * 60L * 60L * 1000L)).coerceAtLeast(0L)
    val totalWeeks = diffDays / 7L
    val totalMonths = years * 12 + months

    val nextBirthday = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, targetYear)
        set(Calendar.MONTH, birthMonth1Based - 1)
        set(Calendar.DAY_OF_MONTH, birthDay.coerceAtMost(
            Calendar.getInstance().apply {
                clear()
                set(Calendar.YEAR, targetYear)
                set(Calendar.MONTH, birthMonth1Based - 1)
                set(Calendar.DAY_OF_MONTH, 1)
            }.getActualMaximum(Calendar.DAY_OF_MONTH)
        ))
    }
    if (nextBirthday.timeInMillis < targetMillis) {
        nextBirthday.set(Calendar.YEAR, targetYear + 1)
        val maxDayNextYear = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, targetYear + 1)
            set(Calendar.MONTH, birthMonth1Based - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
        nextBirthday.set(Calendar.DAY_OF_MONTH, birthDay.coerceAtMost(maxDayNextYear))
    }
    val daysToNextBirthday = ((nextBirthday.timeInMillis - targetMillis) / (24L * 60L * 60L * 1000L))
        .toInt()
        .coerceAtLeast(0)

    return AgeBreakdown(
        years = years,
        months = months,
        days = days,
        totalDays = diffDays,
        totalWeeks = totalWeeks,
        totalMonths = totalMonths,
        daysUntilNextBirthday = daysToNextBirthday,
        nextBirthdayAge = years + 1,
        isValid = true
    )
}

@Composable
internal fun AgeCalculatorToolCard(
    title: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val today = remember {
        Calendar.getInstance().let {
            Triple(it.get(Calendar.YEAR), it.get(Calendar.MONTH) + 1, it.get(Calendar.DAY_OF_MONTH))
        }
    }

    var dobDayText by remember { mutableStateOf("15") }
    var dobMonthText by remember { mutableStateOf("8") }
    var dobYearText by remember { mutableStateOf("1998") }
    var useCustomTarget by remember { mutableStateOf(false) }
    var targetDayText by remember { mutableStateOf(today.third.toString()) }
    var targetMonthText by remember { mutableStateOf(today.second.toString()) }
    var targetYearText by remember { mutableStateOf(today.first.toString()) }

    val dobDay = dobDayText.toIntOrNull() ?: 0
    val dobMonth = dobMonthText.toIntOrNull() ?: 0
    val dobYear = dobYearText.toIntOrNull() ?: 0
    val tgtDay = if (useCustomTarget) (targetDayText.toIntOrNull() ?: 0) else today.third
    val tgtMonth = if (useCustomTarget) (targetMonthText.toIntOrNull() ?: 0) else today.second
    val tgtYear = if (useCustomTarget) (targetYearText.toIntOrNull() ?: 0) else today.first

    val breakdown = remember(dobYear, dobMonth, dobDay, tgtYear, tgtMonth, tgtDay) {
        calculateAgeBreakdown(dobYear, dobMonth, dobDay, tgtYear, tgtMonth, tgtDay)
    }

    LiquidGlassCard(modifier = modifier.testTag("tool_age_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Cake, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    LiquidGlassPill(
                        label = if (useCustomTarget) "Custom Target" else "vs Today",
                        selected = useCustomTarget,
                        onClick = { useCustomTarget = !useCustomTarget }
                    )
                    if (breakdown.isValid) {
                        IconButton(
                            onClick = {
                                val summary = "${breakdown.years}y ${breakdown.months}m ${breakdown.days}d (${breakdown.totalDays} days)"
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Age Result", summary))
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy age breakdown")
                        }
                    }
                }
            }

            Text("Date of Birth", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = dobDayText,
                    onValueChange = { if (it.length <= 2) dobDayText = it.filter(Char::isDigit) },
                    label = { Text("Day") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dobMonthText,
                    onValueChange = { if (it.length <= 2) dobMonthText = it.filter(Char::isDigit) },
                    label = { Text("Month") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dobYearText,
                    onValueChange = { if (it.length <= 4) dobYearText = it.filter(Char::isDigit) },
                    label = { Text("Year") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1.35f)
                )
            }

            if (useCustomTarget) {
                Text("Target Date", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetDayText,
                        onValueChange = { if (it.length <= 2) targetDayText = it.filter(Char::isDigit) },
                        label = { Text("Day") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetMonthText,
                        onValueChange = { if (it.length <= 2) targetMonthText = it.filter(Char::isDigit) },
                        label = { Text("Month") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetYearText,
                        onValueChange = { if (it.length <= 4) targetYearText = it.filter(Char::isDigit) },
                        label = { Text("Year") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1.35f)
                    )
                }
            }

            if (breakdown.isValid) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${breakdown.years} Years • ${breakdown.months} Months • ${breakdown.days} Days",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("tools_age_dob_summary")
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Total Days: ${breakdown.totalDays}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Weeks: ${breakdown.totalWeeks}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Months: ${breakdown.totalMonths}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = if (breakdown.daysUntilNextBirthday == 0) {
                            "Happy Birthday! Turning ${breakdown.years} today."
                        } else {
                            "Next birthday (turning ${breakdown.nextBirthdayAge}): in ${breakdown.daysUntilNextBirthday} day(s)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            } else {
                Text(
                    text = breakdown.errorMessage ?: "Enter a valid birth date.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Immutable
data class HighlightedAppTarget(
    val displayTitle: String,
    val subtitle: String,
    val installedApp: InstalledAppItem?
)

@Immutable
data class UtilityAppDiscovery(
    val mtManager: HighlightedAppTarget,
    val termux: HighlightedAppTarget,
    val installedPhoneApps: List<InstalledAppItem>
)

private val MT_MANAGER_PACKAGES = setOf("bin.mt.plus", "bin.mt.plus.canary")
private val TERMUX_PACKAGES = setOf("com.termux", "com.termux.api", "com.termux.styling")

fun buildUtilityAppDiscovery(installedApps: List<InstalledAppItem>): UtilityAppDiscovery {
    val mtItem = installedApps.firstOrNull { app ->
        MT_MANAGER_PACKAGES.contains(app.packageName.lowercase()) ||
            app.label.equals("MT Manager", ignoreCase = true)
    }
    val termuxItem = installedApps.firstOrNull { app ->
        TERMUX_PACKAGES.contains(app.packageName.lowercase()) ||
            app.label.equals("Termux", ignoreCase = true)
    }
    val others = installedApps
        .filter { app ->
            app.packageName != mtItem?.packageName && app.packageName != termuxItem?.packageName
        }
        .take(8)

    return UtilityAppDiscovery(
        mtManager = HighlightedAppTarget(
            displayTitle = mtItem?.label ?: "MT Manager",
            subtitle = mtItem?.packageName ?: "Not installed on device",
            installedApp = mtItem
        ),
        termux = HighlightedAppTarget(
            displayTitle = termuxItem?.label ?: "Termux",
            subtitle = termuxItem?.packageName ?: "Not installed on device",
            installedApp = termuxItem
        ),
        installedPhoneApps = others
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UtilityAppShortcutsCard(
    title: String,
    installedApps: List<InstalledAppItem>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val feedback = LocalFeedbackManager.current
    val discovery = remember(installedApps) { buildUtilityAppDiscovery(installedApps) }
    var launchFeedback by remember { mutableStateOf<String?>(null) }

    LiquidGlassCard(modifier = modifier.testTag("tool_dev_apps_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Terminal, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(discovery.mtManager, discovery.termux).forEach { target ->
                    val app = target.installedApp
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (app != null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (app != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable(enabled = app != null) {
                                if (app != null) {
                                    feedback.tap()
                                    val launched = InstalledAppsRepository.launchApp(context, app.packageName)
                                    launchFeedback = if (launched) "Opened ${app.label}" else "Unable to open ${app.label}"
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (app?.icon != null) {
                            Image(
                                bitmap = app.icon,
                                contentDescription = target.displayTitle,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = target.displayTitle,
                                tint = if (app != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = target.displayTitle,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (app != null) "Installed • Launch" else "Not installed",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (app != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (app != null) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Open ${target.displayTitle}",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            if (discovery.installedPhoneApps.isNotEmpty()) {
                Text(
                    text = "Installed Device Apps (${installedApps.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    discovery.installedPhoneApps.forEach { app ->
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .clickable {
                                    feedback.tap()
                                    val ok = InstalledAppsRepository.launchApp(context, app.packageName)
                                    launchFeedback = if (ok) "Opened ${app.label}" else "Unable to launch ${app.label}"
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (app.icon != null) {
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "No external launchable apps reported on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            launchFeedback?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
