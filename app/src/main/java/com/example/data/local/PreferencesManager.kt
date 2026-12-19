package com.example.data.local

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AccentPalette
import com.example.model.AspectMode
import com.example.model.AutoRefreshInterval
import com.example.model.BufferProfile
import com.example.model.DeviceMode
import com.example.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "gorilla_prefs")

class PreferencesManager(private val context: Context) {
    private val syncPrefs = context.applicationContext.getSharedPreferences(
        SYNC_PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private object Keys {
        val DEVICE_MODE = stringPreferencesKey("device_mode")
        val ACTIVE_PLAYLIST_IDS = stringSetPreferencesKey("active_playlist_ids")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val SUBTITLES_ENABLED = booleanPreferencesKey("subtitles_enabled_default")
        val PREFERRED_SUB_LANG = stringPreferencesKey("preferred_subtitle_lang")
        val SUBTITLE_FONT_SCALE = floatPreferencesKey("subtitle_font_scale")
        val SUBTITLE_BG_OPACITY = floatPreferencesKey("subtitle_bg_opacity")
        val DEFAULT_ASPECT_MODE = stringPreferencesKey("default_aspect_mode")
        val AUTOPLAY_NEXT_CHANNEL = booleanPreferencesKey("autoplay_next_channel")
        val AUTO_NEXT_EPISODE = booleanPreferencesKey("auto_next_episode")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val BUFFER_PROFILE = stringPreferencesKey("buffer_profile")
        val CUSTOM_USER_AGENT = stringPreferencesKey("custom_user_agent")
        val AUTO_REFRESH_INTERVAL = stringPreferencesKey("auto_refresh_interval")
        val LAST_AUTO_REFRESH_MS = longPreferencesKey("last_auto_refresh_ms")
        val PINNED_CATEGORIES = stringSetPreferencesKey("pinned_categories")
        val HIDDEN_CATEGORIES = stringSetPreferencesKey("hidden_categories")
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

        val parsedDeviceMode = prefs[Keys.DEVICE_MODE]?.let { raw ->
            runCatching { DeviceMode.valueOf(raw) }.getOrNull()
        }

        UserPreferences(
            deviceMode = parsedDeviceMode,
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
            autoNextEpisodeEnabled = prefs[Keys.AUTO_NEXT_EPISODE] ?: true,
            autoReconnectEnabled = prefs[Keys.AUTO_RECONNECT] ?: true,
            bufferProfile = runCatching {
                BufferProfile.valueOf(prefs[Keys.BUFFER_PROFILE] ?: BufferProfile.NORMAL.name)
            }.getOrDefault(BufferProfile.NORMAL),
            customUserAgent = prefs[Keys.CUSTOM_USER_AGENT] ?: "",
            autoRefreshInterval = runCatching {
                AutoRefreshInterval.valueOf(
                    prefs[Keys.AUTO_REFRESH_INTERVAL] ?: AutoRefreshInterval.EVERY_24H.name
                )
            }.getOrDefault(AutoRefreshInterval.EVERY_24H),
            lastAutoRefreshMs = prefs[Keys.LAST_AUTO_REFRESH_MS] ?: 0L,
            pinnedCategories = prefs[Keys.PINNED_CATEGORIES] ?: emptySet(),
            hiddenCategories = prefs[Keys.HIDDEN_CATEGORIES] ?: emptySet(),
            parentalPin = prefs[Keys.PARENTAL_PIN] ?: "",
            blockedCategories = prefs[Keys.BLOCKED_CATEGORIES] ?: emptySet(),
            tmdbApiKey = prefs[Keys.TMDB_API_KEY] ?: "",
            openSubtitlesApiKey = prefs[Keys.OS_API_KEY] ?: "",
        )
    }

    suspend fun setDeviceMode(mode: DeviceMode) {
        context.dataStore.edit { it[Keys.DEVICE_MODE] = mode.name }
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

    suspend fun setAutoNextEpisodeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_NEXT_EPISODE] = enabled }
    }

    suspend fun setAutoReconnectEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_RECONNECT] = enabled }
    }

    suspend fun setBufferProfile(profile: BufferProfile) {
        syncPrefs.edit().putString(KEY_SYNC_BUFFER, profile.name).apply()
        context.dataStore.edit { it[Keys.BUFFER_PROFILE] = profile.name }
    }

    suspend fun setCustomUserAgent(userAgent: String) {
        val clean = userAgent.trim()
        syncPrefs.edit().putString(KEY_SYNC_UA, clean).apply()
        context.dataStore.edit { it[Keys.CUSTOM_USER_AGENT] = clean }
    }

    suspend fun setAutoRefreshInterval(interval: AutoRefreshInterval) {
        context.dataStore.edit { it[Keys.AUTO_REFRESH_INTERVAL] = interval.name }
    }

    suspend fun setLastAutoRefreshMs(timestampMs: Long) {
        context.dataStore.edit { it[Keys.LAST_AUTO_REFRESH_MS] = timestampMs }
    }

    suspend fun togglePinnedCategory(category: String) {
        val clean = category.trim()
        if (clean.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.PINNED_CATEGORIES] ?: emptySet()).toMutableSet()
            if (!current.add(clean)) current.remove(clean)
            prefs[Keys.PINNED_CATEGORIES] = current
            if (current.contains(clean)) {
                val hidden = (prefs[Keys.HIDDEN_CATEGORIES] ?: emptySet()).toMutableSet()
                hidden.remove(clean)
                prefs[Keys.HIDDEN_CATEGORIES] = hidden
            }
        }
    }

    suspend fun toggleHiddenCategory(category: String) {
        val clean = category.trim()
        if (clean.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.HIDDEN_CATEGORIES] ?: emptySet()).toMutableSet()
            if (!current.add(clean)) current.remove(clean)
            prefs[Keys.HIDDEN_CATEGORIES] = current
            if (current.contains(clean)) {
                val pinned = (prefs[Keys.PINNED_CATEGORIES] ?: emptySet()).toMutableSet()
                pinned.remove(clean)
                prefs[Keys.PINNED_CATEGORIES] = pinned
            }
        }
    }

    suspend fun clearHiddenCategories() {
        context.dataStore.edit { it[Keys.HIDDEN_CATEGORIES] = emptySet() }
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

    companion object {
        const val SYNC_PREFS_NAME = "gorilla_player_sync_prefs"
        const val KEY_SYNC_BUFFER = "buffer_profile"
        const val KEY_SYNC_UA = "custom_user_agent"
        const val DEFAULT_USER_AGENT = "GorillaTV/1.0 (Android; Media3)"

        fun readSyncBufferProfile(context: Context): BufferProfile {
            val sp = context.applicationContext.getSharedPreferences(SYNC_PREFS_NAME, Context.MODE_PRIVATE)
            return runCatching {
                BufferProfile.valueOf(sp.getString(KEY_SYNC_BUFFER, BufferProfile.NORMAL.name) ?: BufferProfile.NORMAL.name)
            }.getOrDefault(BufferProfile.NORMAL)
        }

        fun readSyncUserAgent(context: Context): String {
            val sp = context.applicationContext.getSharedPreferences(SYNC_PREFS_NAME, Context.MODE_PRIVATE)
            return sp.getString(KEY_SYNC_UA, "")?.takeIf { it.isNotBlank() } ?: DEFAULT_USER_AGENT
        }

        fun detectDefaultDeviceMode(context: Context): DeviceMode {
            val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
            val isTvMode = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
            val hasLeanback = context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
            return if (isTvMode || hasLeanback) DeviceMode.TV else DeviceMode.MOBILE
        }
    }
}
