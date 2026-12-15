package com.nordsheets.stage4

import com.nordsheets.stage4.charts.ChartImportParser
import com.nordsheets.stage4.charts.ChordTransposer
import com.nordsheets.stage4.charts.IRealParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartsParserTest {

    @Test
    fun transposeChord_handlesSharpsFlatsSlashAndNoChord() {
        assertEquals("Dmaj7", ChordTransposer.transposeChord("Cmaj7", 2))
        assertEquals("G#m7/D#", ChordTransposer.transposeChord("F#m7/C#", 2))
        assertEquals("Bb7", ChordTransposer.transposeChord("Ab7", 2))
        assertEquals("W/A", ChordTransposer.transposeChord("W/G", 2))
        assertEquals("N.C.", ChordTransposer.transposeChord("N.C.", 5))
    }

    @Test
    fun transposeChartText_handlesLinesAndInlineBrackets() {
        val input = "[Verse]\nAm7   D7\nHello [G]world [Em]today"
        val out = ChordTransposer.transposeChartText(input, 2)
        assertTrue(out.contains("[Verse]"))
        assertTrue(out.contains("Bm7"))
        assertTrue(out.contains("E7"))
        assertTrue(out.contains("Hello [A]world [F#m]today"))
    }

    @Test
    fun parseIRealUrl_parsesPlaylistAndChords() {
        val url = "irealb://Song%20One=Composer=Swing=C=n=T44%7BC%5E7%20A-7%7CD-7%20G7%7D===Song%20Two=Artist=Bossa=F=n=T44%5BF%5E7%20G-7%5D"
        val songs = IRealParser.parseIRealUrl(url)
        assertEquals(2, songs.size)
        assertEquals("Song One", songs[0].title)
        assertEquals("C", songs[0].key)
        assertTrue(songs[0].bars.isNotEmpty())
        assertEquals("Song Two", songs[1].title)
        assertEquals("F", songs[1].key)
    }

    @Test
    fun parseImportedChordText_handlesChordProAndUgNoise() {
        val raw = """
            {title: Autumn Leaves}
            {key: Gm}
            {tempo: 112}
            {soc}
            [Cm7]The falling [F7]leaves
            Rate this tab
            [ch]Bbmaj7[/ch]
        """.trimIndent()

        val parsed = ChartImportParser.parseImportedChordText(raw)
        assertEquals("Autumn Leaves", parsed.meta.title)
        assertEquals("Gm", parsed.meta.key)
        assertEquals("112", parsed.meta.bpm)
        assertTrue(parsed.text.contains("[Chorus]"))
        assertTrue(parsed.text.contains("Cm7"))
        assertTrue(parsed.text.contains("Bbmaj7"))
        assertFalse(parsed.text.contains("Rate this tab"))
        assertFalse(parsed.text.contains("[ch]"))
    }
}
