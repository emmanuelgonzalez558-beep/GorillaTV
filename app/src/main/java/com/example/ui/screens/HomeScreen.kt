package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.WatchProgressEntity
import com.example.model.ContentKind
import com.example.model.DeviceMode
import com.example.ui.components.ChannelMediaCard
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.DeviceModeToggleBar
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OnAmber
import com.example.ui.theme.TealSecondary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    playlists: List<PlaylistEntity>,
    activePlaylistIds: List<Long>,
    channels: List<ChannelEntity>,
    favorites: List<ChannelEntity>,
    watchProgress: List<WatchProgressEntity>,
    epgByChannel: Map<String, List<EpgProgramEntity>>,
    activePlayingChannelId: Long?,
    currentDeviceMode: DeviceMode = DeviceMode.MOBILE,
    onSelectDeviceMode: (DeviceMode) -> Unit = {},
    onPlayOrOpenChannel: (ChannelEntity) -> Unit,
    onPlayWatchProgress: (WatchProgressEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onOpenPlaylists: () -> Unit,
    onLoadDemo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activePlaylists = playlists.filter { activePlaylistIds.contains(it.id) }
    val featuredChannel = favorites.firstOrNull() ?: channels.firstOrNull()
    val liveHighlights = channels.filter { it.kind == ContentKind.LIVE }.take(6)
    val cinemaHighlights = channels.filter { it.kind != ContentKind.LIVE }.take(6)
    val nowMs = System.currentTimeMillis()
    val accent = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1120.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                DeviceModeToggleBar(
                    currentMode = currentDeviceMode,
                    onSelectMode = onSelectDeviceMode,
                )
            }

            item {
                HeroBannerCard(
                    activePlaylists = activePlaylists,
                    featuredChannel = featuredChannel,
                    channelCount = channels.size,
                    onPlayFeatured = { featuredChannel?.let(onPlayOrOpenChannel) },
                    onOpenPlaylists = onOpenPlaylists,
                    onLoadDemo = onLoadDemo,
                )
            }

            if (channels.isNotEmpty()) {
                item {
                    QuickHighlightsStrip(
                        liveCount = channels.count { it.kind == ContentKind.LIVE },
                        cinemaCount = channels.count { it.kind != ContentKind.LIVE },
                        favoritesCount = favorites.size,
                        accent = accent,
                    )
                }
            }

            if (watchProgress.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Continuar viendo",
                        subtitle = "${watchProgress.size} recientes",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(watchProgress, key = { it.channelId }) { item ->
                            ContinueWatchingCard(
                                item = item,
                                onClick = { onPlayWatchProgress(item) },
                            )
                        }
                    }
                }
            }

            if (favorites.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Mi lista",
                        subtitle = "${favorites.size} favoritos",
                    )
                }
                items(favorites.take(6), key = { "fav_${it.id}" }) { channel ->
                    val currentEpg = epgByChannel[channel.tvgId]?.firstOrNull {
                        nowMs in it.startMs..it.endMs
                    }
                    ChannelMediaCard(
                        channel = channel,
                        currentEpg = currentEpg,
                        isPlayingNow = channel.id == activePlayingChannelId,
                        onPlay = { onPlayOrOpenChannel(channel) },
                        onToggleFavorite = { onToggleFavorite(channel) },
                    )
                }
            }

            if (liveHighlights.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "TV en vivo destacada",
                        subtitle = activePlaylists.joinToString(" + ") { it.name },
                    )
                }
                items(liveHighlights, key = { "live_${it.id}" }) { channel ->
                    val currentEpg = epgByChannel[channel.tvgId]?.firstOrNull {
                        nowMs in it.startMs..it.endMs
                    }
                    ChannelMediaCard(
                        channel = channel,
                        currentEpg = currentEpg,
                        isPlayingNow = channel.id == activePlayingChannelId,
                        onPlay = { onPlayOrOpenChannel(channel) },
                        onToggleFavorite = { onToggleFavorite(channel) },
                    )
                }
            }

            if (cinemaHighlights.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Películas y Series",
                        subtitle = "Compatible con subtítulos .srt y .vtt en español",
                    )
                }
                items(cinemaHighlights, key = { "vod_${it.id}" }) { channel ->
                    ChannelMediaCard(
                        channel = channel,
                        isPlayingNow = channel.id == activePlayingChannelId,
                        onPlay = { onPlayOrOpenChannel(channel) },
                        onToggleFavorite = { onToggleFavorite(channel) },
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }
}

@Composable
private fun HeroBannerCard(
    activePlaylists: List<PlaylistEntity>,
    featuredChannel: ChannelEntity?,
    channelCount: Int,
    onPlayFeatured: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onLoadDemo: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_hero_card"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianBorder),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(242.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.hero_cinema_bg_1797521555975),
                contentDescription = "Fondo cinematográfico GorillaTV",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.25f),
                                ObsidianBg.copy(alpha = 0.78f),
                                ObsidianBg.copy(alpha = 0.96f),
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.weight(1f, fill = false),
                    ) {
                        Text(
                            text = if (activePlaylists.isNotEmpty()) {
                                "${activePlaylists.size} lista(s) • $channelCount títulos"
                            } else {
                                "XTREAM • M3U • CHROMECAST • SUBTÍTULOS ES"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Image(
                        painter = painterResource(id = R.drawable.gorilla_brand_logo),
                        contentDescription = "Emblema GorillaTV",
                        modifier = Modifier
                            .size(92.dp)
                            .testTag("hero_brand_logo"),
                        contentScale = ContentScale.Fit,
                    )
                }

                Column {
                    Text(
                        text = featuredChannel?.name ?: "Tu centro de TV por internet",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (featuredChannel != null) {
                            "Grupo: ${featuredChannel.groupTitle} • Optimizado para móvil, TV y Chromecast."
                        } else {
                            "Conecta Xtream Codes o listas M3U, transmite en Chromecast y disfruta subtítulos externos en español."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (featuredChannel != null) {
                            Button(
                                onClick = onPlayFeatured,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = OnAmber,
                                ),
                                modifier = Modifier.testTag("hero_play_button"),
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Ver ahora",
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenPlaylists,
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.testTag("hero_manage_playlists_button"),
                            ) {
                                Text("Mis listas")
                            }
                        } else {
                            Button(
                                onClick = onOpenPlaylists,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = OnAmber,
                                ),
                                modifier = Modifier.testTag("hero_add_m3u_button"),
                            ) {
                                Icon(Icons.Filled.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Conectar lista",
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                            }
                            OutlinedButton(
                                onClick = onLoadDemo,
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                                modifier = Modifier.testTag("hero_load_demo_button"),
                            ) {
                                Text("Probar demo")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickHighlightsStrip(
    liveCount: Int,
    cinemaCount: Int,
    favoritesCount: Int,
    accent: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StatPillCard(
            icon = Icons.Filled.LiveTv,
            label = "En vivo",
            value = liveCount.toString(),
            accent = TealSecondary,
            modifier = Modifier.weight(1f),
        )
        StatPillCard(
            icon = Icons.Filled.PlaylistPlay,
            label = "Películas/Series",
            value = cinemaCount.toString(),
            accent = accent,
            modifier = Modifier.weight(1f),
        )
        StatPillCard(
            icon = Icons.Filled.Subtitles,
            label = "Mi lista",
            value = favoritesCount.toString(),
            accent = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatPillCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clip(MaterialTheme.shapes.medium),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Column {
                Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
