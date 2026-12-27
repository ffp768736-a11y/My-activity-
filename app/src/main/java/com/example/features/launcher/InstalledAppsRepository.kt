package com.example.features.launcher

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.core.navigation.MainSection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
    val category: String = "Utilities",
    val isMusicApp: Boolean = false,
    val isWorkProfile: Boolean = false,
    val userSerialNumber: Long = 0L,
    val activityClassName: String = "",
    val isProfilePaused: Boolean = false
)

object WorkShortcutCodec {
    private const val PREFIX = "work://"

    fun encode(userSerialNumber: Long, activityClassName: String): String =
        "$PREFIX$userSerialNumber/$activityClassName"

    fun decode(providerClass: String): Pair<Long, String>? {
        if (!providerClass.startsWith(PREFIX)) return null
        val rest = providerClass.removePrefix(PREFIX)
        val slash = rest.indexOf('/')
        if (slash <= 0) return null
        val serial = rest.substring(0, slash).toLongOrNull() ?: return null
        val cls = rest.substring(slash + 1)
        return if (cls.isNotBlank()) serial to cls else null
    }
}

fun filterAppsAndSections(
    apps: List<InstalledAppItem>,
    query: String
): Pair<List<MainSection>, List<InstalledAppItem>> {
    val clean = query.trim().lowercase()
    if (clean.isBlank()) return emptyList<MainSection>() to apps
    val matchedSections = MainSection.entries.filter {
        it.label.lowercase().contains(clean) || it.key.lowercase().contains(clean)
    }
    val matchedApps = apps.filter {
        it.label.lowercase().contains(clean) || it.packageName.lowercase().contains(clean)
    }
    return matchedSections to matchedApps
}

object InstalledAppsRepository {

    private val KNOWN_MUSIC_PACKAGES = setOf(
        "com.google.android.apps.youtube.music",
        "com.jio.media.jiobeats",
        "com.spotify.music",
        "com.spotify.lite",
        "com.apple.android.music",
        "com.amazon.mp3",
        "com.soundcloud.android",
        "com.gaana",
        "com.bsbportal.music",
        "com.hungama.myplay.activity",
        "org.videolan.vlc",
        "in.krosbits.musicolet",
        "com.maxmpz.audioplayer",
        "com.audible.application",
        "deezer.android.app",
        "com.aspiro.tidal",
        "au.com.shiftyjelly.pocketcasts",
        "code.name.monkey.retromusic",
        "com.piyush.music",
        "com.bandcamp.android",
        "com.google.android.youtube",
        "com.shazam.android"
    )

    private val MUSIC_KEYWORDS = listOf(
        "music", "audio", "saavn", "spotify", "soundcloud", "gaana", "wynk",
        "musicolet", "poweramp", "vlc", "podcast", "radio", "fm", "mp3",
        "player", "equalizer", "beat", "song", "tune", "deezer", "tidal", "shazam"
    )

    fun isMusicPackageOrLabel(packageName: String, label: String): Boolean {
        val pkgLower = packageName.lowercase()
        if (KNOWN_MUSIC_PACKAGES.contains(pkgLower)) return true
        val lblLower = label.lowercase()
        // Exclude pure video/camera players when they aren't audio/music unless vlc/youtube
        return MUSIC_KEYWORDS.any { kw ->
            (pkgLower.contains(kw) || lblLower.contains(kw)) &&
                !pkgLower.contains("android.providers") &&
                !pkgLower.contains("camera")
        }
    }

