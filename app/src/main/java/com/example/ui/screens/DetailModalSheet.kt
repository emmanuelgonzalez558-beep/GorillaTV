package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.ContentKind
import com.example.model.SeriesEpisode
import com.example.ui.components.ChannelLogoBadge
import com.example.ui.components.KindPill
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnAmber
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.DetailSheetState

@Composable
fun DetailModalSheet(
    state: DetailSheetState,
    onDismiss: () -> Unit,
    onPlayMovie: () -> Unit,
    onPlayEpisode: (SeriesEpisode) -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onDismiss)

    val channel = state.channel
    val detail = state.detail
    val accent = MaterialTheme.colorScheme.primary
    val seasons = remember(state.episodes) {
        state.episodes.map { it.season }.distinct().sorted()
    }
    var selectedSeason by remember(seasons) {
        mutableIntStateOf(seasons.firstOrNull() ?: 1)
    }
    val seasonEpisodes = remember(state.episodes, selectedSeason) {
        state.episodes.filter { it.season == selectedSeason }
    }
    val headerArt = detail?.backdropUrl?.ifBlank { detail.posterUrl }
        ?.ifBlank { channel.logoUrl }
        ?: channel.logoUrl

    Surface(
        modifier = modifier.fillMaxSize(),
        color = ObsidianBg,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 920.dp),
                contentPadding = PaddingValues(bottom = 40.dp),
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(270.dp),
                    ) {
                        if (headerArt.isNotBlank()) {
                            AsyncImage(
                                model = headerArt,
                                contentDescription = "Portada de ${detail?.title ?: channel.name}",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(ObsidianSurfaceHigh),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            ObsidianBg.copy(alpha = 0.35f),
                                            ObsidianBg.copy(alpha = 0.72f),
                                            ObsidianBg,
                                        )
                                    )
                                ),
                        )

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .statusBarsPadding()
                                .padding(12.dp)
                                .clip(CircleShape)
                                .background(ObsidianBg.copy(alpha = 0.65f))
                                .testTag("detail_close_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Cerrar detalle",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            ChannelLogoBadge(
                                name = detail?.title ?: channel.name,
                                logoUrl = detail?.posterUrl?.ifBlank { channel.logoUrl } ?: channel.logoUrl,
                                kind = channel.kind,
                                size = 76.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    KindPill(kind = channel.kind)
                                    val rating = detail?.rating?.takeIf { it.isNotBlank() && it != "0" }
                                    if (rating != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Star,
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = rating,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = accent,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                    val year = detail?.releaseYear?.takeIf { it.isNotBlank() }
                                    if (year != null) {
                                        Text(
                                            text = year,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextSecondary,
                                        )
                                    }
                                    val duration = detail?.duration?.takeIf { it.isNotBlank() }
                                    if (duration != null) {
                                        Text(
                                            text = "• $duration",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextSecondary,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = detail?.title ?: channel.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val genre = detail?.genre?.ifBlank { channel.groupTitle } ?: channel.groupTitle
                                Text(
                                    text = genre,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (channel.kind == ContentKind.MOVIE) {
                                Button(
                                    onClick = onPlayMovie,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent,
                                        contentColor = OnAmber,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("detail_play_movie_button"),
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Text(
                                        text = "Reproducir ahora",
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(start = 6.dp),
                                    )
                                }
                            } else if (seasonEpisodes.isNotEmpty()) {
                                Button(
                                    onClick = { onPlayEpisode(seasonEpisodes.first()) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent,
                                        contentColor = OnAmber,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("detail_play_first_episode_button"),
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Text(
                                        text = "Ver T${selectedSeason} E${seasonEpisodes.first().episodeNumber}",
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(start = 6.dp),
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = onToggleFavorite,
                                border = BorderStroke(1.dp, if (channel.isFavorite) accent else ObsidianBorder),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("detail_favorite_button"),
                            ) {
                                Icon(
                                    imageVector = if (channel.isFavorite) {
                                        Icons.Filled.Favorite
                                    } else {
                                        Icons.Outlined.FavoriteBorder
                                    },
                                    contentDescription = if (channel.isFavorite) {
                                        "Quitar de Mi lista"
                                    } else {
                                        "Añadir a Mi lista"
                                    },
                                    tint = if (channel.isFavorite) accent else TextSecondary,
                                )
                                Text(
                                    text = if (channel.isFavorite) "En Mi lista" else "Favorito",
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                            }
                        }

                        if (!detail?.plot.isNullOrBlank()) {
                            Text(
                                text = detail?.plot.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                            )
                        }

                        if (!detail?.director.isNullOrBlank()) {
                            Text(
                                text = "Dirección: ${detail?.director}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }

                        if (!detail?.cast.isNullOrBlank()) {
                            Text(
                                text = "Reparto: ${detail?.cast}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }

                        if (state.isLoading) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = accent,
                                )
                                Text(
                                    text = "Cargando información y episodios...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                            }
                        }

                        if (state.error != null) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = ErrorRed.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.4f)),
                            ) {
                                Text(
                                    text = state.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ErrorRed,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }
                }

                if (channel.kind == ContentKind.SERIES && seasons.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Episodios (${state.episodes.size})",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(seasons) { season ->
                                FilterChip(
                                    selected = selectedSeason == season,
                                    onClick = { selectedSeason = season },
                                    label = { Text("Temporada $season") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = accent,
                                        selectedLabelColor = OnAmber,
                                    ),
                                    modifier = Modifier.testTag("season_chip_$season"),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    items(seasonEpisodes, key = { it.id }) { ep ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 5.dp)
                                .testTag("episode_card_${ep.id}")
                                .clickable { onPlayEpisode(ep) },
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                            border = BorderStroke(1.dp, ObsidianBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(96.dp)
                                        .height(60.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ObsidianSurfaceHigh),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (ep.thumbnailUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = ep.thumbnailUrl,
                                            contentDescription = ep.title,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(ObsidianBg.copy(alpha = 0.72f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = "Reproducir episodio ${ep.episodeNumber}",
                                            tint = accent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "T${ep.season} E${ep.episodeNumber} · ${ep.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (ep.duration.isNotBlank()) {
                                        Text(
                                            text = ep.duration,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                        )
                                    }
                                    if (ep.plot.isNotBlank()) {
                                        Text(
                                            text = ep.plot,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
