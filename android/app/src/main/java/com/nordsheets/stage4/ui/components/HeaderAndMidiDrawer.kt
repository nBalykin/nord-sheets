package com.nordsheets.stage4.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nordsheets.stage4.midi.MidiConnectionState
import com.nordsheets.stage4.midi.TxFlashMode
import com.nordsheets.stage4.sync.SyncUiState
import com.nordsheets.stage4.ui.theme.NordColors

@Composable
fun HeaderBar(
    chartsModeEnabled: Boolean,
    chartsFocusActive: Boolean,
    syncUiState: SyncUiState,
    midiState: MidiConnectionState,
    onToggleChartsView: () -> Unit,
    onSyncClick: () -> Unit,
    onMidiPillClick: () -> Unit
) {
    Surface(
        color = NordColors.BgElev,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val showStage4Badge = !chartsModeEnabled && maxWidth >= 340.dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Brand Pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 4.dp, height = 22.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(NordColors.NordRed)
                        )
                        Text(
                            text = "NORD SHEETS",
                            color = NordColors.TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            letterSpacing = 0.4.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (showStage4Badge) {
                            Surface(
                                color = NordColors.NordRedTonal,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "STAGE 4",
                                    color = NordColors.NordRedOnTonal,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (chartsModeEnabled) {
                        Surface(
                            onClick = onToggleChartsView,
                            color = if (chartsFocusActive) NordColors.NordRedTonal else NordColors.CardHover,
                            shape = CircleShape,
                            border = BorderStroke(
                                1.dp,
                                if (chartsFocusActive) NordColors.NordRedBright.copy(alpha = 0.45f) else NordColors.Border
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (chartsFocusActive) Icons.AutoMirrored.Rounded.List else Icons.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = if (chartsFocusActive) NordColors.NordRedOnTonal else NordColors.TextPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (chartsFocusActive) "Список" else "Пюпитр",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    color = if (chartsFocusActive) NordColors.NordRedOnTonal else NordColors.TextPrimary
                                )
                            }
                        }
                    }

                    // Sync Pill
                    val (syncIcon, syncTint, syncBg) = when (syncUiState) {
                        SyncUiState.OFF -> Triple(Icons.Rounded.CloudOff, NordColors.TextDim, NordColors.Card)
                        SyncUiState.SYNCED -> Triple(Icons.Rounded.CloudDone, NordColors.GreenLed, NordColors.GreenBg)
                        SyncUiState.SYNCING -> Triple(Icons.Rounded.CloudSync, NordColors.Blue, NordColors.BlueBg)
                        SyncUiState.ERROR -> Triple(Icons.Rounded.CloudOff, NordColors.Amber, NordColors.AmberBg)
                    }
                    Surface(
                        onClick = onSyncClick,
                        color = syncBg,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, NordColors.Border)
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)) {
                            Icon(
                                imageVector = syncIcon,
                                contentDescription = "Синхронизация",
                                tint = syncTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // MIDI Status Pill
                    val flashBorder = when (midiState.txFlash) {
                        TxFlashMode.TX -> NordColors.GreenLed
                        TxFlashMode.SIM -> NordColors.Amber
                        TxFlashMode.NONE -> if (midiState.isPortOpen) NordColors.GreenLed.copy(alpha = 0.5f) else NordColors.Border
                    }
                    val ledColor = when (midiState.txFlash) {
                        TxFlashMode.TX -> NordColors.GreenLed
                        TxFlashMode.SIM -> NordColors.Amber
                        TxFlashMode.NONE -> if (midiState.isPortOpen) NordColors.GreenLed else NordColors.TextDim
                    }
                    Surface(
                        onClick = onMidiPillClick,
                        color = NordColors.Card,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, flashBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(ledColor)
                            )
                            Text(
                                text = when {
                                    midiState.txFlash == TxFlashMode.SIM -> "SIM"
                                    midiState.isPortOpen -> midiState.selectedPortName.take(12)
                                    else -> "MIDI"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (midiState.isPortOpen) NordColors.TextPrimary else NordColors.TextMuted,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = NordColors.Border)
        }
    }
}

@Composable
fun MidiDrawerPanel(
    visible: Boolean,
    midiState: MidiConnectionState,
    onSelectPort: (String) -> Unit,
    onRefreshPorts: () -> Unit,
    onPanic: () -> Unit,
    onToggleLog: () -> Unit,
    onOpenSettings: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = NordAnimSpecs.PanelEnter,
        exit = NordAnimSpecs.PanelExit
    ) {
        Surface(
            color = NordColors.Card,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (midiState.diagnosticError != null) {
                    Surface(
                        color = NordColors.AmberBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NordColors.Amber.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = NordColors.Amber, modifier = Modifier.size(18.dp))
                            Text(
                                text = midiState.diagnosticError,
                                color = NordColors.TextPrimary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                // Port selector row
                var portsMenuOpen by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            onClick = { portsMenuOpen = true },
                            color = NordColors.Oled,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NordColors.BorderStrong),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Usb, contentDescription = null, tint = NordColors.TextMuted, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (midiState.isPortOpen) midiState.selectedPortName else "Выберите USB MIDI порт",
                                    color = if (midiState.isPortOpen) NordColors.TextPrimary else NordColors.TextMuted,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = portsMenuOpen,
                            onDismissRequest = { portsMenuOpen = false },
                            containerColor = NordColors.CardHover
                        ) {
                            DropdownMenuItem(
                                text = { Text("Без порта (режим SIM)", color = NordColors.TextMuted) },
                                onClick = {
                                    portsMenuOpen = false
                                    onSelectPort("")
                                }
                            )
                            midiState.ports.forEach { port ->
                                DropdownMenuItem(
                                    text = { Text(port.name, color = NordColors.TextPrimary) },
                                    onClick = {
                                        portsMenuOpen = false
                                        onSelectPort(port.id)
                                    }
                                )
                            }
                        }
                    }

                    IconButton(onClick = onRefreshPorts) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Обновить порты", tint = NordColors.TextPrimary)
                    }
                }

                // Action buttons row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val drawerBtnPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    OutlinedButton(
                        onClick = onPanic,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NordColors.NordRedOnTonal),
                        border = BorderStroke(1.dp, NordColors.NordRed.copy(alpha = 0.5f)),
                        contentPadding = drawerBtnPadding,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Panic / Off", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = onToggleLog,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NordColors.TextPrimary),
                        border = BorderStroke(1.dp, NordColors.BorderStrong),
                        contentPadding = drawerBtnPadding,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("MIDI Лог", fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = onOpenSettings,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NordColors.TextPrimary),
                        border = BorderStroke(1.dp, NordColors.BorderStrong),
                        contentPadding = drawerBtnPadding,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Настройки", fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