    fun inferAppCategory(packageName: String, label: String, systemCategory: Int = -1): String {
        if (isMusicPackageOrLabel(packageName, label)) return "Music & Audio"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (systemCategory) {
                ApplicationInfo.CATEGORY_AUDIO -> return "Music & Audio"
                ApplicationInfo.CATEGORY_VIDEO -> return "Media & Video"
                ApplicationInfo.CATEGORY_GAME -> return "Games"
                ApplicationInfo.CATEGORY_SOCIAL -> return "Social"
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return "Productivity"
                ApplicationInfo.CATEGORY_MAPS -> return "Maps & Travel"
                ApplicationInfo.CATEGORY_NEWS -> return "News & Reading"
                ApplicationInfo.CATEGORY_IMAGE -> return "Photo & Design"
            }
        }
        val combined = "${packageName.lowercase()} ${label.lowercase()}"
        return when {
            combined.contains("chatgpt") || combined.contains("gemini") || combined.contains("claude") ||
                combined.contains("perplexity") || combined.contains("deepseek") || combined.contains("copilot") -> "AI & Assistants"
            combined.contains("whatsapp") || combined.contains("telegram") || combined.contains("instagram") ||
                combined.contains("discord") || combined.contains("messenger") || combined.contains("snapchat") ||
                combined.contains("twitter") || combined.contains("reddit") -> "Social"
            combined.contains("pay") || combined.contains("bank") || combined.contains("upi") ||
                combined.contains("finance") || combined.contains("wallet") || combined.contains("phonepe") ||
                combined.contains("gpay") || combined.contains("paytm") -> "Finance"
            combined.contains("chrome") || combined.contains("browser") || combined.contains("firefox") ||
                combined.contains("brave") || combined.contains("edge") || combined.contains("opera") -> "Browsers"
            combined.contains("docs") || combined.contains("sheets") || combined.contains("notes") ||
                combined.contains("calendar") || combined.contains("notion") || combined.contains("drive") ||
                combined.contains("mail") || combined.contains("gmail") -> "Productivity"
            combined.contains("netflix") || combined.contains("prime") || combined.contains("hotstar") ||
                combined.contains("gallery") || combined.contains("photos") || combined.contains("camera") -> "Media & Video"
            else -> "Utilities"
        }
    }

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        if (packageName.isBlank()) return false
        val pm = context.packageManager
        if (pm.getLaunchIntentForPackage(packageName) != null) return true
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            true
        }.getOrDefault(false)
    }

    suspend fun loadLaunchableApps(context: Context): List<InstalledAppItem> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val myPackage = context.packageName
        resolveInfos
            .asSequence()
            .filter { it.activityInfo?.packageName != null && it.activityInfo.packageName != myPackage }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
                val sysCat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    info.activityInfo.applicationInfo?.category ?: -1
                } else -1
                val isMusic = isMusicPackageOrLabel(pkg, label) ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && sysCat == ApplicationInfo.CATEGORY_AUDIO)
                val cat = inferAppCategory(pkg, label, sysCat)
                val iconBmp = runCatching {
                    drawableToBitmap(info.loadIcon(pm))?.asImageBitmap()
                }.getOrNull()
                InstalledAppItem(
                    packageName = pkg,
                    label = label,
                    icon = iconBmp,
                    category = cat,
                    isMusicApp = isMusic
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun launchApp(context: Context, packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun isPrivateSpaceProfile(userManager: android.os.UserManager, launcherApps: android.content.pm.LauncherApps, handle: android.os.UserHandle): Boolean {
        if (Build.VERSION.SDK_INT >= 35) {
            return runCatching {
                val userInfo = launcherApps.getLauncherUserInfo(handle)
                userInfo?.userType == android.os.UserManager.USER_TYPE_PROFILE_PRIVATE
            }.getOrDefault(false)
        }
        return false
    }

    private fun isManagedWorkProfile(launcherApps: android.content.pm.LauncherApps, handle: android.os.UserHandle, myHandle: android.os.UserHandle): Boolean {
        if (handle == myHandle) return false
        if (Build.VERSION.SDK_INT >= 35) {
            val userType = runCatching { launcherApps.getLauncherUserInfo(handle)?.userType }.getOrNull()
            if (userType == android.os.UserManager.USER_TYPE_PROFILE_MANAGED) return true
            if (userType == android.os.UserManager.USER_TYPE_PROFILE_PRIVATE) return false
        }
        return true
    }

    /**
     * Loads eligible Personal Profile AND Work (Managed) Profile launchable apps using LauncherApps.
     * Private Space profiles (Android 15+) are excluded so they remain isolated in Private Space.
     */
    suspend fun loadAllProfileApps(context: Context): List<InstalledAppItem> = withContext(Dispatchers.IO) {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? android.content.pm.LauncherApps
        val userManager = context.getSystemService(Context.USER_SERVICE) as? android.os.UserManager
        if (launcherApps == null || userManager == null) {
            return@withContext loadLaunchableApps(context)
        }

        val myHandle = android.os.Process.myUserHandle()
        val myPackage = context.packageName
        val results = mutableListOf<InstalledAppItem>()
        val seenKeys = mutableSetOf<String>()

        val profiles = runCatching { launcherApps.profiles }.getOrDefault(listOf(myHandle))
        profiles.forEach { handle ->
            if (isPrivateSpaceProfile(userManager, launcherApps, handle)) return@forEach
            val isWork = isManagedWorkProfile(launcherApps, handle, myHandle)
            val serial = runCatching { userManager.getSerialNumberForUser(handle) }.getOrDefault(0L)
            val isPaused = isWork && runCatching { userManager.isQuietModeEnabled(handle) }.getOrDefault(false)

            val activities = runCatching { launcherApps.getActivityList(null, handle) }.getOrDefault(emptyList())
            activities.forEach { info ->
                val pkg = info.applicationInfo?.packageName ?: info.componentName.packageName
                if (pkg.isBlank() || pkg == myPackage) return@forEach
                val cls = info.componentName.className
                val uniqueKey = "${serial}_$pkg"
                if (!seenKeys.add(uniqueKey)) return@forEach

                val label = runCatching { info.label?.toString().orEmpty() }.getOrDefault(pkg).ifBlank { pkg }
                val sysCat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    info.applicationInfo?.category ?: -1
                } else -1
                val isMusic = isMusicPackageOrLabel(pkg, label) ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && sysCat == ApplicationInfo.CATEGORY_AUDIO)
                val cat = inferAppCategory(pkg, label, sysCat)
                val iconBmp = runCatching {
                    drawableToBitmap(info.getBadgedIcon(0))?.asImageBitmap()
                }.getOrNull()

                results.add(
                    InstalledAppItem(
                        packageName = pkg,
                        label = label,
                        icon = iconBmp,
                        category = cat,
                        isMusicApp = isMusic,
                        isWorkProfile = isWork,
                        userSerialNumber = serial,
                        activityClassName = cls,
                        isProfilePaused = isPaused
                    )
                )
            }
        }

        if (results.isEmpty()) {
            loadLaunchableApps(context)
        } else {
            results.sortedWith(compareBy<InstalledAppItem> { it.label.lowercase() }.thenBy { it.isWorkProfile })
        }
    }

    fun isWorkAppInstalled(context: Context, packageName: String, userSerialNumber: Long): Boolean {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? android.content.pm.LauncherApps ?: return false
        val userManager = context.getSystemService(Context.USER_SERVICE) as? android.os.UserManager ?: return false
        val handle = runCatching { userManager.getUserForSerialNumber(userSerialNumber) }.getOrNull() ?: return false
        return runCatching {
            launcherApps.getActivityList(packageName, handle).isNotEmpty()
        }.getOrDefault(false)
    }

    fun loadWorkAppIcon(context: Context, packageName: String, userSerialNumber: Long): ImageBitmap? {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? android.content.pm.LauncherApps ?: return null
        val userManager = context.getSystemService(Context.USER_SERVICE) as? android.os.UserManager ?: return null
        val handle = runCatching { userManager.getUserForSerialNumber(userSerialNumber) }.getOrNull() ?: return null
        return runCatching {
            val info = launcherApps.getActivityList(packageName, handle).firstOrNull() ?: return null
            drawableToBitmap(info.getBadgedIcon(0))?.asImageBitmap()
        }.getOrNull()
    }

    fun launchProfileApp(
        context: Context,
        packageName: String,
        activityClassName: String,
        userSerialNumber: Long
    ): Pair<Boolean, String?> {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? android.content.pm.LauncherApps
            ?: return false to "LauncherApps service unavailable on this device."
        val userManager = context.getSystemService(Context.USER_SERVICE) as? android.os.UserManager
            ?: return false to "UserManager unavailable."
        val handle = runCatching { userManager.getUserForSerialNumber(userSerialNumber) }.getOrNull()
            ?: return false to "Work Profile is no longer available on this device."
        val isPaused = runCatching { userManager.isQuietModeEnabled(handle) }.getOrDefault(false)
        if (isPaused) {
            return false to "Work Profile is paused. Turn on Work apps in Quick Settings to launch."
        }
        val targetComponent = if (activityClassName.isNotBlank()) {
            android.content.ComponentName(packageName, activityClassName)
        } else {
            runCatching { launcherApps.getActivityList(packageName, handle).firstOrNull()?.componentName }.getOrNull()
        } ?: return false to "App activity not found in Work Profile."

        return runCatching {
            launcherApps.startMainActivity(targetComponent, handle, null, null)
            true to null
        }.getOrElse { err ->
            false to (err.localizedMessage ?: "Unable to launch Work Profile app.")
        }
    }

    suspend fun recordAppOpenInRoom(
        context: Context,
        userId: String,
        packageName: String,
        fallbackLabel: String = ""
    ) = withContext(Dispatchers.IO) {
        if (packageName.isBlank() || userId.isBlank()) return@withContext
        val db = com.example.core.data.local.db.PersonalOsDatabase.getInstance(context)
        val dao = db.appHubEntryDao()
        val existing = dao.getByPackage(userId, packageName)
        val now = System.currentTimeMillis()
        if (existing != null) {
            dao.upsert(
                existing.copy(
                    lastOpenedAtMillis = now,
                    openCount = existing.openCount + 1,
                    updatedAtMillis = now
                )
            )
        } else {
            val label = runCatching {
                val pm = context.packageManager
                val ai = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(packageName, 0)
                }
                pm.getApplicationLabel(ai).toString()
            }.getOrDefault(fallbackLabel.ifBlank { packageName })
            dao.upsert(
                com.example.core.data.local.db.AppHubEntryEntity(
                    id = "${userId}_$packageName",
                    userId = userId,
                    packageName = packageName,
                    cachedLabel = label,
                    category = inferAppCategory(packageName, label),
                    isMusicApp = isMusicPackageOrLabel(packageName, label),
                    lastOpenedAtMillis = now,
                    openCount = 1,
                    updatedAtMillis = now
                )
            )
        }
    }

    @SuppressLint("WrongConstant", "PrivateApi")
    fun expandNotificationShade(context: Context): Boolean {
        return try {
            val statusBarService = context.getSystemService("statusbar") ?: return false
            val statusBarManager = Class.forName("android.app.StatusBarManager")
            val method = runCatching { statusBarManager.getMethod("expandNotificationsPanel") }
                .getOrElse { statusBarManager.getMethod("expandSettingsPanel") }
            method.invoke(statusBarService)
            true
        } catch (e: Exception) {
            Log.w("LauncherShade", "Unable to expand notification shade on this ROM: ${e.message}")
            false
        }
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap? {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
        val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
        val targetW = width.coerceAtMost(128)
        val targetH = height.coerceAtMost(128)
        val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
