package com.example.util

import com.example.data.local.ChannelEntity
import com.example.model.ContentKind
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.Locale

data class M3uParseResult(
    val channels: List<ChannelEntity>,
    val detectedEpgUrl: String,
)

object M3uParser {
    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")
    private val seriesRegex = Regex("""\b(S\d{1,2}E\d{1,2}|\d{1,2}x\d{1,2}|temporada\s*\d+|cap[íi]tulo\s*\d+|episodio\s*\d+)\b""", RegexOption.IGNORE_CASE)

    fun parse(inputStream: InputStream, playlistId: Long = 0L): M3uParseResult {
        val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8))
        val channels = ArrayList<ChannelEntity>(256)
        var detectedEpgUrl = ""

        var currentName = ""
        var currentLogo = ""
        var currentGroup = "General"
        var currentTvgId = ""
        var currentTvgName = ""
        var currentUserAgent = ""
        var currentReferrer = ""
        var hasPendingExtInf = false

        reader.useLines { lines ->
            lines.forEach { rawLine ->
                val line = rawLine.trim().removePrefix("\uFEFF")
                if (line.isEmpty()) return@forEach

                when {
                    line.startsWith("#EXTM3U", ignoreCase = true) -> {
                        val attrs = parseAttributes(line)
                        val epgCandidate = attrs["url-tvg"]
                            ?: attrs["x-tvg-url"]
                            ?: attrs["tvg-url"]
                            ?: ""
                        if (epgCandidate.isNotBlank()) {
                            detectedEpgUrl = epgCandidate.split(",").firstOrNull()?.trim().orEmpty()
                        }
                    }

                    line.startsWith("#EXTINF:", ignoreCase = true) -> {
                        val commaIndex = findMetadataSeparator(line)
                        val headerPart = if (commaIndex >= 0) line.substring(0, commaIndex) else line
                        val titlePart = if (commaIndex >= 0) line.substring(commaIndex + 1).trim() else ""

                        val attrs = parseAttributes(headerPart)
                        currentTvgId = attrs["tvg-id"].orEmpty().trim()
                        currentTvgName = attrs["tvg-name"].orEmpty().trim()
                        currentLogo = (attrs["tvg-logo"] ?: attrs["logo"]).orEmpty().trim()
                        currentGroup = (attrs["group-title"] ?: attrs["group"]).orEmpty().trim().ifEmpty { "General" }
                        currentName = titlePart.ifEmpty { currentTvgName.ifEmpty { "Canal sin nombre" } }
                        hasPendingExtInf = true
                    }

                    line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                        val grp = line.substringAfter(":", "").trim()
                        if (grp.isNotEmpty()) currentGroup = grp
                    }

                    line.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                        val opt = line.substringAfter(":", "").trim()
                        when {
                            opt.startsWith("http-user-agent=", ignoreCase = true) ->
                                currentUserAgent = opt.substringAfter("=")
                            opt.startsWith("http-referrer=", ignoreCase = true) ||
                                opt.startsWith("http-referer=", ignoreCase = true) ->
                                currentReferrer = opt.substringAfter("=")
                        }
                    }

                    line.startsWith("#") -> {
                        // Ignore other comments/directives
                    }

                    else -> {
                        if (isSupportedStreamUri(line)) {
                            val resolvedName = if (hasPendingExtInf) {
                                currentName
                            } else {
                                line.substringAfterLast('/').substringBefore('?').ifEmpty { "Stream" }
                            }
                            val kind = classifyContent(resolvedName, currentGroup, line)
                            channels.add(
                                ChannelEntity(
                                    playlistId = playlistId,
                                    name = resolvedName,
                                    streamUrl = line,
                                    logoUrl = currentLogo,
                                    groupTitle = currentGroup,
                                    tvgId = currentTvgId,
                                    tvgName = currentTvgName,
                                    kind = kind,
                                    userAgent = currentUserAgent,
                                    referrer = currentReferrer,
                                )
                            )
                        }
                        currentName = ""
                        currentLogo = ""
                        currentGroup = "General"
                        currentTvgId = ""
                        currentTvgName = ""
                        currentUserAgent = ""
                        currentReferrer = ""
                        hasPendingExtInf = false
                    }
                }
            }
        }

        return M3uParseResult(
            channels = channels,
            detectedEpgUrl = detectedEpgUrl,
        )
    }

    private fun parseAttributes(line: String): Map<String, String> {
        val map = HashMap<String, String>()
        attrRegex.findAll(line).forEach { match ->
            map[match.groupValues[1].lowercase(Locale.ROOT)] = match.groupValues[2]
        }
        return map
    }

    private fun findMetadataSeparator(line: String): Int {
        var inQuotes = false
        for (i in line.indices) {
            val c = line[i]
            if (c == '"') {
                inQuotes = !inQuotes
            } else if (c == ',' && !inQuotes) {
                return i
            }
        }
        return -1
    }

    private fun isSupportedStreamUri(url: String): Boolean {
        val lower = url.lowercase(Locale.ROOT)
        return lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("rtsp://") ||
            lower.startsWith("rtmp://") ||
            lower.startsWith("udp://") ||
            lower.startsWith("content://")
    }

    fun classifyContent(name: String, group: String, url: String): ContentKind {
        val combined = "$group $name".lowercase(Locale.ROOT)
        val cleanUrl = url.substringBefore('?').lowercase(Locale.ROOT)

        val isSeries = seriesRegex.containsMatchIn(name) ||
            combined.contains("series") ||
            combined.contains("novelas") ||
            combined.contains("telenovelas") ||
            combined.contains("temporada") ||
            combined.contains("episodios") ||
            combined.contains("anime")

        if (isSeries) return ContentKind.SERIES

        val looksLikeVodExt = cleanUrl.endsWith(".mp4") ||
            cleanUrl.endsWith(".mkv") ||
            cleanUrl.endsWith(".avi") ||
            cleanUrl.endsWith(".mov") ||
            cleanUrl.endsWith(".webm")

        val isMovieKeyword = combined.contains("película") ||
            combined.contains("peliculas") ||
            combined.contains("películas") ||
            combined.contains("cine") ||
            combined.contains("movie") ||
            combined.contains("vod") ||
            combined.contains("estrenos") ||
            combined.contains("film")

        if (looksLikeVodExt || isMovieKeyword || cleanUrl.contains("/movie/")) {
            return ContentKind.MOVIE
        }
        if (cleanUrl.contains("/series/")) {
            return ContentKind.SERIES
        }
        return ContentKind.LIVE
    }
}
