package com.example.features.visualizer.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.features.visualizer.model.VisualizerSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.visualizerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "my_activity_visualizer_settings"
)

class VisualizerSettingsStore(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val settingsKey = stringPreferencesKey("visualizer_settings_json")

    private fun migrateLegacyEnumTokens(raw: String): String {
        return raw
            .replace("\"NEON_EQUALIZER\"", "\"MIRROR_SPECTRUM_3D\"")
            .replace("\"SNAKE_RIBBON\"", "\"NEON_SNAKE\"")
            .replace("\"CIRCULAR_SPECTRUM\"", "\"COSMIC_RING\"")
            .replace("\"BARS_3D\"", "\"MIRROR_SPECTRUM_3D\"")
            .replace("\"PARTICLE_EFFECTS\"", "\"PARTICLE_FLOW\"")
            .replace("\"LIQUID_WAVES\"", "\"LIQUID_RIVER\"")
            .replace("\"GRADIENT_SPECTRUM\"", "\"NEON_AURORA\"")
            .replace("\"MIRROR_EQUALIZER\"", "\"MIRROR_SPECTRUM_3D\"")
            .replace("\"CLASSIC_BARS\"", "\"SPECTRUM_WATERFALL\"")
            .replace("\"SMOOTH_WAVES\"", "\"OSCILLOSCOPE_WAVE\"")
            .replace("\"DYNAMIC_BASS\"", "\"RADIAL_EXPLOSION\"")
            .replace("\"DUAL_SIDED_BARS\"", "\"ELECTRIC_FLAME\"")
    }

    private fun decodeSafe(raw: String?): VisualizerSettings {
        if (raw.isNullOrBlank()) return VisualizerSettings()
        return try {
            json.decodeFromString(VisualizerSettings.serializer(), migrateLegacyEnumTokens(raw))
        } catch (_: Exception) {
            VisualizerSettings()
        }
    }

    val settingsFlow: Flow<VisualizerSettings> = context.visualizerDataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs -> decodeSafe(prefs[settingsKey]) }

    suspend fun update(transform: (VisualizerSettings) -> VisualizerSettings) {
        context.visualizerDataStore.edit { prefs ->
            val current = decodeSafe(prefs[settingsKey])
            val updated = transform(current)
            prefs[settingsKey] = json.encodeToString(VisualizerSettings.serializer(), updated)
        }
    }

    suspend fun resetToDefault() {
        context.visualizerDataStore.edit { prefs ->
            prefs[settingsKey] = json.encodeToString(VisualizerSettings.serializer(), VisualizerSettings())
        }
    }
}
