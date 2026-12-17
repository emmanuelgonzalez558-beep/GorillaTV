package com.example

import com.example.model.ContentKind
import com.example.util.M3uParser
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayInputStream

class M3uParserTest {

    @Test
    fun parseM3uWithEpgAndMixedKinds() {
        val sample = """
            #EXTM3U url-tvg="https://ejemplo.com/guia.xml.gz"
            #EXTINF:-1 tvg-id="canal1.es" tvg-logo="https://ejemplo.com/c1.png" group-title="Noticias",Noticias 24H
            https://ejemplo.com/live/noticias.m3u8
            #EXTINF:-1 group-title="Cine Español",La Gran Película
            https://ejemplo.com/vod/pelicula.mp4
            #EXTINF:-1 group-title="Series",Aventuras S01E02
            https://ejemplo.com/series/ep2.mkv
        """.trimIndent()

        val result = M3uParser.parse(ByteArrayInputStream(sample.toByteArray(Charsets.UTF_8)), playlistId = 7L)

        assertEquals("https://ejemplo.com/guia.xml.gz", result.detectedEpgUrl)
        assertEquals(3, result.channels.size)

        val live = result.channels[0]
        assertEquals("Noticias 24H", live.name)
        assertEquals("Noticias", live.groupTitle)
        assertEquals("canal1.es", live.tvgId)
        assertEquals(ContentKind.LIVE, live.kind)

        val movie = result.channels[1]
        assertEquals("La Gran Película", movie.name)
        assertEquals(ContentKind.MOVIE, movie.kind)

        val series = result.channels[2]
        assertEquals("Aventuras S01E02", series.name)
        assertEquals(ContentKind.SERIES, series.kind)
    }

    @Test
    fun parseQuotedCommaInsideTvgName() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 tvg-name="Noticias, España" group-title="TV",Canal España HD
            https://ejemplo.com/stream.m3u8
        """.trimIndent()

        val result = M3uParser.parse(ByteArrayInputStream(sample.toByteArray(Charsets.UTF_8)))
        assertEquals(1, result.channels.size)
        assertEquals("Canal España HD", result.channels[0].name)
        assertEquals("Noticias, España", result.channels[0].tvgName)
    }
}
