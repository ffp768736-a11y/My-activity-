package com.example

import androidx.compose.ui.graphics.Color
import com.example.core.designsystem.LiquidGlassConfig
import com.example.core.designsystem.parseHexColor
import com.example.core.navigation.LiquidBarConfig
import com.example.core.navigation.LiquidBarCustomFeature
import com.example.core.navigation.LiquidBarFeatureType
import com.example.core.navigation.LiquidBarPosition
import com.example.core.navigation.LiquidGlassBarStyle
import com.example.core.navigation.MainSection
import com.example.core.navigation.computeScrollVisibilityTransition
import com.example.core.navigation.contextualShortcutsFor
import com.example.features.launcher.InstalledAppItem
import com.example.features.launcher.filterAppsAndSections
import com.example.features.visualizer.audio.FftProcessor
import com.example.features.visualizer.model.AudioSourceStatus
import com.example.features.visualizer.model.VisualizerColorPalette
import com.example.features.visualizer.model.VisualizerSettings
import com.example.features.visualizer.model.VisualizerStyle
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

class ExampleUnitTest {

    @Test
    fun mainSections_containAllEightRequiredPillars() {
        val labels = MainSection.entries.map { it.label }
        assertEquals(
            listOf("Home", "Activity", "Diary", "AI Hub", "Music", "Apps", "Tools", "Private Space"),
            labels
        )
    }

    @Test
    fun mainSection_fromKey_fallsBackToHome() {
        assertEquals(MainSection.DIARY, MainSection.fromKey("finance"))
        assertEquals(MainSection.HOME, MainSection.fromKey("unknown_key"))
    }

    @Test
    fun contextualShortcuts_keepMusicPlayerSingleRowAndScopeOtherSections() {
        val diaryShortcuts = contextualShortcutsFor(MainSection.DIARY).map { it.label }
        val musicPlayerShortcuts = contextualShortcutsFor(MainSection.MUSIC, isMusicPlayerTab = true)
        val musicLibraryShortcuts = contextualShortcutsFor(MainSection.MUSIC, isMusicPlayerTab = false).map { it.label }

        assertTrue(diaryShortcuts.contains("Finance"))
        assertFalse(diaryShortcuts.contains("Equalizer"))
        assertFalse(diaryShortcuts.contains("Queue"))
        assertTrue(musicPlayerShortcuts.isEmpty())
        assertTrue(musicLibraryShortcuts.containsAll(listOf("Player", "Visualizer", "Full Screen")))
    }

    @Test
    fun scrollVisibilityTransition_hidesOnScrollUpRevealsOnScrollDownAndPreventsFlicker() {
        // Micro-jitter inside dead-band is ignored
        val noise = computeScrollVisibilityTransition(
            dy = -2f,
            currentlyVisible = true,
            accumulatedDelta = 0f,
            swipeSensitivity = 1.0f,
            elapsedSinceLastFlipMs = 500L
        )
        assertTrue(noise.nextVisible)
        assertFalse(noise.transitioned)

        // Cooldown prevents rapid flicker right after transition
        val duringCooldown = computeScrollVisibilityTransition(
            dy = -80f,
            currentlyVisible = true,
            accumulatedDelta = 0f,
            swipeSensitivity = 1.0f,
            elapsedSinceLastFlipMs = 15L
        )
        assertTrue(duringCooldown.nextVisible)
        assertFalse(duringCooldown.transitioned)

        // Scrolling up beyond threshold hides Liquid Bar
        val hideStep = computeScrollVisibilityTransition(
            dy = -65f,
            currentlyVisible = true,
            accumulatedDelta = 0f,
            swipeSensitivity = 1.0f,
            elapsedSinceLastFlipMs = 400L
        )
        assertFalse(hideStep.nextVisible)
        assertTrue(hideStep.transitioned)

        // Scrolling down beyond threshold reveals Liquid Bar
        val showStep = computeScrollVisibilityTransition(
            dy = 45f,
            currentlyVisible = false,
            accumulatedDelta = 0f,
            swipeSensitivity = 1.0f,
            elapsedSinceLastFlipMs = 400L
        )
        assertTrue(showStep.nextVisible)
        assertTrue(showStep.transitioned)
    }

