package com.example.features.launcher

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.data.local.db.AppCollectionEntity
import com.example.core.data.local.db.AppHubEntryEntity
import com.example.core.data.local.db.PersonalOsDatabase
import com.example.core.data.local.db.PinnedShortcutEntity
import com.example.core.data.local.db.SectionLayoutEntity
import com.example.core.widgets.PinnedShortcutUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.util.UUID

data class AppsHubUiState(
    val userId: String = "local_default",
    val managedApps: List<ManagedAppUiItem> = emptyList(),
    val collections: List<AppCollectionEntity> = emptyList(),
    val customShortcuts: List<PinnedShortcutEntity> = emptyList(),
    val prefs: AppsHubPrefs = AppsHubPrefs(),
    val searchQuery: String = "",
    val selectedCategory: String? = null,
    val selectedCollectionId: String? = null,
    val favoritesOnly: Boolean = false
) {
    val pinnedApps: List<ManagedAppUiItem>
        get() = managedApps
            .filter { it.entry.isPinned && !it.entry.isHidden }
            .sortedWith(compareBy<ManagedAppUiItem> { it.entry.sortOrder }.thenBy { it.label.lowercase() })

    val recentApps: List<ManagedAppUiItem>
        get() = managedApps
            .filter { it.isInstalled && !it.entry.isHidden && it.entry.lastOpenedAtMillis > 0L }
            .sortedByDescending { it.entry.lastOpenedAtMillis }
            .take(12)

    val recentMusicApps: List<ManagedAppUiItem>
        get() = managedApps
            .filter { it.isInstalled && !it.entry.isHidden && it.entry.isMusicApp && it.entry.lastOpenedAtMillis > 0L }
            .sortedByDescending { it.entry.lastOpenedAtMillis }

    val quickMusicApps: List<ManagedAppUiItem>
        get() = managedApps
            .filter { it.isInstalled && !it.entry.isHidden && it.entry.isMusicApp }
            .sortedWith(
                compareByDescending<ManagedAppUiItem> { it.entry.isFavorite || it.entry.isPinned }
                    .thenByDescending { it.entry.lastOpenedAtMillis }
                    .thenBy { it.label.lowercase() }
            )

    val hiddenApps: List<ManagedAppUiItem>
        get() = managedApps.filter { it.isInstalled && it.entry.isHidden }

    val unavailableApps: List<ManagedAppUiItem>
        get() = AppsHubLogic.detectUnavailableAppEntries(managedApps)

    val unavailableShortcuts: List<PinnedShortcutEntity>
        get() {
            val installedPkgs = managedApps.filter { it.isInstalled }.map { it.packageName }.toSet()
            return AppsHubLogic.detectUnavailableShortcuts(customShortcuts, installedPkgs)
        }

    val availableCategories: List<String>
        get() = managedApps
            .filter { it.isInstalled && !it.entry.isHidden }
            .map { it.entry.category }
            .distinct()
            .sorted()

    val filteredApps: List<ManagedAppUiItem>
        get() = AppsHubLogic.filterAndSortApps(
            items = managedApps,
            query = searchQuery,
            categoryFilter = selectedCategory,
            collectionIdFilter = selectedCollectionId,
            favoritesOnly = favoritesOnly,
            sortOrder = AppSortOrder.fromKey(prefs.sortOrder),
            includeHidden = false
        )
}

