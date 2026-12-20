package com.example.features.launcher

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import com.example.core.data.local.db.AppHubEntryEntity
import com.example.core.data.local.db.PinnedShortcutEntity
import kotlinx.serialization.Serializable

enum class AppSortOrder(val key: String, val label: String) {
    ALPHA_ASC("ALPHA_ASC", "A–Z"),
    ALPHA_DESC("ALPHA_DESC", "Z–A"),
    RECENT("RECENT", "Recent"),
    CUSTOM("CUSTOM", "Custom Order");

    companion object {
        fun fromKey(key: String): AppSortOrder =
            entries.firstOrNull { it.key == key } ?: ALPHA_ASC
    }
}

@Serializable
@Immutable
data class AppsHubPrefs(
    val sortOrder: String = "ALPHA_ASC",
    val showMiniPlayer: Boolean = true,
    val gridColumns: Int = 3
)

@Immutable
data class ManagedAppUiItem(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
    val entry: AppHubEntryEntity,
    val isInstalled: Boolean
)

object AppsHubLogic {

    val DEFAULT_CATEGORIES = listOf(
        "Music & Audio",
        "AI & Assistants",
        "Productivity",
        "Social",
        "Finance",
        "Media & Video",
        "Browsers",
        "Games",
        "Maps & Travel",
        "News & Reading",
        "Photo & Design",
        "Utilities"
    )

    fun mergeInstalledWithStored(
        userId: String,
        installedApps: List<InstalledAppItem>,
        storedEntries: List<AppHubEntryEntity>
    ): List<ManagedAppUiItem> {
        val storedByPkg = storedEntries.associateBy { it.packageName }
        val installedByPkg = installedApps.associateBy { it.packageName }
        val maxSort = (storedEntries.maxOfOrNull { it.sortOrder } ?: -1)

        var nextOrder = maxSort + 1
        val mergedInstalled = installedApps.map { app ->
            val existing = storedByPkg[app.packageName]
            val entry = if (existing != null) {
                existing.copy(
                    cachedLabel = app.label,
                    isMusicApp = existing.isMusicApp || app.isMusicApp
                )
            } else {
                AppHubEntryEntity(
                    id = "${userId}_${app.packageName}",
                    userId = userId,
                    packageName = app.packageName,
                    cachedLabel = app.label,
                    category = app.category,
                    isMusicApp = app.isMusicApp,
                    sortOrder = nextOrder++
                )
            }
            ManagedAppUiItem(
                packageName = app.packageName,
                label = app.label,
                icon = app.icon,
                entry = entry,
                isInstalled = true
            )
        }

        // Preserve any user-pinned / favorite / collection-assigned / recent apps that were uninstalled
        val uninstalledTracked = storedEntries
            .filter { entry ->
                !installedByPkg.containsKey(entry.packageName) &&
                    (entry.isPinned || entry.isFavorite || entry.collectionId.isNotBlank() || entry.lastOpenedAtMillis > 0L)
            }
            .map { entry ->
                ManagedAppUiItem(
                    packageName = entry.packageName,
                    label = entry.cachedLabel.ifBlank { entry.packageName },
                    icon = null,
                    entry = entry,
                    isInstalled = false
                )
            }

        return mergedInstalled + uninstalledTracked
    }

    fun detectUnavailableAppEntries(
        items: List<ManagedAppUiItem>
    ): List<ManagedAppUiItem> = items.filter { !it.isInstalled }

    fun detectUnavailableShortcuts(
        shortcuts: List<PinnedShortcutEntity>,
        installedPackages: Set<String>
    ): List<PinnedShortcutEntity> {
        if (installedPackages.isEmpty()) return emptyList()
        return shortcuts.filter { sc ->
            sc.kind == "APP" && sc.packageName.isNotBlank() && !installedPackages.contains(sc.packageName)
        }
    }

    fun filterAndSortApps(
        items: List<ManagedAppUiItem>,
        query: String,
        categoryFilter: String?,
        collectionIdFilter: String?,
        favoritesOnly: Boolean,
        sortOrder: AppSortOrder,
        includeHidden: Boolean = false
    ): List<ManagedAppUiItem> {
        val q = query.trim().lowercase()
        val filtered = items.asSequence()
            .filter { it.isInstalled }
            .filter { includeHidden || !it.entry.isHidden }
            .filter { !favoritesOnly || it.entry.isFavorite }
            .filter { categoryFilter == null || it.entry.category.equals(categoryFilter, ignoreCase = true) }
            .filter { collectionIdFilter == null || it.entry.collectionId == collectionIdFilter }
            .filter { item ->
                q.isBlank() ||
                    item.label.lowercase().contains(q) ||
                    item.packageName.lowercase().contains(q) ||
                    item.entry.category.lowercase().contains(q)
            }

        val comparator = when (sortOrder) {
            AppSortOrder.ALPHA_ASC -> compareBy<ManagedAppUiItem> { it.label.lowercase() }
            AppSortOrder.ALPHA_DESC -> compareByDescending<ManagedAppUiItem> { it.label.lowercase() }
            AppSortOrder.RECENT -> compareByDescending<ManagedAppUiItem> { it.entry.lastOpenedAtMillis }
                .thenBy { it.label.lowercase() }
            AppSortOrder.CUSTOM -> compareBy<ManagedAppUiItem> { it.entry.sortOrder }
                .thenBy { it.label.lowercase() }
        }
        return filtered.sortedWith(comparator).toList()
    }

    fun moveAppEntryByDelta(
        orderedList: List<ManagedAppUiItem>,
        packageName: String,
        delta: Int
    ): List<AppHubEntryEntity> {
        val mutable = orderedList.toMutableList()
        val idx = mutable.indexOfFirst { it.packageName == packageName }
        if (idx < 0) return emptyList()
        val target = (idx + delta).coerceIn(0, mutable.lastIndex)
        if (target == idx) return emptyList()
        val moved = mutable.removeAt(idx)
        mutable.add(target, moved)
        val now = System.currentTimeMillis()
        return mutable.mapIndexed { i, item ->
            item.entry.copy(sortOrder = i, updatedAtMillis = now)
        }
    }

    fun cycleAppSizeMode(current: String): String = when (current) {
        "COMPACT" -> "MEDIUM"
        "MEDIUM" -> "WIDE"
        else -> "COMPACT"
    }
}
