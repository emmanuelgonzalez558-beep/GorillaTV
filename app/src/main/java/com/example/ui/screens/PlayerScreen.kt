package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.ContentFrame
import com.example.model.AspectMode
import com.example.model.MediaTrackInfo
import com.example.model.OpenSubtitleCandidate
import com.example.model.UserPreferences
import com.example.player.PlayerPlaybackState
import com.example.ui.components.ChannelLogoBadge
import com.example.ui.components.GorillaCastButton
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LiveGreen
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnAmber
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    player: Player?,
    playbackState: PlayerPlaybackState,
    preferences: UserPreferences,
    openSubResults: List<OpenSubtitleCandidate>,
    isBusy: Boolean,
    isInPipMode: Boolean,
    hasPreviousWatchedChannel: Boolean,
    onMinimize: () -> Unit,
    onStopAndClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onZapChannel: (Int) -> Unit,
    onRecallPreviousChannel: () -> Unit,
    onStepEpisode: (Int) -> Unit,
    onPlayNextEpisodeNow: () -> Unit = {},
    onCancelNextEpisodeCountdown: () -> Unit = {},
    onCycleAspectMode: () -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onEnterPip: () -> Unit,
    onRetryPlayback: () -> Unit,
    onLoadSubtitleUri: (Uri) -> Unit,
    onLoadSubtitleUrl: (String) -> Unit,
    onSearchOpenSubtitles: () -> Unit,
    onSelectOpenSubtitle: (OpenSubtitleCandidate) -> Unit,
    onClearExternalSubtitle: () -> Unit,
    onToggleSubtitlesEnabled: (Boolean) -> Unit,
    onAdjustSubtitleDelay: (Long) -> Unit,
    onSelectAudioTrack: (MediaTrackInfo) -> Unit,
    onSelectEmbeddedTextTrack: (MediaTrackInfo?) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = !isInPipMode, onBack = onMinimize)

    val context = LocalContext.current
    val activity = context as? Activity
    val audioManager = remember {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val accent = MaterialTheme.colorScheme.primary

    var controlsVisible by remember { mutableStateOf(true) }
    var showSubsSheet by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var gestureHudText by remember { mutableStateOf<String?>(null) }
    var gestureHudIsBrightness by remember { mutableStateOf(false) }
    var brightnessLevel by remember {
        mutableFloatStateOf(
            activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.6f
        )
    }

    LaunchedEffect(controlsVisible, playbackState.isPlaying, showSubsSheet, showSleepDialog) {
        if (controlsVisible && playbackState.isPlaying && !showSubsSheet && !showSleepDialog && !playbackState.isRemoteCast) {
            delay(4500L)
            controlsVisible = false
        }
    }

    LaunchedEffect(gestureHudText) {
        if (gestureHudText != null) {
            delay(1100L)
            gestureHudText = null
        }
    }

    val channel = playbackState.activeChannel
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown || showSubsSheet || showSleepDialog) {
                    return@onPreviewKeyEvent false
                }
                when (keyEvent.nativeKeyEvent.keyCode) {
                    AndroidKeyEvent.KEYCODE_DPAD_UP,
                    AndroidKeyEvent.KEYCODE_CHANNEL_UP -> {
                        if (playbackState.isLiveStream) {
                            onZapChannel(1)
                            controlsVisible = true
                            true
                        } else {
                            controlsVisible = true
                            false
                        }
                    }
                    AndroidKeyEvent.KEYCODE_DPAD_DOWN,
                    AndroidKeyEvent.KEYCODE_CHANNEL_DOWN -> {
                        if (playbackState.isLiveStream) {
                            onZapChannel(-1)
                            controlsVisible = true
                            true
                        } else {
                            controlsVisible = true
                            false
                        }
                    }
                    AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
                        if (!controlsVisible && !playbackState.isLiveStream) {
                            onSeekBy(-10_000L)
                            gestureHudIsBrightness = false
                            gestureHudText = "-10 s"
                            true
                        } else {
                            false
                        }
                    }
                    AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (!controlsVisible && !playbackState.isLiveStream) {
                            onSeekBy(10_000L)
                            gestureHudIsBrightness = false
                            gestureHudText = "+10 s"
                            true
                        } else {
                            false
                        }
                    }
                    AndroidKeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                    AndroidKeyEvent.KEYCODE_MEDIA_PLAY,
                    AndroidKeyEvent.KEYCODE_MEDIA_PAUSE -> {
                        onTogglePlayPause()
                        controlsVisible = true
                        true
                    }
                    AndroidKeyEvent.KEYCODE_DPAD_CENTER,
                    AndroidKeyEvent.KEYCODE_ENTER -> {
                        if (!controlsVisible) {
                            controlsVisible = true
                            true
                        } else {
                            false
                        }
                    }
                    else -> false
                }
            },
    ) {
        // 1. Video surface or Chromecast remote panel, keyed by DeviceInfo for Media3 Cast transitions
        key(playbackState.deviceInfo) {
            if (playbackState.isRemoteCast) {
                ChromecastActiveOverlay(
                    channelName = channel?.name ?: "Chromecast",
                    groupTitle = channel?.groupTitle ?: "",
                    logoUrl = channel?.logoUrl ?: "",
                    playbackState = playbackState,
                    onTogglePlayPause = onTogglePlayPause,
                    onSeekBy = onSeekBy,
                    onSeekTo = onSeekTo,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (player != null) {
                val frameModifier = when (playbackState.aspectMode) {
                    AspectMode.RATIO_16_9 -> Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                    AspectMode.RATIO_16_10 -> Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                    else -> Modifier.fillMaxSize()
                }
                val contentScale = when (playbackState.aspectMode) {
                    AspectMode.FILL -> ContentScale.Crop
                    AspectMode.RATIO_16_9, AspectMode.RATIO_16_10 -> ContentScale.FillBounds
                    else -> ContentScale.Fit
                }
                ContentFrame(
                    player = player,
                    modifier = frameModifier,
                    contentScale = contentScale,
                )
            }
        }

        // 2. Gesture detection layer (disabled in PiP and remote Cast)
        if (!isInPipMode && !playbackState.isRemoteCast) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(playbackState.isLiveStream) {
                        detectTapGestures(
                            onTap = { controlsVisible = !controlsVisible },
                            onDoubleTap = { offset ->
                                if (!playbackState.isLiveStream) {
                                    val isRight = offset.x > size.width / 2f
                                    if (isRight) {
                                        onSeekBy(10_000L)
                                        gestureHudIsBrightness = false
                                        gestureHudText = "+10 s"
                                    } else {
                                        onSeekBy(-10_000L)
                                        gestureHudIsBrightness = false
                                        gestureHudText = "-10 s"
                                    }
                                } else {
                                    controlsVisible = !controlsVisible
                                }
                            },
                        )
                    }
                    .pointerInput(Unit) {
                        detectVerticalDragGestures { change, dragAmount ->
                            change.consume()
                            val deltaRatio = -dragAmount / size.height.toFloat().coerceAtLeast(300f)
                            val isLeft = change.position.x < size.width / 2f
                            if (isLeft && activity != null) {
                                brightnessLevel = (brightnessLevel + deltaRatio * 1.4f).coerceIn(0.05f, 1.0f)
                                val lp = activity.window.attributes
                                lp.screenBrightness = brightnessLevel
                                activity.window.attributes = lp
                                gestureHudIsBrightness = true
                                gestureHudText = "Brillo ${(brightnessLevel * 100).roundToInt()}%"
                            } else {
                                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                val step = if (dragAmount < -18f) 1 else if (dragAmount > 18f) -1 else 0
                                if (step != 0) {
                                    val nextVol = (curVol + step).coerceIn(0, maxVol)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                    gestureHudIsBrightness = false
                                    gestureHudText = "Volumen ${(nextVol * 100 / maxVol)}%"
                                } else {
                                    gestureHudIsBrightness = false
                                    gestureHudText = "Volumen ${(curVol * 100 / maxVol)}%"
                                }
                            }
                        }
                    },
            )
        }

        // 3. Live Spanish subtitle overlay
        if (playbackState.subtitlesEnabled && playbackState.activeSubtitleText.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = 24.dp,
                        end = 24.dp,
                        bottom = if (controlsVisible && !isInPipMode) 156.dp else 24.dp,
                    ),
            ) {
                Text(
                    text = playbackState.activeSubtitleText,
                    fontSize = (18f * preferences.subtitleFontScale).sp,
                    lineHeight = (24f * preferences.subtitleFontScale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = preferences.subtitleBackgroundOpacity))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .testTag("player_subtitle_overlay"),
                )
            }
        }

        // 4. Buffering, Reconnect & Error indicators
        if ((playbackState.isBuffering || playbackState.reconnectStatus != null) && !playbackState.isRemoteCast) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CircularProgressIndicator(
                    color = accent,
                    modifier = Modifier.size(48.dp),
                )
                if (playbackState.reconnectStatus != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianBg.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    ) {
                        Text(
                            text = playbackState.reconnectStatus,
                            color = accent,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        val nextSec = playbackState.nextEpisodeCountdownSeconds
        if (nextSec != null && !isInPipMode) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = 110.dp),
                shape = MaterialTheme.shapes.large,
                color = ObsidianSurface.copy(alpha = 0.95f),
                border = BorderStroke(1.5.dp, accent),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp).widthIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Siguiente episodio en ${nextSec}s",
                        style = MaterialTheme.typography.titleSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                    )
                    if (!playbackState.nextEpisodeTitle.isNullOrBlank()) {
                        Text(
                            text = playbackState.nextEpisodeTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onPlayNextEpisodeNow,
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = OnAmber),
                            modifier = Modifier.testTag("player_next_ep_now"),
                        ) {
                            Text("Ver ahora", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onCancelNextEpisodeCountdown,
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier.testTag("player_next_ep_cancel"),
                        ) {
                            Text("Cancelar")
                        }
                    }
                }
            }
        }

        if (playbackState.errorMessage != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                shape = MaterialTheme.shapes.large,
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.6f)),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = playbackState.errorMessage,
                        color = ErrorRed,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onClick = onRetryPlayback,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = OnAmber),
                        modifier = Modifier.testTag("player_retry_button"),
                    ) {
                        Text("Reintentar señal", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 5. Gesture HUD pill
        AnimatedVisibility(
            visible = gestureHudText != null && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianBg.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (gestureHudText?.contains("Brillo") == true || gestureHudText?.contains("Volumen") == true) {
                        Icon(
                            imageVector = if (gestureHudIsBrightness) {
                                Icons.Filled.BrightnessHigh
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = null,
                            tint = accent,
                        )
                    }
                    Text(
                        text = gestureHudText.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // 6. Full Player Controls (hidden in PiP)
        AnimatedVisibility(
            visible = !isInPipMode && (controlsVisible || playbackState.isRemoteCast),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(ObsidianBg.copy(alpha = 0.9f), Color.Transparent)
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onMinimize,
                        modifier = Modifier.testTag("player_minimize_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Minimizar reproductor",
                            tint = Color.White,
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = channel?.name ?: "GorillaTV",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (playbackState.isLiveStream) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = LiveGreen,
                                ) {
                                    Text(
                                        text = "EN VIVO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ObsidianBg,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    )
                                }
                            }
                            if (playbackState.sleepTimerRemainingSeconds != null) {
                                val mins = (playbackState.sleepTimerRemainingSeconds + 59) / 60
                                Text(
                                    text = "Temporizador: ${mins}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                )
                            } else if (channel != null) {
                                Text(
                                    text = channel.groupTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    GorillaCastButton(
                        isRemoteCast = playbackState.isRemoteCast,
                        tint = if (playbackState.isRemoteCast) accent else Color.White,
                    )

                    IconButton(
                        onClick = onCycleAspectMode,
                        modifier = Modifier.testTag("player_aspect_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AspectRatio,
                            contentDescription = "Cambiar aspecto (${playbackState.aspectMode.displayName})",
                            tint = Color.White,
                        )
                    }

                    IconButton(
                        onClick = { showSleepDialog = true },
                        modifier = Modifier.testTag("player_sleep_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bedtime,
                            contentDescription = "Temporizador de apagado",
                            tint = if (playbackState.sleepTimerRemainingSeconds != null) accent else Color.White,
                        )
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !playbackState.isRemoteCast) {
                        IconButton(
                            onClick = onEnterPip,
                            modifier = Modifier.testTag("player_pip_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureInPictureAlt,
                                contentDescription = "Imagen sobre imagen",
                                tint = Color.White,
                            )
                        }
                    }

                    IconButton(
                        onClick = onStopAndClose,
                        modifier = Modifier.testTag("player_stop_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Detener reproducción",
                            tint = Color.White,
                        )
                    }
                }

                // Bottom Bar
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.94f))
                            )
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!playbackState.isLiveStream && playbackState.durationMs > 0L) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = formatPlayerTime(playbackState.positionMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                            Slider(
                                value = playbackState.positionMs.toFloat()
                                    .coerceIn(0f, playbackState.durationMs.toFloat()),
                                onValueChange = { onSeekTo(it.toLong()) },
                                valueRange = 0f..playbackState.durationMs.toFloat().coerceAtLeast(1f),
                                colors = SliderDefaults.colors(
                                    thumbColor = accent,
                                    activeTrackColor = accent,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("player_seek_slider"),
                            )
                            Text(
                                text = formatPlayerTime(playbackState.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        IconButton(
                            onClick = { onZapChannel(-1) },
                            modifier = Modifier.testTag("player_zap_prev"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipPrevious,
                                contentDescription = "Canal anterior",
                                tint = Color.White,
                            )
                        }

                        if (!playbackState.isLiveStream) {
                            IconButton(
                                onClick = { onSeekBy(-10_000L) },
                                modifier = Modifier.testTag("player_seek_back"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Replay10,
                                    contentDescription = "Retroceder 10 segundos",
                                    tint = Color.White,
                                )
                            }
                        } else if (hasPreviousWatchedChannel) {
                            IconButton(
                                onClick = onRecallPreviousChannel,
                                modifier = Modifier.testTag("player_recall_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = "Volver al canal anterior",
                                    tint = accent,
                                )
                            }
                        }

                        IconButton(
                            onClick = onTogglePlayPause,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(accent)
                                .testTag("player_play_pause"),
                        ) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) {
                                    Icons.Filled.Pause
                                } else {
                                    Icons.Filled.PlayArrow
                                },
                                contentDescription = if (playbackState.isPlaying) "Pausar" else "Reproducir",
                                tint = OnAmber,
                                modifier = Modifier.size(30.dp),
                            )
                        }

                        if (!playbackState.isLiveStream) {
                            IconButton(
                                onClick = { onSeekBy(10_000L) },
                                modifier = Modifier.testTag("player_seek_forward"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Forward10,
                                    contentDescription = "Adelantar 10 segundos",
                                    tint = Color.White,
                                )
                            }
                        }

                        IconButton(
                            onClick = { onZapChannel(1) },
                            modifier = Modifier.testTag("player_zap_next"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = "Siguiente canal",
                                tint = Color.White,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (playbackState.activeEpisode != null) {
                                OutlinedButton(
                                    onClick = { onStepEpisode(-1) },
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                    modifier = Modifier.testTag("player_prev_episode"),
                                ) {
                                    Text("Ep. ant")
                                }
                                OutlinedButton(
                                    onClick = { onStepEpisode(1) },
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                    modifier = Modifier.testTag("player_next_episode"),
                                ) {
                                    Text("Sig. ep")
                                }
                            } else {
                                val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f, 0.75f)
                                OutlinedButton(
                                    onClick = {
                                        val next = speeds[(speeds.indexOf(playbackState.playbackSpeed) + 1) % speeds.size]
                                        onSetPlaybackSpeed(next)
                                    },
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                    modifier = Modifier.testTag("player_speed_button"),
                                ) {
                                    Text("${playbackState.playbackSpeed}×")
                                }
                            }
                        }

                        Button(
                            onClick = { showSubsSheet = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (playbackState.externalSubtitle != null || playbackState.subtitlesEnabled) {
                                    accent.copy(alpha = 0.22f)
                                } else {
                                    ObsidianSurfaceHigh
                                },
                                contentColor = if (playbackState.externalSubtitle != null || playbackState.subtitlesEnabled) {
                                    accent
                                } else {
                                    Color.White
                                },
                            ),
                            border = BorderStroke(1.dp, if (playbackState.subtitlesEnabled) accent else ObsidianBorder),
                            modifier = Modifier.testTag("player_subtitles_audio_button"),
                        ) {
                            Icon(Icons.Filled.Subtitles, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Subtítulos ES / Audio",
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                }
            }
        }

        // 7. Subtitles ES & Audio Bottom Sheet
        if (showSubsSheet) {
            SubtitlesAndAudioSheet(
                playbackState = playbackState,
                openSubResults = openSubResults,
                hasOpenSubKey = preferences.openSubtitlesApiKey.isNotBlank(),
                isBusy = isBusy,
                onDismiss = { showSubsSheet = false },
                onLoadSubtitleUri = onLoadSubtitleUri,
                onLoadSubtitleUrl = onLoadSubtitleUrl,
                onSearchOpenSubtitles = onSearchOpenSubtitles,
                onSelectOpenSubtitle = onSelectOpenSubtitle,
                onClearExternalSubtitle = onClearExternalSubtitle,
                onToggleSubtitlesEnabled = onToggleSubtitlesEnabled,
                onAdjustSubtitleDelay = onAdjustSubtitleDelay,
                onSelectAudioTrack = onSelectAudioTrack,
                onSelectEmbeddedTextTrack = onSelectEmbeddedTextTrack,
            )
        }

        // 8. Sleep Timer Dialog
        if (showSleepDialog) {
            SleepTimerDialog(
                remainingSeconds = playbackState.sleepTimerRemainingSeconds,
                onSelectMinutes = { mins ->
                    if (mins <= 0) onCancelSleepTimer() else onStartSleepTimer(mins)
                    showSleepDialog = false
                },
                onDismiss = { showSleepDialog = false },
            )
        }
    }
}

@Composable
private fun ChromecastActiveOverlay(
    channelName: String,
    groupTitle: String,
    logoUrl: String,
    playbackState: PlayerPlaybackState,
    onTogglePlayPause: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(listOf(ObsidianSurface, ObsidianBg))
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceHigh),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
            modifier = Modifier.widthIn(max = 460.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.16f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CastConnected,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Transmitiendo en Chromecast",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                ChannelLogoBadge(
                    name = channelName,
                    logoUrl = logoUrl,
                    kind = playbackState.activeChannel?.kind ?: com.example.model.ContentKind.LIVE,
                    size = 86.dp,
                )

                Text(
                    text = channelName,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (groupTitle.isNotBlank()) {
                    Text(
                        text = groupTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }

                if (playbackState.externalSubtitle != null) {
                    Text(
                        text = "Subtítulo ES enviado: ${playbackState.externalSubtitle.title}",
                        style = MaterialTheme.typography.labelMedium,
                        color = LiveGreen,
                        textAlign = TextAlign.Center,
                    )
                }

                if (!playbackState.isLiveStream && playbackState.durationMs > 0L) {
                    Slider(
                        value = playbackState.positionMs.toFloat()
                            .coerceIn(0f, playbackState.durationMs.toFloat()),
                        onValueChange = { onSeekTo(it.toLong()) },
                        valueRange = 0f..playbackState.durationMs.toFloat().coerceAtLeast(1f),
                        colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!playbackState.isLiveStream) {
                        IconButton(onClick = { onSeekBy(-10_000L) }) {
                            Icon(Icons.Filled.Replay10, contentDescription = "Retroceder 10 segundos")
                        }
                    }
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(accent),
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pausar" else "Reproducir",
                            tint = OnAmber,
                        )
                    }
                    if (!playbackState.isLiveStream) {
                        IconButton(onClick = { onSeekBy(10_000L) }) {
                            Icon(Icons.Filled.Forward10, contentDescription = "Adelantar 10 segundos")
                        }
                    }
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubtitlesAndAudioSheet(
    playbackState: PlayerPlaybackState,
    openSubResults: List<OpenSubtitleCandidate>,
    hasOpenSubKey: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onLoadSubtitleUri: (Uri) -> Unit,
    onLoadSubtitleUrl: (String) -> Unit,
    onSearchOpenSubtitles: () -> Unit,
    onSelectOpenSubtitle: (OpenSubtitleCandidate) -> Unit,
    onClearExternalSubtitle: () -> Unit,
    onToggleSubtitlesEnabled: (Boolean) -> Unit,
    onAdjustSubtitleDelay: (Long) -> Unit,
    onSelectAudioTrack: (MediaTrackInfo) -> Unit,
    onSelectEmbeddedTextTrack: (MediaTrackInfo?) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = MaterialTheme.colorScheme.primary
    var subtitleUrlInput by remember { mutableStateOf("") }

    val subFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onLoadSubtitleUri(uri)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Subtítulos externos (ES) y Audio",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Switch(
                        checked = playbackState.subtitlesEnabled,
                        onCheckedChange = onToggleSubtitlesEnabled,
                        colors = SwitchDefaults.colors(checkedThumbColor = OnAmber, checkedTrackColor = accent),
                        modifier = Modifier.testTag("sheet_subtitles_toggle"),
                    )
                }
            }

            if (playbackState.externalSubtitle != null) {
                val ext = playbackState.externalSubtitle
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = ObsidianSurfaceHigh,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ext.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${ext.cues.size} líneas • Desfase: ${ext.delayMs / 1000.0} s",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = accent,
                                    )
                                }
                                IconButton(
                                    onClick = onClearExternalSubtitle,
                                    modifier = Modifier.testTag("sheet_clear_external_sub"),
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Quitar subtítulo externo", tint = ErrorRed)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onAdjustSubtitleDelay(-500L) },
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sub_delay_minus"),
                                ) {
                                    Text("-0.5 s")
                                }
                                OutlinedButton(
                                    onClick = { onAdjustSubtitleDelay(500L) },
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sub_delay_plus"),
                                ) {
                                    Text("+0.5 s")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            subFilePicker.launch(
                                arrayOf(
                                    "application/x-subrip",
                                    "text/vtt",
                                    "text/plain",
                                    "*/*",
                                )
                            )
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = OnAmber),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sheet_pick_srt_button"),
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Archivo .SRT / .VTT", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
                    }

                    if (hasOpenSubKey) {
                        OutlinedButton(
                            onClick = onSearchOpenSubtitles,
                            enabled = !isBusy,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_search_opensub_button"),
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                            Text("OpenSubtitles ES", color = accent, modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = subtitleUrlInput,
                        onValueChange = { subtitleUrlInput = it },
                        label = { Text("URL de subtítulo .srt o .vtt") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sheet_subtitle_url_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = ObsidianBorder,
                        ),
                    )
                    Button(
                        onClick = {
                            onLoadSubtitleUrl(subtitleUrlInput)
                            subtitleUrlInput = ""
                        },
                        enabled = !isBusy && subtitleUrlInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = ObsidianSurfaceHigh, contentColor = Color.White),
                        modifier = Modifier.testTag("sheet_load_sub_url_button"),
                    ) {
                        Text("Cargar")
                    }
                }
            }

            if (openSubResults.isNotEmpty()) {
                item {
                    Text("Resultados OpenSubtitles (Español)", style = MaterialTheme.typography.titleMedium)
                }
                items(openSubResults, key = { it.fileId }) { cand ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectOpenSubtitle(cand) }
                            .testTag("opensub_item_${cand.fileId}"),
                        color = ObsidianSurfaceHigh,
                        border = BorderStroke(1.dp, ObsidianBorder),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(cand.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "Idioma: ${cand.language.uppercase()} • ${cand.downloads} descargas" +
                                    if (cand.hearingImpaired) " • HI" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }

            if (playbackState.textTracks.isNotEmpty()) {
                item {
                    Text("Subtítulos integrados", style = MaterialTheme.typography.titleMedium)
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectEmbeddedTextTrack(null) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = !playbackState.subtitlesEnabled,
                            onClick = { onSelectEmbeddedTextTrack(null) },
                            colors = RadioButtonDefaults.colors(selectedColor = accent),
                        )
                        Text("Desactivados", modifier = Modifier.padding(start = 8.dp))
                    }
                }
                items(playbackState.textTracks, key = { "${it.groupIndex}_${it.trackIndex}" }) { track ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectEmbeddedTextTrack(track) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = playbackState.subtitlesEnabled && playbackState.externalSubtitle == null && track.isSelected,
                            onClick = { onSelectEmbeddedTextTrack(track) },
                            colors = RadioButtonDefaults.colors(selectedColor = accent),
                        )
                        Text(track.label, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }

            if (playbackState.audioTracks.isNotEmpty()) {
                item {
                    Text("Pistas de audio", style = MaterialTheme.typography.titleMedium)
                }
                items(playbackState.audioTracks, key = { "a_${it.groupIndex}_${it.trackIndex}" }) { track ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectAudioTrack(track) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = track.isSelected,
                            onClick = { onSelectAudioTrack(track) },
                            colors = RadioButtonDefaults.colors(selectedColor = accent),
                        )
                        Text(track.label, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SleepTimerDialog(
    remainingSeconds: Int?,
    onSelectMinutes: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = ObsidianSurface,
            border = BorderStroke(1.dp, ObsidianBorder),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Temporizador de apagado", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = if (remainingSeconds != null) {
                        "Quedan ${(remainingSeconds + 59) / 60} min para pausar la reproducción."
                    } else {
                        "Pausa automáticamente el reproductor tras el tiempo elegido."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0 to "Apagar", 15 to "15 min", 30 to "30 min", 45 to "45 min", 60 to "60 min", 90 to "90 min").forEach { (mins, label) ->
                        FilterChip(
                            selected = mins == 0 && remainingSeconds == null,
                            onClick = { onSelectMinutes(mins) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent,
                                selectedLabelColor = OnAmber,
                            ),
                            modifier = Modifier.testTag("sleep_option_$mins"),
                        )
                    }
                }
            }
        }
    }
}

private fun formatPlayerTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hrs > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
