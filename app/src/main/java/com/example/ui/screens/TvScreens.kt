package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.TvOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.WatchProgressEntity
import com.example.model.ContentKind
import com.example.model.DeviceMode
import com.example.ui.components.ChannelMediaCard
import com.example.ui.components.DeviceModeToggleBar
import com.example.ui.components.TvChannelPosterCard
import com.example.ui.components.TvContinueCard
import com.example.ui.components.TvHeroBanner
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.CatalogFilterState
import com.example.ui.viewmodel.CatalogViewMode
import com.example.ui.viewmodel.SortOrder
import com.example.util.CategorySorter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TvHomeScreen(
    playlists: List<PlaylistEntity>,
    activePlaylistIds: List<Long>,
    channels: List<ChannelEntity>,
    favorites: List<ChannelEntity>,
    watchProgress: List<WatchProgressEntity>,
    epgByChannel: Map<String, List<EpgProgramEntity>>,
    activePlayingChannelId: Long?,
    onSelectDeviceMode: (DeviceMode) -> Unit,
    onPlayOrOpenChannel: (ChannelEntity) -> Unit,
    onPlayWatchProgress: (WatchProgressEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onPlayRandom: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onLoadDemo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activePlaylists = playlists.filter { activePlaylistIds.contains(it.id) }
    val featuredChannel = favorites.firstOrNull() ?: channels.firstOrNull()
    val liveHighlights = remember(channels) {
        channels.filter { it.kind == ContentKind.LIVE }.take(18)
    }
    val movieHighlights = remember(channels) {
        channels.filter { it.kind == ContentKind.MOVIE }.take(18)
    }
    val seriesHighlights = remember(channels) {
        channels.filter { it.kind == ContentKind.SERIES }.take(18)
    }
    val nowMs = System.currentTimeMillis()
    val timeLabel = remember {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Inicio TV",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = "$timeLabel · ${channels.count { it.kind == ContentKind.LIVE }} en vivo · ${channels.count { it.kind != ContentKind.LIVE }} VOD/Series",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    IconButton(
                        onClick = onPlayRandom,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = ObsidianSurface,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.testTag("tv_home_random_button"),
                    ) {
                        Icon(Icons.Filled.Casino, contentDescription = "Reproducir canal al azar")
                    }
                    DeviceModeToggleBar(
                        currentMode = DeviceMode.TV,
                        onSelectMode = onSelectDeviceMode,
                        compact = true,
                    )
                }
            }
        }

        item {
            TvHeroBanner(
                activePlaylists = activePlaylists,
                featuredChannel = featuredChannel,
                channelCount = channels.size,
                onPlayFeatured = { featuredChannel?.let(onPlayOrOpenChannel) },
                onOpenPlaylists = onOpenPlaylists,
                onLoadDemo = onLoadDemo,
            )
        }

        if (watchProgress.isNotEmpty()) {
            item {
                TvSectionHeader(title = "Continuar viendo", count = "${watchProgress.size}")
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(watchProgress, key = { it.channelId }) { item ->
                        TvContinueCard(
                            item = item,
                            onClick = { onPlayWatchProgress(item) },
                        )
                    }
                }
            }
        }

        if (favorites.isNotEmpty()) {
            item {
                TvSectionHeader(title = "Mi lista", count = "${favorites.size}")
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(favorites.take(18), key = { "tv_fav_${it.id}" }) { channel ->
                        val currentEpg = epgByChannel[channel.tvgId]?.firstOrNull {
                            nowMs in it.startMs..it.endMs
                        }
                        TvChannelPosterCard(
                            channel = channel,
                            currentEpg = currentEpg,
                            isPlayingNow = channel.id == activePlayingChannelId,
                            onPlay = { onPlayOrOpenChannel(channel) },
                            onToggleFavorite = { onToggleFavorite(channel) },
                            modifier = Modifier.width(206.dp),
                        )
                    }
                }
            }
        }

        if (liveHighlights.isNotEmpty()) {
            item {
                TvSectionHeader(title = "TV en vivo", count = "${liveHighlights.size}")
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(liveHighlights, key = { "tv_live_${it.id}" }) { channel ->
                        val currentEpg = epgByChannel[channel.tvgId]?.firstOrNull {
                            nowMs in it.startMs..it.endMs
                        }
                        TvChannelPosterCard(
                            channel = channel,
                            currentEpg = currentEpg,
                            isPlayingNow = channel.id == activePlayingChannelId,
                            onPlay = { onPlayOrOpenChannel(channel) },
                            onToggleFavorite = { onToggleFavorite(channel) },
                            modifier = Modifier.width(206.dp),
                        )
                    }
                }
            }
        }

        if (movieHighlights.isNotEmpty()) {
            item {
                TvSectionHeader(title = "Películas destacadas", count = "${movieHighlights.size}")
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(movieHighlights, key = { "tv_mov_${it.id}" }) { channel ->
                        TvChannelPosterCard(
                            channel = channel,
                            isPlayingNow = channel.id == activePlayingChannelId,
                            onPlay = { onPlayOrOpenChannel(channel) },
                            onToggleFavorite = { onToggleFavorite(channel) },
                            modifier = Modifier.width(206.dp),
                        )
                    }
                }
            }
        }

        if (seriesHighlights.isNotEmpty()) {
            item {
                TvSectionHeader(title = "Series", count = "${seriesHighlights.size}")
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(seriesHighlights, key = { "tv_ser_${it.id}" }) { channel ->
                        TvChannelPosterCard(
                            channel = channel,
                            isPlayingNow = channel.id == activePlayingChannelId,
                            onPlay = { onPlayOrOpenChannel(channel) },
                            onToggleFavorite = { onToggleFavorite(channel) },
                            modifier = Modifier.width(206.dp),
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(48.dp)) }
    }
}

