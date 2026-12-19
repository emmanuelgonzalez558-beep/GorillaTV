package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.ChannelEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.GorillaDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.ProgramReminderEntity
import com.example.data.local.WatchProgressEntity
import com.example.data.remote.CloudSyncRepository
import com.example.model.CloudFavoriteDoc
import com.example.model.CloudProgressDoc
import com.example.model.ContentKind
import com.example.model.ExternalSubtitleConfig
import com.example.model.OpenSubtitleCandidate
import com.example.model.SeriesEpisode
import com.example.model.ShareCodeEntry
import com.example.model.UserPreferences
import com.example.model.VodDetailInfo
import com.example.notifications.ReminderScheduler
import com.example.util.M3uParser
import com.example.util.SubtitleHttpServer
import com.example.util.SubtitleProcessor
import com.example.util.XmltvEpgParser
import com.example.util.XtreamApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

class GorillaRepository(
    private val context: Context,
    private val dao: GorillaDao,
    val preferencesManager: PreferencesManager,
) {
    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val xtreamClient = XtreamApiClient(okHttpClient)
    private val subtitleHttpServer = SubtitleHttpServer()

    fun observePlaylists(): Flow<List<PlaylistEntity>> = dao.observePlaylists()
    fun observeChannels(playlistIds: List<Long>): Flow<List<ChannelEntity>> =
        dao.observeChannelsForPlaylists(playlistIds)
    fun observeFavorites(playlistIds: List<Long>): Flow<List<ChannelEntity>> =
        dao.observeFavoriteChannels(playlistIds)
    fun observeWatchProgress(): Flow<List<WatchProgressEntity>> = dao.observeWatchProgress()
    fun observePreferences(): Flow<UserPreferences> = preferencesManager.preferences

    fun observeActiveEpg(playlistIds: List<Long>): Flow<List<EpgProgramEntity>> {
        val now = System.currentTimeMillis()
        return dao.observeActiveEpgPrograms(
            playlistIds = playlistIds,
            nowMs = now - 3_600_000L,
            horizonMs = now + 6 * 3_600_000L,
        )
    }

    fun observeReminders(): Flow<List<ProgramReminderEntity>> =
        dao.observeReminders(System.currentTimeMillis() - 60_000L)

    suspend fun getAllLocalFavorites(): List<ChannelEntity> = withContext(Dispatchers.IO) {
        dao.getAllFavoriteChannels()
    }

    suspend fun applyCloudFavorites(docs: List<CloudFavoriteDoc>): Int = withContext(Dispatchers.IO) {
        var applied = 0
        docs.forEach { doc ->
            if (doc.streamUrl.isNotBlank()) {
                val existing = dao.getChannelByStreamUrl(doc.streamUrl)
                if (existing != null && !existing.isFavorite) {
                    dao.setFavoriteByStreamUrl(doc.streamUrl, true)
                    applied++
                }
            }
        }
        applied
    }

    suspend fun applyCloudProgress(docs: List<CloudProgressDoc>): Int = withContext(Dispatchers.IO) {
        var applied = 0
        docs.forEach { doc ->
            if (doc.streamUrl.isNotBlank()) {
                val localChannel = dao.getChannelByStreamUrl(doc.streamUrl)
                val channelId = localChannel?.id ?: (doc.streamUrl.hashCode().toLong() and 0x7FFFFFFFL) + 1_000_000_000L
                val playlistId = localChannel?.playlistId ?: 0L
                val kind = runCatching { ContentKind.valueOf(doc.kind) }.getOrDefault(ContentKind.MOVIE)
                dao.upsertWatchProgress(
                    WatchProgressEntity(
                        channelId = channelId,
                        playlistId = playlistId,
                        streamUrl = doc.streamUrl,
                        title = doc.title.ifBlank { localChannel?.name ?: "Video" },
                        logoUrl = doc.logoUrl.ifBlank { localChannel?.logoUrl.orEmpty() },
                        groupTitle = doc.groupTitle.ifBlank { localChannel?.groupTitle.orEmpty() },
                        kind = kind,
                        positionMs = doc.positionMs.coerceAtLeast(0L),
                        durationMs = doc.durationMs.coerceAtLeast(0L),
                        updatedAt = doc.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                    )
                )
                applied++
            }
        }
        applied
    }

    suspend fun scheduleReminder(
        channel: ChannelEntity,
        program: EpgProgramEntity,
        minutesBefore: Int = 5,
    ): ProgramReminderEntity = withContext(Dispatchers.IO) {
        dao.pruneExpiredReminders(System.currentTimeMillis() - 60 * 60_000L)
        val key = "${program.tvgId}_${program.startMs}"
        val notifyAt = maxOf(
            program.startMs - minutesBefore * 60_000L,
            System.currentTimeMillis() + 10_000L,
        )
        val entity = ProgramReminderEntity(
            reminderKey = key,
            channelId = channel.id,
            channelName = channel.name,
            streamUrl = channel.streamUrl,
            groupTitle = channel.groupTitle,
            logoUrl = channel.logoUrl,
            tvgId = program.tvgId,
            programTitle = program.title,
            startMs = program.startMs,
            endMs = program.endMs,
            notifyAtMs = notifyAt,
        )
        dao.upsertReminder(entity)
        ReminderScheduler.schedule(context, entity)
        entity
    }

    suspend fun cancelReminder(reminderKey: String) = withContext(Dispatchers.IO) {
        ReminderScheduler.cancel(context, reminderKey)
        dao.deleteReminder(reminderKey)
    }

    suspend fun importPlaylistFromUrl(
        name: String,
        m3uUrl: String,
        epgUrl: String = "",
    ): Result<PlaylistEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = downloadBytes(m3uUrl.trim())
            val parsed = M3uParser.parse(ByteArrayInputStream(bytes))
            require(parsed.channels.isNotEmpty()) {
                "No se encontraron canales válidos en la lista M3U."
            }
            val resolvedEpgUrl = epgUrl.trim().ifEmpty { parsed.detectedEpgUrl }
            val playlistId = dao.insertPlaylist(
                PlaylistEntity(
                    name = name.trim().ifEmpty { "Lista M3U" },
                    sourceType = "URL",
                    sourceUri = m3uUrl.trim(),
                    epgUrl = resolvedEpgUrl,
                    channelCount = parsed.channels.size,
                )
            )
            dao.replacePlaylistChannels(playlistId, parsed.channels, resolvedEpgUrl)
            addPlaylistToActive(playlistId)

            if (resolvedEpgUrl.isNotBlank()) {
                runCatching { syncEpgInternal(playlistId, resolvedEpgUrl) }
            }
            dao.getPlaylistById(playlistId)!!
        }
    }

    suspend fun importPlaylistFromUri(
        name: String,
        uri: Uri,
        epgUrl: String = "",
    ): Result<PlaylistEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("No se pudo abrir el archivo M3U seleccionado.")
            val decoded = SubtitleProcessor.decodeBytesSmart(rawBytes)
            val parsed = M3uParser.parse(ByteArrayInputStream(decoded.toByteArray(Charsets.UTF_8)))
            require(parsed.channels.isNotEmpty()) {
                "El archivo no contiene enlaces de reproducción M3U válidos."
            }
            val fileName = resolveDisplayName(uri) ?: "Archivo M3U"
            val resolvedName = name.trim().ifEmpty { fileName.substringBeforeLast('.') }
            val resolvedEpg = epgUrl.trim().ifEmpty { parsed.detectedEpgUrl }

            val playlistId = dao.insertPlaylist(
                PlaylistEntity(
                    name = resolvedName,
                    sourceType = "FILE",
                    sourceUri = uri.toString(),
                    epgUrl = resolvedEpg,
                    channelCount = parsed.channels.size,
                )
            )
            dao.replacePlaylistChannels(playlistId, parsed.channels, resolvedEpg)
            addPlaylistToActive(playlistId)

            if (resolvedEpg.isNotBlank()) {
                runCatching { syncEpgInternal(playlistId, resolvedEpg) }
            }
            dao.getPlaylistById(playlistId)!!
        }
    }

    suspend fun importXtreamPlaylist(
        name: String,
        server: String,
        user: String,
        pass: String,
        epgUrl: String = "",
    ): Result<PlaylistEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedServer = xtreamClient.normalizeServer(server)
            val resolvedName = name.trim().ifEmpty {
                Uri.parse(normalizedServer).host ?: "Xtream Codes"
            }
            val channels = xtreamClient.testAndFetchAll(
                playlistId = 0L,
                playlistName = resolvedName,
                serverRaw = normalizedServer,
                user = user,
                pass = pass,
            )
            require(channels.isNotEmpty()) {
                "La cuenta Xtream no devolvió canales, películas ni series."
            }
            val autoEpg = epgUrl.trim().ifEmpty {
                "$normalizedServer/xmltv.php?username=${user.trim()}&password=$pass"
            }
            val playlistId = dao.insertPlaylist(
                PlaylistEntity(
                    name = resolvedName,
                    sourceType = "XTREAM",
                    sourceUri = normalizedServer,
                    epgUrl = autoEpg,
                    xtreamServer = normalizedServer,
                    xtreamUser = user.trim(),
                    xtreamPass = pass,
                    channelCount = channels.size,
                )
            )
            dao.replacePlaylistChannels(playlistId, channels, autoEpg)
            addPlaylistToActive(playlistId)
            runCatching { syncEpgInternal(playlistId, autoEpg) }
            dao.getPlaylistById(playlistId)!!
        }
    }

    suspend fun loadDemoPlaylist(): Result<PlaylistEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val demoM3u = """
                #EXTM3U
                #EXTINF:-1 tvg-id="bbb.test" group-title="Cine y Cortos (Demo)",Big Buck Bunny (HD)
                https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8
                #EXTINF:-1 tvg-id="sintel.test" group-title="Cine y Cortos (Demo)",Sintel - Película Abierta
                https://bitdash-a.akamaihd.net/content/sintel/hls/playlist.m3u8
                #EXTINF:-1 tvg-id="tears.test" group-title="Cine y Cortos (Demo)",Tears of Steel (4K HLS)
                https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8
                #EXTINF:-1 tvg-id="bipbop.test" group-title="TV en Vivo (Demo)",Señal de Prueba BipBop
                https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8
                #EXTINF:-1 tvg-id="arte.test" group-title="Series y Documentales (Demo)",Documental - Elephants Dream
                https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4
            """.trimIndent()

            val parsed = M3uParser.parse(ByteArrayInputStream(demoM3u.toByteArray(Charsets.UTF_8)))
            val playlistId = dao.insertPlaylist(
                PlaylistEntity(
                    name = "Canales Demo Abiertos",
                    sourceType = "DEMO",
                    sourceUri = "demo://open-streams",
                    channelCount = parsed.channels.size,
                )
            )
            dao.replacePlaylistChannels(playlistId, parsed.channels, "")
            addPlaylistToActive(playlistId)
            dao.getPlaylistById(playlistId)!!
        }
    }

    suspend fun refreshPlaylist(playlist: PlaylistEntity): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            when (playlist.sourceType) {
                "XTREAM" -> {
                    val fetched = xtreamClient.testAndFetchAll(
                        playlistId = playlist.id,
                        playlistName = playlist.name,
                        serverRaw = playlist.xtreamServer,
                        user = playlist.xtreamUser,
                        pass = playlist.xtreamPass,
                    )
                    require(fetched.isNotEmpty()) { "El servidor Xtream no devolvió contenido." }
                    dao.replacePlaylistChannels(playlist.id, fetched, playlist.epgUrl)
                    if (playlist.epgUrl.isNotBlank()) runCatching { syncEpgInternal(playlist.id, playlist.epgUrl) }
                    fetched.size
                }
                "URL" -> {
                    val bytes = downloadBytes(playlist.sourceUri)
                    val parsed = M3uParser.parse(ByteArrayInputStream(bytes))
                    require(parsed.channels.isNotEmpty()) { "La lista M3U no devolvió canales." }
                    val epg = playlist.epgUrl.ifBlank { parsed.detectedEpgUrl }
                    dao.replacePlaylistChannels(playlist.id, parsed.channels, epg)
                    if (epg.isNotBlank()) runCatching { syncEpgInternal(playlist.id, epg) }
                    parsed.channels.size
                }
                "FILE" -> {
                    val uri = Uri.parse(playlist.sourceUri)
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("El archivo local ya no está accesible.")
                    val decoded = SubtitleProcessor.decodeBytesSmart(bytes)
                    val parsed = M3uParser.parse(ByteArrayInputStream(decoded.toByteArray(Charsets.UTF_8)))
                    require(parsed.channels.isNotEmpty()) { "El archivo no contiene canales válidos." }
                    dao.replacePlaylistChannels(playlist.id, parsed.channels, playlist.epgUrl)
                    parsed.channels.size
                }
                else -> playlist.channelCount
            }
        }
    }

    suspend fun fetchSeriesDetail(channel: ChannelEntity): Result<Pair<VodDetailInfo, List<SeriesEpisode>>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val playlist = dao.getPlaylistById(channel.playlistId)
                    ?: error("No se encontró el perfil de la serie.")
                require(playlist.sourceType == "XTREAM") {
                    "La vista de temporadas y episodios requiere una lista Xtream Codes."
                }
                xtreamClient.fetchSeriesEpisodes(
                    serverRaw = playlist.xtreamServer,
                    user = playlist.xtreamUser,
                    pass = playlist.xtreamPass,
                    seriesChannel = channel,
                )
            }
        }

    suspend fun fetchVodDetail(channel: ChannelEntity, tmdbKey: String): Result<VodDetailInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val playlist = dao.getPlaylistById(channel.playlistId)
                xtreamClient.fetchVodDetails(
                    serverRaw = playlist?.xtreamServer?.takeIf { playlist.sourceType == "XTREAM" },
                    user = playlist?.xtreamUser,
                    pass = playlist?.xtreamPass,
                    channel = channel,
                    tmdbKey = tmdbKey,
                )
            }
        }

    suspend fun syncEpg(playlistId: Long, epgUrl: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching { syncEpgInternal(playlistId, epgUrl) }
    }

    suspend fun importPortableEntries(entries: List<ShareCodeEntry>): Result<Pair<Int, Int>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val existing = dao.observePlaylists().first().toMutableList()
                var importedCount = 0
                var skippedCount = 0
                var lastError: Throwable? = null

                entries.forEach { entry ->
                    val alreadyExists = existing.any { CloudSyncRepository.entryMatchesLocal(entry, it) }
                    if (alreadyExists) {
                        skippedCount++
                    } else {
                        val res = when (entry.sourceType) {
                            "XTREAM" -> importXtreamPlaylist(
                                name = entry.name,
                                server = entry.xtreamServer,
                                user = entry.xtreamUser,
                                pass = entry.xtreamPass,
                                epgUrl = entry.epgUrl,
                            )
                            "URL" -> importPlaylistFromUrl(
                                name = entry.name,
                                m3uUrl = entry.sourceUri,
                                epgUrl = entry.epgUrl,
                            )
                            else -> Result.failure(IllegalArgumentException("Tipo no soportado: ${entry.sourceType}"))
                        }
                        res.onSuccess { created ->
                            importedCount++
                            existing.add(created)
                        }.onFailure { err ->
                            lastError = err
                        }
                    }
                }

                if (importedCount == 0 && skippedCount == 0 && lastError != null) {
                    throw lastError
                }
                importedCount to skippedCount
            }
        }

    private suspend fun syncEpgInternal(playlistId: Long, epgUrl: String): Int {
        val bytes = downloadBytes(epgUrl)
        val isGzip = bytes.size >= 2 && bytes[0] == 0x1F.toByte() && bytes[1] == 0x8B.toByte()
        val stream = if (isGzip) GZIPInputStream(ByteArrayInputStream(bytes)) else ByteArrayInputStream(bytes)
        val programs = stream.use { XmltvEpgParser.parse(it, playlistId) }
        if (programs.isNotEmpty()) {
            dao.replaceEpgForPlaylist(playlistId, programs)
        }
        return programs.size
    }

    private suspend fun addPlaylistToActive(playlistId: Long) {
        val current = preferencesManager.preferences.first().activePlaylistIds
        preferencesManager.setActivePlaylistIds(current + playlistId)
    }

    suspend fun setActivePlaylistIds(ids: Set<Long>) {
        preferencesManager.setActivePlaylistIds(ids)
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deletePlaylist(playlistId)
        val current = preferencesManager.preferences.first().activePlaylistIds - playlistId
        val remaining = dao.observePlaylists().first()
        val next = current.ifEmpty {
            remaining.firstOrNull()?.let { setOf(it.id) } ?: emptySet()
        }
        preferencesManager.setActivePlaylistIds(next)
    }

    suspend fun toggleFavorite(channel: ChannelEntity) {
        dao.setFavorite(channel.id, !channel.isFavorite)
    }

    suspend fun saveWatchProgress(
        channel: ChannelEntity,
        positionMs: Long,
        durationMs: Long,
    ) {
        if (channel.kind == ContentKind.LIVE && positionMs <= 0L) return
        dao.upsertWatchProgress(
            WatchProgressEntity(
                channelId = channel.id,
                playlistId = channel.playlistId,
                streamUrl = channel.streamUrl,
                title = channel.name,
                logoUrl = channel.logoUrl,
                groupTitle = channel.groupTitle,
                kind = channel.kind,
                positionMs = positionMs,
                durationMs = durationMs,
            )
        )
    }

    suspend fun clearWatchProgress() {
        dao.clearWatchProgress()
    }

    suspend fun loadExternalSubtitleFromUri(uri: Uri): Result<ExternalSubtitleConfig> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("No se pudo leer el archivo de subtítulos.")
                val name = resolveDisplayName(uri) ?: "Subtítulo español"
                buildExternalSubtitleConfig(name, uri.toString(), bytes)
            }
        }

    suspend fun loadExternalSubtitleFromUrl(url: String): Result<ExternalSubtitleConfig> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = downloadBytes(url.trim())
                val name = url.substringAfterLast('/').substringBefore('?').ifBlank { "Subtítulo español" }
                buildExternalSubtitleConfig(name, url.trim(), bytes)
            }
        }

    suspend fun searchOpenSubtitles(query: String, apiKey: String): Result<List<OpenSubtitleCandidate>> =
        withContext(Dispatchers.IO) {
            runCatching { xtreamClient.searchOpenSubtitlesSpanish(query, apiKey) }
        }

    suspend fun downloadOpenSubtitle(
        candidate: OpenSubtitleCandidate,
        apiKey: String,
    ): Result<ExternalSubtitleConfig> = withContext(Dispatchers.IO) {
        runCatching {
            val (fileName, bytes) = xtreamClient.downloadOpenSubtitleBytes(candidate.fileId, apiKey)
            buildExternalSubtitleConfig(fileName, "opensubtitles://${candidate.fileId}", bytes)
        }
    }

    suspend fun exportBackupToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val prefs = preferencesManager.preferences.first()
            val progress = dao.observeWatchProgress().first()
            val playlists = dao.observePlaylists().first()
            val allChannels = if (playlists.isNotEmpty()) {
                dao.observeChannelsForPlaylists(playlists.map { it.id }).first()
            } else {
                emptyList()
            }
            val favUrls = allChannels.filter { it.isFavorite }.map { it.streamUrl }

            val root = JSONObject().apply {
                put("app", "GorillaTV")
                put("version", 1)
                put("exportedAt", System.currentTimeMillis())
                put("favorites", JSONArray(favUrls))
                put("accentPalette", prefs.accentPalette.name)
                put("subtitlesEnabled", prefs.subtitlesEnabledByDefault)
                put("subtitleFontScale", prefs.subtitleFontScale.toDouble())
                put("subtitleBgOpacity", prefs.subtitleBackgroundOpacity.toDouble())
                put("aspectMode", prefs.defaultAspectMode.name)
                put("blockedCategories", JSONArray(prefs.blockedCategories.toList()))
                put(
                    "history",
                    JSONArray().apply {
                        progress.forEach { p ->
                            put(
                                JSONObject().apply {
                                    put("title", p.title)
                                    put("streamUrl", p.streamUrl)
                                    put("positionMs", p.positionMs)
                                    put("durationMs", p.durationMs)
                                }
                            )
                        }
                    }
                )
            }
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
            } ?: error("No se pudo escribir el archivo de respaldo.")
        }
    }

    suspend fun importBackupFromUri(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("No se pudo abrir el archivo de respaldo.")
            val root = JSONObject(String(raw, Charsets.UTF_8))
            require(root.optString("app") == "GorillaTV") { "Archivo de respaldo no válido para GorillaTV." }
            val favArr = root.optJSONArray("favorites")
            val favSet = mutableSetOf<String>()
            if (favArr != null) {
                for (i in 0 until favArr.length()) favSet.add(favArr.optString(i))
            }
            val playlists = dao.observePlaylists().first()
            var restoredFavs = 0
            if (playlists.isNotEmpty() && favSet.isNotEmpty()) {
                val allChannels = dao.observeChannelsForPlaylists(playlists.map { it.id }).first()
                allChannels.filter { favSet.contains(it.streamUrl) && !it.isFavorite }.forEach {
                    dao.setFavorite(it.id, true)
                    restoredFavs++
                }
            }
            restoredFavs
        }
    }

    private fun buildExternalSubtitleConfig(
        title: String,
        source: String,
        bytes: ByteArray,
    ): ExternalSubtitleConfig {
        val decoded = SubtitleProcessor.decodeBytesSmart(bytes)
        val cues = SubtitleProcessor.parseCues(decoded)
        require(cues.isNotEmpty()) {
            "No se detectaron líneas de subtítulos válidas (.srt o .vtt)."
        }
        val vttContent = SubtitleProcessor.toWebVtt(cues)
        val dir = File(context.cacheDir, "subtitles").apply { mkdirs() }
        val vttFile = File(dir, "active_es_sub_${System.currentTimeMillis()}.vtt")
        vttFile.writeText(vttContent, Charsets.UTF_8)
        val castUrl = subtitleHttpServer.startWithVtt(vttContent)
        return ExternalSubtitleConfig(
            title = title,
            sourceUriOrUrl = source,
            cachedVttPath = vttFile.absolutePath,
            castHttpUrl = castUrl,
            cues = cues,
            delayMs = 0L,
            enabled = true,
        )
    }

    fun stopSubtitleServer() {
        subtitleHttpServer.stop()
    }

    private fun downloadBytes(url: String): ByteArray {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", PreferencesManager.readSyncUserAgent(context))
            .build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("Error HTTP ${response.code} al descargar el recurso.")
            }
            return response.body?.bytes() ?: error("Respuesta vacía del servidor.")
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
            }
        }.getOrNull()
    }
}
