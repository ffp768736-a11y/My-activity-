package com.example.features.launcher

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings

data class HomeLauncherStatus(
    val isEligibleInManifest: Boolean,
    val isDefaultHome: Boolean,
    val isRoleManagerAvailable: Boolean
)

object HomeRoleManager {

    const val HOME_INTENT_ACTION = Intent.ACTION_MAIN
    val HOME_INTENT_CATEGORIES = listOf(Intent.CATEGORY_HOME, Intent.CATEGORY_DEFAULT)

    fun homeResolutionIntent(): Intent = Intent(HOME_INTENT_ACTION).apply {
        HOME_INTENT_CATEGORIES.forEach { addCategory(it) }
    }

    fun isHomeLauncherEligible(context: Context): Boolean = runCatching {
        val pm = context.packageManager
        val intent = homeResolutionIntent()
        val matches = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        matches.any { it.activityInfo?.packageName == context.packageName }
    }.getOrDefault(false)

    fun isRoleManagerHomeAvailable(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val roleManager = runCatching { context.getSystemService(RoleManager::class.java) }.getOrNull() ?: return false
        return runCatching { roleManager.isRoleAvailable(RoleManager.ROLE_HOME) }.getOrDefault(false)
    }

    fun isDefaultHomeLauncher(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = runCatching { context.getSystemService(RoleManager::class.java) }.getOrNull()
            if (roleManager != null && runCatching { roleManager.isRoleAvailable(RoleManager.ROLE_HOME) }.getOrDefault(false)) {
                return runCatching { roleManager.isRoleHeld(RoleManager.ROLE_HOME) }.getOrDefault(false)
            }
        }
        return runCatching {
            val pm = context.packageManager
            val intent = homeResolutionIntent()
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            resolved?.activityInfo?.packageName == context.packageName
        }.getOrDefault(false)
    }

    fun getStatus(context: Context): HomeLauncherStatus = HomeLauncherStatus(
        isEligibleInManifest = isHomeLauncherEligible(context),
        isDefaultHome = isDefaultHomeLauncher(context),
        isRoleManagerAvailable = isRoleManagerHomeAvailable(context)
    )

    /**
     * Returns the official Android RoleManager intent to request ROLE_HOME,
     * falling back to ACTION_HOME_SETTINGS only if RoleManager cannot provide a resolvable intent.
     */
    fun createRequestHomeRoleIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = runCatching { context.getSystemService(RoleManager::class.java) }.getOrNull()
            if (roleManager != null && runCatching { roleManager.isRoleAvailable(RoleManager.ROLE_HOME) }.getOrDefault(false)) {
                val roleIntent = runCatching {
                    roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                }.getOrNull()
                if (roleIntent != null && runCatching { roleIntent.resolveActivity(context.packageManager) != null }.getOrDefault(true)) {
                    return roleIntent
                }
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }
}