class AppsHubViewModel(
    application: Application,
    private val userId: String
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val db = PersonalOsDatabase.getInstance(appContext)
    private val entryDao = db.appHubEntryDao()
    private val collectionDao = db.appCollectionDao()
    private val shortcutDao = db.pinnedShortcutDao()
    private val layoutDao = db.sectionLayoutDao()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val installedAppsFlow = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    private val searchQueryFlow = MutableStateFlow("")
    private val selectedCategoryFlow = MutableStateFlow<String?>(null)
    private val selectedCollectionFlow = MutableStateFlow<String?>(null)
    private val favoritesOnlyFlow = MutableStateFlow(false)

    private val prefsFlow = layoutDao.observeForSection(userId, "apps_hub_prefs")

    private val baseDataFlow = combine(
        installedAppsFlow,
        entryDao.observeAll(userId),
        collectionDao.observeAll(userId),
        shortcutDao.observeForSection(userId, "apps"),
        prefsFlow
    ) { installed, entries, collections, shortcuts, prefEntity ->
        val parsedPrefs = prefEntity?.layoutJson?.let { raw ->
            runCatching { json.decodeFromString(AppsHubPrefs.serializer(), raw) }.getOrNull()
        } ?: AppsHubPrefs()
        Tuple5(installed, entries, collections, shortcuts, parsedPrefs)
    }

    val uiState: StateFlow<AppsHubUiState> = combine(
        baseDataFlow,
        searchQueryFlow,
        selectedCategoryFlow,
        selectedCollectionFlow,
        favoritesOnlyFlow
    ) { (installed, entries, collections, shortcuts, prefs), query, cat, colId, favOnly ->
        val merged = AppsHubLogic.mergeInstalledWithStored(userId, installed, entries)
        AppsHubUiState(
            userId = userId,
            managedApps = merged,
            collections = collections,
            customShortcuts = shortcuts,
            prefs = prefs,
            searchQuery = query,
            selectedCategory = cat,
            selectedCollectionId = colId,
            favoritesOnly = favOnly
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppsHubUiState(userId = userId)
    )

    fun updateInstalledApps(apps: List<InstalledAppItem>) {
        installedAppsFlow.value = apps
    }

    fun setSearchQuery(q: String) {
        searchQueryFlow.value = q
    }

    fun setCategoryFilter(category: String?) {
        selectedCategoryFlow.value = category
    }

    fun setCollectionFilter(collectionId: String?) {
        selectedCollectionFlow.value = collectionId
    }

    fun setFavoritesOnly(enabled: Boolean) {
        favoritesOnlyFlow.value = enabled
    }

    fun updatePrefs(transform: (AppsHubPrefs) -> AppsHubPrefs) {
        viewModelScope.launch {
            val updated = transform(uiState.value.prefs)
            layoutDao.upsert(
                SectionLayoutEntity(
                    userId = userId,
                    sectionId = "apps_hub_prefs",
                    layoutJson = json.encodeToString(AppsHubPrefs.serializer(), updated),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun launchManagedApp(item: ManagedAppUiItem): Boolean {
        if (!item.isInstalled) return false
        val ok = InstalledAppsRepository.launchApp(appContext, item.packageName)
        if (ok) {
            viewModelScope.launch {
                val now = System.currentTimeMillis()
                entryDao.upsert(
                    item.entry.copy(
                        lastOpenedAtMillis = now,
                        openCount = item.entry.openCount + 1,
                        updatedAtMillis = now
                    )
                )
            }
        }
        return ok
    }

    fun togglePin(item: ManagedAppUiItem) {
        viewModelScope.launch {
            entryDao.upsert(
                item.entry.copy(
                    isPinned = !item.entry.isPinned,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun toggleFavorite(item: ManagedAppUiItem) {
        viewModelScope.launch {
            entryDao.upsert(
                item.entry.copy(
                    isFavorite = !item.entry.isFavorite,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun toggleHidden(item: ManagedAppUiItem) {
        viewModelScope.launch {
            entryDao.upsert(
                item.entry.copy(
                    isHidden = !item.entry.isHidden,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun cycleSizeMode(item: ManagedAppUiItem) {
        viewModelScope.launch {
            entryDao.upsert(
                item.entry.copy(
                    sizeMode = AppsHubLogic.cycleAppSizeMode(item.entry.sizeMode),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun updateCategoryAndCollection(item: ManagedAppUiItem, category: String, collectionId: String) {
        viewModelScope.launch {
            entryDao.upsert(
                item.entry.copy(
                    category = category.ifBlank { item.entry.category },
                    collectionId = collectionId,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun moveAppInList(orderedList: List<ManagedAppUiItem>, packageName: String, delta: Int) {
        val updates = AppsHubLogic.moveAppEntryByDelta(orderedList, packageName, delta)
        if (updates.isNotEmpty()) {
            viewModelScope.launch {
                entryDao.upsertAll(updates)
            }
        }
    }

    fun clearRecentHistory() {
        viewModelScope.launch {
            entryDao.clearRecentHistory(userId)
        }
    }

    fun removeUnavailableEntry(packageName: String) {
        viewModelScope.launch {
            entryDao.deleteById(userId, "${userId}_$packageName")
        }
    }

    fun cleanUpAllUnavailable() {
        viewModelScope.launch {
            uiState.value.unavailableApps.forEach { entryDao.deleteById(userId, it.entry.id) }
            uiState.value.unavailableShortcuts.forEach { shortcutDao.deleteById(userId, it.id) }
        }
    }

    fun saveCollection(
        existing: AppCollectionEntity? = null,
        name: String,
        accentHex: String,
        isPinned: Boolean
    ) {
        val clean = name.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val entity = existing?.copy(
                name = clean,
                accentHex = accentHex,
                isPinned = isPinned,
                updatedAtMillis = now
            ) ?: AppCollectionEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                name = clean,
                accentHex = accentHex,
                isPinned = isPinned,
                sortOrder = uiState.value.collections.size,
                updatedAtMillis = now
            )
            collectionDao.upsert(entity)
        }
    }

    fun deleteCollection(collectionId: String) {
        viewModelScope.launch {
            entryDao.clearCollectionAssignment(userId, collectionId)
            collectionDao.deleteById(userId, collectionId)
            if (selectedCollectionFlow.value == collectionId) {
                selectedCollectionFlow.value = null
            }
        }
    }

    fun saveCustomAppShortcut(
        title: String,
        packageName: String,
        deepLinkUrl: String,
        accentHex: String,
        sizeMode: String
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank() || packageName.isBlank()) return
        val normalizedUrl = deepLinkUrl.trim().let {
            if (it.isBlank()) "" else PinnedShortcutUtils.normalizeWebsiteUrl(it) ?: it
        }
        viewModelScope.launch {
            shortcutDao.upsert(
                PinnedShortcutEntity(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    sectionId = "apps",
                    kind = "APP",
                    title = cleanTitle,
                    url = normalizedUrl,
                    packageName = packageName,
                    accentHex = accentHex,
                    isPinned = true,
                    sizeMode = sizeMode,
                    sortOrder = uiState.value.customShortcuts.size
                )
            )
        }
    }

    fun removeCustomShortcut(id: String) {
        viewModelScope.launch {
            shortcutDao.deleteById(userId, id)
        }
    }

    fun openAppInfoSettings(packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        }
    }
}

private data class Tuple5<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)
