package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AccentPalette
import com.example.model.AspectMode
import com.example.model.AutoRefreshInterval
import com.example.model.BufferProfile
import com.example.model.DeviceMode
import com.example.model.UserPreferences
import com.example.ui.components.DeviceModeToggleBar
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OnAmber
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    currentDeviceMode: DeviceMode = DeviceMode.MOBILE,
    onDeviceModeChange: (DeviceMode) -> Unit = {},
    onAccentPaletteChange: (AccentPalette) -> Unit,
    onToggleSubtitlesDefault: (Boolean) -> Unit,
    onSubtitleFontScaleChange: (Float) -> Unit,
    onSubtitleBgOpacityChange: (Float) -> Unit,
    onDefaultAspectModeChange: (AspectMode) -> Unit,
    onToggleAutoPlayNext: (Boolean) -> Unit,
    onToggleAutoNextEpisode: (Boolean) -> Unit = {},
    onToggleAutoReconnect: (Boolean) -> Unit = {},
    onBufferProfileChange: (BufferProfile) -> Unit = {},
    onSaveCustomUserAgent: (String) -> Unit = {},
    onAutoRefreshIntervalChange: (AutoRefreshInterval) -> Unit = {},
    onRefreshPlaylistsNow: () -> Unit = {},
    onOpenCategoryManager: () -> Unit = {},
    onClearHiddenCategories: () -> Unit = {},
    onSaveParentalControl: (pin: String, blockedCategories: Set<String>) -> Unit,
    onSaveTmdbKey: (String) -> Unit,
    onSaveOpenSubtitlesKey: (String) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onClearWatchHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    var pinInput by rememberSaveable(preferences.parentalPin) { mutableStateOf(preferences.parentalPin) }
    var blockedInput by rememberSaveable(preferences.blockedCategories) {
        mutableStateOf(preferences.blockedCategories.joinToString(", "))
    }
    var userAgentInput by rememberSaveable(preferences.customUserAgent) {
        mutableStateOf(preferences.customUserAgent)
    }
    var tmdbInput by rememberSaveable(preferences.tmdbApiKey) { mutableStateOf(preferences.tmdbApiKey) }
    var osInput by rememberSaveable(preferences.openSubtitlesApiKey) { mutableStateOf(preferences.openSubtitlesApiKey) }

    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> if (uri != null) onExportBackup(uri) }

    val backupImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onImportBackup(uri) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Modo de dispositivo", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Elige si usas GorillaTV en un teléfono/tablet Android o en un televisor con control remoto (Google TV / Android TV).",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        DeviceModeToggleBar(
                            currentMode = currentDeviceMode,
                            onSelectMode = onDeviceModeChange,
                        )
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Apariencia y color de acento", style = MaterialTheme.typography.titleLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AccentPalette.entries.forEach { palette ->
                                val selected = preferences.accentPalette == palette
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) palette.container else Color.Transparent)
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) palette.primary else ObsidianBorder,
                                            shape = RoundedCornerShape(14.dp),
                                        )
                                        .clickable { onAccentPaletteChange(palette) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("accent_${palette.name.lowercase()}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(palette.primary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = OnAmber,
                                                modifier = Modifier.size(12.dp),
                                            )
                                        }
                                    }
                                    Text(palette.displayName, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = "Subtítulos externos y en español",
                            style = MaterialTheme.typography.titleLarge,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Priorizar español por defecto", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Activa automáticamente las pistas de subtítulos en español (ES/SPA) cuando estén disponibles.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                            Switch(
                                checked = preferences.subtitlesEnabledByDefault,
                                onCheckedChange = onToggleSubtitlesDefault,
                                colors = SwitchDefaults.colors(checkedThumbColor = OnAmber, checkedTrackColor = accent),
                                modifier = Modifier.testTag("settings_subtitles_default_switch"),
                            )
                        }

                        Column {
                            Text(
                                text = "Tamaño de texto (${(preferences.subtitleFontScale * 100).roundToInt()}%)",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Slider(
                                value = preferences.subtitleFontScale,
                                onValueChange = onSubtitleFontScaleChange,
                                valueRange = 0.8f..1.6f,
                                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                                modifier = Modifier.testTag("settings_subtitle_scale_slider"),
                            )
                        }

                        Column {
                            Text(
                                text = "Opacidad del fondo (${(preferences.subtitleBackgroundOpacity * 100).roundToInt()}%)",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Slider(
                                value = preferences.subtitleBackgroundOpacity,
                                onValueChange = onSubtitleBgOpacityChange,
                                valueRange = 0.0f..0.95f,
                                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                                modifier = Modifier.testTag("settings_subtitle_opacity_slider"),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF06090C))
                                .padding(16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "¡Hola! Así se verán tus subtítulos en español.",
                                fontSize = (16f * preferences.subtitleFontScale).sp,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = preferences.subtitleBackgroundOpacity))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Reproductor", style = MaterialTheme.typography.titleLarge)
                        Text("Relación de aspecto inicial", style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AspectMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = preferences.defaultAspectMode == mode,
                                    onClick = { onDefaultAspectModeChange(mode) },
                                    label = { Text(mode.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = accent,
                                        selectedLabelColor = OnAmber,
                                    ),
                                    modifier = Modifier.testTag("settings_aspect_${mode.name.lowercase()}"),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Zapping rápido entre canales", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Permite cambiar al canal anterior o siguiente desde el reproductor y control TV.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                            Switch(
                                checked = preferences.autoPlayNextChannel,
                                onCheckedChange = onToggleAutoPlayNext,
                                colors = SwitchDefaults.colors(checkedThumbColor = OnAmber, checkedTrackColor = accent),
                                modifier = Modifier.testTag("settings_autoplay_switch"),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Siguiente episodio automático", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Inicia una cuenta regresiva al terminar un episodio de serie.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                            Switch(
                                checked = preferences.autoNextEpisodeEnabled,
                                onCheckedChange = onToggleAutoNextEpisode,
                                colors = SwitchDefaults.colors(checkedThumbColor = OnAmber, checkedTrackColor = accent),
                                modifier = Modifier.testTag("settings_auto_next_ep_switch"),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Reconexión automática", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Reintenta automáticamente hasta 3 veces si un canal se corta.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                            Switch(
                                checked = preferences.autoReconnectEnabled,
                                onCheckedChange = onToggleAutoReconnect,
                                colors = SwitchDefaults.colors(checkedThumbColor = OnAmber, checkedTrackColor = accent),
                                modifier = Modifier.testTag("settings_auto_reconnect_switch"),
                            )
                        }

                        Text("Tamaño de búfer (estabilidad vs. velocidad)", style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            BufferProfile.entries.forEach { profile ->
                                FilterChip(
                                    selected = preferences.bufferProfile == profile,
                                    onClick = { onBufferProfileChange(profile) },
                                    label = { Text(profile.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = accent,
                                        selectedLabelColor = OnAmber,
                                    ),
                                    modifier = Modifier.testTag("settings_buffer_${profile.name.lowercase()}"),
                                )
                            }
                        }

                        OutlinedTextField(
                            value = userAgentInput,
                            onValueChange = { userAgentInput = it },
                            label = { Text("User-Agent personalizado (opcional)") },
                            placeholder = { Text("GorillaTV/1.0 (Android; Media3)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_user_agent_input"),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = accent, unfocusedBorderColor = ObsidianBorder),
                        )
                        OutlinedButton(
                            onClick = { onSaveCustomUserAgent(userAgentInput) },
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_save_user_agent_button"),
                        ) {
                            Text("Guardar User-Agent")
                        }
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Carpetas y actualización automática", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Fijadas: ${preferences.pinnedCategories.size} · Ocultas: ${preferences.hiddenCategories.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onOpenCategoryManager,
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = OnAmber),
                                modifier = Modifier.weight(1f).testTag("settings_manage_folders_button"),
                            ) {
                                Text("Gestionar carpetas")
                            }
                            if (preferences.hiddenCategories.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = onClearHiddenCategories,
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                    modifier = Modifier.weight(1f).testTag("settings_restore_hidden_button"),
                                ) {
                                    Text("Mostrar ocultas")
                                }
                            }
                        }

                        Text("Actualizar listas y guía EPG automáticamente", style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AutoRefreshInterval.entries.forEach { interval ->
                                FilterChip(
                                    selected = preferences.autoRefreshInterval == interval,
                                    onClick = { onAutoRefreshIntervalChange(interval) },
                                    label = { Text(interval.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = accent,
                                        selectedLabelColor = OnAmber,
                                    ),
                                    modifier = Modifier.testTag("settings_autorefresh_${interval.name.lowercase()}"),
                                )
                            }
                        }
                        if (preferences.lastAutoRefreshMs > 0L) {
                            val fmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                            Text(
                                text = "Última actualización: ${fmt.format(Date(preferences.lastAutoRefreshMs))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        OutlinedButton(
                            onClick = onRefreshPlaylistsNow,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().testTag("settings_refresh_now_button"),
                        ) {
                            Text("Actualizar listas y EPG ahora", color = accent)
                        }
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = accent)
                            Text("Control parental", style = MaterialTheme.typography.titleLarge)
                        }
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pinInput = it },
                            label = { Text("PIN de 4 dígitos (vacío para desactivar)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_parental_pin_input"),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = accent, unfocusedBorderColor = ObsidianBorder),
                        )
                        OutlinedTextField(
                            value = blockedInput,
                            onValueChange = { blockedInput = it },
                            label = { Text("Categorías bloqueadas (separadas por coma)") },
                            placeholder = { Text("Adultos, +18") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_parental_cats_input"),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = accent, unfocusedBorderColor = ObsidianBorder),
                        )
                        Button(
                            onClick = {
                                val cats = blockedInput.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                                onSaveParentalControl(pinInput.takeIf { it.length == 4 }.orEmpty(), cats)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = OnAmber),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_save_parental_button"),
                        ) {
                            Text("Guardar control parental")
                        }
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Integraciones opcionales (TMDB / OpenSubtitles)", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Usa tus propias claves si deseas enriquecer sinopsis de películas o buscar subtítulos en español en OpenSubtitles.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        OutlinedTextField(
                            value = tmdbInput,
                            onValueChange = { tmdbInput = it },
                            label = { Text("Clave o Token TMDB (opcional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("settings_tmdb_input"),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = accent, unfocusedBorderColor = ObsidianBorder),
                        )
                        OutlinedTextField(
                            value = osInput,
                            onValueChange = { osInput = it },
                            label = { Text("API Key OpenSubtitles (opcional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("settings_opensubtitles_input"),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = accent, unfocusedBorderColor = ObsidianBorder),
                        )
                        Button(
                            onClick = {
                                onSaveTmdbKey(tmdbInput)
                                onSaveOpenSubtitlesKey(osInput)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = OnAmber),
                            modifier = Modifier.fillMaxWidth().testTag("settings_save_keys_button"),
                        ) {
                            Text("Guardar claves")
                        }
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Respaldo y datos", style = MaterialTheme.typography.titleLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { backupExportLauncher.launch("gorillatv-respaldo.json") },
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.weight(1f).testTag("settings_export_backup"),
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null)
                                Text("Exportar JSON", modifier = Modifier.padding(start = 6.dp))
                            }
                            OutlinedButton(
                                onClick = { backupImportLauncher.launch(arrayOf("application/json", "*/*")) },
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.weight(1f).testTag("settings_import_backup"),
                            ) {
                                Icon(Icons.Filled.Upload, contentDescription = null)
                                Text("Importar JSON", modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                        OutlinedButton(
                            onClick = onClearWatchHistory,
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_clear_history_button"),
                        ) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = ErrorRed)
                            Text("Borrar historial de reproducción", color = ErrorRed, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }
}
