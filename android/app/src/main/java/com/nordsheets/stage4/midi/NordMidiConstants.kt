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
data class CcPresetDef(
    val cc: Int,
    val name: String
)

enum class HwPresetKind {
    ROTARY,
    HFADER,
    COMPRESSOR
}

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

    val CC_PRESETS = listOf(
        CcPresetDef(7, "Main Volume"),
        CcPresetDef(8, "Layer Scene"),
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
}
