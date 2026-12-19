package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.media3.cast.MediaRouteButton
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.ContentFrame
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.WatchProgressEntity
import com.example.model.ContentKind
import com.example.player.PlayerPlaybackState
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TealSecondary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.CategorySorter
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
@Composable
fun GorillaCastButton(
    isRemoteCast: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = if (isRemoteCast) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
) {
    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("cast_route_button"),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides tint) {
            MediaRouteButton(
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
            )
        }
    }
}

@Composable
fun ChannelLogoBadge(
    name: String,
    logoUrl: String,
    kind: ContentKind,
    size: Dp = 52.dp,
) {
    val accent = MaterialTheme.colorScheme.primary
    val initials = name.trim()
        .split(Regex("""\s+"""))
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifEmpty { "TV" }

    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(ObsidianSurfaceHigh, ObsidianSurfaceVariant)))
            .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleMedium,
            color = accent,
            fontWeight = FontWeight.Bold,
        )
        if (logoUrl.isNotBlank()) {
            AsyncImage(
                model = logoUrl,
                contentDescription = "Logo de $name",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
                    .clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Fit,
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.gorilla_brand_logo),
                contentDescription = null,
                alpha = 0.22f,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
                contentScale = ContentScale.Fit,
            )
        }
    }
}

@Composable
fun ChannelMediaCard(
    channel: ChannelEntity,
    currentEpg: EpgProgramEntity? = null,
    isPlayingNow: Boolean = false,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.03f else 1f,
        animationSpec = tween(180),
        label = "cardFocusScale",
    )
    val accent = MaterialTheme.colorScheme.primary
    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused || isPlayingNow -> accent
            else -> ObsidianBorder
        },
        animationSpec = tween(200),
        label = "cardBorderColor",
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .testTag("channel_card_${channel.id}")
            .clickable(onClick = onPlay),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isPlayingNow || isFocused) ObsidianSurfaceHigh else ObsidianSurface,
        ),
        border = BorderStroke(if (isPlayingNow || isFocused) 1.8.dp else 1.dp, borderColor),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ChannelLogoBadge(
                    name = channel.name,
                    logoUrl = channel.logoUrl,
                    kind = channel.kind,
                    size = 54.dp,
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        KindPill(kind = channel.kind, isActive = isPlayingNow)
                        Text(
                            text = channel.groupTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (currentEpg != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = currentEpg.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("favorite_toggle_${channel.id}"),
                ) {
                    Icon(
                        imageVector = if (channel.isFavorite) {
                            Icons.Filled.Favorite
                        } else {
                            Icons.Outlined.FavoriteBorder
                        },
                        contentDescription = if (channel.isFavorite) {
                            "Quitar de favoritos"
                        } else {
                            "Añadir a favoritos"
                        },
                        tint = if (channel.isFavorite) accent else TextSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            if (currentEpg != null && currentEpg.endMs > currentEpg.startMs) {
                val now = System.currentTimeMillis()
                val progress = ((now - currentEpg.startMs).toFloat() /
                    (currentEpg.endMs - currentEpg.startMs).toFloat()).coerceIn(0f, 1f)
                Spacer(modifier = Modifier.height(10.dp))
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

@Composable
fun ChannelGridCard(
    channel: ChannelEntity,
    currentEpg: EpgProgramEntity? = null,
    isPlayingNow: Boolean = false,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.03f else 1f,
        animationSpec = tween(180),
        label = "gridCardFocusScale",
    )
    val accent = MaterialTheme.colorScheme.primary
    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused || isPlayingNow -> accent
            else -> ObsidianBorder
        },
        animationSpec = tween(200),
        label = "gridCardBorderColor",
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .testTag("channel_grid_card_${channel.id}")
            .clickable(onClick = onPlay),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isPlayingNow || isFocused) ObsidianSurfaceHigh else ObsidianSurface,
        ),
        border = BorderStroke(if (isPlayingNow || isFocused) 1.8.dp else 1.dp, borderColor),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .background(Brush.linearGradient(listOf(ObsidianSurfaceHigh, ObsidianSurfaceVariant))),
                contentAlignment = Alignment.Center,
            ) {
                if (channel.logoUrl.isNotBlank()) {
                    AsyncImage(
                        model = channel.logoUrl,
                        contentDescription = "Portada de ${channel.name}",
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
                        modifier = Modifier.size(64.dp),
                        contentScale = ContentScale.Fit,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ObsidianBg.copy(alpha = 0.45f),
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
                        .testTag("grid_favorite_toggle_${channel.id}"),
                ) {
                    Icon(
                        imageVector = if (channel.isFavorite) {
                            Icons.Filled.Favorite
                        } else {
                            Icons.Outlined.FavoriteBorder
                        },
                        contentDescription = if (channel.isFavorite) {
                            "Quitar de favoritos"
                        } else {
                            "Añadir a favoritos"
                        },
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
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = currentEpg?.title ?: channel.groupTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (currentEpg != null) MaterialTheme.colorScheme.onPrimaryContainer else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (currentEpg != null && currentEpg.endMs > currentEpg.startMs) {
                    val now = System.currentTimeMillis()
                    val progress = ((now - currentEpg.startMs).toFloat() /
                        (currentEpg.endMs - currentEpg.startMs).toFloat()).coerceIn(0f, 1f)
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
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
fun KindPill(
    kind: ContentKind,
    isActive: Boolean = false,
) {
    val accent = MaterialTheme.colorScheme.primary
    val bg = when {
        isActive -> accent
        kind == ContentKind.LIVE -> LiveGreen.copy(alpha = 0.16f)
        kind == ContentKind.MOVIE -> MaterialTheme.colorScheme.primaryContainer
        else -> TealSecondary.copy(alpha = 0.16f)
    }
    val fg = when {
        isActive -> ObsidianBg
        kind == ContentKind.LIVE -> LiveGreen
        kind == ContentKind.MOVIE -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> TealSecondary
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg,
    ) {
        Text(
            text = if (isActive) "REPRODUCIENDO" else kind.displayName.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun ContinueWatchingCard(
    item: WatchProgressEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.04f else 1f,
        animationSpec = tween(180),
        label = "continueScale",
    )
    val accent = MaterialTheme.colorScheme.primary
    val progress = if (item.durationMs > 0L) {
        (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0.02f, 1f)
    } else {
        1f
    }

    Card(
        modifier = modifier
            .width(220.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .testTag("continue_card_${item.channelId}")
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isFocused) ObsidianSurfaceHigh else ObsidianSurface,
        ),
        border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, if (isFocused) accent else ObsidianBorder),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ChannelLogoBadge(
                    name = item.title,
                    logoUrl = item.logoUrl,
                    kind = item.kind,
                    size = 44.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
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
            }
            Spacer(modifier = Modifier.height(10.dp))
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

@OptIn(UnstableApi::class)
@Composable
fun FloatingMiniPlayerWindow(
    player: Player?,
    playbackState: PlayerPlaybackState,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val channel = playbackState.activeChannel ?: return
    val accent = MaterialTheme.colorScheme.primary
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    Surface(
        modifier = modifier
            .offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) }
            .width(220.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    dragX = (dragX + dragAmount.x).coerceIn(-600f, 40f)
                    dragY = (dragY + dragAmount.y).coerceIn(-900f, 40f)
                }
            }
            .testTag("floating_mini_player")
            .clickable(onClick = onExpand),
        shape = MaterialTheme.shapes.large,
        color = Color.Black,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.75f)),
        shadowElevation = 12.dp,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                key(playbackState.deviceInfo) {
                    if (playbackState.isRemoteCast) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ObsidianSurfaceHigh)
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CastConnected,
                                contentDescription = "Chromecast activo",
                                tint = accent,
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Chromecast activo",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                            )
                        }
                    } else if (player != null) {
                        ContentFrame(
                            player = player,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    }
                }

                if (playbackState.subtitlesEnabled && playbackState.activeSubtitleText.isNotBlank()) {
                    Text(
                        text = playbackState.activeSubtitleText,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(listOf(ObsidianBg.copy(alpha = 0.8f), Color.Transparent))
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onExpand,
                        modifier = Modifier.testTag("mini_player_expand"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInFull,
                            contentDescription = "Pantalla completa",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("mini_player_close"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Cerrar reproductor",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianSurfaceHigh)
                    .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_player_play_pause"),
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Pausar" else "Reproducir",
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

data class DrawerNavOption(
    val routeKey: String,
    val label: String,
    val icon: ImageVector,
    val count: Int = 0,
)

@Composable
fun GorillaDrawerContent(
    navOptions: List<DrawerNavOption>,
    currentRouteKey: String,
    activeSectionLabel: String,
    categoryCounts: List<Pair<String, Int>>,
    selectedCategory: String,
    pinnedCategories: Set<String> = emptySet(),
    onOpenCategoryManager: () -> Unit = {},
    onSelectSection: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onOpenMultiView: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefreshActive: () -> Unit,
    onCloseDrawer: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val isCatalogSection = currentRouteKey in setOf("live", "movies", "series")
    var sectionsCollapsed by remember(currentRouteKey) {
        mutableStateOf(isCatalogSection)
    }

    ModalDrawerSheet(
        drawerContainerColor = ObsidianSurface,
        drawerContentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.width(320.dp),
    ) {
        Column(modifier = Modifier.fillMaxHeight()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.gorilla_brand_logo),
                        contentDescription = "Logo GorillaTV",
                        modifier = Modifier.size(36.dp),
                        contentScale = ContentScale.Fit,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Gorilla",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "TV",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                    }
                }
                IconButton(
                    onClick = onCloseDrawer,
                    modifier = Modifier.testTag("drawer_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Cerrar menú",
                    )
                }
            }

            HorizontalDivider(color = ObsidianBorder)

            if (sectionsCollapsed) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { sectionsCollapsed = false }
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("drawer_expand_sections_bar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val activeOpt = navOptions.firstOrNull { it.routeKey == currentRouteKey }
                        if (activeOpt != null) {
                            Icon(
                                imageVector = activeOpt.icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            text = activeSectionLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.sizeIn(minHeight = 40.dp),
                    ) {
                        Text(
                            text = "Secciones",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                        )
                        Icon(
                            imageVector = Icons.Filled.ExpandMore,
                            contentDescription = "Mostrar secciones",
                            tint = TextSecondary,
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (isCatalogSection) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { sectionsCollapsed = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("drawer_collapse_sections_bar"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "SECCIONES",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMuted,
                            )
                            Icon(
                                imageVector = Icons.Filled.ExpandLess,
                                contentDescription = "Minimizar secciones",
                                tint = TextSecondary,
                            )
                        }
                    }
                    navOptions.forEach { opt ->
                        val selected = opt.routeKey == currentRouteKey
                        NavigationDrawerItem(
                            label = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(opt.label)
                                    if (opt.count > 0) {
                                        Text(
                                            text = opt.count.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                        )
                                    }
                                }
                            },
                            icon = { Icon(opt.icon, contentDescription = null) },
                            selected = selected,
                            onClick = {
                                onSelectSection(opt.routeKey)
                                if (opt.routeKey in setOf("live", "movies", "series")) {
                                    sectionsCollapsed = true
                                } else {
                                    onCloseDrawer()
                                }
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = accent.copy(alpha = 0.18f),
                                selectedIconColor = accent,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                unselectedContainerColor = Color.Transparent,
                                unselectedTextColor = TextSecondary,
                                unselectedIconColor = TextSecondary,
                            ),
                            modifier = Modifier.testTag("drawer_nav_${opt.routeKey}"),
                        )
                    }
                }
            }

            if (categoryCounts.isNotEmpty()) {
                HorizontalDivider(color = ObsidianBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "CATEGORÍAS • ${activeSectionLabel.uppercase()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Gestionar",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable {
                                onCloseDrawer()
                                onOpenCategoryManager()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("drawer_manage_categories_button"),
                    )
                    Text(
                        text = "${categoryCounts.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    item(key = "cat_all") {
                        NavigationDrawerItem(
                            label = { Text("Todas las categorías") },
                            selected = selectedCategory == "Todos",
                            onClick = {
                                onSelectCategory("Todos")
                                onCloseDrawer()
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = accent.copy(alpha = 0.16f),
                                selectedTextColor = accent,
                                unselectedContainerColor = Color.Transparent,
                                unselectedTextColor = TextSecondary,
                            ),
                            modifier = Modifier.testTag("drawer_cat_Todos"),
                        )
                    }
                    items(categoryCounts, key = { it.first }) { (group, count) ->
                        val active = group == selectedCategory
                        val isAdult = CategorySorter.isAdultCategory(group)
                        val isPinned = pinnedCategories.any { it.equals(group, ignoreCase = true) }
                        NavigationDrawerItem(
                            label = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (isPinned) "★ $group" else group,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (isAdult) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = ErrorRed.copy(alpha = 0.18f),
                                            modifier = Modifier.padding(end = 6.dp),
                                        ) {
                                            Text(
                                                text = "18+",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ErrorRed,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = count.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                    )
                                }
                            },
                            selected = active,
                            onClick = {
                                onSelectCategory(group)
                                onCloseDrawer()
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = accent.copy(alpha = 0.16f),
                                selectedTextColor = accent,
                                unselectedContainerColor = Color.Transparent,
                                unselectedTextColor = TextSecondary,
                            ),
                            modifier = Modifier.testTag("drawer_cat_$group"),
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            HorizontalDivider(color = ObsidianBorder)
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onOpenMultiView()
                            onCloseDrawer()
                        },
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("drawer_multiview_button"),
                    ) {
                        Icon(Icons.Filled.GridView, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Multivista", modifier = Modifier.padding(start = 6.dp), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            onRefreshActive()
                            onCloseDrawer()
                        },
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("drawer_refresh_button"),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Actualizar", modifier = Modifier.padding(start = 6.dp), maxLines = 1)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onOpenPlaylists()
                            onCloseDrawer()
                        },
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("drawer_playlists_button"),
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Mis listas", modifier = Modifier.padding(start = 6.dp), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            onOpenSettings()
                            onCloseDrawer()
                        },
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("drawer_settings_button"),
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Ajustes", modifier = Modifier.padding(start = 6.dp), maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun ParentalPinDialog(
    expectedPin: String,
    title: String = "Control parental",
    subtitle: String = "Introduce el PIN de 4 dígitos para acceder",
    onDismiss: () -> Unit,
    onSuccess: () -> Unit,
) {
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf("") }
    val accent = MaterialTheme.colorScheme.primary

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = ObsidianSurface,
            border = BorderStroke(1.dp, ObsidianBorder),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(32.dp),
                )
                Text(text = title, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(4) { idx ->
                        val filled = idx < entered.length
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (filled) accent.copy(alpha = 0.18f) else ObsidianSurfaceVariant)
                                .border(1.5.dp, if (filled) accent else ObsidianBorder, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (filled) "●" else "",
                                style = MaterialTheme.typography.titleLarge,
                                color = accent,
                            )
                        }
                    }
                }

                if (errorMsg.isNotEmpty()) {
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRed,
                    )
                }

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("DEL", "0", "CANCEL"),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            row.forEach { key ->
                                Button(
                                    onClick = {
                                        when (key) {
                                            "DEL" -> if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                            "CANCEL" -> onDismiss()
                                            else -> {
                                                if (entered.length < 4) {
                                                    entered += key
                                                    errorMsg = ""
                                                    if (entered.length == 4) {
                                                        if (entered == expectedPin) {
                                                            onSuccess()
                                                        } else {
                                                            errorMsg = "PIN incorrecto. Inténtalo de nuevo."
                                                            entered = ""
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ObsidianSurfaceHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("pin_key_$key"),
                                ) {
                                    when (key) {
                                        "DEL" -> Icon(
                                            Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = "Borrar dígito",
                                            modifier = Modifier.size(18.dp),
                                        )
                                        "CANCEL" -> Icon(
                                            Icons.Filled.Close,
                                            contentDescription = "Cancelar",
                                            modifier = Modifier.size(18.dp),
                                        )
                                        else -> Text(key, style = MaterialTheme.typography.titleMedium)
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
