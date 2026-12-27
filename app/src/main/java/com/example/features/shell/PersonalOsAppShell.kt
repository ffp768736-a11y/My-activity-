package com.example.features.shell

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.core.data.local.db.PersonalOsDatabase
import com.example.core.data.local.prefs.UserPreferencesStore
import com.example.core.data.remote.FirestoreSyncRepository
import com.example.core.data.remote.signOut
import com.example.core.designsystem.LiquidGlassBackground
import com.example.core.designsystem.LocalAdaptiveCardConfig
import com.example.core.designsystem.rememberAdaptiveCardConfig
import com.example.core.feedback.LocalFeedbackManager
import com.example.core.navigation.AppRoute
import com.example.core.navigation.ContextualLiquidBar
import com.example.core.navigation.DockGestureAction
import com.example.core.navigation.DockPinnedShortcut
import com.example.core.navigation.MainSection
import com.example.core.navigation.dock.DockFeatureRegistry
import com.example.core.navigation.dock.DockProfileManager
import com.example.core.navigation.dock.NowPlayingDockBubble
import com.example.core.navigation.dock.rememberAlbumArtPaletteColors
import com.example.core.navigation.dock.rememberIsDockForegroundActive
import com.example.core.navigation.rememberLiquidBarScrollState
import com.example.core.widgets.PinnedShortcutUtils
import com.example.features.activity.ActivityCalendarModal
import com.example.features.activity.ActivityTrackerScreen
import com.example.features.activity.ActivityViewModel
import com.example.features.aihub.AiHubScreen
import com.example.features.aihub.AiHubViewModel
import com.example.features.appearance.AppearanceStudioScreen
import com.example.features.diary.DiaryScreen
import com.example.features.diary.DiaryViewModel
import com.example.features.diary.todayDateKey
import com.example.features.finance.FinanceViewModel
import com.example.features.home.HomeDashboardScreen
import com.example.features.launcher.AppsHubScreen
import com.example.features.launcher.AppsHubViewModel
import com.example.features.launcher.HomeRoleManager
import com.example.features.launcher.InstalledAppItem
import com.example.features.launcher.InstalledAppsRepository
import com.example.features.music.MusicStudioViewModel
import com.example.features.music.model.MusicStudioTab
import com.example.features.music.ui.FullScreenVisualizerScreen
import com.example.features.music.ui.MusicStudioScreen
import com.example.features.music.ui.QueueBottomSheet
import com.example.features.music.ui.VisualizerSettingsSheet
import com.example.features.shell.dockstudio.DockLiveEditorStudioScreen
import com.example.features.privatespace.PrivateSpaceLaunchResult
import com.example.features.privatespace.PrivateSpaceManager
import com.example.features.privatespace.PrivateSpaceScreen
import com.example.features.tools.ToolsScreen
import com.example.features.visualizer.model.VisualizerStyle
import com.example.ui.theme.MyActivityTheme
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