    @Test
    fun liquidBarConfig_serializationAndCustomFeaturesRoundTrip() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val custom = LiquidBarConfig(
            barScale = 1.1f,
            position = LiquidBarPosition.BOTTOM_COMPACT,
            glassStyle = LiquidGlassBarStyle.AURORA_PRISM,
            blurIntensity = 0.85f,
            swipeSensitivity = 1.3f,
            customFeatures = LiquidBarConfig.DEFAULT_FEATURES + LiquidBarCustomFeature(
                id = "effect_neon_rim",
                title = "Neon Rim Glow",
                subtitle = "Aura",
                actionKey = "effect_neon_rim",
                featureType = LiquidBarFeatureType.VISUAL_EFFECT
            )
        )
        val encoded = json.encodeToString(LiquidBarConfig.serializer(), custom)
        val decoded = json.decodeFromString(LiquidBarConfig.serializer(), encoded)
        assertEquals(custom, decoded)
        assertTrue(decoded.hasVisualEffect("effect_neon_rim"))
    }

    @Test
    fun launcherFilter_matchesAppsAndOsSections() {
        val apps = listOf(
            InstalledAppItem("com.android.calculator2", "Calculator", null),
            InstalledAppItem("com.android.chrome", "Chrome", null)
        )
        val (sections, matchedApps) = filterAppsAndSections(apps, "calc")
        assertEquals(1, matchedApps.size)
        assertEquals("Calculator", matchedApps.first().label)
        assertTrue(sections.isEmpty())

        val (musicSections, _) = filterAppsAndSections(apps, "music")
        assertTrue(musicSections.contains(MainSection.MUSIC))
    }

    @Test
    fun parseHexColor_parsesValidHexAndFallsBackSafely() {
        val parsed = parseHexColor("#22D3EE", Color.Red)
        assertEquals(Color(0xFF22D3EE), parsed)
        val fallback = parseHexColor("invalid", Color.Red)
        assertEquals(Color.Red, fallback)
    }

    @Test
    fun liquidGlassConfig_resolvesAccentAndSecondaryColors() {
        val config = LiquidGlassConfig(accentHex = "#34D399", secondaryHex = "#8B5CF6")
        assertEquals(Color(0xFF34D399), config.accentColor)
        assertEquals(Color(0xFF8B5CF6), config.secondaryColor)
    }

    @Test
    fun fftProcessor_detectsExactPeakBinForSyntheticSineWave() {
        val sampleRate = 44100
        val n = 1024
        val targetFreqHz = 1000.0
        val pcm = ShortArray(n) { i ->
            (sin(2.0 * PI * targetFreqHz * i / sampleRate) * 24000.0).roundToInt().toShort()
        }
        val spectrum = FftProcessor.computeMagnitudeSpectrum(pcm)
        val peakIndex = spectrum.indices.maxByOrNull { spectrum[it] } ?: -1
        val expectedBin = ((targetFreqHz * n) / sampleRate).roundToInt()
        assertTrue("Expected peak bin near $expectedBin but got $peakIndex", kotlin.math.abs(peakIndex - expectedBin) <= 1)
        assertTrue(spectrum[peakIndex] > 0.3f)
    }

    @Test
    fun fftProcessor_silenceProducesZeroEnergyAndNoFakeBeats() {
        val silentFft = ByteArray(1024) { 0 }
        val settings = VisualizerSettings(barCount = 48)
        val (frame, _) = FftProcessor.fromAndroidVisualizerFft(
            fftBytes = silentFft,
            waveformBytes = null,
            settings = settings,
            previousBands = FloatArray(48),
            rollingBassAvg = 0.05f,
            sourceStatus = AudioSourceStatus.ACTIVE_PLAYBACK_FFT,
            statusDetail = "Silent frame"
        )
        assertEquals(48, frame.bands.size)
        assertEquals(0f, frame.overallEnergy, 0.0001f)
        assertEquals(0f, frame.beatPulse, 0.0001f)
    }

    @Test
    fun fftProcessor_bassSpikeTriggersRealBeatOnset() {
        val sampleRate = 44100
        val n = 1024
        val bassPcm = ShortArray(n) { i ->
            (sin(2.0 * PI * 90.0 * i / sampleRate) * 30000.0).roundToInt().toShort()
        }
        val settings = VisualizerSettings(barCount = 32, sensitivity = 1.4f, smoothing = 0.3f)
        val (frame, nextAvg) = FftProcessor.fromMicrophonePcm(
            pcmSamples = bassPcm,
            sampleRate = sampleRate,
            settings = settings,
            previousBands = FloatArray(32),
            rollingBassAvg = 0.04f
        )
        assertTrue("Expected bass energy > 0.2 but got ${frame.bassEnergy}", frame.bassEnergy > 0.2f)
        assertTrue("Expected beatPulse > 0 on bass transient but got ${frame.beatPulse}", frame.beatPulse > 0f)
        assertTrue(nextAvg > 0.04f)
        assertEquals(AudioSourceStatus.ACTIVE_MICROPHONE_FFT, frame.sourceStatus)
    }

    @Test
    fun visualizerSettings_defaultsAndSerializationRoundTrip() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val defaults = VisualizerSettings()
        assertEquals(10, defaults.autoFullscreenDelaySec)
        assertTrue(defaults.autoFullscreenEnabled)
        assertEquals(12, VisualizerStyle.entries.size)
        assertEquals(
            listOf(
                "Liquid River",
                "Neon Aurora",
                "Particle Flow",
                "Cosmic Ring",
                "Neon Snake",
                "3D Mirror Spectrum",
                "Liquid Morph",
                "Oscilloscope Wave",
                "Radial Explosion",
                "Spectrum Waterfall",
                "Neon Tunnel",
                "Electric Flame"
            ),
            VisualizerStyle.entries.map { it.displayName }
        )

        val custom = defaults.copy(
            style = VisualizerStyle.COSMIC_RING,
            playbackMode = com.example.features.visualizer.model.VisualizerPlaybackMode.ALL_TOGETHER,
            shuffleIntervalSec = 20,
            shufflePool = com.example.features.visualizer.model.VisualizerShufflePool.COMBINATION,
            palette = VisualizerColorPalette.CUSTOM_RGB,
            customPrimaryHex = "#12AB34",
            barCount = 64,
            autoFullscreenDelaySec = 15,
            effectLayers = mapOf(
                VisualizerStyle.NEON_SNAKE.name to com.example.features.visualizer.model.EffectLayerConfig(
                    enabled = true,
                    opacity = 0.82f,
                    direction = com.example.features.visualizer.model.AnimationDirection.REVERSE,
                    primaryHex = "#FF00AA"
                )
            )
        )
        val encoded = json.encodeToString(VisualizerSettings.serializer(), custom)
        val decoded = json.decodeFromString(VisualizerSettings.serializer(), encoded)
        assertEquals(custom, decoded)
        assertEquals(12, custom.resolveActiveStyles(emptyList()).size)
    }

    @Test
    fun visualizerShuffleEngine_supportsIntervalsAndAvoidsImmediateRepeat() {
        assertEquals(listOf(10, 20, 30), com.example.features.visualizer.model.VisualizerShuffleEngine.supportedIntervalsSec)
        val pool = VisualizerStyle.entries
        val seeded = kotlin.random.Random(42)

        var previous = listOf(VisualizerStyle.LIQUID_RIVER)
        repeat(15) {
            val next = com.example.features.visualizer.model.VisualizerShuffleEngine.pickNextSelection(
                previous = previous,
                pool = com.example.features.visualizer.model.VisualizerShufflePool.INDIVIDUAL,
                enabledPool = pool,
                random = seeded
            )
            assertEquals(1, next.size)
            assertFalse("Immediate repeat detected: $next", next == previous)
            previous = next
        }

        val comboPrev = listOf(VisualizerStyle.COSMIC_RING, VisualizerStyle.NEON_SNAKE)
        val comboNext = com.example.features.visualizer.model.VisualizerShuffleEngine.pickNextSelection(
            previous = comboPrev,
            pool = com.example.features.visualizer.model.VisualizerShufflePool.COMBINATION,
            enabledPool = pool,
            random = seeded
        )
        assertTrue(comboNext.size in 2..4)
        assertFalse(comboNext.toSet() == comboPrev.toSet())
    }

    @Test
    fun workEarningsSync_preservesLinkedCheckinIdAndPreventsDuplicates() {
        val checkIn = com.example.core.data.local.db.ActivityCheckInEntity(
            id = "chk_work_1",
            userId = "u1",
            activityId = "u1_work",
            dateKey = "2026-12-10",
            status = "COMPLETED",
            hours = 6.5,
            earnings = 3200.0,
            notes = "Client sprint"
        )
        val created = com.example.features.finance.WorkEarningsSyncManager.buildSyncedTransaction(
            existingLinked = null,
            userId = "u1",
            checkIn = checkIn,
            activityName = "Work"
        )
        assertTrue(created != null)
        assertEquals("chk_work_1", created!!.linkedCheckinId)
        assertEquals(3200.0, created.amount, 0.01)

        // Updating the same Work log reuses the exact transaction ID rather than creating a duplicate
        val updatedCheckIn = checkIn.copy(earnings = 4500.0, hours = 8.0)
        val updated = com.example.features.finance.WorkEarningsSyncManager.buildSyncedTransaction(
            existingLinked = created,
            userId = "u1",
            checkIn = updatedCheckIn,
            activityName = "Work"
        )
        assertEquals(created.id, updated!!.id)
        assertEquals("chk_work_1", updated.linkedCheckinId)
        assertEquals(4500.0, updated.amount, 0.01)

        // Zero or null earnings returns null (triggers cleanup)
        val cleared = com.example.features.finance.WorkEarningsSyncManager.buildSyncedTransaction(
            existingLinked = updated,
            userId = "u1",
            checkIn = updatedCheckIn.copy(earnings = 0.0),
            activityName = "Work"
        )
        assertEquals(null, cleared)
    }

    @Test
    fun financeSummary_computesIncomeExpenseSavingsAndAvailableBalance() {
        val tx = listOf(
            com.example.core.data.local.db.FinanceTransactionEntity(
                id = "1", userId = "u1", type = "INCOME", amount = 10000.0,
                category = "Work", title = "Work Sync", dateKey = "2026-12-10"
            ),
            com.example.core.data.local.db.FinanceTransactionEntity(
                id = "2", userId = "u1", type = "EXPENSE", amount = 2500.0,
                category = "Food", title = "Dinner", dateKey = "2026-12-10"
            ),
            com.example.core.data.local.db.FinanceTransactionEntity(
                id = "3", userId = "u1", type = "SAVING", amount = 1500.0,
                category = "Investment", title = "SIP", dateKey = "2026-12-01"
            )
        )
        val stats = com.example.features.finance.computeFinanceSummary(tx, "2026-12-10", "2026-12")
        assertEquals(10000.0, stats.totalIncome, 0.01)
        assertEquals(2500.0, stats.totalExpense, 0.01)
        assertEquals(1500.0, stats.totalSavings, 0.01)
        assertEquals(7500.0, stats.availableBalance, 0.01)
        assertEquals("Food", stats.categoryExpenseTotals.first().first)
    }

    @Test
    fun universalCardLayoutEngine_supportsReorderResizeHideAndRowPacking() {
        val defaults = listOf(
            com.example.core.widgets.UniversalCardLayoutItem("c1", "First", widthSpan = 2),
            com.example.core.widgets.UniversalCardLayoutItem("c2", "Second", widthSpan = 1),
            com.example.core.widgets.UniversalCardLayoutItem("c3", "Third", widthSpan = 1)
        )
        val moved = com.example.core.widgets.UniversalCardLayoutEngine.moveCard(defaults, "c3", -1)
        assertEquals(listOf("c1", "c3", "c2"), moved.map { it.id })

        val rows = com.example.core.widgets.UniversalCardLayoutEngine.buildRows(moved)
        assertEquals(2, rows.size) // Row 0 = [c1], Row 1 = [c3, c2]
        assertEquals(listOf("c3", "c2"), rows[1].map { it.id })

        val encoded = com.example.core.widgets.UniversalCardLayoutEngine.encode(moved)
        val decoded = com.example.core.widgets.UniversalCardLayoutEngine.decodeOrDefault(encoded, defaults)
        assertEquals(moved.map { it.id }, decoded.map { it.id })

        val resized = com.example.core.widgets.UniversalCardLayoutEngine.setHeightDp(decoded, "c3", 240)
        assertEquals(240, resized.first { it.id == "c3" }.customHeightDp)

        val removed = com.example.core.widgets.UniversalCardLayoutEngine.removeCard(resized, "c2")
        assertTrue(removed.first { it.id == "c2" }.removed)
        assertFalse(removed.first { it.id == "c2" }.visible)
        val rowsAfterRemove = com.example.core.widgets.UniversalCardLayoutEngine.buildRows(removed)
        assertEquals(listOf("c1", "c3"), rowsAfterRemove.flatten().map { it.id })

        val restored = com.example.core.widgets.UniversalCardLayoutEngine.restoreCard(removed, "c2")
        assertFalse(restored.first { it.id == "c2" }.removed)
        assertTrue(restored.first { it.id == "c2" }.visible)
    }

    @Test
    fun appearancePresets_minimalBlackWhiteAndHexValidation() {
        val black = LiquidGlassConfig.minimalBlackPreset()
        val white = LiquidGlassConfig.minimalWhitePreset()
        assertEquals("MINIMAL_BLACK", black.themeMode)
        assertTrue(black.isDarkEffective)
        assertTrue(black.isMinimalMode)
        assertEquals("MINIMAL_WHITE", white.themeMode)
        assertFalse(white.isDarkEffective)
        assertTrue(white.isMinimalMode)

        assertTrue(com.example.core.designsystem.isValidHexColor("#FB7185"))
        assertFalse(com.example.core.designsystem.isValidHexColor("XYZ"))
    }

    @Test
    fun diaryAndAiHelpers_greetByTimeAndEvaluateCalculatorMath() {
        assertTrue(com.example.features.aihub.computeGreetingForHour(8).greeting.contains("Good Morning, Sandeep Sir"))
        assertTrue(com.example.features.aihub.computeGreetingForHour(14).greeting.contains("Good Afternoon, Sandeep Sir"))
        assertTrue(com.example.features.aihub.computeGreetingForHour(19).greeting.contains("Good Evening, Sandeep Sir"))
        assertTrue(com.example.features.aihub.computeGreetingForHour(23).greeting.contains("Good Night, Sandeep Sir"))

        val encodedIds = com.example.features.diary.encodeLinkedActivities(setOf("work", "gym"))
        val decodedIds = com.example.features.diary.decodeLinkedActivities(encodedIds)
        assertEquals(setOf("work", "gym"), decodedIds)

        assertEquals("14", com.example.features.tools.evaluateMathExpression("2+3*4"))
        assertEquals("20", com.example.features.tools.evaluateMathExpression("(2+3)*4"))
        assertEquals("Err", com.example.features.tools.evaluateMathExpression("10/0"))
    }

    @Test
    fun pinnedShortcutUtils_normalizesUrlsExtractsDomainAndCyclesSize() {
        assertEquals("https://openai.com", com.example.core.widgets.PinnedShortcutUtils.normalizeWebsiteUrl("openai.com"))
        assertEquals("https://claude.ai/chats", com.example.core.widgets.PinnedShortcutUtils.normalizeWebsiteUrl("  https://claude.ai/chats "))
        assertEquals(null, com.example.core.widgets.PinnedShortcutUtils.normalizeWebsiteUrl("   "))
        assertEquals(null, com.example.core.widgets.PinnedShortcutUtils.normalizeWebsiteUrl("not a url"))
        assertEquals(null, com.example.core.widgets.PinnedShortcutUtils.normalizeWebsiteUrl("localhost"))

        assertEquals("openai.com", com.example.core.widgets.PinnedShortcutUtils.extractDomainLabel("https://www.openai.com/docs"))
        assertEquals("MEDIUM", com.example.core.widgets.PinnedShortcutUtils.cycleSizeMode("COMPACT"))
        assertEquals("WIDE", com.example.core.widgets.PinnedShortcutUtils.cycleSizeMode("MEDIUM"))
        assertEquals("COMPACT", com.example.core.widgets.PinnedShortcutUtils.cycleSizeMode("WIDE"))
    }

    @Test
    fun pinnedShortcutUtils_filtersSearchesReordersAndIsolatesSections() {
        val toolsWeb = com.example.core.data.local.db.PinnedShortcutEntity(
            id = "s1",
            userId = "u1",
            sectionId = "tools",
            kind = "WEBSITE",
            title = "Notion",
            url = "https://notion.so",
            isPinned = true,
            isHidden = false,
            sortOrder = 0
        )
        val toolsApp = com.example.core.data.local.db.PinnedShortcutEntity(
            id = "s2",
            userId = "u1",
            sectionId = "tools",
            kind = "APP",
            title = "Calculator",
            packageName = "com.android.calculator2",
            isPinned = false,
            isHidden = false,
            sortOrder = 1
        )
        val hiddenToolsWeb = com.example.core.data.local.db.PinnedShortcutEntity(
            id = "s3",
            userId = "u1",
            sectionId = "tools",
            kind = "WEBSITE",
            title = "Hidden Site",
            url = "https://hidden.example.com",
            isPinned = true,
            isHidden = true,
            sortOrder = 2
        )
        val aiHubWeb = com.example.core.data.local.db.PinnedShortcutEntity(
            id = "a1",
            userId = "u1",
            sectionId = "ai_hub",
            kind = "WEBSITE",
            title = "Perplexity",
            url = "https://perplexity.ai",
            isPinned = true,
            isHidden = false,
            sortOrder = 0
        )

        val toolsItems = listOf(toolsWeb, toolsApp, hiddenToolsWeb)
        assertEquals(listOf("s1", "s2"), com.example.core.widgets.PinnedShortcutUtils.filterShortcuts(toolsItems, "", "ALL").map { it.id })
        assertEquals(listOf("s1"), com.example.core.widgets.PinnedShortcutUtils.filterShortcuts(toolsItems, "", "PINNED").map { it.id })
        assertEquals(listOf("s1"), com.example.core.widgets.PinnedShortcutUtils.filterShortcuts(toolsItems, "notion.so", "WEBSITES").map { it.id })
        assertEquals(listOf("s2"), com.example.core.widgets.PinnedShortcutUtils.filterShortcuts(toolsItems, "calculator2", "APPS").map { it.id })

        val reordered = com.example.core.widgets.PinnedShortcutUtils.moveShortcutByDelta(toolsItems, "s2", -1)
        assertEquals(listOf("s2", "s1", "s3"), reordered.map { it.id })
        assertEquals(0, reordered.first().sortOrder)
        assertEquals(1, reordered[1].sortOrder)

        // Tools and AI Hub items remain independently scoped by sectionId
        assertEquals("tools", toolsItems.first().sectionId)
        assertEquals("ai_hub", aiHubWeb.sectionId)
    }

    @Test
    fun musicDetectionAndWidgetPlacementZone_identifiesMusicAppsAndCyclesZones() {
        assertTrue(com.example.features.launcher.InstalledAppsRepository.isMusicPackageOrLabel("com.google.android.apps.youtube.music", "YT Music"))
        assertTrue(com.example.features.launcher.InstalledAppsRepository.isMusicPackageOrLabel("com.jio.media.jiobeats", "JioSaavn"))
        assertTrue(com.example.features.launcher.InstalledAppsRepository.isMusicPackageOrLabel("com.spotify.music", "Spotify"))
        assertTrue(com.example.features.launcher.InstalledAppsRepository.isMusicPackageOrLabel("org.videolan.vlc", "VLC"))
        assertFalse(com.example.features.launcher.InstalledAppsRepository.isMusicPackageOrLabel("com.android.camera2", "Camera"))
        assertFalse(com.example.features.launcher.InstalledAppsRepository.isMusicPackageOrLabel("com.android.calculator2", "Calculator"))

        assertEquals("BOTTOM", com.example.core.widgets.cycleWidgetPlacementZone("TOP"))
        assertEquals("TRAY", com.example.core.widgets.cycleWidgetPlacementZone("BOTTOM"))
        assertEquals("TOP", com.example.core.widgets.cycleWidgetPlacementZone("TRAY"))
    }

    @Test
    fun appsHubLogic_mergesDetectsUnavailableAndSortsFiltersReorders() {
        val installed = listOf(
            InstalledAppItem("com.spotify.music", "Spotify", null, category = "Music & Audio", isMusicApp = true),
            InstalledAppItem("com.android.chrome", "Chrome", null, category = "Browsers", isMusicApp = false),
            InstalledAppItem("com.notion.id", "Notion", null, category = "Productivity", isMusicApp = false)
        )
        val stored = listOf(
            com.example.core.data.local.db.AppHubEntryEntity(
                id = "u1_com.spotify.music",
                userId = "u1",
                packageName = "com.spotify.music",
                cachedLabel = "Spotify",
                category = "Music & Audio",
                isMusicApp = true,
                isPinned = true,
                isFavorite = true,
                lastOpenedAtMillis = 5000L,
                sortOrder = 2
            ),
            com.example.core.data.local.db.AppHubEntryEntity(
                id = "u1_com.android.chrome",
                userId = "u1",
                packageName = "com.android.chrome",
                cachedLabel = "Chrome",
                category = "Browsers",
                lastOpenedAtMillis = 9000L,
                sortOrder = 0
            ),
            com.example.core.data.local.db.AppHubEntryEntity(
                id = "u1_com.removed.app",
                userId = "u1",
                packageName = "com.removed.app",
                cachedLabel = "Removed App",
                isPinned = true,
                sortOrder = 1
            )
        )

        val merged = com.example.features.launcher.AppsHubLogic.mergeInstalledWithStored("u1", installed, stored)
        val unavailable = com.example.features.launcher.AppsHubLogic.detectUnavailableAppEntries(merged)
        assertEquals(listOf("com.removed.app"), unavailable.map { it.packageName })

        val shortcuts = listOf(
            com.example.core.data.local.db.PinnedShortcutEntity(
                id = "sc1", userId = "u1", sectionId = "apps", kind = "APP",
                title = "Missing", packageName = "com.removed.app"
            ),
            com.example.core.data.local.db.PinnedShortcutEntity(
                id = "sc2", userId = "u1", sectionId = "apps", kind = "APP",
                title = "Spotify", packageName = "com.spotify.music"
            )
        )
        val deadShortcuts = com.example.features.launcher.AppsHubLogic.detectUnavailableShortcuts(
            shortcuts = shortcuts,
            installedPackages = installed.map { it.packageName }.toSet()
        )
        assertEquals(listOf("sc1"), deadShortcuts.map { it.id })

        val alphaAsc = com.example.features.launcher.AppsHubLogic.filterAndSortApps(
            merged, query = "", categoryFilter = null, collectionIdFilter = null,
            favoritesOnly = false, sortOrder = com.example.features.launcher.AppSortOrder.ALPHA_ASC
        )
        assertEquals(listOf("Chrome", "Notion", "Spotify"), alphaAsc.map { it.label })

        val recent = com.example.features.launcher.AppsHubLogic.filterAndSortApps(
            merged, query = "", categoryFilter = null, collectionIdFilter = null,
            favoritesOnly = false, sortOrder = com.example.features.launcher.AppSortOrder.RECENT
        )
        assertEquals(listOf("Chrome", "Spotify", "Notion"), recent.map { it.label })

        val favorites = com.example.features.launcher.AppsHubLogic.filterAndSortApps(
            merged, query = "", categoryFilter = null, collectionIdFilter = null,
            favoritesOnly = true, sortOrder = com.example.features.launcher.AppSortOrder.ALPHA_ASC
        )
        assertEquals(listOf("com.spotify.music"), favorites.map { it.packageName })

        val customSorted = com.example.features.launcher.AppsHubLogic.filterAndSortApps(
            merged, query = "", categoryFilter = null, collectionIdFilter = null,
            favoritesOnly = false, sortOrder = com.example.features.launcher.AppSortOrder.CUSTOM
        )
        val reordered = com.example.features.launcher.AppsHubLogic.moveAppEntryByDelta(customSorted, "com.spotify.music", -1)
        assertEquals(listOf("com.spotify.music", "com.android.chrome", "com.notion.id"), reordered.map { it.packageName })

        assertEquals("MEDIUM", com.example.features.launcher.AppsHubLogic.cycleAppSizeMode("COMPACT"))
        assertEquals("WIDE", com.example.features.launcher.AppsHubLogic.cycleAppSizeMode("MEDIUM"))
        assertEquals("COMPACT", com.example.features.launcher.AppsHubLogic.cycleAppSizeMode("WIDE"))
    }

    @Test
    fun activityCalendarEngine_resolvesDayStatesAndKeepsFutureUpcoming() {
        val today = "2026-12-10"
        assertEquals(
            com.example.features.activity.CalendarDayState.UPCOMING,
            com.example.features.activity.ActivityCalendarEngine.resolveDayState("2026-12-11", today, null)
        )
        assertEquals(
            com.example.features.activity.CalendarDayState.PENDING,
            com.example.features.activity.ActivityCalendarEngine.resolveDayState(today, today, null)
        )
        assertEquals(
            com.example.features.activity.CalendarDayState.MISSED,
            com.example.features.activity.ActivityCalendarEngine.resolveDayState("2026-12-09", today, null)
        )
        val partialEntity = com.example.core.data.local.db.ActivityCheckInEntity(
            id = "c1", userId = "u1", activityId = "u1_gym", dateKey = "2026-12-09", status = "PARTIAL"
        )
        assertEquals(
            com.example.features.activity.CalendarDayState.PARTIAL,
            com.example.features.activity.ActivityCalendarEngine.resolveDayState("2026-12-09", today, partialEntity)
        )

        val dayMonth = com.example.features.activity.ActivityCalendarEngine.formatDayMonthLabel("2026-12-10")
        assertTrue(dayMonth.contains("10"))
        assertTrue(dayMonth.contains("Dec", ignoreCase = true))

        val todayChip = com.example.features.activity.ActivityCalendarEngine.formatRelativeDateChip("2026-12-10", today)
        assertTrue(todayChip.startsWith("Today •"))
        val upcomingChip = com.example.features.activity.ActivityCalendarEngine.formatRelativeDateChip("2026-12-11", today)
        assertTrue(upcomingChip.contains("Upcoming"))
    }

    @Test
    fun activityCalendarEngine_buildsMonthGridComputesStreaksStatsAndMetrics() {
        val today = "2026-12-10"
        val gymMetrics = com.example.features.activity.ActivityMetricsPayload(
            exercises = "Deadlift 4x5, Pullups",
            workoutDurationMinutes = 65,
            proteinGrams = 140,
            hydrationLiters = 3.5
        )
        val encodedGym = com.example.features.activity.ActivityMetricsCodec.encode(gymMetrics)
        val decodedGym = com.example.features.activity.ActivityMetricsCodec.decode(encodedGym)
        assertEquals(gymMetrics, decodedGym)

        val checkIns = listOf(
            com.example.core.data.local.db.ActivityCheckInEntity(
                id = "d7", userId = "u1", activityId = "u1_gym", dateKey = "2026-12-07",
                status = "COMPLETED", hours = 1.0, metricsJson = encodedGym
            ),
            com.example.core.data.local.db.ActivityCheckInEntity(
                id = "d8", userId = "u1", activityId = "u1_gym", dateKey = "2026-12-08",
                status = "COMPLETED", hours = 1.0, metricsJson = encodedGym
            ),
            com.example.core.data.local.db.ActivityCheckInEntity(
                id = "d9", userId = "u1", activityId = "u1_gym", dateKey = "2026-12-09",
                status = "COMPLETED", hours = 1.0, metricsJson = encodedGym
            )
        )

        // Dec 10 is still PENDING, so live streak ending Dec 9 should be 3 days!
        val statsPendingToday = com.example.features.activity.ActivityCalendarEngine.computeStats(
            allCheckInsForActivity = checkIns,
            selectedYear = 2026,
            selectedMonthZeroBased = 11, // December
            todayKey = today
        )
        assertEquals(3, statsPendingToday.currentStreak)
        assertEquals(3, statsPendingToday.longestStreak)
        assertEquals(3, statsPendingToday.monthCompleted)
        assertEquals(6, statsPendingToday.monthMissed) // Dec 1..6 missed
        assertEquals(1, statsPendingToday.monthPending) // Dec 10 pending
        assertEquals(21, statsPendingToday.monthUpcoming) // Dec 11..31 upcoming
        assertEquals(195, statsPendingToday.monthGymMinutes)
        assertEquals(140, statsPendingToday.monthAvgProtein)
        assertEquals(3.5, statsPendingToday.monthAvgHydration, 0.01)

        val grid = com.example.features.activity.ActivityCalendarEngine.buildMonthCalendarGrid(
            year = 2026,
            monthZeroBased = 11,
            checkInsByDate = checkIns.associateBy { it.dateKey },
            todayKey = today
        )
        assertTrue(grid.all { it.size == 7 })
        val dec10Cell = grid.flatten().first { it.dateKey == "2026-12-10" && it.isCurrentMonth }
        val dec15Cell = grid.flatten().first { it.dateKey == "2026-12-15" && it.isCurrentMonth }
        assertEquals(com.example.features.activity.CalendarDayState.PENDING, dec10Cell.state)
        assertEquals(com.example.features.activity.CalendarDayState.UPCOMING, dec15Cell.state)
    }

    @Test
    fun musicStudioLayoutConfig_serializationAndDefaultsRoundTrip() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val defaults = com.example.features.music.model.MusicStudioLayoutConfig()
        assertEquals(5, defaults.layoutSchemaVersion)
        assertEquals(148, defaults.artworkSizeDp)
        assertEquals(176, defaults.visualizerHeightDp)
        assertEquals(1.0f, defaults.playerControlScale, 0.001f)
        assertEquals(1.0f, defaults.playerPanelScale, 0.001f)
        assertEquals(8, defaults.playerCardSpacingDp)
        assertEquals(
            listOf(
                "ARTWORK_INFO",
                "PLAYBACK_CONTROLS",
                "SEEK_BAR",
                "VISUALIZER_STAGE",
                "QUEUE_WIDGET",
                "EQUALIZER_WIDGET",
                "SLEEP_TIMER_WIDGET"
            ),
            defaults.sectionOrder
        )

        val reordered = com.example.features.music.model.MusicStudioLayoutConfig.moveSection(
            defaults.sectionOrder,
            "ARTWORK_INFO",
            1
        )
        assertEquals("PLAYBACK_CONTROLS", reordered[0])
        assertEquals("ARTWORK_INFO", reordered[1])

        val normalized = com.example.features.music.model.MusicStudioLayoutConfig.normalizeSectionOrder(
            listOf("TRANSPORT", "ARTWORK_INFO", "AUDIO_SHORTCUTS")
        )
        assertEquals(
            com.example.features.music.model.MusicStudioLayoutConfig.DEFAULT_SECTION_ORDER.toSet(),
            normalized.toSet()
        )
        assertEquals("PLAYBACK_CONTROLS", normalized[0])

        val custom = defaults.copy(
            artworkSizeDp = 180,
            playerControlScale = 1.15f,
            playerPanelScale = 0.90f,
            playerCardSpacingDp = 10,
            showQuickControlsRow = false,
            moduleSpecs = mapOf(
                "EQUALIZER_WIDGET" to com.example.features.music.model.MusicModuleLayoutSpec(
                    key = "EQUALIZER_WIDGET",
                    visible = false,
                    removed = true,
                    widthSpan = 1,
                    heightDp = 140
                )
            )
        )
        assertFalse(custom.visibleNormalizedOrder().contains("EQUALIZER_WIDGET"))
        assertEquals(1, custom.specFor("EQUALIZER_WIDGET").widthSpan)
        assertEquals(140, custom.specFor("EQUALIZER_WIDGET").heightDp)

        val encoded = json.encodeToString(com.example.features.music.model.MusicStudioLayoutConfig.serializer(), custom)
        val decoded = json.decodeFromString(com.example.features.music.model.MusicStudioLayoutConfig.serializer(), encoded)
        assertEquals(custom, decoded)
    }

    @Test
    fun colorConverter_rgbHexHsvRoundTrip() {
        val hex = com.example.core.designsystem.ColorConverter.rgbToHex(34, 211, 238)
        assertEquals("#22D3EE", hex)
        val rgb = com.example.core.designsystem.ColorConverter.hexToRgb("#22D3EE")
        assertEquals(34, rgb.red)
        assertEquals(211, rgb.green)
        assertEquals(238, rgb.blue)

        val hsv = com.example.core.designsystem.ColorConverter.rgbToHsv(255, 0, 128)
        val roundTripHex = com.example.core.designsystem.ColorConverter.hsvToHex(hsv.hue, hsv.saturation, hsv.value)
        val roundTripRgb = com.example.core.designsystem.ColorConverter.hexToRgb(roundTripHex)
        assertTrue(kotlin.math.abs(roundTripRgb.red - 255) <= 2)
        assertTrue(kotlin.math.abs(roundTripRgb.green - 0) <= 2)
        assertTrue(kotlin.math.abs(roundTripRgb.blue - 128) <= 2)
    }

    @Test
    fun liquidGlassConfig_borderCustomizationAndPerCardOverrides() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val custom = LiquidGlassConfig(
            borderColorHex = "#FF2E93",
            borderSecondaryHex = "#22D3EE",
            borderThicknessDp = 2.4f,
            borderOpacity = 0.8f,
            borderGlowIntensity = 0.7f,
            borderGradientEnabled = true,
            borderStyle = "GRADIENT_PRISM",
            cardBorderOverrides = mapOf("music_artwork" to "#34D399")
        )
        assertEquals(Color(0xFF34D399), custom.resolvedCardBorderColor("music_artwork"))
        assertEquals(null, custom.resolvedCardBorderColor("music_controls"))

        val encoded = json.encodeToString(LiquidGlassConfig.serializer(), custom)
        val decoded = json.decodeFromString(LiquidGlassConfig.serializer(), encoded)
        assertEquals(custom, decoded)
    }

    @Test
    fun dreamGoalsLogic_milestonesUpdatesProgressSplittingSortingAndCountdown() {
        val milestones = listOf(
            com.example.features.diary.DreamMilestone("m1", "Outline architecture", completed = true),
            com.example.features.diary.DreamMilestone("m2", "Launch beta", completed = true),
            com.example.features.diary.DreamMilestone("m3", "Reach 1,000 users", completed = false),
            com.example.features.diary.DreamMilestone("m4", "Profitable sustainability", completed = false)
        )
        val encodedMilestones = com.example.features.diary.DreamGoalsLogic.encodeMilestones(milestones)
        assertEquals(milestones, com.example.features.diary.DreamGoalsLogic.decodeMilestones(encodedMilestones))
        assertEquals(50, com.example.features.diary.DreamGoalsLogic.computeMilestoneProgressPercent(milestones, fallbackPercent = 10))
        assertEquals(35, com.example.features.diary.DreamGoalsLogic.computeMilestoneProgressPercent(emptyList(), fallbackPercent = 35))

        val updates = listOf(
            com.example.features.diary.DreamUpdateEntry("u1", "ACHIEVEMENT", "Shipped v1!", "2026-12-10", 1000L),
            com.example.features.diary.DreamUpdateEntry("u2", "NOTE", "Focus on retention", "2026-12-09", 900L)
        )
        val encodedUpdates = com.example.features.diary.DreamGoalsLogic.encodeUpdates(updates)
        assertEquals(updates, com.example.features.diary.DreamGoalsLogic.decodeUpdates(encodedUpdates))

        assertEquals(10, com.example.features.diary.DreamGoalsLogic.daysRemaining("2026-12-20", "2026-12-10"))
        assertEquals(-2, com.example.features.diary.DreamGoalsLogic.daysRemaining("2026-12-08", "2026-12-10"))
        assertEquals(null, com.example.features.diary.DreamGoalsLogic.daysRemaining(null, "2026-12-10"))

        val gActiveLow = com.example.core.data.local.db.DreamGoalEntity(
            id = "g1", userId = "u1", title = "Read 30 Books", category = "Learning",
            status = "ACTIVE", priority = 1, isPinned = false, updatedAtMillis = 5000L
        )
        val gActivePinned = com.example.core.data.local.db.DreamGoalEntity(
            id = "g2", userId = "u1", title = "Build Own Studio", category = "Career",
            status = "ACTIVE", priority = 2, isPinned = true, updatedAtMillis = 1000L
        )
        val gCompleted = com.example.core.data.local.db.DreamGoalEntity(
            id = "g3", userId = "u1", title = "Run Half Marathon", category = "Health",
            status = "COMPLETED", priority = 4, progressPercent = 100, isPinned = false, updatedAtMillis = 3000L
        )
        val gPostponed = com.example.core.data.local.db.DreamGoalEntity(
            id = "g4", userId = "u1", title = "Japan Spring Trip", category = "Travel",
            status = "POSTPONED", priority = 2, isPinned = false, updatedAtMillis = 2000L
        )

        val sorted = com.example.features.diary.DreamGoalsLogic.filterAndSort(
            goals = listOf(gActiveLow, gCompleted, gPostponed, gActivePinned),
            query = "",
            categoryFilter = "ALL"
        )
        // Pinned always first, then priority DESC (4 -> 2 -> 1)
        assertEquals(listOf("g2", "g3", "g4", "g1"), sorted.map { it.id })

        val (active, completed, postponed) = com.example.features.diary.DreamGoalsLogic.splitByStatus(sorted)
        assertEquals(listOf("g2", "g1"), active.map { it.id })
        assertEquals(listOf("g3"), completed.map { it.id })
        assertEquals(listOf("g4"), postponed.map { it.id })

        val careerOnly = com.example.features.diary.DreamGoalsLogic.filterAndSort(
            goals = sorted,
            query = "studio",
            categoryFilter = "Career"
        )
        assertEquals(listOf("g2"), careerOnly.map { it.id })
    }

    @Test
    fun liquidDockV2_migrationBoundsOrderingAndShapes() {
        val v1Config = LiquidBarConfig(
            schemaVersion = 1,
            position = com.example.core.navigation.LiquidBarPosition.BOTTOM_DOCKED,
            barScale = 2.5f,
            cornerRadiusDp = 99f,
            borderThicknessDp = -1f,
            primaryColorHex = "#38BDF8",
            secondaryColorHex = "#EC4899",
            borderPrimaryHex = "",
            borderSecondaryHex = "",
            hiddenSectionKeys = listOf("tools", "diary")
        )
        val migrated = LiquidBarConfig.migrateV1ToV2(v1Config)
        assertEquals(LiquidBarConfig.CURRENT_SCHEMA_VERSION, migrated.schemaVersion)
        assertEquals(1.20f, migrated.barScale, 0.001f)
        assertEquals(36f, migrated.cornerRadiusDp, 0.001f)
        assertEquals(0f, migrated.borderThicknessDp, 0.001f)
        assertEquals("#38BDF8", migrated.borderPrimaryHex)
        assertEquals("#EC4899", migrated.borderSecondaryHex)
        assertEquals(com.example.core.navigation.DockShapeType.ROUNDED_RECTANGLE, migrated.dockShape)

        val visibleSecs = migrated.orderedVisibleSections()
        assertFalse(visibleSecs.any { it.key == "tools" || it.key == "diary" })
        assertTrue(visibleSecs.any { it.key == "home" })

        // Verify DockShapeSpec maps all 5 DockShapeTypes cleanly
        com.example.core.navigation.DockShapeType.entries.forEach { shapeType ->
            val spec = com.example.core.navigation.dock.DockShapeSpec.fromConfig(
                migrated.copy(dockShape = shapeType, centerNotchDepthDp = 6f)
            )
            assertEquals(shapeType, spec.shapeType)
            assertTrue(spec.topStartDp >= 6f)
        }
    }

    @Test
    fun liquidDockGestures_zeroDelayTapScrubAndSwipe() {
        val defaults = LiquidBarConfig()
        val tapDefault = com.example.core.navigation.dock.evaluateGestureEvent(
            com.example.core.navigation.DockGestureSlot.TAP,
            defaults
        )
        assertTrue(tapDefault.zeroDelayTap)
        assertEquals(com.example.core.navigation.DockGestureAction.OPEN_SECTION, tapDefault.action)

        val withDoubleTap = defaults.copy(
            gestureBindings = defaults.gestureBindings + (
                com.example.core.navigation.DockGestureSlot.DOUBLE_TAP.name to
                    com.example.core.navigation.DockGestureAction.EXPAND_CONTEXTUAL.name
                )
        )
        val tapWithDouble = com.example.core.navigation.dock.evaluateGestureEvent(
            com.example.core.navigation.DockGestureSlot.TAP,
            withDoubleTap
        )
        assertFalse(tapWithDouble.zeroDelayTap)

        assertEquals(0, com.example.core.navigation.dock.resolveScrubbedItemIndex(10f, 400f, 8))
        assertEquals(7, com.example.core.navigation.dock.resolveScrubbedItemIndex(399f, 400f, 8))
        assertEquals(
            com.example.core.navigation.DockGestureSlot.SWIPE_UP,
            com.example.core.navigation.dock.resolveSwipeSlot(dx = 4f, dy = -60f, swipeSensitivity = 1.0f)
        )
        assertEquals(
            null,
            com.example.core.navigation.dock.resolveSwipeSlot(dx = 8f, dy = -12f, swipeSensitivity = 1.0f)
        )
    }

    @Test
    fun liquidDockProfiles_crudSmartAutoSwitchAndJsonExportImport() {
        val base = LiquidBarConfig(smartAutoSwitchEnabled = true)
        val created = com.example.core.navigation.dock.DockProfileManager.createCustomProfile(base, "Work Focus")
        assertTrue(created.customProfiles.any { it.name == "Work Focus" })
        val customId = created.activeProfileId

        val renamed = com.example.core.navigation.dock.DockProfileManager.renameCustomProfile(created, customId, "Deep Focus")
        assertTrue(renamed.customProfiles.any { it.id == customId && it.name == "Deep Focus" })

        val exportedJson = com.example.core.navigation.dock.DockProfileManager.exportProfileToJson(renamed)
        val importedResult = com.example.core.navigation.dock.DockProfileManager.importProfileFromJson(renamed, exportedJson)
        assertTrue(importedResult.isSuccess)
        val (afterImport, importedProfile) = importedResult.getOrThrow()
        assertEquals("Deep Focus", importedProfile.name)
        assertEquals(importedProfile.id, afterImport.activeProfileId)

        val (afterDelete, deleted) = com.example.core.navigation.dock.DockProfileManager.deleteCustomProfile(afterImport, customId)
        assertNotNull(deleted)
        assertFalse(afterDelete.customProfiles.any { it.id == customId })

        val restored = com.example.core.navigation.dock.DockProfileManager.restoreDeletedProfile(afterDelete, deleted!!)
        assertTrue(restored.customProfiles.any { it.id == customId })

        // Smart Auto-Switch respects manual override window
        val manuallyPicked = com.example.core.navigation.dock.DockProfileManager.activateProfile(
            base, "minimal_bw", isManualUserChoice = true, nowMs = 1_000L
        )
        assertEquals(
            null,
            com.example.core.navigation.dock.DockProfileManager.resolveAutoSwitchedProfileId(
                manuallyPicked, isMusicPlaying = true, systemIsDark = true, nowMs = 2_000L
            )
        )
        assertEquals(
            "music_reactive",
            com.example.core.navigation.dock.DockProfileManager.resolveAutoSwitchedProfileId(
                manuallyPicked, isMusicPlaying = true, systemIsDark = true, nowMs = 1_000L + 31 * 60_000L
            )
        )
    }

    @Test
    fun dockFeatureRegistry_filteringAndCapabilities() {
        val sampleApps = listOf(
            com.example.features.launcher.InstalledAppItem("com.android.calculator2", "Calculator", null),
            com.example.features.launcher.InstalledAppItem("com.google.android.apps.youtube.music", "YouTube Music", null)
        )
        val filtered = com.example.core.navigation.dock.DockFeatureRegistry.catalogWithAppsAndWebsites(
            installedApps = sampleApps,
            query = "torch",
            categoryFilter = "Quick Actions"
        )
        assertTrue(filtered.any { it.id == "dock_qa_flashlight" })

        val appSearch = com.example.core.navigation.dock.DockFeatureRegistry.catalogWithAppsAndWebsites(
            installedApps = sampleApps,
            query = "youtube",
            categoryFilter = "Apps"
        )
        assertEquals(1, appSearch.size)
        assertEquals("YouTube Music", appSearch.first().title)
    }

    @Test
    fun musicNowPlayingResolver_prioritizesExternalAndRespectsInternalToggle() {
        val localTrack = com.example.features.music.model.MusicTrack(
            id = "track_local",
            uriString = "content://media/external/audio/media/1",
            title = "Local Focus Beat",
            artist = "Studio Mix",
            album = "Offline",
            durationMs = 180_000L
        )
        val internalPlayback = com.example.features.music.model.PlaybackUiState(
            currentTrack = localTrack,
            queue = listOf(localTrack),
            currentIndex = 0,
            isPlaying = false,
            positionMs = 45_000L,
            durationMs = 180_000L
        )
        val externalSession = com.example.features.music.model.ExternalMediaSessionInfo(
            packageName = "com.google.android.apps.youtube.music",
            appLabel = "YouTube Music",
            title = "Cyberpunk Midnight",
            artist = "Synthwave Artist",
            album = "Night Drive",
            isPlaying = true,
            positionMs = 60_000L,
            durationMs = 200_000L,
            hasArtwork = true,
            supportsSeek = true
        )

        val externalFirst = com.example.features.music.model.resolveActiveNowPlaying(
            internalPlayback = internalPlayback,
            internalArtworkUri = null,
            externalSession = externalSession,
            externalBitmap = null,
            preferInternalSource = false
        )
        assertTrue(externalFirst.isExternal)
        assertEquals("Cyberpunk Midnight", externalFirst.title)
        assertEquals(0.30f, externalFirst.progressFraction ?: 0f, 0.01f)

        val externalOverStaleToggle = com.example.features.music.model.resolveActiveNowPlaying(
            internalPlayback = internalPlayback.copy(isPlaying = false),
            internalArtworkUri = "content://art/1",
            externalSession = externalSession,
            externalBitmap = null,
            preferInternalSource = true
        )
        assertTrue(externalOverStaleToggle.isExternal)
        assertEquals("Cyberpunk Midnight", externalOverStaleToggle.title)

        val forcedInternal = com.example.features.music.model.resolveActiveNowPlaying(
            internalPlayback = internalPlayback.copy(isPlaying = true),
            internalArtworkUri = "content://art/1",
            externalSession = externalSession,
            externalBitmap = null,
            preferInternalSource = true
        )
        assertTrue(forcedInternal.isInternal)
        assertEquals("Local Focus Beat", forcedInternal.title)
        assertEquals("content://art/1", forcedInternal.artworkUri)

        val fallbackInternal = com.example.features.music.model.resolveActiveNowPlaying(
            internalPlayback = internalPlayback.copy(isPlaying = true),
            internalArtworkUri = null,
            externalSession = null,
            externalBitmap = null,
            preferInternalSource = false
        )
        assertTrue(fallbackInternal.isInternal)
        assertEquals("Local Focus Beat", fallbackInternal.title)
    }

    @Test
    fun musicNowPlayingResolver_forwardsExternalQueueAndRestoresLocalWhenStopped() {
        val localTrack = com.example.features.music.model.MusicTrack(
            id = "track_local_1",
            uriString = "content://media/external/audio/media/9",
            title = "Local Calm Drift",
            artist = "Ambient Lab",
            album = "Quiet",
            durationMs = 150_000L
        )
        val internalWithTrack = com.example.features.music.model.PlaybackUiState(
            currentTrack = localTrack,
            queue = listOf(localTrack),
            currentIndex = 0,
            isPlaying = false,
            positionMs = 12_000L,
            durationMs = 150_000L
        )
        val externalQueue = listOf(
            com.example.features.music.model.ExternalQueueItem(
                queueId = 10L,
                title = "Midnight City",
                artist = "M83"
            ),
            com.example.features.music.model.ExternalQueueItem(
                queueId = 20L,
                title = "Resonance",
                artist = "HOME",
                artworkUri = "content://external/art/20"
            )
        )
        val externalSession = com.example.features.music.model.ExternalMediaSessionInfo(
            packageName = "com.spotify.music",
            appLabel = "Spotify",
            title = "Midnight City",
            artist = "M83",
            album = "Hurry Up",
            isPlaying = true,
            positionMs = 30_000L,
            durationMs = 240_000L,
            hasArtwork = true,
            supportsSeek = true,
            artworkUri = "content://external/art/10",
            queue = externalQueue,
            activeQueueItemId = 10L,
            queueTitle = "Synthwave Radio"
        )

        val activeExternal = com.example.features.music.model.resolveActiveNowPlaying(
            internalPlayback = internalWithTrack,
            internalArtworkUri = "content://local/art/9",
            externalSession = externalSession,
            externalBitmap = null,
            preferInternalSource = false
        )
        assertEquals(com.example.features.music.model.ActiveMusicSourceKind.EXTERNAL, activeExternal.kind)
        assertEquals("Spotify", activeExternal.sourceLabel)
        assertEquals("Synthwave Radio", activeExternal.externalQueueTitle)
        assertEquals(10L, activeExternal.externalActiveQueueItemId)
        assertEquals(2, activeExternal.externalQueue.size)
        assertEquals("Resonance", activeExternal.externalQueue[1].title)

        // When external session stops and clears, existing local player mode restores immediately
        val restoredInternal = com.example.features.music.model.resolveActiveNowPlaying(
            internalPlayback = internalWithTrack,
            internalArtworkUri = "content://local/art/9",
            externalSession = null,
            externalBitmap = null,
            preferInternalSource = false
        )
        assertEquals(com.example.features.music.model.ActiveMusicSourceKind.INTERNAL, restoredInternal.kind)
        assertEquals("Local Calm Drift", restoredInternal.title)
        assertTrue(restoredInternal.externalQueue.isEmpty())
        assertEquals(null, restoredInternal.externalQueueTitle)

        // And when there is no local track loaded, stopping external restores idle state
        val restoredEmpty = com.example.features.music.model.resolveActiveNowPlaying(
            internalPlayback = com.example.features.music.model.PlaybackUiState(),
            internalArtworkUri = null,
            externalSession = null,
            externalBitmap = null,
            preferInternalSource = false
        )
        assertEquals(com.example.features.music.model.ActiveMusicSourceKind.NONE, restoredEmpty.kind)
        assertFalse(restoredEmpty.hasActiveMedia)
        assertTrue(restoredEmpty.externalQueue.isEmpty())
    }

    @Test
    fun perimeterSeekFraction_clampsEdgeAndInvalidWidthsCleanly() {
        assertEquals(0f, com.example.core.navigation.dock.computePerimeterSeekFraction(-50f, 400f), 0.001f)
        assertEquals(0.5f, com.example.core.navigation.dock.computePerimeterSeekFraction(200f, 400f), 0.001f)
        assertEquals(1f, com.example.core.navigation.dock.computePerimeterSeekFraction(500f, 400f), 0.001f)
        assertEquals(0f, com.example.core.navigation.dock.computePerimeterSeekFraction(100f, 0f), 0.001f)
    }

    @Test
    fun aiDirectoryCatalog_coversAllCategoriesAndPreservesCustomServices() {
        val categoriesPresent = com.example.features.aihub.AiDirectoryCatalog.curatedCatalog
            .map { it.category }
            .toSet()
        val expected = com.example.features.aihub.AiDirectoryCategories.allTabs
            .filter { it != com.example.features.aihub.AiDirectoryCategories.ALL }
            .toSet()
        assertEquals(expected, categoriesPresent)
        assertTrue(
            com.example.features.aihub.AiDirectoryCatalog.curatedCatalog.any {
                it.name == "Veo 3.1" && it.category == com.example.features.aihub.AiDirectoryCategories.VIDEO_GENERATION
            }
        )
        assertTrue(
            com.example.features.aihub.AiDirectoryCatalog.curatedCatalog.any {
                it.name == "NVIDIA Nemotron" && it.category == com.example.features.aihub.AiDirectoryCategories.CHAT
            }
        )

        val existingCustom = com.example.core.data.local.db.AiServiceEntity(
            id = "u1_custom_1",
            userId = "u1",
            name = "My Private Agent",
            tagline = "Self-hosted",
            packageName = "",
            officialUrl = "https://agent.local",
            accentHex = "#FF2E93",
            isPinned = true,
            isFavorite = true,
            isHidden = false,
            isCustom = true,
            sortOrder = 0,
            category = "Coding",
            platformBadge = "Web",
            catalogId = ""
        )
        val merged = com.example.features.aihub.AiDirectoryCatalog.mergeDirectoryUpdates(
            userId = "u1",
            existing = listOf(existingCustom)
        )
        assertTrue(merged.any { it.catalogId == "veo_3_1" })
        assertTrue(merged.none { it.id == existingCustom.id })

        val parsed = com.example.features.aihub.AiDirectoryCatalog.parseImportedCatalogJson(
            """[{"catalogId":"custom_llm","name":"Local LLM","tagline":"Fast","category":"Chat","officialUrl":"my-llm.example.com","accentHex":"#22D3EE"}]"""
        )
        assertTrue(parsed.isSuccess)
        assertEquals("https://my-llm.example.com", parsed.getOrThrow().first().officialUrl)
    }

    @Test
    fun universalCardVisualOverridesAndBuiltinWidgetDensity_workCleanly() {
        val item = com.example.core.widgets.UniversalCardLayoutItem(
            id = "fin_overview",
            title = "Balance",
            widthSpan = 2,
            transparencyOverride = 0.72f,
            blurOverride = 0.55f,
            borderThicknessDp = 2.0f,
            borderGlowOverride = 0.85f,
            paddingDp = 14,
            itemSpacingDp = 10
        )
        val encoded = com.example.core.widgets.UniversalCardLayoutEngine.encode(listOf(item))
        val decoded = com.example.core.widgets.UniversalCardLayoutEngine.decodeOrDefault(encoded, listOf(item))
        assertEquals(item.transparencyOverride, decoded.first().transparencyOverride)
        assertEquals(item.blurOverride, decoded.first().blurOverride)
        assertEquals(item.borderThicknessDp, decoded.first().borderThicknessDp)
        assertEquals(item.borderGlowOverride, decoded.first().borderGlowOverride)
        assertEquals(item.paddingDp, decoded.first().paddingDp)

        assertEquals(
            com.example.core.widgets.WidgetDensityMode.COMPACT,
            com.example.core.widgets.WidgetDensityMode.resolve(widthSpan = 1, heightDp = 160)
        )
        assertEquals(
            com.example.core.widgets.WidgetDensityMode.STANDARD,
            com.example.core.widgets.WidgetDensityMode.resolve(widthSpan = 2, heightDp = 160)
        )
        assertEquals(
            com.example.core.widgets.WidgetDensityMode.EXPANDED,
            com.example.core.widgets.WidgetDensityMode.resolve(widthSpan = 2, heightDp = 240)
        )
    }

    @Test
    fun privateSpacePermanentInNavBar_andToolsHelpersWorkAccurately() {
        val cfg = LiquidBarConfig(hiddenSectionKeys = listOf("private_space", "tools"))
        val visible = cfg.orderedVisibleSections()
        assertTrue(visible.contains(MainSection.PRIVATE_SPACE))
        assertFalse(visible.contains(MainSection.TOOLS))
        assertTrue(contextualShortcutsFor(MainSection.PRIVATE_SPACE).isEmpty())
        assertTrue(contextualShortcutsFor(MainSection.TOOLS).any { it.id == "tools_qr" })
        assertTrue(contextualShortcutsFor(MainSection.TOOLS).any { it.id == "tools_age" })
        assertTrue(contextualShortcutsFor(MainSection.TOOLS).any { it.id == "tools_torch" })

        val age = com.example.features.tools.calculateAgeBreakdown(
            birthYear = 2000,
            birthMonth1Based = 3,
            birthDay = 20,
            targetYear = 2026,
            targetMonth1Based = 3,
            targetDay = 15
        )
        assertTrue(age.isValid)
        assertEquals(25, age.years)
        assertEquals(11, age.months)
        assertTrue(age.days > 0)
        assertEquals(5, age.daysUntilNextBirthday)

        val invalidFuture = com.example.features.tools.calculateAgeBreakdown(
            birthYear = 2030,
            birthMonth1Based = 1,
            birthDay = 1,
            targetYear = 2026,
            targetMonth1Based = 12,
            targetDay = 12
        )
        assertFalse(invalidFuture.isValid)

        val apps = listOf(
            InstalledAppItem("bin.mt.plus", "MT Manager", null),
            InstalledAppItem("com.termux", "Termux", null),
            InstalledAppItem("com.android.chrome", "Chrome", null)
        )
        val discovery = com.example.features.tools.buildUtilityAppDiscovery(apps)
        assertEquals("bin.mt.plus", discovery.mtManager.installedApp?.packageName)
        assertEquals("com.termux", discovery.termux.installedApp?.packageName)
        assertEquals(listOf("com.android.chrome"), discovery.installedPhoneApps.map { it.packageName })
    }

    @Test
    fun activityCalendarGrid_hasEqualSevenColumnsAndPrevNextMonthDates() {
        // December 2026 starts on Tuesday (1 leading day from Nov: Nov 30, plus trailing Jan 1..3)
        val grid = com.example.features.activity.ActivityCalendarEngine.buildMonthCalendarGrid(
            year = 2026,
            monthZeroBased = 11,
            checkInsByDate = emptyMap(),
            todayKey = "2026-12-17"
        )
        assertTrue(grid.isNotEmpty())
        assertTrue(grid.all { it.size == 7 })
        val firstCell = grid.first().first()
        assertFalse(firstCell.isCurrentMonth)
        assertEquals(30, firstCell.dayOfMonth)
        assertEquals("2026-11-30", firstCell.dateKey)

        val lastCell = grid.last().last()
        assertFalse(lastCell.isCurrentMonth)
        assertEquals("2027-01-03", lastCell.dateKey)
    }

    @Test
    fun dynamicGreetingEngine_timeSectionsAndNonRepeatingMessages() {
        assertEquals("Good Morning", com.example.features.shell.DynamicGreetingEngine.timeGreetingForHour(8).first)
        assertEquals("Good Afternoon", com.example.features.shell.DynamicGreetingEngine.timeGreetingForHour(14).first)
        assertEquals("Good Evening", com.example.features.shell.DynamicGreetingEngine.timeGreetingForHour(19).first)
        assertEquals("Good Night", com.example.features.shell.DynamicGreetingEngine.timeGreetingForHour(23).first)

        val homePick = com.example.features.shell.DynamicGreetingEngine.nextGreeting(
            section = MainSection.HOME,
            hourOfDay = 19,
            previousPrimaryText = null
        )
        assertTrue(homePick.primaryText.contains("Sandeep Sir"))
        assertEquals("Good Evening • Home", homePick.secondaryText)

        val secondHomePick = com.example.features.shell.DynamicGreetingEngine.nextGreeting(
            section = MainSection.HOME,
            hourOfDay = 19,
            previousPrimaryText = homePick.primaryText
        )
        assertTrue(homePick.primaryText != secondHomePick.primaryText)
        assertTrue(secondHomePick.primaryText.contains("Sandeep Sir"))

        MainSection.entries.forEach { section ->
            val picked = com.example.features.shell.DynamicGreetingEngine.nextGreeting(
                section = section,
                hourOfDay = 10,
                previousPrimaryText = null
            )
            assertTrue(picked.primaryText.contains("Sandeep Sir"))
            assertTrue(picked.secondaryText.contains("Good Morning"))
            assertTrue(picked.secondaryText.contains(section.label))
        }

        val workPick = com.example.features.shell.DynamicGreetingEngine.nextGreeting(
            section = MainSection.ACTIVITY,
            hourOfDay = 15,
            activityCategoryType = "WORK"
        )
        assertTrue(workPick.secondaryText.contains("Good Afternoon"))
        assertTrue(workPick.primaryText.contains("Sandeep Sir"))
    }

    @Test
    fun homeRoleManager_definesStandardHomeLauncherActionAndCategories() {
        assertEquals(android.content.Intent.ACTION_MAIN, com.example.features.launcher.HomeRoleManager.HOME_INTENT_ACTION)
        assertTrue(
            com.example.features.launcher.HomeRoleManager.HOME_INTENT_CATEGORIES.containsAll(
                listOf(android.content.Intent.CATEGORY_HOME, android.content.Intent.CATEGORY_DEFAULT)
            )
        )
    }

    @Test
    fun autoMusicPlayerPolicy_enforcesSelectable10And20SecondInactivityDelays() {
        val policy = com.example.features.visualizer.model.AutoMusicPlayerPolicy
        assertEquals(listOf(10, 20), policy.SUPPORTED_INACTIVITY_DELAYS_SEC)
        assertEquals(10, policy.normalizeInactivityDelaySec(10))
        assertEquals(20, policy.normalizeInactivityDelaySec(20))

        val baseTime = 100_000L
        // 10s delay: should not open at 9.9s, should open at 10.0s
        assertFalse(
            policy.shouldAutoOpenPlayer(
                autoEnabled = true,
                isPlaying = true,
                isAlreadyOpen = false,
                isBlockedBySheet = false,
                lastInteractionAtMs = baseTime,
                playbackActiveSinceMs = baseTime,
                nowMs = baseTime + 9_900L,
                delaySec = 10
            )
        )
        assertTrue(
            policy.shouldAutoOpenPlayer(
                autoEnabled = true,
                isPlaying = true,
                isAlreadyOpen = false,
                isBlockedBySheet = false,
                lastInteractionAtMs = baseTime,
                playbackActiveSinceMs = baseTime,
                nowMs = baseTime + 10_000L,
                delaySec = 10
            )
        )

        // Screen interaction at +7s resets the 10s inactivity timer (must wait until +17s)
        assertFalse(
            policy.shouldAutoOpenPlayer(
                autoEnabled = true,
                isPlaying = true,
                isAlreadyOpen = false,
                isBlockedBySheet = false,
                lastInteractionAtMs = baseTime + 7_000L,
                playbackActiveSinceMs = baseTime,
                nowMs = baseTime + 16_500L,
                delaySec = 10
            )
        )
        assertTrue(
            policy.shouldAutoOpenPlayer(
                autoEnabled = true,
                isPlaying = true,
                isAlreadyOpen = false,
                isBlockedBySheet = false,
                lastInteractionAtMs = baseTime + 7_000L,
                playbackActiveSinceMs = baseTime,
                nowMs = baseTime + 17_000L,
                delaySec = 10
            )
        )

        // 20s delay: does not open at 19.5s, opens at 20.0s
        assertFalse(
            policy.shouldAutoOpenPlayer(
                autoEnabled = true,
                isPlaying = true,
                isAlreadyOpen = false,
                isBlockedBySheet = false,
                lastInteractionAtMs = baseTime,
                playbackActiveSinceMs = baseTime,
                nowMs = baseTime + 19_500L,
                delaySec = 20
            )
        )
        assertTrue(
            policy.shouldAutoOpenPlayer(
                autoEnabled = true,
                isPlaying = true,
                isAlreadyOpen = false,
                isBlockedBySheet = false,
                lastInteractionAtMs = baseTime,
                playbackActiveSinceMs = baseTime,
                nowMs = baseTime + 20_000L,
                delaySec = 20
            )
        )

        // Does not open when paused, disabled, already open, or blocked by sheet
        assertFalse(
            policy.shouldAutoOpenPlayer(
                autoEnabled = true,
                isPlaying = false,
                isAlreadyOpen = false,
                isBlockedBySheet = false,
                lastInteractionAtMs = baseTime,
                playbackActiveSinceMs = baseTime,
                nowMs = baseTime + 30_000L,
                delaySec = 10
            )
        )
        assertFalse(
            policy.shouldAutoOpenPlayer(
                autoEnabled = false,
                isPlaying = true,
                isAlreadyOpen = false,
                isBlockedBySheet = false,
                lastInteractionAtMs = baseTime,
                playbackActiveSinceMs = baseTime,
                nowMs = baseTime + 30_000L,
                delaySec = 10
            )
        )
        assertFalse(
            policy.shouldAutoOpenPlayer(
                autoEnabled = true,
                isPlaying = true,
                isAlreadyOpen = true,
                isBlockedBySheet = false,
                lastInteractionAtMs = baseTime,
                playbackActiveSinceMs = baseTime,
                nowMs = baseTime + 30_000L,
                delaySec = 10
            )
        )
        assertFalse(
            policy.shouldAutoOpenPlayer(
                autoEnabled = true,
                isPlaying = true,
                isAlreadyOpen = false,
                isBlockedBySheet = true,
                lastInteractionAtMs = baseTime,
                playbackActiveSinceMs = baseTime,
                nowMs = baseTime + 30_000L,
                delaySec = 10
            )
        )
    }
}

