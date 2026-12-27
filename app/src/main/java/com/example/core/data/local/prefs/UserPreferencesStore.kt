package com.example.core.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.designsystem.LiquidGlassConfig
import com.example.core.feedback.FeedbackConfig
import com.example.core.navigation.LiquidBarConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.personalOsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "my_activity_preferences"
)

data class ClockPreferences(
    val style: String = "GLASS", // MINIMAL, LARGE, ELEGANT, NEON, GLASS, DATE_TIME
    val colorHex: String = "#22D3EE",
    val scale: Float = 1.0f
)

data class BannerPreferences(
    val enabled: Boolean = true,
    val durationMode: String = "MEDIUM", // SHORT, MEDIUM, LONG, CUSTOM
    val customDurationMs: Long = 2600L
) {
    fun resolvedDurationMs(): Long = when (durationMode.uppercase()) {
        "SHORT" -> 1500L
        "LONG" -> 4500L
        "CUSTOM" -> customDurationMs.coerceIn(1000L, 10000L)
        else -> 2600L
    }
}

data class AppUserPreferences(
    val appearance: LiquidGlassConfig = LiquidGlassConfig(),
    val feedback: FeedbackConfig = FeedbackConfig(),
    val navBar: LiquidBarConfig = LiquidBarConfig(),
    val clock: ClockPreferences = ClockPreferences(),
    val banners: BannerPreferences = BannerPreferences(),
    val cardDensityMode: String = "COMPACT",
    val recentAiThoughts: List<String> = emptyList(),
    val customFieldsSchemas: Map<String, List<String>> = emptyMap()
)

