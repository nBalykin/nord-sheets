package com.nordsheets.stage4.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nordsheets.stage4.midi.HwPresetKind
import com.nordsheets.stage4.midi.LayerFaderDef
import com.nordsheets.stage4.midi.NordMidiConstants
import com.nordsheets.stage4.midi.NordMidiMapper
import com.nordsheets.stage4.model.CcItem
import com.nordsheets.stage4.model.DemoData
import com.nordsheets.stage4.ui.HapticKind
import com.nordsheets.stage4.ui.theme.NordColors
import kotlin.math.roundToInt

// Authentic Nord Stage 4 hardware monochrome + LED colors (matching index.html .ns4-mixer)
private val NordLimeLed = Color(0xFFA3E635)
private val NordOrangeLed = Color(0xFFF97316)
private val NordLedOff = Color(0xFF23262C)
private val NordDotOff = Color(0xFF373B43)
private val NordSlotDark = Color(0xFF08090B)
private val NordSectionHeaderBg = Color(0xFF2B2E34)
private val NordOnBgOff = Color(0xFF22252B)
private val NordOnBgActive = Color(0xFF30343D)
private val NordCapBorder = Color(0xFFD9DCE2)
private val NordCapGroove = Color(0xFF2F333B)
private val NordCapVerticalBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFFC2C6CE), Color(0xFF9297A1), Color(0xFF6E737D))
)
private val NordCapHorizontalBrush = Brush.horizontalGradient(
    colors = listOf(Color(0xFFC2C6CE), Color(0xFF9297A1), Color(0xFF6E737D))
)

private data class QuickCcPreset(
    val cc: Int,
    val defaultValue: Int,
    val label: String,
    val chipText: String
)