@Composable
fun PersonalOsAppShell(
    currentUserId: String,
    displayName: String,
    email: String?,
    isSignedIn: Boolean,
    homePressCount: Int = 0,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val feedbackManager = LocalFeedbackManager.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val viewModel: OsShellViewModel = viewModel(
        key = "${currentUserId}_$isSignedIn",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = try {
                    FirebaseFirestore.getInstance(databaseId)
                } catch (_: Exception) {
                    null
                }
                OsShellViewModel(
                    currentUserId = currentUserId,
                    displayName = displayName,
                    email = email,
                    isSignedIn = isSignedIn,
                    database = PersonalOsDatabase.getInstance(app),
                    prefsStore = UserPreferencesStore(app),
                    firestoreRepo = FirestoreSyncRepository(db)
                )
            }
        }
    )

    val musicViewModel: MusicStudioViewModel = viewModel(
        key = "music_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                MusicStudioViewModel(app)
            }
        }
    )

    val activityViewModel: ActivityViewModel = viewModel(
        key = "activity_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                ActivityViewModel(app, currentUserId)
            }
        }
    )

    val financeViewModel: FinanceViewModel = viewModel(
        key = "finance_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                FinanceViewModel(app, currentUserId)
            }
        }
    )

    val diaryViewModel: DiaryViewModel = viewModel(
        key = "diary_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                DiaryViewModel(app, currentUserId)
            }
        }
    )

    val aiHubViewModel: AiHubViewModel = viewModel(
        key = "aihub_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                AiHubViewModel(app, currentUserId)
            }
        }
    )

    val appsHubViewModel: AppsHubViewModel = viewModel(
        key = "appshub_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                AppsHubViewModel(app, currentUserId)
            }
        }
    )

    val privateSpaceManager = remember(context) { PrivateSpaceManager(context) }
    val privateSpaceState by privateSpaceManager.uiState.collectAsStateWithLifecycle()

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val musicState by musicViewModel.uiState.collectAsStateWithLifecycle()
    val activityState by activityViewModel.uiState.collectAsStateWithLifecycle()
    val barCfg = uiState.preferences.navBar

    var pendingPrivateSpaceAfterRoleGrant by remember { mutableStateOf(false) }

    val privateSpaceSenderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) {
        privateSpaceManager.refreshProfiles()
    }

    fun triggerNativePrivateSpace(allowRolePrompt: Boolean = true) {
        when (val result = privateSpaceManager.resolveNativePrivateSpaceAction(context)) {
            is PrivateSpaceLaunchResult.UnlockedPromptStarted -> {
                viewModel.recordContextualShortcut("Authenticate to unlock Android 16 Private Space")
            }
            is PrivateSpaceLaunchResult.LaunchSettingsSender -> {
                val launchedViaContract = try {
                    privateSpaceSenderLauncher.launch(
                        IntentSenderRequest.Builder(result.intentSender).build()
                    )
                    true
                } catch (_: Throwable) {
                    false
                }
                if (!launchedViaContract) {
                    val launchedFallback = privateSpaceManager.launchIntentSender(context, result.intentSender)
                    if (!launchedFallback) {
                        viewModel.recordContextualShortcut("Unable to launch Android 16 Private Space interface")
                    }
                }
            }
            is PrivateSpaceLaunchResult.RequiresHomeRole -> {
                if (allowRolePrompt) {
                    pendingPrivateSpaceAfterRoleGrant = true
                } else {
                    viewModel.recordContextualShortcut("Set My Activity as Default Home app to unlock Private Space")
                }
            }
            is PrivateSpaceLaunchResult.UnsupportedAndroidVersion -> {
                viewModel.recordContextualShortcut("Android Private Space requires Android 16")
            }
            is PrivateSpaceLaunchResult.Unavailable -> {
                viewModel.recordContextualShortcut(result.reason)
            }
        }
    }

    val homeRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val waitingForPrivateSpace = pendingPrivateSpaceAfterRoleGrant
        pendingPrivateSpaceAfterRoleGrant = false
        privateSpaceManager.refreshProfiles()
        if (waitingForPrivateSpace) {
            if (HomeRoleManager.isDefaultHomeLauncher(context)) {
                triggerNativePrivateSpace(allowRolePrompt = false)
            } else {
                viewModel.recordContextualShortcut("Set My Activity as Default Home app to unlock Private Space")
            }
        }
    }

    LaunchedEffect(pendingPrivateSpaceAfterRoleGrant) {
        if (pendingPrivateSpaceAfterRoleGrant) {
            val launched = try {
                homeRoleLauncher.launch(HomeRoleManager.createRequestHomeRoleIntent(context))
                true
            } catch (_: Throwable) {
                false
            }
            if (!launched) {
                pendingPrivateSpaceAfterRoleGrant = false
                viewModel.recordContextualShortcut("Unable to open Default Home app selector on this device")
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        musicViewModel.refreshPermissions()
        if (granted) {
            musicViewModel.updateVisualizerSettings { it.copy(useMicrophoneMode = true) }
        }
    }

    var installedApps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
    var torchEnabled by remember { mutableStateOf(false) }

    var pendingActivityFocus by remember { mutableStateOf<String?>(null) }
    var pendingOpenFinanceInDiary by remember { mutableStateOf(false) }
    var pendingFinanceAction by remember { mutableStateOf<String?>(null) }
    var pendingAiPreset by remember { mutableStateOf<String?>(null) }
    var pendingToolsFocus by remember { mutableStateOf<String?>(null) }
    var pendingAppsAction by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        installedApps = InstalledAppsRepository.loadLaunchableApps(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    privateSpaceManager.refreshProfiles()
                    musicViewModel.refreshPermissions()
                    musicViewModel.refreshExternalNowPlaying()
                    aiHubViewModel.refreshInstalledDetection()
                    scope.launch {
                        installedApps = InstalledAppsRepository.loadLaunchableApps(context)
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    musicViewModel.onAppBackgrounded()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(uiState.preferences.feedback) {
        feedbackManager.config = uiState.preferences.feedback
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRouteName = navBackStackEntry?.destination?.route.orEmpty()
    val isSettingsOpen = currentRouteName.contains("Settings") ||
        currentRouteName.contains("LiquidBarSettings") ||
        currentRouteName.contains("AppearanceStudio") ||
        currentRouteName.contains("DockLiveEditorStudio")

    val visibleSections = remember(barCfg.orderedItemIds, barCfg.hiddenSectionKeys) {
        barCfg.orderedVisibleSections()
    }
    val pagerSections = remember(visibleSections) {
        visibleSections.filter { it != MainSection.PRIVATE_SPACE }.ifEmpty { listOf(MainSection.HOME) }
    }
    var activeSection by remember {
        mutableStateOf(
            MainSection.fromKey(barCfg.lastSelectedSection).let {
                if (it == MainSection.PRIVATE_SPACE) MainSection.HOME else it
            }
        )
    }

    LaunchedEffect(pagerSections) {
        if (!pagerSections.contains(activeSection)) {
            activeSection = pagerSections.first()
        }
    }

    val pagerState = rememberPagerState(
        initialPage = pagerSections.indexOf(activeSection).coerceAtLeast(0),
        pageCount = { pagerSections.size }
    )

    LaunchedEffect(pagerState.currentPage, pagerSections) {
        val pageSec = pagerSections.getOrNull(pagerState.currentPage)
        if (pageSec != null && pageSec != activeSection) {
            activeSection = pageSec
            viewModel.selectSection(pageSec.key)
            viewModel.clearContextualMessage()
            if (pageSec == MainSection.MUSIC) {
                musicViewModel.onMusicSectionOpened()
            }
        }
    }

    var contextualExpanded by remember { mutableStateOf(true) }
    val scrollState = rememberLiquidBarScrollState(
        autoHideEnabled = barCfg.autoHideOnScroll,
        swipeSensitivity = barCfg.scrollHideSensitivity,
        autoHideShowDelayMs = barCfg.autoHideShowDelayMs,
        isContextualExpanded = contextualExpanded && barCfg.contextualRowEnabled,
        onCollapseContextualFirst = { contextualExpanded = false }
    )

    val isForegroundActive = rememberIsDockForegroundActive()
    val isMusicPlayingForBar = musicState.playback.isPlaying ||
        (musicState.visualizerSettings.useMicrophoneMode && musicState.spectrum.overallEnergy > 0.01f) ||
        (musicState.externalSession?.isPlaying == true)

    // Sync mic fallback toggle cleanly when foregrounded/stopped
    LaunchedEffect(barCfg.micFallbackEnabled, musicState.hasRecordAudioPermission, isForegroundActive) {
        if (!isForegroundActive && musicState.visualizerSettings.useMicrophoneMode) {
            musicViewModel.stopMicrophoneMode()
        } else if (barCfg.micFallbackEnabled && isForegroundActive && musicState.hasRecordAudioPermission && !musicState.playback.isPlaying) {
            if (!musicState.visualizerSettings.useMicrophoneMode) {
                musicViewModel.updateVisualizerSettings { it.copy(useMicrophoneMode = true) }
            }
        }
    }

    // Smart Auto-Switch dock profile (respects manual user override)
    LaunchedEffect(barCfg.smartAutoSwitchEnabled, isMusicPlayingForBar, uiState.preferences.appearance.isDarkEffective) {
        val nextProfileId = DockProfileManager.resolveAutoSwitchedProfileId(
            config = barCfg,
            isMusicPlaying = isMusicPlayingForBar,
            systemIsDark = uiState.preferences.appearance.isDarkEffective
        )
        if (nextProfileId != null) {
            viewModel.updateLiquidBar { cur ->
                DockProfileManager.activateProfile(cur, nextProfileId, isManualUserChoice = false)
            }
        }
    }

    val currentTrackArtUri = musicState.resolvedArtworkUri(musicState.playback.currentTrack)
    val albumPalette = rememberAlbumArtPaletteColors(
        artworkUri = currentTrackArtUri,
        externalBitmap = musicState.externalArtwork,
        enabled = barCfg.albumArtPaletteSync && isForegroundActive
    )

    val isLauncherActive = (activeSection == MainSection.HOME || activeSection == MainSection.APPS) && !isSettingsOpen

    fun navigateToSection(section: MainSection) {
        musicViewModel.recordScreenInteraction()
        if (section == MainSection.PRIVATE_SPACE) {
            triggerNativePrivateSpace()
            return
        }
        if (isSettingsOpen) {
            navController.popBackStack(AppRoute.Home, inclusive = false)
        }
        activeSection = section
        viewModel.selectSection(section.key)
        viewModel.clearContextualMessage()
        if (section == MainSection.MUSIC) {
            musicViewModel.onMusicSectionOpened()
        }
        scrollState.show()
        val idx = pagerSections.indexOf(section)
        if (idx >= 0) {
            scope.launch { pagerState.animateScrollToPage(idx) }
        }
    }

    LaunchedEffect(homePressCount) {
        if (homePressCount > 0) {
            if (musicState.isFullscreenVisualizerOpen) {
                musicViewModel.closeFullscreenVisualizer()
            }
            navigateToSection(MainSection.HOME)
        }
    }

    fun expandShade() {
        val opened = InstalledAppsRepository.expandNotificationShade(context)
        if (!opened) {
            viewModel.recordContextualShortcut("Notification Shade blocked by device policy")
        }
    }

    fun executeContextualShortcut(shortcutId: String, label: String) {
        when (shortcutId) {
            "home_settings" -> navController.navigate(AppRoute.Settings) { launchSingleTop = true }
            "home_appearance" -> navController.navigate(AppRoute.AppearanceStudio) { launchSingleTop = true }
            "action_bar_settings" -> navController.navigate(AppRoute.LiquidBarSettings) { launchSingleTop = true }
            "action_live_editor" -> navController.navigate(AppRoute.DockLiveEditorStudio) { launchSingleTop = true }
            "home_layout", "action_sync_cloud" -> viewModel.syncHomeLayoutToCloud()
            "action_open_apps_hub" -> navigateToSection(MainSection.APPS)
            "action_private_space" -> triggerNativePrivateSpace()
            "apps_pinned", "apps_recent", "apps_widgets", "apps_add" -> pendingAppsAction = shortcutId
            "action_notif_shade" -> expandShade()
            "action_flashlight" -> {
                val (newState, msg) = DockFeatureRegistry.toggleFlashlight(context, torchEnabled)
                torchEnabled = newState
                viewModel.recordContextualShortcut(msg)
            }
            "action_quick_search" -> {
                pendingAppsAction = "apps_pinned"
                navigateToSection(MainSection.APPS)
            }
            "action_fullscreen_vis", "music_fullscreen" -> musicViewModel.openFullscreenVisualizer()
            "action_open_eq", "music_eq" -> {
                musicViewModel.selectTab(MusicStudioTab.EQUALIZER)
                navigateToSection(MainSection.MUSIC)
            }
            "action_toggle_mic" -> {
                val currentlyMic = musicState.visualizerSettings.useMicrophoneMode
                if (!currentlyMic && !musicState.hasRecordAudioPermission) {
                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                } else {
                    musicViewModel.updateVisualizerSettings {
                        it.copy(useMicrophoneMode = !it.useMicrophoneMode)
                    }
                }
            }
            "music_player" -> musicViewModel.selectTab(MusicStudioTab.PLAYER)
            "music_queue" -> musicViewModel.openQueueSheet(true)
            "music_vis" -> musicViewModel.openVisualizerSettings(true)
            "music_now" -> musicViewModel.selectTab(MusicStudioTab.SOURCES)
            "act_work" -> activityViewModel.focusCategoryByType("WORK")
            "act_gym" -> activityViewModel.focusCategoryByType("GYM")
            "act_skincare" -> activityViewModel.focusCategoryByType("SKINCARE")
            "act_skill" -> activityViewModel.focusCategoryByType("SKILL")
            "act_calendar" -> {
                activityState.categories.firstOrNull()?.id?.let { catId ->
                    activityViewModel.openCalendarForCategory(catId, todayDateKey())
                }
            }
            "diary_finance" -> {
                pendingOpenFinanceInDiary = true
                navigateToSection(MainSection.DIARY)
            }
            "fin_income" -> {
                pendingFinanceAction = "ADD_INCOME"
                navigateToSection(MainSection.DIARY)
            }
            "fin_expense" -> {
                pendingFinanceAction = "ADD_EXPENSE"
                navigateToSection(MainSection.DIARY)
            }
            "fin_sync" -> {
                pendingFinanceAction = "SYNC_WORK"
                navigateToSection(MainSection.DIARY)
            }
            "diary_today" -> {
                diaryViewModel.setShowDreamGoalsSection(false)
                diaryViewModel.selectDate(todayDateKey())
            }
            "diary_mood" -> diaryViewModel.generateDailyAiThought()
            "diary_fullscreen" -> diaryViewModel.setFullScreenWriting(true)
            "diary_dreams" -> diaryViewModel.setShowDreamGoalsSection(true)
            "ai_day" -> pendingAiPreset = "UNDERSTAND_DAY"
            "ai_reflect" -> pendingAiPreset = "DIARY_ANALYSIS"
            "ai_plan" -> pendingAiPreset = "ACTIVITY_INSIGHTS"
            "ai_directory" -> {
                aiHubViewModel.setCategory(com.example.features.aihub.AiDirectoryCategories.ALL)
                aiHubViewModel.syncDirectoryCatalog()
            }
            "tools_calc" -> pendingToolsFocus = "CALC"
            "tools_qr" -> pendingToolsFocus = "QR"
            "tools_age" -> pendingToolsFocus = "AGE"
            "tools_torch" -> pendingToolsFocus = "TORCH"
            "tools_converter" -> pendingToolsFocus = "CONVERT"
            "tools_timer" -> {
                pendingToolsFocus = "TIMER"
                navigateToSection(MainSection.TOOLS)
            }
            "tools_plan" -> pendingToolsFocus = "PLAN"
            else -> viewModel.recordContextualShortcut(label)
        }
    }

    fun executeGestureAction(action: DockGestureAction, targetSection: MainSection?) {
        when (action) {
            DockGestureAction.NONE -> Unit
            DockGestureAction.OPEN_SECTION -> targetSection?.let(::navigateToSection)
            DockGestureAction.EXPAND_CONTEXTUAL -> contextualExpanded = !contextualExpanded
            DockGestureAction.OPEN_APPS_HUB -> navigateToSection(MainSection.APPS)
            DockGestureAction.OPEN_AI_HUB -> navigateToSection(MainSection.AI_HUB)
            DockGestureAction.TOGGLE_PLAY_PAUSE -> musicViewModel.toggleActivePlayPause()
            DockGestureAction.NEXT_TRACK -> musicViewModel.skipActiveNext()
            DockGestureAction.PREV_TRACK -> musicViewModel.skipActivePrevious()
            DockGestureAction.EXPAND_SHADE -> expandShade()
            DockGestureAction.TOGGLE_FLASHLIGHT -> {
                val (newState, msg) = DockFeatureRegistry.toggleFlashlight(context, torchEnabled)
                torchEnabled = newState
                viewModel.recordContextualShortcut(msg)
            }
            DockGestureAction.OPEN_LIVE_EDITOR -> {
                navController.navigate(AppRoute.DockLiveEditorStudio) { launchSingleTop = true }
            }
            DockGestureAction.OPEN_BAR_SETTINGS -> {
                navController.navigate(AppRoute.LiquidBarSettings) { launchSingleTop = true }
            }
            DockGestureAction.OPEN_SEARCH -> navigateToSection(MainSection.APPS)
            DockGestureAction.HIDE_BAR -> scrollState.hide()
        }
    }

    fun executePinnedDockShortcut(shortcut: DockPinnedShortcut) {
        when (shortcut.kind) {
            "APP" -> if (shortcut.targetPackage.isNotBlank()) {
                InstalledAppsRepository.launchApp(context, shortcut.targetPackage)
            }
            "WEBSITE" -> PinnedShortcutUtils.openUrl(context, shortcut.targetUrl)
            "AI" -> {
                if (shortcut.actionKey == "ai_day") {
                    pendingAiPreset = "UNDERSTAND_DAY"
                    navigateToSection(MainSection.AI_HUB)
                } else {
                    val launched = shortcut.targetPackage.isNotBlank() &&
                        InstalledAppsRepository.launchApp(context, shortcut.targetPackage)
                    if (!launched && shortcut.targetUrl.isNotBlank()) {
                        PinnedShortcutUtils.openUrl(context, shortcut.targetUrl)
                    }
                }
            }
            "MUSIC" -> when (shortcut.actionKey) {
                "music_toggle_play" -> executeGestureAction(DockGestureAction.TOGGLE_PLAY_PAUSE, null)
                "music_next" -> executeGestureAction(DockGestureAction.NEXT_TRACK, null)
                else -> executeContextualShortcut(shortcut.actionKey, shortcut.title)
            }
            else -> executeContextualShortcut(shortcut.actionKey, shortcut.title)
        }
    }

    // Back / Predictive Back priority: collapse contextual row first -> jump to Home tab
    val shouldHandleHomePagerBack = !isSettingsOpen &&
        !musicState.isFullscreenVisualizerOpen &&
        !musicState.isQueueSheetOpen &&
        !musicState.isVisualizerSettingsOpen &&
        ((contextualExpanded && barCfg.contextualRowEnabled && activeSection != MainSection.MUSIC) ||
            activeSection != MainSection.HOME)

    BackHandler(enabled = shouldHandleHomePagerBack) {
        if (contextualExpanded && barCfg.contextualRowEnabled && activeSection != MainSection.MUSIC) {
            contextualExpanded = false
        } else if (activeSection != MainSection.HOME) {
            navigateToSection(MainSection.HOME)
        }
    }

    val showNowPlayingBubble = !isSettingsOpen &&
        !musicState.isFullscreenVisualizerOpen &&
        barCfg.nowPlayingBubbleEnabled &&
        !(activeSection == MainSection.MUSIC && musicState.selectedTab == MusicStudioTab.PLAYER)

    val activeActivityCategoryType = remember(activeSection, activityState.selectedCategoryId, activityState.categories) {
        if (activeSection == MainSection.ACTIVITY) {
            activityState.categories.firstOrNull { it.id == activityState.selectedCategoryId }?.categoryType
        } else {
            null
        }
    }
    var greetingStrip by remember {
        mutableStateOf(
            DynamicGreetingEngine.nextGreeting(
                section = activeSection,
                hourOfDay = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
                activityCategoryType = activeActivityCategoryType
            )
        )
    }
    val bannerPrefs = uiState.preferences.banners
    var showTransientGreeting by remember { mutableStateOf(bannerPrefs.enabled) }
    LaunchedEffect(activeSection, activeActivityCategoryType, isSettingsOpen, musicState.isFullscreenVisualizerOpen, bannerPrefs.enabled, bannerPrefs.durationMode, bannerPrefs.customDurationMs) {
        if (bannerPrefs.enabled && !isSettingsOpen && !musicState.isFullscreenVisualizerOpen) {
            val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            greetingStrip = DynamicGreetingEngine.nextGreeting(
                section = activeSection,
                hourOfDay = currentHour,
                activityCategoryType = activeActivityCategoryType,
                previousPrimaryText = greetingStrip.primaryText
            )
            showTransientGreeting = true
            delay(bannerPrefs.resolvedDurationMs())
            showTransientGreeting = false
        } else {
            showTransientGreeting = false
        }
    }

    MyActivityTheme(config = uiState.preferences.appearance) {
        LiquidGlassBackground {
            androidx.compose.foundation.layout.BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(musicViewModel) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.changes.any {
                                        it.pressed ||
                                            it.changedToDownIgnoreConsumed() ||
                                            it.changedToUpIgnoreConsumed() ||
                                            it.positionChanged()
                                    }
                                ) {
                                    musicViewModel.recordScreenInteraction()
                                }
                            }
                        }
                    }
                    .nestedScroll(scrollState.nestedScrollConnection)
            ) {
                val adaptiveCardConfig = rememberAdaptiveCardConfig(
                    densityKey = uiState.preferences.cardDensityMode,
                    availableWidthDp = maxWidth.value
                )
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalAdaptiveCardConfig provides adaptiveCardConfig
                ) {
                Box(modifier = Modifier.fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = AppRoute.Home,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (!isSettingsOpen && !musicState.isFullscreenVisualizerOpen) {
                                Modifier.statusBarsPadding()
                            } else {
                                Modifier
                            }
                        )
                ) {
                    composable<AppRoute.Home> {
                        HorizontalPager(
                            state = pagerState,
                            userScrollEnabled = barCfg.wholeScreenHorizontalSwipeEnabled,
                            beyondViewportPageCount = 0,
                            modifier = Modifier.fillMaxSize()
                        ) { pageIdx ->
                            val section = pagerSections.getOrElse(pageIdx) { MainSection.HOME }
                            when (section) {
                                MainSection.HOME -> HomeDashboardScreen(
                                    uiState = uiState,
                                    onSelectSection = ::navigateToSection,
                                    onOpenFinance = {
                                        pendingOpenFinanceInDiary = true
                                        navigateToSection(MainSection.DIARY)
                                    },
                                    onOpenActivityCalendar = { categoryId ->
                                        activityViewModel.openCalendarForCategory(categoryId, todayDateKey())
                                    },
                                    onOpenAppearanceStudio = {
                                        navController.navigate(AppRoute.AppearanceStudio) { launchSingleTop = true }
                                    },
                                    onSyncLayout = { viewModel.syncHomeLayoutToCloud() },
                                    onSelectClockStyle = { viewModel.setClockStyle(it) }
                                )
                                MainSection.ACTIVITY -> ActivityTrackerScreen(
                                    viewModel = activityViewModel,
                                    quickFocusCategoryType = pendingActivityFocus,
                                    onConsumeQuickFocus = { pendingActivityFocus = null }
                                )
                                MainSection.DIARY -> DiaryScreen(
                                    viewModel = diaryViewModel,
                                    financeViewModel = financeViewModel,
                                    openFinanceRequest = pendingOpenFinanceInDiary,
                                    onConsumeOpenFinance = { pendingOpenFinanceInDiary = false },
                                    quickFinanceAction = pendingFinanceAction,
                                    onConsumeQuickFinanceAction = { pendingFinanceAction = null }
                                )
                                MainSection.AI_HUB -> AiHubScreen(
                                    viewModel = aiHubViewModel,
                                    quickTriggerPreset = pendingAiPreset,
                                    onConsumeQuickTrigger = { pendingAiPreset = null }
                                )
                                MainSection.MUSIC -> MusicStudioScreen(
                                    uiState = musicState,
                                    viewModel = musicViewModel,
                                    userId = currentUserId
                                )
                                MainSection.APPS -> AppsHubScreen(
                                    viewModel = appsHubViewModel,
                                    installedApps = installedApps,
                                    musicState = musicState,
                                    quickTriggerAction = pendingAppsAction,
                                    onConsumeQuickAction = { pendingAppsAction = null },
                                    onToggleInternalPlayPause = { musicViewModel.togglePlayPause() },
                                    onSkipInternalNext = { musicViewModel.skipNext() },
                                    onSkipInternalPrevious = { musicViewModel.skipPrevious() },
                                    onToggleExternalPlayPause = { musicViewModel.toggleExternalPlayPause() },
                                    onSkipExternalNext = { musicViewModel.skipExternalNext() },
                                    onOpenMusicStudio = {
                                        musicViewModel.selectTab(MusicStudioTab.PLAYER)
                                        navigateToSection(MainSection.MUSIC)
                                    },
                                    onExpandShade = ::expandShade,
                                    onLaunchFeedbackMessage = { msg -> viewModel.recordContextualShortcut(msg) }
                                )
                                MainSection.TOOLS -> ToolsScreen(
                                    userId = currentUserId,
                                    installedApps = installedApps,
                                    quickFocusTool = pendingToolsFocus,
                                    onConsumeQuickFocus = { pendingToolsFocus = null }
                                )
                                MainSection.PRIVATE_SPACE -> Box(modifier = Modifier.fillMaxSize())
                            }
                        }
                    }

                    composable<AppRoute.Settings> {
                        BackHandler { navController.popBackStack() }
                        FoundationSettingsScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenAppearanceStudio = {
                                navController.navigate(AppRoute.AppearanceStudio) { launchSingleTop = true }
                            },
                            onOpenLiquidBarSettings = {
                                navController.navigate(AppRoute.LiquidBarSettings) { launchSingleTop = true }
                            },
                            onSignOutClick = {
                                signOut(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = onSignedOut
                                )
                            }
                        )
                    }

                    composable<AppRoute.AppearanceStudio> {
                        AppearanceStudioScreen(
                            currentConfig = uiState.preferences.appearance,
                            onApplyAndSave = { cfg -> viewModel.updateFullAppearance(cfg) },
                            onResetDefault = { viewModel.resetAppearanceDefaults() },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<AppRoute.LiquidBarSettings> {
                        LiquidBarSettingsScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            installedApps = installedApps,
                            onOpenLiveStudio = {
                                navController.navigate(AppRoute.DockLiveEditorStudio) { launchSingleTop = true }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<AppRoute.DockLiveEditorStudio> {
                        DockLiveEditorStudioScreen(
                            initialConfig = barCfg,
                            installedApps = installedApps,
                            liveSpectrum = musicState.spectrum,
                            isMusicPlaying = isMusicPlayingForBar,
                            onSaveConfig = { savedCfg -> viewModel.updateLiquidBar { savedCfg } },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<AppRoute.PrivateSpace> {
                        BackHandler { navController.popBackStack() }
                        PrivateSpaceScreen(
                            manager = privateSpaceManager,
                            uiState = privateSpaceState
                        )
                    }
                }

                // Slim top-edge Launcher gesture strip
                if (!isSettingsOpen && !musicState.isFullscreenVisualizerOpen && isLauncherActive) {
                    val headerThreshold = (48f / barCfg.swipeSensitivity.coerceIn(0.5f, 2f)).coerceIn(22f, 90f)
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .height(22.dp)
                            .pointerInput(headerThreshold) {
                                var dragAccum = 0f
                                var triggered = false
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        dragAccum = 0f
                                        triggered = false
                                    },
                                    onVerticalDrag = { _, dragAmount ->
                                        if (triggered) return@detectVerticalDragGestures
                                        dragAccum += dragAmount
                                        if (dragAccum >= headerThreshold) {
                                            triggered = true
                                            feedbackManager.tap()
                                            expandShade()
                                        } else if (dragAccum <= -headerThreshold) {
                                            triggered = true
                                            feedbackManager.selection()
                                            navigateToSection(MainSection.APPS)
                                        }
                                    }
                                )
                            }
                    )
                }

                // Temporary floating animated greeting overlay shown briefly on section switch
                AnimatedVisibility(
                    visible = showTransientGreeting && !isSettingsOpen && !musicState.isFullscreenVisualizerOpen,
                    enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    TransientSectionGreetingBanner(
                        primaryText = greetingStrip.primaryText,
                        secondaryText = greetingStrip.secondaryText,
                        emoji = greetingStrip.emoji,
                        onOpenSettings = {
                            navController.navigate(AppRoute.Settings) { launchSingleTop = true }
                        }
                    )
                }

                if (!isSettingsOpen && !musicState.isFullscreenVisualizerOpen) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val resolvedNow = musicState.resolvedNowPlaying
                        NowPlayingDockBubble(
                            visible = showNowPlayingBubble,
                            internalPlayback = musicState.playback,
                            internalArtworkUri = currentTrackArtUri,
                            externalSession = musicState.externalSession,
                            externalArtwork = musicState.externalArtwork,
                            accentColor = albumPalette.primary ?: barCfg.primaryColor(),
                            isDarkGlass = uiState.preferences.appearance.isDarkEffective,
                            onOpenMusicStudio = {
                                musicViewModel.onMusicSectionOpened()
                                musicViewModel.selectTab(MusicStudioTab.PLAYER)
                                navigateToSection(MainSection.MUSIC)
                            },
                            onTogglePlayPause = { isExt ->
                                if (isExt) musicViewModel.toggleExternalPlayPause()
                                else musicViewModel.togglePlayPause()
                            },
                            onPrev = { isExt ->
                                if (isExt) musicViewModel.skipExternalPrevious()
                                else musicViewModel.skipPrevious()
                            },
                            onNext = { isExt ->
                                if (isExt) musicViewModel.skipExternalNext()
                                else musicViewModel.skipNext()
                            },
                            onSeek = { isExt, posMs ->
                                if (isExt) musicViewModel.seekExternalTo(posMs)
                                else musicViewModel.seekTo(posMs)
                            },
                            modifier = Modifier.padding(horizontal = 12.dp),
                            preferInternalSource = musicState.preferInternalSource
                        )

                        ContextualLiquidBar(
                            activeSection = activeSection,
                            barConfig = barCfg,
                            isMusicPlayerTab = musicState.selectedTab == MusicStudioTab.PLAYER,
                            isLauncherActive = isLauncherActive,
                            onExpandNotificationShade = ::expandShade,
                            isMusicPlayingForBar = isMusicPlayingForBar,
                            spectrum = musicState.spectrum,
                            scrollState = scrollState,
                            pagerOffsetFraction = pagerState.currentPageOffsetFraction,
                            contextualExpanded = contextualExpanded,
                            onSetContextualExpanded = { contextualExpanded = it },
                            onSelectSection = ::navigateToSection,
                            onContextualAction = { shortcut ->
                                executeContextualShortcut(shortcut.id, shortcut.label)
                            },
                            onExecuteGestureAction = ::executeGestureAction,
                            onExecutePinnedShortcut = ::executePinnedDockShortcut,
                            albumPrimaryOverride = albumPalette.primary,
                            albumSecondaryOverride = albumPalette.secondary,
                            isForegroundActive = isForegroundActive,
                            musicSeekProgress = resolvedNow.progressFraction,
                            musicDurationMs = resolvedNow.durationMs,
                            canSeekMusic = resolvedNow.supportsSeek,
                            onSeekMusicFraction = { frac -> musicViewModel.seekActiveByFraction(frac) }
                        )
                    }
                }

                AnimatedVisibility(
                    visible = musicState.isFullscreenVisualizerOpen,
                    enter = fadeIn() + scaleIn(initialScale = 0.96f),
                    exit = fadeOut() + scaleOut(targetScale = 0.96f)
                ) {
                    FullScreenVisualizerScreen(
                        playback = musicState.playback,
                        spectrum = musicState.spectrum,
                        settings = musicState.visualizerSettings,
                        activeStyles = musicState.activeVisualizerStyles,
                        onClose = { musicViewModel.closeFullscreenVisualizer() },
                        onTogglePlayPause = { musicViewModel.toggleActivePlayPause() },
                        onNext = { musicViewModel.skipActiveNext() },
                        onPrevious = { musicViewModel.skipActivePrevious() },
                        onSeek = { musicViewModel.seekActiveTo(it) },
                        onCycleStyle = {
                            val styles = VisualizerStyle.entries
                            val next = styles[(musicState.visualizerSettings.style.ordinal + 1) % styles.size]
                            musicViewModel.updateVisualizerSettings { it.copy(style = next) }
                        },
                        onOpenSettings = { musicViewModel.openVisualizerSettings(true) },
                        onOpenQueue = { musicViewModel.openQueueSheet(true) },
                        onOpenEqualizer = {
                            musicViewModel.closeFullscreenVisualizer()
                            musicViewModel.selectTab(MusicStudioTab.EQUALIZER)
                            navigateToSection(MainSection.MUSIC)
                        },
                        onStopMic = { musicViewModel.stopMicrophoneMode() },
                        artworkUriOverride = currentTrackArtUri,
                        resolved = musicState.resolvedNowPlaying,
                        layout = musicState.persistedState.studioLayout,
                        onUpdateLayout = musicViewModel::updateStudioLayout
                    )
                }

                if (musicState.isQueueSheetOpen) {
                    val resolvedNow = musicState.resolvedNowPlaying
                    QueueBottomSheet(
                        queue = musicState.playback.queue,
                        currentIndex = musicState.playback.currentIndex,
                        onSelectTrack = { track -> musicViewModel.playTrack(track) },
                        onDismiss = { musicViewModel.openQueueSheet(false) },
                        isExternal = resolvedNow.isExternal,
                        externalSourceLabel = resolvedNow.sourceLabel,
                        externalQueueTitle = resolvedNow.externalQueueTitle,
                        externalQueue = resolvedNow.externalQueue,
                        externalActiveQueueItemId = resolvedNow.externalActiveQueueItemId,
                        externalCurrentTitle = resolvedNow.title,
                        onSelectExternalQueueItem = musicViewModel::skipToExternalQueueItem
                    )
                }

                if (musicState.isVisualizerSettingsOpen) {
                    VisualizerSettingsSheet(
                        settings = musicState.visualizerSettings,
                        activeStyles = musicState.activeVisualizerStyles,
                        spectrum = musicState.spectrum,
                        hasMicPermission = musicState.hasRecordAudioPermission,
                        onPermissionResult = { musicViewModel.refreshPermissions() },
                        onUpdateSettings = { musicViewModel.updateVisualizerSettings(it) },
                        onSetPlaybackMode = { musicViewModel.setVisualizerPlaybackMode(it) },
                        onTriggerShuffleNow = { musicViewModel.triggerShuffleNow() },
                        onUpdateEffectLayer = { st, tr -> musicViewModel.updateEffectLayer(st, tr) },
                        onResetEffectLayer = { st -> musicViewModel.resetEffectLayer(st) },
                        onResetDefaults = { musicViewModel.resetVisualizerSettings() },
                        onDismiss = { musicViewModel.openVisualizerSettings(false) }
                    )
                }

                val openCalCat = activityState.openCalendarCategoryId?.let { targetId ->
                    activityState.categories.firstOrNull { it.id == targetId }
                }
                if (openCalCat != null) {
                    ActivityCalendarModal(
                        category = openCalCat,
                        allCategories = activityState.categories,
                        allCheckIns = activityState.allCheckIns,
                        initialDateKey = activityState.selectedDateKey,
                        customFieldNames = activityState.customFieldsSchemas[openCalCat.id].orEmpty(),
                        onSwitchCategory = { catId -> activityViewModel.openCalendarForCategory(catId) },
                        onSelectDate = { dKey -> activityViewModel.selectDate(dKey) },
                        onSaveCheckIn = { cat, dKey, status, hours, earnings, notes, payload ->
                            activityViewModel.saveCheckIn(
                                category = cat,
                                dateKey = dKey,
                                status = status,
                                hours = hours,
                                earnings = earnings,
                                notes = notes,
                                metricsPayload = payload
                            )
                        },
                        onDeleteCheckIn = { cat, dKey ->
                            activityViewModel.deleteCheckIn(cat, dKey)
                        },
                        onUpdateCustomFieldNames = { activityId, fields ->
                            activityViewModel.updateCustomFieldsSchema(activityId, fields)
                        },
                        onDismiss = { activityViewModel.closeCalendar() }
                    )
                }
            }
        }
            }
        }
    }
}
