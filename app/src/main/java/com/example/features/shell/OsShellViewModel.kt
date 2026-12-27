package com.example.features.shell

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.data.local.db.ActivityCategoryEntity
import com.example.core.data.local.db.PersonalOsDatabase
import com.example.core.data.local.db.SectionLayoutEntity
import com.example.core.data.local.prefs.AppUserPreferences
import com.example.core.data.local.prefs.UserPreferencesStore
import com.example.core.data.remote.FirestoreSyncRepository
import com.example.core.data.remote.RemoteSectionLayout
import com.example.core.navigation.LiquidBarConfig
import com.example.core.navigation.LiquidBarCustomFeature
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class OsShellUiState(
    val userId: String = "local_default",
    val displayName: String = "Sandeep Sir",
    val email: String? = null,
    val isSignedIn: Boolean = false,
    val preferences: AppUserPreferences = AppUserPreferences(),
    val categories: List<ActivityCategoryEntity> = emptyList(),
    val localLayouts: List<SectionLayoutEntity> = emptyList(),
    val cloudLayoutsCount: Int = 0,
    val syncStatusMessage: String = "Local-first storage active",
    val lastContextualMessage: String? = null,
    val cloudError: String? = null
)

class OsShellViewModel(
    private val currentUserId: String,
    private val displayName: String,
    private val email: String?,
    private val isSignedIn: Boolean,
    private val database: PersonalOsDatabase,
    private val prefsStore: UserPreferencesStore,
    private val firestoreRepo: FirestoreSyncRepository
) : ViewModel() {

    private val _syncMessage = MutableStateFlow(
        if (isSignedIn) "Local & Cloud Sync Active" else "Local-first mode • Sign in in Settings for Cloud Sync"
    )
    private val _contextualMessage = MutableStateFlow<String?>(null)
    private val _cloudError = MutableStateFlow<String?>(null)

    private val cloudLayoutsFlow = if (isSignedIn) {
        firestoreRepo.observeLayouts()
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing cloud layouts", root)
                _cloudError.value = root.localizedMessage ?: "Cloud sync paused"
                emit(emptyList<RemoteSectionLayout>())
            }
    } else {
        flowOf(emptyList<RemoteSectionLayout>())
    }

    val uiState: StateFlow<OsShellUiState> = combine(
        prefsStore.preferencesFlow,
        database.activityCategoryDao().observeCategories(currentUserId),
        database.sectionLayoutDao().observeAllForUser(currentUserId),
        cloudLayoutsFlow,
        _syncMessage,
        _contextualMessage,
        _cloudError
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val prefs = values[0] as AppUserPreferences
        @Suppress("UNCHECKED_CAST")
        val categories = values[1] as List<ActivityCategoryEntity>
        @Suppress("UNCHECKED_CAST")
        val localLayouts = values[2] as List<SectionLayoutEntity>
        @Suppress("UNCHECKED_CAST")
        val cloudLayouts = values[3] as List<RemoteSectionLayout>
        val syncMsg = values[4] as String
        val ctxMsg = values[5] as String?
        val cloudErr = values[6] as String?

        OsShellUiState(
            userId = currentUserId,
            displayName = displayName,
            email = email,
            isSignedIn = isSignedIn,
            preferences = prefs,
            categories = categories,
            localLayouts = localLayouts,
            cloudLayoutsCount = cloudLayouts.size,
            syncStatusMessage = syncMsg,
            lastContextualMessage = ctxMsg,
            cloudError = cloudErr
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = OsShellUiState(
            userId = currentUserId,
            displayName = displayName,
            email = email,
            isSignedIn = isSignedIn
        )
    )

    init {
        viewModelScope.launch {
            database.ensureSeededForUser(currentUserId)
            if (isSignedIn) {
                val result = firestoreRepo.ensureUserProfile(displayName, email)
                if (result.isFailure) {
                    _cloudError.value = result.exceptionOrNull()?.localizedMessage
                } else {
                    _cloudError.value = null
                }
            }
        }
    }

    fun selectSection(sectionKey: String) {
        viewModelScope.launch {
            prefsStore.updateLastSection(sectionKey)
        }
    }

    fun recordContextualShortcut(label: String) {
        _contextualMessage.value = label
    }

    fun clearContextualMessage() {
        _contextualMessage.value = null
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { prefsStore.updateThemeMode(mode) }
    }

    fun updateFullAppearance(config: com.example.core.designsystem.LiquidGlassConfig) {
        viewModelScope.launch { prefsStore.updateAppearance { config } }
    }

    fun setAccentPreset(presetName: String, accentHex: String, secondaryHex: String) {
        viewModelScope.launch {
            prefsStore.updateAppearance {
                it.copy(
                    presetName = presetName,
                    accentHex = accentHex,
                    secondaryHex = secondaryHex
                )
            }
        }
    }

    fun setCardTransparency(value: Float) {
        viewModelScope.launch {
            prefsStore.updateAppearance { it.copy(cardTransparency = value.coerceIn(0.08f, 0.45f)) }
        }
    }

    fun setCornerRadius(dpValue: Float) {
        viewModelScope.launch {
            prefsStore.updateAppearance { it.copy(cornerRadiusDp = dpValue.coerceIn(10f, 34f)) }
        }
    }

    fun setGlowIntensity(value: Float) {
        viewModelScope.launch {
            prefsStore.updateAppearance { it.copy(glowIntensity = value.coerceIn(0f, 1f)) }
        }
    }

    fun setReduceMotion(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.updateAppearance { it.copy(reduceMotion = enabled) }
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsStore.updateHapticsEnabled(enabled) }
    }

    fun setHapticIntensity(intensity: Float) {
        viewModelScope.launch { prefsStore.updateHapticIntensity(intensity) }
    }

    fun setHapticStyle(style: String) {
        viewModelScope.launch { prefsStore.updateHapticStyle(style) }
    }

    fun setClickSoundsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsStore.updateClickSoundsEnabled(enabled) }
    }

    fun setClickSoundVolume(volume: Float) {
        viewModelScope.launch { prefsStore.updateClickSoundVolume(volume) }
    }

    fun setClickSoundStyle(style: String) {
        viewModelScope.launch { prefsStore.updateClickSoundStyle(style) }
    }

    fun setAutoHideBar(enabled: Boolean) {
        viewModelScope.launch { prefsStore.updateAutoHideBar(enabled) }
    }

    fun setContextualRowEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsStore.updateContextualRowEnabled(enabled) }
    }

    fun updateLiquidBar(transform: (LiquidBarConfig) -> LiquidBarConfig) {
        viewModelScope.launch { prefsStore.updateLiquidBar(transform) }
    }

    fun resetLiquidBarDefaults() {
        viewModelScope.launch { prefsStore.resetLiquidBarToDefault() }
    }

    fun addLiquidBarFeature(feature: LiquidBarCustomFeature) {
        updateLiquidBar { cfg ->
            if (cfg.customFeatures.any { it.id == feature.id }) {
                cfg.copy(
                    customFeatures = cfg.customFeatures.map {
                        if (it.id == feature.id) it.copy(enabled = true) else it
                    }
                )
            } else {
                cfg.copy(customFeatures = cfg.customFeatures + feature.copy(enabled = true))
            }
        }
    }

    fun toggleLiquidBarFeature(featureId: String) {
        updateLiquidBar { cfg ->
            cfg.copy(
                customFeatures = cfg.customFeatures.map {
                    if (it.id == featureId) it.copy(enabled = !it.enabled) else it
                }
            )
        }
    }

    fun removeLiquidBarFeature(featureId: String) {
        updateLiquidBar { cfg ->
            cfg.copy(customFeatures = cfg.customFeatures.filterNot { it.id == featureId })
        }
    }

    fun moveLiquidBarFeature(featureId: String, delta: Int) {
        updateLiquidBar { cfg ->
            val list = cfg.customFeatures.toMutableList()
            val idx = list.indexOfFirst { it.id == featureId }
            if (idx < 0 || list.isEmpty()) return@updateLiquidBar cfg
            val target = (idx + delta).coerceIn(0, list.lastIndex)
            if (target != idx) {
                val item = list.removeAt(idx)
                list.add(target, item)
            }
            cfg.copy(customFeatures = list)
        }
    }

    fun setClockStyle(style: String) {
        viewModelScope.launch { prefsStore.updateClockStyle(style) }
    }

    fun setBannerEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsStore.updateBannerEnabled(enabled) }
    }

    fun setBannerDurationMode(mode: String) {
        viewModelScope.launch { prefsStore.updateBannerDurationMode(mode) }
    }

    fun setBannerCustomDurationMs(durationMs: Long) {
        viewModelScope.launch { prefsStore.updateBannerCustomDurationMs(durationMs) }
    }

    fun setCardDensityMode(mode: String) {
        viewModelScope.launch { prefsStore.updateCardDensityMode(mode) }
    }

    fun syncHomeLayoutToCloud() {
        if (!isSignedIn) {
            _syncMessage.value = "Local mode active — Sign in via Settings to sync to cloud"
            return
        }
        viewModelScope.launch {
            val layout = database.sectionLayoutDao().getForSection(currentUserId, "home")?.layoutJson
                ?: """{"version":1,"columns":2,"cards":["clock","today_summary"]}"""
            val res = firestoreRepo.saveSectionLayout("home", layout)
            _syncMessage.value = if (res.isSuccess) {
                "Home layout synced to Firestore"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Cloud sync failed"
            }
        }
    }

    fun resetAppearanceDefaults() {
        viewModelScope.launch {
            prefsStore.resetAppearanceToDefault()
            _syncMessage.value = "Appearance reset to defaults"
        }
    }

    companion object {
        private const val TAG = "OsShellViewModel"
    }
}
