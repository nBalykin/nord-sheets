package com.nordsheets.stage4

import com.nordsheets.stage4.charts.DirectChordFetcher
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectChordFetcherTest {

    @Test
    fun extractFirstUrl_handlesSharedTextAndBareHosts() {
        assertEquals(
            "https://tabs.ultimate-guitar.com/tab/metallica/nothing-else-matters-chords-8802",
            DirectChordFetcher.extractFirstUrl(
                "Посмотри: https://tabs.ultimate-guitar.com/tab/metallica/nothing-else-matters-chords-8802."
            )
        )
        assertEquals(
            "https://freetar.de/tab/metallica/nothing-else-matters-chords-8802",
            DirectChordFetcher.extractFirstUrl("freetar.de/tab/metallica/nothing-else-matters-chords-8802")
        )
        assertEquals(null, DirectChordFetcher.extractFirstUrl("Am F C G — просто аккорды"))
    }

    @Test
    fun ugAndFreetarLinksMapToEachOther() {
        val ug = "https://tabs.ultimate-guitar.com/tab/metallica/nothing-else-matters-chords-8802?no_redirect=true"
        val freetar = "https://freetar.de/tab/metallica/nothing-else-matters-chords-8802"
        assertEquals(freetar, DirectChordFetcher.freetarTabUrl(ug))
        assertEquals(
            "https://tabs.ultimate-guitar.com/tab/metallica/nothing-else-matters-chords-8802",
            DirectChordFetcher.ultimateGuitarTabUrl(freetar)
        )
        assertEquals(null, DirectChordFetcher.freetarTabUrl("https://www.ultimate-guitar.com/search.php?value=metallica"))
    }

    @Test
    fun parseUltimateGuitar_readsWikiTabAndDecodesEntities() {
        val content = """
            [Verse]
            [tab][ch]Em[/ch]                   [ch]D[/ch]      [ch]C[/ch]
              couldn&#039;t be much more from the heart[/tab]
        """.trimIndent()
        val data = buildJsonObject {
            put("store", buildJsonObject {
                put("page", buildJsonObject {
                    put("data", buildJsonObject {
                        put("tab", buildJsonObject {
                            put("song_name", "Nothing Else Matters")
                            put("artist_name", "Metallica")
                            put("tonality_name", "Em")
                        })
                        put("tab_view", buildJsonObject {
                            put("wiki_tab", buildJsonObject { put("content", content) })
                            put("meta", buildJsonObject { put("tonality", "Em") })
                        })
                    })
                })
            })
        }
        val html = """
            <html><body>
            <div class="js-store" data-content="${data.toString().replace("\"", "&quot;")}"></div>
            </body></html>
        """.trimIndent()

        val parsed = DirectChordFetcher.parseUltimateGuitar(Jsoup.parse(html))
        assertNotNull(parsed)
        assertEquals("Nothing Else Matters — Metallica", parsed!!.meta.title)
        assertEquals("Em", parsed.meta.key)
        assertTrue(parsed.text.contains("Em"))
        assertTrue(parsed.text.contains("D"))
        assertTrue(parsed.text.contains("couldn't be much more from the heart"))
        assertFalse(parsed.text.contains("&#039;"))
        assertFalse(parsed.text.contains("[ch]"))
    }

    @Test
    fun parseFreetar_keepsChordLinesAndStripsNbsp() {
        val html = """
            <html><body>
            <span class="favorite" data-artist="Metallica" data-song="Nothing Else Matters" data-type="Chords"></span>
            <h5>Metallica - Nothing Else Matters (ver 1)</h5>
            <div>Difficulty: beginner Capo: no capo Tuning: E A D G B E (Standard)</div>
            <div class="tab font-monospace"> [Verse]<br><span class="chord fw-bold"><span class="chord-root">E</span><span class="chord-quality">m</span></span>&nbsp;&nbsp;&nbsp;&nbsp;<span class="chord fw-bold"><span class="chord-root">D</span></span><br>&nbsp;&nbsp;So&nbsp;close&nbsp;no&nbsp;matter&nbsp;how&nbsp;far<br></div>
            </body></html>
        """.trimIndent()

        val parsed = DirectChordFetcher.parseFreetar(Jsoup.parse(html))
        assertNotNull(parsed)
        assertEquals("Nothing Else Matters — Metallica", parsed!!.meta.title)
        assertTrue(parsed.text.contains("Em"))
        assertTrue(parsed.text.contains("D"))
        assertTrue(parsed.text.contains("So close no matter how far"))
        assertFalse(parsed.text.contains('\u00A0'))
    }
}
