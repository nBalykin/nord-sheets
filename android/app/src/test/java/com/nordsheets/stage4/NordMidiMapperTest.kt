package com.nordsheets.stage4

import com.nordsheets.stage4.midi.HwPresetKind
import com.nordsheets.stage4.midi.NordMidiConstants
import com.nordsheets.stage4.midi.NordMidiMapper
import com.nordsheets.stage4.model.CcItem
import com.nordsheets.stage4.model.DemoData
import com.nordsheets.stage4.model.ProgramConfig
import com.nordsheets.stage4.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NordMidiMapperTest {

    @Test
    fun computeNordMidi_ns4DefaultBankMapping() {
        val a11 = NordMidiMapper.computeNordMidi(ProgramConfig(enabled = true, mode = "nord_program", bank = "A", page = 1, slot = 1))!!
        assertEquals(0, a11.msb)
        assertEquals(0, a11.lsb)
        assertEquals(0, a11.pc)

        val a26 = NordMidiMapper.computeNordMidi(ProgramConfig(enabled = true, mode = "nord_program", bank = "A", page = 2, slot = 6))!!
        assertEquals(0, a26.msb)
        assertEquals(0, a26.lsb)
        assertEquals(13, a26.pc)

        val b13 = NordMidiMapper.computeNordMidi(ProgramConfig(enabled = true, mode = "nord_program", bank = "B", page = 1, slot = 3))!!
        assertEquals(0, b13.msb)
        assertEquals(0, b13.lsb)
        assertEquals(66, b13.pc)

        val c11 = NordMidiMapper.computeNordMidi(ProgramConfig(enabled = true, mode = "nord_program", bank = "C", page = 1, slot = 1))!!
        assertEquals(0, c11.msb)
        assertEquals(1, c11.lsb)
        assertEquals(0, c11.pc)

        val h88 = NordMidiMapper.computeNordMidi(ProgramConfig(enabled = true, mode = "nord_program", bank = "H", page = 8, slot = 8))!!
        assertEquals(0, h88.msb)
        assertEquals(3, h88.lsb)
        assertEquals(127, h88.pc)
    }

    @Test
    fun computeNordMidi_liveMode() {
        val live1 = NordMidiMapper.computeNordMidi(ProgramConfig(enabled = true, mode = "nord_live", liveSlot = 1))!!
        assertEquals(1, live1.msb)
        assertEquals(0, live1.lsb)
        assertEquals(0, live1.pc)

        val live8 = NordMidiMapper.computeNordMidi(ProgramConfig(enabled = true, mode = "nord_live", liveSlot = 8))!!
        assertEquals(1, live8.msb)
        assertEquals(0, live8.lsb)
        assertEquals(7, live8.pc)
    }

    @Test
    fun computeNordMidi_lsbPerBankMode() {
        val c24 = NordMidiMapper.computeNordMidi(
            ProgramConfig(enabled = true, mode = "nord_program", bank = "C", page = 2, slot = 4),
            bankMode = "lsb_per_bank"
        )!!
        assertEquals(0, c24.msb)
        assertEquals(2, c24.lsb)
        assertEquals(11, c24.pc)
    }

    @Test
    fun parseAndFormatNordPatch() {
        val parsed = NordMidiMapper.parseNordPatch("b 13")
        assertNotNull(parsed)
        assertEquals("B 13", NordMidiMapper.formatNordPatch(parsed))

        val live = NordMidiMapper.parseNordPatch("live 4")
        assertNotNull(live)
        assertEquals("LIVE 4", NordMidiMapper.formatNordPatch(live))

        assertNull(NordMidiMapper.parseNordPatch("Z 99"))
    }

    @Test
    fun computeLedSegments_handlesOffZeroAndMax() {
        val off = NordMidiMapper.computeLedSegments(127, enabled = false)
        assertEquals(11, off.size)
        assertTrue(off.none { it.lit })

        val zero = NordMidiMapper.computeLedSegments(0, enabled = true)
        assertTrue(zero.none { it.lit })

        val full = NordMidiMapper.computeLedSegments(127, enabled = true)
        assertTrue(full.all { it.lit && it.opacity == 1f })

        val mid = NordMidiMapper.computeLedSegments(64, enabled = true)
        assertTrue(mid.first().lit)
        assertFalse(mid.last().lit)
    }

    @Test
    fun sectionEnables_haveExpectedSceneCcsAndNames() {
        val organ = NordMidiConstants.SECTION_ENABLES.getValue("ORGAN")
        assertEquals(9, organ.scene1Cc)
        assertEquals(2, organ.scene2Cc)
        assertEquals(9, organ.ccFor(isScene2 = false))
        assertEquals(2, organ.ccFor(isScene2 = true))

        val piano = NordMidiConstants.SECTION_ENABLES.getValue("PIANO")
        assertEquals(33, piano.scene1Cc)
        assertEquals(3, piano.scene2Cc)
        assertEquals(33, piano.ccFor(isScene2 = false))
        assertEquals(3, piano.ccFor(isScene2 = true))

        val synth = NordMidiConstants.SECTION_ENABLES.getValue("SYNTH")
        assertEquals(42, synth.scene1Cc)
        assertEquals(5, synth.scene2Cc)
        assertEquals(42, synth.ccFor(isScene2 = false))
        assertEquals(5, synth.ccFor(isScene2 = true))

        for (cc in listOf(9, 2, 33, 3, 42, 5)) {
            assertNotNull("Missing CC_NAME_MAP entry for CC $cc", NordMidiConstants.CC_NAME_MAP[cc])
        }
    }

    @Test
    fun pianoTimbrePreset_usesNrpn2_41AndAllSixModes() {
        assertEquals(2, NordMidiConstants.PIANO_TIMBRE_NRPN_MSB)
        assertEquals(41, NordMidiConstants.PIANO_TIMBRE_NRPN_LSB)
        val options = NordMidiConstants.PIANO_TIMBRE_OPTIONS
        assertEquals(6, options.size)
        assertEquals(listOf(0, 1, 2, 3, 4, 5), options.map { it.value })
        val preset = NordMidiConstants.HW_NRPN_PRESET_MAP[2 to 41]
        assertNotNull(preset)
        assertEquals(HwPresetKind.PIANO_TIMBRE, preset!!.kind)

        val normalized = DemoData.normalizeSong(
            Song(
                id = "t1",
                ccList = listOf(
                    CcItem(id = "c1", cc = 98, value = 3, nrpnMsb = 2, nrpnLsb = 41, label = "Piano Timbre"),
                    CcItem(id = "c2", cc = 98, value = 1, nrpnMsb = 200, nrpnLsb = -5, label = "Clamp test")
                )
            )
        )
        assertEquals(2, normalized.ccList[0].nrpnMsb)
        assertEquals(41, normalized.ccList[0].nrpnLsb)
        assertEquals(127, normalized.ccList[1].nrpnMsb)
        assertEquals(0, normalized.ccList[1].nrpnLsb)
    }
}
