package com.nordsheets.stage4.charts

object ChordTransposer {
    private val NOTE_TO_SEMITONE = mapOf(
        "C" to 0, "C#" to 1, "Db" to 1, "D" to 2, "D#" to 3, "Eb" to 3, "E" to 4, "Fb" to 4, "E#" to 5,
        "F" to 5, "F#" to 6, "Gb" to 6, "G" to 7, "G#" to 8, "Ab" to 8, "A" to 9, "A#" to 10, "Bb" to 10,
        "B" to 11, "Cb" to 11, "B#" to 0
    )

    private val SHARP_SCALE = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    private val FLAT_SCALE = listOf("C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B")
    private val DEFAULT_SCALE = listOf("C", "Db", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B")

    private val CHORD_SUFFIX_VALID_RE = Regex("""^(?:maj|min|m|M|dim|aug|sus|add|alt|no|dom|omit|ø|°|Δ|\^|h|o|\+|-|[0-9]|#|b|,|\(|\)|/[0-9]+)*$""")
    private val NON_CHORD_TOKEN_RE = Regex("""^(?:N\.?C\.?|NC|n|x|r|p|W|/|-|\|)$""", RegexOption.IGNORE_CASE)
    private val LEADING_RE = Regex("""^(\s*[\[(]*)""")
    private val TRAILING_RE = Regex("""([\]) ,.;:]*)$""")
    private val ROOTLESS_RE = Regex("""^W/([A-G])(#|b)?$""")
    private val CORE_CHORD_RE = Regex("""^([A-G])(#|b)?(\S*?)(?:/([A-G])(#|b)?)?$""")

    val TEXT_CHORD_TOKEN_RE = Regex("""^([A-G](?:#|b)?(?:(?:maj|min|m|dim|aug|sus|add|alt|no|dom|omit|ø|°|Δ|\^|M|\+|-)|[0-9]|(?:o|h)(?=[0-9]|$)|(?:#|b)[0-9]+|\([#b0-9,a-zA-Z+]+\)|/[0-9]+)*(?:/[A-G](?:#|b)?)?)$""")
    private val BRACKET_CHORD_RE = Regex("""\[([A-G](?:#|b)?(?:maj|min|m|dim|aug|sus|add|alt|M|ø|°|Δ|\^|\+|-|[0-9]|(?:#|b)[0-9]+|\([#b0-9,a-zA-Z+]+\)|/[0-9]+)*(?:/[A-G](?:#|b)?)?)\]""")
    private val NON_WORD_CHORD_LINE_RE = Regex("""^(\||/|-|x\d+|\d+x|N\.?C\.?)$""", RegexOption.IGNORE_CASE)
    private val TOKEN_PUNCT_RE = Regex("""^([|(]*)(.+?)([|),.:;]*)$""")
    private val WS_SPLIT_RE = Regex("""\s+""")
    private val WS_KEEP_RE = Regex("""(\s+|\S+)""")

    fun clampTranspose(value: Int): Int {
        if (value in -11..11) return value
        val mod = value % 12
        return if (mod == 0) 0 else mod
    }

    fun transposeNoteName(note: String, acc: String = "", semitones: Int = 0, preferScale: String? = null): String {
        val key = note + acc
        val pc = NOTE_TO_SEMITONE[key] ?: return key
        val shift = ((semitones % 12) + 12) % 12
        if (shift == 0) return key
        val targetPc = (pc + shift) % 12
        return when {
            preferScale == "sharp" -> SHARP_SCALE[targetPc]
            preferScale == "flat" -> FLAT_SCALE[targetPc]
            acc == "#" -> SHARP_SCALE[targetPc]
            acc == "b" -> FLAT_SCALE[targetPc]
            else -> DEFAULT_SCALE[targetPc]
        }
    }

    fun transposeChord(chord: String, semitones: Int = 0): String {
        val trimmed = chord.trim()
        if (trimmed.isEmpty()) return chord
        val shift = ((semitones % 12) + 12) % 12
        if (shift == 0) return chord
        if (NON_CHORD_TOKEN_RE.matches(trimmed)) return chord

        val prefix = LEADING_RE.find(chord)?.value ?: ""
        val suffix = TRAILING_RE.find(chord)?.value ?: ""
        if (prefix.length + suffix.length >= chord.length) return chord
        val core = chord.substring(prefix.length, chord.length - suffix.length)
        if (core.isEmpty()) return chord

        ROOTLESS_RE.matchEntire(core)?.let { rm ->
            val nextBass = transposeNoteName(rm.groupValues[1], rm.groupValues[2], shift)
            return "${prefix}W/${nextBass}${suffix}"
        }

        val m = CORE_CHORD_RE.matchEntire(core) ?: return chord
        val root = m.groupValues[1]
        val rootAcc = m.groupValues[2]
        val quality = m.groupValues[3]
        val bass = m.groupValues[4]
        val bassAcc = m.groupValues[5]

        if (quality.isNotEmpty() && !CHORD_SUFFIX_VALID_RE.matches(quality)) {
            return chord
        }

        val rootPref = when (rootAcc) {
            "#" -> "sharp"
            "b" -> "flat"
            else -> null
        }
        val nextRoot = transposeNoteName(root, rootAcc, shift, rootPref)
        val nextBassPart = if (bass.isNotEmpty()) {
            val bassPref = when {
                bassAcc == "#" -> "sharp"
                bassAcc == "b" -> "flat"
                nextRoot.contains('#') -> "sharp"
                nextRoot.contains('b') -> "flat"
                else -> null
            }
            "/" + transposeNoteName(bass, bassAcc, shift, bassPref)
        } else {
            ""
        }
        return "${prefix}${nextRoot}${quality}${nextBassPart}${suffix}"
    }

    fun isTextChordLine(rawLine: String): Boolean {
        val tokens = rawLine.trim().split(WS_SPLIT_RE).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return false
        var chordCount = 0
        var wordCount = 0
        for (tok in tokens) {
            val clean = tok.trimStart('|', '(', '[').trimEnd('|', ')', ']', ',', '.', ':', ';')
            if (clean.isEmpty() || NON_WORD_CHORD_LINE_RE.matches(clean)) continue
            wordCount++
            if (TEXT_CHORD_TOKEN_RE.matches(clean)) chordCount++
        }
        return wordCount > 0 && chordCount.toDouble() / wordCount >= 0.5
    }

    fun transposeChartText(text: String, semitones: Int = 0): String {
        val shift = ((semitones % 12) + 12) % 12
        if (shift == 0 || text.isEmpty()) return text
        val lines = text.replace("\r\n", "\n").replace("\r", "\n").split("\n")
        return lines.joinToString("\n") { line ->
            if (BRACKET_CHORD_RE.containsMatchIn(line)) {
                BRACKET_CHORD_RE.replace(line) { m ->
                    "[${transposeChord(m.groupValues[1], shift)}]"
                }
            } else if (isTextChordLine(line)) {
                val sb = StringBuilder()
                WS_KEEP_RE.findAll(line).forEach { partMatch ->
                    val part = partMatch.value
                    if (part.isBlank()) {
                        sb.append(part)
                    } else {
                        val m = TOKEN_PUNCT_RE.matchEntire(part)
                        if (m != null && TEXT_CHORD_TOKEN_RE.matches(m.groupValues[2])) {
                            sb.append(m.groupValues[1])
                            sb.append(transposeChord(m.groupValues[2], shift))
                            sb.append(m.groupValues[3])
                        } else {
                            sb.append(part)
                        }
                    }
                }
                sb.toString()
            } else {
                line
            }
        }
    }
}
