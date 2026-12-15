package com.nordsheets.stage4.charts

import androidx.compose.runtime.Immutable
import java.net.URLDecoder

@Immutable
sealed class IRealToken {
    @Immutable data class Comment(val text: String) : IRealToken()
    @Immutable data class TimeSig(val text: String) : IRealToken()
    @Immutable data class Section(val text: String) : IRealToken()
    @Immutable data class Ending(val value: String) : IRealToken()
    @Immutable data class Bar(val symbol: String) : IRealToken()
    @Immutable data class Symbol(val value: String) : IRealToken()
    data object Break : IRealToken()
    data object Repeat1 : IRealToken()
    data object Repeat2 : IRealToken()
    data object Slash : IRealToken()
    data object NoChord : IRealToken()
    @Immutable data class Chord(val text: String, val small: Boolean = false, val paren: Boolean = false) : IRealToken()
}

@Immutable
data class IRealBar(
    val section: String = "",
    val timeSig: String = "",
    val ending: String = "",
    val openBar: String = "",
    val closeBar: String = "|",
    val symbols: List<String> = emptyList(),
    val comments: List<String> = emptyList(),
    val items: List<IRealToken> = emptyList(),
    val lineBreak: Boolean = false
)

@Immutable
data class ParsedIRealSong(
    val title: String,
    val composer: String,
    val style: String,
    val key: String,
    val bpm: String,
    val transpose: Int = 0,
    val raw: String,
    val tokens: List<IRealToken>,
    val bars: List<IRealBar>
)

object IRealParser {
    private val QUALITY_WORD_RE = Regex("""^(?:maj|min|dim|aug|sus|add|alt|omit|no|dom)""")
    private val COMPRESSED_TOKEN_RE = Regex("""XyQ|LZ|Kcl""")
    private val HREF_RE = Regex("""href\s*=\s*(?:"((?:irealb|irealbook)://[^"]+)"|'((?:irealb|irealbook)://[^']+)')""", RegexOption.IGNORE_CASE)
    private val BARE_URL_RE = Regex("""(?:irealb|irealbook)://[^\s"'<>]+""", RegexOption.IGNORE_CASE)
    private val MINOR_DASH_RE = Regex("""^([A-G](?:#|b)?)-""")
    private val HALF_DIM_RE = Regex("""h(?=\d|$|/)""")
    private val DIM_CIRCLE_RE = Regex("""o(?=\d|$|/)""")
    private val BAD_PCT_RE = Regex("""%(?![0-9A-Fa-f]{2})""")
    private val SCHEME_PREFIX_RE = Regex("""^(?:irealb|irealbook)://""", RegexOption.IGNORE_CASE)

    fun obfusc50(block: String): String {
        if (block.length < 50) return block
        val arr = block.toCharArray()
        for (i in 0 until 5) {
            val j = 49 - i
            val tmp = arr[i]
            arr[i] = arr[j]
            arr[j] = tmp
        }
        for (i in 10 until 25) {
            val j = 49 - i
            val tmp = arr[i]
            arr[i] = arr[j]
            arr[j] = tmp
        }
        return String(arr)
    }

    fun decodeIRealCompressedTokens(str: String): String =
        COMPRESSED_TOKEN_RE.replace(str) { m ->
            when (m.value) {
                "XyQ" -> "   "
                "LZ" -> " |"
                else -> "| x"
            }
        }

    fun deobfuscateIReal(str: String): String {
        if (!str.startsWith("1r34LbKcu7")) {
            return decodeIRealCompressedTokens(str)
        }
        var s = str.substring(10)
        val out = StringBuilder()
        while (s.length > 50) {
            out.append(obfusc50(s.substring(0, 50)))
            s = s.substring(50)
        }
        out.append(s)
        return decodeIRealCompressedTokens(out.toString())
    }

