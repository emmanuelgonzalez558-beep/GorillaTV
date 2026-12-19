package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CloudPlaylistDoc
import com.example.model.CloudUserSummary
import com.example.model.ShareCodeDoc
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnAmber
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CloudSyncCard(
    cloudUser: CloudUserSummary?,
    cloudPlaylists: List<CloudPlaylistDoc>,
    myShareCodes: List<ShareCodeDoc>,
    lastGeneratedCode: String?,
    isCloudBusy: Boolean,
    hasPortableLocalPlaylists: Boolean,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit,
    onUploadPlaylistsToCloud: () -> Unit,
    onDownloadPlaylistsFromCloud: () -> Unit,
    onDeleteCloudPlaylist: (String) -> Unit,
    onGenerateShareCode: () -> Unit,
    onRedeemShareCode: (String) -> Unit,
    onDeleteShareCode: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val context = LocalContext.current
    var redeemCodeInput by rememberSaveable { mutableStateOf("") }

    fun copyToClipboard(code: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Código GorillaTV", code))
        onShowMessage("Código $code copiado al portapapeles.")
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, if (cloudUser != null) accent.copy(alpha = 0.45f) else ObsidianBorder),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.CloudDone,
                    contentDescription = null,
                    tint = if (cloudUser != null) LiveGreen else accent,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Nube y códigos entre dispositivos",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = if (cloudUser == null) {
                            "Guarda tus listas, favoritos y progreso de reproducción en Google entre tu móvil y TV."
                        } else {
                            "Conectado como ${cloudUser.displayName}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (cloudUser != null) {
                    IconButton(
                        onClick = onSignOut,
                        enabled = !isCloudBusy,
                        modifier = Modifier.testTag("cloud_signout_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Cerrar sesión de Google",
                            tint = TextSecondary,
                        )
                    }
                }
            }

            if (cloudUser == null) {
                Button(
                    onClick = onSignInWithGoogle,
                    enabled = !isCloudBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = OnAmber,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cloud_google_signin_button"),
                ) {
                    if (isCloudBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = OnAmber,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Login,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = "Iniciar sesión con Google",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            } else {
                if (cloudUser.email.isNotBlank()) {
                    Text(
                        text = cloudUser.email,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onUploadPlaylistsToCloud,
                        enabled = !isCloudBusy && hasPortableLocalPlaylists,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = OnAmber,
                        ),
                        modifier = Modifier.testTag("cloud_upload_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudUpload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Subir a la nube",
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }

                    OutlinedButton(
                        onClick = onDownloadPlaylistsFromCloud,
                        enabled = !isCloudBusy && cloudPlaylists.isNotEmpty(),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("cloud_download_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudDownload,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Sincronizar (${cloudPlaylists.size})",
                            color = accent,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }

                    OutlinedButton(
                        onClick = onGenerateShareCode,
                        enabled = !isCloudBusy && hasPortableLocalPlaylists,
                        border = BorderStroke(1.dp, LiveGreen.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("cloud_generate_code_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = null,
                            tint = LiveGreen,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Generar código",
                            color = LiveGreen,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }

                if (cloudPlaylists.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Guardadas en tu nube (${cloudPlaylists.size})",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        cloudPlaylists.forEach { cloudItem ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ObsidianSurfaceHigh,
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cloudItem.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${cloudItem.sourceType} • ${cloudItem.sourceUri}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteCloudPlaylist(cloudItem.id) },
                                        enabled = !isCloudBusy,
                                        modifier = Modifier.testTag("delete_cloud_playlist_${cloudItem.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Quitar de la nube",
                                            tint = ErrorRed,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = ObsidianBorder)

                Text(
                    text = "Cargar lista en este dispositivo con código",
                    style = MaterialTheme.typography.titleSmall,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = redeemCodeInput,
                        onValueChange = { redeemCodeInput = it.uppercase() },
                        label = { Text("Código compartido") },
                        placeholder = { Text("GT-7K4M-9P2X") },
                        leadingIcon = {
                            Icon(Icons.Filled.Key, contentDescription = null, tint = accent)
                        },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cloud_redeem_code_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = ObsidianBorder,
                        ),
                    )
                    Button(
                        onClick = {
                            onRedeemShareCode(redeemCodeInput)
                            redeemCodeInput = ""
                        },
                        enabled = !isCloudBusy && redeemCodeInput.trim().length >= 8,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = OnAmber,
                        ),
                        modifier = Modifier.testTag("cloud_redeem_code_button"),
                    ) {
                        Text("Cargar", fontWeight = FontWeight.Bold)
                    }
                }

                if (!lastGeneratedCode.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianSurfaceHigh,
                        border = BorderStroke(1.dp, LiveGreen.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Código listo para otro dispositivo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LiveGreen,
                                )
                                Text(
                                    text = lastGeneratedCode,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            IconButton(
                                onClick = { copyToClipboard(lastGeneratedCode) },
                                modifier = Modifier.testTag("cloud_copy_last_code_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copiar código",
                                    tint = LiveGreen,
                                )
                            }
                        }
                    }
                }

                if (myShareCodes.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Tus códigos activos (${myShareCodes.size})",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        myShareCodes.forEach { shareDoc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ObsidianSurfaceHigh)
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = shareDoc.codeId,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                    )
                                    Text(
                                        text = "${shareDoc.title} (${shareDoc.itemCount} listas)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = { copyToClipboard(shareDoc.codeId) },
                                    modifier = Modifier.testTag("copy_share_code_${shareDoc.codeId}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "Copiar código ${shareDoc.codeId}",
                                        tint = accent,
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteShareCode(shareDoc.codeId) },
                                    enabled = !isCloudBusy,
                                    modifier = Modifier.testTag("delete_share_code_${shareDoc.codeId}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Eliminar código ${shareDoc.codeId}",
                                        tint = ErrorRed,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
