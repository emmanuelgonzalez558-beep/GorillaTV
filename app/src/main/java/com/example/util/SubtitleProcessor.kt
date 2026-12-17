package com.example.util

import com.example.model.SubtitleCue
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.util.Locale

object SubtitleProcessor {
    private val ssaTagRegex = Regex("""\{\\[^}]*}""")
    private val htmlTagRegex = Regex("""<[^>]+>""")
    private val timeArrowRegex = Regex("""(\d{1,2}:)?\d{2}:\d{2}[.,]\d{1,3}\s*-->\s*(\d{1,2}:)?\d{2}:\d{2}[.,]\d{1,3}""")

    /**
     * Decodes subtitle bytes cleanly, preserving Spanish tildes and ñ whether encoded in
     * UTF-8 (with or without BOM), UTF-16, or Windows-1252 / ISO-8859-1.
     */
    fun decodeBytesSmart(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }

        val strictUtf8 = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)

        return try {
            strictUtf8.decode(ByteBuffer.wrap(bytes)).toString()
        } catch (_: Exception) {
            val win1252 = runCatching { Charset.forName("windows-1252") }
                .getOrDefault(Charsets.ISO_8859_1)
            String(bytes, win1252)
        }
    }

    fun parseCues(rawContent: String): List<SubtitleCue> {
        val normalized = rawContent
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .removePrefix("\uFEFF")

        val blocks = normalized.split(Regex("""\n{2,}"""))
        val cues = ArrayList<SubtitleCue>(blocks.size)

        for (block in blocks) {
            val lines = block.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
            if (lines.isEmpty()) continue
            val first = lines.first().trim()
            if (first.startsWith("WEBVTT", ignoreCase = true) ||
                first.startsWith("NOTE", ignoreCase = true) ||
                first.startsWith("STYLE", ignoreCase = true)
            ) {
                continue
            }

            val timeLineIndex = lines.indexOfFirst { timeArrowRegex.containsMatchIn(it) }
            if (timeLineIndex < 0) continue

            val timeLine = lines[timeLineIndex]
            val parts = timeLine.split("-->")
            if (parts.size < 2) continue

            val startMs = parseTimestampMs(parts[0].trim())
            val endToken = parts[1].trim().split(Regex("""\s+""")).firstOrNull().orEmpty()
            val endMs = parseTimestampMs(endToken)
            if (startMs < 0L || endMs <= startMs) continue

            val textLines = lines.drop(timeLineIndex + 1)
                .map { cleanCueLine(it) }
                .filter { it.isNotBlank() }
            if (textLines.isEmpty()) continue

            cues.add(
                SubtitleCue(
                    startMs = startMs,
                    endMs = endMs,
                    text = textLines.joinToString("\n"),
                )
            )
        }

        return cues.sortedBy { it.startMs }
    }

    fun toWebVtt(cues: List<SubtitleCue>): String {
        val sb = StringBuilder(cues.size * 64 + 16)
        sb.append("WEBVTT\n\n")
        cues.forEachIndexed { index, cue ->
            sb.append(index + 1).append('\n')
            sb.append(formatVttTime(cue.startMs))
                .append(" --> ")
                .append(formatVttTime(cue.endMs))
                .append('\n')
            sb.append(cue.text).append("\n\n")
        }
        return sb.toString()
    }

    fun findActiveCueText(
        cues: List<SubtitleCue>,
        positionMs: Long,
        delayMs: Long = 0L,
    ): String {
        if (cues.isEmpty()) return ""
        val targetMs = positionMs - delayMs
        if (targetMs < 0L) return ""

        // Binary search to locate nearby cues efficiently
        var low = 0
        var high = cues.lastIndex
        while (low <= high) {
            val mid = (low + high) ushr 1
            val cue = cues[mid]
            when {
                targetMs < cue.startMs -> high = mid - 1
                targetMs > cue.endMs -> low = mid + 1
                else -> {
                    // Collect any overlapping cues around mid
                    val matches = mutableListOf<String>()
                    var i = mid
                    while (i >= 0 && cues[i].endMs >= targetMs) {
                        if (cues[i].startMs <= targetMs) matches.add(0, cues[i].text)
                        i--
                    }
                    var j = mid + 1
                    while (j < cues.size && cues[j].startMs <= targetMs) {
                        if (cues[j].endMs >= targetMs) matches.add(cues[j].text)
                        j++
                    }
                    return matches.joinToString("\n")
                }
            }
        }
        return ""
    }

    fun parseTimestampMs(raw: String): Long {
        val clean = raw.trim().replace(',', '.')
        val parts = clean.split(':')
        return try {
            when (parts.size) {
                3 -> {
                    val h = parts[0].toLong()
                    val m = parts[1].toLong()
                    val secParts = parts[2].split('.')
                    val s = secParts[0].toLong()
                    val ms = secParts.getOrElse(1) { "0" }.padEnd(3, '0').take(3).toLong()
                    ((h * 3600) + (m * 60) + s) * 1000L + ms
                }
                2 -> {
                    val m = parts[0].toLong()
                    val secParts = parts[1].split('.')
                    val s = secParts[0].toLong()
                    val ms = secParts.getOrElse(1) { "0" }.padEnd(3, '0').take(3).toLong()
                    ((m * 60) + s) * 1000L + ms
                }
                else -> -1L
            }
        } catch (_: Exception) {
            -1L
        }
    }

    private fun cleanCueLine(line: String): String =
        line.replace(ssaTagRegex, "")
            .replace(htmlTagRegex, "")
            .trim()

    private fun formatVttTime(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val hours = safe / 3_600_000L
        val minutes = (safe % 3_600_000L) / 60_000L
        val seconds = (safe % 60_000L) / 1_000L
        val millis = safe % 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d.%03d", hours, minutes, seconds, millis)
    }
}
