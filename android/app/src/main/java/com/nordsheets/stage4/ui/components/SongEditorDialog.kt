package com.nordsheets.stage4.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.nordsheets.stage4.midi.NordMidiConstants
import com.nordsheets.stage4.midi.NordMidiMapper
import com.nordsheets.stage4.model.AppSettings
import com.nordsheets.stage4.model.CcItem
import com.nordsheets.stage4.model.DemoData
import com.nordsheets.stage4.model.Song
import com.nordsheets.stage4.ui.HapticKind
import com.nordsheets.stage4.ui.theme.NordColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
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
    var bankMenuOpen by remember { mutableStateOf(false) }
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
                            text = if (isNew) "Новая песня" else "Редактор песни",
                            color = NordColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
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
                        OutlinedTextField(
                            value = song.title,
                            onValueChange = { v -> onUpdateDraft { it.copy(title = v) } },
                            label = { Text("Название песни") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = song.key,
                                onValueChange = { v -> onUpdateDraft { it.copy(key = v) } },
                                label = { Text("Тональность") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = song.bpm,
                                onValueChange = { v -> onUpdateDraft { it.copy(bpm = v) } },
                                label = { Text("BPM") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = song.note,
                            onValueChange = { v -> onUpdateDraft { it.copy(note = v) } },
                            label = { Text("Заметка для сцены") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Card 2: Патч
                    IslandCard(
                        title = "Патч Nord Stage 4",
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
                        AnimatedVisibility(visible = song.program.enabled) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                // Mode Tabs: Nord / Live / Manual
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ModeTabChip("Программа", song.program.mode == "nord_program") {
                                        onUpdateDraft { it.copy(program = it.program.copy(mode = "nord_program")) }
                                    }
                                    ModeTabChip("Live 1–8", song.program.mode == "nord_live") {
                                        onUpdateDraft { it.copy(program = it.program.copy(mode = "nord_live")) }
                                    }
                                    ModeTabChip("Ручной", song.program.mode == "raw") {
                                        onUpdateDraft { it.copy(program = it.program.copy(mode = "raw")) }
                                    }
                                }

                                when (song.program.mode) {
                                    "nord_program" -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // Left: Bank + OLED Patch Display
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box {
                                                    Surface(
                                                        onClick = { bankMenuOpen = true },
                                                        color = NordColors.CardHover,
                                                        shape = RoundedCornerShape(10.dp),
                                                        border = BorderStroke(1.dp, NordColors.BorderStrong),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Text(
                                                            text = "Банк ${song.program.bank} ▾",
                                                            color = NordColors.TextPrimary,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 15.sp,
                                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                                        )
                                                    }
                                                    DropdownMenu(
                                                        expanded = bankMenuOpen,
                                                        onDismissRequest = { bankMenuOpen = false },
                                                        containerColor = NordColors.CardHover
                                                    ) {
                                                        NordMidiConstants.BANKS.forEach { b ->
                                                            DropdownMenuItem(
                                                                text = {
                                                                    Text(
                                                                        "Банк $b",
                                                                        color = if (b == song.program.bank) NordColors.NordRedOnTonal else NordColors.TextPrimary,
                                                                        fontWeight = FontWeight.Bold
                                                                    )
                                                                },
                                                                onClick = {
                                                                    bankMenuOpen = false
                                                                    onRememberLastBank(b)
                                                                    onUpdateDraft { it.copy(program = it.program.copy(bank = b)) }
                                                                }
                                                            )
                                                        }
                                                    }
                                                }

                                                Surface(
                                                    color = NordColors.Oled,
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = BorderStroke(1.dp, NordColors.NordRed.copy(alpha = 0.6f)),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    val displayStr = if (calcPendingPage != null) {
                                                        "${song.program.bank} ${calcPendingPage}_"
                                                    } else {
                                                        "${song.program.bank} ${song.program.page}${song.program.slot}"
                                                    }
                                                    Text(
                                                        text = displayStr,
                                                        color = NordColors.NordRedBright,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 28.sp,
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                                                    )
                                                }
                                            }

                                            // Right: 9-button calculator (1-8 + Backspace)
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                val rows = listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, -1))
                                                rows.forEach { row ->
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                                                color = NordColors.CardHover,
                                                                shape = RoundedCornerShape(10.dp),
                                                                border = BorderStroke(1.dp, NordColors.BorderStrong),
                                                                modifier = Modifier.size(46.dp)
                                                            ) {
                                                                Box(contentAlignment = Alignment.Center) {
                                                                    if (num == -1) {
                                                                        Icon(
                                                                            Icons.AutoMirrored.Rounded.Backspace,
                                                                            contentDescription = "Сброс",
                                                                            tint = NordColors.TextMuted,
                                                                            modifier = Modifier.size(18.dp)
                                                                        )
                                                                    } else {
                                                                        Text(
                                                                            text = "$num",
                                                                            color = NordColors.TextPrimary,
                                                                            fontWeight = FontWeight.Bold,
                                                                            fontSize = 16.sp
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    "nord_live" -> {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            (1..8).forEach { slot ->
                                                val selected = song.program.liveSlot == slot
                                                Surface(
                                                    onClick = {
                                                        onHaptic(HapticKind.TAP, 0, null)
                                                        onUpdateDraft { it.copy(program = it.program.copy(liveSlot = slot)) }
                                                    },
                                                    color = if (selected) NordColors.NordRed else NordColors.CardHover,
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(1.dp, if (selected) NordColors.NordRedBright else NordColors.BorderStrong)
                                                ) {
                                                    Text(
                                                        text = "Live $slot",
                                                        color = if (selected) Color.White else NordColors.TextPrimary,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                                    )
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
                                                OutlinedTextField(
                                                    value = r.msb.toString(),
                                                    onValueChange = { txt ->
                                                        val v = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 127) ?: 0
                                                        onUpdateDraft { it.copy(program = it.program.copy(raw = r.copy(msb = v))) }
                                                    },
                                                    label = { Text("MSB (CC 0)") },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Checkbox(
                                                    checked = r.sendLsb,
                                                    onCheckedChange = { c -> onUpdateDraft { it.copy(program = it.program.copy(raw = r.copy(sendLsb = c))) } }
                                                )
                                                OutlinedTextField(
                                                    value = r.lsb.toString(),
                                                    onValueChange = { txt ->
                                                        val v = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 127) ?: 0
                                                        onUpdateDraft { it.copy(program = it.program.copy(raw = r.copy(lsb = v))) }
                                                    },
                                                    label = { Text("LSB (CC 32)") },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            OutlinedTextField(
                                                value = r.pc.toString(),
                                                onValueChange = { txt ->
                                                    val v = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 127) ?: 0
                                                    onUpdateDraft { it.copy(program = it.program.copy(raw = r.copy(pc = v))) }
                                                },
                                                label = { Text("Program Change (0–127)") },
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

                                AnimatedVisibility(visible = midiInfoOpen) {
                                    val comp = NordMidiMapper.computeNordMidi(song.program, settings.bankMode)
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

                                AnimatedVisibility(visible = progAdvancedOpen) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = song.program.channel?.toString() ?: "",
                                                onValueChange = { txt ->
                                                    val ch = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 16)
                                                    onUpdateDraft { it.copy(program = it.program.copy(channel = ch)) }
                                                },
                                                label = { Text("Канал (пусто = ${settings.globalChannel})") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = song.program.delayAfterMs.toString(),
                                                onValueChange = { txt ->
                                                    val d = txt.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 5000) ?: 50
                                                    onUpdateDraft { it.copy(program = it.program.copy(delayAfterMs = d)) }
                                                },
                                                label = { Text("Пауза после PC (мс)") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            ModeTabChip("PC → CC", song.program.order == "before_cc") {
                                                onUpdateDraft { it.copy(program = it.program.copy(order = "before_cc")) }
                                            }
                                            ModeTabChip("CC → PC", song.program.order == "after_cc") {
                                                onUpdateDraft { it.copy(program = it.program.copy(order = "after_cc")) }
                                            }
                                        }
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
                        title = "Пюпитр (ноты и аккорды)",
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

                        OutlinedTextField(
                            value = song.chartText,
                            onValueChange = { v -> onUpdateDraft { it.copy(chartText = v) } },
                            label = { Text("Текстовая цифровка / ChordPro") },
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
                            Text("Прикрепить PDF или фото нот")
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
                        OutlinedButton(
                            onClick = {
                                val finalSong = if (calcPendingPage != null) {
                                    song.copy(program = song.program.copy(page = calcPendingPage!!, slot = 1))
                                } else song
                                onTestMidi(finalSong)
                            }
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Тест MIDI", fontSize = 12.sp)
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

@Composable
private fun ModeTabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = if (selected) NordColors.NordRedTonal else NordColors.CardHover,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (selected) NordColors.NordRedBright else NordColors.Border)
    ) {
        Text(
            text = label,
            color = if (selected) NordColors.NordRedOnTonal else NordColors.TextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}