    fun parseIRealChordStream(raw: String): List<IRealToken> {
        val tokens = mutableListOf<IRealToken>()
        var i = 0
        var smallMode = false
        val len = raw.length

        while (i < len) {
            val ch = raw[i]
            if (ch == ' ' || ch == '\t' || ch == '\n' || ch == '\r') {
                i++
                continue
            }
            if (ch == '<') {
                val end = raw.indexOf('>', i + 1)
                if (end != -1) {
                    val comment = raw.substring(i + 1, end).trim()
                    if (comment.isNotEmpty()) tokens.add(IRealToken.Comment(comment))
                    i = end + 1
                    continue
                }
            }
            if (ch == 'T' && i + 2 < len && raw[i + 1].isDigit() && raw[i + 2].isDigit()) {
                val d1 = raw[i + 1]
                val d2 = raw[i + 2]
                val sig = if (d1 == '1' && d2 == '2') "12/8" else "$d1/$d2"
                tokens.add(IRealToken.TimeSig(sig))
                i += 3
                continue
            }
            if (ch == '*' && i + 1 < len) {
                val code = raw[i + 1]
                val label = when (code) {
                    'i' -> "Intro"
                    'V' -> "Verse"
                    else -> code.uppercase()
                }
                tokens.add(IRealToken.Section(label))
                i += 2
                continue
            }
            if (ch == 'N' && i + 1 < len && raw[i + 1].isDigit()) {
                tokens.add(IRealToken.Ending(raw[i + 1].toString()))
                i += 2
                continue
            }
            if (ch == '|' || ch == '[' || ch == ']' || ch == '{' || ch == '}' || ch == 'Z') {
                tokens.add(IRealToken.Bar(ch.toString()))
                i++
                continue
            }
            when (ch) {
                'S' -> { tokens.add(IRealToken.Symbol("segno")); i++; continue }
                'Q' -> { tokens.add(IRealToken.Symbol("coda")); i++; continue }
                'f' -> { tokens.add(IRealToken.Symbol("fermata")); i++; continue }
                'U' -> { tokens.add(IRealToken.Symbol("fine")); i++; continue }
                'Y' -> {
                    while (i < len && raw[i] == 'Y') i++
                    tokens.add(IRealToken.Break)
                    continue
                }
                's' -> { smallMode = true; i++; continue }
                'l' -> { smallMode = false; i++; continue }
                'x' -> { tokens.add(IRealToken.Repeat1); i++; continue }
                'r' -> { tokens.add(IRealToken.Repeat2); i++; continue }
                'p' -> { tokens.add(IRealToken.Slash); i++; continue }
                'n' -> { tokens.add(IRealToken.NoChord); i++; continue }
                'W' -> {
                    if (i + 2 < len && raw[i + 1] == '/' && raw[i + 2] in 'A'..'G') {
                        var end = i + 3
                        if (end < len && (raw[end] == '#' || raw[end] == 'b')) end++
                        tokens.add(IRealToken.Chord(raw.substring(i, end), small = smallMode))
                        i = end
                    } else {
                        tokens.add(IRealToken.Slash)
                        i++
                    }
                    continue
                }
                '(' -> {
                    val end = raw.indexOf(')', i + 1)
                    if (end != -1 && i + 1 < len && raw[i + 1] in 'A'..'G') {
                        val inner = raw.substring(i + 1, end).trim()
                        tokens.add(IRealToken.Chord(inner, small = true, paren = true))
                        i = end + 1
                        continue
                    }
                }
            }

            if (ch in 'A'..'G') {
                val start = i
                i++
                if (i < len && (raw[i] == '#' || raw[i] == 'b')) i++
                while (i < len) {
                    val rest = raw.substring(i)
                    val wordM = QUALITY_WORD_RE.find(rest)
                    if (wordM != null) {
                        i += wordM.value.length
                        continue
                    }
                    val c = raw[i]
                    if (c == '^' || c == '-' || c == '+' || c == 'o' || c == 'h' || c == 'm' || c == 'M' || c.isDigit()) {
                        i++
                        continue
                    }
                    if ((c == '#' || c == 'b') && i + 1 < len && raw[i + 1].isDigit()) {
                        i++
                        continue
                    }
                    if (c == '(') {
                        val closeIdx = raw.indexOf(')', i + 1)
                        if (closeIdx != -1 && closeIdx - i <= 14) {
                            i = closeIdx + 1
                            continue
                        }
                    }
                    if (c == '/') {
                        if (i + 1 < len && raw[i + 1] in 'A'..'G') {
                            i += 2
                            if (i < len && (raw[i] == '#' || raw[i] == 'b')) i++
                            break
                        }
                        if (i + 1 < len && raw[i + 1].isDigit()) {
                            i++
                            continue
                        }
                    }
                    break
                }
                tokens.add(IRealToken.Chord(raw.substring(start, i), small = smallMode))
                continue
            }

            i++
        }
        return tokens
    }

    private class MutableBar {
        var section: String = ""
        var timeSig: String = ""
        var ending: String = ""
        var openBar: String = ""
        var closeBar: String = "|"
        val symbols = mutableListOf<String>()
        val comments = mutableListOf<String>()
        val items = mutableListOf<IRealToken>()
        var lineBreak: Boolean = false

        fun toImmutable() = IRealBar(
            section = section,
            timeSig = timeSig,
            ending = ending,
            openBar = openBar,
            closeBar = closeBar,
            symbols = symbols.toList(),
            comments = comments.toList(),
            items = items.toList(),
            lineBreak = lineBreak
        )
    }

