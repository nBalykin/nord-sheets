package com.nordsheets.stage4.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nordsheets.stage4.midi.HwPresetKind
import com.nordsheets.stage4.midi.NordMidiConstants
import com.nordsheets.stage4.midi.NordMidiMapper
import com.nordsheets.stage4.model.CcItem
import com.nordsheets.stage4.model.DemoData
import com.nordsheets.stage4.ui.HapticKind
import com.nordsheets.stage4.ui.theme.NordColors
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Ns4MixerSection(
    ccList: List<CcItem>,
    onCcListChange: (List<CcItem>) -> Unit,
    onHaptic: (HapticKind, Int, Int?) -> Unit
) {
    var presetsOpen by remember { mutableStateOf(false) }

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

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Main Volume (CC 7)
        val mainVolItem = findCc(NordMidiConstants.MAIN_VOLUME_CC)
        val mainVolEnabled = mainVolItem?.enabled == true
        val mainVolVal = mainVolItem?.value ?: 127

        Surface(
            color = NordColors.BgElev,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, if (mainVolEnabled) NordColors.GreenLed.copy(alpha = 0.4f) else NordColors.Border)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OnTogglePill(
                        enabled = mainVolEnabled,
                        onClick = {
                            onHaptic(HapticKind.TAP, 0, null)
                            upsertCc(NordMidiConstants.MAIN_VOLUME_CC, "Main Volume") { existing ->
                                existing?.copy(enabled = !existing.enabled)
                                    ?: CcItem(enabled = true, cc = 7, value = 127, label = "Main Volume")
                            }
                        }
                    )
                    Text("Main Vol", color = NordColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("CC 7", color = NordColors.TextDim, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (mainVolEnabled) "$mainVolVal" else "—",
                        color = if (mainVolEnabled) NordColors.GreenLed else NordColors.TextDim,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                HorizontalHardwareFader(
                    value = mainVolVal,
                    enabled = mainVolEnabled,
                    accentColor = NordColors.GreenLed,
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
        }

        // 2. 7 Vertical Layer Faders (ORGAN A/B, PIANO A/B, SYNTH A/B/C)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            NordMidiConstants.LAYER_FADERS.forEach { def ->
                val item = findCc(def.cc)
                val isOn = item?.enabled == true
                val value = item?.value ?: 100
                VerticalLedLayerFader(
                    section = def.section,
                    layer = def.layer,
                    value = value,
                    enabled = isOn,
                    onToggle = {
                        onHaptic(HapticKind.TAP, 0, null)
                        upsertCc(def.cc, def.label) { existing ->
                            existing?.copy(enabled = !existing.enabled)
                                ?: CcItem(enabled = true, cc = def.cc, value = 100, label = def.label)
                        }
                    },
                    onValueChange = { nextVal ->
                        val prev = item?.value ?: 100
                        onHaptic(HapticKind.FADER, nextVal, prev)
                        upsertCc(def.cc, def.label) { existing ->
                            (existing ?: CcItem(enabled = true, cc = def.cc, label = def.label)).copy(
                                enabled = true,
                                value = nextVal
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. Layer Scene (CC 8)
        val sceneItem = findCc(NordMidiConstants.LAYER_SCENE_CC)
        val sceneActive = sceneItem?.enabled == true
        val isScene2 = sceneActive && (sceneItem?.value ?: 0) >= 64
        val isScene1 = sceneActive && !isScene2

        Surface(
            color = NordColors.BgElev,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, NordColors.Border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Layer Scene", color = NordColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("CC 8", color = NordColors.TextDim, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SceneSwitchChip("Выкл", !sceneActive) {
                        onHaptic(HapticKind.TAP, 0, null)
                        upsertCc(NordMidiConstants.LAYER_SCENE_CC, "Layer Scene") { existing ->
                            (existing ?: CcItem(cc = 8, value = 0, label = "Layer Scene")).copy(enabled = false)
                        }
                    }
                    SceneSwitchChip("Scene I", isScene1) {
                        onHaptic(HapticKind.TAP, 0, null)
                        upsertCc(NordMidiConstants.LAYER_SCENE_CC, "Layer Scene") { existing ->
                            (existing ?: CcItem(cc = 8, label = "Layer Scene")).copy(enabled = true, value = 0)
                        }
                    }
                    SceneSwitchChip("Scene II", isScene2) {
                        onHaptic(HapticKind.TAP, 0, null)
                        upsertCc(NordMidiConstants.LAYER_SCENE_CC, "Layer Scene") { existing ->
                            (existing ?: CcItem(cc = 8, label = "Layer Scene")).copy(enabled = true, value = 127)
                        }
                    }
                }
            }
        }

        // 4. Hardware Preset Widgets & Generic Extra CCs
        val extraCCs = ccList.filter { item ->
            item.cc != NordMidiConstants.MAIN_VOLUME_CC &&
                item.cc != NordMidiConstants.LAYER_SCENE_CC &&
                item.cc !in NordMidiConstants.LAYER_FADER_CC_SET
        }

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
                    onDelete = { removeById(item.id) }
                )
            }
        }

        // 5. Presets Toggle & Add Custom CC
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { presetsOpen = !presetsOpen },
                modifier = Modifier.weight(1f)
            ) {
                Text(if (presetsOpen) "Пресеты ▴" else "Пресеты ▾", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = {
                    onCcListChange(
                        ccList + CcItem(
                            id = DemoData.uid("cc"),
                            enabled = true,
                            cc = 10,
                            value = 64,
                            label = "Pan"
                        )
                    )
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Свой CC", fontSize = 12.sp)
            }
        }

        AnimatedVisibility(visible = presetsOpen) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val quickPresets = listOf(
                    Triple(11, 100, "Pedal"),
                    Triple(108, 127, "Rotary"),
                    Triple(110, 64, "Rotary Drive"),
                    Triple(1, 64, "Mod Wheel"),
                    Triple(117, 64, "Compressor"),
                    Triple(64, 127, "Sustain"),
                    Triple(10, 64, "Pan"),
                    Triple(12, 64, "Octave Shift")
                )
                quickPresets.forEach { (ccNum, defVal, label) ->
                    Surface(
                        onClick = {
                            onHaptic(HapticKind.TAP, 0, null)
                            if (ccList.none { it.cc == ccNum }) {
                                onCcListChange(
                                    ccList + CcItem(
                                        id = DemoData.uid("cc"),
                                        enabled = true,
                                        cc = ccNum,
                                        value = defVal,
                                        label = label
                                    )
                                )
                            }
                            presetsOpen = false
                        },
                        color = NordColors.CardHover,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, NordColors.BorderStrong)
                    ) {
                        Text(
                            text = "$label (CC $ccNum)",
                            color = NordColors.TextPrimary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnTogglePill(enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = if (enabled) NordColors.GreenBg else NordColors.CardHover,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, if (enabled) NordColors.GreenLed else NordColors.Border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (enabled) NordColors.GreenLed else NordColors.TextDim)
            )
            Text(
                text = "ON",
                color = if (enabled) NordColors.GreenLed else NordColors.TextDim,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun SceneSwitchChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = if (selected) NordColors.NordRedTonal else NordColors.CardHover,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (selected) NordColors.NordRedBright else NordColors.Border)
    ) {
        Text(
            text = label,
            color = if (selected) NordColors.NordRedOnTonal else NordColors.TextMuted,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun VerticalLedLayerFader(
    section: String,
    layer: String,
    value: Int,
    enabled: Boolean,
    onToggle: () -> Unit,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val segments = NordMidiMapper.computeLedSegments(value, enabled)
    var trackHeightPx by remember { mutableIntStateOf(1) }

    val dragModifier = if (enabled) {
        Modifier.pointerInput(enabled) {
            detectVerticalDragGestures(
                onVerticalDrag = { change, _ ->
                    change.consume()
                    val h = trackHeightPx.coerceAtLeast(1).toFloat()
                    val ratio = (1f - (change.position.y / h)).coerceIn(0f, 1f)
                    onValueChange((ratio * 127f).roundToInt())
                }
            )
        }.pointerInput(enabled) {
            detectTapGestures { offset ->
                val h = trackHeightPx.coerceAtLeast(1).toFloat()
                val ratio = (1f - (offset.y / h)).coerceIn(0f, 1f)
                onValueChange((ratio * 127f).roundToInt())
            }
        }
    } else {
        // When OFF, no drag gesture attached so vertical scrolling is never blocked!
        Modifier
    }

    Surface(
        color = NordColors.Oled,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (enabled) NordColors.GreenLed.copy(alpha = 0.45f) else NordColors.Border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = section.take(3),
                color = NordColors.TextDim,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = layer,
                color = if (enabled) NordColors.TextPrimary else NordColors.TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )

            // 11 LED segments (top = 11, bottom = 1)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .onSizeChanged { trackHeightPx = it.height }
                    .then(dragModifier)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxHeight().fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                ) {
                    for (idx in (NordMidiConstants.LED_SEGMENTS - 1) downTo 0) {
                        val seg = segments[idx]
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (seg.lit) NordColors.GreenLed.copy(alpha = seg.opacity)
                                    else Color(0xFF1A1D22)
                                )
                        )
                    }
                }
            }

            Text(
                text = if (enabled) "$value" else "—",
                color = if (enabled) NordColors.GreenLed else NordColors.TextDim,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )

            Surface(
                onClick = onToggle,
                color = if (enabled) NordColors.GreenBg else NordColors.CardHover,
                shape = RoundedCornerShape(5.dp),
                border = BorderStroke(1.dp, if (enabled) NordColors.GreenLed else NordColors.Border)
            ) {
                Text(
                    text = "ON",
                    color = if (enabled) NordColors.GreenLed else NordColors.TextDim,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun HorizontalHardwareFader(
    value: Int,
    enabled: Boolean,
    accentColor: Color,
    onValueChange: (Int) -> Unit
) {
    var widthPx by remember { mutableIntStateOf(1) }
    val ratio = (value.coerceIn(0, 127)) / 127f
    val capSizeDp = 18.dp
    val capSizePx = with(LocalDensity.current) { capSizeDp.toPx() }

    val gestureMod = if (enabled) {
        Modifier
            .pointerInput(enabled) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val w = widthPx.coerceAtLeast(1).toFloat()
                    val r = (change.position.x / w).coerceIn(0f, 1f)
                    onValueChange((r * 127f).roundToInt())
                }
            }
            .pointerInput(enabled) {
                detectTapGestures { offset ->
                    val w = widthPx.coerceAtLeast(1).toFloat()
                    val r = (offset.x / w).coerceIn(0f, 1f)
                    onValueChange((r * 127f).roundToInt())
                }
            }
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .onSizeChanged { widthPx = it.width }
            .then(gestureMod),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(NordColors.Oled)
                .border(1.dp, NordColors.Border, RoundedCornerShape(4.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (enabled) ratio else 0f)
                    .fillMaxHeight()
                    .background(accentColor.copy(alpha = 0.75f))
            )
        }
        val travel = (widthPx - capSizePx).coerceAtLeast(0f)
        Box(
            modifier = Modifier
                .offset { IntOffset((travel * ratio).roundToInt(), 0) }
                .size(capSizeDp)
                .clip(CircleShape)
                .background(if (enabled) NordColors.TextPrimary else NordColors.SurfaceHighest)
                .border(2.dp, if (enabled) accentColor else NordColors.BorderStrong, CircleShape)
        )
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

    Surface(
        color = NordColors.BgElev,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (item.enabled) NordColors.Blue.copy(alpha = 0.45f) else NordColors.Border)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OnTogglePill(enabled = item.enabled) {
                    onHaptic(HapticKind.TAP, 0, null)
                    onUpdate(item.copy(enabled = !item.enabled))
                }
                Text(title, color = NordColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("CC ${item.cc}", color = NordColors.TextDim, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                Spacer(Modifier.weight(1f))

                if (kind == HwPresetKind.COMPRESSOR) {
                    IconButton(onClick = { nrpnInfoOpen = !nrpnInfoOpen }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Info, contentDescription = "NRPN Info", tint = if (nrpnInfoOpen) NordColors.Blue else NordColors.TextMuted, modifier = Modifier.size(16.dp))
                    }
                }
                IconButton(onClick = { advOpen = !advOpen }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.MoreHoriz, contentDescription = "Дополнительно", tint = if (advOpen) NordColors.Blue else NordColors.TextMuted, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Удалить CC", tint = NordColors.RedDanger, modifier = Modifier.size(16.dp))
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SceneSwitchChip("Slow", item.enabled && !isFast) {
                        onHaptic(HapticKind.TAP, 0, null)
                        onUpdate(item.copy(enabled = true, value = 0))
                    }
                    SceneSwitchChip("Fast", item.enabled && isFast) {
                        onHaptic(HapticKind.TAP, 0, null)
                        onUpdate(item.copy(enabled = true, value = 127))
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        HorizontalHardwareFader(
                            value = item.value,
                            enabled = item.enabled,
                            accentColor = NordColors.Blue,
                            onValueChange = { nextVal ->
                                onHaptic(HapticKind.FADER, nextVal, item.value)
                                onUpdate(item.copy(enabled = true, value = nextVal))
                            }
                        )
                    }
                    Text(
                        text = if (item.enabled) "${item.value}" else "—",
                        color = if (item.enabled) NordColors.Blue else NordColors.TextDim,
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
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("NRPN", color = NordColors.TextDim, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        SceneSwitchChip("—", item.compEnable == null) {
                            onUpdate(item.copy(enabled = true, compEnable = null))
                        }
                        SceneSwitchChip("Вкл", item.compEnable == true) {
                            onUpdate(item.copy(enabled = true, compEnable = true))
                        }
                        SceneSwitchChip("Выкл", item.compEnable == false) {
                            onUpdate(item.copy(enabled = true, compEnable = false))
                        }
                    }
                    SceneSwitchChip("Fast", item.compFast == true) {
                        onUpdate(item.copy(enabled = true, compFast = item.compFast != true))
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
    onDelete: () -> Unit
) {
    var advOpen by remember { mutableStateOf(false) }

    Surface(
        color = NordColors.BgElev,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, NordColors.Border)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OnTogglePill(enabled = item.enabled) {
                    onUpdate(item.copy(enabled = !item.enabled))
                }
                OutlinedTextField(
                    value = item.cc.toString(),
                    onValueChange = { txt ->
                        val v = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 127) ?: 0
                        onUpdate(item.copy(cc = v))
                    },
                    label = { Text("CC") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(72.dp)
                )
                OutlinedTextField(
                    value = item.value.toString(),
                    onValueChange = { txt ->
                        val v = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 127) ?: 0
                        onUpdate(item.copy(value = v))
                    },
                    label = { Text("Val") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(76.dp)
                )
                OutlinedTextField(
                    value = item.label,
                    onValueChange = { onUpdate(item.copy(label = it)) },
                    label = { Text("Метка") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { advOpen = !advOpen }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.MoreHoriz, contentDescription = null, tint = NordColors.TextMuted)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = NordColors.RedDanger)
                }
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
                label = { Text("Канал (пусто = глобальный)") },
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
                label = { Text("Задержка (мс)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
    }
}
