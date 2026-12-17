package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.ContentFrame
import com.example.data.local.ChannelEntity
import com.example.model.ContentKind
import com.example.ui.components.ChannelLogoBadge
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnAmber
import com.example.ui.theme.TextSecondary

@OptIn(UnstableApi::class)
@Composable
fun MultiViewScreen(
    cellChannels: List<ChannelEntity?>,
    availableChannels: List<ChannelEntity>,
    onAssignCell: (index: Int, channel: ChannelEntity?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    var isGrid2x2 by remember { mutableStateOf(true) }
    var activeAudioIndex by remember { mutableIntStateOf(0) }
    var pickerCellIndex by remember { mutableStateOf<Int?>(null) }

    val players = remember {
        List(4) {
            ExoPlayer.Builder(context).build().apply {
                volume = 0f
                playWhenReady = true
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            players.forEach { it.release() }
        }
    }

    LaunchedEffect(cellChannels, isGrid2x2) {
        cellChannels.forEachIndexed { idx, channel ->
            val player = players[idx]
            val shouldPlay = idx == 0 || isGrid2x2
            if (channel != null && shouldPlay) {
                val currentId = player.currentMediaItem?.mediaId
                if (currentId != channel.id.toString()) {
                    player.setMediaItem(
                        MediaItem.Builder()
                            .setMediaId(channel.id.toString())
                            .setUri(channel.streamUrl)
                            .build()
                    )
                    player.prepare()
                    player.playWhenReady = true
                }
            } else {
                player.stop()
                player.clearMediaItems()
            }
        }
    }

    LaunchedEffect(activeAudioIndex) {
        players.forEachIndexed { idx, player ->
            player.volume = if (idx == activeAudioIndex) 1f else 0f
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = Color.Black,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("multiview_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Salir de multivista",
                            tint = Color.White,
                        )
                    }
                    Text(
                        text = "Multivista",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                    )
                }

                OutlinedButton(
                    onClick = { isGrid2x2 = !isGrid2x2 },
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("multiview_layout_toggle"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.GridView,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (isGrid2x2) "Cuadrícula 2×2" else "Vista 1×1",
                        color = accent,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }

            if (isGrid2x2) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MultiViewCell(
                            index = 0,
                            channel = cellChannels.getOrNull(0),
                            player = players[0],
                            isAudioActive = activeAudioIndex == 0,
                            onSelectAudio = { activeAudioIndex = 0 },
                            onPickChannel = { pickerCellIndex = 0 },
                            onClearCell = { onAssignCell(0, null) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        MultiViewCell(
                            index = 1,
                            channel = cellChannels.getOrNull(1),
                            player = players[1],
                            isAudioActive = activeAudioIndex == 1,
                            onSelectAudio = { activeAudioIndex = 1 },
                            onPickChannel = { pickerCellIndex = 1 },
                            onClearCell = { onAssignCell(1, null) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MultiViewCell(
                            index = 2,
                            channel = cellChannels.getOrNull(2),
                            player = players[2],
                            isAudioActive = activeAudioIndex == 2,
                            onSelectAudio = { activeAudioIndex = 2 },
                            onPickChannel = { pickerCellIndex = 2 },
                            onClearCell = { onAssignCell(2, null) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        MultiViewCell(
                            index = 3,
                            channel = cellChannels.getOrNull(3),
                            player = players[3],
                            isAudioActive = activeAudioIndex == 3,
                            onSelectAudio = { activeAudioIndex = 3 },
                            onPickChannel = { pickerCellIndex = 3 },
                            onClearCell = { onAssignCell(3, null) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            } else {
                MultiViewCell(
                    index = 0,
                    channel = cellChannels.getOrNull(0),
                    player = players[0],
                    isAudioActive = true,
                    onSelectAudio = { activeAudioIndex = 0 },
                    onPickChannel = { pickerCellIndex = 0 },
                    onClearCell = { onAssignCell(0, null) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            }
        }

        val cellToPick = pickerCellIndex
        if (cellToPick != null) {
            MultiViewChannelPickerDialog(
                channels = availableChannels.filter { it.kind != ContentKind.SERIES },
                onSelect = { ch ->
                    onAssignCell(cellToPick, ch)
                    pickerCellIndex = null
                },
                onDismiss = { pickerCellIndex = null },
            )
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun MultiViewCell(
    index: Int,
    channel: ChannelEntity?,
    player: ExoPlayer,
    isAudioActive: Boolean,
    onSelectAudio: () -> Unit,
    onPickChannel: () -> Unit,
    onClearCell: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianSurface)
            .border(
                width = if (isAudioActive && channel != null) 2.dp else 1.dp,
                color = if (isAudioActive && channel != null) accent else ObsidianBorder,
                shape = RoundedCornerShape(14.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (channel == null) {
            Button(
                onClick = onPickChannel,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ObsidianSurfaceHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.testTag("multiview_pick_cell_$index"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = accent)
                Text(
                    text = "Elegir señal ${index + 1}",
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        } else {
            ContentFrame(
                player = player,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = onSelectAudio),
                contentScale = ContentScale.Crop,
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .background(ObsidianBg.copy(alpha = 0.65f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Row {
                    IconButton(
                        onClick = onSelectAudio,
                        modifier = Modifier.testTag("multiview_audio_cell_$index"),
                    ) {
                        Icon(
                            imageVector = if (isAudioActive) {
                                Icons.AutoMirrored.Filled.VolumeUp
                            } else {
                                Icons.AutoMirrored.Filled.VolumeOff
                            },
                            contentDescription = if (isAudioActive) "Audio activo" else "Activar audio",
                            tint = if (isAudioActive) accent else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onPickChannel,
                        modifier = Modifier.testTag("multiview_swap_cell_$index"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = "Cambiar señal",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onClearCell,
                        modifier = Modifier.testTag("multiview_clear_cell_$index"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Quitar señal",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MultiViewChannelPickerDialog(
    channels: List<ChannelEntity>,
    onSelect: (ChannelEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val accent = MaterialTheme.colorScheme.primary
    val filtered = remember(channels, query) {
        if (query.isBlank()) channels.take(60)
        else channels.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.groupTitle.contains(query, ignoreCase = true)
        }.take(60)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = ObsidianSurface,
            border = BorderStroke(1.dp, ObsidianBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Seleccionar señal", style = MaterialTheme.typography.titleLarge)
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("multiview_picker_close"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar selector")
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Buscar canal o película...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("multiview_picker_search"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = ObsidianBorder,
                    ),
                )

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "No hay señales disponibles en las listas activas.",
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(filtered, key = { it.id }) { ch ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ObsidianSurfaceHigh)
                                    .clickable { onSelect(ch) }
                                    .padding(10.dp)
                                    .testTag("multiview_pick_item_${ch.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ChannelLogoBadge(
                                    name = ch.name,
                                    logoUrl = ch.logoUrl,
                                    kind = ch.kind,
                                    size = 38.dp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ch.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = ch.groupTitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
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