class UserPreferencesStore(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PRESET_NAME = stringPreferencesKey("preset_name")
        val APPEARANCE_JSON = stringPreferencesKey("appearance_config_json")
        val CARD_TRANSPARENCY = floatPreferencesKey("card_transparency")
        val BLUR_INTENSITY = floatPreferencesKey("blur_intensity")
        val BACKGROUND_DARKNESS = floatPreferencesKey("background_darkness")
        val BORDER_THICKNESS = floatPreferencesKey("border_thickness")
        val CORNER_RADIUS = floatPreferencesKey("corner_radius")
        val GLOW_INTENSITY = floatPreferencesKey("glow_intensity")
        val ACCENT_HEX = stringPreferencesKey("accent_hex")
        val SECONDARY_HEX = stringPreferencesKey("secondary_hex")
        val ANIMATION_SPEED = floatPreferencesKey("animation_speed")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")

        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val HAPTIC_INTENSITY = floatPreferencesKey("haptic_intensity")
        val HAPTIC_STYLE = stringPreferencesKey("haptic_style")
        val CLICK_SOUNDS_ENABLED = booleanPreferencesKey("click_sounds_enabled")
        val CLICK_SOUND_VOLUME = floatPreferencesKey("click_sound_volume")
        val CLICK_SOUND_STYLE = stringPreferencesKey("click_sound_style")

        val AUTO_HIDE_BAR = booleanPreferencesKey("auto_hide_bar")
        val CONTEXTUAL_ROW = booleanPreferencesKey("contextual_row")
        val LAST_SECTION = stringPreferencesKey("last_section")
        val LIQUID_BAR_CONFIG_JSON = stringPreferencesKey("liquid_bar_config_json")

        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val CLOCK_COLOR = stringPreferencesKey("clock_color")
        val CLOCK_SCALE = floatPreferencesKey("clock_scale")

        val RECENT_AI_THOUGHTS = stringPreferencesKey("recent_ai_thoughts")
        val ACTIVITY_CUSTOM_FIELDS_JSON = stringPreferencesKey("activity_custom_fields_json")

        val BANNER_ENABLED = booleanPreferencesKey("banner_enabled")
        val BANNER_DURATION_MODE = stringPreferencesKey("banner_duration_mode")
        val BANNER_CUSTOM_DURATION_MS = longPreferencesKey("banner_custom_duration_ms")
        val CARD_DENSITY_MODE = stringPreferencesKey("card_density_mode")
    }

    val preferencesFlow: Flow<AppUserPreferences> = context.personalOsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            AppUserPreferences(
                appearance = decodeAppearance(prefs),
                feedback = FeedbackConfig(
                    hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                    hapticIntensity = prefs[Keys.HAPTIC_INTENSITY] ?: 0.7f,
                    hapticStyle = prefs[Keys.HAPTIC_STYLE] ?: "CRISP",
                    clickSoundsEnabled = prefs[Keys.CLICK_SOUNDS_ENABLED] ?: false,
                    clickSoundVolume = prefs[Keys.CLICK_SOUND_VOLUME] ?: 0.5f,
                    clickSoundStyle = prefs[Keys.CLICK_SOUND_STYLE] ?: "GLASS"
                ),
                navBar = decodeLiquidBarConfig(prefs),
                clock = ClockPreferences(
                    style = prefs[Keys.CLOCK_STYLE] ?: "GLASS",
                    colorHex = prefs[Keys.CLOCK_COLOR] ?: "#22D3EE",
                    scale = prefs[Keys.CLOCK_SCALE] ?: 1.0f
                ),
                banners = BannerPreferences(
                    enabled = prefs[Keys.BANNER_ENABLED] ?: true,
                    durationMode = prefs[Keys.BANNER_DURATION_MODE] ?: "MEDIUM",
                    customDurationMs = (prefs[Keys.BANNER_CUSTOM_DURATION_MS] ?: 2600L).coerceIn(1000L, 10000L)
                ),
                cardDensityMode = prefs[Keys.CARD_DENSITY_MODE] ?: "COMPACT",
                recentAiThoughts = decodeStringList(prefs[Keys.RECENT_AI_THOUGHTS]),
                customFieldsSchemas = decodeSchemaMap(prefs[Keys.ACTIVITY_CUSTOM_FIELDS_JSON])
            )
        }

    private fun decodeAppearance(prefs: Preferences): LiquidGlassConfig {
        val raw = prefs[Keys.APPEARANCE_JSON]
        if (!raw.isNullOrBlank()) {
            try {
                return json.decodeFromString(LiquidGlassConfig.serializer(), raw)
            } catch (_: Exception) {
            }
        }
        return LiquidGlassConfig(
            themeMode = prefs[Keys.THEME_MODE] ?: "DARK",
            presetName = prefs[Keys.PRESET_NAME] ?: "Aurora Obsidian",
            cardTransparency = prefs[Keys.CARD_TRANSPARENCY] ?: 0.16f,
            blurIntensity = prefs[Keys.BLUR_INTENSITY] ?: 0.70f,
            backgroundDarkness = prefs[Keys.BACKGROUND_DARKNESS] ?: 0.85f,
            borderThicknessDp = prefs[Keys.BORDER_THICKNESS] ?: 1.0f,
            cornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: 22f,
            glowIntensity = prefs[Keys.GLOW_INTENSITY] ?: 0.45f,
            accentHex = prefs[Keys.ACCENT_HEX] ?: "#22D3EE",
            secondaryHex = prefs[Keys.SECONDARY_HEX] ?: "#8B5CF6",
            animationSpeed = prefs[Keys.ANIMATION_SPEED] ?: 1.0f,
            reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false
        )
    }

    private fun decodeLiquidBarConfig(prefs: Preferences): LiquidBarConfig {
        val raw = prefs[Keys.LIQUID_BAR_CONFIG_JSON]
        if (!raw.isNullOrBlank()) {
            try {
                val decoded = json.decodeFromString(LiquidBarConfig.serializer(), raw)
                return if (decoded.schemaVersion < LiquidBarConfig.CURRENT_SCHEMA_VERSION) {
                    LiquidBarConfig.migrateV1ToV2(decoded)
                } else {
                    decoded.validated()
                }
            } catch (_: Exception) {
            }
        }
        return LiquidBarConfig(
            autoHideOnScroll = prefs[Keys.AUTO_HIDE_BAR] ?: true,
            contextualRowEnabled = prefs[Keys.CONTEXTUAL_ROW] ?: true,
            lastSelectedSection = prefs[Keys.LAST_SECTION] ?: "home"
        ).validated()
    }

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<String>>(raw)
        }.getOrDefault(emptyList())
    }

    private fun decodeSchemaMap(raw: String?): Map<String, List<String>> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, List<String>>>(raw)
        }.getOrDefault(emptyMap())
    }

    suspend fun updateActivityCustomFieldsSchema(activityId: String, fields: List<String>) {
        val cleaned = fields.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        context.personalOsDataStore.edit { prefs ->
            val current = decodeSchemaMap(prefs[Keys.ACTIVITY_CUSTOM_FIELDS_JSON]).toMutableMap()
            if (cleaned.isEmpty()) {
                current.remove(activityId)
            } else {
                current[activityId] = cleaned
            }
            prefs[Keys.ACTIVITY_CUSTOM_FIELDS_JSON] = json.encodeToString(current)
        }
    }

    suspend fun updateThemeMode(mode: String) {
        updateAppearance { it.copy(themeMode = mode) }
    }

    suspend fun updateAppearance(transform: (LiquidGlassConfig) -> LiquidGlassConfig) {
        context.personalOsDataStore.edit { prefs ->
            val current = decodeAppearance(prefs)
            val updated = transform(current)
            prefs[Keys.APPEARANCE_JSON] = json.encodeToString(LiquidGlassConfig.serializer(), updated)
            prefs[Keys.THEME_MODE] = updated.themeMode
            prefs[Keys.PRESET_NAME] = updated.presetName
            prefs[Keys.CARD_TRANSPARENCY] = updated.cardTransparency
            prefs[Keys.BLUR_INTENSITY] = updated.blurIntensity
            prefs[Keys.BACKGROUND_DARKNESS] = updated.backgroundDarkness
            prefs[Keys.BORDER_THICKNESS] = updated.borderThicknessDp
            prefs[Keys.CORNER_RADIUS] = updated.cornerRadiusDp
            prefs[Keys.GLOW_INTENSITY] = updated.glowIntensity
            prefs[Keys.ACCENT_HEX] = updated.accentHex
            prefs[Keys.SECONDARY_HEX] = updated.secondaryHex
            prefs[Keys.ANIMATION_SPEED] = updated.animationSpeed
            prefs[Keys.REDUCE_MOTION] = updated.reduceMotion
        }
    }

    suspend fun recordAiThought(thought: String) {
        if (thought.isBlank()) return
        context.personalOsDataStore.edit { prefs ->
            val current = decodeStringList(prefs[Keys.RECENT_AI_THOUGHTS]).toMutableList()
            current.removeAll { it.equals(thought.trim(), ignoreCase = true) }
            current.add(0, thought.trim())
            val trimmed = current.take(20)
            prefs[Keys.RECENT_AI_THOUGHTS] = json.encodeToString(trimmed)
        }
    }

    suspend fun updateHapticsEnabled(enabled: Boolean) {
        context.personalOsDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun updateHapticIntensity(intensity: Float) {
        context.personalOsDataStore.edit { it[Keys.HAPTIC_INTENSITY] = intensity.coerceIn(0.1f, 1.0f) }
    }

    suspend fun updateHapticStyle(style: String) {
        context.personalOsDataStore.edit { it[Keys.HAPTIC_STYLE] = style }
    }

    suspend fun updateClickSoundsEnabled(enabled: Boolean) {
        context.personalOsDataStore.edit { it[Keys.CLICK_SOUNDS_ENABLED] = enabled }
    }

    suspend fun updateClickSoundVolume(volume: Float) {
        context.personalOsDataStore.edit { it[Keys.CLICK_SOUND_VOLUME] = volume.coerceIn(0.05f, 1.0f) }
    }

    suspend fun updateClickSoundStyle(style: String) {
        context.personalOsDataStore.edit { it[Keys.CLICK_SOUND_STYLE] = style }
    }

    suspend fun updateLiquidBar(transform: (LiquidBarConfig) -> LiquidBarConfig) {
        context.personalOsDataStore.edit { prefs ->
            val current = decodeLiquidBarConfig(prefs)
            val updated = transform(current)
            prefs[Keys.AUTO_HIDE_BAR] = updated.autoHideOnScroll
            prefs[Keys.CONTEXTUAL_ROW] = updated.contextualRowEnabled
            prefs[Keys.LAST_SECTION] = updated.lastSelectedSection
            prefs[Keys.LIQUID_BAR_CONFIG_JSON] = json.encodeToString(LiquidBarConfig.serializer(), updated)
        }
    }

    suspend fun resetLiquidBarToDefault() {
        updateLiquidBar {
            LiquidBarConfig(lastSelectedSection = it.lastSelectedSection)
        }
    }

    suspend fun updateAutoHideBar(enabled: Boolean) {
        updateLiquidBar { it.copy(autoHideOnScroll = enabled) }
    }

    suspend fun updateContextualRowEnabled(enabled: Boolean) {
        updateLiquidBar { it.copy(contextualRowEnabled = enabled) }
    }

    suspend fun updateLastSection(sectionKey: String) {
        updateLiquidBar { it.copy(lastSelectedSection = sectionKey) }
    }

    suspend fun updateClockStyle(style: String) {
        context.personalOsDataStore.edit { it[Keys.CLOCK_STYLE] = style }
    }

    suspend fun updateBannerEnabled(enabled: Boolean) {
        context.personalOsDataStore.edit { it[Keys.BANNER_ENABLED] = enabled }
    }

    suspend fun updateBannerDurationMode(mode: String) {
        context.personalOsDataStore.edit { it[Keys.BANNER_DURATION_MODE] = mode.uppercase() }
    }

    suspend fun updateBannerCustomDurationMs(durationMs: Long) {
        context.personalOsDataStore.edit {
            it[Keys.BANNER_CUSTOM_DURATION_MS] = durationMs.coerceIn(1000L, 10000L)
            it[Keys.BANNER_DURATION_MODE] = "CUSTOM"
        }
    }

    suspend fun updateCardDensityMode(mode: String) {
        context.personalOsDataStore.edit { it[Keys.CARD_DENSITY_MODE] = mode.uppercase() }
    }

    suspend fun resetAppearanceToDefault() {
        updateAppearance { LiquidGlassConfig() }
    }
}
