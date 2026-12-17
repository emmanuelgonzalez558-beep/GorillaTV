package com.example.util

import android.util.Xml
import com.example.data.local.EpgProgramEntity
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

object XmltvEpgParser {
    private val formatsWithTz = listOf(
        SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US),
        SimpleDateFormat("yyyyMMddHHmmssZ", Locale.US),
    )
    private val formatNoTz = SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    fun parse(inputStream: InputStream, playlistId: Long): List<EpgProgramEntity> {
        val programs = ArrayList<EpgProgramEntity>(512)
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            setInput(inputStream, null)
        }

        var channelId = ""
        var startMs = 0L
        var endMs = 0L
        var title = ""
        var description = ""
        var insideProgramme = false
        var currentTag = ""

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name.lowercase(Locale.ROOT)
                    if (currentTag == "programme") {
                        insideProgramme = true
                        channelId = parser.getAttributeValue(null, "channel").orEmpty().trim()
                        startMs = parseXmltvTime(parser.getAttributeValue(null, "start"))
                        endMs = parseXmltvTime(parser.getAttributeValue(null, "stop"))
                        title = ""
                        description = ""
                    }
                }

                XmlPullParser.TEXT -> {
                    if (insideProgramme) {
                        val text = parser.text.orEmpty().trim()
                        if (text.isNotEmpty()) {
                            when (currentTag) {
                                "title" -> if (title.isEmpty()) title = text
                                "desc" -> if (description.isEmpty()) description = text
                            }
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    val endTag = parser.name.lowercase(Locale.ROOT)
                    if (endTag == "programme" && insideProgramme) {
                        if (channelId.isNotEmpty() && title.isNotEmpty() && endMs > startMs) {
                            programs.add(
                                EpgProgramEntity(
                                    playlistId = playlistId,
                                    tvgId = channelId,
                                    title = title,
                                    description = description,
                                    startMs = startMs,
                                    endMs = endMs,
                                )
                            )
                        }
                        insideProgramme = false
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }
        return programs
    }

    fun parseXmltvTime(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val trimmed = raw.trim()
        for (fmt in formatsWithTz) {
            runCatching {
                synchronized(fmt) {
                    return fmt.parse(trimmed)?.time ?: 0L
                }
            }
        }
        val clean = trimmed.substringBefore(' ').take(14)
        return runCatching {
            synchronized(formatNoTz) {
                formatNoTz.parse(clean)?.time ?: 0L
            }
        }.getOrDefault(0L)
    }
}
