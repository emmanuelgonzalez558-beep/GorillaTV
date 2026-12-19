package com.example.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.DeviceInfo
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.local.ChannelEntity
import com.example.data.repository.GorillaRepository
import com.example.model.AspectMode
import com.example.model.ContentKind
import com.example.model.ExternalSubtitleConfig
import com.example.model.MediaTrackInfo
import com.example.model.SeriesEpisode
import com.example.util.SubtitleProcessor
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class PlayerPlaybackState(
    val activeChannel: ChannelEntity? = null,
    val activeEpisode: SeriesEpisode? = null,
    val episodeQueue: List<SeriesEpisode> = emptyList(),
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isLiveStream: Boolean = true,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val aspectMode: AspectMode = AspectMode.AUTO,
    val isRemoteCast: Boolean = false,
    val deviceInfo: DeviceInfo? = null,
    val audioTracks: List<MediaTrackInfo> = emptyList(),
    val textTracks: List<MediaTrackInfo> = emptyList(),
    val subtitlesEnabled: Boolean = true,
    val externalSubtitle: ExternalSubtitleConfig? = null,
    val activeSubtitleText: String = "",
    val sleepTimerRemainingSeconds: Int? = null,
    val reconnectStatus: String? = null,
    val nextEpisodeCountdownSeconds: Int? = null,
    val nextEpisodeTitle: String? = null,
    val errorMessage: String? = null,
)