    fun buildIRealBars(tokens: List<IRealToken>): List<IRealBar> {
        val bars = mutableListOf<MutableBar>()
        var current = MutableBar()
        var pendingSection = ""
        var pendingTimeSig = ""
        var pendingEnding = ""
        var pendingOpenBar = ""
        val pendingSymbols = mutableListOf<String>()
        val pendingComments = mutableListOf<String>()
        var pendingBreak = false

        fun flushPendingInto(bar: MutableBar) {
            if (pendingSection.isNotEmpty() && bar.section.isEmpty()) bar.section = pendingSection
            if (pendingTimeSig.isNotEmpty() && bar.timeSig.isEmpty()) bar.timeSig = pendingTimeSig
            if (pendingEnding.isNotEmpty() && bar.ending.isEmpty()) bar.ending = pendingEnding
            if (pendingOpenBar.isNotEmpty() && bar.openBar.isEmpty()) bar.openBar = pendingOpenBar
            if (pendingSymbols.isNotEmpty()) bar.symbols.addAll(pendingSymbols)
            if (pendingComments.isNotEmpty()) bar.comments.addAll(pendingComments)
            if (pendingBreak) bar.lineBreak = true
            pendingSection = ""
            pendingTimeSig = ""
            pendingEnding = ""
            pendingOpenBar = ""
            pendingSymbols.clear()
            pendingComments.clear()
            pendingBreak = false
        }

        fun hasPendingMeta(): Boolean =
            pendingSection.isNotEmpty() || pendingTimeSig.isNotEmpty() || pendingEnding.isNotEmpty() || pendingOpenBar == "{"

        for (tok in tokens) {
            when (tok) {
                is IRealToken.Section -> {
                    if (current.items.isNotEmpty()) {
                        flushPendingInto(current)
                        bars.add(current)
                        current = MutableBar()
                    }
                    pendingSection = tok.text
                    if (bars.isNotEmpty()) pendingBreak = true
                }
                is IRealToken.TimeSig -> pendingTimeSig = tok.text
                is IRealToken.Ending -> pendingEnding = if (tok.value == "0") "" else "${tok.value}."
                is IRealToken.Comment -> pendingComments.add(tok.text)
                is IRealToken.Symbol -> {
                    if (current.items.isNotEmpty()) current.symbols.add(tok.value)
                    else pendingSymbols.add(tok.value)
                }
                is IRealToken.Break -> {
                    if (current.items.isNotEmpty()) {
                        flushPendingInto(current)
                        bars.add(current)
                        current = MutableBar()
                    }
                    pendingBreak = true
                }
                is IRealToken.Bar -> {
                    if (tok.symbol == "[" || tok.symbol == "{") {
                        if (current.items.isNotEmpty()) {
                            flushPendingInto(current)
                            current.closeBar = "|"
                            bars.add(current)
                            current = MutableBar()
                        }
                        pendingOpenBar = if (pendingOpenBar == "{" || tok.symbol == "{") "{" else "["
                    } else {
                        if (current.items.isNotEmpty() || (hasPendingMeta() && tok.symbol != "|")) {
                            flushPendingInto(current)
                            current.closeBar = tok.symbol
                            bars.add(current)
                            current = MutableBar()
                        } else if (bars.isNotEmpty() && (tok.symbol == "}" || tok.symbol == "]" || tok.symbol == "Z")) {
                            bars.last().closeBar = tok.symbol
                        }
                    }
                }
                else -> {
                    flushPendingInto(current)
                    current.items.add(tok)
                }
            }
        }

        if (current.items.isNotEmpty() || hasPendingMeta()) {
            flushPendingInto(current)
            if (current.closeBar.isEmpty()) current.closeBar = "Z"
            bars.add(current)
        }

        return bars.map { it.toImmutable() }
    }

    fun formatIRealChordDisplay(chordText: String): String {
        if (chordText.startsWith("W/")) return "/" + chordText.substring(2)
        if (chordText == "W") return "/"
        var s = chordText.replace(MINOR_DASH_RE, "$1m")
        s = s.replace("^", "Δ")
        s = s.replace(HALF_DIM_RE, "ø")
        s = s.replace(DIM_CIRCLE_RE, "°")
        return s
    }

    private fun decodeHtmlEntitiesBasic(str: String): String =
        str.replace("&amp;", "&", ignoreCase = true)
            .replace("&quot;", "\"", ignoreCase = true)
            .replace("&#39;", "'", ignoreCase = true)
            .replace("&apos;", "'", ignoreCase = true)
            .replace("&lt;", "<", ignoreCase = true)
            .replace("&gt;", ">", ignoreCase = true)

