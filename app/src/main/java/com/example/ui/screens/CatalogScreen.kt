package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TvOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.model.ContentKind
import com.example.ui.components.ChannelGridCard
import com.example.ui.components.ChannelMediaCard
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnAmber
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.CatalogFilterState
import com.example.ui.viewmodel.CatalogViewMode
import com.example.ui.viewmodel.SortOrder
import com.example.util.CategorySorter

enum class CatalogMode {
    LIVE,
    MOVIES,
    SERIES,
    FAVORITES,
}

@Composable
fun CatalogScreen(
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

    val groups = remember(modeChannels, mode, pinnedCategories, hiddenCategories) {
        val rawGroups = modeChannels.map { it.groupTitle }.distinct()
        val withRecent = if (mode != CatalogMode.FAVORITES && modeChannels.isNotEmpty()) {
            (rawGroups + CategorySorter.RECENT_CATEGORY).distinct()
        } else {
            rawGroups
        }
        listOf("Todos") + CategorySorter.sortCategories(
            categories = withRecent,
            pinnedCategories = pinnedCategories,
            hiddenCategories = if (mode == CatalogMode.FAVORITES) emptySet() else hiddenCategories,
        )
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

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1280.dp)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            OutlinedTextField(
                value = filterState.searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catalog_search_input"),
                placeholder = {
                    Text(
                        when (mode) {
                            CatalogMode.LIVE -> "Buscar canales o categorías..."
                            CatalogMode.MOVIES -> "Buscar películas o actores..."
                            CatalogMode.SERIES -> "Buscar series..."
                            CatalogMode.FAVORITES -> "Buscar en Mi lista..."
                        }
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Buscar",
                        tint = TextSecondary,
                    )
                },
                trailingIcon = {
                    if (filterState.searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchChange("") },
                            modifier = Modifier.testTag("catalog_search_clear"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = "Limpiar búsqueda",
                            )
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
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SortOrder.entries.forEach { order ->
                    FilterChip(
                        selected = filterState.sortOrder == order,
                        onClick = { onSelectSortOrder(order) },
                        label = { Text(order.displayName, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = accent,
                        ),
                        modifier = Modifier.testTag("sort_chip_${order.name.lowercase()}"),
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(
                    onClick = { onViewModeChange(CatalogViewMode.GRID) },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (filterState.viewMode == CatalogViewMode.GRID) {
                            accent.copy(alpha = 0.2f)
                        } else {
                            ObsidianSurfaceHigh
                        },
                        contentColor = if (filterState.viewMode == CatalogViewMode.GRID) accent else TextSecondary,
                    ),
                    modifier = Modifier.testTag("view_mode_grid"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.GridView,
                        contentDescription = "Vista en cuadrícula",
                        modifier = Modifier.size(20.dp),
                    )
                }

                IconButton(
                    onClick = { onViewModeChange(CatalogViewMode.LIST) },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (filterState.viewMode == CatalogViewMode.LIST) {
                            accent.copy(alpha = 0.2f)
                        } else {
                            ObsidianSurfaceHigh
                        },
                        contentColor = if (filterState.viewMode == CatalogViewMode.LIST) accent else TextSecondary,
                    ),
                    modifier = Modifier.testTag("view_mode_list"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ViewList,
                        contentDescription = "Vista en lista",
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (groups.size > 1) {
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(groups, key = { it }) { group ->
                        val selected = filterState.selectedGroup == group
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectGroup(group) },
                            label = { Text(group) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent,
                                selectedLabelColor = OnAmber,
                            ),
                            modifier = Modifier.testTag("group_chip_$group"),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TvOff,
                            contentDescription = null,
                            tint = TextSecondary,
                        )
                        Text(
                            text = when {
                                allChannels.isEmpty() -> "No hay ninguna lista cargada todavía."
                                mode == CatalogMode.FAVORITES -> "Aún no tienes favoritos guardados en Mi lista."
                                else -> "No se encontraron resultados con este filtro."
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                        if (allChannels.isEmpty()) {
                            Button(
                                onClick = onOpenPlaylists,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = OnAmber,
                                ),
                                modifier = Modifier.testTag("empty_catalog_playlists_button"),
                            ) {
                                Text("Añadir lista M3U / Xtream")
                            }
                        }
                    }
                }
            } else if (filterState.viewMode == CatalogViewMode.GRID) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.id }) { channel ->
                        val currentEpg = epgByChannel[channel.tvgId]?.firstOrNull {
                            nowMs in it.startMs..it.endMs
                        }
                        ChannelGridCard(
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
                    contentPadding = PaddingValues(bottom = 88.dp),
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