private val NORD_QUICK_PRESETS = listOf(
    QuickCcPreset(11, 127, "Control Pedal", "Pedal"),
    QuickCcPreset(108, 0, "Rotary Speed", "Rotary Slow"),
    QuickCcPreset(108, 127, "Rotary Speed", "Rotary Fast"),
    QuickCcPreset(1, 127, "Mod Wheel", "Mod Wheel"),
    QuickCcPreset(110, 80, "Rotary Drive", "Rotary Drive"),
    QuickCcPreset(117, 64, "Compressor Amount", "Compressor")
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
    fun findCc(ccNum: Int): CcItem? = ccList.firstOrNull { it.cc == ccNum }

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
        val organDefs = remember { NordMidiConstants.LAYER_FADERS.filter { it.section == "ORGAN" } }
        val pianoDefs = remember { NordMidiConstants.LAYER_FADERS.filter { it.section == "PIANO" } }
        val synthDefs = remember { NordMidiConstants.LAYER_FADERS.filter { it.section == "SYNTH" } }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            NordMixerSectionBox(
                title = "ORGAN",
                defs = organDefs,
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
                defs = pianoDefs,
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
                defs = synthDefs,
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
        val sceneItem = findCc(NordMidiConstants.LAYER_SCENE_CC)
        val sceneActive = sceneItem?.enabled == true
        val isScene2 = sceneActive && (sceneItem?.value ?: 0) >= 64
        val isScene1 = sceneActive && !isScene2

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
                            onHaptic(HapticKind.TAP, 0, null)
                            upsertCc(NordMidiConstants.LAYER_SCENE_CC, "Layer Scene") { existing ->
                                (existing ?: CcItem(cc = 8, value = 0, label = "Layer Scene")).copy(enabled = false)
                            }
                        }
                        HardwarePillOption(
                            label = "Scene I",
                            selected = isScene1,
                            dotColor = if (isScene1) NordLimeLed else NordDotOff
                        ) {
                            onHaptic(HapticKind.TAP, 0, null)
                            upsertCc(NordMidiConstants.LAYER_SCENE_CC, "Layer Scene") { existing ->
                                (existing ?: CcItem(cc = 8, label = "Layer Scene")).copy(enabled = true, value = 0)
                            }
                        }
                        HardwarePillOption(
                            label = "Scene II",
                            selected = isScene2,
                            dotColor = if (isScene2) NordColors.NordRedBright else NordDotOff
                        ) {
                            onHaptic(HapticKind.TAP, 0, null)
                            upsertCc(NordMidiConstants.LAYER_SCENE_CC, "Layer Scene") { existing ->
                                (existing ?: CcItem(cc = 8, label = "Layer Scene")).copy(enabled = true, value = 127)
                            }
                        }
                    }
                }
            }
        }

        // 4. Collapsible Quick CC Presets (toggled from section header "Пресеты ▾")
        AnimatedVisibility(visible = presetsOpen) {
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
                        text = "Быстрые CC Nord Stage 4:",
                        color = NordColors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NORD_QUICK_PRESETS.forEach { preset ->
                            val existing = findCc(preset.cc)
                            val isActiveMatch = existing != null && existing.enabled && (
                                preset.cc != 108 ||
                                    (preset.defaultValue >= 64 && existing.value >= 64) ||
                                    (preset.defaultValue < 64 && existing.value < 64)
                                )
                            Surface(
                                onClick = {
                                    onHaptic(HapticKind.TAP, 0, null)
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
        val extraCCs = ccList.filter { item ->
            item.cc != NordMidiConstants.MAIN_VOLUME_CC &&
                item.cc != NordMidiConstants.LAYER_SCENE_CC &&
                item.cc !in NordMidiConstants.LAYER_FADER_CC_SET
        }

        if (extraCCs.isNotEmpty()) {
            HorizontalDivider(color = NordColors.Border)
            Text(
                text = "Другие CC-команды",
                color = NordColors.TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            extraCCs.forEach { item ->
                val hwDef = NordMidiConstants.HW_PRESET_CC_MAP[item.cc]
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

@Composable
private fun NordMixerSectionBox(
    title: String,
    defs: List<LayerFaderDef>,
    findCc: (Int) -> CcItem?,
    onToggle: (LayerFaderDef) -> Unit,
    onValueChange: (LayerFaderDef, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = NordColors.BgElev,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, NordColors.BorderStrong),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Hardware section title strip (ORGAN / PIANO / SYNTH)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NordSectionHeaderBg)
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    color = Color(0xFFE4E7EC),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    softWrap = false
                )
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
    val segments = NordMidiMapper.computeLedSegments(value, enabled)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val density = LocalDensity.current

    var trackHeightPx by remember { mutableIntStateOf(1) }
    val capHeightDp = 14.dp
    val capHeightPx = with(density) { capHeightDp.toPx() }
    val ratio = (value.coerceIn(0, 127)) / 127f

    val dragModifier = if (enabled) {
        Modifier
            .pointerInput(enabled) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    val usable = (trackHeightPx - capHeightPx).coerceAtLeast(1f)
                    val pos = (change.position.y - capHeightPx / 2f).coerceIn(0f, usable)
                    val r = (1f - (pos / usable)).coerceIn(0f, 1f)
                    latestOnValueChange((r * 127f).roundToInt())
                }
            }
            .pointerInput(enabled) {
                detectTapGestures { offset ->
                    val usable = (trackHeightPx - capHeightPx).coerceAtLeast(1f)
                    val pos = (offset.y - capHeightPx / 2f).coerceIn(0f, usable)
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

        // Body: LEFT = physical vertical fader track + cap, RIGHT = separate 11-LED column
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .onSizeChanged { trackHeightPx = it.height }
                .then(dragModifier),
            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Physical fader slot + metallic cap
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .fillMaxHeight(),
                contentAlignment = Alignment.TopCenter
            ) {
                // Recessed slot
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(4.dp)
                        .height(106.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(NordSlotDark)
                        .border(0.5.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(2.dp))
                )

                // Metallic rectangular fader cap with horizontal center groove
                val travelPx = (trackHeightPx - capHeightPx).coerceAtLeast(0f)
                val offsetY = ((1f - ratio) * travelPx).roundToInt()
                Box(
                    modifier = Modifier
                        .offset { IntOffset(0, offsetY) }
                        .width(18.dp)
                        .height(capHeightDp)
                        .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(NordCapVerticalBrush)
                        .border(0.8.dp, NordCapBorder, RoundedCornerShape(2.5.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp)
                            .height(1.dp)
                            .background(NordCapGroove)
                    )
                }
            }

            // Right: Separate 11-segment LED meter bar
            Box(
                modifier = Modifier
                    .height(110.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(NordColors.Oled)
                    .border(0.5.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 2.dp, vertical = 2.5.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (idx in (NordMidiConstants.LED_SEGMENTS - 1) downTo 0) {
                        val seg = segments[idx]
                        Box(
                            modifier = Modifier
                                .width(7.dp)
                                .weight(1f)
                                .clip(RoundedCornerShape(1.dp))
                                .background(
                                    if (seg.lit) NordLimeLed.copy(alpha = seg.opacity)
                                    else NordLedOff
                                )
                        )
                    }
                }
            }
        }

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
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    var widthPx by remember { mutableIntStateOf(1) }
    val ratio = (value.coerceIn(0, 127)) / 127f
    val capWidthDp = 14.dp
    val capHeightDp = 20.dp
    val capWidthPx = with(LocalDensity.current) { capWidthDp.toPx() }

    val gestureMod = if (enabled) {
        Modifier
            .pointerInput(enabled) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val usable = (widthPx - capWidthPx).coerceAtLeast(1f)
                    val pos = (change.position.x - capWidthPx / 2f).coerceIn(0f, usable)
                    val r = (pos / usable).coerceIn(0f, 1f)
                    latestOnValueChange((r * 127f).roundToInt())
                }
            }
            .pointerInput(enabled) {
                detectTapGestures { offset ->
                    val usable = (widthPx - capWidthPx).coerceAtLeast(1f)
                    val pos = (offset.x - capWidthPx / 2f).coerceIn(0f, usable)
                    val r = (pos / usable).coerceIn(0f, 1f)
                    latestOnValueChange((r * 127f).roundToInt())
                }
            }
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .onSizeChanged { widthPx = it.width }
            .then(gestureMod),
        contentAlignment = Alignment.CenterStart
    ) {
        // Recessed horizontal slot
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(2.5.dp))
                .background(NordSlotDark)
                .border(0.5.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(2.5.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (enabled) ratio else 0f)
                    .fillMaxHeight()
                    .background(accentColor.copy(alpha = 0.85f))
            )
        }

        // Metallic vertical rectangular fader cap with center vertical groove
        val travel = (widthPx - capWidthPx).coerceAtLeast(0f)
        Box(
            modifier = Modifier
                .offset { IntOffset((travel * ratio).roundToInt(), 0) }
                .width(capWidthDp)
                .height(capHeightDp)
                .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
                .clip(RoundedCornerShape(2.5.dp))
                .background(NordCapHorizontalBrush)
                .border(0.8.dp, NordCapBorder, RoundedCornerShape(2.5.dp)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 2.dp)
                    .width(1.dp)
                    .background(NordCapGroove)
            )
        }
    }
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
                        text = "CC ${item.cc}",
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

            AnimatedVisibility(visible = nrpnInfoOpen && kind == HwPresetKind.COMPRESSOR) {
                Surface(color = NordColors.Oled, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = "NRPN (Nord Stage 4): для Вкл/Выкл (2:96) и Fast (2:97) откройте на синтезаторе Shift + MIDI → CC/NRPN → CC+NRPN. Ползунок Amount (CC 117) работает и без NRPN.",
                        color = NordColors.TextMuted,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            if (kind == HwPresetKind.ROTARY) {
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

            AnimatedVisibility(visible = advOpen) {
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
                OutlinedTextField(
                    value = item.label,
                    onValueChange = { onUpdate(item.copy(label = it)) },
                    label = { Text("Метка CC", maxLines = 1) },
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
                OutlinedTextField(
                    value = item.cc.toString(),
                    onValueChange = { txt ->
                        val v = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 127) ?: 0
                        onUpdate(item.copy(cc = v))
                    },
                    label = { Text("CC #") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(78.dp)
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
                OutlinedTextField(
                    value = item.value.toString(),
                    onValueChange = { txt ->
                        val v = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 127) ?: 0
                        onUpdate(item.copy(value = v))
                    },
                    label = { Text("Val") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(78.dp)
                )
            }

            AnimatedVisibility(visible = advOpen) {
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
            OutlinedTextField(
                value = item.channel?.toString() ?: "",
                onValueChange = { txt ->
                    val ch = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 16)
                    onUpdate(item.copy(channel = ch))
                },
                label = { Text("Канал (пусто = глоб.)", maxLines = 1) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = item.delayMs.toString(),
                onValueChange = { txt ->
                    val d = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 10000) ?: 0
                    onUpdate(item.copy(delayMs = d))
                },
                label = { Text("Задержка (мс)", maxLines = 1) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
    }
}
