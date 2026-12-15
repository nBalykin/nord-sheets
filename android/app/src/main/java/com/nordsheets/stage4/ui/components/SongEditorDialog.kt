package com.nordsheets.stage4.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nordsheets.stage4.midi.NordMidiMapper
import com.nordsheets.stage4.model.AppSettings
import com.nordsheets.stage4.model.CcItem
import com.nordsheets.stage4.model.DemoData
import com.nordsheets.stage4.model.Song
import com.nordsheets.stage4.ui.HapticKind
import com.nordsheets.stage4.ui.theme.NordColors
import kotlinx.coroutines.launch

private val PATCH_CALC_ROWS = listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, -1))
private val PATCH_BANK_ROWS = listOf(listOf("A", "B", "C", "D"), listOf("E", "F", "G", "H"))
private val PATCH_MODE_OPTIONS = listOf("Программа", "Live", "Ручной")
private val PATCH_ORDER_OPTIONS = listOf("PC → CC", "CC → PC")

@Composable
fun SongEditorDialog(
    song: Song,
    isNew: Boolean,
    settings: AppSettings,
    onUpdateDraft: ((Song) -> Song) -> Unit,
    onRememberLastBank: (String) -> Unit,
    onImportAttachment: suspend (Uri) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onOpenChartImport: () -> Unit,
    onTestMidi: (Song) -> Unit,
    onCancel: () -> Unit,
    onSave: (Song) -> Unit,
    onHaptic: (HapticKind, Int, Int?) -> Unit
) {
    val scope = rememberCoroutineScope()
    var calcPendingPage by remember(song.id) { mutableStateOf<Int?>(null) }
    var bankPickerOpen by remember(song.id) { mutableStateOf(false) }
    var midiInfoOpen by remember { mutableStateOf(false) }
    var progAdvancedOpen by remember { mutableStateOf(false) }
    var ccPresetsOpen by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch { onImportAttachment(uri) }
        }
    }

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            color = NordColors.Bg,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Header
                Surface(color = NordColors.BgElev) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isNew) "Новая песня" else song.title.ifBlank { "Песня" },
                            color = NordColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onCancel) {
                            Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = NordColors.TextMuted)
                        }
                    }
                }
                HorizontalDivider(color = NordColors.Border)

                // 4 Island Cards Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Card 1: О песне
                    IslandCard(title = "О песне") {
                        NordTextField(
                            value = song.title,
                            onValueChange = { v -> onUpdateDraft { it.copy(title = v) } },
                            label = "Название",
                            placeholder = "Название песни",
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NordTextField(
                                value = song.key,
                                onValueChange = { v -> onUpdateDraft { it.copy(key = v) } },
                                label = "Тональность",
                                placeholder = "Am",
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            NordTextField(
                                value = song.bpm,
                                onValueChange = { v -> onUpdateDraft { it.copy(bpm = v) } },
                                label = "BPM",
                                placeholder = "120",
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        NordTextField(
                            value = song.note,
                            onValueChange = { v -> onUpdateDraft { it.copy(note = v) } },
                            label = "Заметка для сцены",
                            placeholder = "Интро",
                            singleLine = false,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Card 2: Патч
                    IslandCard(
                        title = "Патч",
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Вкл", color = NordColors.TextMuted, fontSize = 12.sp)
                                Switch(
                                    checked = song.program.enabled,
                                    onCheckedChange = { en ->
                                        onUpdateDraft { it.copy(program = it.program.copy(enabled = en)) }
                                    }
                                )
                            }
                        }
                    ) {
                        AnimatedVisibility(
                            visible = song.program.enabled,
                            enter = NordAnimSpecs.PanelEnter,
                            exit = NordAnimSpecs.PanelExit
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                val modeIndex = when (song.program.mode) {
                                    "nord_live" -> 1
                                    "raw" -> 2
                                    else -> 0
                                }
                                NordSegmentedControl(
                                    options = PATCH_MODE_OPTIONS,
                                    selectedIndex = modeIndex,
                                    onSelect = { idx ->
                                        onHaptic(HapticKind.TAP, 0, null)
                                        val nextMode = when (idx) {
                                            1 -> "nord_live"
                                            2 -> "raw"
                                            else -> "nord_program"
                                        }
                                        onUpdateDraft { it.copy(program = it.program.copy(mode = nextMode)) }
                                    }
                                )

                                when (song.program.mode) {
                                    "nord_program" -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            // Left: Bank selector + OLED Patch Display (matches 3-row keypad height 150.dp)
                                            Column(
                                                modifier = Modifier
                                                    .width(114.dp)
                                                    .height(150.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    onClick = {
                                                        onHaptic(HapticKind.TAP, 0, null)
                                                        bankPickerOpen = !bankPickerOpen
                                                    },
                                                    color = if (bankPickerOpen) NordColors.CardHover else NordColors.BgElev,
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (bankPickerOpen) NordColors.NordRedBright.copy(alpha = 0.65f) else NordColors.BorderStrong
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(46.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(horizontal = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = "БАНК",
                                                            color = NordColors.TextDim,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            letterSpacing = 0.6.sp
                                                        )
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Text(
                                                                text = song.program.bank,
                                                                color = NordColors.TextPrimary,
                                                                fontSize = 17.sp,
                                                                fontWeight = FontWeight.ExtraBold
                                                            )
                                                            Text(
                                                                text = if (bankPickerOpen) "▴" else "▾",
                                                                color = NordColors.TextMuted,
                                                                fontSize = 11.sp
                                                            )
                                                        }
                                                    }
                                                }

                                                Surface(
                                                    color = NordColors.Oled,
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (calcPendingPage != null) NordColors.Amber.copy(alpha = 0.55f) else NordColors.Border
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxWidth()
                                                ) {
                                                    val displayStr = if (calcPendingPage != null) {
                                                        "${song.program.bank} ${calcPendingPage}_"
                                                    } else {
                                                        "${song.program.bank} ${song.program.page}${song.program.slot}"
                                                    }
                                                    Column(
                                                        modifier = Modifier.fillMaxSize(),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.Center
                                                    ) {
                                                        Text(
                                                            text = "ПАТЧ",
                                                            color = NordColors.TextDim,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            letterSpacing = 1.sp
                                                        )
                                                        Spacer(Modifier.height(2.dp))
                                                        Text(
                                                            text = displayStr,
                                                            color = if (calcPendingPage != null) Color(0xFFFDE68A) else NordColors.TextPrimary,
                                                            fontFamily = FontFamily.Monospace,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 22.sp,
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }

                                            // Right: Wide 3x3 calculator (1-8 + Backspace)
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                PATCH_CALC_ROWS.forEach { row ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        row.forEach { num ->
                                                            Surface(
                                                                onClick = {
                                                                    onHaptic(HapticKind.TAP, 0, null)
                                                                    if (num == -1) {
                                                                        calcPendingPage = null
                                                                    } else {
                                                                        val pending = calcPendingPage
                                                                        if (pending == null) {
                                                                            calcPendingPage = num
                                                                        } else {
                                                                            onUpdateDraft {
                                                                                it.copy(
                                                                                    program = it.program.copy(
                                                                                        page = pending,
                                                                                        slot = num
                                                                                    )
                                                                                )
                                                                            }
                                                                            calcPendingPage = null
                                                                        }
                                                                    }
                                                                },
                                                                color = NordColors.BgElev,
                                                                shape = RoundedCornerShape(10.dp),
                                                                border = BorderStroke(1.dp, NordColors.Border),
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .height(46.dp)
                                                            ) {
                                                                Box(contentAlignment = Alignment.Center) {
                                                                    if (num == -1) {
                                                                        Icon(
                                                                            Icons.AutoMirrored.Rounded.Backspace,
                                                                            contentDescription = "Сброс",
                                                                            tint = NordColors.NordRedOnTonal,
                                                                            modifier = Modifier.size(19.dp)
                                                                        )
                                                                    } else {
                                                                        Text(
                                                                            text = "$num",
                                                                            color = NordColors.TextPrimary,
                                                                            fontWeight = FontWeight.Bold,
                                                                            fontSize = 17.sp
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Inline 4x2 Bank Picker Grid (A-H)
                                        AnimatedVisibility(
                                            visible = bankPickerOpen,
                                            enter = NordAnimSpecs.PanelEnter,
                                            exit = NordAnimSpecs.PanelExit
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                PATCH_BANK_ROWS.forEach { bankRow ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        bankRow.forEach { b ->
                                                            val selected = b == song.program.bank
                                                            Surface(
                                                                onClick = {
                                                                    onHaptic(HapticKind.TAP, 0, null)
                                                                    bankPickerOpen = false
                                                                    onRememberLastBank(b)
                                                                    onUpdateDraft { it.copy(program = it.program.copy(bank = b)) }
                                                                },
                                                                color = if (selected) NordColors.NordRedTonal else NordColors.BgElev,
                                                                shape = RoundedCornerShape(10.dp),
                                                                border = BorderStroke(
                                                                    1.dp,
                                                                    if (selected) NordColors.NordRedBright else NordColors.BorderStrong
                                                                ),
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .height(40.dp)
                                                            ) {
                                                                Box(contentAlignment = Alignment.Center) {
                                                                    Text(
                                                                        text = b,
                                                                        color = if (selected) NordColors.NordRedOnTonal else NordColors.TextPrimary,
                                                                        fontWeight = FontWeight.Bold,
                                                                        fontSize = 15.sp
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    "nord_live" -> {
                                        val liveRows = remember { listOf(1..4, 5..8) }
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            liveRows.forEach { range ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    range.forEach { slot ->
                                                        val selected = song.program.liveSlot == slot
                                                        Surface(
                                                            onClick = {
                                                                onHaptic(HapticKind.TAP, 0, null)
                                                                onUpdateDraft { it.copy(program = it.program.copy(liveSlot = slot)) }
                                                            },
                                                            color = if (selected) NordColors.NordRedTonal else NordColors.BgElev,
                                                            shape = RoundedCornerShape(10.dp),
                                                            border = BorderStroke(
                                                                1.dp,
                                                                if (selected) NordColors.NordRedBright else NordColors.BorderStrong
                                                            ),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(44.dp)
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Text(
                                                                    text = "Live $slot",
                                                                    color = if (selected) NordColors.NordRedOnTonal else NordColors.TextPrimary,
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontSize = 13.sp,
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

                                    else -> {
                                        val r = song.program.raw
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Checkbox(
                                                    checked = r.sendMsb,
                                                    onCheckedChange = { c -> onUpdateDraft { it.copy(program = it.program.copy(raw = r.copy(sendMsb = c))) } }
                                                )
                                                NordTextField(
                                                    value = r.msb.toString(),
                                                    onValueChange = { txt ->
                                                        val v = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 127) ?: 0
                                                        onUpdateDraft { it.copy(program = it.program.copy(raw = r.copy(msb = v))) }
                                                    },
                                                    label = "MSB (CC 0)",
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Checkbox(
                                                    checked = r.sendLsb,
                                                    onCheckedChange = { c -> onUpdateDraft { it.copy(program = it.program.copy(raw = r.copy(sendLsb = c))) } }
                                                )
                                                NordTextField(
                                                    value = r.lsb.toString(),
                                                    onValueChange = { txt ->
                                                        val v = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 127) ?: 0
                                                        onUpdateDraft { it.copy(program = it.program.copy(raw = r.copy(lsb = v))) }
                                                    },
                                                    label = "LSB (CC 32)",
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            NordTextField(
                                                value = r.pc.toString(),
                                                onValueChange = { txt ->
                                                    val v = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 127) ?: 0
                                                    onUpdateDraft { it.copy(program = it.program.copy(raw = r.copy(pc = v))) }
                                                },
                                                label = "Program Change (0–127)",
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }

                                // MIDI info preview & Advanced toggle
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(onClick = { midiInfoOpen = !midiInfoOpen }) {
                                        Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Расшифровка MIDI", fontSize = 12.sp)
                                    }
                                    TextButton(onClick = { progAdvancedOpen = !progAdvancedOpen }) {
                                        Text(if (progAdvancedOpen) "Дополнительно ▴" else "Дополнительно ▾", fontSize = 12.sp)
                                    }
                                }

                                AnimatedVisibility(
                                    visible = midiInfoOpen,
                                    enter = NordAnimSpecs.PanelEnter,
                                    exit = NordAnimSpecs.PanelExit
                                ) {
                                    val comp = remember(song.program, settings.bankMode) {
                                        NordMidiMapper.computeNordMidi(song.program, settings.bankMode)
                                    }
                                    Surface(color = NordColors.Oled, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = if (comp != null) {
                                                "MSB (CC 0): ${comp.msb} · LSB (CC 32): ${comp.lsb} · PC: ${comp.pc} · Режим: ${settings.bankMode}"
                                            } else {
                                                "Program Change отключён"
                                            },
                                            color = NordColors.Blue,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }

                                AnimatedVisibility(
                                    visible = progAdvancedOpen,
                                    enter = NordAnimSpecs.PanelEnter,
                                    exit = NordAnimSpecs.PanelExit
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            NordTextField(
                                                value = song.program.channel?.toString() ?: "",
                                                onValueChange = { txt ->
                                                    val ch = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 16)
                                                    onUpdateDraft { it.copy(program = it.program.copy(channel = ch)) }
                                                },
                                                label = "Канал",
                                                placeholder = "${settings.globalChannel}",
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                modifier = Modifier.weight(1f)
                                            )
                                            NordTextField(
                                                value = song.program.delayAfterMs.toString(),
                                                onValueChange = { txt ->
                                                    val d = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 5000) ?: 50
                                                    onUpdateDraft { it.copy(program = it.program.copy(delayAfterMs = d)) }
                                                },
                                                label = "Пауза, мс",
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        NordSegmentedControl(
                                            options = PATCH_ORDER_OPTIONS,
                                            selectedIndex = if (song.program.order == "after_cc") 1 else 0,
                                            onSelect = { idx ->
                                                onHaptic(HapticKind.TAP, 0, null)
                                                val ord = if (idx == 1) "after_cc" else "before_cc"
                                                onUpdateDraft { it.copy(program = it.program.copy(order = ord)) }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Card 3: Громкость слоёв и CC
                    IslandCard(
                        title = "Громкость слоёв и CC",
                        horizontalPadding = 10.dp,
                        trailing = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    onClick = { ccPresetsOpen = !ccPresetsOpen },
                                    color = if (ccPresetsOpen) NordColors.SurfaceHighest else NordColors.CardHover,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, NordColors.BorderStrong)
                                ) {
                                    Text(
                                        text = if (ccPresetsOpen) "Пресеты ▴" else "Пресеты ▾",
                                        color = NordColors.TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                    )
                                }
                                Surface(
                                    onClick = {
                                        onUpdateDraft { cur ->
                                            cur.copy(
                                                ccList = cur.ccList + CcItem(
                                                    id = DemoData.uid("cc"),
                                                    enabled = true,
                                                    cc = 10,
                                                    value = 64,
                                                    label = "Pan"
                                                )
                                            )
                                        }
                                    },
                                    color = NordColors.NordRedTonal,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, NordColors.NordRedBright.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "+ CC",
                                        color = NordColors.NordRedOnTonal,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    ) {
                        Ns4MixerSection(
                            ccList = song.ccList,
                            presetsOpen = ccPresetsOpen,
                            onPresetsOpenChange = { ccPresetsOpen = it },
                            onCcListChange = { nextList ->
                                onUpdateDraft { it.copy(ccList = nextList) }
                            },
                            onHaptic = onHaptic
                        )
                    }

                    // Card 4: Пюпитр
                    IslandCard(
                        title = "Пюпитр",
                        trailing = {
                            OutlinedButton(onClick = onOpenChartImport) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Импорт", fontSize = 12.sp)
                            }
                        }
                    ) {
                        if (song.ireal != null) {
                            Surface(
                                color = NordColors.BlueBg,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, NordColors.Blue.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "iReal Pro: ${song.ireal.title.ifBlank { "Сетка" }}",
                                        color = NordColors.Blue,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    IconButton(
                                        onClick = { onUpdateDraft { it.copy(ireal = null) } },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Удалить iReal", tint = NordColors.RedDanger, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }

                        NordTextField(
                            value = song.chartText,
                            onValueChange = { v -> onUpdateDraft { it.copy(chartText = v) } },
                            label = "Цифровка / ChordPro",
                            singleLine = false,
                            minLines = 4,
                            maxLines = 10,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedButton(
                            onClick = { filePicker.launch(arrayOf("application/pdf", "image/*")) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Прикрепить PDF или фото")
                        }

                        song.attachments.forEach { att ->
                            Surface(
                                color = NordColors.BgElev,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, NordColors.Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (att.type.contains("pdf", ignoreCase = true) || att.name.endsWith(".pdf", true)) {
                                            Icons.Rounded.PictureAsPdf
                                        } else {
                                            Icons.Rounded.Image
                                        },
                                        contentDescription = null,
                                        tint = NordColors.NordRedOnTonal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = att.name,
                                        color = NordColors.TextPrimary,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onRemoveAttachment(att.id) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Удалить", tint = NordColors.RedDanger, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                }

                // Sticky Footer
                HorizontalDivider(color = NordColors.BorderStrong)
                Surface(color = NordColors.BgElev) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = {
                                val finalSong = if (calcPendingPage != null) {
                                    song.copy(program = song.program.copy(page = calcPendingPage!!, slot = 1))
                                } else song
                                onTestMidi(finalSong)
                            },
                            color = NordColors.AmberSubtleBg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NordColors.AmberBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = NordColors.Amber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Тест MIDI",
                                    color = NordColors.Amber,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(Modifier.weight(1f))

                        TextButton(onClick = onCancel) {
                            Text("Отмена", color = NordColors.TextMuted)
                        }

                        Button(
                            onClick = {
                                val finalSong = if (calcPendingPage != null) {
                                    song.copy(program = song.program.copy(page = calcPendingPage!!, slot = 1))
                                } else song
                                onSave(finalSong)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NordColors.NordRed)
                        ) {
                            Text("Сохранить", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IslandCard(
    title: String,
    horizontalPadding: androidx.compose.ui.unit.Dp = 14.dp,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        color = NordColors.Card,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, NordColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    color = NordColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                trailing?.invoke()
            }
            content()
        }
    }
}