    private fun safeDecodeURIComponent(str: String): String {
        return try {
            URLDecoder.decode(str.replace("+", "%2B"), "UTF-8")
        } catch (_: Exception) {
            try {
                val fixed = str.replace("+", "%2B").replace(BAD_PCT_RE, "%25")
                URLDecoder.decode(fixed, "UTF-8")
            } catch (_: Exception) {
                str
            }
        }
    }

    fun parseSingleIRealSongSegment(seg: String): ParsedIRealSong? {
        val parts = seg.split("=")
        if (parts.size < 5) return null

        val obfIdx = parts.indexOfFirst { it.startsWith("1r34LbKcu7") }
        val title = parts.getOrElse(0) { "" }.trim()
        val composer = parts.getOrElse(1) { "" }.trim()
        var style: String
        var key: String
        var raw: String
        var bpm = ""

        if (obfIdx != -1) {
            if (obfIdx >= 6) {
                style = parts.getOrElse(3) { "" }.ifBlank { parts.getOrElse(2) { "" } }.trim()
                key = parts.getOrElse(4) { "" }.trim()
            } else {
                style = parts.getOrElse(2) { "" }.trim()
                key = parts.getOrElse(3) { "" }.trim()
            }
            raw = deobfuscateIReal(parts[obfIdx])
            val bpmCand = parts.getOrElse(obfIdx + 2) { "" }.trim()
            if (bpmCand.all { it.isDigit() } && bpmCand.isNotEmpty() && (bpmCand.toIntOrNull() ?: 0) > 0) {
                bpm = bpmCand
            }
        } else if (parts.size >= 7) {
            style = parts.getOrElse(3) { "" }.ifBlank { parts.getOrElse(2) { "" } }.trim()
            key = parts.getOrElse(4) { "" }.trim()
            val p6 = parts.getOrElse(6) { "" }
            val cand = if (p6.isNotEmpty() && p6 != "n") p6 else parts.getOrElse(5) { "" }
            raw = decodeIRealCompressedTokens(cand)
            val bpmCand = parts.getOrElse(8) { "" }.trim()
            if (bpmCand.all { it.isDigit() } && bpmCand.isNotEmpty() && (bpmCand.toIntOrNull() ?: 0) > 0) {
                bpm = bpmCand
            }
        } else if (parts.size == 6) {
            if (parts[4] == "n") {
                style = parts[2].trim()
                key = parts[3].trim()
                raw = decodeIRealCompressedTokens(parts[5])
            } else if (parts[2].isEmpty()) {
                style = parts[3].trim()
                key = parts[4].trim()
                raw = decodeIRealCompressedTokens(parts[5])
            } else {
                style = parts[2].trim()
                key = parts[3].trim()
                raw = decodeIRealCompressedTokens(parts[5].ifEmpty { parts[4] })
            }
        } else {
            style = parts[2].trim()
            key = parts[3].trim()
            raw = decodeIRealCompressedTokens(parts[4])
        }

        if (title.isEmpty() && raw.isEmpty()) return null
        val tokens = parseIRealChordStream(raw)
        val bars = buildIRealBars(tokens)
        return ParsedIRealSong(
            title = title.ifEmpty { "Без названия" },
            composer = composer,
            style = style,
            key = key,
            bpm = bpm,
            transpose = 0,
            raw = raw,
            tokens = tokens,
            bars = bars
        )
    }

    fun parseIRealUrl(input: String): List<ParsedIRealSong> {
        val text = input.trim()
        if (text.isEmpty()) return emptyList()

        val urls = mutableListOf<String>()
        HREF_RE.findAll(text).forEach { m ->
            val found = m.groupValues[1].ifEmpty { m.groupValues[2] }
            if (found.isNotEmpty()) urls.add(decodeHtmlEntitiesBasic(found))
        }
        if (urls.isEmpty()) {
            val bareMatches = BARE_URL_RE.findAll(text).map { decodeHtmlEntitiesBasic(it.value) }.toList()
            if (bareMatches.isNotEmpty()) {
                urls.addAll(bareMatches)
            } else if (text.contains('=')) {
                urls.add(text)
            }
        }

        val songs = mutableListOf<ParsedIRealSong>()
        for (url in urls) {
            val stripped = SCHEME_PREFIX_RE.replaceFirst(url, "")
            val decoded = safeDecodeURIComponent(stripped)
            val segments = decoded.split("===")
            for (seg in segments) {
                parseSingleIRealSongSegment(seg.trim())?.let { songs.add(it) }
            }
        }
        return songs
    }
}
