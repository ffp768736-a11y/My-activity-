package com.example.core.navigation.dock

import com.example.core.navigation.DockBorderMode
import com.example.core.navigation.DockIconRenderStyle
import com.example.core.navigation.DockProfile
import com.example.core.navigation.DockShapeType
import com.example.core.navigation.DockThemeMode
import com.example.core.navigation.LiquidBarConfig
import com.example.core.navigation.LiquidBarConfigSnapshot
import com.example.core.navigation.LiquidBarIconStyle
import com.example.core.navigation.LiquidBarPosition
import com.example.core.navigation.LiquidGlassBarStyle
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class DockProfileExportBundle(
    val exportVersion: Int = 1,
    val profileName: String,
    val snapshot: LiquidBarConfigSnapshot
)

object DockProfileManager {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    val BUILT_IN_PROFILES: List<DockProfile> = listOf(
        DockProfile(
            id = "neon_rgb",
            name = "Neon RGB",
            isBuiltIn = true,
            configSnapshot = LiquidBarConfigSnapshot(
                dockShape = DockShapeType.CAPSULE,
                glassStyle = LiquidGlassBarStyle.NEON_LIQUID,
                dockThemeMode = DockThemeMode.DARK,
                transparency = 0.88f,
                blurIntensity = 0.78f,
                primaryColorHex = "#00F5FF",
                secondaryColorHex = "#8B5CF6",
                glowIntensity = 0.85f,
                borderMode = DockBorderMode.RAINBOW_FLOW,
                borderThicknessDp = 1.6f,
                borderOpacity = 0.90f,
                borderGlowRadiusDp = 12f,
                borderAnimationSpeed = 1.1f,
                borderPrimaryHex = "#00F5FF",
                borderSecondaryHex = "#8B5CF6"
            )
        ),
        DockProfile(
            id = "minimal_bw",
            name = "Minimal B&W",
            isBuiltIn = true,
            configSnapshot = LiquidBarConfigSnapshot(
                dockShape = DockShapeType.ROUNDED_RECTANGLE,
                glassStyle = LiquidGlassBarStyle.OBSIDIAN_MIRROR,
                dockThemeMode = DockThemeMode.MINIMAL_BW,
                transparency = 0.94f,
                blurIntensity = 0.35f,
                useGradientFill = false,
                primaryColorHex = "#F8FAFC",
                secondaryColorHex = "#94A3B8",
                glowIntensity = 0.10f,
                borderMode = DockBorderMode.SINGLE,
                borderThicknessDp = 0.9f,
                borderOpacity = 0.45f,
                borderGlowRadiusDp = 0f,
                borderPrimaryHex = "#94A3B8",
                borderSecondaryHex = "#475569",
                iconRenderStyle = DockIconRenderStyle.MONOCHROME,
                launcherVisualizerEnabled = false
            )
        ),
        DockProfile(
            id = "transparent_glass",
            name = "Transparent Glass",
            isBuiltIn = true,
            configSnapshot = LiquidBarConfigSnapshot(
                dockShape = DockShapeType.FLOATING_ISLAND,
                glassStyle = LiquidGlassBarStyle.CRYSTAL_FROST,
                dockThemeMode = DockThemeMode.SYSTEM,
                transparency = 0.56f,
                blurIntensity = 0.92f,
                primaryColorHex = "#38BDF8",
                secondaryColorHex = "#A78BFA",
                glowIntensity = 0.42f,
                borderMode = DockBorderMode.DUAL_GRADIENT,
                borderThicknessDp = 1.1f,
                borderOpacity = 0.72f,
                borderGlowRadiusDp = 6f,
                refractionEnabled = true
            )
        ),
        DockProfile(
            id = "music_reactive",
            name = "Music Reactive",
            isBuiltIn = true,
            configSnapshot = LiquidBarConfigSnapshot(
                dockShape = DockShapeType.CURVED_DOCK,
                glassStyle = LiquidGlassBarStyle.AURORA_PRISM,
                dockThemeMode = DockThemeMode.DARK,
                transparency = 0.86f,
                blurIntensity = 0.80f,
                primaryColorHex = "#EC4899",
                secondaryColorHex = "#00F5FF",
                glowIntensity = 1.05f,
                borderMode = DockBorderMode.MUSIC_REACTIVE,
                borderThicknessDp = 1.8f,
                borderOpacity = 0.95f,
                borderGlowRadiusDp = 16f,
                launcherVisualizerEnabled = true,
                musicEffectModes = listOf("BORDER_PULSE", "BAR_WAVE", "ALBUM_GLOW", "BEAT_RIPPLE"),
                albumArtPaletteSync = true
            )
        )
    )

