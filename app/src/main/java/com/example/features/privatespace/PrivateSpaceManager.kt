package com.example.features.privatespace

import android.Manifest
import android.app.Activity
import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentSender
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.UserHandle
import android.os.UserManager
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.example.features.launcher.HomeRoleManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Immutable
data class PrivateAppItem(
    val packageName: String,
    val label: String,
    val userHandle: UserHandle,
    val iconBitmap: Bitmap?
)

@Immutable
data class PrivateSpaceUiState(
    val isUnlocked: Boolean = false,
    val isAvailable: Boolean = true,
    val hasPrivateProfile: Boolean = false,
    val profilesCount: Int = 0,
    val privateApps: List<PrivateAppItem> = emptyList(),
    val statusMessage: String? = null
)

sealed interface PrivateSpaceLaunchResult {
    data object UnlockedPromptStarted : PrivateSpaceLaunchResult
    data class LaunchSettingsSender(val intentSender: IntentSender) : PrivateSpaceLaunchResult
    data object RequiresHomeRole : PrivateSpaceLaunchResult
    data object UnsupportedAndroidVersion : PrivateSpaceLaunchResult
    data class Unavailable(val reason: String) : PrivateSpaceLaunchResult
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

class PrivateSpaceManager(private val context: Context) {
    private val _uiState = MutableStateFlow(PrivateSpaceUiState())
    val uiState: StateFlow<PrivateSpaceUiState> = _uiState.asStateFlow()

    private val launcherApps = runCatching {
        context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
    }.getOrNull()

    private val userManager = runCatching {
        context.getSystemService(Context.USER_SERVICE) as? UserManager
    }.getOrNull()

    init {
        refreshProfiles()
    }

