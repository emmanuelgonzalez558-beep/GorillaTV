package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.GorillaDatabase
import com.example.data.local.PlaylistEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.WatchProgressEntity
import com.example.data.remote.CloudSyncRepository
import com.example.data.remote.GoogleAuthManager
import com.example.data.remote.authStateFlow
import com.example.data.repository.GorillaRepository
import com.example.model.AccentPalette
import com.example.model.AspectMode
import com.example.model.CloudPlaylistDoc
import com.example.model.CloudUserSummary
import com.example.model.ContentKind
import com.example.model.MediaTrackInfo
import com.example.model.OpenSubtitleCandidate
import com.example.model.SeriesEpisode
import com.example.model.ShareCodeDoc
import com.example.model.ShareCodeEntry
import com.example.model.UserPreferences
import com.example.model.VodDetailInfo
import com.example.player.GorillaPlayerController
import com.example.player.PlayerPlaybackState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SortOrder(val displayName: String) {
    RECENT("Recientes"),
    AZ("A - Z"),
    ZA("Z - A"),
}

enum class CatalogViewMode(val displayName: String) {
    GRID("Cuadrícula"),
    LIST("Lista"),
}

data class CatalogFilterState(
    val searchQuery: String = "",
    val selectedGroup: String = "Todos",
    val sortOrder: SortOrder = SortOrder.RECENT,
    val viewMode: CatalogViewMode = CatalogViewMode.GRID,
)

data class FeedbackBanner(
    val message: String,
    val isError: Boolean = false,
)

data class DetailSheetState(
    val channel: ChannelEntity,
    val detail: VodDetailInfo? = null,
    val episodes: List<SeriesEpisode> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
)

class GorillaViewModel(application: Application) : AndroidViewModel(application) {
    private val db = GorillaDatabase.getInstance(application)
    private val prefsManager = PreferencesManager(application)
    private val repository = GorillaRepository(application, db.gorillaDao(), prefsManager)
    private val cloudRepository = CloudSyncRepository(application)
    val playerController = GorillaPlayerController(application, repository)

