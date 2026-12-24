package com.nordsheets.stage4.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nordsheets.stage4.midi.HwPresetKind
import com.nordsheets.stage4.midi.LayerFaderDef
import com.nordsheets.stage4.midi.NordMidiConstants
import com.nordsheets.stage4.midi.SectionEnableDef
import com.nordsheets.stage4.model.CcItem
import com.nordsheets.stage4.model.DemoData
import com.nordsheets.stage4.ui.HapticKind
import com.nordsheets.stage4.ui.theme.NordColors
import kotlin.math.floor
import kotlin.math.roundToInt

// Authentic Nord Stage 4 hardware monochrome + LED colors
private val NordLimeLed = Color(0xFFA3E635)
private val NordOrangeLed = Color(0xFFF97316)
private val NordLedOff = Color(0xFF23262C)
private val NordDotOff = Color(0xFF373B43)
private val NordSlotDark = Color(0xFF08090B)
private val NordSlotBorder = Color(0x17FFFFFF)
private val NordOledBorder = Color(0x14FFFFFF)
private val NordSectionHeaderBg = Color(0xFF2B2E34)
private val NordSectionHeaderOnBg = Color(0xFF233022)
private val NordSectionHeaderOffBg = Color(0xFF332022)
private val NordOnBgOff = Color(0xFF22252B)

private enum class SectionToggleState {
    NEUTRAL,
    ON,
    OFF
}
private val NordOnBgActive = Color(0xFF30343D)
private val NordCapBorder = Color(0xFFD9DCE2)
private val NordCapBorderDim = Color(0x62D9DCE2)
private val NordCapGroove = Color(0xFF2F333B)
private val NordCapGrooveDim = Color(0x732F333B)
private val NordCapColorsOn = listOf(Color(0xFFC2C6CE), Color(0xFF9297A1), Color(0xFF6E737D))
private val NordCapColorsOff = listOf(Color(0x73C2C6CE), Color(0x739297A1), Color(0x736E737D))
private val ORGAN_FADER_DEFS = NordMidiConstants.LAYER_FADERS.filter { it.section == "ORGAN" }
private val PIANO_FADER_DEFS = NordMidiConstants.LAYER_FADERS.filter { it.section == "PIANO" }
private val SYNTH_FADER_DEFS = NordMidiConstants.LAYER_FADERS.filter { it.section == "SYNTH" }

private val PIANO_TIMBRE_NORD_ROWS = listOf(
    listOf(1, 4), // Soft   | Dyno 1
    listOf(2, 5), // Mid    | Dyno 2
    listOf(3, 0)  // Bright | Выкл
)
private val PIANO_TIMBRE_BY_VALUE = NordMidiConstants.PIANO_TIMBRE_OPTIONS.associateBy { it.value }

private data class QuickCcPreset(
    val cc: Int,
    val defaultValue: Int,
    val label: String,
    val chipText: String,
    val nrpnMsb: Int? = null,
    val nrpnLsb: Int? = null
)