@OptIn(UnstableApi::class)
class GorillaPlayerController(
    private val context: Context,
    private val repository: GorillaRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private val _player = MutableStateFlow<Player?>(null)
    val playerFlow: StateFlow<Player?> = _player.asStateFlow()

    private val _state = MutableStateFlow(PlayerPlaybackState())
    val state: StateFlow<PlayerPlaybackState> = _state.asStateFlow()

    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var reconnectJob: Job? = null
    private var nextEpisodeJob: Job? = null
    private var reconnectAttempts = 0
    private var autoReconnectEnabled = true
    private var autoNextEpisodeEnabled = true
    private var latestEmbeddedCueText: String = ""
    private var lastSavedProgressMs: Long = 0L
    private var triedAltStream = false
    private var previousChannel: ChannelEntity? = null

    fun updatePlaybackPreferences(autoReconnect: Boolean, autoNextEpisode: Boolean) {
        autoReconnectEnabled = autoReconnect
        autoNextEpisodeEnabled = autoNextEpisode
        if (!autoNextEpisode) cancelNextEpisodeCountdown()
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) {
                reconnectAttempts = 0
                if (_state.value.reconnectStatus != null) {
                    _state.update { it.copy(reconnectStatus = null) }
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
                reconnectAttempts = 0
                reconnectJob?.cancel()
            }
            _state.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    errorMessage = if (playbackState == Player.STATE_READY) null else it.errorMessage,
                    reconnectStatus = if (playbackState == Player.STATE_READY) null else it.reconnectStatus,
                )
            }
            if (playbackState == Player.STATE_ENDED) {
                maybeStartNextEpisodeCountdown()
            }
            syncPositionFromPlayer()
        }

        override fun onDeviceInfoChanged(deviceInfo: DeviceInfo) {
            val isRemote = deviceInfo.playbackType == DeviceInfo.PLAYBACK_TYPE_REMOTE
            val wasRemote = _state.value.isRemoteCast
            _state.update {
                it.copy(
                    isRemoteCast = isRemote,
                    deviceInfo = deviceInfo,
                )
            }
            if (isRemote != wasRemote && _state.value.activeChannel != null && _state.value.externalSubtitle != null) {
                reapplyCurrentChannelWithSubtitle(resumePosition = _player.value?.currentPosition ?: 0L)
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            val audioList = mutableListOf<MediaTrackInfo>()
            val textList = mutableListOf<MediaTrackInfo>()

            tracks.groups.forEachIndexed { groupIdx, group ->
                when (group.type) {
                    C.TRACK_TYPE_AUDIO -> {
                        for (i in 0 until group.length) {
                            val format = group.getTrackFormat(i)
                            val lang = format.language
                            val label = format.label
                                ?: lang?.uppercase()
                                ?: "Pista de audio ${audioList.size + 1}"
                            audioList.add(
                                MediaTrackInfo(
                                    groupIndex = groupIdx,
                                    trackIndex = i,
                                    label = label,
                                    language = lang,
                                    isSelected = group.isTrackSelected(i),
                                )
                            )
                        }
                    }

                    C.TRACK_TYPE_TEXT -> {
                        for (i in 0 until group.length) {
                            val format = group.getTrackFormat(i)
                            val lang = format.language
                            val label = format.label
                                ?: lang?.let { if (it.startsWith("es", true)) "Español ($it)" else it.uppercase() }
                                ?: "Subtítulo ${textList.size + 1}"
                            textList.add(
                                MediaTrackInfo(
                                    groupIndex = groupIdx,
                                    trackIndex = i,
                                    label = label,
                                    language = lang,
                                    isSelected = group.isTrackSelected(i),
                                )
                            )
                        }
                    }
                }
            }
            _state.update { it.copy(audioTracks = audioList, textTracks = textList) }
        }

        override fun onCues(cueGroup: CueGroup) {
            latestEmbeddedCueText = cueGroup.cues
                .mapNotNull { it.text?.toString()?.trim() }
                .filter { it.isNotEmpty() }
                .joinToString("\n")
            updateVisibleSubtitleText()
        }

        override fun onPlayerError(error: PlaybackException) {
            val ch = _state.value.activeChannel
            if (!triedAltStream && ch != null && ch.altStreamUrl.isNotBlank()) {
                triedAltStream = true
                val fallbackChannel = ch.copy(streamUrl = ch.altStreamUrl)
                playChannel(
                    channel = fallbackChannel,
                    resumePositionMs = 0L,
                    clearExternalSubtitle = false,
                    recordPrevious = false,
                )
                return
            }
            if (autoReconnectEnabled && ch != null && reconnectAttempts < MAX_RECONNECT_ATTEMPTS) {
                reconnectAttempts++
                val attempt = reconnectAttempts
                val delayMs = attempt * 2_000L
                val resumePos = if (_state.value.isLiveStream) 0L else _state.value.positionMs
                _state.update {
                    it.copy(
                        isBuffering = true,
                        errorMessage = null,
                        reconnectStatus = "Reconectando señal ($attempt/$MAX_RECONNECT_ATTEMPTS)...",
                    )
                }
                reconnectJob?.cancel()
                reconnectJob = scope.launch {
                    delay(delayMs)
                    val controller = _player.value ?: return@launch
                    val mediaItem = buildMediaItem(ch, _state.value.externalSubtitle)
                    controller.setMediaItem(mediaItem, resumePos.coerceAtLeast(0L))
                    applyTrackLanguagePreference(controller, _state.value.subtitlesEnabled)
                    controller.prepare()
                    controller.play()
                }
                return
            }
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    reconnectStatus = null,
                    errorMessage = "No se pudo reproducir la señal (${error.errorCodeName}).",
                )
            }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, GorillaPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    val controller = future.get()
                    _player.value = controller
                    controller.addListener(playerListener)
                    _state.update {
                        it.copy(
                            isRemoteCast = controller.deviceInfo.playbackType == DeviceInfo.PLAYBACK_TYPE_REMOTE,
                            deviceInfo = controller.deviceInfo,
                            isPlaying = controller.isPlaying,
                        )
                    }
                    startProgressTicker()
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    fun playChannel(
        channel: ChannelEntity,
        resumePositionMs: Long = 0L,
        clearExternalSubtitle: Boolean = true,
        episode: SeriesEpisode? = null,
        episodeQueue: List<SeriesEpisode> = emptyList(),
        recordPrevious: Boolean = true,
    ) {
        val controller = _player.value ?: return
        if (recordPrevious && _state.value.activeChannel?.id != channel.id) {
            previousChannel = _state.value.activeChannel
        }
        reconnectJob?.cancel()
        cancelNextEpisodeCountdown()
        reconnectAttempts = 0
        triedAltStream = false
        latestEmbeddedCueText = ""
        val nextExtSub = if (clearExternalSubtitle) null else _state.value.externalSubtitle

        _state.update {
            it.copy(
                activeChannel = channel,
                activeEpisode = episode,
                episodeQueue = episodeQueue,
                isLiveStream = channel.kind == ContentKind.LIVE && episode == null,
                positionMs = resumePositionMs,
                durationMs = 0L,
                externalSubtitle = nextExtSub,
                activeSubtitleText = "",
                reconnectStatus = null,
                nextEpisodeCountdownSeconds = null,
                nextEpisodeTitle = null,
                errorMessage = null,
                isBuffering = true,
            )
        }

        val mediaItem = buildMediaItem(channel, nextExtSub)
        controller.setMediaItem(mediaItem, resumePositionMs.coerceAtLeast(0L))
        applyTrackLanguagePreference(controller, _state.value.subtitlesEnabled)
        controller.prepare()
        controller.play()
    }

    fun playPreviousWatchedChannel(): Boolean {
        val prev = previousChannel ?: return false
        playChannel(prev)
        return true
    }

    fun hasPreviousWatchedChannel(): Boolean = previousChannel != null

    fun stepEpisode(step: Int): Boolean {
        val curEp = _state.value.activeEpisode ?: return false
        val queue = _state.value.episodeQueue
        val idx = queue.indexOfFirst { it.id == curEp.id }
        val nextEp = queue.getOrNull(idx + step) ?: return false
        val ch = _state.value.activeChannel ?: return false
        playChannel(
            channel = ch.copy(
                name = "T${nextEp.season} E${nextEp.episodeNumber} · ${nextEp.title}",
                streamUrl = nextEp.streamUrl,
                logoUrl = nextEp.thumbnailUrl.ifBlank { ch.logoUrl },
                kind = ContentKind.MOVIE,
            ),
            episode = nextEp,
            episodeQueue = queue,
        )
        return true
    }

    private fun maybeStartNextEpisodeCountdown() {
        if (!autoNextEpisodeEnabled) return
        val curEp = _state.value.activeEpisode ?: return
        val queue = _state.value.episodeQueue
        val idx = queue.indexOfFirst { it.id == curEp.id }
        val nextEp = queue.getOrNull(idx + 1) ?: return
        nextEpisodeJob?.cancel()
        nextEpisodeJob = scope.launch {
            var remaining = 8
            while (remaining > 0 && isActive) {
                _state.update {
                    it.copy(
                        nextEpisodeCountdownSeconds = remaining,
                        nextEpisodeTitle = "T${nextEp.season} E${nextEp.episodeNumber} · ${nextEp.title}",
                    )
                }
                delay(1000L)
                remaining--
            }
            if (isActive) {
                stepEpisode(1)
            }
        }
    }

    fun playNextEpisodeNow() {
        cancelNextEpisodeCountdown()
        stepEpisode(1)
    }

    fun cancelNextEpisodeCountdown() {
        nextEpisodeJob?.cancel()
        nextEpisodeJob = null
        if (_state.value.nextEpisodeCountdownSeconds != null || _state.value.nextEpisodeTitle != null) {
            _state.update { it.copy(nextEpisodeCountdownSeconds = null, nextEpisodeTitle = null) }
        }
    }

    private fun reapplyCurrentChannelWithSubtitle(resumePosition: Long) {
        val channel = _state.value.activeChannel ?: return
        val controller = _player.value ?: return
        val extSub = _state.value.externalSubtitle
        val wasPlaying = controller.playWhenReady

        val mediaItem = buildMediaItem(channel, extSub)
        controller.setMediaItem(mediaItem, resumePosition.coerceAtLeast(0L))
        applyTrackLanguagePreference(controller, _state.value.subtitlesEnabled)
        controller.prepare()
        controller.playWhenReady = wasPlaying
    }

    private fun buildMediaItem(
        channel: ChannelEntity,
        extSub: ExternalSubtitleConfig?,
    ): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(channel.name)
            .setSubtitle(channel.groupTitle)
            .apply {
                if (channel.logoUrl.isNotBlank()) {
                    setArtworkUri(Uri.parse(channel.logoUrl))
                }
            }
            .build()

        val subtitleConfigs = buildList {
            if (extSub != null && extSub.enabled) {
                val subUri = if (_state.value.isRemoteCast && !extSub.castHttpUrl.isNullOrBlank()) {
                    Uri.parse(extSub.castHttpUrl)
                } else {
                    Uri.fromFile(File(extSub.cachedVttPath))
                }
                add(
                    MediaItem.SubtitleConfiguration.Builder(subUri)
                        .setMimeType(MimeTypes.TEXT_VTT)
                        .setLanguage("es")
                        .setLabel(extSub.title.ifBlank { "Español (Externo)" })
                        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                        .build()
                )
            }
        }

        return MediaItem.Builder()
            .setMediaId(channel.id.toString())
            .setUri(channel.streamUrl)
            .setMediaMetadata(metadata)
            .setSubtitleConfigurations(subtitleConfigs)
            .build()
    }

    fun setExternalSubtitle(config: ExternalSubtitleConfig?) {
        _state.update {
            it.copy(
                externalSubtitle = config,
                subtitlesEnabled = if (config != null) true else it.subtitlesEnabled,
            )
        }
        val controller = _player.value
        if (controller != null && _state.value.activeChannel != null) {
            if (_state.value.isRemoteCast || config == null) {
                reapplyCurrentChannelWithSubtitle(controller.currentPosition)
            } else {
                updateVisibleSubtitleText()
            }
        }
    }

    fun setSubtitlesEnabled(enabled: Boolean) {
        val ext = _state.value.externalSubtitle?.copy(enabled = enabled)
        _state.update {
            it.copy(
                subtitlesEnabled = enabled,
                externalSubtitle = ext,
            )
        }
        _player.value?.let { applyTrackLanguagePreference(it, enabled) }
        updateVisibleSubtitleText()
    }

    fun adjustSubtitleDelay(deltaMs: Long) {
        val ext = _state.value.externalSubtitle ?: return
        val updated = ext.copy(delayMs = (ext.delayMs + deltaMs).coerceIn(-15_000L, 15_000L))
        _state.update { it.copy(externalSubtitle = updated) }
        updateVisibleSubtitleText()
    }

    fun selectAudioTrack(track: MediaTrackInfo) {
        val controller = _player.value ?: return
        val group = controller.currentTracks.groups.getOrNull(track.groupIndex) ?: return
        controller.trackSelectionParameters = controller.trackSelectionParameters
            .buildUpon()
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, track.trackIndex))
            .build()
    }

    fun selectEmbeddedTextTrack(track: MediaTrackInfo?) {
        val controller = _player.value ?: return
        if (track == null) {
            setSubtitlesEnabled(false)
            return
        }
        val group = controller.currentTracks.groups.getOrNull(track.groupIndex) ?: return
        _state.update { it.copy(subtitlesEnabled = true, externalSubtitle = null) }
        controller.trackSelectionParameters = controller.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, track.trackIndex))
            .build()
    }

    private fun applyTrackLanguagePreference(controller: Player, enabled: Boolean) {
        controller.trackSelectionParameters = controller.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !enabled)
            .setPreferredTextLanguages("es", "spa")
            .build()
    }

    fun togglePlayPause() {
        val controller = _player.value ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_IDLE && _state.value.activeChannel != null) {
                controller.prepare()
            }
            controller.play()
        }
    }

    fun seekBy(deltaMs: Long) {
        val controller = _player.value ?: return
        val target = (controller.currentPosition + deltaMs).coerceAtLeast(0L)
        controller.seekTo(target)
        syncPositionFromPlayer()
    }

    fun seekTo(positionMs: Long) {
        val controller = _player.value ?: return
        controller.seekTo(positionMs.coerceAtLeast(0L))
        syncPositionFromPlayer()
    }

    fun setPlaybackSpeed(speed: Float) {
        val controller = _player.value ?: return
        val clamped = speed.coerceIn(0.5f, 2.0f)
        controller.playbackParameters = PlaybackParameters(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun cycleAspectMode(): AspectMode {
        val values = AspectMode.entries
        val next = values[(values.indexOf(_state.value.aspectMode) + 1) % values.size]
        _state.update { it.copy(aspectMode = next) }
        return next
    }

    fun setAspectMode(mode: AspectMode) {
        _state.update { it.copy(aspectMode = mode) }
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepTimerRemainingSeconds = null) }
            return
        }
        sleepTimerJob = scope.launch {
            var remaining = minutes * 60
            while (remaining > 0 && isActive) {
                _state.update { it.copy(sleepTimerRemainingSeconds = remaining) }
                delay(1000L)
                remaining--
            }
            _state.update { it.copy(sleepTimerRemainingSeconds = null) }
            _player.value?.pause()
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        _state.update { it.copy(sleepTimerRemainingSeconds = null) }
    }

    fun stopPlayback() {
        reconnectJob?.cancel()
        cancelNextEpisodeCountdown()
        reconnectAttempts = 0
        _player.value?.stop()
        _player.value?.clearMediaItems()
        _state.update {
            it.copy(
                activeChannel = null,
                activeEpisode = null,
                episodeQueue = emptyList(),
                isPlaying = false,
                isBuffering = false,
                activeSubtitleText = "",
                reconnectStatus = null,
                nextEpisodeCountdownSeconds = null,
                nextEpisodeTitle = null,
                errorMessage = null,
            )
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                syncPositionFromPlayer()
                delay(250L)
            }
        }
    }

    private fun syncPositionFromPlayer() {
        val controller = _player.value ?: return
        val pos = controller.currentPosition.coerceAtLeast(0L)
        val dur = controller.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
        val isLive = controller.isCurrentMediaItemLive || dur == 0L

        _state.update {
            it.copy(
                positionMs = pos,
                durationMs = dur,
                isLiveStream = isLive,
            )
        }
        updateVisibleSubtitleText()

        val channel = _state.value.activeChannel
        if (channel != null && kotlin.math.abs(pos - lastSavedProgressMs) >= 5_000L) {
            lastSavedProgressMs = pos
            scope.launch {
                repository.saveWatchProgress(channel, pos, dur)
            }
        }
    }

    private fun updateVisibleSubtitleText() {
        val st = _state.value
        if (!st.subtitlesEnabled) {
            if (st.activeSubtitleText.isNotEmpty()) {
                _state.update { it.copy(activeSubtitleText = "") }
            }
            return
        }
        val ext = st.externalSubtitle
        val resolved = if (ext != null && ext.enabled) {
            SubtitleProcessor.findActiveCueText(ext.cues, st.positionMs, ext.delayMs)
        } else {
            latestEmbeddedCueText
        }
        if (resolved != st.activeSubtitleText) {
            _state.update { it.copy(activeSubtitleText = resolved) }
        }
    }

    fun release() {
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        reconnectJob?.cancel()
        nextEpisodeJob?.cancel()
        _player.value?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        _player.value = null
        repository.stopSubtitleServer()
    }

    companion object {
        private const val MAX_RECONNECT_ATTEMPTS = 3
    }
}
