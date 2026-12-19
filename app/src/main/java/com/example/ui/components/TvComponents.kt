package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.WatchProgressEntity
import com.example.model.ContentKind
import com.example.model.DeviceMode
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.OnAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun DeviceModeToggleBar(
    currentMode: DeviceMode,
    onSelectMode: (DeviceMode) -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .testTag("device_mode_toggle_bar"),
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder),
    ) {
        Row(
            modifier = Modifier
                .padding(4.dp)
                .then(if (compact) Modifier else Modifier.fillMaxWidth()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DeviceModeOptionButton(
                label = if (compact) "Móvil" else "Smartphone / Android",
                icon = Icons.Filled.Smartphone,
                selected = currentMode == DeviceMode.MOBILE,
                accent = accent,
                onClick = { onSelectMode(DeviceMode.MOBILE) },
                modifier = (if (compact) Modifier else Modifier.weight(1f))
                    .testTag("device_mode_option_mobile"),
            )
            DeviceModeOptionButton(
                label = if (compact) "TV" else "TV / Google TV",
                icon = Icons.Filled.Tv,
                selected = currentMode == DeviceMode.TV,
                accent = accent,
                onClick = { onSelectMode(DeviceMode.TV) },
                modifier = (if (compact) Modifier else Modifier.weight(1f))
                    .testTag("device_mode_option_tv"),
            )
        }
    }
}

@Composable
private fun DeviceModeOptionButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> accent
            isFocused -> ObsidianSurfaceHigh
            else -> Color.Transparent
        },
        animationSpec = tween(160),
        label = "modeOptionBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) OnAmber else if (isFocused) Color.White else TextSecondary,
        animationSpec = tween(160),
        label = "modeOptionFg",
    )
    val borderStroke = when {
        isFocused && !selected -> BorderStroke(2.dp, accent)
        isFocused && selected -> BorderStroke(2.dp, Color.White.copy(alpha = 0.85f))
        else -> null
    }

    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = borderStroke,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class TvSidebarEntry(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val badge: String? = null,
)

@Composable
fun TvNavigationSidebar(
    currentRouteKey: String,
    remindersCount: Int,
    onNavigate: (String) -> Unit,
    onOpenMultiView: () -> Unit,
    onOpenEpg: () -> Unit,
    onSwitchToMobile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val primaryItems = listOf(
        TvSidebarEntry("home", "Inicio", Icons.Filled.Home),
        TvSidebarEntry("live", "En vivo", Icons.Filled.LiveTv),
        TvSidebarEntry("movies", "Películas", Icons.Filled.Movie),
        TvSidebarEntry("series", "Series", Icons.Filled.Tv),
        TvSidebarEntry("favorites", "Mi lista", Icons.Filled.Favorite),
        TvSidebarEntry("search", "Buscar", Icons.Filled.Search),
        TvSidebarEntry("playlists", "Listas", Icons.Filled.FolderOpen),
    )
    val utilityItems = listOf(
        TvSidebarEntry("multiview", "Multivista", Icons.Filled.GridView),
        TvSidebarEntry(
            key = "epg",
            label = "Guía EPG",
            icon = if (remindersCount > 0) Icons.Filled.NotificationsActive else Icons.Filled.Notifications,
            badge = if (remindersCount > 0) remindersCount.toString() else null,
        ),
        TvSidebarEntry("settings", "Ajustes", Icons.Filled.Settings),
    )

    Surface(
        modifier = modifier
            .width(214.dp)
            .fillMaxHeight()
            .border(width = 1.dp, color = ObsidianBorder),
        color = ObsidianSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.gorilla_brand_logo),
                    contentDescription = "Logo GorillaTV",
                    modifier = Modifier.size(34.dp),
                    contentScale = ContentScale.Fit,
                )
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Gorilla",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "TV",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = accent.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = "MODO TV",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = ObsidianBorder)
            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                primaryItems.forEach { entry ->
                    TvSidebarButton(
                        entry = entry,
                        selected = currentRouteKey == entry.key,
                        accent = accent,
                        onClick = { onNavigate(entry.key) },
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(6.dp))
                utilityItems.forEach { entry ->
                    TvSidebarButton(
                        entry = entry,
                        selected = entry.key == "settings" && currentRouteKey == "settings",
                        accent = accent,
                        onClick = {
                            when (entry.key) {
                                "multiview" -> onOpenMultiView()
                                "epg" -> onOpenEpg()
                                else -> onNavigate(entry.key)
                            }
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = ObsidianBorder)
            Spacer(modifier = Modifier.height(8.dp))

            TvSidebarButton(
                entry = TvSidebarEntry("switch_mobile", "Versión Móvil", Icons.Filled.Smartphone),
                selected = false,
                accent = accent,
                onClick = onSwitchToMobile,
            )
        }
    }
}

