package com.example.util

import com.example.data.local.ChannelEntity
import com.example.model.ContentKind
import com.example.model.OpenSubtitleCandidate
import com.example.model.SeriesEpisode
import com.example.model.VodDetailInfo
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

class XtreamApiClient(private val client: OkHttpClient) {

    fun normalizeServer(raw: String): String {
        var s = raw.trim().trimEnd('/')
        if (!s.startsWith("http://", true) && !s.startsWith("https://", true)) {
            s = "http://$s"
        }
        return s
    }

    fun testAndFetchAll(
        playlistId: Long,
        playlistName: String,
        serverRaw: String,
        user: String,
        pass: String,
        includeLive: Boolean = true,
        includeVod: Boolean = true,
        includeSeries: Boolean = true,
    ): List<ChannelEntity> {
        val base = normalizeServer(serverRaw)
        val uEnc = URLEncoder.encode(user.trim(), "UTF-8")
        val pEnc = URLEncoder.encode(pass, "UTF-8")
        val apiBase = "$base/player_api.php?username=$uEnc&password=$pEnc"

        // Validate credentials on server_info / user_info
        val authText = getString(apiBase)
        val authObj = runCatching { JSONObject(authText) }.getOrNull()
        val userInfo = authObj?.optJSONObject("user_info")
        if (userInfo != null && userInfo.optInt("auth", 1) == 0) {
            error("Usuario o contraseña de Xtream Codes incorrectos.")
        }

        val out = ArrayList<ChannelEntity>(512)

        if (includeLive) {
            val cats = fetchCategories("$apiBase&action=get_live_categories")
            val streams = fetchJsonArray("$apiBase&action=get_live_streams")
            for (i in 0 until streams.length()) {
                val obj = streams.optJSONObject(i) ?: continue
                val streamId = obj.optString("stream_id").ifBlank { obj.optInt("stream_id").toString() }
                if (streamId.isBlank() || streamId == "0") continue
                val catId = obj.optString("category_id")
                val group = cats[catId]?.let { "$it ($playlistName)" } ?: "En vivo ($playlistName)"
                out.add(
                    ChannelEntity(
                        playlistId = playlistId,
                        name = obj.optString("name", "Canal $streamId"),
                        streamUrl = "$base/live/$uEnc/$pEnc/$streamId.m3u8",
                        altStreamUrl = "$base/live/$uEnc/$pEnc/$streamId.ts",
                        logoUrl = obj.optString("stream_icon"),
                        groupTitle = group,
                        tvgId = obj.optString("epg_channel_id"),
                        xtreamId = streamId,
                        kind = ContentKind.LIVE,
                    )
                )
            }
        }

        if (includeVod) {
            val cats = fetchCategories("$apiBase&action=get_vod_categories")
            val streams = fetchJsonArray("$apiBase&action=get_vod_streams")
            for (i in 0 until streams.length()) {
                val obj = streams.optJSONObject(i) ?: continue
                val streamId = obj.optString("stream_id").ifBlank { obj.optInt("stream_id").toString() }
                if (streamId.isBlank() || streamId == "0") continue
                val ext = obj.optString("container_extension", "mp4").ifBlank { "mp4" }
                val catId = obj.optString("category_id")
                val group = cats[catId]?.let { "$it ($playlistName)" } ?: "Películas ($playlistName)"
                out.add(
                    ChannelEntity(
                        playlistId = playlistId,
                        name = obj.optString("name", "Película $streamId"),
                        streamUrl = "$base/movie/$uEnc/$pEnc/$streamId.$ext",
                        logoUrl = obj.optString("stream_icon").ifBlank { obj.optString("cover") },
                        groupTitle = group,
                        xtreamId = streamId,
                        containerExt = ext,
                        plot = obj.optString("plot"),
                        cast = obj.optString("cast"),
                        director = obj.optString("director"),
                        kind = ContentKind.MOVIE,
                    )
                )
            }
        }

        if (includeSeries) {
            val cats = fetchCategories("$apiBase&action=get_series_categories")
            val seriesArr = fetchJsonArray("$apiBase&action=get_series")
            for (i in 0 until seriesArr.length()) {
                val obj = seriesArr.optJSONObject(i) ?: continue
                val seriesId = obj.optString("series_id").ifBlank { obj.optInt("series_id").toString() }
                if (seriesId.isBlank() || seriesId == "0") continue
                val catId = obj.optString("category_id")
                val group = cats[catId]?.let { "$it ($playlistName)" } ?: "Series ($playlistName)"
                out.add(
                    ChannelEntity(
                        playlistId = playlistId,
                        name = obj.optString("name", "Serie $seriesId"),
                        streamUrl = "xtream://series/$seriesId",
                        logoUrl = obj.optString("cover"),
                        groupTitle = group,
                        xtreamId = seriesId,
                        plot = obj.optString("plot"),
                        cast = obj.optString("cast"),
                        director = obj.optString("director"),
                        kind = ContentKind.SERIES,
                    )
                )
            }
        }

        return out
    }

