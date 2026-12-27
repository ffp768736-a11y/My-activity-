package com.example.features.tools

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.local.db.GoalEntity
import com.example.core.data.local.db.PersonalOsDatabase
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.widgets.PinnedWebsitesAndAppsBlock
import com.example.core.widgets.SectionCustomizeToolbar
import com.example.core.widgets.UniversalCardLayoutItem
import com.example.core.widgets.UniversalSectionWidgetsBlock
import com.example.core.widgets.rememberUniversalSectionController
import com.example.features.launcher.InstalledAppItem
import com.example.features.launcher.InstalledAppsRepository
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

private enum class ToolCategory(val key: String, val label: String) {
    ALL("ALL", "All"),
    EVERYDAY("EVERYDAY", "Everyday"),
    PHONE("PHONE", "Phone & Digital"),
    PERSONAL("PERSONAL", "Personal")
}

private data class DailyToolMeta(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: ToolCategory,
    val icon: ImageVector,
    val accent: Color,
    val keywords: String
)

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

    val toolCatalog = remember {
        listOf(
            // Everyday Utilities
            DailyToolMeta("CALC", "Calculator", "Live math & clipboard", ToolCategory.EVERYDAY, Icons.Rounded.Calculate, Color(0xFF22D3EE), "math calc sum divide multiply"),
            DailyToolMeta("CONVERT", "Unit Converter", "km, kg, temperature", ToolCategory.EVERYDAY, Icons.Rounded.SwapHoriz, Color(0xFF34D399), "units miles pounds fahrenheit"),
            DailyToolMeta("TIMER", "Focus Timer", "Quick countdown & session", ToolCategory.EVERYDAY, Icons.Rounded.HourglassTop, Color(0xFFA78BFA), "countdown pomodoro clock"),
            DailyToolMeta("STOPWATCH", "Stopwatch", "Lap timing & centis", ToolCategory.EVERYDAY, Icons.Rounded.Timer, Color(0xFF38BDF8), "lap chronometer speed"),
            DailyToolMeta("QR", "QR Scanner", "Links & text camera scan", ToolCategory.EVERYDAY, Icons.Rounded.QrCodeScanner, Color(0xFF2DD4BF), "qr code camera link"),
            DailyToolMeta("BARCODE", "Barcode Scanner", "EAN, UPC & Code 128", ToolCategory.EVERYDAY, Icons.Rounded.QrCode2, Color(0xFF60A5FA), "product barcode scan"),
            // Phone & Digital Utilities
            DailyToolMeta("DEV_APPS", "Phone Apps", "Termux, MT & utilities", ToolCategory.PHONE, Icons.Rounded.Apps, Color(0xFF818CF8), "apps termux launcher"),
            DailyToolMeta("SHORTCUTS", "Websites & Apps", "Pinned quick shortcuts", ToolCategory.PHONE, Icons.Rounded.Language, Color(0xFFF472B6), "web bookmarks pin"),
            DailyToolMeta("TORCH", "Torch", "Rear camera flashlight", ToolCategory.PHONE, Icons.Rounded.FlashlightOn, Color(0xFFFACC15), "flashlight light led"),
            DailyToolMeta("DEVICE", "Device Shortcuts", "Shade, Wi-Fi & Settings", ToolCategory.PHONE, Icons.Rounded.Settings, Color(0xFF94A3B8), "settings wifi display notification shade"),
            // Personal Utilities
            DailyToolMeta("AGE", "Age Calculator", "Exact years, months, days", ToolCategory.PERSONAL, Icons.Rounded.Cake, Color(0xFFFB7185), "birthday age dob"),
            DailyToolMeta("DATE_CALC", "Date Calculator", "Date diff & add/sub days", ToolCategory.PERSONAL, Icons.Rounded.DateRange, Color(0xFFFBBF24), "calendar duration days"),
            DailyToolMeta("PLAN", "Life Planning", "Room-backed personal goals", ToolCategory.PERSONAL, Icons.Rounded.Flag, Color(0xFF4ADE80), "goals milestones habits")
        )
    }

    var selectedCategory by remember { mutableStateOf(ToolCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var activeTool by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(quickFocusTool) {
        if (quickFocusTool != null) {
            activeTool = if (quickFocusTool == "ALL") null else quickFocusTool
            onConsumeQuickFocus()
        }
    }

    BackHandler(enabled = activeTool != null) {
        activeTool = null
    }

    val defaultCards = remember {
        toolCatalog.map { UniversalCardLayoutItem("tool_${it.id.lowercase()}", it.title, widthSpan = 2) }
    }
    val sectionController = rememberUniversalSectionController(
        userId = userId,
        sectionId = "tools",
        sectionLabel = "Tools",
        defaultCards = defaultCards
    )

    val filteredTools = remember(toolCatalog, selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        toolCatalog.filter { tool ->
            val catMatch = selectedCategory == ToolCategory.ALL || tool.category == selectedCategory
            val qMatch = q.isBlank() ||
                tool.title.lowercase().contains(q) ||
                tool.subtitle.lowercase().contains(q) ||
                tool.category.label.lowercase().contains(q) ||
                tool.keywords.contains(q)
            catMatch && qMatch
        }
    }

    val activeMeta = remember(activeTool, toolCatalog) {
        activeTool?.let { id -> toolCatalog.firstOrNull { it.id == id } }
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

            if (activeMeta == null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Daily Life Tools Hub",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search calculator, barcode, stopwatch, settings...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear tool search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tools_hub_search_input")
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ToolCategory.entries.forEach { cat ->
                                LiquidGlassPill(
                                    label = cat.label,
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    modifier = Modifier.testTag("tools_category_${cat.key.lowercase()}")
                                )
                            }
                        }
                    }
                }

                if (filteredTools.isEmpty()) {
                    item {
                        LiquidGlassCard {
                            Text(
                                text = "No tools match \"$searchQuery\". Try another keyword or category.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    val toolGroups = if (selectedCategory == ToolCategory.ALL && searchQuery.isBlank()) {
                        listOf(ToolCategory.EVERYDAY, ToolCategory.PHONE, ToolCategory.PERSONAL).map { cat ->
                            cat to filteredTools.filter { it.category == cat }
                        }
                    } else {
                        listOf(selectedCategory to filteredTools)
                    }

                    toolGroups.forEach { (category, toolsInGroup) ->
                        if (toolsInGroup.isNotEmpty()) {
                            if (selectedCategory == ToolCategory.ALL && searchQuery.isBlank()) {
                                item(key = "cat_header_${category.key}") {
                                    Text(
                                        text = category.label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                                    )
                                }
                            }
                            items(toolsInGroup.chunked(2), key = { row -> row.joinToString("_") { it.id } }) { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { tool ->
                                        ToolHubGridCard(
                                            tool = tool,
                                            onClick = { activeTool = tool.id },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item(key = "active_tool_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { activeTool = null },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("tools_back_to_hub_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Tools Hub")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeMeta.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = activeMeta.category.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = activeMeta.accent
                            )
                        }
                    }
                }

                item(key = "active_tool_${activeMeta.id}") {
                    when (activeMeta.id) {
                        "QR" -> QrScannerToolCard("QR Scanner", barcodeMode = false)
                        "BARCODE" -> QrScannerToolCard("Barcode Scanner", barcodeMode = true)
                        "TORCH" -> TorchToolCard("Torch")
                        "AGE" -> AgeCalculatorToolCard("Age Calculator")
                        "DATE_CALC" -> DateCalculatorToolCard("Date Calculator")
                        "DEV_APPS" -> UtilityAppShortcutsCard(
                            title = "Phone Apps & Utilities",
                            installedApps = loadedInstalledApps
                        )
                        "SHORTCUTS" -> PinnedWebsitesAndAppsBlock(
                            userId = userId,
                            sectionId = "tools",
                            sectionLabel = "Tools"
                        )
                        "DEVICE" -> DeviceShortcutsToolCard("Device Shortcuts")
                        "CALC" -> CalculatorToolCard("Calculator", context)
                        "TIMER" -> FocusTimerToolCard("Focus Timer")
                        "STOPWATCH" -> StopwatchToolCard("Stopwatch")
                        "CONVERT" -> UnitConverterToolCard("Unit Converter")
                        "PLAN" -> LifePlanningCard(
                            title = "Life Goals & Planning",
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
                            }
                        )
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
private fun ToolHubGridCard(
    tool: DailyToolMeta,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        onClick = onClick,
        highlightColor = tool.accent,
        cornerRadius = 18.dp,
        contentPadding = 12.dp,
        modifier = modifier.testTag("tool_hub_card_${tool.id.lowercase()}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tool.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tool.icon,
                    contentDescription = tool.title,
                    tint = tool.accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = tool.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tool.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
            String.format(Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
        }
    }.getOrDefault("Err")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusTimerToolCard(title: String, modifier: Modifier = Modifier) {
    var presetSec by remember { mutableLongStateOf(25 * 60L) }
    var remainingSec by remember { mutableLongStateOf(25 * 60L) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running && remainingSec > 0L) {
            delay(1000L)
            remainingSec = (remainingSec - 1L).coerceAtLeast(0L)
            if (remainingSec == 0L) running = false
        }
    }

    val mins = remainingSec / 60L
    val secs = remainingSec % 60L
    val formatted = String.format(Locale.US, "%02d:%02d", mins, secs)
    val progress = if (presetSec > 0L) (remainingSec.toFloat() / presetSec.toFloat()).coerceIn(0f, 1f) else 0f

    LiquidGlassCard(modifier = modifier.testTag("tool_focus_timer_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.HourglassTop, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5 to "5m", 15 to "15m", 25 to "25m", 45 to "45m").forEach { (m, label) ->
                    LiquidGlassPill(
                        label = label,
                        selected = presetSec == m * 60L && !running,
                        onClick = {
                            running = false
                            presetSec = m * 60L
                            remainingSec = m * 60L
                        }
                    )
                }
            }
            Text(
                text = formatted,
                style = MaterialTheme.typography.displayMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.primary
            )
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().clip(CircleShape)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (remainingSec == 0L) remainingSec = presetSec
                        running = !running
                    },
                    shape = CircleShape
                ) {
                    Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (running) "Pause" else "Start")
                }
                OutlinedButton(
                    onClick = {
                        running = false
                        remainingSec = presetSec
                    },
                    shape = CircleShape
                ) {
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
        "KM_MI" -> String.format(Locale.US, "%.3f miles", num * 0.621371)
        "KG_LB" -> String.format(Locale.US, "%.3f lbs", num * 2.20462)
        else -> String.format(Locale.US, "%.2f °F", num * 9.0 / 5.0 + 32.0)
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