private val NORD_QUICK_PRESETS = listOf(
    QuickCcPreset(11, 127, "Control Pedal", "Pedal"),
    QuickCcPreset(108, 0, "Rotary Speed", "Rotary Slow"),
    QuickCcPreset(108, 127, "Rotary Speed", "Rotary Fast"),
    QuickCcPreset(1, 127, "Mod Wheel", "Mod Wheel"),
    QuickCcPreset(110, 80, "Rotary Drive", "Rotary Drive"),
    QuickCcPreset(117, 64, "Compressor Amount", "Compressor"),
    QuickCcPreset(
        cc = 98,
        defaultValue = 2,
        label = "Piano Timbre",
        chipText = "Piano Timbre",
        nrpnMsb = NordMidiConstants.PIANO_TIMBRE_NRPN_MSB,
        nrpnLsb = NordMidiConstants.PIANO_TIMBRE_NRPN_LSB
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Ns4MixerSection(
    ccList: List<CcItem>,
    presetsOpen: Boolean,
    onPresetsOpenChange: (Boolean) -> Unit,
    onCcListChange: (List<CcItem>) -> Unit,
    onHaptic: (HapticKind, Int, Int?) -> Unit
) {
    val ccByNum = remember(ccList) { ccList.filter { it.nrpnMsb == null }.associateBy { it.cc } }
    fun findCc(ccNum: Int): CcItem? = ccByNum[ccNum]

    fun findNrpn(msb: Int, lsb: Int): CcItem? =
        ccList.firstOrNull { it.nrpnMsb == msb && it.nrpnLsb == lsb }

    fun upsertNrpn(msb: Int, lsb: Int, defaultLabel: String, transform: (CcItem?) -> CcItem) {
        val idx = ccList.indexOfFirst { it.nrpnMsb == msb && it.nrpnLsb == lsb }
        val next = ccList.toMutableList()
        if (idx >= 0) {
            next[idx] = transform(next[idx])
        } else {
            next.add(
                transform(null).copy(
                    id = DemoData.uid("cc"),
                    cc = 98,
                    nrpnMsb = msb,
                    nrpnLsb = lsb,
                    label = defaultLabel
                )
            )
        }
        onCcListChange(next)
    }

    fun upsertCc(ccNum: Int, defaultLabel: String, transform: (CcItem?) -> CcItem) {
        val idx = ccList.indexOfFirst { it.cc == ccNum }
        val next = ccList.toMutableList()
        if (idx >= 0) {
            next[idx] = transform(next[idx])
        } else {
            next.add(transform(null).copy(id = DemoData.uid("cc"), cc = ccNum, label = defaultLabel))
        }
        onCcListChange(next)
    }

    fun updateById(id: String, transform: (CcItem) -> CcItem) {
        onCcListChange(ccList.map { if (it.id == id) transform(it) else it })
    }

    fun removeById(id: String) {
        onCcListChange(ccList.filterNot { it.id == id })
    }

    val sceneItem = findCc(NordMidiConstants.LAYER_SCENE_CC)
    val sceneActive = sceneItem?.enabled == true
    val isScene2 = sceneActive && (sceneItem?.value ?: 0) >= 64
    val isScene1 = sceneActive && !isScene2

    fun sectionToggleState(def: SectionEnableDef): SectionToggleState {
        val item = findCc(def.ccFor(isScene2)) ?: return SectionToggleState.NEUTRAL
        if (!item.enabled) return SectionToggleState.NEUTRAL
        return if (item.value >= 64) SectionToggleState.ON else SectionToggleState.OFF
    }

    fun cycleSectionEnable(def: SectionEnableDef) {
        onHaptic(HapticKind.TAP, 0, null)
        val ccNum = def.ccFor(isScene2)
        val label = def.labelFor(isScene2)
        upsertCc(ccNum, label) { existing ->
            when {
                existing == null || !existing.enabled -> {
                    CcItem(enabled = true, cc = ccNum, value = 127, label = label)
                }
                existing.value >= 64 -> {
                    existing.copy(enabled = true, value = 0, label = label)
                }
                else -> {
                    existing.copy(enabled = false, label = label)
                }
            }
        }
    }

    fun updateLayerScene(enabled: Boolean, toScene2: Boolean) {
        onHaptic(HapticKind.TAP, 0, null)
        val next = ccList.toMutableList()
        val sceneIdx = next.indexOfFirst { it.cc == NordMidiConstants.LAYER_SCENE_CC }
        val sceneValue = if (toScene2) 127 else 0
        if (sceneIdx >= 0) {
            next[sceneIdx] = next[sceneIdx].copy(enabled = enabled, value = if (enabled) sceneValue else next[sceneIdx].value)
        } else {
            next.add(
                CcItem(
                    id = DemoData.uid("cc"),
                    enabled = enabled,
                    cc = NordMidiConstants.LAYER_SCENE_CC,
                    value = sceneValue,
                    label = "Layer Scene"
                )
            )
        }

        if (enabled) {
            val remap = if (toScene2) {
                NordMidiConstants.SECTION_ENABLE_SCENE1_TO_SCENE2
            } else {
                NordMidiConstants.SECTION_ENABLE_SCENE2_TO_SCENE1
            }
            val existingByCc = next.associateBy { it.cc }
            val result = mutableListOf<CcItem>()
            val consumedTargets = mutableSetOf<Int>()
            for (item in next) {
                val targetCc = remap[item.cc]
                if (targetCc != null) {
                    val targetExisting = existingByCc[targetCc]
                    if (targetExisting == null) {
                        result.add(
                            item.copy(
                                cc = targetCc,
                                label = NordMidiConstants.CC_NAME_MAP[targetCc] ?: item.label
                            )
                        )
                        consumedTargets.add(targetCc)
                    } else if (item.enabled && !targetExisting.enabled) {
                        result.add(
                            targetExisting.copy(
                                enabled = true,
                                value = item.value,
                                label = NordMidiConstants.CC_NAME_MAP[targetCc] ?: targetExisting.label
                            )
                        )
                        consumedTargets.add(targetCc)
                    }
                    // Skip the old scene CC so we don't duplicate
                } else if (item.cc !in consumedTargets) {
                    result.add(item)
                }
            }
            onCcListChange(result)
        } else {
            onCcListChange(next)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 1. Main Volume (CC 7) — compact single-row hardware bar like index.html
        val mainVolItem = findCc(NordMidiConstants.MAIN_VOLUME_CC)
        val mainVolEnabled = mainVolItem?.enabled == true
        val mainVolVal = mainVolItem?.value ?: 127

        Surface(
            color = NordColors.BgElev,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, NordColors.BorderStrong)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "MAIN VOL",
                    color = NordColors.TextMuted,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp,
                    letterSpacing = 0.4.sp,
                    maxLines = 1,
                    softWrap = false
                )
                NordOnButton(
                    enabled = mainVolEnabled,
                    onClick = {
                        onHaptic(HapticKind.TAP, 0, null)
                        upsertCc(NordMidiConstants.MAIN_VOLUME_CC, "Main Volume") { existing ->
                            existing?.copy(enabled = !existing.enabled)
                                ?: CcItem(enabled = true, cc = 7, value = 127, label = "Main Volume")
                        }
                    }
                )
                Box(modifier = Modifier.weight(1f)) {
                    HorizontalNordFader(
                        value = mainVolVal,
                        enabled = mainVolEnabled,
                        accentColor = NordLimeLed,
                        onValueChange = { nextVal ->
                            val prev = mainVolItem?.value ?: 127
                            onHaptic(HapticKind.FADER, nextVal, prev)
                            upsertCc(NordMidiConstants.MAIN_VOLUME_CC, "Main Volume") { existing ->
                                (existing ?: CcItem(enabled = true, cc = 7, label = "Main Volume")).copy(
                                    enabled = true,
                                    value = nextVal
                                )
                            }
                        }
                    )
                }
                Text(
                    text = if (mainVolEnabled) "$mainVolVal" else "—",
                    color = if (mainVolEnabled) Color(0xFFE4E7EC) else NordColors.TextDim,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(28.dp)
                )
            }
        }

        // 2. Nord Stage 4 7-Fader Mixer (ORGAN A/B | PIANO A/B | SYNTH A/B/C)
        // Separate physical vertical fader + separate 11-segment LED meter per layer!
        val organSectionDef = NordMidiConstants.SECTION_ENABLES.getValue("ORGAN")
        val pianoSectionDef = NordMidiConstants.SECTION_ENABLES.getValue("PIANO")
        val synthSectionDef = NordMidiConstants.SECTION_ENABLES.getValue("SYNTH")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            NordMixerSectionBox(
                title = "ORGAN",
                sectionState = sectionToggleState(organSectionDef),
                onToggleSection = { cycleSectionEnable(organSectionDef) },
                defs = ORGAN_FADER_DEFS,
                findCc = { findCc(it) },
                onToggle = { def ->
                    onHaptic(HapticKind.TAP, 0, null)
                    upsertCc(def.cc, def.label) { existing ->
                        existing?.copy(enabled = !existing.enabled)
                            ?: CcItem(enabled = true, cc = def.cc, value = 100, label = def.label)
                    }
                },
                onValueChange = { def, nextVal ->
                    val prev = findCc(def.cc)?.value ?: 100
                    onHaptic(HapticKind.FADER, nextVal, prev)
                    upsertCc(def.cc, def.label) { existing ->
                        (existing ?: CcItem(enabled = true, cc = def.cc, label = def.label)).copy(
                            enabled = true,
                            value = nextVal
                        )
                    }
                },
                modifier = Modifier.weight(2f)
            )
            NordMixerSectionBox(
                title = "PIANO",
                sectionState = sectionToggleState(pianoSectionDef),
                onToggleSection = { cycleSectionEnable(pianoSectionDef) },
                defs = PIANO_FADER_DEFS,
                findCc = { findCc(it) },
                onToggle = { def ->
                    onHaptic(HapticKind.TAP, 0, null)
                    upsertCc(def.cc, def.label) { existing ->
                        existing?.copy(enabled = !existing.enabled)
                            ?: CcItem(enabled = true, cc = def.cc, value = 100, label = def.label)
                    }
                },
                onValueChange = { def, nextVal ->
                    val prev = findCc(def.cc)?.value ?: 100
                    onHaptic(HapticKind.FADER, nextVal, prev)
                    upsertCc(def.cc, def.label) { existing ->
                        (existing ?: CcItem(enabled = true, cc = def.cc, label = def.label)).copy(
                            enabled = true,
                            value = nextVal
                        )
                    }
                },
                modifier = Modifier.weight(2f)
            )
            NordMixerSectionBox(
                title = "SYNTH",
                sectionState = sectionToggleState(synthSectionDef),
                onToggleSection = { cycleSectionEnable(synthSectionDef) },
                defs = SYNTH_FADER_DEFS,
                findCc = { findCc(it) },
                onToggle = { def ->
                    onHaptic(HapticKind.TAP, 0, null)
                    upsertCc(def.cc, def.label) { existing ->
                        existing?.copy(enabled = !existing.enabled)
                            ?: CcItem(enabled = true, cc = def.cc, value = 100, label = def.label)
                    }
                },
                onValueChange = { def, nextVal ->
                    val prev = findCc(def.cc)?.value ?: 100
                    onHaptic(HapticKind.FADER, nextVal, prev)
                    upsertCc(def.cc, def.label) { existing ->
                        (existing ?: CcItem(enabled = true, cc = def.cc, label = def.label)).copy(
                            enabled = true,
                            value = nextVal
                        )
                    }
                },
                modifier = Modifier.weight(3f)
            )
        }

        // 3. Layer Scene (CC 8) — OLED segmented pill switch with green Scene I & red Scene II LEDs
        Surface(
            color = NordColors.BgElev,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, NordColors.BorderStrong)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "LAYER SCENE",
                    color = NordColors.TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp,
                    maxLines = 1,
                    softWrap = false
                )

                Surface(
                    color = NordColors.Oled,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, NordColors.Border)
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HardwarePillOption(
                            label = "Выкл",
                            selected = !sceneActive,
                            dotColor = null
                        ) {
                            updateLayerScene(enabled = false, toScene2 = isScene2)
                        }
                        HardwarePillOption(
                            label = "Scene I",
                            selected = isScene1,
                            dotColor = if (isScene1) NordLimeLed else NordDotOff
                        ) {
                            updateLayerScene(enabled = true, toScene2 = false)
                        }
                        HardwarePillOption(
                            label = "Scene II",
                            selected = isScene2,
                            dotColor = if (isScene2) NordColors.NordRedBright else NordDotOff
                        ) {
                            updateLayerScene(enabled = true, toScene2 = true)
                        }
                    }
                }
            }
        }

        // 4. Collapsible Quick CC Presets (toggled from section header "Пресеты ▾")
        AnimatedVisibility(
            visible = presetsOpen,
            enter = NordAnimSpecs.PanelEnter,
            exit = NordAnimSpecs.PanelExit
        ) {
            Surface(
                color = NordColors.BgElev,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, NordColors.Border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Быстрые CC",
                        color = NordColors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NORD_QUICK_PRESETS.forEach { preset ->
                            val isNrpn = preset.nrpnMsb != null && preset.nrpnLsb != null
                            val existing = if (isNrpn) {
                                findNrpn(preset.nrpnMsb!!, preset.nrpnLsb!!)
                            } else {
                                findCc(preset.cc)
                            }
                            val isActiveMatch = existing != null && existing.enabled && (
                                isNrpn ||
                                    preset.cc != 108 ||
                                    (preset.defaultValue >= 64 && existing.value >= 64) ||
                                    (preset.defaultValue < 64 && existing.value < 64)
                                )
                            Surface(
                                onClick = {
                                    onHaptic(HapticKind.TAP, 0, null)
                                    if (isNrpn) {
                                        val msb = preset.nrpnMsb!!
                                        val lsb = preset.nrpnLsb!!
                                        upsertNrpn(msb, lsb, preset.label) { cur ->
                                            if (cur == null) {
                                                CcItem(
                                                    enabled = true,
                                                    cc = 98,
                                                    value = preset.defaultValue,
                                                    label = preset.label,
                                                    nrpnMsb = msb,
                                                    nrpnLsb = lsb
                                                )
                                            } else {
                                                cur.copy(enabled = true)
                                            }
                                        }
                                    } else {
                                        upsertCc(preset.cc, preset.label) { cur ->
                                            if (cur == null) {
                                                CcItem(
                                                    enabled = true,
                                                    cc = preset.cc,
                                                    value = preset.defaultValue,
                                                    label = preset.label
                                                )
                                            } else {
                                                cur.copy(
                                                    enabled = true,
                                                    value = if (preset.cc == 108) preset.defaultValue else cur.value
                                                )
                                            }
                                        }
                                    }
                                    onPresetsOpenChange(false)
                                },
                                color = if (isActiveMatch) NordOnBgActive else NordColors.CardHover,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isActiveMatch) NordLimeLed.copy(alpha = 0.65f) else NordColors.BorderStrong
                                )
                            ) {
                                Text(
                                    text = preset.chipText,
                                    color = if (isActiveMatch) Color.White else NordColors.TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Hardware Preset Widgets & Generic Extra CCs
        val activeSectionEnableCcs = remember(isScene2) {
            NordMidiConstants.SECTION_ENABLES.values.map { it.ccFor(isScene2) }.toSet()
        }
        val extraCCs = remember(ccList, activeSectionEnableCcs) {
            ccList.filter { item ->
                item.nrpnMsb != null || (
                    item.cc != NordMidiConstants.MAIN_VOLUME_CC &&
                        item.cc != NordMidiConstants.LAYER_SCENE_CC &&
                        item.cc !in NordMidiConstants.LAYER_FADER_CC_SET &&
                        item.cc !in activeSectionEnableCcs
                    )
            }
        }

        if (extraCCs.isNotEmpty()) {
            HorizontalDivider(color = NordColors.Border)
            Text(
                text = "Дополнительные CC",
                color = NordColors.TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            extraCCs.forEach { item ->
                key(item.id) {
                    val hwDef = if (item.nrpnMsb != null && item.nrpnLsb != null) {
                        NordMidiConstants.HW_NRPN_PRESET_MAP[item.nrpnMsb to item.nrpnLsb]
                    } else {
                        NordMidiConstants.HW_PRESET_CC_MAP[item.cc]
                    }
                    if (hwDef != null) {
                        HardwarePresetCcCard(
                            item = item,
                            title = hwDef.title,
                            kind = hwDef.kind,
                            onUpdate = { next -> updateById(item.id) { next } },
                            onDelete = { removeById(item.id) },
                            onHaptic = onHaptic
                        )
                    } else {
                        GenericCcRowCard(
                            item = item,
                            onUpdate = { next -> updateById(item.id) { next } },
                            onDelete = { removeById(item.id) },
                            onHaptic = onHaptic
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NordMixerSectionBox(
    title: String,
    sectionState: SectionToggleState,
    onToggleSection: () -> Unit,
    defs: List<LayerFaderDef>,
    findCc: (Int) -> CcItem?,
    onToggle: (LayerFaderDef) -> Unit,
    onValueChange: (LayerFaderDef, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val headerBg = when (sectionState) {
        SectionToggleState.ON -> NordSectionHeaderOnBg
        SectionToggleState.OFF -> NordSectionHeaderOffBg
        SectionToggleState.NEUTRAL -> NordSectionHeaderBg
    }
    val dotColor = when (sectionState) {
        SectionToggleState.ON -> NordLimeLed
        SectionToggleState.OFF -> NordColors.NordRedBright
        SectionToggleState.NEUTRAL -> NordDotOff
    }

    Surface(
        color = NordColors.BgElev,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, NordColors.BorderStrong),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Interactive hardware section enable header (ORGAN / PIANO / SYNTH):
            // NEUTRAL -> ON (127) -> OFF (0) -> NEUTRAL
            Surface(
                onClick = onToggleSection,
                color = headerBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Text(
                        text = title,
                        color = Color(0xFFE4E7EC),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (sectionState == SectionToggleState.ON) {
                        Text(
                            text = "ON",
                            color = NordLimeLed,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    } else if (sectionState == SectionToggleState.OFF) {
                        Text(
                            text = "OFF",
                            color = NordColors.NordRedOnTonal,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            HorizontalDivider(color = NordColors.Border)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                defs.forEach { def ->
                    val item = findCc(def.cc)
                    val isOn = item?.enabled == true
                    val value = item?.value ?: 100
                    NordLayerFaderColumn(
                        layer = def.layer,
                        value = value,
                        enabled = isOn,
                        onToggle = { onToggle(def) },
                        onValueChange = { nextVal -> onValueChange(def, nextVal) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun NordLayerFaderColumn(
    layer: String,
    value: Int,
    enabled: Boolean,
    onToggle: () -> Unit,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentValue by rememberUpdatedState(value)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val clampedVal = value.coerceIn(0, 127)
    val ratio = clampedVal / 127f

    val dragModifier = if (enabled) {
        Modifier
            .pointerInput(enabled) {
                val capH = 14.dp.toPx()
                var lastEmitted = currentValue
                detectVerticalDragGestures(
                    onDragStart = { lastEmitted = currentValue },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        val usable = (size.height - capH).coerceAtLeast(1f)
                        val pos = (change.position.y - capH / 2f).coerceIn(0f, usable)
                        val r = (1f - (pos / usable)).coerceIn(0f, 1f)
                        val next = (r * 127f).roundToInt()
                        if (next != lastEmitted) {
                            lastEmitted = next
                            latestOnValueChange(next)
                        }
                    }
                )
            }
            .pointerInput(enabled) {
                val capH = 14.dp.toPx()
                detectTapGestures { offset ->
                    val usable = (size.height - capH).coerceAtLeast(1f)
                    val pos = (offset.y - capH / 2f).coerceIn(0f, usable)
                    val r = (1f - (pos / usable)).coerceIn(0f, 1f)
                    latestOnValueChange((r * 127f).roundToInt())
                }
            }
    } else {
        // When OFF, attach no drag gesture so vertical scrolling is never blocked
        Modifier
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Value readout at top
        Text(
            text = if (enabled) "$value" else "—",
            color = if (enabled) Color(0xFFE4E7EC) else NordColors.TextDim,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )

        // Single-Canvas physical fader + separate 11-segment LED meter (zero per-frame allocations)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .then(dragModifier)
                .drawWithCache {
                    val faderColWidthPx = 20.dp.toPx()
                    val groupGapPx = 2.dp.toPx()
                    val ledBoxWidthPx = 11.dp.toPx()
                    val totalGroupWidth = faderColWidthPx + groupGapPx + ledBoxWidthPx
                    val groupLeft = ((size.width - totalGroupWidth) / 2f).coerceAtLeast(0f)

                    val slotWidth = 4.dp.toPx()
                    val slotHeight = 106.dp.toPx()
                    val slotLeft = groupLeft + (faderColWidthPx - slotWidth) / 2f
                    val slotTop = (size.height - slotHeight) / 2f
                    val slotSize = Size(slotWidth, slotHeight)
                    val slotCorner = CornerRadius(2.dp.toPx())
                    val borderStroke05 = Stroke(0.5.dp.toPx())

                    val capWidth = 18.dp.toPx()
                    val capHeight = 14.dp.toPx()
                    val capLeft = groupLeft + (faderColWidthPx - capWidth) / 2f
                    val capSize = Size(capWidth, capHeight)
                    val capCorner = CornerRadius(2.5.dp.toPx())
                    val capStroke = Stroke(0.8.dp.toPx())
                    val grooveInset = 2.dp.toPx()
                    val grooveStroke = 1.dp.toPx()
                    val travelPx = (size.height - capHeight).coerceAtLeast(0f)
                    val capBrushOn = Brush.verticalGradient(NordCapColorsOn, startY = 0f, endY = capHeight)
                    val capBrushOff = Brush.verticalGradient(NordCapColorsOff, startY = 0f, endY = capHeight)

                    val ledBoxLeft = groupLeft + faderColWidthPx + groupGapPx
                    val ledBoxHeight = 110.dp.toPx()
                    val ledBoxTop = (size.height - ledBoxHeight) / 2f
                    val ledBoxSize = Size(ledBoxWidthPx, ledBoxHeight)
                    val ledBoxCorner = CornerRadius(3.dp.toPx())

                    val segPadH = 2.dp.toPx()
                    val segPadV = 2.5.dp.toPx()
                    val segGap = 2.dp.toPx()
                    val segWidth = (ledBoxWidthPx - segPadH * 2f).coerceAtLeast(1f)
                    val segLeft = ledBoxLeft + segPadH
                    val segCount = NordMidiConstants.LED_SEGMENTS
                    val segHeight = ((ledBoxHeight - segPadV * 2f - segGap * (segCount - 1)) / segCount).coerceAtLeast(1f)
                    val segSize = Size(segWidth, segHeight)
                    val segCorner = CornerRadius(1.dp.toPx())

                    onDrawBehind {
                        // 1. Recessed physical fader slot
                        drawRoundRect(
                            color = NordSlotDark,
                            topLeft = Offset(slotLeft, slotTop),
                            size = slotSize,
                            cornerRadius = slotCorner
                        )
                        drawRoundRect(
                            color = NordSlotBorder,
                            topLeft = Offset(slotLeft, slotTop),
                            size = slotSize,
                            cornerRadius = slotCorner,
                            style = borderStroke05
                        )

                        // 2. Metallic fader cap (drawn translated, cached vertical gradient)
                        val capTop = (1f - ratio) * travelPx
                        withTransform({ translate(left = capLeft, top = capTop) }) {
                            drawRoundRect(
                                brush = if (enabled) capBrushOn else capBrushOff,
                                topLeft = Offset.Zero,
                                size = capSize,
                                cornerRadius = capCorner
                            )
                            drawRoundRect(
                                color = if (enabled) NordCapBorder else NordCapBorderDim,
                                topLeft = Offset.Zero,
                                size = capSize,
                                cornerRadius = capCorner,
                                style = capStroke
                            )
                            drawLine(
                                color = if (enabled) NordCapGroove else NordCapGrooveDim,
                                start = Offset(grooveInset, capHeight / 2f),
                                end = Offset(capWidth - grooveInset, capHeight / 2f),
                                strokeWidth = grooveStroke
                            )
                        }

                        // 3. Recessed OLED LED meter housing + 11 segments
                        drawRoundRect(
                            color = NordColors.Oled,
                            topLeft = Offset(ledBoxLeft, ledBoxTop),
                            size = ledBoxSize,
                            cornerRadius = ledBoxCorner
                        )
                        drawRoundRect(
                            color = NordOledBorder,
                            topLeft = Offset(ledBoxLeft, ledBoxTop),
                            size = ledBoxSize,
                            cornerRadius = ledBoxCorner,
                            style = borderStroke05
                        )

                        val exact = if (!enabled || clampedVal <= 0) 0f else (clampedVal / 127f) * segCount
                        val full = floor(exact).toInt()
                        val frac = exact - full
                        val startY = ledBoxTop + segPadV
                        for (rowIdx in 0 until segCount) {
                            val segNum = segCount - rowIdx // 11 at top .. 1 at bottom
                            val segColor = when {
                                segNum <= full -> NordLimeLed
                                segNum == full + 1 && frac > 0f -> {
                                    val op = ((0.45f + 0.55f * frac) * 100f).roundToInt() / 100f
                                    NordLimeLed.copy(alpha = op)
                                }
                                else -> NordLedOff
                            }
                            drawRoundRect(
                                color = segColor,
                                topLeft = Offset(segLeft, startY + rowIdx * (segHeight + segGap)),
                                size = segSize,
                                cornerRadius = segCorner
                            )
                        }
                    }
                }
        )

        // Layer letter (A / B / C)
        Text(
            text = layer,
            color = if (enabled) NordColors.TextPrimary else NordColors.TextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false
        )

        // Compact hardware ON button with circular green LED dot
        Surface(
            onClick = onToggle,
            color = if (enabled) NordOnBgActive else NordOnBgOff,
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(
                1.dp,
                if (enabled) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.14f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
                .height(26.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (enabled) NordLimeLed else NordDotOff)
                )
                Text(
                    text = "ON",
                    color = if (enabled) Color.White else NordColors.TextMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun NordOnButton(enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = if (enabled) NordOnBgActive else NordOnBgOff,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(
            1.dp,
            if (enabled) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.14f)
        ),
        modifier = Modifier.height(26.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (enabled) NordLimeLed else NordDotOff)
            )
            Text(
                text = "ON",
                color = if (enabled) Color.White else NordColors.TextMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun HardwarePillOption(
    label: String,
    selected: Boolean,
    dotColor: Color?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) NordOnBgActive else Color.Transparent,
        shape = CircleShape,
        modifier = modifier.height(30.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                color = if (selected) Color.White else NordColors.TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun HorizontalNordFader(
    value: Int,
    enabled: Boolean,
    accentColor: Color,
    onValueChange: (Int) -> Unit
) {
    val currentValue by rememberUpdatedState(value)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val ratio = (value.coerceIn(0, 127)) / 127f

    val gestureMod = if (enabled) {
        Modifier
            .pointerInput(enabled) {
                val capW = 14.dp.toPx()
                var lastEmitted = currentValue
                detectHorizontalDragGestures(
                    onDragStart = { lastEmitted = currentValue },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val usable = (size.width - capW).coerceAtLeast(1f)
                        val pos = (change.position.x - capW / 2f).coerceIn(0f, usable)
                        val r = (pos / usable).coerceIn(0f, 1f)
                        val next = (r * 127f).roundToInt()
                        if (next != lastEmitted) {
                            lastEmitted = next
                            latestOnValueChange(next)
                        }
                    }
                )
            }
            .pointerInput(enabled) {
                val capW = 14.dp.toPx()
                detectTapGestures { offset ->
                    val usable = (size.width - capW).coerceAtLeast(1f)
                    val pos = (offset.x - capW / 2f).coerceIn(0f, usable)
                    val r = (pos / usable).coerceIn(0f, 1f)
                    latestOnValueChange((r * 127f).roundToInt())
                }
            }
    } else {
        Modifier
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .then(gestureMod)
            .drawWithCache {
                val slotHeight = 5.dp.toPx()
                val slotTop = (size.height - slotHeight) / 2f
                val slotSize = Size(size.width, slotHeight)
                val slotCorner = CornerRadius(2.5.dp.toPx())
                val slotBorderStroke = Stroke(0.5.dp.toPx())

                val capWidth = 14.dp.toPx()
                val capHeight = 20.dp.toPx()
                val capTop = (size.height - capHeight) / 2f
                val capSize = Size(capWidth, capHeight)
                val capCorner = CornerRadius(2.5.dp.toPx())
                val capStroke = Stroke(0.8.dp.toPx())
                val grooveInset = 2.dp.toPx()
                val grooveStroke = 1.dp.toPx()
                val travel = (size.width - capWidth).coerceAtLeast(0f)
                val fillColor = accentColor.copy(alpha = 0.85f)
                val capBrushOn = Brush.horizontalGradient(NordCapColorsOn, startX = 0f, endX = capWidth)
                val capBrushOff = Brush.horizontalGradient(NordCapColorsOff, startX = 0f, endX = capWidth)

                onDrawBehind {
                    // Recessed slot
                    drawRoundRect(
                        color = NordSlotDark,
                        topLeft = Offset(0f, slotTop),
                        size = slotSize,
                        cornerRadius = slotCorner
                    )
                    if (enabled && ratio > 0f) {
                        drawRoundRect(
                            color = fillColor,
                            topLeft = Offset(0f, slotTop),
                            size = Size(size.width * ratio, slotHeight),
                            cornerRadius = slotCorner
                        )
                    }
                    drawRoundRect(
                        color = NordOledBorder,
                        topLeft = Offset(0f, slotTop),
                        size = slotSize,
                        cornerRadius = slotCorner,
                        style = slotBorderStroke
                    )

                    // Metallic vertical cap
                    val capLeft = travel * ratio
                    withTransform({ translate(left = capLeft, top = capTop) }) {
                        drawRoundRect(
                            brush = if (enabled) capBrushOn else capBrushOff,
                            topLeft = Offset.Zero,
                            size = capSize,
                            cornerRadius = capCorner
                        )
                        drawRoundRect(
                            color = if (enabled) NordCapBorder else NordCapBorderDim,
                            topLeft = Offset.Zero,
                            size = capSize,
                            cornerRadius = capCorner,
                            style = capStroke
                        )
                        drawLine(
                            color = if (enabled) NordCapGroove else NordCapGrooveDim,
                            start = Offset(capWidth / 2f, grooveInset),
                            end = Offset(capWidth / 2f, capHeight - grooveInset),
                            strokeWidth = grooveStroke
                        )
                    }
                }
            }
    ) {}
}

@Composable
private fun HardwarePresetCcCard(
    item: CcItem,
    title: String,
    kind: HwPresetKind,
    onUpdate: (CcItem) -> Unit,
    onDelete: () -> Unit,
    onHaptic: (HapticKind, Int, Int?) -> Unit
) {
    var advOpen by remember { mutableStateOf(false) }
    var nrpnInfoOpen by remember { mutableStateOf(false) }

    val accentColor = when (item.cc) {
        11 -> NordLimeLed
        1 -> NordColors.Blue
        110 -> NordOrangeLed
        117 -> NordColors.GreenLed
        else -> NordLimeLed
    }

    Surface(
        color = NordColors.BgElev,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, NordColors.BorderStrong)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (kind == HwPresetKind.PIANO_TIMBRE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Left edge: ON button + title + NRPN badge
                    Column(
                        modifier = Modifier.width(84.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        NordOnButton(enabled = item.enabled) {
                            onHaptic(HapticKind.TAP, 0, null)
                            onUpdate(item.copy(enabled = !item.enabled))
                        }
                        Text(
                            text = title,
                            color = NordColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = Color.White.copy(alpha = 0.04f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, NordColors.Border)
                        ) {
                            Text(
                                text = "NRPN ${item.nrpnMsb ?: 2}:${item.nrpnLsb ?: 41}",
                                color = NordColors.TextDim,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // Center: compact 2-column × 3-row OLED selector matching Nord panel order
                    Surface(
                        color = NordColors.Oled,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NordColors.Border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(4.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            PIANO_TIMBRE_NORD_ROWS.forEach { rowValues ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    rowValues.forEach { optVal ->
                                        val opt = PIANO_TIMBRE_BY_VALUE.getValue(optVal)
                                        val selected = item.value == opt.value
                                        val dotColor = when {
                                            !item.enabled || !selected -> NordDotOff
                                            opt.isDyno -> NordOrangeLed
                                            opt.value == 0 -> NordColors.TextPrimary
                                            else -> NordLimeLed
                                        }
                                        Surface(
                                            onClick = {
                                                onHaptic(HapticKind.TAP, 0, null)
                                                onUpdate(item.copy(enabled = true, value = opt.value))
                                            },
                                            color = if (selected) NordOnBgActive else Color.Transparent,
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(25.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(dotColor)
                                                )
                                                Text(
                                                    text = opt.label,
                                                    color = if (selected) Color.White else NordColors.TextMuted,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Right edge: Info / Advanced / Delete icons stacked vertically
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(onClick = { nrpnInfoOpen = !nrpnInfoOpen }, modifier = Modifier.size(26.dp)) {
                            Icon(
                                Icons.Rounded.Info,
                                contentDescription = "NRPN Info",
                                tint = if (nrpnInfoOpen) NordColors.Blue else NordColors.TextMuted,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        IconButton(onClick = { advOpen = !advOpen }, modifier = Modifier.size(26.dp)) {
                            Icon(
                                Icons.Rounded.MoreHoriz,
                                contentDescription = "Дополнительно",
                                tint = if (advOpen) NordColors.Blue else NordColors.TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(26.dp)) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Удалить CC",
                                tint = NordColors.RedDanger,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NordOnButton(enabled = item.enabled) {
                        onHaptic(HapticKind.TAP, 0, null)
                        onUpdate(item.copy(enabled = !item.enabled))
                    }
                    Text(
                        text = title,
                        color = NordColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        color = Color.White.copy(alpha = 0.04f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, NordColors.Border)
                    ) {
                        Text(
                            text = if (item.nrpnMsb != null && item.nrpnLsb != null) {
                                "NRPN ${item.nrpnMsb}:${item.nrpnLsb}"
                            } else {
                                "CC ${item.cc}"
                            },
                            color = NordColors.TextDim,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))

                    if (kind == HwPresetKind.COMPRESSOR) {
                        IconButton(onClick = { nrpnInfoOpen = !nrpnInfoOpen }, modifier = Modifier.size(28.dp)) {
                            Icon(
                                Icons.Rounded.Info,
                                contentDescription = "NRPN Info",
                                tint = if (nrpnInfoOpen) NordColors.Blue else NordColors.TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    IconButton(onClick = { advOpen = !advOpen }, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Rounded.MoreHoriz,
                            contentDescription = "Дополнительно",
                            tint = if (advOpen) NordColors.Blue else NordColors.TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Удалить CC",
                            tint = NordColors.RedDanger,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = nrpnInfoOpen && (kind == HwPresetKind.COMPRESSOR || kind == HwPresetKind.PIANO_TIMBRE),
                enter = NordAnimSpecs.PanelEnter,
                exit = NordAnimSpecs.PanelExit
            ) {
                Surface(color = NordColors.Oled, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = if (kind == HwPresetKind.PIANO_TIMBRE) {
                            "NRPN 2:41: выберите на синтезаторе Shift + MIDI → CC+NRPN. Для Grand/Upright доступны Выкл / Soft / Mid / Bright, для E.Piano также Dyno 1 / Dyno 2."
                        } else {
                            "NRPN: для Вкл/Выкл (2:96) и Fast (2:97) выберите на синтезаторе Shift + MIDI → CC+NRPN. Amount (CC 117) работает без NRPN."
                        },
                        color = NordColors.TextMuted,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            if (kind == HwPresetKind.PIANO_TIMBRE) {
                // Compact 2x3 selector is already rendered in the top 3-column row.
            } else if (kind == HwPresetKind.ROTARY) {
                val isFast = item.value >= 64
                Surface(
                    color = NordColors.Oled,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, NordColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        HardwarePillOption(
                            label = "Slow",
                            selected = !isFast,
                            dotColor = if (item.enabled && !isFast) NordLimeLed else NordDotOff,
                            modifier = Modifier.weight(1f)
                        ) {
                            onHaptic(HapticKind.TAP, 0, null)
                            onUpdate(item.copy(enabled = true, value = 0))
                        }
                        HardwarePillOption(
                            label = "Fast",
                            selected = isFast,
                            dotColor = if (item.enabled && isFast) NordColors.NordRedBright else NordDotOff,
                            modifier = Modifier.weight(1f)
                        ) {
                            onHaptic(HapticKind.TAP, 0, null)
                            onUpdate(item.copy(enabled = true, value = 127))
                        }
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        HorizontalNordFader(
                            value = item.value,
                            enabled = item.enabled,
                            accentColor = accentColor,
                            onValueChange = { nextVal ->
                                onHaptic(HapticKind.FADER, nextVal, item.value)
                                onUpdate(item.copy(enabled = true, value = nextVal))
                            }
                        )
                    }
                    Text(
                        text = if (item.enabled) "${item.value}" else "—",
                        color = if (item.enabled) Color(0xFFE4E7EC) else NordColors.TextDim,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.width(30.dp),
                        textAlign = TextAlign.End
                    )
                }
            }

            if (kind == HwPresetKind.COMPRESSOR) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("NRPN", color = NordColors.TextDim, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        Surface(
                            color = NordColors.Oled,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, NordColors.Border)
                        ) {
                            Row(modifier = Modifier.padding(2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                HardwarePillOption(
                                    label = "—",
                                    selected = item.compEnable == null,
                                    dotColor = null
                                ) {
                                    onHaptic(HapticKind.TAP, 0, null)
                                    onUpdate(item.copy(enabled = true, compEnable = null))
                                }
                                HardwarePillOption(
                                    label = "Вкл",
                                    selected = item.compEnable == true,
                                    dotColor = if (item.enabled && item.compEnable == true) NordLimeLed else NordDotOff
                                ) {
                                    onHaptic(HapticKind.TAP, 0, null)
                                    onUpdate(item.copy(enabled = true, compEnable = true))
                                }
                                HardwarePillOption(
                                    label = "Выкл",
                                    selected = item.compEnable == false,
                                    dotColor = if (item.enabled && item.compEnable == false) NordColors.NordRedBright else NordDotOff
                                ) {
                                    onHaptic(HapticKind.TAP, 0, null)
                                    onUpdate(item.copy(enabled = true, compEnable = false))
                                }
                            }
                        }
                    }

                    val isFast = item.compFast == true
                    Surface(
                        onClick = {
                            onHaptic(HapticKind.TAP, 0, null)
                            onUpdate(item.copy(enabled = true, compFast = !isFast))
                        },
                        color = if (item.enabled && isFast) NordOnBgActive else NordOnBgOff,
                        shape = CircleShape,
                        border = BorderStroke(
                            1.dp,
                            if (item.enabled && isFast) NordColors.Amber.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (item.enabled && isFast) NordColors.Amber else NordDotOff)
                            )
                            Text(
                                text = "Fast",
                                color = if (item.enabled && isFast) Color.White else NordColors.TextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = advOpen,
                enter = NordAnimSpecs.PanelEnter,
                exit = NordAnimSpecs.PanelExit
            ) {
                CcAdvancedFields(item = item, onUpdate = onUpdate)
            }
        }
    }
}

@Composable
private fun GenericCcRowCard(
    item: CcItem,
    onUpdate: (CcItem) -> Unit,
    onDelete: () -> Unit,
    onHaptic: (HapticKind, Int, Int?) -> Unit
) {
    var advOpen by remember { mutableStateOf(false) }

    Surface(
        color = NordColors.BgElev,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, NordColors.BorderStrong)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Row 1: ON + Label (full width!) + Advanced + Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NordOnButton(enabled = item.enabled) {
                    onHaptic(HapticKind.TAP, 0, null)
                    onUpdate(item.copy(enabled = !item.enabled))
                }
                NordTextField(
                    value = item.label,
                    onValueChange = { onUpdate(item.copy(label = it)) },
                    label = "Название",
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { advOpen = !advOpen }, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Rounded.MoreHoriz,
                        contentDescription = "Дополнительно",
                        tint = if (advOpen) NordColors.Blue else NordColors.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Удалить CC",
                        tint = NordColors.RedDanger,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Row 2: CC # + Horizontal Fader + Value
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NordTextField(
                    value = item.cc.toString(),
                    onValueChange = { txt ->
                        val v = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 127) ?: 0
                        onUpdate(item.copy(cc = v))
                    },
                    label = "CC #",
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(82.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    HorizontalNordFader(
                        value = item.value,
                        enabled = item.enabled,
                        accentColor = NordColors.NordRedBright,
                        onValueChange = { nextVal ->
                            onHaptic(HapticKind.FADER, nextVal, item.value)
                            onUpdate(item.copy(enabled = true, value = nextVal))
                        }
                    )
                }
                NordTextField(
                    value = item.value.toString(),
                    onValueChange = { txt ->
                        val v = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 127) ?: 0
                        onUpdate(item.copy(value = v))
                    },
                    label = "Val",
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(82.dp)
                )
            }

            AnimatedVisibility(
                visible = advOpen,
                enter = NordAnimSpecs.PanelEnter,
                exit = NordAnimSpecs.PanelExit
            ) {
                CcAdvancedFields(item = item, onUpdate = onUpdate)
            }
        }
    }
}

@Composable
private fun CcAdvancedFields(
    item: CcItem,
    onUpdate: (CcItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HorizontalDivider(color = NordColors.Border)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NordTextField(
                value = item.channel?.toString() ?: "",
                onValueChange = { txt ->
                    val ch = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 16)
                    onUpdate(item.copy(channel = ch))
                },
                label = "Канал",
                placeholder = "глоб.",
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            NordTextField(
                value = item.delayMs.toString(),
                onValueChange = { txt ->
                    val d = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 10000) ?: 0
                    onUpdate(item.copy(delayMs = d))
                },
                label = "Задержка, мс",
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
    }
}