    fun fetchSeriesEpisodes(
        serverRaw: String,
        user: String,
        pass: String,
        seriesChannel: ChannelEntity,
    ): Pair<VodDetailInfo, List<SeriesEpisode>> {
        val base = normalizeServer(serverRaw)
        val uEnc = URLEncoder.encode(user.trim(), "UTF-8")
        val pEnc = URLEncoder.encode(pass, "UTF-8")
        val seriesId = seriesChannel.xtreamId.ifBlank { error("Serie sin identificador Xtream.") }
        val api = "$base/player_api.php?username=$uEnc&password=$pEnc&action=get_series_info&series_id=$seriesId"

        val root = JSONObject(getString(api))
        val infoObj = root.optJSONObject("info") ?: JSONObject()
        val backdrops = infoObj.optJSONArray("backdrop_path")
        val backdrop = backdrops?.optString(0).orEmpty().ifBlank { seriesChannel.logoUrl }

        val detail = VodDetailInfo(
            title = infoObj.optString("name").ifBlank { seriesChannel.name },
            plot = infoObj.optString("plot").ifBlank { seriesChannel.plot },
            genre = infoObj.optString("genre"),
            rating = infoObj.optString("rating"),
            releaseYear = infoObj.optString("releaseDate").take(4),
            duration = "",
            cast = infoObj.optString("cast").ifBlank { seriesChannel.cast },
            director = infoObj.optString("director").ifBlank { seriesChannel.director },
            posterUrl = infoObj.optString("cover").ifBlank { seriesChannel.logoUrl },
            backdropUrl = backdrop,
        )

        val episodesObj = root.opt("episodes")
        val result = mutableListOf<SeriesEpisode>()

        fun appendSeasonArray(seasonNum: Int, arr: JSONArray?) {
            if (arr == null) return
            for (i in 0 until arr.length()) {
                val ep = arr.optJSONObject(i) ?: continue
                val epId = ep.optString("id")
                if (epId.isBlank()) continue
                val ext = ep.optString("container_extension", "mp4").ifBlank { "mp4" }
                val epNum = ep.optInt("episode_num", i + 1)
                val epInfo = ep.optJSONObject("info")
                result.add(
                    SeriesEpisode(
                        id = epId,
                        seriesId = seriesChannel.id,
                        season = seasonNum,
                        episodeNumber = epNum,
                        title = ep.optString("title").ifBlank { "Episodio $epNum" },
                        streamUrl = "$base/series/$uEnc/$pEnc/$epId.$ext",
                        thumbnailUrl = epInfo?.optString("movie_image").orEmpty().ifBlank { seriesChannel.logoUrl },
                        plot = epInfo?.optString("plot").orEmpty(),
                        duration = epInfo?.optString("duration").orEmpty(),
                        containerExt = ext,
                    )
                )
            }
        }

        when (episodesObj) {
            is JSONObject -> {
                val keys = episodesObj.keys().asSequence().toList().sortedBy { it.toIntOrNull() ?: 999 }
                for (key in keys) {
                    appendSeasonArray(key.toIntOrNull() ?: 1, episodesObj.optJSONArray(key))
                }
            }
            is JSONArray -> {
                for (i in 0 until episodesObj.length()) {
                    appendSeasonArray(i + 1, episodesObj.optJSONArray(i))
                }
            }
        }

        return detail to result.sortedWith(compareBy<SeriesEpisode> { it.season }.thenBy { it.episodeNumber })
    }

