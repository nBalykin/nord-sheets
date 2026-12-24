package com.nordsheets.stage4.midi

import androidx.compose.runtime.Immutable

@Immutable
data class LayerFaderDef(
    val section: String,
    val layer: String,
    val cc: Int,
    val label: String
)

@Immutable
data class SectionEnableDef(
    val section: String,
    val scene1Cc: Int,
    val scene2Cc: Int,
    val labelScene1: String,
    val labelScene2: String
) {
    fun ccFor(isScene2: Boolean): Int = if (isScene2) scene2Cc else scene1Cc
    fun labelFor(isScene2: Boolean): String = if (isScene2) labelScene2 else labelScene1
}

@Immutable
data class CcPresetDef(
    val cc: Int,
    val name: String
)

enum class HwPresetKind {
    ROTARY,
    HFADER,
    COMPRESSOR,
    PIANO_TIMBRE
}

@Immutable
data class PianoTimbreOption(
    val value: Int,
    val label: String,
    val isDyno: Boolean = false
)

@Immutable
data class HwPresetDef(
    val kind: HwPresetKind,
    val title: String
)

object NordMidiConstants {
    val BANKS = listOf("A", "B", "C", "D", "E", "F", "G", "H")
    const val DEFAULT_PROG_DELAY_MS = 50
    const val LED_SEGMENTS = 11

    const val MAIN_VOLUME_CC = 7
    const val LAYER_SCENE_CC = 8
    const val COMPRESSOR_AMOUNT_CC = 117
    const val PIANO_TIMBRE_NRPN_MSB = 2
    const val PIANO_TIMBRE_NRPN_LSB = 41

    val PIANO_TIMBRE_OPTIONS = listOf(
        PianoTimbreOption(0, "Выкл"),
        PianoTimbreOption(1, "Soft"),
        PianoTimbreOption(2, "Mid"),
        PianoTimbreOption(3, "Bright"),
        PianoTimbreOption(4, "Dyno 1", isDyno = true),
        PianoTimbreOption(5, "Dyno 2", isDyno = true)
    )

    val LAYER_FADERS = listOf(
        LayerFaderDef("ORGAN", "A", 13, "Organ A Level"),
        LayerFaderDef("ORGAN", "B", 14, "Organ B Level"),
        LayerFaderDef("PIANO", "A", 34, "Piano A Level"),
        LayerFaderDef("PIANO", "B", 63, "Piano B Level"),
        LayerFaderDef("SYNTH", "A", 43, "Synth A Level"),
        LayerFaderDef("SYNTH", "B", 37, "Synth B Level"),
        LayerFaderDef("SYNTH", "C", 39, "Synth C Level")
    )

    val LAYER_FADER_CC_SET: Set<Int> = LAYER_FADERS.map { it.cc }.toSet()

    val SECTION_ENABLES: Map<String, SectionEnableDef> = mapOf(
        "ORGAN" to SectionEnableDef("ORGAN", 9, 2, "Organ Section (Scene I)", "Organ Section (Scene II)"),
        "PIANO" to SectionEnableDef("PIANO", 33, 3, "Piano Section (Scene I)", "Piano Section (Scene II)"),
        "SYNTH" to SectionEnableDef("SYNTH", 42, 5, "Synth Section (Scene I)", "Synth Section (Scene II)")
    )

    val SECTION_ENABLE_SCENE1_TO_SCENE2: Map<Int, Int> = mapOf(
        9 to 2,
        33 to 3,
        42 to 5
    )

    val SECTION_ENABLE_SCENE2_TO_SCENE1: Map<Int, Int> = mapOf(
        2 to 9,
        3 to 33,
        5 to 42
    )

    val CC_PRESETS = listOf(
        CcPresetDef(7, "Main Volume"),
        CcPresetDef(8, "Layer Scene"),
        CcPresetDef(9, "Organ Section (Scene I)"),
        CcPresetDef(2, "Organ Section (Scene II)"),
        CcPresetDef(33, "Piano Section (Scene I)"),
        CcPresetDef(3, "Piano Section (Scene II)"),
        CcPresetDef(42, "Synth Section (Scene I)"),
        CcPresetDef(5, "Synth Section (Scene II)"),
        CcPresetDef(11, "Control Pedal"),
        CcPresetDef(1, "Mod Wheel"),
        CcPresetDef(108, "Rotary Speed"),
        CcPresetDef(110, "Rotary Drive"),
        CcPresetDef(117, "Compressor Amount"),
        CcPresetDef(10, "Pan"),
        CcPresetDef(12, "Octave Shift"),
        CcPresetDef(13, "Organ A Level"),
        CcPresetDef(14, "Organ B Level"),
        CcPresetDef(34, "Piano A Level"),
        CcPresetDef(63, "Piano B Level"),
        CcPresetDef(43, "Synth A Level"),
        CcPresetDef(37, "Synth B Level"),
        CcPresetDef(39, "Synth C Level"),
        CcPresetDef(31, "Section FX Focus"),
        CcPresetDef(64, "Sustain Pedal"),
        CcPresetDef(66, "Sostenuto Pedal"),
        CcPresetDef(67, "Soft Pedal"),
        CcPresetDef(118, "Section Edit")
    )

    val CC_NAME_MAP: Map<Int, String> = CC_PRESETS.associate { it.cc to it.name }

    val HW_PRESET_CC_MAP: Map<Int, HwPresetDef> = mapOf(
        108 to HwPresetDef(HwPresetKind.ROTARY, "Rotary"),
        110 to HwPresetDef(HwPresetKind.HFADER, "Rotary Drive"),
        1 to HwPresetDef(HwPresetKind.HFADER, "Mod Wheel"),
        11 to HwPresetDef(HwPresetKind.HFADER, "Pedal"),
        117 to HwPresetDef(HwPresetKind.COMPRESSOR, "Compressor")
    )

    val HW_NRPN_PRESET_MAP: Map<Pair<Int, Int>, HwPresetDef> = mapOf(
        (PIANO_TIMBRE_NRPN_MSB to PIANO_TIMBRE_NRPN_LSB) to HwPresetDef(HwPresetKind.PIANO_TIMBRE, "Piano Timbre")
    )
}