@Composable
private fun TvSectionHeader(title: String, count: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = ObsidianSurfaceHigh,
        ) {
            Text(
                text = count,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
fun TvCatalogScreen(
    mode: CatalogMode,
    allChannels: List<ChannelEntity>,
    filterState: CatalogFilterState,
    epgByChannel: Map<String, List<EpgProgramEntity>>,
    activePlayingChannelId: Long?,
    pinnedCategories: Set<String> = emptySet(),
    hiddenCategories: Set<String> = emptySet(),
    onSearchChange: (String) -> Unit,
    onSelectGroup: (String) -> Unit,
    onSelectSortOrder: (SortOrder) -> Unit,
    onViewModeChange: (CatalogViewMode) -> Unit,
    onOpenCategoryManager: () -> Unit,
    onPlayOrOpenChannel: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onOpenPlaylists: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val hiddenLower = remember(hiddenCategories) {
        hiddenCategories.map { it.trim().lowercase() }.toSet()
    }
    val modeChannels = remember(allChannels, mode, hiddenLower) {
        allChannels.filter { ch ->
            val hidden = mode != CatalogMode.FAVORITES && ch.groupTitle.trim().lowercase() in hiddenLower
            !hidden && when (mode) {
                CatalogMode.LIVE -> ch.kind == ContentKind.LIVE
                CatalogMode.MOVIES -> ch.kind == ContentKind.MOVIE
                CatalogMode.SERIES -> ch.kind == ContentKind.SERIES
                CatalogMode.FAVORITES -> ch.isFavorite
            }
        }
    }

    val categoryEntries = remember(modeChannels, mode, pinnedCategories, hiddenCategories) {
        val grouped = modeChannels.groupingBy { it.groupTitle }.eachCount()
            .entries
            .map { it.key to it.value }
            .toMutableList()
        if (mode != CatalogMode.FAVORITES && modeChannels.isNotEmpty()) {
            val hasRecent = grouped.any { it.first.equals(CategorySorter.RECENT_CATEGORY, ignoreCase = true) }
            if (!hasRecent) {
                grouped.add(0, CategorySorter.RECENT_CATEGORY to minOf(modeChannels.size, 60))
            }
        }
        val sorted = CategorySorter.sortCategoryCounts(
            items = grouped,
            pinnedCategories = pinnedCategories,
            hiddenCategories = if (mode == CatalogMode.FAVORITES) emptySet() else hiddenCategories,
        )
        listOf("Todos" to modeChannels.size) + sorted
    }

    val filtered = remember(modeChannels, filterState) {
        val q = filterState.searchQuery.trim()
        val baseList = if (filterState.selectedGroup == CategorySorter.RECENT_CATEGORY) {
            modeChannels.sortedByDescending { it.id }.take(60)
        } else {
            modeChannels.filter { ch ->
                filterState.selectedGroup == "Todos" || ch.groupTitle == filterState.selectedGroup
            }
        }
        val searched = baseList.filter { ch ->
            q.isEmpty() ||
                ch.name.contains(q, ignoreCase = true) ||
                ch.groupTitle.contains(q, ignoreCase = true) ||
                ch.cast.contains(q, ignoreCase = true)
        }
        when (filterState.sortOrder) {
            SortOrder.RECENT -> searched.sortedByDescending { it.id }
            SortOrder.AZ -> searched.sortedBy { it.name.lowercase() }
            SortOrder.ZA -> searched.sortedByDescending { it.name.lowercase() }
        }
    }

    val nowMs = System.currentTimeMillis()
    val sectionTitle = when (mode) {
        CatalogMode.LIVE -> "TV en vivo"
        CatalogMode.MOVIES -> "Películas"
        CatalogMode.SERIES -> "Series"
        CatalogMode.FAVORITES -> "Mi lista"
    }

    Row(modifier = modifier.fillMaxSize()) {
        // Left category pane (TiviMate / Google TV style)
        Surface(
            modifier = Modifier
                .width(232.dp)
                .fillMaxHeight(),
            color = ObsidianSurface.copy(alpha = 0.72f),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    IconButton(
                        onClick = onOpenCategoryManager,
                        modifier = Modifier.testTag("tv_manage_categories_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Gestionar carpetas",
                            tint = accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                HorizontalDivider(color = ObsidianBorder)
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(categoryEntries, key = { "tv_cat_${it.first}" }) { (cat, count) ->
                        val isSelected = filterState.selectedGroup == cat
                        val isPinned = pinnedCategories.any { it.equals(cat, ignoreCase = true) }
                        val isAdult = cat != "Todos" && CategorySorter.isAdultCategory(cat)
                        TvCategoryRowItem(
                            name = if (isPinned) "★ $cat" else cat,
                            count = count,
                            selected = isSelected,
                            isAdult = isAdult,
                            accent = accent,
                            onClick = { onSelectGroup(cat) },
                            modifier = Modifier.testTag("tv_cat_row_$cat"),
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(ObsidianBorder),
        )

        // Right content pane
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = filterState.searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tv_catalog_search_input"),
                    placeholder = {
                        Text(
                            text = "Filtrar en ${filterState.selectedGroup}...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextSecondary) },
                    trailingIcon = {
                        if (filterState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Limpiar búsqueda")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ObsidianSurface,
                        unfocusedContainerColor = ObsidianSurface,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = ObsidianBorder,
                    ),
                )

                SortOrder.entries.forEach { order ->
                    FilterChip(
                        selected = filterState.sortOrder == order,
                        onClick = { onSelectSortOrder(order) },
                        label = { Text(order.displayName, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent,
                            selectedLabelColor = OnAmber,
                        ),
                    )
                }

                IconButton(
                    onClick = { onViewModeChange(CatalogViewMode.GRID) },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (filterState.viewMode == CatalogViewMode.GRID) accent.copy(alpha = 0.2f) else ObsidianSurfaceHigh,
                        contentColor = if (filterState.viewMode == CatalogViewMode.GRID) accent else TextSecondary,
                    ),
                ) {
                    Icon(Icons.Filled.GridView, contentDescription = "Cuadrícula")
                }
                IconButton(
                    onClick = { onViewModeChange(CatalogViewMode.LIST) },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (filterState.viewMode == CatalogViewMode.LIST) accent.copy(alpha = 0.2f) else ObsidianSurfaceHigh,
                        contentColor = if (filterState.viewMode == CatalogViewMode.LIST) accent else TextSecondary,
                    ),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ViewList, contentDescription = "Lista")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Filled.TvOff, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(40.dp))
                        Text(
                            text = if (allChannels.isEmpty()) {
                                "No hay listas cargadas todavía."
                            } else {
                                "Sin resultados en esta categoría."
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                        if (allChannels.isEmpty()) {
                            Button(
                                onClick = onOpenPlaylists,
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = OnAmber),
                            ) {
                                Text("Añadir lista M3U / Xtream")
                            }
                        }
                    }
                }
            } else if (filterState.viewMode == CatalogViewMode.GRID) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 188.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 52.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(filtered, key = { it.id }) { channel ->
                        val currentEpg = epgByChannel[channel.tvgId]?.firstOrNull {
                            nowMs in it.startMs..it.endMs
                        }
                        TvChannelPosterCard(
                            channel = channel,
                            currentEpg = currentEpg,
                            isPlayingNow = channel.id == activePlayingChannelId,
                            onPlay = { onPlayOrOpenChannel(channel) },
                            onToggleFavorite = { onToggleFavorite(channel) },
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 52.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.id }) { channel ->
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
            }
        }
    }
}

@Composable
private fun TvCategoryRowItem(
    name: String,
    count: Int,
    selected: Boolean,
    isAdult: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val bg = when {
        isFocused -> accent.copy(alpha = 0.24f)
        selected -> accent.copy(alpha = 0.16f)
        else -> Color.Transparent
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = if (isFocused) BorderStroke(2.dp, accent) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isFocused || selected) Color.White else TextSecondary,
                fontWeight = if (selected || isFocused) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (isAdult) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = ErrorRed.copy(alpha = 0.18f),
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
                color = if (selected || isFocused) accent else TextMuted,
            )
        }
    }
}