    private fun findPrivateProfileAndroid16(la: LauncherApps): UserHandle? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA) return null
        val profiles = la.profiles
        return profiles.firstOrNull { handle ->
            val info = runCatching { la.getLauncherUserInfo(handle) }.getOrNull()
            info?.userType == UserManager.USER_TYPE_PROFILE_PRIVATE
        }
    }

    fun refreshProfiles() {
        val la = launcherApps
        val profiles = if (la != null) {
            runCatching { la.profiles }.getOrNull() ?: emptyList()
        } else {
            emptyList()
        }

        val privateProfile = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA && la != null) {
            runCatching { findPrivateProfileAndroid16(la) }.getOrNull()
        } else {
            null
        }

        val um = userManager
        val isUnlocked = if (privateProfile != null && um != null) {
            runCatching { !um.isQuietModeEnabled(privateProfile) }.getOrDefault(false)
        } else {
            false
        }

        val apps = mutableListOf<PrivateAppItem>()
        if (la != null && privateProfile != null && isUnlocked) {
            val activityList = runCatching { la.getActivityList(null, privateProfile) }.getOrNull() ?: emptyList()
            activityList.forEach { info ->
                runCatching {
                    val pkg = info.applicationInfo.packageName
                    val label = info.label?.toString() ?: pkg
                    val drawable = runCatching { info.getBadgedIcon(0) }.getOrNull()
                    val bitmap = runCatching { drawable?.toBitmap(72, 72, Bitmap.Config.ARGB_8888) }.getOrNull()
                    apps.add(PrivateAppItem(packageName = pkg, label = label, userHandle = privateProfile, iconBitmap = bitmap))
                }
            }
        }

        _uiState.update {
            it.copy(
                isUnlocked = isUnlocked,
                hasPrivateProfile = privateProfile != null,
                profilesCount = profiles.size,
                privateApps = apps,
                isAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA
            )
        }
    }

    fun unlockWithCredential(activity: Activity, onUnlocked: (Boolean) -> Unit) {
        when (val result = resolveNativePrivateSpaceAction(activity)) {
            is PrivateSpaceLaunchResult.UnlockedPromptStarted -> {
                onUnlocked(true)
            }
            is PrivateSpaceLaunchResult.LaunchSettingsSender -> {
                val launched = launchIntentSender(activity, result.intentSender)
                onUnlocked(launched)
            }
            is PrivateSpaceLaunchResult.RequiresHomeRole -> {
                val roleIntent = HomeRoleManager.createRequestHomeRoleIntent(activity)
                runCatching { activity.startActivity(roleIntent) }
                _uiState.update {
                    it.copy(statusMessage = "Set My Activity as default Home app to access Private Space")
                }
                onUnlocked(false)
            }
            is PrivateSpaceLaunchResult.UnsupportedAndroidVersion -> {
                _uiState.update { it.copy(statusMessage = "Private Space integration targets Android 16") }
                onUnlocked(false)
            }
            is PrivateSpaceLaunchResult.Unavailable -> {
                _uiState.update { it.copy(statusMessage = result.reason) }
                onUnlocked(false)
            }
        }
    }

    fun handleUnlockResult(resultCode: Int) {
        refreshProfiles()
    }

    fun lockSpace() {
        val la = launcherApps
        val um = userManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA && la != null && um != null) {
            val privateProfile = runCatching { findPrivateProfileAndroid16(la) }.getOrNull()
            if (privateProfile != null) {
                runCatching { um.requestQuietModeEnabled(true, privateProfile) }
            }
        }
        refreshProfiles()
    }

    fun launchPrivateApp(context: Context, item: PrivateAppItem) {
        val la = launcherApps ?: return
        val activityList = runCatching { la.getActivityList(item.packageName, item.userHandle) }.getOrNull()
        val firstActivity = activityList?.firstOrNull() ?: return
        runCatching {
            la.startMainActivity(firstActivity.componentName, item.userHandle, null, null)
        }
    }

    /**
     * Android 16 (API 36) Private Space integration using official LauncherApps,
     * UserManager, RoleManager (ROLE_HOME), and ACCESS_HIDDEN_PROFILES checks.
     * Fully exception-safe: catches SecurityException, ActivityNotFoundException,
     * SendIntentException, IllegalStateException, and system IPC failures without ever crashing
     * or substituting a generic Settings intent.
     */
    fun resolveNativePrivateSpaceAction(context: Context): PrivateSpaceLaunchResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA) {
            return PrivateSpaceLaunchResult.UnsupportedAndroidVersion
        }
        val la = launcherApps
            ?: return PrivateSpaceLaunchResult.Unavailable("LauncherApps service unavailable on this device.")
        val um = userManager

        val isDefaultHome = HomeRoleManager.isDefaultHomeLauncher(context)
        val hasHiddenProfilePerm = runCatching {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_HIDDEN_PROFILES
            ) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)

        if (!isDefaultHome && !hasHiddenProfilePerm) {
            return PrivateSpaceLaunchResult.RequiresHomeRole
        }

        val privateProfile: UserHandle? = try {
            findPrivateProfileAndroid16(la)
        } catch (_: SecurityException) {
            if (!isDefaultHome) return PrivateSpaceLaunchResult.RequiresHomeRole
            null
        } catch (_: Throwable) {
            null
        }

        if (privateProfile != null && um != null) {
            val isLocked = runCatching { um.isQuietModeEnabled(privateProfile) }.getOrDefault(false)
            if (isLocked) {
                val unlockRequested = try {
                    um.requestQuietModeEnabled(false, privateProfile)
                } catch (_: SecurityException) {
                    if (!isDefaultHome) return PrivateSpaceLaunchResult.RequiresHomeRole
                    false
                } catch (_: Throwable) {
                    false
                }
                if (unlockRequested) {
                    _uiState.update {
                        it.copy(
                            hasPrivateProfile = true,
                            statusMessage = "Authenticate to unlock Android 16 Private Space"
                        )
                    }
                    return PrivateSpaceLaunchResult.UnlockedPromptStarted
                }
            }
        }

        var settingsSecurityError = false
        val settingsSender: IntentSender? = try {
            la.getPrivateSpaceSettingsIntent()
        } catch (_: SecurityException) {
            settingsSecurityError = true
            null
        } catch (_: Throwable) {
            null
        }

        if (settingsSecurityError && !isDefaultHome) {
            return PrivateSpaceLaunchResult.RequiresHomeRole
        }

        if (settingsSender != null) {
            return PrivateSpaceLaunchResult.LaunchSettingsSender(settingsSender)
        }

        if (!isDefaultHome) {
            return PrivateSpaceLaunchResult.RequiresHomeRole
        }

        return PrivateSpaceLaunchResult.Unavailable(
            if (settingsSecurityError) {
                "Android 16 denied Private Space access. Verify Default Home role and system permissions."
            } else {
                "Private Space is not available or restricted by device policy on this Android 16 device."
            }
        )
    }

    fun launchIntentSender(context: Context, intentSender: IntentSender): Boolean {
        val activity = context.findActivity()
        return try {
            if (activity != null) {
                activity.startIntentSenderForResult(intentSender, 9922, null, 0, 0, 0)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
                val opts = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
                    )
                    .toBundle()
                context.startIntentSender(intentSender, null, 0, 0, 0, opts)
            } else {
                context.startIntentSender(intentSender, null, 0, 0, 0)
            }
            true
        } catch (_: IntentSender.SendIntentException) {
            false
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        } catch (_: Throwable) {
            false
        }
    }

    fun openNativePrivateSpace(context: Context) {
        when (val result = resolveNativePrivateSpaceAction(context)) {
            is PrivateSpaceLaunchResult.UnlockedPromptStarted -> Unit
            is PrivateSpaceLaunchResult.LaunchSettingsSender -> {
                if (!launchIntentSender(context, result.intentSender)) {
                    _uiState.update {
                        it.copy(statusMessage = "Unable to launch system Private Space interface on this device.")
                    }
                }
            }
            is PrivateSpaceLaunchResult.RequiresHomeRole -> {
                val roleIntent = HomeRoleManager.createRequestHomeRoleIntent(context).apply {
                    if (context.findActivity() == null) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val launched = runCatching {
                    context.startActivity(roleIntent)
                    true
                }.getOrDefault(false)
                if (!launched) {
                    _uiState.update {
                        it.copy(statusMessage = "Set My Activity as Default Home app to access Private Space.")
                    }
                }
            }
            is PrivateSpaceLaunchResult.UnsupportedAndroidVersion -> {
                _uiState.update { it.copy(statusMessage = "Private Space integration targets Android 16") }
            }
            is PrivateSpaceLaunchResult.Unavailable -> {
                _uiState.update { it.copy(statusMessage = result.reason) }
            }
        }
    }
}
