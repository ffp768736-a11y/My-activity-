package com.example.core.widgets

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Work
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.core.data.local.db.PinnedShortcutEntity
import com.example.features.launcher.InstalledAppsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class WebsiteIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

@Immutable
data class InstalledBrowserOption(
    val packageName: String,
    val label: String
)

object PinnedShortcutUtils {

    val WEBSITE_ICONS: List<WebsiteIconOption> = listOf(
        WebsiteIconOption("globe", "Web", Icons.Rounded.Language),
        WebsiteIconOption("ai", "AI", Icons.Rounded.AutoAwesome),
        WebsiteIconOption("bot", "Assistant", Icons.Rounded.SmartToy),
        WebsiteIconOption("brain", "Research", Icons.Rounded.Psychology),
        WebsiteIconOption("code", "Code", Icons.Rounded.Code),
        WebsiteIconOption("terminal", "Console", Icons.Rounded.Terminal),
        WebsiteIconOption("search", "Search", Icons.Rounded.Search),
        WebsiteIconOption("work", "Work", Icons.Rounded.Work),
        WebsiteIconOption("school", "Learn", Icons.Rounded.School),
        WebsiteIconOption("finance", "Finance", Icons.Rounded.AccountBalanceWallet),
        WebsiteIconOption("news", "News", Icons.Rounded.Newspaper),
        WebsiteIconOption("media", "Media", Icons.Rounded.PlayCircle),
        WebsiteIconOption("shop", "Shop", Icons.Rounded.ShoppingBag),
        WebsiteIconOption("tool", "Utility", Icons.Rounded.Build),
        WebsiteIconOption("launch", "Launch", Icons.Rounded.RocketLaunch),
        WebsiteIconOption("bookmark", "Bookmark", Icons.Rounded.Bookmark)
    )

    val ACCENT_SWATCHES: List<String> = listOf(
        "#22D3EE", "#8B5CF6", "#34D399", "#FB7185", "#FBBF24", "#3B82F6", "#10B981", "#F97316"
    )

    fun iconForKey(key: String): ImageVector =
        WEBSITE_ICONS.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.Language

    fun normalizeWebsiteUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isBlank() || trimmed.contains(" ")) return null
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val hostPart = withScheme.substringAfter("://").substringBefore("/")
        if (hostPart.isBlank() || !hostPart.contains(".")) return null
        return withScheme
    }

    fun extractDomainLabel(url: String): String {
        return url.substringAfter("://", url)
            .substringBefore("/")
            .removePrefix("www.")
            .ifBlank { url }
    }

    fun cycleSizeMode(current: String): String = when (current) {
        "COMPACT" -> "MEDIUM"
        "MEDIUM" -> "WIDE"
        else -> "COMPACT"
    }

    fun filterShortcuts(
        items: List<PinnedShortcutEntity>,
        query: String,
        filterTab: String // ALL, PINNED, WEBSITES, APPS
    ): List<PinnedShortcutEntity> {
        val q = query.trim()
        return items
            .asSequence()
            .filter { !it.isHidden }
            .filter { item ->
                when (filterTab) {
                    "PINNED" -> item.isPinned
                    "WEBSITES" -> item.kind == "WEBSITE"
                    "APPS" -> item.kind == "APP"
                    else -> true
                }
            }
            .filter { item ->
                q.isEmpty() ||
                    item.title.contains(q, ignoreCase = true) ||
                    item.url.contains(q, ignoreCase = true) ||
                    item.packageName.contains(q, ignoreCase = true)
            }
            .sortedBy { it.sortOrder }
            .toList()
    }

    fun moveShortcutByDelta(
        allItems: List<PinnedShortcutEntity>,
        id: String,
        delta: Int
    ): List<PinnedShortcutEntity> {
        val sorted = allItems.sortedBy { it.sortOrder }.toMutableList()
        val idx = sorted.indexOfFirst { it.id == id }
        if (idx < 0) return allItems
        val target = (idx + delta).coerceIn(0, sorted.lastIndex)
        if (target == idx) return allItems
        val moved = sorted.removeAt(idx)
        sorted.add(target, moved)
        val now = System.currentTimeMillis()
        return sorted.mapIndexed { index, item -> item.copy(sortOrder = index, updatedAtMillis = now) }
    }

    suspend fun loadInstalledBrowsers(context: Context): List<InstalledBrowserOption> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"))
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        }
        resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
                InstalledBrowserOption(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun loadAppIconBitmap(context: Context, packageName: String): ImageBitmap? {
        if (packageName.isBlank()) return null
        return runCatching {
            val pm = context.packageManager
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            drawableToBitmap(pm.getApplicationIcon(appInfo))?.asImageBitmap()
        }.getOrNull()
    }

    fun openPinnedWebsite(context: Context, shortcut: PinnedShortcutEntity): Boolean {
        val normalized = normalizeWebsiteUrl(shortcut.url) ?: shortcut.url.trim()
        if (normalized.isBlank()) return false
        return openUrl(
            context = context,
            url = normalized,
            preferredPackage = shortcut.browserPackage.ifBlank { shortcut.packageName }
        )
    }

    fun openUrl(context: Context, url: String, preferredPackage: String = ""): Boolean {
        val normalized = normalizeWebsiteUrl(url) ?: url.trim()
        if (normalized.isBlank()) return false
        val uri = Uri.parse(normalized)

        // Try preferred official app or chosen browser package first if configured
        if (preferredPackage.isNotBlank()) {
            val targetedIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage(preferredPackage)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val started = runCatching {
                context.startActivity(targetedIntent)
                true
            }.getOrDefault(false)
            if (started) return true
        }

        // Prefer Android Custom Tabs for fast in-app web browsing
        val customTabsStarted = runCatching {
            val customTabsIntent = androidx.browser.customtabs.CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
            customTabsIntent.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            customTabsIntent.launchUrl(context, uri)
            true
        }.getOrDefault(false)
        if (customTabsStarted) return true

        // Fall back to system default browser / chooser
        return runCatching {
            val fallbackIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallbackIntent)
            true
        }.getOrDefault(false)
    }

    fun launchPinnedApp(context: Context, shortcut: PinnedShortcutEntity): Boolean {
        if (shortcut.packageName.isBlank()) return false
        return InstalledAppsRepository.launchApp(context, shortcut.packageName)
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap? {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val w = (drawable.intrinsicWidth.takeIf { it > 0 } ?: 96).coerceAtMost(144)
        val h = (drawable.intrinsicHeight.takeIf { it > 0 } ?: 96).coerceAtMost(144)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bmp
    }
}
