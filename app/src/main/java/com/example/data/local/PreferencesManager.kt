package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AccentPalette
import com.example.model.AspectMode
import com.example.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "gorilla_prefs")

class PreferencesManager(private val context: Context) {
    private object Keys {
        val ACTIVE_PLAYLIST_IDS = stringSetPreferencesKey("active_playlist_ids")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val SUBTITLES_ENABLED = booleanPreferencesKey("subtitles_enabled_default")
        val PREFERRED_SUB_LANG = stringPreferencesKey("preferred_subtitle_lang")
        val SUBTITLE_FONT_SCALE = floatPreferencesKey("subtitle_font_scale")
        val SUBTITLE_BG_OPACITY = floatPreferencesKey("subtitle_bg_opacity")
        val DEFAULT_ASPECT_MODE = stringPreferencesKey("default_aspect_mode")
        val AUTOPLAY_NEXT_CHANNEL = booleanPreferencesKey("autoplay_next_channel")
        val PARENTAL_PIN = stringPreferencesKey("parental_pin")
        val BLOCKED_CATEGORIES = stringSetPreferencesKey("blocked_categories")
        val TMDB_API_KEY = stringPreferencesKey("tmdb_api_key")
        val OS_API_KEY = stringPreferencesKey("opensubtitles_api_key")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val ids = prefs[Keys.ACTIVE_PLAYLIST_IDS]
            ?.mapNotNull { it.toLongOrNull() }
            ?.toSet()
            ?: emptySet()

        UserPreferences(
            activePlaylistIds = ids,
            accentPalette = runCatching {
                AccentPalette.valueOf(prefs[Keys.ACCENT_PALETTE] ?: AccentPalette.AMBER.name)
            }.getOrDefault(AccentPalette.AMBER),
            subtitlesEnabledByDefault = prefs[Keys.SUBTITLES_ENABLED] ?: true,
            preferredSubtitleLanguage = prefs[Keys.PREFERRED_SUB_LANG] ?: "es",
            subtitleFontScale = prefs[Keys.SUBTITLE_FONT_SCALE] ?: 1.0f,
            subtitleBackgroundOpacity = prefs[Keys.SUBTITLE_BG_OPACITY] ?: 0.72f,
            defaultAspectMode = runCatching {
                AspectMode.valueOf(prefs[Keys.DEFAULT_ASPECT_MODE] ?: AspectMode.AUTO.name)
            }.getOrDefault(AspectMode.AUTO),
            autoPlayNextChannel = prefs[Keys.AUTOPLAY_NEXT_CHANNEL] ?: true,
            parentalPin = prefs[Keys.PARENTAL_PIN] ?: "",
            blockedCategories = prefs[Keys.BLOCKED_CATEGORIES] ?: emptySet(),
            tmdbApiKey = prefs[Keys.TMDB_API_KEY] ?: "",
            openSubtitlesApiKey = prefs[Keys.OS_API_KEY] ?: "",
        )
    }

    suspend fun setActivePlaylistIds(ids: Set<Long>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACTIVE_PLAYLIST_IDS] = ids.map { it.toString() }.toSet()
        }
    }

    suspend fun setAccentPalette(palette: AccentPalette) {
        context.dataStore.edit { it[Keys.ACCENT_PALETTE] = palette.name }
    }

    suspend fun setSubtitlesEnabledByDefault(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SUBTITLES_ENABLED] = enabled }
    }

    suspend fun setSubtitleFontScale(scale: Float) {
        context.dataStore.edit { it[Keys.SUBTITLE_FONT_SCALE] = scale.coerceIn(0.75f, 1.8f) }
    }

    suspend fun setSubtitleBackgroundOpacity(opacity: Float) {
        context.dataStore.edit { it[Keys.SUBTITLE_BG_OPACITY] = opacity.coerceIn(0f, 1f) }
    }

    suspend fun setDefaultAspectMode(mode: AspectMode) {
        context.dataStore.edit { it[Keys.DEFAULT_ASPECT_MODE] = mode.name }
    }

    suspend fun setAutoPlayNextChannel(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTOPLAY_NEXT_CHANNEL] = enabled }
    }

    suspend fun setParentalControl(pin: String, blockedCategories: Set<String>) {
        context.dataStore.edit {
            it[Keys.PARENTAL_PIN] = pin
            it[Keys.BLOCKED_CATEGORIES] = blockedCategories
        }
    }

    suspend fun setTmdbApiKey(key: String) {
        context.dataStore.edit { it[Keys.TMDB_API_KEY] = key.trim() }
    }

    suspend fun setOpenSubtitlesApiKey(key: String) {
        context.dataStore.edit { it[Keys.OS_API_KEY] = key.trim() }
    }
}
