package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.OverlayHudStyle
import com.example.data.model.PerformanceMode
import com.example.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pulseDataStore: DataStore<Preferences> by preferencesDataStore(name = "pulse_fps_prefs")

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val AUTO_CLEAR_CACHE = booleanPreferencesKey("auto_clear_cache")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val THERMAL_GUARD = booleanPreferencesKey("thermal_guard")
        val DEFAULT_MODE = stringPreferencesKey("default_mode")
        val FPS_OVERLAY_IN_APP = booleanPreferencesKey("fps_overlay_in_app")
        val KEEP_OVERLAY_EVERYWHERE = booleanPreferencesKey("keep_overlay_everywhere")
        val FPS_OVERLAY_STYLE = stringPreferencesKey("fps_overlay_style")
        val FPS_OVERLAY_OPACITY = floatPreferencesKey("fps_overlay_opacity")
        val FPS_OVERLAY_SCALE = floatPreferencesKey("fps_overlay_scale")
        val FPS_OVERLAY_SHOW_RAM = booleanPreferencesKey("fps_overlay_show_ram")
        val FPS_OVERLAY_SHOW_TEMP = booleanPreferencesKey("fps_overlay_show_temp")
    }

    val preferences: Flow<UserPreferences> = context.pulseDataStore.data.map { prefs ->
        val langCode = prefs[Keys.LANGUAGE] ?: AppLanguage.ENGLISH.code
        val modeId = prefs[Keys.DEFAULT_MODE] ?: PerformanceMode.HIGH_FPS.id
        val styleId = prefs[Keys.FPS_OVERLAY_STYLE] ?: OverlayHudStyle.STANDARD.id
        UserPreferences(
            language = AppLanguage.entries.firstOrNull { it.code == langCode } ?: AppLanguage.ENGLISH,
            autoClearCache = prefs[Keys.AUTO_CLEAR_CACHE] ?: true,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            thermalGuard = prefs[Keys.THERMAL_GUARD] ?: true,
            defaultMode = PerformanceMode.fromId(modeId),
            fpsOverlayInApp = prefs[Keys.FPS_OVERLAY_IN_APP] ?: true,
            keepOverlayEverywhere = prefs[Keys.KEEP_OVERLAY_EVERYWHERE] ?: false,
            fpsOverlayStyle = OverlayHudStyle.fromId(styleId),
            fpsOverlayOpacity = (prefs[Keys.FPS_OVERLAY_OPACITY] ?: 0.9f).coerceIn(0.4f, 1f),
            fpsOverlayScale = (prefs[Keys.FPS_OVERLAY_SCALE] ?: 1.0f).coerceIn(0.8f, 1.3f),
            fpsOverlayShowRam = prefs[Keys.FPS_OVERLAY_SHOW_RAM] ?: true,
            fpsOverlayShowTemp = prefs[Keys.FPS_OVERLAY_SHOW_TEMP] ?: true
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.pulseDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setAutoClearCache(enabled: Boolean) {
        context.pulseDataStore.edit { it[Keys.AUTO_CLEAR_CACHE] = enabled }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.pulseDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setThermalGuard(enabled: Boolean) {
        context.pulseDataStore.edit { it[Keys.THERMAL_GUARD] = enabled }
    }

    suspend fun setDefaultMode(mode: PerformanceMode) {
        context.pulseDataStore.edit { it[Keys.DEFAULT_MODE] = mode.id }
    }

    suspend fun setFpsOverlayInApp(enabled: Boolean) {
        context.pulseDataStore.edit { it[Keys.FPS_OVERLAY_IN_APP] = enabled }
    }

    suspend fun setKeepOverlayEverywhere(enabled: Boolean) {
        context.pulseDataStore.edit { it[Keys.KEEP_OVERLAY_EVERYWHERE] = enabled }
    }

    suspend fun setFpsOverlayStyle(style: OverlayHudStyle) {
        context.pulseDataStore.edit { it[Keys.FPS_OVERLAY_STYLE] = style.id }
    }

    suspend fun setFpsOverlayOpacity(opacity: Float) {
        context.pulseDataStore.edit { it[Keys.FPS_OVERLAY_OPACITY] = opacity.coerceIn(0.4f, 1f) }
    }

    suspend fun setFpsOverlayScale(scale: Float) {
        context.pulseDataStore.edit { it[Keys.FPS_OVERLAY_SCALE] = scale.coerceIn(0.8f, 1.3f) }
    }

    suspend fun setFpsOverlayShowRam(enabled: Boolean) {
        context.pulseDataStore.edit { it[Keys.FPS_OVERLAY_SHOW_RAM] = enabled }
    }

    suspend fun setFpsOverlayShowTemp(enabled: Boolean) {
        context.pulseDataStore.edit { it[Keys.FPS_OVERLAY_SHOW_TEMP] = enabled }
    }
}