    val preferences: StateFlow<UserPreferences> = repository.observePreferences()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val playlists: StateFlow<List<PlaylistEntity>> = repository.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activePlaylistIds: StateFlow<List<Long>> = combine(playlists, preferences) { list, prefs ->
        val valid = prefs.activePlaylistIds.filter { id -> list.any { it.id == id } }
        when {
            valid.isNotEmpty() -> valid
            list.isNotEmpty() -> listOf(list.first().id)
            else -> emptyList()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val channels: StateFlow<List<ChannelEntity>> = activePlaylistIds
        .flatMapLatest { ids ->
            if (ids.isEmpty()) flowOf(emptyList()) else repository.observeChannels(ids)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val favoriteChannels: StateFlow<List<ChannelEntity>> = activePlaylistIds
        .flatMapLatest { ids ->
            if (ids.isEmpty()) flowOf(emptyList()) else repository.observeFavorites(ids)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val epgByChannel: StateFlow<Map<String, List<EpgProgramEntity>>> = activePlaylistIds
        .flatMapLatest { ids ->
            if (ids.isEmpty()) flowOf(emptyList()) else repository.observeActiveEpg(ids)
        }
        .combine(MutableStateFlow(Unit)) { list, _ ->
            list.groupBy { it.tvgId }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val watchProgress: StateFlow<List<WatchProgressEntity>> = repository.observeWatchProgress()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playbackState: StateFlow<PlayerPlaybackState> = playerController.state

    private val _filterState = MutableStateFlow(CatalogFilterState())
    val filterState: StateFlow<CatalogFilterState> = _filterState.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedback = MutableStateFlow<FeedbackBanner?>(null)
    val feedback: StateFlow<FeedbackBanner?> = _feedback.asStateFlow()

    private val _detailState = MutableStateFlow<DetailSheetState?>(null)
    val detailState: StateFlow<DetailSheetState?> = _detailState.asStateFlow()

    private val _multiViewChannels = MutableStateFlow<List<ChannelEntity?>>(listOf(null, null, null, null))
    val multiViewChannels: StateFlow<List<ChannelEntity?>> = _multiViewChannels.asStateFlow()

    private val _openSubResults = MutableStateFlow<List<OpenSubtitleCandidate>>(emptyList())
    val openSubResults: StateFlow<List<OpenSubtitleCandidate>> = _openSubResults.asStateFlow()

    private val _unlockedCategories = MutableStateFlow<Set<String>>(emptySet())
    val unlockedCategories: StateFlow<Set<String>> = _unlockedCategories.asStateFlow()

    val cloudUser: StateFlow<CloudUserSummary?> = Firebase.auth.authStateFlow()
        .map { user ->
            user?.let {
                CloudUserSummary(
                    uid = it.uid,
                    displayName = it.displayName?.takeIf { n -> n.isNotBlank() } ?: "Usuario GorillaTV",
                    email = it.email.orEmpty(),
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val cloudPlaylists: StateFlow<List<CloudPlaylistDoc>> = cloudUser
        .flatMapLatest { user ->
            if (user == null) {
                flowOf(emptyList())
            } else {
                cloudRepository.observeCloudPlaylists(user.uid)
                    .catch { err ->
                        val firestoreErr = generateSequence(err) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreErr == null && err is CancellationException) throw err
                        Log.w("GorillaCloudVM", "Error observing cloudPlaylists", firestoreErr ?: err)
                        emit(emptyList())
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val myShareCodes: StateFlow<List<ShareCodeDoc>> = cloudUser
        .flatMapLatest { user ->
            if (user == null) {
                flowOf(emptyList())
            } else {
                cloudRepository.observeMyShareCodes(user.uid)
                    .catch { err ->
                        val firestoreErr = generateSequence(err) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreErr == null && err is CancellationException) throw err
                        Log.w("GorillaCloudVM", "Error observing shareCodes", firestoreErr ?: err)
                        emit(emptyList())
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isCloudBusy = MutableStateFlow(false)
    val isCloudBusy: StateFlow<Boolean> = _isCloudBusy.asStateFlow()

    private val _lastGeneratedShareCode = MutableStateFlow<String?>(null)
    val lastGeneratedShareCode: StateFlow<String?> = _lastGeneratedShareCode.asStateFlow()

    init {
        playerController.connect()
        viewModelScope.launch {
            preferences.collect { prefs ->
                playerController.setAspectMode(prefs.defaultAspectMode)
            }
        }
    }

    fun showFeedbackMessage(message: String, isError: Boolean = false) {
        _feedback.value = FeedbackBanner(message, isError = isError)
    }

    fun attemptSilentCloudSignIn(context: Context) {
        viewModelScope.launch {
            val user = GoogleAuthManager.attemptSilentSignIn(context)
            if (user != null) {
                cloudRepository.ensureUserProfile(
                    uid = user.uid,
                    displayName = user.displayName ?: "Usuario GorillaTV",
                )
            }
        }
    }

    fun signInWithGoogle(context: Context) {
        viewModelScope.launch {
            _isCloudBusy.value = true
            when (val outcome = GoogleAuthManager.signInInteractive(context)) {
                is GoogleAuthManager.SignInOutcome.Success -> {
                    cloudRepository.ensureUserProfile(
                        uid = outcome.user.uid,
                        displayName = outcome.user.displayName ?: "Usuario GorillaTV",
                    )
                    _feedback.value = FeedbackBanner(
                        "Sesión iniciada como ${outcome.user.displayName ?: outcome.user.email ?: "Google"}."
                    )
                }
                GoogleAuthManager.SignInOutcome.Cancelled -> Unit
                is GoogleAuthManager.SignInOutcome.Error -> {
                    _feedback.value = FeedbackBanner(outcome.message, isError = true)
                }
            }
            _isCloudBusy.value = false
        }
    }

    fun signOutCloud(context: Context) {
        viewModelScope.launch {
            _isCloudBusy.value = true
            _lastGeneratedShareCode.value = null
            GoogleAuthManager.signOut(context)
            _feedback.value = FeedbackBanner("Sesión de Google cerrada.")
            _isCloudBusy.value = false
        }
    }

    fun uploadPlaylistsToCloud() {
        val user = cloudUser.value ?: run {
            _feedback.value = FeedbackBanner("Inicia sesión con Google primero.", isError = true)
            return
        }
        viewModelScope.launch {
            _isCloudBusy.value = true
            cloudRepository.ensureUserProfile(user.uid, user.displayName)
            cloudRepository.syncLocalPlaylistsToCloud(user.uid, playlists.value)
                .onSuccess { count ->
                    _feedback.value = FeedbackBanner(
                        "Se sincronizaron $count lista(s) en tu nube de Google."
                    )
                }
                .onFailure { err ->
                    _feedback.value = FeedbackBanner(
                        err.message ?: "No se pudieron subir las listas a la nube.",
                        isError = true,
                    )
                }
            _isCloudBusy.value = false
        }
    }

    fun downloadPlaylistsFromCloud() {
        val items = cloudPlaylists.value
        if (items.isEmpty()) {
            _feedback.value = FeedbackBanner("No tienes listas guardadas en la nube todavía.")
            return
        }
        val entries = items.map { doc ->
            ShareCodeEntry(
                name = doc.name,
                sourceType = doc.sourceType,
                sourceUri = doc.sourceUri,
                epgUrl = doc.epgUrl,
                xtreamServer = doc.xtreamServer,
                xtreamUser = doc.xtreamUser,
                xtreamPass = doc.xtreamPass,
            )
        }
        viewModelScope.launch {
            _isCloudBusy.value = true
            _isBusy.value = true
            repository.importPortableEntries(entries)
                .onSuccess { (imported, skipped) ->
                    val msg = when {
                        imported > 0 && skipped > 0 -> "$imported lista(s) descargadas ($skipped ya estaban en este dispositivo)."
                        imported > 0 -> "$imported lista(s) sincronizadas desde tu nube."
                        else -> "Todas tus listas de la nube ya están cargadas en este dispositivo."
                    }
                    _feedback.value = FeedbackBanner(msg)
                }
                .onFailure { err ->
                    _feedback.value = FeedbackBanner(
                        err.message ?: "Error al sincronizar desde la nube.",
                        isError = true,
                    )
                }
            _isBusy.value = false
            _isCloudBusy.value = false
        }
    }

    fun deleteCloudPlaylist(docId: String) {
        val user = cloudUser.value ?: return
        viewModelScope.launch {
            _isCloudBusy.value = true
            cloudRepository.deleteCloudPlaylist(user.uid, docId)
                .onSuccess {
                    _feedback.value = FeedbackBanner("Lista eliminada de la nube.")
                }
                .onFailure { err ->
                    _feedback.value = FeedbackBanner(
                        err.message ?: "No se pudo eliminar de la nube.",
                        isError = true,
                    )
                }
            _isCloudBusy.value = false
        }
    }

    fun generateShareCode() {
        val user = cloudUser.value ?: run {
            _feedback.value = FeedbackBanner("Inicia sesión con Google primero.", isError = true)
            return
        }
        viewModelScope.launch {
            _isCloudBusy.value = true
            cloudRepository.createShareCode(user.uid, "", playlists.value)
                .onSuccess { code ->
                    _lastGeneratedShareCode.value = code
                    _feedback.value = FeedbackBanner("Código generado: $code")
                }
                .onFailure { err ->
                    _feedback.value = FeedbackBanner(
                        err.message ?: "No se pudo generar el código.",
                        isError = true,
                    )
                }
            _isCloudBusy.value = false
        }
    }

    fun redeemShareCode(rawCode: String) {
        viewModelScope.launch {
            _isCloudBusy.value = true
            _isBusy.value = true
            cloudRepository.redeemShareCode(rawCode)
                .onSuccess { bundle ->
                    repository.importPortableEntries(bundle.entries)
                        .onSuccess { (imported, skipped) ->
                            val msg = when {
                                imported > 0 && skipped > 0 ->
                                    "Código ${bundle.codeId}: $imported lista(s) cargadas ($skipped duplicadas)."
                                imported > 0 ->
                                    "Código ${bundle.codeId}: $imported lista(s) cargadas correctamente."
                                else ->
                                    "Las listas del código ${bundle.codeId} ya estaban en este dispositivo."
                            }
                            _feedback.value = FeedbackBanner(msg)
                        }
                        .onFailure { err ->
                            _feedback.value = FeedbackBanner(
                                err.message ?: "El código existe, pero falló la descarga de la lista.",
                                isError = true,
                            )
                        }
                }
                .onFailure { err ->
                    _feedback.value = FeedbackBanner(
                        err.message ?: "No se pudo cargar el código.",
                        isError = true,
                    )
                }
            _isBusy.value = false
            _isCloudBusy.value = false
        }
    }

    fun deleteShareCode(codeId: String) {
        viewModelScope.launch {
            _isCloudBusy.value = true
            cloudRepository.deleteShareCode(codeId)
                .onSuccess {
                    if (_lastGeneratedShareCode.value == codeId) {
                        _lastGeneratedShareCode.value = null
                    }
                    _feedback.value = FeedbackBanner("Código $codeId eliminado.")
                }
                .onFailure { err ->
                    _feedback.value = FeedbackBanner(
                        err.message ?: "No se pudo eliminar el código.",
                        isError = true,
                    )
                }
            _isCloudBusy.value = false
        }
    }

    fun dismissFeedback() {
        _feedback.value = null
    }

    fun updateSearchQuery(query: String) {
        _filterState.update { it.copy(searchQuery = query) }
    }

    fun selectGroup(group: String) {
        _filterState.update { it.copy(selectedGroup = group) }
    }

    fun selectSortOrder(order: SortOrder) {
        _filterState.update { it.copy(sortOrder = order) }
    }

    fun setCatalogViewMode(mode: CatalogViewMode) {
        _filterState.update { it.copy(viewMode = mode) }
    }

    fun resetFilters() {
        _filterState.update {
            CatalogFilterState(viewMode = it.viewMode)
        }
    }

    fun isChannelPinLocked(channel: ChannelEntity): Boolean {
        val prefs = preferences.value
        if (prefs.parentalPin.length != 4 || prefs.blockedCategories.isEmpty()) return false
        if (_unlockedCategories.value.contains(channel.groupTitle)) return false
        return prefs.blockedCategories.any { blocked ->
            channel.groupTitle.contains(blocked, ignoreCase = true)
        }
    }

    fun unlockCategory(groupTitle: String) {
        _unlockedCategories.update { it + groupTitle }
    }

    fun openChannelOrDetail(channel: ChannelEntity, onOpenPlayer: () -> Unit) {
        when (channel.kind) {
            ContentKind.LIVE -> {
                playChannel(channel)
                onOpenPlayer()
            }
            ContentKind.MOVIE -> {
                _detailState.value = DetailSheetState(channel = channel, isLoading = true)
                viewModelScope.launch {
                    repository.fetchVodDetail(channel, preferences.value.tmdbApiKey)
                        .onSuccess { info ->
                            _detailState.update { it?.copy(detail = info, isLoading = false) }
                        }
                        .onFailure {
                            _detailState.update { it?.copy(isLoading = false) }
                        }
                }
            }
            ContentKind.SERIES -> {
                _detailState.value = DetailSheetState(channel = channel, isLoading = true)
                viewModelScope.launch {
                    repository.fetchSeriesDetail(channel)
                        .onSuccess { (info, episodes) ->
                            _detailState.update {
                                it?.copy(detail = info, episodes = episodes, isLoading = false)
                            }
                        }
                        .onFailure { err ->
                            _detailState.update {
                                it?.copy(isLoading = false, error = err.message ?: "No se pudieron cargar los episodios.")
                            }
                        }
                }
            }
        }
    }

    fun closeDetailSheet() {
        _detailState.value = null
    }

    fun playChannel(channel: ChannelEntity, resumePositionMs: Long = 0L) {
        val prefs = preferences.value
        _openSubResults.value = emptyList()
        playerController.setSubtitlesEnabled(prefs.subtitlesEnabledByDefault)
        playerController.playChannel(channel, resumePositionMs = resumePositionMs)
    }

    fun playSeriesEpisode(
        seriesChannel: ChannelEntity,
        episode: SeriesEpisode,
        allEpisodes: List<SeriesEpisode>,
    ) {
        val prefs = preferences.value
        _openSubResults.value = emptyList()
        playerController.setSubtitlesEnabled(prefs.subtitlesEnabledByDefault)
        playerController.playChannel(
            channel = seriesChannel.copy(
                name = "T${episode.season} E${episode.episodeNumber} · ${episode.title}",
                streamUrl = episode.streamUrl,
                logoUrl = episode.thumbnailUrl.ifBlank { seriesChannel.logoUrl },
                kind = ContentKind.MOVIE,
            ),
            episode = episode,
            episodeQueue = allEpisodes,
        )
        _detailState.value = null
    }

    fun playWatchProgressItem(item: WatchProgressEntity) {
        val existing = channels.value.firstOrNull { it.id == item.channelId }
            ?: ChannelEntity(
                id = item.channelId,
                playlistId = item.playlistId,
                name = item.title,
                streamUrl = item.streamUrl,
                logoUrl = item.logoUrl,
                groupTitle = item.groupTitle,
                kind = item.kind,
            )
        playChannel(existing, resumePositionMs = if (item.kind == ContentKind.LIVE) 0L else item.positionMs)
    }

    fun playRandomChannel(onOpenPlayer: () -> Unit) {
        val candidates = channels.value.filter { it.kind != ContentKind.SERIES }
        if (candidates.isEmpty()) {
            _feedback.value = FeedbackBanner("No hay canales disponibles para reproducir.", isError = true)
            return
        }
        val pick = candidates.random()
        _feedback.value = FeedbackBanner("Reproduciendo al azar: ${pick.name}")
        playChannel(pick)
        onOpenPlayer()
    }

    fun zapChannel(step: Int) {
        val current = playbackState.value.activeChannel ?: return
        val list = channels.value.filter { it.kind == current.kind }.ifEmpty { channels.value }
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == current.id }
        val nextIdx = if (idx < 0) 0 else (idx + step + list.size) % list.size
        playChannel(list[nextIdx])
    }

    fun setMultiViewCell(index: Int, channel: ChannelEntity?) {
        if (index !in 0..3) return
        _multiViewChannels.update { list ->
            list.toMutableList().also { it[index] = channel }
        }
    }

    fun toggleFavorite(channel: ChannelEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(channel)
        }
    }

    fun importPlaylistUrl(name: String, url: String, epgUrl: String) {
        if (url.isBlank()) {
            _feedback.value = FeedbackBanner("Ingresa una URL M3U válida.", isError = true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.importPlaylistFromUrl(name, url, epgUrl)
                .onSuccess { playlist ->
                    _feedback.value = FeedbackBanner(
                        "Lista \"${playlist.name}\" cargada (${playlist.channelCount} elementos)."
                    )
                }
                .onFailure { err ->
                    _feedback.value = FeedbackBanner(
                        err.message ?: "Error al descargar la lista M3U.",
                        isError = true,
                    )
                }
            _isBusy.value = false
        }
    }

    fun importPlaylistFile(name: String, uri: Uri, epgUrl: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.importPlaylistFromUri(name, uri, epgUrl)
                .onSuccess { playlist ->
                    _feedback.value = FeedbackBanner(
                        "Archivo \"${playlist.name}\" importado (${playlist.channelCount} elementos)."
                    )
                }
                .onFailure { err ->
                    _feedback.value = FeedbackBanner(
                        err.message ?: "No se pudo leer el archivo M3U.",
                        isError = true,
                    )
                }
            _isBusy.value = false
        }
    }

    fun importXtreamCodes(
        name: String,
        server: String,
        user: String,
        pass: String,
        epgUrl: String,
    ) {
        if (server.isBlank() || user.isBlank() || pass.isBlank()) {
            _feedback.value = FeedbackBanner("Completa servidor, usuario y contraseña de Xtream Codes.", isError = true)
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.importXtreamPlaylist(name, server, user, pass, epgUrl)
                .onSuccess { playlist ->
                    _feedback.value = FeedbackBanner(
                        "Xtream \"${playlist.name}\" conectado (${playlist.channelCount} títulos)."
                    )
                }
                .onFailure { err ->
                    _feedback.value = FeedbackBanner(
                        err.message ?: "No se pudo conectar al servidor Xtream Codes.",
                        isError = true,
                    )
                }
            _isBusy.value = false
        }
    }

    fun loadDemoPlaylist() {
        viewModelScope.launch {
            _isBusy.value = true
            repository.loadDemoPlaylist()
                .onSuccess { playlist ->
                    _feedback.value = FeedbackBanner(
                        "Señales demo cargadas (${playlist.channelCount} elementos)."
                    )
                }
                .onFailure { err ->
                    _feedback.value = FeedbackBanner(
                        err.message ?: "Error al cargar la lista demo.",
                        isError = true,
                    )
                }
            _isBusy.value = false
        }
    }

    fun refreshPlaylist(playlist: PlaylistEntity) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.refreshPlaylist(playlist)
                .onSuccess { count ->
                    _feedback.value = FeedbackBanner("Lista \"${playlist.name}\" actualizada ($count elementos).")
                }
                .onFailure { err ->
                    _feedback.value = FeedbackBanner(
                        err.message ?: "No se pudo actualizar la lista.",
                        isError = true,
                    )
                }
            _isBusy.value = false
        }
    }

    fun togglePlaylistActive(playlistId: Long) {
        viewModelScope.launch {
            val current = activePlaylistIds.value.toMutableSet()
            if (current.contains(playlistId)) {
                if (current.size > 1) current.remove(playlistId)
            } else {
                current.add(playlistId)
            }
            repository.setActivePlaylistIds(current)
            resetFilters()
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            _feedback.value = FeedbackBanner("Lista eliminada.")
        }
    }

    fun loadExternalSubtitleUri(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.loadExternalSubtitleFromUri(uri)
                .onSuccess { config ->
                    playerController.setExternalSubtitle(config)
                    _feedback.value = FeedbackBanner(
                        "Subtítulos en español cargados (${config.cues.size} líneas)."
                    )
                }
                .onFailure { err ->
                    _feedback.value = FeedbackBanner(
                        err.message ?: "No se pudieron cargar los subtítulos.",
                        isError = true,
                    )
                }
            _isBusy.value = false
        }
    }

    fun loadExternalSubtitleUrl(url: String) {
        if (url.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.loadExternalSubtitleFromUrl(url)
                .onSuccess { config ->
                    playerController.setExternalSubtitle(config)
                    _feedback.value = FeedbackBanner(
                        "Subtítulos en español descargados (${config.cues.size} líneas)."
                    )
                }
                .onFailure { err ->
                    _feedback.value = FeedbackBanner(
                        err.message ?: "Error al descargar el archivo de subtítulos.",
                        isError = true,
                    )
                }
            _isBusy.value = false
        }
    }

    fun searchOpenSubtitlesForActive() {
        val title = playbackState.value.activeChannel?.name ?: return
        val apiKey = preferences.value.openSubtitlesApiKey
        viewModelScope.launch {
            _isBusy.value = true
            repository.searchOpenSubtitles(title, apiKey)
                .onSuccess { list ->
                    _openSubResults.value = list
                    if (list.isEmpty()) {
                        _feedback.value = FeedbackBanner("Sin resultados en español en OpenSubtitles.")
                    }
                }
                .onFailure { err ->
                    _feedback.value = FeedbackBanner(err.message ?: "Error buscando subtítulos.", isError = true)
                }
            _isBusy.value = false
        }
    }

    fun selectOpenSubtitleCandidate(candidate: OpenSubtitleCandidate) {
        val apiKey = preferences.value.openSubtitlesApiKey
        viewModelScope.launch {
            _isBusy.value = true
            repository.downloadOpenSubtitle(candidate, apiKey)
                .onSuccess { config ->
                    playerController.setExternalSubtitle(config)
                    _feedback.value = FeedbackBanner("Subtítulo descargado: ${config.title}")
                }
                .onFailure { err ->
                    _feedback.value = FeedbackBanner(err.message ?: "No se pudo descargar el subtítulo.", isError = true)
                }
            _isBusy.value = false
        }
    }

    fun clearExternalSubtitle() {
        playerController.setExternalSubtitle(null)
    }

    fun toggleSubtitlesEnabled(enabled: Boolean) {
        playerController.setSubtitlesEnabled(enabled)
    }

    fun adjustSubtitleDelay(deltaMs: Long) {
        playerController.adjustSubtitleDelay(deltaMs)
    }

    fun selectAudioTrack(track: MediaTrackInfo) {
        playerController.selectAudioTrack(track)
    }

    fun selectEmbeddedTextTrack(track: MediaTrackInfo?) {
        playerController.selectEmbeddedTextTrack(track)
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            repository.exportBackupToUri(uri)
                .onSuccess { _feedback.value = FeedbackBanner("Respaldo exportado correctamente.") }
                .onFailure { _feedback.value = FeedbackBanner(it.message ?: "Error al exportar.", isError = true) }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            repository.importBackupFromUri(uri)
                .onSuccess { count ->
                    _feedback.value = FeedbackBanner("Respaldo importado ($count favoritos restaurados).")
                }
                .onFailure { _feedback.value = FeedbackBanner(it.message ?: "Archivo inválido.", isError = true) }
        }
    }

    // Settings updates
    fun setAccentPalette(palette: AccentPalette) {
        viewModelScope.launch { prefsManager.setAccentPalette(palette) }
    }

    fun setSubtitlesEnabledDefault(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setSubtitlesEnabledByDefault(enabled) }
    }

    fun setSubtitleFontScale(scale: Float) {
        viewModelScope.launch { prefsManager.setSubtitleFontScale(scale) }
    }

    fun setSubtitleBackgroundOpacity(opacity: Float) {
        viewModelScope.launch { prefsManager.setSubtitleBackgroundOpacity(opacity) }
    }

    fun setDefaultAspectMode(mode: AspectMode) {
        viewModelScope.launch { prefsManager.setDefaultAspectMode(mode) }
        playerController.setAspectMode(mode)
    }

    fun setAutoPlayNextChannel(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setAutoPlayNextChannel(enabled) }
    }

    fun setParentalControl(pin: String, blockedCategories: Set<String>) {
        viewModelScope.launch {
            prefsManager.setParentalControl(pin, blockedCategories)
            _unlockedCategories.value = emptySet()
            _feedback.value = FeedbackBanner(
                if (pin.isEmpty()) "Control parental desactivado." else "Control parental guardado."
            )
        }
    }

    fun setTmdbApiKey(key: String) {
        viewModelScope.launch { prefsManager.setTmdbApiKey(key) }
    }

    fun setOpenSubtitlesApiKey(key: String) {
        viewModelScope.launch { prefsManager.setOpenSubtitlesApiKey(key) }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            repository.clearWatchProgress()
            _feedback.value = FeedbackBanner("Historial de reproducción borrado.")
        }
    }

    override fun onCleared() {
        playerController.release()
        super.onCleared()
    }
}
