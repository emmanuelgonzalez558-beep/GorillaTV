package com.example

import com.example.util.SubtitleProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.Charset

class SubtitleProcessorTest {

    @Test
    fun decodeWindows1252SpanishAccents() {
        val text = "¡Hola! ¿Cómo estás, España? Canción y niño."
        val win1252Bytes = text.toByteArray(Charset.forName("windows-1252"))
        val decoded = SubtitleProcessor.decodeBytesSmart(win1252Bytes)
        assertEquals(text, decoded)
    }

    @Test
    fun parseSrtAndConvertToWebVttWithDelayLookup() {
        val srt = """
            1
            00:00:01,500 --> 00:00:04,000
            <i>¡Buenos días, equipo!</i>

            2
            00:00:05,000 --> 00:00:08,250
            ¿Listos para ver GorillaTV?
        """.trimIndent()

        val cues = SubtitleProcessor.parseCues(srt)
        assertEquals(2, cues.size)
        assertEquals(1500L, cues[0].startMs)
        assertEquals(4000L, cues[0].endMs)
        assertEquals("¡Buenos días, equipo!", cues[0].text)

        assertEquals("¡Buenos días, equipo!", SubtitleProcessor.findActiveCueText(cues, 2500L, delayMs = 0L))
        assertEquals("", SubtitleProcessor.findActiveCueText(cues, 2500L, delayMs = 2000L))
        assertEquals("¡Buenos días, equipo!", SubtitleProcessor.findActiveCueText(cues, 4500L, delayMs = 2000L))

        val vtt = SubtitleProcessor.toWebVtt(cues)
        assertTrue(vtt.startsWith("WEBVTT"))
        assertTrue(vtt.contains("00:00:01.500 --> 00:00:04.000"))
    }
}
