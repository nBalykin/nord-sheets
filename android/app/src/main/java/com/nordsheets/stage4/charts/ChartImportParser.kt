package com.nordsheets.stage4.charts

data class ImportedChartMeta(
    val title: String = "",
    val artist: String = "",
    val key: String = "",
    val bpm: String = "",
    val capo: String = ""
)

data class ParsedImportedChart(
    val text: String,
    val meta: ImportedChartMeta
)

object ChartImportParser {
    private val UG_NOISE_LINE_RE = Regex(
        """^(?:X|Chords|Strumming|Fretboard|Auto-?scroll|Tonebridge|Simplify|Transpose|Use transpose|Show all|Rate this tab|Report bad tab|Official|Pro|Guitar|Ukulele|Piano|Bass|Keyboards|Listen|Backing track|Chordify|Diagram|No strumming pattern|Font\s*-1\s*\+1|\d+\s+of\s+\d+|EADGBe|Last edit on .*|Author .*\[[a-z]+\].*|\d[\d,]*\s+views,\s+added to favorites .*)$""",
        RegexOption.IGNORE_CASE
    )
    private val UG_CH_TAG_RE = Regex("""\[ch\]([\s\S]*?)\[/ch\]""", RegexOption.IGNORE_CASE)
    private val UG_TAB_TAG_RE = Regex("""\[/?tab\]""", RegexOption.IGNORE_CASE)
    private val CHORDPRO_DIR_RE = Regex("""^\{([a-zA-Z_]+)(?::\s*(.*?))?\}$""")
    private val INLINE_BRACKET_RE = Regex("""\[([^\]]+)\]""")
    private val DIGITS_RE = Regex("""\d+""")

    fun parseImportedChordText(rawInput: String, presetMeta: ImportedChartMeta = ImportedChartMeta()): ParsedImportedChart {
        var text = rawInput.replace("\r\n", "\n").replace("\r", "\n")
        var title = presetMeta.title
        var artist = presetMeta.artist
        var key = presetMeta.key
        var bpm = presetMeta.bpm
        var capo = presetMeta.capo

        text = UG_CH_TAG_RE.replace(text, "$1")
        text = UG_TAB_TAG_RE.replace(text, "")

        val rawLines = text.split("\n")
        val outLines = mutableListOf<String>()

        for (rawLine in rawLines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) {
                outLines.add("")
                continue
            }

            val dirMatch = CHORDPRO_DIR_RE.matchEntire(trimmed)
            if (dirMatch != null) {
                val dir = dirMatch.groupValues[1].lowercase()
                val valStr = dirMatch.groupValues[2].trim()
                when (dir) {
                    "title", "t" -> if (valStr.isNotEmpty() && title.isEmpty()) title = valStr
                    "subtitle", "st", "artist" -> if (valStr.isNotEmpty() && artist.isEmpty()) artist = valStr
                    "key" -> if (valStr.isNotEmpty() && key.isEmpty()) key = valStr
                    "tempo", "bpm" -> {
                        val num = DIGITS_RE.find(valStr)?.value
                        if (!num.isNullOrEmpty() && bpm.isEmpty()) bpm = num
                    }
                    "capo" -> if (valStr.isNotEmpty()) {
                        capo = valStr
                        outLines.add("Capo: $valStr")
                    }
                    "soc", "start_of_chorus" -> outLines.add(if (valStr.isNotEmpty()) "[$valStr]" else "[Chorus]")
                    "sov", "start_of_verse" -> outLines.add(if (valStr.isNotEmpty()) "[$valStr]" else "[Verse]")
                    "sob", "start_of_bridge" -> outLines.add(if (valStr.isNotEmpty()) "[$valStr]" else "[Bridge]")
                    "eoc", "eov", "eob", "end_of_chorus", "end_of_verse", "end_of_bridge" -> outLines.add("")
                    "comment", "c", "ci" -> if (valStr.isNotEmpty()) outLines.add("[$valStr]")
                }
                continue
            }

            if (UG_NOISE_LINE_RE.matches(trimmed)) continue

            val bracketMatches = INLINE_BRACKET_RE.findAll(rawLine).toList()
            val hasChordTag = bracketMatches.any { ChordTransposer.TEXT_CHORD_TOKEN_RE.matches(it.groupValues[1].trim()) }
            if (hasChordTag) {
                val chordLine = StringBuilder()
                val lyricLine = StringBuilder()
                var idx = 0
                for (m in bracketMatches) {
                    val seg = rawLine.substring(idx, m.range.first)
                    lyricLine.append(seg)
                    val token = m.groupValues[1].trim()
                    if (ChordTransposer.TEXT_CHORD_TOKEN_RE.matches(token)) {
                        val targetCol = maxOf(
                            lyricLine.length,
                            if (chordLine.isNotEmpty()) chordLine.length + 1 else 0
                        )
                        if (targetCol > chordLine.length) {
                            chordLine.append(" ".repeat(targetCol - chordLine.length))
                        }
                        chordLine.append(token)
                    } else {
                        lyricLine.append(m.value)
                    }
                    idx = m.range.last + 1
                }
                lyricLine.append(rawLine.substring(idx))
                val cTrimmed = chordLine.toString().trimEnd()
                val lTrimmed = lyricLine.toString().trimEnd()
                if (cTrimmed.isNotBlank()) outLines.add(cTrimmed)
                if (lTrimmed.isNotBlank()) outLines.add(lTrimmed)
                continue
            }

            outLines.add(rawLine.trimEnd())
        }

        val cleaned = mutableListOf<String>()
        var blankRun = 0
        for (line in outLines) {
            if (line.isBlank()) {
                blankRun++
                if (blankRun <= 1) cleaned.add("")
            } else {
                blankRun = 0
                cleaned.add(line)
            }
        }
        while (cleaned.isNotEmpty() && cleaned.first().isBlank()) cleaned.removeAt(0)
        while (cleaned.isNotEmpty() && cleaned.last().isBlank()) cleaned.removeAt(cleaned.lastIndex)

        return ParsedImportedChart(
            text = cleaned.joinToString("\n"),
            meta = ImportedChartMeta(
                title = title,
                artist = artist,
                key = key,
                bpm = bpm,
                capo = capo
            )
        )
    }
}
