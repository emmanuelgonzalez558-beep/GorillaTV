package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.ProgramReminderEntity
import com.example.model.ContentKind
import com.example.ui.components.ChannelMediaCard
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GlobalSearchScreen(
    channels: List<ChannelEntity>,
    epgByChannel: Map<String, List<EpgProgramEntity>>,
    reminders: List<ProgramReminderEntity>,
    hiddenCategories: Set<String>,
    activePlayingChannelId: Long?,
    onPlayOrOpenChannel: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onScheduleReminder: (ChannelEntity, EpgProgramEntity) -> Unit,
    onCancelReminder: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    var query by rememberSaveable { mutableStateOf("") }
    var pendingReminder by remember { mutableStateOf<Pair<ChannelEntity, EpgProgramEntity>?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val pending = pendingReminder
        pendingReminder = null
        if (granted && pending != null) {
            onScheduleReminder(pending.first, pending.second)
        }
    }

    val requestSchedule: (ChannelEntity, EpgProgramEntity) -> Unit = { ch, prog ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) onScheduleReminder(ch, prog)
            else {
                pendingReminder = ch to prog
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            onScheduleReminder(ch, prog)
        }
    }

    val visibleChannels = remember(channels, hiddenCategories) {
        val hiddenLower = hiddenCategories.map { it.trim().lowercase(Locale.ROOT) }.toSet()
        channels.filter { it.groupTitle.trim().lowercase(Locale.ROOT) !in hiddenLower }
    }
    val q = query.trim()

    val liveMatches = remember(visibleChannels, q) {
        if (q.isEmpty()) emptyList()
        else visibleChannels.filter {
            it.kind == ContentKind.LIVE &&
                (it.name.contains(q, true) || it.groupTitle.contains(q, true))
        }.take(20)
    }

    val movieMatches = remember(visibleChannels, q) {
        if (q.isEmpty()) emptyList()
        else visibleChannels.filter {
            it.kind == ContentKind.MOVIE &&
                (it.name.contains(q, true) || it.groupTitle.contains(q, true) || it.cast.contains(q, true))
        }.take(20)
    }

    val seriesMatches = remember(visibleChannels, q) {
        if (q.isEmpty()) emptyList()
        else visibleChannels.filter {
            it.kind == ContentKind.SERIES &&
                (it.name.contains(q, true) || it.groupTitle.contains(q, true) || it.cast.contains(q, true))
        }.take(20)
    }

    val epgMatches = remember(visibleChannels, epgByChannel, q) {
        if (q.isEmpty()) emptyList()
        else {
            val byTvg = visibleChannels.filter { it.tvgId.isNotBlank() }.associateBy { it.tvgId }
            val now = System.currentTimeMillis()
            epgByChannel.values.flatten()
                .filter {
                    it.endMs >= now &&
                        (it.title.contains(q, true) || it.description.contains(q, true))
                }
                .sortedBy { it.startMs }
                .mapNotNull { prog -> byTvg[prog.tvgId]?.let { it to prog } }
                .take(20)
        }
    }

    val reminderKeys = remember(reminders) { reminders.map { it.reminderKey }.toSet() }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1000.dp)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Buscar canales, películas, series o programas EPG...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Buscar", tint = accent) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { query = "" },
                            modifier = Modifier.testTag("global_search_clear"),
                        ) {
                            Icon(Icons.Filled.Clear, contentDescription = "Limpiar búsqueda")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianSurface,
                    unfocusedContainerColor = ObsidianSurface,
                    focusedBorderColor = accent,
                    unfocusedBorderColor = ObsidianBorder,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_search_input"),
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (q.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Escribe para buscar al mismo tiempo en TV en vivo, películas, series y la guía EPG.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            } else if (liveMatches.isEmpty() && movieMatches.isEmpty() && seriesMatches.isEmpty() && epgMatches.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Sin resultados para \"$q\".",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (epgMatches.isNotEmpty()) {
                        item {
                            Text(
                                text = "Programas y eventos (EPG) · ${epgMatches.size}",
                                style = MaterialTheme.typography.titleMedium,
                                color = accent,
                            )
                        }
                        items(epgMatches, key = { "epg_${it.second.tvgId}_${it.second.startMs}_${it.second.id}" }) { (ch, prog) ->
                            val key = "${prog.tvgId}_${prog.startMs}"
                            val hasRem = key in reminderKeys
                            val isLiveNow = System.currentTimeMillis() in prog.startMs..prog.endMs
                            var focused by remember { mutableStateOf(false) }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ObsidianSurfaceHigh,
                                border = BorderStroke(if (focused) 1.6.dp else 1.dp, if (focused) accent else ObsidianBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { focused = it.isFocused }
                                    .focusable()
                                    .clickable { onPlayOrOpenChannel(ch) },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${timeFmt.format(Date(prog.startMs))} - ${timeFmt.format(Date(prog.endMs))} · ${ch.name}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = prog.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (!isLiveNow) {
                                        IconButton(
                                            onClick = { if (hasRem) onCancelReminder(key) else requestSchedule(ch, prog) },
                                            modifier = Modifier.testTag("search_rem_$key"),
                                        ) {
                                            Icon(
                                                imageVector = if (hasRem) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsNone,
                                                contentDescription = if (hasRem) "Quitar recordatorio" else "Recordar programa",
                                                tint = if (hasRem) accent else TextSecondary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (liveMatches.isNotEmpty()) {
                        item {
                            Text(
                                text = "TV en vivo · ${liveMatches.size}",
                                style = MaterialTheme.typography.titleMedium,
                                color = accent,
                            )
                        }
                        items(liveMatches, key = { "slive_${it.id}" }) { ch ->
                            ChannelMediaCard(
                                channel = ch,
                                isPlayingNow = ch.id == activePlayingChannelId,
                                onPlay = { onPlayOrOpenChannel(ch) },
                                onToggleFavorite = { onToggleFavorite(ch) },
                            )
                        }
                    }

                    if (movieMatches.isNotEmpty()) {
                        item {
                            Text(
                                text = "Películas · ${movieMatches.size}",
                                style = MaterialTheme.typography.titleMedium,
                                color = accent,
                            )
                        }
                        items(movieMatches, key = { "smovie_${it.id}" }) { ch ->
                            ChannelMediaCard(
                                channel = ch,
                                isPlayingNow = ch.id == activePlayingChannelId,
                                onPlay = { onPlayOrOpenChannel(ch) },
                                onToggleFavorite = { onToggleFavorite(ch) },
                            )
                        }
                    }

                    if (seriesMatches.isNotEmpty()) {
                        item {
                            Text(
                                text = "Series · ${seriesMatches.size}",
                                style = MaterialTheme.typography.titleMedium,
                                color = accent,
                            )
                        }
                        items(seriesMatches, key = { "sseries_${it.id}" }) { ch ->
                            ChannelMediaCard(
                                channel = ch,
                                isPlayingNow = ch.id == activePlayingChannelId,
                                onPlay = { onPlayOrOpenChannel(ch) },
                                onToggleFavorite = { onToggleFavorite(ch) },
                            )
                        }
                    }
                }
            }
        }
    }
}