fun MidiLogPanel(
    visible: Boolean,
    midiState: MidiConnectionState,
    onClear: () -> Unit,
    onClose: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = NordAnimSpecs.PanelEnter,
        exit = NordAnimSpecs.PanelExit
    ) {
        Surface(
            color = NordColors.Oled,
            border = BorderStroke(1.dp, NordColors.BorderStrong),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (midiState.isPortOpen) "MIDI Лог · ${midiState.selectedPortName}" else "MIDI Лог (Симуляция)",
                        color = NordColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row {
                        TextButton(onClick = onClear) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Очистить", fontSize = 12.sp)
                        }
                        IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = NordColors.TextMuted)
                        }
                    }
                }
                HorizontalDivider(color = NordColors.Border)
                if (midiState.logEntries.isEmpty()) {
                    Text(
                        text = "Пока нет отправленных сообщений.",
                        color = NordColors.TextDim,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                    ) {
                        items(midiState.logEntries, key = { it.id }, contentType = { "midi_log" }) { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(entry.time, color = NordColors.TextDim, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                Text(
                                    text = entry.modeText,
                                    color = when {
                                        entry.isError -> NordColors.RedDanger
                                        entry.isSim -> NordColors.Amber
                                        else -> NordColors.GreenLed
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("Ch${entry.channel}", color = NordColors.TextMuted, fontSize = 11.sp)
                                Text(entry.cmd, color = NordColors.TextPrimary, fontSize = 11.sp)
                                Text("= ${entry.value}", color = NordColors.Blue, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                Text("[${entry.hex}]", color = NordColors.TextDim, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            }
                            HorizontalDivider(color = Color.White.copy(alpha = 0.04f))
                        }
                    }
                }
            }
        }
    }
}
