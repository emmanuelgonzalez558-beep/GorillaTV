package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.CategorySorter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryManagerSheet(
    allCategories: List<String>,
    pinnedCategories: Set<String>,
    hiddenCategories: Set<String>,
    onTogglePin: (String) -> Unit,
    onToggleHide: (String) -> Unit,
    onShowAllHidden: () -> Unit,
    onDismiss: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sortedAll = remember(allCategories, pinnedCategories) {
        CategorySorter.sortCategories(
            categories = allCategories.filterNot { it.equals(CategorySorter.RECENT_CATEGORY, ignoreCase = true) },
            pinnedCategories = pinnedCategories,
            hiddenCategories = emptySet(),
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gestionar carpetas",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "Fija tus favoritas arriba u oculta las que no usas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                if (hiddenCategories.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onShowAllHidden,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("category_manager_show_all"),
                    ) {
                        Text("Mostrar (${hiddenCategories.size})", color = accent)
                    }
                }
            }

            HorizontalDivider(color = ObsidianBorder)

            if (sortedAll.isEmpty()) {
                Text(
                    text = "Aún no hay carpetas disponibles.",
                    color = TextSecondary,
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(sortedAll, key = { it }) { category ->
                        val isPinned = pinnedCategories.any { it.equals(category, ignoreCase = true) }
                        val isHidden = hiddenCategories.any { it.equals(category, ignoreCase = true) }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianSurfaceHigh,
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isPinned -> accent.copy(alpha = 0.65f)
                                    isHidden -> ObsidianBorder.copy(alpha = 0.5f)
                                    else -> ObsidianBorder
                                },
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = category,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isPinned) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isHidden) TextMuted else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (isPinned || isHidden) {
                                        Text(
                                            text = if (isPinned) "Fijada arriba" else "Oculta",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isPinned) accent else TextMuted,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onTogglePin(category) },
                                    modifier = Modifier.testTag("cat_pin_$category"),
                                ) {
                                    Icon(
                                        imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = if (isPinned) "Desfijar $category" else "Fijar $category",
                                        tint = if (isPinned) accent else TextSecondary,
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleHide(category) },
                                    modifier = Modifier.testTag("cat_hide_$category"),
                                ) {
                                    Icon(
                                        imageVector = if (isHidden) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                        contentDescription = if (isHidden) "Mostrar $category" else "Ocultar $category",
                                        tint = if (isHidden) accent else TextSecondary,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpgScheduleSheet(
    channels: List<ChannelEntity>,
    epgByChannel: Map<String, List<EpgProgramEntity>>,
    reminders: List<ProgramReminderEntity>,
    onPlayChannel: (ChannelEntity) -> Unit,
    onScheduleReminder: (ChannelEntity, EpgProgramEntity) -> Unit,
    onCancelReminder: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pendingReminder by remember { mutableStateOf<Pair<ChannelEntity, EpgProgramEntity>?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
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
            if (granted) {
                onScheduleReminder(ch, prog)
            } else {
                pendingReminder = ch to prog
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            onScheduleReminder(ch, prog)
        }
    }

    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val reminderKeys = remember(reminders) { reminders.map { it.reminderKey }.toSet() }
    val nowMs = System.currentTimeMillis()
    val channelsByTvg = remember(channels) {
        channels.filter { it.tvgId.isNotBlank() }.associateBy { it.tvgId }
    }
    val upcomingEntries = remember(epgByChannel, channelsByTvg, nowMs) {
        epgByChannel.values
            .flatten()
            .filter { it.endMs >= nowMs }
            .sortedBy { it.startMs }
            .mapNotNull { prog ->
                val ch = channelsByTvg[prog.tvgId] ?: return@mapNotNull null
                ch to prog
            }
            .take(60)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Guía de eventos y recordatorios",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "Activa la campana para recibir un aviso 5 minutos antes del inicio.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )

            if (reminders.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Tus recordatorios activos (${reminders.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = accent,
                        )
                        reminders.forEach { rem ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rem.programTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${rem.channelName} • ${timeFmt.format(Date(rem.startMs))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                                IconButton(
                                    onClick = { onCancelReminder(rem.reminderKey) },
                                    modifier = Modifier.testTag("epg_cancel_rem_${rem.reminderKey}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = "Cancelar recordatorio",
                                        tint = accent,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = ObsidianBorder)

            if (upcomingEntries.isEmpty()) {
                Text(
                    text = "No hay programación EPG cargada aún. Conecta una lista con guía XMLTV o Xtream Codes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(upcomingEntries, key = { "${it.second.tvgId}_${it.second.startMs}_${it.second.id}" }) { (ch, prog) ->
                        val remKey = "${prog.tvgId}_${prog.startMs}"
                        val hasReminder = remKey in reminderKeys
                        val isLiveNow = nowMs in prog.startMs..prog.endMs
                        var focused by remember { mutableStateOf(false) }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianSurfaceHigh,
                            border = BorderStroke(
                                if (focused) 1.6.dp else 1.dp,
                                when {
                                    focused -> accent
                                    isLiveNow -> LiveGreen.copy(alpha = 0.55f)
                                    else -> ObsidianBorder
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { focused = it.isFocused }
                                .focusable()
                                .clickable {
                                    onPlayChannel(ch)
                                    onDismiss()
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (isLiveNow) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = LiveGreen,
                                            ) {
                                                Text(
                                                    text = "AHORA",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ObsidianSurface,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${timeFmt.format(Date(prog.startMs))} - ${timeFmt.format(Date(prog.endMs))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                        )
                                        Text(
                                            text = ch.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = prog.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (isLiveNow) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Ver ahora",
                                        tint = LiveGreen,
                                        modifier = Modifier.size(22.dp),
                                    )
                                } else {
                                    IconButton(
                                        onClick = {
                                            if (hasReminder) onCancelReminder(remKey) else requestSchedule(ch, prog)
                                        },
                                        modifier = Modifier.testTag("epg_bell_$remKey"),
                                    ) {
                                        Icon(
                                            imageVector = if (hasReminder) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsNone,
                                            contentDescription = if (hasReminder) "Quitar recordatorio" else "Recordar programa",
                                            tint = if (hasReminder) accent else TextSecondary,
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