@Composable
private fun TvSidebarButton(
    entry: TvSidebarEntry,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.03f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tvNavScale",
    )
    val bg = when {
        isFocused -> accent.copy(alpha = if (selected) 0.28f else 0.16f)
        selected -> accent.copy(alpha = 0.18f)
        else -> Color.Transparent
    }
    val fg = when {
        isFocused || selected -> accent
        else -> TextSecondary
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(12.dp))
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .testTag("tv_sidebar_${entry.key}"),
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = if (isFocused) BorderStroke(2.dp, accent) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = entry.icon,
                contentDescription = entry.label,
                tint = fg,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = entry.label,
                style = MaterialTheme.typography.titleSmall,
                color = if (isFocused || selected) Color.White else TextSecondary,
                fontWeight = if (selected || isFocused) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (entry.badge != null) {
                Surface(shape = CircleShape, color = accent) {
                    Text(
                        text = entry.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = OnAmber,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun TvHeroBanner(
    activePlaylists: List<PlaylistEntity>,
    featuredChannel: ChannelEntity?,
    channelCount: Int,
    onPlayFeatured: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onLoadDemo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    var playFocused by remember { mutableStateOf(false) }
    var secondaryFocused by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tv_hero_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianBorder),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.hero_cinema_bg_1797521555975),
                contentDescription = "Fondo destacado TV",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.96f),
                                ObsidianBg.copy(alpha = 0.80f),
                                ObsidianBg.copy(alpha = 0.25f),
                            )
                        )
                    )
            )
            Image(
                painter = painterResource(id = R.drawable.gorilla_brand_logo),
                contentDescription = null,
                alpha = 0.35f,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 36.dp)
                    .size(150.dp),
                contentScale = ContentScale.Fit,
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.2f),
                ) {
                    Text(
                        text = if (activePlaylists.isNotEmpty()) {
                            "GOOGLE TV • ${activePlaylists.size} LISTA(S) • $channelCount TÍTULOS"
                        } else {
                            "EXPERIENCIA ANDROID TV / GOOGLE TV"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }

                Column(modifier = Modifier.fillMaxWidth(0.72f)) {
                    Text(
                        text = featuredChannel?.name ?: "GorillaTV listo para tu televisor",
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (featuredChannel != null) {
                            "${featuredChannel.groupTitle} • Usa las flechas y OK de tu control remoto para navegar."
                        } else {
                            "Conecta tu lista M3U o Xtream Codes, o prueba los canales demo en pantalla grande."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (featuredChannel != null) {
                            Button(
                                onClick = onPlayFeatured,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = OnAmber,
                                ),
                                border = if (playFocused) BorderStroke(2.5.dp, Color.White) else null,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .onFocusChanged { playFocused = it.isFocused }
                                    .testTag("tv_hero_play_button"),
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Text(
                                    "Ver ahora",
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenPlaylists,
                                border = BorderStroke(
                                    if (secondaryFocused) 2.5.dp else 1.dp,
                                    if (secondaryFocused) accent else ObsidianBorder,
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .onFocusChanged { secondaryFocused = it.isFocused }
                                    .testTag("tv_hero_playlists_button"),
                            ) {
                                Text("Mis listas", color = if (secondaryFocused) accent else Color.White)
                            }
                        } else {
                            Button(
                                onClick = onOpenPlaylists,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = OnAmber,
                                ),
                                border = if (playFocused) BorderStroke(2.5.dp, Color.White) else null,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .onFocusChanged { playFocused = it.isFocused }
                                    .testTag("tv_hero_connect_button"),
                            ) {
                                Icon(Icons.Filled.AddLink, contentDescription = null)
                                Text(
                                    "Conectar lista",
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                            }
                            OutlinedButton(
                                onClick = onLoadDemo,
                                border = BorderStroke(
                                    if (secondaryFocused) 2.5.dp else 1.dp,
                                    if (secondaryFocused) accent else accent.copy(alpha = 0.55f),
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .onFocusChanged { secondaryFocused = it.isFocused }
                                    .testTag("tv_hero_demo_button"),
                            ) {
                                Text("Probar demo", color = accent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TvChannelPosterCard(
    channel: ChannelEntity,
    currentEpg: EpgProgramEntity? = null,
    isPlayingNow: Boolean = false,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.05f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tvPosterScale",
    )
    val accent = MaterialTheme.colorScheme.primary
    val borderColor by animateColorAsState(
        targetValue = if (isFocused || isPlayingNow) accent else ObsidianBorder,
        animationSpec = tween(160),
        label = "tvPosterBorder",
    )

    Card(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onPlay)
            .testTag("tv_channel_card_${channel.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isFocused || isPlayingNow) ObsidianSurfaceHigh else ObsidianSurface,
        ),
        border = BorderStroke(if (isFocused) 2.5.dp else if (isPlayingNow) 1.8.dp else 1.dp, borderColor),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .background(Brush.linearGradient(listOf(ObsidianSurfaceHigh, ObsidianSurfaceVariant))),
                contentAlignment = Alignment.Center,
            ) {
                if (channel.logoUrl.isNotBlank()) {
                    AsyncImage(
                        model = channel.logoUrl,
                        contentDescription = "Logo de ${channel.name}",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (channel.kind == ContentKind.LIVE) 12.dp else 0.dp),
                        contentScale = if (channel.kind == ContentKind.LIVE) ContentScale.Fit else ContentScale.Crop,
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.gorilla_brand_logo),
                        contentDescription = null,
                        alpha = 0.28f,
                        modifier = Modifier.size(60.dp),
                        contentScale = ContentScale.Fit,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ObsidianBg.copy(alpha = 0.4f),
                                    Color.Transparent,
                                    ObsidianBg.copy(alpha = 0.65f),
                                )
                            )
                        )
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                ) {
                    KindPill(kind = channel.kind, isActive = isPlayingNow)
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("tv_fav_toggle_${channel.id}"),
                ) {
                    Icon(
                        imageVector = if (channel.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (channel.isFavorite) "Quitar de favoritos" else "Añadir a favoritos",
                        tint = if (channel.isFavorite) accent else Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = currentEpg?.title ?: channel.groupTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (currentEpg != null) MaterialTheme.colorScheme.onPrimaryContainer else TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (currentEpg != null && currentEpg.endMs > currentEpg.startMs) {
                    val now = System.currentTimeMillis()
                    val progress = ((now - currentEpg.startMs).toFloat() /
                        (currentEpg.endMs - currentEpg.startMs).toFloat()).coerceIn(0f, 1f)
                    Spacer(modifier = Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        color = accent,
                        trackColor = ObsidianSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun TvContinueCard(
    item: WatchProgressEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.05f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tvContinueScale",
    )
    val accent = MaterialTheme.colorScheme.primary
    val progress = if (item.durationMs > 0L) {
        (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0.03f, 1f)
    } else 1f

    Card(
        modifier = modifier
            .width(268.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .testTag("tv_continue_card_${item.channelId}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isFocused) ObsidianSurfaceHigh else ObsidianSurface,
        ),
        border = BorderStroke(if (isFocused) 2.5.dp else 1.dp, if (isFocused) accent else ObsidianBorder),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ChannelLogoBadge(
                    name = item.title,
                    logoUrl = item.logoUrl,
                    kind = item.kind,
                    size = 52.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = item.groupTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Continuar",
                    tint = if (isFocused) accent else TextSecondary,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape),
                color = accent,
                trackColor = ObsidianSurfaceVariant,
            )
        }
    }
}
