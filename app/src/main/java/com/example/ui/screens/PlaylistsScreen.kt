package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.key
import com.example.data.local.PlaylistEntity
import com.example.model.CloudPlaylistDoc
import com.example.model.CloudUserSummary
import com.example.model.ShareCodeDoc
import com.example.ui.components.CloudSyncCard
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnAmber
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistsScreen(
    playlists: List<PlaylistEntity>,
    activePlaylistIds: List<Long>,
    isBusy: Boolean,
    cloudUser: CloudUserSummary?,
    cloudPlaylists: List<CloudPlaylistDoc>,
    myShareCodes: List<ShareCodeDoc>,
    lastGeneratedCode: String?,
    isCloudBusy: Boolean,
    onSignInWithGoogle: () -> Unit,
    onSignOutCloud: () -> Unit,
    onUploadPlaylistsToCloud: () -> Unit,
    onDownloadPlaylistsFromCloud: () -> Unit,
    onDeleteCloudPlaylist: (String) -> Unit,
    onGenerateShareCode: () -> Unit,
    onRedeemShareCode: (String) -> Unit,
    onDeleteShareCode: (String) -> Unit,
    onShowCloudMessage: (String) -> Unit,
    onImportUrl: (name: String, url: String, epgUrl: String) -> Unit,
    onImportFile: (name: String, uri: Uri, epgUrl: String) -> Unit,
    onImportXtream: (name: String, server: String, user: String, pass: String, epgUrl: String) -> Unit,
    onLoadDemo: () -> Unit,
    onTogglePlaylistActive: (Long) -> Unit,
    onRefreshPlaylist: (PlaylistEntity) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    var importMode by rememberSaveable { mutableStateOf("XTREAM") } // "XTREAM" or "M3U"
    var modeDropdownExpanded by rememberSaveable { mutableStateOf(false) }

    var nameInput by rememberSaveable { mutableStateOf("") }
    var serverInput by rememberSaveable { mutableStateOf("") }
    var userInput by rememberSaveable { mutableStateOf("") }
    var passInput by rememberSaveable { mutableStateOf("") }
    var m3uUrlInput by rememberSaveable { mutableStateOf("") }
    var epgUrlInput by rememberSaveable { mutableStateOf("") }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportFile(nameInput, uri, epgUrlInput)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp),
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
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Conectar lista",
                            style = MaterialTheme.typography.titleLarge,
                        )

                        ExposedDropdownMenuBox(
                            expanded = modeDropdownExpanded,
                            onExpandedChange = { modeDropdownExpanded = it },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedTextField(
                                value = if (importMode == "XTREAM") "Xtream" else "Lista M3U",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Tipo de origen") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (importMode == "XTREAM") Icons.Filled.Dns else Icons.Filled.AddLink,
                                        contentDescription = null,
                                        tint = accent,
                                    )
                                },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = modeDropdownExpanded)
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("playlist_type_selector"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = accent,
                                    unfocusedBorderColor = ObsidianBorder,
                                ),
                            )
                            ExposedDropdownMenu(
                                expanded = modeDropdownExpanded,
                                onDismissRequest = { modeDropdownExpanded = false },
                                containerColor = ObsidianSurfaceHigh,
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Xtream") },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Dns, contentDescription = null, tint = accent)
                                    },
                                    trailingIcon = {
                                        if (importMode == "XTREAM") {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = accent)
                                        }
                                    },
                                    onClick = {
                                        importMode = "XTREAM"
                                        modeDropdownExpanded = false
                                    },
                                    modifier = Modifier.testTag("mode_xtream_option"),
                                )
                                DropdownMenuItem(
                                    text = { Text("Lista M3U") },
                                    leadingIcon = {
                                        Icon(Icons.Filled.AddLink, contentDescription = null, tint = accent)
                                    },
                                    trailingIcon = {
                                        if (importMode == "M3U") {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = accent)
                                        }
                                    },
                                    onClick = {
                                        importMode = "M3U"
                                        modeDropdownExpanded = false
                                    },
                                    modifier = Modifier.testTag("mode_m3u_option"),
                                )
                            }
                        }

                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("Nombre del perfil (opcional)") },
                            placeholder = { Text("Ej. Mi TV Principal") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("playlist_name_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accent,
                                unfocusedBorderColor = ObsidianBorder,
                            ),
                        )

                        AnimatedContent(targetState = importMode, label = "importForm") { mode ->
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (mode == "XTREAM") {
                                    OutlinedTextField(
                                        value = serverInput,
                                        onValueChange = { serverInput = it },
                                        label = { Text("Servidor Xtream (URL)") },
                                        placeholder = { Text("http://servidor.com:8080") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("xtream_server_input"),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = accent,
                                            unfocusedBorderColor = ObsidianBorder,
                                        ),
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = userInput,
                                            onValueChange = { userInput = it },
                                            label = { Text("Usuario") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("xtream_user_input"),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = accent,
                                                unfocusedBorderColor = ObsidianBorder,
                                            ),
                                        )
                                        OutlinedTextField(
                                            value = passInput,
                                            onValueChange = { passInput = it },
                                            label = { Text("Contraseña") },
                                            visualTransformation = PasswordVisualTransformation(),
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("xtream_pass_input"),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = accent,
                                                unfocusedBorderColor = ObsidianBorder,
                                            ),
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            onImportXtream(nameInput, serverInput, userInput, passInput, epgUrlInput)
                                            nameInput = ""
                                            serverInput = ""
                                            userInput = ""
                                            passInput = ""
                                            epgUrlInput = ""
                                        },
                                        enabled = !isBusy && serverInput.isNotBlank() && userInput.isNotBlank() && passInput.isNotBlank(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = accent,
                                            contentColor = OnAmber,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("import_xtream_button"),
                                    ) {
                                        if (isBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = OnAmber,
                                            )
                                        } else {
                                            Icon(Icons.Filled.Dns, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                        Text(
                                            text = "Conectar Xtream Codes",
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(start = 8.dp),
                                        )
                                    }
                                } else {
                                    OutlinedTextField(
                                        value = m3uUrlInput,
                                        onValueChange = { m3uUrlInput = it },
                                        label = { Text("URL de la lista M3U / M3U8") },
                                        placeholder = { Text("https://ejemplo.com/lista.m3u") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("playlist_url_input"),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = accent,
                                            unfocusedBorderColor = ObsidianBorder,
                                        ),
                                    )

                                    OutlinedTextField(
                                        value = epgUrlInput,
                                        onValueChange = { epgUrlInput = it },
                                        label = { Text("URL de guía EPG XMLTV (opcional)") },
                                        placeholder = { Text("https://ejemplo.com/epg.xml.gz") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("playlist_epg_input"),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = accent,
                                            unfocusedBorderColor = ObsidianBorder,
                                        ),
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Button(
                                            onClick = {
                                                onImportUrl(nameInput, m3uUrlInput, epgUrlInput)
                                                nameInput = ""
                                                m3uUrlInput = ""
                                                epgUrlInput = ""
                                            },
                                            enabled = !isBusy && m3uUrlInput.isNotBlank(),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = accent,
                                                contentColor = OnAmber,
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("import_m3u_url_button"),
                                        ) {
                                            if (isBusy) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = OnAmber,
                                                )
                                            } else {
                                                Icon(Icons.Filled.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
                                            }
                                            Text(
                                                text = "Cargar URL",
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(start = 6.dp),
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                filePicker.launch(
                                                    arrayOf(
                                                        "audio/x-mpegurl",
                                                        "application/vnd.apple.mpegurl",
                                                        "application/x-mpegurl",
                                                        "text/plain",
                                                        "*/*",
                                                    )
                                                )
                                            },
                                            enabled = !isBusy,
                                            border = BorderStroke(1.dp, ObsidianBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("import_m3u_file_button"),
                                        ) {
                                            Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Text(
                                                text = "Archivo M3U",
                                                modifier = Modifier.padding(start = 6.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onLoadDemo,
                            enabled = !isBusy,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("load_demo_playlist_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayCircleOutline,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Cargar señales demo abiertas",
                                color = accent,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
            }

            item {
                val hasPortable = playlists.any { it.sourceType == "XTREAM" || it.sourceType == "URL" }
                key(cloudUser?.uid) {
                    CloudSyncCard(
                        cloudUser = cloudUser,
                        cloudPlaylists = cloudPlaylists,
                        myShareCodes = myShareCodes,
                        lastGeneratedCode = lastGeneratedCode,
                        isCloudBusy = isCloudBusy,
                        hasPortableLocalPlaylists = hasPortable,
                        onSignInWithGoogle = onSignInWithGoogle,
                        onSignOut = onSignOutCloud,
                        onUploadPlaylistsToCloud = onUploadPlaylistsToCloud,
                        onDownloadPlaylistsFromCloud = onDownloadPlaylistsFromCloud,
                        onDeleteCloudPlaylist = onDeleteCloudPlaylist,
                        onGenerateShareCode = onGenerateShareCode,
                        onRedeemShareCode = onRedeemShareCode,
                        onDeleteShareCode = onDeleteShareCode,
                        onShowMessage = onShowCloudMessage,
                    )
                }
            }

            item {
                Column {
                    Text(
                        text = "Mis Listas (${playlists.size})",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "Toca una o varias listas para activarlas y fusionarlas al mismo tiempo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }

            if (playlists.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Aún no tienes listas guardadas. Conecta Xtream Codes, una lista M3U o prueba las señales demo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            } else {
                items(playlists, key = { it.id }) { playlist ->
                    val isActive = activePlaylistIds.contains(playlist.id)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("playlist_card_${playlist.id}")
                            .clickable { onTogglePlaylistActive(playlist.id) },
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(
                            containerColor = if (isActive) ObsidianSurfaceHigh else ObsidianSurface,
                        ),
                        border = BorderStroke(
                            width = if (isActive) 1.5.dp else 1.dp,
                            color = if (isActive) accent else ObsidianBorder,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = if (isActive) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                                contentDescription = if (isActive) "Lista fusionada activa" else "Activar lista",
                                tint = if (isActive) LiveGreen else TextSecondary.copy(alpha = 0.6f),
                                modifier = Modifier.size(24.dp),
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = playlist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Text(
                                            text = playlist.sourceType,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "${playlist.channelCount} títulos • ${playlist.sourceUri}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            IconButton(
                                onClick = { onRefreshPlaylist(playlist) },
                                enabled = !isBusy,
                                modifier = Modifier.testTag("refresh_playlist_${playlist.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Sincronizar lista",
                                    tint = accent,
                                )
                            }

                            IconButton(
                                onClick = { onDeletePlaylist(playlist.id) },
                                enabled = !isBusy,
                                modifier = Modifier.testTag("delete_playlist_${playlist.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Eliminar lista",
                                    tint = ErrorRed,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }
}
