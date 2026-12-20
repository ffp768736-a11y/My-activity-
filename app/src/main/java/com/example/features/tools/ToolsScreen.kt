package com.example.features.tools

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.local.db.GoalEntity
import com.example.core.data.local.db.PersonalOsDatabase
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.widgets.PinnedWebsitesAndAppsBlock
import com.example.core.widgets.SectionCustomizeToolbar
import com.example.core.widgets.UniversalCardLayoutEngine
import com.example.core.widgets.UniversalCardLayoutItem
import com.example.core.widgets.UniversalEditableCardHost
import com.example.core.widgets.UniversalSectionWidgetsBlock
import com.example.core.widgets.rememberUniversalSectionController
import com.example.features.launcher.InstalledAppItem
import com.example.features.launcher.InstalledAppsRepository
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsScreen(
    userId: String,
    installedApps: List<InstalledAppItem> = emptyList(),
    quickFocusTool: String? = null,
    onConsumeQuickFocus: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember(context) { PersonalOsDatabase.getInstance(context) }
    val goals by remember(userId) { db.goalDao().observeAll(userId) }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var loadedInstalledApps by remember(installedApps) { mutableStateOf(installedApps) }
    LaunchedEffect(installedApps) {
        if (installedApps.isNotEmpty()) {
            loadedInstalledApps = installedApps
        } else {
            loadedInstalledApps = InstalledAppsRepository.loadLaunchableApps(context)
        }
    }

    var activeTool by remember { mutableStateOf("ALL") }
    LaunchedEffect(quickFocusTool) {
        if (quickFocusTool != null) {
            activeTool = quickFocusTool
            onConsumeQuickFocus()
        }
    }

    val defaultCards = remember {
        listOf(
            UniversalCardLayoutItem("tool_qr", "QR & Barcode Scanner", widthSpan = 2),
            UniversalCardLayoutItem("tool_torch", "Torch", widthSpan = 2),
            UniversalCardLayoutItem("tool_age", "Age Calculator", widthSpan = 2),
            UniversalCardLayoutItem("tool_dev_apps", "MT Manager, Termux & Apps", widthSpan = 2),
            UniversalCardLayoutItem("tools_shortcuts", "Websites & App Shortcuts", widthSpan = 2),
            UniversalCardLayoutItem("tool_calc", "Calculator", widthSpan = 2),
            UniversalCardLayoutItem("tool_timer", "Stopwatch & Focus Timer", widthSpan = 2),
            UniversalCardLayoutItem("tool_converter", "Unit Converter", widthSpan = 2),
            UniversalCardLayoutItem("tool_life_plan", "Life Goals & Planning", widthSpan = 2)
        )
    }
    val sectionController = rememberUniversalSectionController(
        userId = userId,
        sectionId = "tools",
        sectionLabel = "Tools",
        defaultCards = defaultCards
    )

    val rows = remember(sectionController.cardItems) {
        UniversalCardLayoutEngine.buildRows(sectionController.cardItems)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                SectionCustomizeToolbar(
                    sectionId = "tools",
                    isEditMode = sectionController.isEditMode,
                    hiddenCount = sectionController.cardItems.count { !it.visible || it.removed },
                    onToggleEditMode = { sectionController.onSetEditMode(!sectionController.isEditMode) },
                    onAddWidgetOrShortcut = sectionController.onOpenPicker,
                    onShowHiddenSheet = sectionController.onOpenHiddenDialog,
                    onResetLayout = sectionController.onResetCardLayout,
                    onCancelEditMode = sectionController.onCancelEditMode
                )
            }

            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "ALL" to "All Tools",
                        "QR" to "QR Scanner",
                        "TORCH" to "Torch",
                        "AGE" to "Age Calc",
                        "DEV_APPS" to "Phone Apps",
                        "SHORTCUTS" to "Websites & Apps",
                        "CALC" to "Calculator",
                        "TIMER" to "Timer & Stopwatch",
                        "CONVERT" to "Unit Converter",
                        "PLAN" to "Life Planning"
                    ).forEach { (key, label) ->
                        LiquidGlassPill(label = label, selected = activeTool == key, onClick = { activeTool = key })
                    }
                }
            }

            items(rows, key = { r -> r.joinToString("_") { it.id } }) { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { cardSpec ->
                        val matchesToolFilter = when (activeTool) {
                            "QR" -> cardSpec.id == "tool_qr"
                            "TORCH" -> cardSpec.id == "tool_torch"
                            "AGE" -> cardSpec.id == "tool_age"
                            "DEV_APPS" -> cardSpec.id == "tool_dev_apps"
                            "SHORTCUTS" -> cardSpec.id == "tools_shortcuts"
                            "CALC" -> cardSpec.id == "tool_calc"
                            "TIMER" -> cardSpec.id == "tool_timer"
                            "CONVERT" -> cardSpec.id == "tool_converter"
                            "PLAN" -> cardSpec.id == "tool_life_plan"
                            else -> true
                        }
                        if (matchesToolFilter) {
                            Box(modifier = Modifier.weight(1f)) {
                                UniversalEditableCardHost(
                                    item = cardSpec,
                                    isEditMode = sectionController.isEditMode,
                                    onEnterEditMode = { sectionController.onSetEditMode(true) },
                                    onMoveUp = { sectionController.onMoveCard(cardSpec.id, -1) },
                                    onMoveDown = { sectionController.onMoveCard(cardSpec.id, 1) },
                                    onToggleWidth = { sectionController.onToggleCardWidth(cardSpec.id) },
                                    onCycleHeight = { sectionController.onCycleCardHeight(cardSpec.id) },
                                    onRename = { sectionController.onRenameCard(cardSpec.id, it) },
                                    onHide = { sectionController.onHideCard(cardSpec.id) },
                                    onRemove = { sectionController.onRemoveCard(cardSpec.id) },
                                    onResizeHeightDp = { h -> sectionController.onResizeCardHeightDp(cardSpec.id, h) },
                                    onUpdateItem = sectionController.onUpdateCardItem
                                ) { title, minHeightMod ->
                                    when (cardSpec.id) {
                                        "tool_qr" -> QrScannerToolCard(title, minHeightMod)
                                        "tool_torch" -> TorchToolCard(title, minHeightMod)
                                        "tool_age" -> AgeCalculatorToolCard(title, minHeightMod)
                                        "tool_dev_apps" -> UtilityAppShortcutsCard(
                                            title = title,
                                            installedApps = loadedInstalledApps,
                                            modifier = minHeightMod
                                        )
                                        "tools_shortcuts" -> PinnedWebsitesAndAppsBlock(
                                            userId = userId,
                                            sectionId = "tools",
                                            sectionLabel = "Tools",
                                            modifier = minHeightMod
                                        )
                                        "tool_calc" -> CalculatorToolCard(title, context, minHeightMod)
                                        "tool_timer" -> TimerStopwatchToolCard(title, minHeightMod)
                                        "tool_converter" -> UnitConverterToolCard(title, minHeightMod)
                                        "tool_life_plan" -> LifePlanningCard(
                                            title = title,
                                            goals = goals,
                                            onAddGoal = { gTitle, gCat ->
                                                scope.launch {
                                                    db.goalDao().upsert(
                                                        GoalEntity(
                                                            id = UUID.randomUUID().toString(),
                                                            userId = userId,
                                                            title = gTitle,
                                                            category = gCat,
                                                            progressPercent = 0,
                                                            sortOrder = goals.size
                                                        )
                                                    )
                                                }
                                            },
                                            onUpdateProgress = { g, pct ->
                                                scope.launch {
                                                    db.goalDao().upsert(
                                                        g.copy(progressPercent = pct, completed = pct >= 100, updatedAtMillis = System.currentTimeMillis())
                                                    )
                                                }
                                            },
                                            onDeleteGoal = { id ->
                                                scope.launch { db.goalDao().deleteById(userId, id) }
                                            },
                                            modifier = minHeightMod
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                UniversalSectionWidgetsBlock(
                    controller = sectionController,
                    showEmptyDropSlot = false,
                    emptyTitle = "Add Tool Widget or App Shortcut",
                    emptySubtitle = "Pin clock, weather, notes, or utility Android widgets here"
                )
            }
        }
    }
}

@Composable
private fun CalculatorToolCard(title: String, context: Context, modifier: Modifier = Modifier) {
    var expression by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("0") }

    LiquidGlassCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                IconButton(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Calculator Result", result))
                }, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy result")
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(12.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = expression.ifBlank { "0" },
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End
                )
                Text(
                    text = result,
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.End
                )
            }

            val keys = listOf(
                listOf("7", "8", "9", "/"),
                listOf("4", "5", "6", "*"),
                listOf("1", "2", "3", "-"),
                listOf("C", "0", ".", "+"),
                listOf("⌫", "(", ")", "=")
            )
            keys.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { key ->
                        OutlinedButton(
                            onClick = {
                                when (key) {
                                    "C" -> {
                                        expression = ""
                                        result = "0"
                                    }
                                    "⌫" -> {
                                        if (expression.isNotEmpty()) expression = expression.dropLast(1)
                                    }
                                    "=" -> {
                                        result = evaluateMathExpression(expression)
                                    }
                                    else -> {
                                        expression += key
                                        val live = evaluateMathExpression(expression)
                                        if (live != "Err") result = live
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(key, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

fun evaluateMathExpression(raw: String): String {
    if (raw.isBlank()) return "0"
    return runCatching {
        val tokens = raw.replace(" ", "")
        var pos = -1
        var ch = 0

        fun nextChar() {
            pos++
            ch = if (pos < tokens.length) tokens[pos].code else -1
        }

        fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        lateinit var parseExpression: () -> Double
        lateinit var parseTerm: () -> Double
        lateinit var parseFactor: () -> Double

        parseFactor = {
            if (eat('+'.code)) parseFactor()
            else if (eat('-'.code)) -parseFactor()
            else {
                val startPos = pos
                val x: Double
                if (eat('('.code)) {
                    x = parseExpression()
                    eat(')'.code)
                } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                    while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                    x = tokens.substring(startPos, pos).toDouble()
                } else {
                    throw IllegalArgumentException("Unexpected char")
                }
                x
            }
        }

        parseTerm = {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parseFactor()
                    eat('/'.code) -> {
                        val d = parseFactor()
                        if (d == 0.0) throw ArithmeticException("Div by zero")
                        x / d
                    }
                    else -> break
                }
            }
            x
        }

        parseExpression = {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> break
                }
            }
            x
        }

        nextChar()
        val value = parseExpression()
        if (pos < tokens.length) throw IllegalArgumentException("Trailing char")
        if (value % 1.0 == 0.0 && kotlin.math.abs(value) < 1e12) {
            value.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
        }
    }.getOrDefault("Err")
}

@Composable
private fun TimerStopwatchToolCard(title: String, modifier: Modifier = Modifier) {
    var elapsedSec by remember { mutableLongStateOf(0L) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running) {
            delay(1000L)
            elapsedSec += 1L
        }
    }

    val hrs = elapsedSec / 3600
    val mins = (elapsedSec % 3600) / 60
    val secs = elapsedSec % 60
    val formatted = String.format("%02d:%02d:%02d", hrs, mins, secs)

    LiquidGlassCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Text(
                text = formatted,
                style = MaterialTheme.typography.displayMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.primary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { running = !running }, shape = CircleShape) {
                    Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (running) "Pause" else "Start")
                }
                OutlinedButton(onClick = {
                    running = false
                    elapsedSec = 0L
                }, shape = CircleShape) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnitConverterToolCard(title: String, modifier: Modifier = Modifier) {
    var mode by remember { mutableStateOf("KM_MI") }
    var input by remember { mutableStateOf("10") }
    val num = input.toDoubleOrNull() ?: 0.0
    val outputText = when (mode) {
        "KM_MI" -> String.format("%.3f miles", num * 0.621371)
        "KG_LB" -> String.format("%.3f lbs", num * 2.20462)
        else -> String.format("%.2f °F", num * 9.0 / 5.0 + 32.0)
    }

    LiquidGlassCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassPill("km → miles", mode == "KM_MI", { mode = "KM_MI" })
                LiquidGlassPill("kg → lbs", mode == "KG_LB", { mode = "KG_LB" })
                LiquidGlassPill("°C → °F", mode == "C_F", { mode = "C_F" })
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("Input") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Text("= $outputText", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun LifePlanningCard(
    title: String,
    goals: List<GoalEntity>,
    onAddGoal: (String, String) -> Unit,
    onUpdateProgress: (GoalEntity, Int) -> Unit,
    onDeleteGoal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var newGoalTitle by remember { mutableStateOf("") }
    var newGoalCat by remember { mutableStateOf("Growth") }

    LiquidGlassCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("$title (${goals.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newGoalTitle,
                    onValueChange = { newGoalTitle = it },
                    placeholder = { Text("Add milestone or life goal...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("tools_goal_input")
                )
                Button(
                    onClick = {
                        if (newGoalTitle.isNotBlank()) {
                            onAddGoal(newGoalTitle.trim(), newGoalCat)
                            newGoalTitle = ""
                        }
                    },
                    enabled = newGoalTitle.isNotBlank(),
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add goal")
                }
            }
            if (goals.isEmpty()) {
                Text(
                    text = "Track personal milestones and progress sliders saved locally in Room.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                goals.forEach { g ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                if (g.completed) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                                }
                                Text("${g.title} (${g.progressPercent}%)", style = MaterialTheme.typography.titleSmall)
                            }
                            IconButton(onClick = { onDeleteGoal(g.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete goal", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        LinearProgressIndicator(
                            progress = { (g.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().clip(CircleShape)
                        )
                        Slider(
                            value = g.progressPercent.toFloat(),
                            onValueChange = { onUpdateProgress(g, it.toInt().coerceIn(0, 100)) },
                            valueRange = 0f..100f
                        )
                    }
                }
            }
        }
    }
}
