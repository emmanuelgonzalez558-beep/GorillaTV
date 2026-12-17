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

data class UserPreferences(
    val activePlaylistIds: Set<Long> = emptySet(),
    val accentPalette: AccentPalette = AccentPalette.AMBER,
    val subtitlesEnabledByDefault: Boolean = true,
    val preferredSubtitleLanguage: String = "es",
    val subtitleFontScale: Float = 1.0f,
    val subtitleBackgroundOpacity: Float = 0.72f,
    val defaultAspectMode: AspectMode = AspectMode.AUTO,
    val autoPlayNextChannel: Boolean = true,
    val parentalPin: String = "",
    val blockedCategories: Set<String> = emptySet(),
    val tmdbApiKey: String = "",
    val openSubtitlesApiKey: String = "",
)
