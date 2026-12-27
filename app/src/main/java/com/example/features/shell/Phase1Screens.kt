package com.example.features.shell

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.data.remote.onGoogleSignInClicked
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.LiquidGlassSectionHeader
import com.example.core.designsystem.LocalLiquidGlassConfig
import com.example.core.feedback.LocalFeedbackManager
import com.example.core.navigation.MainSection
import com.example.features.launcher.HomeRoleManager
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun Phase1TopHeader(
    title: String,
    subtitle: String,
    onOpenSettings: () -> Unit
) {
    val feedback = LocalFeedbackManager.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = {
                feedback.tap()
                onOpenSettings()
            },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("open_settings_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.nav_open_settings),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
fun TransientSectionGreetingBanner(
    primaryText: String,
    secondaryText: String,
    emoji: String,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val feedback = LocalFeedbackManager.current
    val glass = LocalLiquidGlassConfig.current
    Row(
        modifier = modifier
            .widthIn(max = 540.dp)
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(24.dp)
            )
            .border(
                width = 1.dp,
                color = glass.accentColor.copy(alpha = 0.45f),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
            .testTag("transient_greeting_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = emoji,
                fontSize = 18.sp
            )
            AnimatedContent(
                targetState = primaryText to secondaryText,
                transitionSpec = {
                    (slideInVertically { -it / 3 } + fadeIn()) togetherWith
                        (slideOutVertically { it / 3 } + fadeOut())
                },
                label = "greeting_strip_text_transition",
                modifier = Modifier.weight(1f)
            ) { (headline, subline) ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subline,
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        IconButton(
            onClick = {
                feedback.tap()
                onOpenSettings()
            },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("open_settings_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.nav_open_settings),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun HomeFoundationScreen(
    uiState: OsShellUiState,
    onSelectSection: (MainSection) -> Unit,
    onSyncLayout: () -> Unit,
    onSelectClockStyle: (String) -> Unit
) {
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val timeText = remember(nowMillis) {
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis) {
        SimpleDateFormat("EEEE, dd MMM yyyy", Locale.getDefault()).format(Date(nowMillis))
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!uiState.lastContextualMessage.isNullOrBlank()) {
                item {
                    LiquidGlassCard(contentPadding = 12.dp) {
                        Text(
                            text = uiState.lastContextualMessage,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                LiquidGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Good day, ${uiState.displayName}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = if (uiState.preferences.clock.style == "LARGE") 46.sp else 38.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "$dateText • Clock: ${uiState.preferences.clock.style}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("GLASS", "NEON", "LARGE", "MINIMAL").forEach { style ->
                                LiquidGlassPill(
                                    label = style,
                                    selected = uiState.preferences.clock.style == style,
                                    onClick = { onSelectClockStyle(style) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                LiquidGlassSectionHeader(
                    title = "Phase 1 Foundation",
                    subtitle = "Room database, DataStore preferences & Firestore sync"
                )
            }

            item {
                LiquidGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Data & Persistence Layer",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${uiState.categories.size} Activity pillars seeded • ${uiState.localLayouts.size} local layouts • ${uiState.cloudLayoutsCount} cloud layouts",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (!uiState.cloudError.isNullOrBlank()) {
                            Text(
                                text = uiState.cloudError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            Text(
                                text = uiState.syncStatusMessage,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        Button(
                            onClick = onSyncLayout,
                            shape = CircleShape,
                            modifier = Modifier.testTag("sync_layout_button")
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sync Home Layout to Cloud")
                        }
                    }
                }
            }

            item {
                LiquidGlassSectionHeader(
                    title = "Personal Life OS Pillars",
                    subtitle = "Explore all 8 sections via the Contextual Liquid Bar"
                )
            }

            items(MainSection.entries.filter { it != MainSection.HOME }, key = { it.key }) { section ->
                LiquidGlassCard(
                    onClick = { onSelectSection(section) },
                    modifier = Modifier.testTag("home_pillar_${section.key}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = section.selectedIcon,
                                contentDescription = section.label,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = section.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Contextual Liquid Bar ready • Tap to open",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SectionFoundationScreen(
    section: MainSection,
    uiState: OsShellUiState
) {
    val phaseInfo = when (section) {
        MainSection.ACTIVITY -> "Phase 2 will implement stacked vertical calendars for Work, Gym, Skin Care, Skill Development, Future Planning, custom categories, date-based check-ins, and insights."
        MainSection.DIARY -> "Journal, Finance & Dream Goals — auto-saving entries, financial records, mood tracking, and goals."
        MainSection.AI_HUB -> "Phase 5 will implement the welcome card, customizable AI app cards, and Gemini AI Coach via Firebase AI Logic."
        MainSection.MUSIC -> "Phase 4 will implement Neon Cyberpunk Music Studio, folder-filtered offline library, Media3 playback, Equalizer, Mini Player, and shared SANDEEP SIR visualizers."
        MainSection.APPS -> "Phase 6 will implement Installed Apps, App Suggestions, and native Android AppWidgetHost widgets inside Apps Hub."
        MainSection.TOOLS -> "Phase 7 will implement working utilities (Calculator, QR Generator/Scanner, Unit Converter, Voice Recorder, Timer, Stopwatch) and Life Planning."
        MainSection.HOME -> ""
        MainSection.PRIVATE_SPACE -> "Android 15 Native Private Space integration."
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!uiState.lastContextualMessage.isNullOrBlank()) {
                item {
                    LiquidGlassCard(contentPadding = 12.dp) {
                        Text(
                            text = uiState.lastContextualMessage,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                LiquidGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = section.selectedIcon,
                                contentDescription = section.label,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = "${section.label} Module",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = phaseInfo,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (section == MainSection.ACTIVITY) {
                item {
                    LiquidGlassSectionHeader(
                        title = "Seeded Room Categories",
                        subtitle = "Persisted locally in Room for ${uiState.displayName}"
                    )
                }
                items(uiState.categories, key = { it.id }) { cat ->
                    LiquidGlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Type: ${cat.categoryType} • Order #${cat.sortOrder + 1}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = cat.colorHex,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FoundationSettingsScreen(
    uiState: OsShellUiState,
    viewModel: OsShellViewModel,
    onBack: () -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onOpenLiquidBarSettings: () -> Unit,
    onSignOutClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val config = LocalLiquidGlassConfig.current
    val feedback = LocalFeedbackManager.current
    val prefs = uiState.preferences

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            feedback.tap()
                            onBack()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.nav_back),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Settings & Appearance",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            item {
                LiquidGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Account & Optional Cloud Sync",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (!uiState.isSignedIn) {
                            Text(
                                text = "Using local-first mode. All activities, music settings, and layouts work without signing in. Sign in or sign up anytime to enable cloud sync.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!authError.isNullOrBlank()) {
                                Text(
                                    text = authError ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        feedback.confirm()
                                        authError = null
                                        isSigningIn = true
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onAuthSuccess = { isSigningIn = false },
                                            onAuthError = { msg ->
                                                isSigningIn = false
                                                authError = msg
                                            },
                                            onAuthCancelled = {
                                                isSigningIn = false
                                                authError = "Sign-in cancelled."
                                            }
                                        )
                                    },
                                    enabled = !isSigningIn,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_sign_in_button")
                                ) {
                                    if (isSigningIn) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        Text("Sign In")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        feedback.confirm()
                                        authError = null
                                        isSigningIn = true
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onAuthSuccess = { isSigningIn = false },
                                            onAuthError = { msg ->
                                                isSigningIn = false
                                                authError = msg
                                            },
                                            onAuthCancelled = {
                                                isSigningIn = false
                                                authError = "Sign-up cancelled."
                                            }
                                        )
                                    },
                                    enabled = !isSigningIn,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_sign_up_button")
                                ) {
                                    Text("Sign Up")
                                }
                            }
                        } else {
                            Text(
                                text = "${uiState.displayName}${uiState.email?.let { " • $it" } ?: ""}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    feedback.confirm()
                                    onSignOutClick()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ),
                                shape = CircleShape,
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Text(stringResource(R.string.sign_out))
                            }
                        }
                    }
                }
            }

            item {
                LiquidGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Appearance & Theme Studio",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Button(
                            onClick = {
                                feedback.tap()
                                onOpenAppearanceStudio()
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_appearance_studio_btn")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Full Appearance Studio (Themes, Wallpapers & Glass)")
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "MINIMAL_BLACK" to "Minimal Black",
                                "MINIMAL_WHITE" to "Minimal White",
                                "DARK" to "Dark",
                                "LIGHT" to "Light",
                                "SYSTEM" to "System"
                            ).forEach { (mode, label) ->
                                LiquidGlassPill(
                                    label = label,
                                    selected = config.themeMode == mode,
                                    onClick = {
                                        when (mode) {
                                            "MINIMAL_BLACK" -> viewModel.updateFullAppearance(
                                                com.example.core.designsystem.LiquidGlassConfig.minimalBlackPreset()
                                            )
                                            "MINIMAL_WHITE" -> viewModel.updateFullAppearance(
                                                com.example.core.designsystem.LiquidGlassConfig.minimalWhitePreset()
                                            )
                                            else -> viewModel.setThemeMode(mode)
                                        }
                                    }
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Triple("Aurora Obsidian", "#22D3EE", "#8B5CF6"),
                                Triple("Emerald Pulse", "#34D399", "#0EA5E9"),
                                Triple("Rose Quartz", "#FB7185", "#A855F7"),
                                Triple("Solar Amber", "#FBBF24", "#F97316")
                            ).forEach { (name, accent, sec) ->
                                LiquidGlassPill(
                                    label = name,
                                    selected = config.presetName == name,
                                    onClick = { viewModel.setAccentPreset(name, accent, sec) }
                                )
                            }
                        }
                        Text(
                            text = "Card Transparency: ${(config.cardTransparency * 100).toInt()}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = config.cardTransparency,
                            onValueChange = { viewModel.setCardTransparency(it) },
                            valueRange = 0.08f..0.45f
                        )
                        Text(
                            text = "Corner Radius: ${config.cornerRadiusDp.toInt()}dp",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = config.cornerRadiusDp,
                            onValueChange = { viewModel.setCornerRadius(it) },
                            valueRange = 10f..34f
                        )
                        Text(
                            text = "Glow Intensity: ${(config.glowIntensity * 100).toInt()}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = config.glowIntensity,
                            onValueChange = { viewModel.setGlowIntensity(it) },
                            valueRange = 0f..1f
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Reduce Motion", style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = config.reduceMotion,
                                onCheckedChange = {
                                    feedback.toggle()
                                    viewModel.setReduceMotion(it)
                                }
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                feedback.confirm()
                                viewModel.resetAppearanceDefaults()
                            },
                            shape = CircleShape
                        ) {
                            Text("Reset to Default")
                        }
                    }
                }
            }

            item {
                LiquidGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Adaptive Card Intelligence",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Automatically tunes card padding, spacing, and typography for your screen width. Switch between Compact and Comfortable density.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("COMPACT" to "Compact", "COMFORTABLE" to "Comfortable").forEach { (key, label) ->
                                LiquidGlassPill(
                                    label = label,
                                    selected = prefs.cardDensityMode.equals(key, ignoreCase = true),
                                    onClick = { viewModel.setCardDensityMode(key) },
                                    modifier = Modifier.testTag("settings_density_${key.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            item {
                LiquidGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "In-App Notification Banners",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Controls only this app's temporary top greeting & status banners. Android system notifications and Firebase alerts remain unaffected.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Show In-App Top Banners", style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = prefs.banners.enabled,
                                onCheckedChange = {
                                    feedback.toggle()
                                    viewModel.setBannerEnabled(it)
                                },
                                modifier = Modifier.testTag("settings_banners_enabled_switch")
                            )
                        }
                        if (prefs.banners.enabled) {
                            Text(
                                text = "Banner Duration (${String.format("%.1fs", prefs.banners.resolvedDurationMs() / 1000f)})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "SHORT" to "Short (1.5s)",
                                    "MEDIUM" to "Medium (2.6s)",
                                    "LONG" to "Long (4.5s)",
                                    "CUSTOM" to "Custom"
                                ).forEach { (key, label) ->
                                    LiquidGlassPill(
                                        label = label,
                                        selected = prefs.banners.durationMode.equals(key, ignoreCase = true),
                                        onClick = { viewModel.setBannerDurationMode(key) },
                                        modifier = Modifier.testTag("settings_banner_dur_${key.lowercase()}")
                                    )
                                }
                            }
                            if (prefs.banners.durationMode.equals("CUSTOM", ignoreCase = true)) {
                                Slider(
                                    value = prefs.banners.customDurationMs.toFloat().coerceIn(1000f, 10000f),
                                    onValueChange = { viewModel.setBannerCustomDurationMs(it.toLong()) },
                                    valueRange = 1000f..10000f
                                )
                            }
                        }
                    }
                }
            }

            item {
                LiquidGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Liquid Bar, Haptics & Click Sounds",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Button(
                            onClick = {
                                feedback.tap()
                                onOpenLiquidBarSettings()
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_liquid_bar_settings_btn")
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Liquid Bar Settings & + Add Feature")
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Auto-hide Liquid Bar on Scroll", style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = prefs.navBar.autoHideOnScroll,
                                onCheckedChange = {
                                    feedback.toggle()
                                    viewModel.setAutoHideBar(it)
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Contextual Shortcut Row", style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = prefs.navBar.contextualRowEnabled,
                                onCheckedChange = {
                                    feedback.toggle()
                                    viewModel.setContextualRowEnabled(it)
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Global Haptics", style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = prefs.feedback.hapticsEnabled,
                                onCheckedChange = {
                                    feedback.toggle()
                                    viewModel.setHapticsEnabled(it)
                                }
                            )
                        }
                        if (prefs.feedback.hapticsEnabled) {
                            Text(
                                text = "Haptic Intensity: ${(prefs.feedback.hapticIntensity * 100).toInt()}%",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = prefs.feedback.hapticIntensity,
                                onValueChange = { viewModel.setHapticIntensity(it) },
                                valueRange = 0.1f..1.0f
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Optional Click / Tick Sounds", style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = prefs.feedback.clickSoundsEnabled,
                                onCheckedChange = {
                                    feedback.toggle()
                                    viewModel.setClickSoundsEnabled(it)
                                }
                            )
                        }
                        if (prefs.feedback.clickSoundsEnabled) {
                            Text(
                                text = "Click Sound Volume: ${(prefs.feedback.clickSoundVolume * 100).toInt()}%",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = prefs.feedback.clickSoundVolume,
                                onValueChange = { viewModel.setClickSoundVolume(it) },
                                valueRange = 0.05f..1.0f
                            )
                        }
                        OutlinedButton(
                            onClick = { feedback.confirm() },
                            shape = CircleShape
                        ) {
                            Icon(Icons.Rounded.Vibration, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Test Haptics & Sound")
                        }
                    }
                }
            }

            item {
                var homeStatus by remember { mutableStateOf(HomeRoleManager.getStatus(context)) }
                val homeRoleLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) {
                    homeStatus = HomeRoleManager.getStatus(context)
                }
                LiquidGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Android Home Screen Launcher",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (homeStatus.isDefaultHome) {
                                "Active as your default Home Screen launcher (Private Space role ready)."
                            } else {
                                "Set My Activity as your default Home Screen launcher to use it as your Home app and unlock Android Private Space access."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                feedback.tap()
                                val targetIntent = if (homeStatus.isDefaultHome) {
                                    android.content.Intent(android.provider.Settings.ACTION_HOME_SETTINGS)
                                } else {
                                    HomeRoleManager.createRequestHomeRoleIntent(context)
                                }
                                runCatching { homeRoleLauncher.launch(targetIntent) }
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("set_default_home_launcher_btn")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (homeStatus.isDefaultHome) {
                                    "Default Home Launcher Active (Manage)"
                                } else {
                                    "Set as Default Home Launcher"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