    fun allProfiles(config: LiquidBarConfig): List<DockProfile> =
        BUILT_IN_PROFILES + config.customProfiles

    fun findProfile(config: LiquidBarConfig, id: String): DockProfile? =
        allProfiles(config).firstOrNull { it.id == id }

    fun createCustomProfile(config: LiquidBarConfig, name: String): LiquidBarConfig {
        val clean = name.trim().ifBlank { "Custom ${config.customProfiles.size + 1}" }
        val profile = DockProfile(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = clean,
            isBuiltIn = false,
            configSnapshot = config.toSnapshot()
        )
        return config.copy(
            activeProfileId = profile.id,
            customProfiles = config.customProfiles + profile
        )
    }

    fun duplicateProfile(config: LiquidBarConfig, sourceId: String): LiquidBarConfig {
        val src = findProfile(config, sourceId) ?: return config
        val copyProfile = DockProfile(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = "${src.name} Copy",
            isBuiltIn = false,
            configSnapshot = src.configSnapshot
        )
        return config.copy(
            activeProfileId = copyProfile.id,
            customProfiles = config.customProfiles + copyProfile
        ).applySnapshot(copyProfile.configSnapshot, copyProfile.id)
    }

    fun renameCustomProfile(config: LiquidBarConfig, profileId: String, newName: String): LiquidBarConfig {
        val clean = newName.trim()
        if (clean.isEmpty()) return config
        return config.copy(
            customProfiles = config.customProfiles.map {
                if (it.id == profileId && !it.isBuiltIn) it.copy(name = clean) else it
            }
        )
    }

    fun deleteCustomProfile(config: LiquidBarConfig, profileId: String): Pair<LiquidBarConfig, DockProfile?> {
        val deleted = config.customProfiles.firstOrNull { it.id == profileId && !it.isBuiltIn }
            ?: return config to null
        val remaining = config.customProfiles.filterNot { it.id == profileId }
        val nextActive = if (config.activeProfileId == profileId) "neon_rgb" else config.activeProfileId
        return config.copy(customProfiles = remaining, activeProfileId = nextActive) to deleted
    }

    fun restoreDeletedProfile(config: LiquidBarConfig, profile: DockProfile): LiquidBarConfig {
        if (config.customProfiles.any { it.id == profile.id }) return config
        return config.copy(customProfiles = config.customProfiles + profile)
    }

    fun activateProfile(
        config: LiquidBarConfig,
        profileId: String,
        isManualUserChoice: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): LiquidBarConfig {
        val target = findProfile(config, profileId) ?: return config
        val overrideUntil = if (isManualUserChoice) nowMs + 30 * 60_000L else config.manualProfileOverrideUntilMs
        return config
            .applySnapshot(target.configSnapshot, target.id)
            .copy(manualProfileOverrideUntilMs = overrideUntil)
    }

    /**
     * Smart Auto-Switch picks Music Reactive / Dark / Light profile only when enabled AND
     * no recent manual user override is active.
     */
    fun resolveAutoSwitchedProfileId(
        config: LiquidBarConfig,
        isMusicPlaying: Boolean,
        systemIsDark: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): String? {
        if (!config.smartAutoSwitchEnabled) return null
        if (nowMs < config.manualProfileOverrideUntilMs) return null
        val targetId = when {
            isMusicPlaying -> config.autoSwitchMusicProfileId
            systemIsDark -> config.autoSwitchDarkProfileId
            else -> config.autoSwitchLightProfileId
        }
        return if (targetId.isNotBlank() && targetId != config.activeProfileId && findProfile(config, targetId) != null) {
            targetId
        } else null
    }

    fun exportProfileToJson(config: LiquidBarConfig): String {
        val activeName = findProfile(config, config.activeProfileId)?.name ?: "Custom Export"
        val bundle = DockProfileExportBundle(
            exportVersion = 1,
            profileName = activeName,
            snapshot = config.toSnapshot()
        )
        return json.encodeToString(DockProfileExportBundle.serializer(), bundle)
    }

    fun importProfileFromJson(config: LiquidBarConfig, rawJson: String): Result<Pair<LiquidBarConfig, DockProfile>> {
        return runCatching {
            val bundle = json.decodeFromString(DockProfileExportBundle.serializer(), rawJson)
            val imported = DockProfile(
                id = "imported_${UUID.randomUUID().toString().take(8)}",
                name = bundle.profileName.trim().ifBlank { "Imported Profile" },
                isBuiltIn = false,
                configSnapshot = bundle.snapshot
            )
            val updated = config
                .copy(customProfiles = config.customProfiles + imported)
                .applySnapshot(imported.configSnapshot, imported.id)
            updated to imported
        }
    }
}