    fun fetchVodDetails(
        serverRaw: String?,
        user: String?,
        pass: String?,
        channel: ChannelEntity,
        tmdbKey: String,
    ): VodDetailInfo {
        var detail = VodDetailInfo(
            title = channel.name,
            plot = channel.plot,
            genre = channel.groupTitle,
            rating = "",
            releaseYear = "",
            duration = "",
            cast = channel.cast,
            director = channel.director,
            posterUrl = channel.logoUrl,
            backdropUrl = channel.logoUrl,
        )

        if (!serverRaw.isNullOrBlank() && !user.isNullOrBlank() && !pass.isNullOrBlank() && channel.xtreamId.isNotBlank()) {
            runCatching {
                val base = normalizeServer(serverRaw)
                val uEnc = URLEncoder.encode(user.trim(), "UTF-8")
                val pEnc = URLEncoder.encode(pass, "UTF-8")
                val api = "$base/player_api.php?username=$uEnc&password=$pEnc&action=get_vod_info&vod_id=${channel.xtreamId}"
                val info = JSONObject(getString(api)).optJSONObject("info")
                if (info != null) {
                    val backdrops = info.optJSONArray("backdrop_path")
                    detail = detail.copy(
                        title = info.optString("name").ifBlank { detail.title },
                        plot = info.optString("plot").ifBlank { info.optString("description").ifBlank { detail.plot } },
                        genre = info.optString("genre").ifBlank { detail.genre },
                        rating = info.optString("rating").ifBlank { detail.rating },
                        releaseYear = info.optString("releasedate").take(4).ifBlank { detail.releaseYear },
                        duration = info.optString("duration").ifBlank { detail.duration },
                        cast = info.optString("cast").ifBlank { detail.cast },
                        director = info.optString("director").ifBlank { detail.director },
                        posterUrl = info.optString("movie_image").ifBlank { detail.posterUrl },
                        backdropUrl = backdrops?.optString(0).orEmpty().ifBlank { detail.backdropUrl },
                    )
                }
            }
        }

        // Optional user-configured TMDB lookup (no hardcoded token)
        if (tmdbKey.isNotBlank()) {
            runCatching {
                val cleanTitle = channel.name
                    .replace(Regex("""\[.*?\]|\(.*?\)|\b(19|20)\d{2}\b"""), "")
                    .trim()
                    .substringBefore(" - ")
                    .trim()
                val encoded = URLEncoder.encode(cleanTitle, "UTF-8")
                val isBearer = tmdbKey.startsWith("eyJ", ignoreCase = true)
                val url = if (isBearer) {
                    "https://api.themoviedb.org/3/search/movie?language=es-MX&query=$encoded"
                } else {
                    "https://api.themoviedb.org/3/search/movie?api_key=${URLEncoder.encode(tmdbKey, "UTF-8")}&language=es-MX&query=$encoded"
                }
                val reqBuilder = Request.Builder().url(url).header("Accept", "application/json")
                if (isBearer) reqBuilder.header("Authorization", "Bearer $tmdbKey")
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val results = JSONObject(resp.body?.string().orEmpty()).optJSONArray("results")
                        val first = results?.optJSONObject(0)
                        if (first != null) {
                            val posterPath = first.optString("poster_path")
                            val backdropPath = first.optString("backdrop_path")
                            val vote = first.optDouble("vote_average", 0.0)
                            detail = detail.copy(
                                title = first.optString("title").ifBlank { detail.title },
                                plot = first.optString("overview").ifBlank { detail.plot },
                                rating = if (vote > 0) String.format("%.1f", vote) else detail.rating,
                                releaseYear = first.optString("release_date").take(4).ifBlank { detail.releaseYear },
                                posterUrl = if (posterPath.isNotBlank()) "https://image.tmdb.org/t/p/w500$posterPath" else detail.posterUrl,
                                backdropUrl = if (backdropPath.isNotBlank()) "https://image.tmdb.org/t/p/w1280$backdropPath" else detail.backdropUrl,
                            )
                        }
                    }
                }
            }
        }
        return detail
    }

    fun searchOpenSubtitlesSpanish(
        titleQuery: String,
        apiKey: String,
    ): List<OpenSubtitleCandidate> {
        require(apiKey.isNotBlank()) { "Configura tu API key de OpenSubtitles en Ajustes." }
        val clean = titleQuery
            .replace(Regex("""\[.*?\]|\(.*?\)|\b(19|20)\d{2}\b"""), "")
            .replace(Regex("""\b(FHD|UHD|4K|1080p?|720p?|480p?|x264|x265|HEVC)\b""", RegexOption.IGNORE_CASE), "")
            .trim()
        val url = "https://api.opensubtitles.com/api/v1/subtitles?query=${URLEncoder.encode(clean, "UTF-8")}&languages=es"
        val req = Request.Builder()
            .url(url)
            .header("Api-Key", apiKey.trim())
            .header("Accept", "application/json")
            .header("User-Agent", "GorillaTV/1.0")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("OpenSubtitles respondió HTTP ${resp.code}")
            val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("data") ?: return emptyList()
            val list = mutableListOf<OpenSubtitleCandidate>()
            for (i in 0 until arr.length()) {
                val attrs = arr.optJSONObject(i)?.optJSONObject("attributes") ?: continue
                val fileId = attrs.optJSONArray("files")?.optJSONObject(0)?.optLong("file_id") ?: 0L
                if (fileId <= 0L) continue
                val release = attrs.optString("release")
                    .ifBlank { attrs.optJSONObject("feature_details")?.optString("title").orEmpty() }
                    .ifBlank { clean }
                list.add(
                    OpenSubtitleCandidate(
                        fileId = fileId,
                        title = release,
                        language = attrs.optString("language", "es"),
                        downloads = attrs.optInt("download_count", 0),
                        hearingImpaired = attrs.optBoolean("hearing_impaired", false),
                    )
                )
            }
            return list.sortedByDescending { it.downloads }.take(8)
        }
    }

    fun downloadOpenSubtitleBytes(fileId: Long, apiKey: String): Pair<String, ByteArray> {
        require(apiKey.isNotBlank()) { "Falta la API key de OpenSubtitles." }
        val payload = JSONObject().put("file_id", fileId).put("sub_format", "srt").toString()
        val req = Request.Builder()
            .url("https://api.opensubtitles.com/api/v1/download")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .header("Api-Key", apiKey.trim())
            .header("Accept", "application/json")
            .header("User-Agent", "GorillaTV/1.0")
            .build()
        val (link, fileName) = client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("No se pudo obtener enlace de descarga (HTTP ${resp.code}).")
            val obj = JSONObject(resp.body?.string().orEmpty())
            obj.optString("link") to obj.optString("file_name", "subtitulo_es.srt")
        }
        require(link.isNotBlank()) { "OpenSubtitles no devolvió enlace." }
        val bytes = client.newCall(Request.Builder().url(link).build()).execute().use { r ->
            if (!r.isSuccessful) error("Error descargando subtítulo HTTP ${r.code}")
            r.body?.bytes() ?: error("Archivo vacío")
        }
        return fileName to bytes
    }

    private fun fetchCategories(url: String): Map<String, String> {
        val arr = fetchJsonArray(url)
        val map = HashMap<String, String>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("category_id")
            val name = obj.optString("category_name")
            if (id.isNotBlank() && name.isNotBlank()) map[id] = name
        }
        return map
    }

    private fun fetchJsonArray(url: String): JSONArray {
        val text = getString(url).trim()
        if (text.startsWith("[")) return JSONArray(text)
        if (text.startsWith("{")) {
            val obj = JSONObject(text)
            val arr = JSONArray()
            obj.keys().forEach { k ->
                obj.optJSONObject(k)?.let { arr.put(it) }
            }
            return arr
        }
        return JSONArray()
    }

    private fun getString(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "GorillaTV/1.0 (Android; IPTV)")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Error HTTP ${resp.code} del servidor Xtream.")
            return resp.body?.string().orEmpty()
        }
    }
}
