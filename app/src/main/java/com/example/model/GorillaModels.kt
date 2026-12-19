package com.example.model

import androidx.compose.ui.graphics.Color

enum class ContentKind(val displayName: String) {
    LIVE("En vivo"),
    MOVIE("Película"),
    SERIES("Serie"),
}

enum class AspectMode(val displayName: String) {
    AUTO("Automático"),
    FIT("Ajustar"),
    FILL("Llenar"),
    RATIO_16_9("16:9"),
    RATIO_16_10("16:10"),
}

enum class AccentPalette(
    val displayName: String,
    val primary: Color,
    val bright: Color,
    val container: Color,
) {
    AMBER("Ámbar", Color(0xFFF2B134), Color(0xFFFFD166), Color(0xFF422D06)),
    BLUE("Azul", Color(0xFF3B9EFF), Color(0xFF7CC0FF), Color(0xFF0C3157)),
    GREEN("Verde", Color(0xFF2ECC71), Color(0xFF6FE6A0), Color(0xFF0E3E23)),
    PINK("Rosa", Color(0xFFFF5C8A), Color(0xFFFF95B3), Color(0xFF4D1325)),
    PURPLE("Morado", Color(0xFFA06BFF), Color(0xFFC5A3FF), Color(0xFF2C1754)),
    RED("Rojo", Color(0xFFFF5252), Color(0xFFFF8A8A), Color(0xFF4E1212)),
}

data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

data class ExternalSubtitleConfig(
    val title: String,
    val sourceUriOrUrl: String,
    val cachedVttPath: String,
    val castHttpUrl: String? = null,
    val cues: List<SubtitleCue>,
    val delayMs: Long = 0L,
    val enabled: Boolean = true,
)

data class MediaTrackInfo(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String?,
    val isSelected: Boolean,
)

data class SeriesEpisode(
    val id: String,
    val seriesId: Long,
    val season: Int,
    val episodeNumber: Int,
    val title: String,
    val streamUrl: String,
    val thumbnailUrl: String,
    val plot: String,
    val duration: String,
    val containerExt: String,
)

data class VodDetailInfo(
    val title: String,
    val plot: String,
    val genre: String,
    val rating: String,
    val releaseYear: String,
    val duration: String,
    val cast: String,
    val director: String,
    val posterUrl: String,
    val backdropUrl: String,
)

data class OpenSubtitleCandidate(
    val fileId: Long,
    val title: String,
    val language: String,
    val downloads: Int,
    val hearingImpaired: Boolean,
)

enum class BufferProfile(
    val displayName: String,
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val bufferForPlaybackMs: Int,
    val bufferForPlaybackAfterRebufferMs: Int,
) {
    LOW("Bajo (rápido)", 1500, 3000, 500, 1000),
    NORMAL("Normal", 2500, 15000, 1000, 2000),
    HIGH("Alto (estable)", 5000, 30000, 2000, 5000),
}

enum class AutoRefreshInterval(val displayName: String, val hours: Int) {
    OFF("Desactivado", 0),
    EVERY_12H("Cada 12 h", 12),
    EVERY_24H("Cada 24 h", 24),
}

enum class DeviceMode(val displayName: String, val shortLabel: String) {
    MOBILE("Smartphone / Android", "Móvil"),
    TV("TV / Google TV", "TV"),
}

data class UserPreferences(
    val deviceMode: DeviceMode? = null,
    val activePlaylistIds: Set<Long> = emptySet(),
    val accentPalette: AccentPalette = AccentPalette.AMBER,
    val subtitlesEnabledByDefault: Boolean = true,
    val preferredSubtitleLanguage: String = "es",
    val subtitleFontScale: Float = 1.0f,
    val subtitleBackgroundOpacity: Float = 0.72f,
    val defaultAspectMode: AspectMode = AspectMode.AUTO,
    val autoPlayNextChannel: Boolean = true,
    val autoNextEpisodeEnabled: Boolean = true,
    val autoReconnectEnabled: Boolean = true,
    val bufferProfile: BufferProfile = BufferProfile.NORMAL,
    val customUserAgent: String = "",
    val autoRefreshInterval: AutoRefreshInterval = AutoRefreshInterval.EVERY_24H,
    val lastAutoRefreshMs: Long = 0L,
    val pinnedCategories: Set<String> = emptySet(),
    val hiddenCategories: Set<String> = emptySet(),
    val parentalPin: String = "",
    val blockedCategories: Set<String> = emptySet(),
    val tmdbApiKey: String = "",
    val openSubtitlesApiKey: String = "",
)
