package com.example

import android.app.Application
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.data.local.db.FinanceTransactionEntity
import com.example.core.data.local.db.PersonalOsDatabase
import com.example.core.data.local.db.PlacedWidgetEntity
import com.example.core.feedback.FeedbackManager
import com.example.core.feedback.LocalFeedbackManager
import com.example.core.navigation.ContextualLiquidBar
import com.example.core.navigation.LiquidBarConfig
import com.example.core.navigation.MainSection
import com.example.core.navigation.rememberLiquidBarScrollState
import com.example.core.widgets.LocalWidgetHostManager
import com.example.core.widgets.UniversalSectionWidgetController
import com.example.features.diary.todayDateKey
import com.example.features.finance.FinanceScreen
import com.example.features.finance.FinanceViewModel
import com.example.features.launcher.AppsHubScreen
import com.example.features.launcher.AppsHubViewModel
import com.example.features.launcher.InstalledAppItem
import com.example.features.music.MusicStudioUiState
import com.example.features.music.data.PersistedMusicState
import com.example.features.music.model.ExternalMediaSessionInfo
import com.example.features.music.model.MusicModuleLayoutSpec
import com.example.features.music.model.MusicTrack
import com.example.features.music.model.PlaybackUiState
import com.example.features.music.ui.MusicPlayerTab
import com.example.features.shell.dockstudio.DockLayoutEditorPanel
import com.example.features.visualizer.model.AudioSpectrumFrame
import com.example.ui.theme.MyActivityTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class CompactOsUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun testWidgetController(): UniversalSectionWidgetController =
        UniversalSectionWidgetController(
            sectionId = "music",
            sectionLabel = "Music",
            placedWidgets = emptyList(),
            cardItems = emptyList(),
            isEditMode = false,
            showPicker = false,
            showHiddenDialog = false,
            selectedPlacementZone = "BOTTOM",
            onSelectPlacementZone = {},
            onSetEditMode = {},
            onCancelEditMode = {},
            onOpenPicker = {},
            onOpenPickerForZone = {},
            onDismissPicker = {},
            onOpenHiddenDialog = {},
            onDismissHiddenDialog = {},
            onAddBuiltinWidget = {},
            onAddWidgetProvider = {},
            onAddAppShortcut = {},
            onMoveWidget = { _, _ -> },
            onToggleWidgetWidth = {},
            onCycleWidgetHeight = {},
            onResizeWidgetHeightDp = { _, _ -> },
            onToggleWidgetPin = {},
            onCycleWidgetPlacement = {},
            onRenameWidget = { _, _ -> },
            onUpdateWidget = {},
            onRemoveWidget = {},
            onConfigureWidget = {},
            onMoveCard = { _, _ -> },
            onToggleCardWidth = {},
            onCycleCardHeight = {},
            onResizeCardHeightDp = { _, _ -> },
            onHideCard = {},
            onRemoveCard = {},
            onRestoreCard = {},
            onRenameCard = { _, _ -> },
            onUpdateCardItem = {},
            onResetCardLayout = {}
        )

    @Test
    fun roomDatabaseV6_seedsAiCatalogAndBuiltinWidgets() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, PersonalOsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            db.ensureSeededForUser("u_test")
            val services = db.aiServiceDao().getAllSnapshot("u_test")
            assertTrue(services.any { it.catalogId == "veo_3_1" })
            assertTrue(services.any { it.catalogId == "nvidia_nemotron" })

            val widget = PlacedWidgetEntity(
                id = "w_fin_1",
                userId = "u_test",
                sectionId = "home",
                appWidgetId = -1,
                providerPackage = "BUILTIN_FINANCE",
                providerClass = "com.example.core.widgets.BuiltinWidget",
                label = "Finance Balance",
                isShortcutOnly = false,
                widthSpan = 2,
                heightDp = 152,
                sortOrder = 0,
                isPinned = true,
                placementZone = "BOTTOM",
                widgetKind = "BUILTIN_FINANCE",
                styleConfigJson = """{"transparencyOverride":0.75}"""
            )
            db.placedWidgetDao().upsert(widget)
            val saved = db.placedWidgetDao().getForSectionSnapshot("u_test", "home")
            assertEquals(1, saved.size)
            assertEquals("BUILTIN_FINANCE", saved.first().widgetKind)
            assertTrue(saved.first().styleConfigJson.contains("0.75"))
        } finally {
            db.close()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h780dp")
    fun contextualLiquidBar_narrow360dp_togglesSeekBorderWithPlayback() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val feedback = FeedbackManager(context)

        composeRule.setContent {
            var isSeekingEnabled by remember { mutableStateOf(true) }
            MyActivityTheme {
                CompositionLocalProvider(
                    LocalFeedbackManager provides feedback,
                    LocalWidgetHostManager provides null
                ) {
                    val scrollState = rememberLiquidBarScrollState(
                        autoHideEnabled = false,
                        swipeSensitivity = 1.0f
                    )
                    ContextualLiquidBar(
                        activeSection = MainSection.HOME,
                        barConfig = LiquidBarConfig(),
                        isMusicPlayerTab = false,
                        isLauncherActive = false,
                        onExpandNotificationShade = {},
                        isMusicPlayingForBar = isSeekingEnabled,
                        spectrum = AudioSpectrumFrame(),
                        scrollState = scrollState,
                        onSelectSection = { isSeekingEnabled = !isSeekingEnabled },
                        onContextualAction = {},
                        musicSeekProgress = if (isSeekingEnabled) 0.45f else null,
                        musicDurationMs = if (isSeekingEnabled) 180_000L else 0L,
                        canSeekMusic = isSeekingEnabled,
                        onSeekMusicFraction = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("liquid_border_seek_strip").assertIsDisplayed()

        // Tapping Home item invokes onSelectSection, which turns off active playback in test state
        composeRule.onNodeWithTag("nav_tab_home").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("liquid_border_seek_strip").assertCountEquals(0)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h780dp")
    fun musicPlayerTab_narrow360dp_rendersModularCardsAndEditRestoreFlow() {
        verifyMusicPlayerModularUi()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w640dp-h960dp")
    fun musicPlayerTab_tablet640dp_rendersModularCardsCleanly() {
        verifyMusicPlayerModularUi()
    }

    private fun verifyMusicPlayerModularUi() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val feedback = FeedbackManager(context)
        val track = MusicTrack(
            id = "t1",
            uriString = "content://media/external/audio/media/10",
            title = "Neon Horizon",
            artist = "Sandeep Mix",
            album = "Night Session",
            durationMs = 210_000L
        )
        val extSession = ExternalMediaSessionInfo(
            packageName = "com.google.android.apps.youtube.music",
            appLabel = "YouTube Music",
            title = "External Track Live",
            artist = "YT Artist",
            album = "YT Album",
            isPlaying = true,
            positionMs = 50_000L,
            durationMs = 190_000L,
            hasArtwork = false,
            supportsSeek = true
        )

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            var uiState by remember {
                mutableStateOf(
                    MusicStudioUiState(
                        tracks = listOf(track),
                        persistedState = PersistedMusicState(),
                        playback = PlaybackUiState(
                            currentTrack = track,
                            queue = listOf(track),
                            currentIndex = 0,
                            isPlaying = false,
                            positionMs = 15_000L,
                            durationMs = 210_000L
                        ),
                        externalSession = extSession
                    )
                )
            }
            val controller = remember { testWidgetController() }

            MyActivityTheme {
                CompositionLocalProvider(
                    LocalFeedbackManager provides feedback,
                    LocalWidgetHostManager provides null
                ) {
                    MusicPlayerTab(
                        uiState = uiState,
                        widgetController = controller,
                        onLaunchWidgetPackage = {},
                        onTogglePlayPause = {},
                        onNext = {},
                        onPrevious = {},
                        onSeek = {},
                        onToggleSourcePreference = {
                            uiState = uiState.copy(preferInternalSource = !uiState.preferInternalSource)
                        },
                        onToggleShuffle = {},
                        onCycleRepeat = {},
                        onToggleFavorite = {},
                        onSelectQueueTrack = {},
                        onSetEqualizerEnabled = {},
                        onApplyHardwarePreset = {},
                        onPickCustomArtwork = { _, _ -> },
                        onClearCustomArtwork = {},
                        onStartSleepTimer = {},
                        onSetBassBoost = {},
                        onOpenQueue = {},
                        onOpenEqualizer = {},
                        onOpenLibrary = {},
                        onOpenSources = {},
                        onOpenFullscreen = {},
                        onOpenVisualizerSettings = {},
                        onUpdateVisualizer = {},
                        onUpdateLayout = { transform ->
                            val nextLayout = transform(uiState.persistedState.studioLayout)
                            uiState = uiState.copy(
                                persistedState = uiState.persistedState.copy(studioLayout = nextLayout)
                            )
                        },
                        onResetLayout = {
                            uiState = uiState.copy(
                                persistedState = uiState.persistedState.copy(
                                    studioLayout = uiState.persistedState.studioLayout.copy(
                                        hiddenSections = listOf(
                                            "ARTWORK_INFO",
                                            "SEEK_BAR",
                                            "VISUALIZER_STAGE",
                                            "QUEUE_WIDGET",
                                            "EQUALIZER_WIDGET",
                                            "SLEEP_TIMER_WIDGET"
                                        ),
                                        moduleSpecs = mapOf(
                                            "ARTWORK_INFO" to MusicModuleLayoutSpec("ARTWORK_INFO", visible = false),
                                            "SEEK_BAR" to MusicModuleLayoutSpec("SEEK_BAR", visible = false),
                                            "VISUALIZER_STAGE" to MusicModuleLayoutSpec("VISUALIZER_STAGE", visible = false),
                                            "QUEUE_WIDGET" to MusicModuleLayoutSpec("QUEUE_WIDGET", visible = false),
                                            "EQUALIZER_WIDGET" to MusicModuleLayoutSpec("EQUALIZER_WIDGET", visible = false),
                                            "SLEEP_TIMER_WIDGET" to MusicModuleLayoutSpec("SLEEP_TIMER_WIDGET", visible = false)
                                        )
                                    )
                                )
                            )
                        }
                    )
                }
            }
        }

        repeat(4) { composeRule.mainClock.advanceTimeByFrame() }
        // External-first active playback label
        composeRule.onAllNodesWithText("External • YouTube Music").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("music_active_source_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("music_module_card_ARTWORK_INFO").assertIsDisplayed()
        composeRule.onNodeWithTag("music_module_card_PLAYBACK_CONTROLS").assertIsDisplayed()
        composeRule.onNodeWithTag("music_module_card_SEEK_BAR").assertIsDisplayed()

        // Toggle Edit Modules on -> Reset appears -> Reset hides lower modules -> Restore chip appears & restores
        composeRule.onNodeWithTag("music_layout_edit_toggle").performClick()
        repeat(4) { composeRule.mainClock.advanceTimeByFrame() }
        composeRule.onNodeWithTag("music_header_reset_layout").performClick()
        repeat(4) { composeRule.mainClock.advanceTimeByFrame() }

        composeRule.onAllNodes(hasScrollAction()).onFirst().performTouchInput { swipeUp() }
        repeat(4) { composeRule.mainClock.advanceTimeByFrame() }
        composeRule.onNodeWithTag("music_restore_module_ARTWORK_INFO").assertIsDisplayed()
        composeRule.onNodeWithTag("music_restore_module_ARTWORK_INFO").performClick()
        repeat(4) { composeRule.mainClock.advanceTimeByFrame() }
        composeRule.onAllNodesWithTag("music_restore_module_ARTWORK_INFO").assertCountEquals(0)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h780dp")
    fun dockLayoutEditorPanel_narrow360dp_rendersRowsWithoutCrash() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val feedback = FeedbackManager(context)

        composeRule.setContent {
            var config by remember { mutableStateOf(LiquidBarConfig()) }
            MyActivityTheme {
                CompositionLocalProvider(
                    LocalFeedbackManager provides feedback,
                    LocalWidgetHostManager provides null
                ) {
                    DockLayoutEditorPanel(
                        config = config,
                        installedApps = listOf(
                            InstalledAppItem("com.google.android.apps.youtube.music", "YouTube Music", null)
                        ),
                        onUpdateConfig = { transform -> config = transform(config) }
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dock_editor_add_feature_btn").assertIsDisplayed()
        composeRule.onNodeWithText("Home").assertIsDisplayed()
    }

    @Test
    fun financeScreen_expandableTransactionRowRevealsEditAndDelete() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = PersonalOsDatabase.getInstance(app)
        val userId = "robo_finance_user"
        runBlocking {
            db.ensureSeededForUser(userId)
            db.financeTransactionDao().upsert(
                FinanceTransactionEntity(
                    id = "tx_robo_1",
                    userId = userId,
                    type = "INCOME",
                    amount = 4500.0,
                    category = "Work",
                    title = "Client Sprint Milestone",
                    dateKey = todayDateKey(),
                    paymentMethod = "Bank",
                    notes = "Paid on delivery"
                )
            )
        }
        val vm = FinanceViewModel(app, userId)
        val feedback = FeedbackManager(app)

        composeRule.setContent {
            MyActivityTheme {
                CompositionLocalProvider(
                    LocalFeedbackManager provides feedback,
                    LocalWidgetHostManager provides null
                ) {
                    FinanceScreen(viewModel = vm)
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag("finance_tx_row_tx_robo_1"))
        composeRule.onNodeWithTag("finance_tx_row_tx_robo_1").assertIsDisplayed()

        // Edit & Delete are hidden until row is expanded
        composeRule.onAllNodesWithTag("finance_tx_edit_tx_robo_1").assertCountEquals(0)
        composeRule.onNodeWithTag("finance_tx_row_tx_robo_1").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag("finance_tx_delete_tx_robo_1"))
        composeRule.onNodeWithTag("finance_tx_edit_tx_robo_1").assertIsDisplayed()
        composeRule.onNodeWithTag("finance_tx_delete_tx_robo_1").assertIsDisplayed()
    }

    @Test
    fun appsHubScreen_singleSearchFiltersInstalledAppsCleanly() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = AppsHubViewModel(app, "robo_apps_user")
        val feedback = FeedbackManager(app)
        val sampleApps = listOf(
            InstalledAppItem("com.spotify.music", "Spotify", null),
            InstalledAppItem("com.google.android.apps.youtube.music", "YouTube Music", null),
            InstalledAppItem("com.android.calculator2", "Calculator", null)
        )

        composeRule.setContent {
            MyActivityTheme {
                CompositionLocalProvider(
                    LocalFeedbackManager provides feedback,
                    LocalWidgetHostManager provides null
                ) {
                    AppsHubScreen(
                        viewModel = vm,
                        installedApps = sampleApps,
                        musicState = MusicStudioUiState(),
                        onToggleInternalPlayPause = {},
                        onSkipInternalNext = {},
                        onSkipInternalPrevious = {},
                        onToggleExternalPlayPause = {},
                        onSkipExternalNext = {},
                        onOpenMusicStudio = {},
                        onExpandShade = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("apps_universal_add_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("apps_toggle_mini_player").assertIsDisplayed()

        // Single consolidated search bar filters the installed apps grid
        composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag("apps_hub_search"))
        composeRule.onNodeWithTag("apps_hub_search").assertIsDisplayed()
        composeRule.onNodeWithTag("apps_hub_search").performTextInput("Calculator")
        composeRule.waitForIdle()

        composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag("apps_hub_app_com.android.calculator2"))
        composeRule.onNodeWithTag("apps_hub_app_com.android.calculator2").assertIsDisplayed()
        composeRule.onAllNodesWithText("Spotify").assertCountEquals(0)
    }
}
