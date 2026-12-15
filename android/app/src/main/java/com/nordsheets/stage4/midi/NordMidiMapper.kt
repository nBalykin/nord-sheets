package com.nordsheets.stage4.midi

import androidx.compose.runtime.Immutable
import com.nordsheets.stage4.model.ProgramConfig
import kotlin.math.floor
import kotlin.math.roundToInt

@Immutable
data class ComputedNordMidi(
    val sendMsb: Boolean,
    val msb: Int,
    val sendLsb: Boolean,
    val lsb: Int,
    val pc: Int,
    val label: String
)

@Immutable
data class LedSegmentState(
    val lit: Boolean,
    val opacity: Float
)

object NordMidiMapper {
    private val LIVE_RE = Regex("^LIVE\\s*[:\\-]?\\s*([1-8])$")
    private val PROG_RE = Regex("^([A-H])\\s*[:\\-\\s]?\\s*([1-8])\\s*[:\\-\\s]?\\s*([1-8])$")

    fun clampMidi(value: Int, min: Int = 0, max: Int = 127): Int =
        value.coerceIn(min, max)

    fun parseNordPatch(input: String?): ProgramConfig? {
        if (input == null) return null
        val clean = input.trim().uppercase()
        if (clean.isEmpty()) return null

        LIVE_RE.matchEntire(clean)?.let { m ->
            return ProgramConfig(
                enabled = true,
                mode = "nord_live",
                liveSlot = m.groupValues[1].toInt()
            )
        }

        PROG_RE.matchEntire(clean)?.let { m ->
            return ProgramConfig(
                enabled = true,
                mode = "nord_program",
                bank = m.groupValues[1],
                page = m.groupValues[2].toInt(),
                slot = m.groupValues[3].toInt()
            )
        }

        return null
    }

    fun formatNordPatch(program: ProgramConfig?): String {
        if (program == null || !program.enabled) return "CC"
        if (program.mode == "nord_live") return "LIVE ${clampMidi(program.liveSlot, 1, 8)}"
        if (program.mode == "raw") {
            val pc = clampMidi(program.raw.pc, 0, 127)
            return "PC $pc"
        }
        val bank = if (program.bank in NordMidiConstants.BANKS) program.bank else "A"
        val page = clampMidi(program.page, 1, 8)
        val slot = clampMidi(program.slot, 1, 8)
        return "$bank $page$slot"
    }

    fun computeNordMidi(program: ProgramConfig?, bankMode: String = "ns4"): ComputedNordMidi? {
        if (program == null || !program.enabled) return null
        if (program.mode == "nord_live") {
            val liveSlot = clampMidi(program.liveSlot, 1, 8)
            return ComputedNordMidi(
                sendMsb = true,
                msb = 1,
                sendLsb = true,
                lsb = 0,
                pc = liveSlot - 1,
                label = "Live $liveSlot"
            )
        }
        if (program.mode == "raw") {
            val r = program.raw
            return ComputedNordMidi(
                sendMsb = r.sendMsb,
                msb = clampMidi(r.msb),
                sendLsb = r.sendLsb,
                lsb = clampMidi(r.lsb),
                pc = clampMidi(r.pc),
                label = "Manual"
            )
        }

        val bank = if (program.bank in NordMidiConstants.BANKS) program.bank else "A"
        val page = clampMidi(program.page, 1, 8)
        val slot = clampMidi(program.slot, 1, 8)
        val bankIdx = NordMidiConstants.BANKS.indexOf(bank)
        val offsetInBank = (page - 1) * 8 + (slot - 1)

        if (bankMode == "lsb_per_bank") {
            return ComputedNordMidi(
                sendMsb = true,
                msb = 0,
                sendLsb = true,
                lsb = bankIdx,
                pc = offsetInBank,
                label = "$bank $page$slot"
            )
        }

        val absIdx = bankIdx * 64 + offsetInBank
        return ComputedNordMidi(
            sendMsb = true,
            msb = 0,
            sendLsb = true,
            lsb = absIdx / 128,
            pc = absIdx % 128,
            label = "$bank $page$slot"
        )
    }

    fun computeLedSegments(value: Int, enabled: Boolean): List<LedSegmentState> {
        val v = clampMidi(value, 0, 127)
        if (!enabled || v <= 0) {
            return List(NordMidiConstants.LED_SEGMENTS) { LedSegmentState(false, 0f) }
        }
        val exact = (v / 127f) * NordMidiConstants.LED_SEGMENTS
        val full = floor(exact).toInt()
        val frac = exact - full
        return (1..NordMidiConstants.LED_SEGMENTS).map { segNum ->
            when {
                segNum <= full -> LedSegmentState(true, 1f)
                segNum == full + 1 && frac > 0f -> {
                    val op = ((0.45f + 0.55f * frac) * 100f).roundToInt() / 100f
                    LedSegmentState(true, op)
                }
                else -> LedSegmentState(false, 0f)
            }
        }
    }

    fun toHexBytes(bytes: ByteArray): String =
        bytes.joinToString(" ") { b ->
            (b.toInt() and 0xFF).toString(16).uppercase().padStart(2, '0')
        }
}
