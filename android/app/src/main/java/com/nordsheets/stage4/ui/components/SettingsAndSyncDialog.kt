package com.nordsheets.stage4.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nordsheets.stage4.model.AppSettings
import com.nordsheets.stage4.model.SyncConfig
import com.nordsheets.stage4.sync.SyncUiState
import com.nordsheets.stage4.ui.theme.NordColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAndSyncDialog(
    settings: AppSettings,
    syncConfig: SyncConfig,
    syncUiState: SyncUiState,
    syncLastError: String,
    hasSyncBackup: Boolean,
    shareUrl: String,
    syncToken: String,
    appUpdateInfo: com.nordsheets.stage4.sync.AppUpdateInfo?,
    isCheckingUpdate: Boolean,
    isDownloadingUpdate: Boolean,
    updateProgress: Float,
    onCreateSyncPair: (provider: String, customUrl: String) -> Unit,
    onJoinSyncPair: (String) -> Unit,
    onSyncNow: () -> Unit,
    onUnpairSync: () -> Unit,
    onRestoreSyncBackup: () -> Unit,
    onSaveSettings: (AppSettings) -> Unit,
    onExportJsonText: () -> String,
    onImportJsonUri: (android.net.Uri) -> Unit,
    onResetDemo: () -> Unit,
    onCheckUpdate: (Boolean) -> Unit,
    onDownloadAndInstallUpdate: () -> Unit,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    var globalChannelText by remember(settings) { mutableStateOf(settings.globalChannel.toString()) }
    var bankMode by remember(settings) { mutableStateOf(settings.bankMode) }
    var doubleTapText by remember(settings) { mutableStateOf(settings.doubleTapGuardMs.toString()) }
    var pcNumbering by remember(settings) { mutableStateOf(settings.pcNumbering) }

    var pairInput by remember { mutableStateOf("") }
    var customServerOpen by remember { mutableStateOf(syncConfig.provider == "custom") }
    var selectedProvider by remember { mutableStateOf(syncConfig.provider.ifBlank { "textdb" }) }
    var customUrlInput by remember { mutableStateOf(syncConfig.apiBaseUrl) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val jsonText = onExportJsonText()
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(jsonText.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onShowToast("Резервная копия JSON сохранена")
            }.onFailure { err ->
                onShowToast("Ошибка экспорта: ${err.message}")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportJsonUri(uri)
    }

    FullScreenPanel(onBack = onDismiss) {
        Surface(color = NordColors.Bg, modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                Surface(color = NordColors.BgElev) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Настройки", color = NordColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = NordColors.TextMuted)
                        }
                    }
                }
                HorizontalDivider(color = NordColors.Border)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Cloud Sync Card
                    Surface(
                        color = NordColors.Card,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, NordColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Синхронизация", color = NordColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                val statusText = when (syncUiState) {
                                    SyncUiState.OFF -> "Выкл"
                                    SyncUiState.SYNCED -> "Подключено"
                                    SyncUiState.SYNCING -> "Обмен..."
                                    SyncUiState.ERROR -> "Ошибка"
                                }
                                val statusColor = when (syncUiState) {
                                    SyncUiState.OFF -> NordColors.TextDim
                                    SyncUiState.SYNCED -> NordColors.GreenLed
                                    SyncUiState.SYNCING -> NordColors.Blue
                                    SyncUiState.ERROR -> NordColors.Amber
                                }
                                Text(statusText, color = statusColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            if (syncLastError.isNotBlank()) {
                                Text(syncLastError, color = NordColors.Amber, fontSize = 12.sp)
                            }

                            val isPaired = syncConfig.enabled && syncConfig.roomId.isNotBlank()
                            if (!isPaired) {
                                Text(
                                    text = "Совместима с веб-версией PWA. Создайте пару на одном устройстве и введите код/ссылку #sync=... на другом.",
                                    color = NordColors.TextMuted,
                                    fontSize = 12.sp
                                )

                                Button(
                                    onClick = {
                                        val prov = if (customServerOpen && customUrlInput.isNotBlank()) "custom" else selectedProvider
                                        onCreateSyncPair(prov, customUrlInput)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NordColors.NordRed),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Создать пару", color = Color.White, fontWeight = FontWeight.Bold)
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    NordTextField(
                                        value = pairInput,
                                        onValueChange = { pairInput = it },
                                        label = "Код или ссылка #sync=...",
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(
                                        onClick = { onJoinSyncPair(pairInput) },
                                        enabled = pairInput.isNotBlank()
                                    ) {
                                        Text("Войти")
                                    }
                                }

                                TextButton(onClick = { customServerOpen = !customServerOpen }) {
                                    Text(if (customServerOpen) "Провайдер / свой сервер ▴" else "Провайдер / свой сервер ▾", fontSize = 12.sp)
                                }

                                AnimatedVisibility(
                                    visible = customServerOpen,
                                    enter = NordAnimSpecs.PanelEnter,
                                    exit = NordAnimSpecs.PanelExit
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            SettingChip("textdb", selectedProvider == "textdb") { selectedProvider = "textdb" }
                                            SettingChip("jsonblob", selectedProvider == "jsonblob") { selectedProvider = "jsonblob" }
                                            SettingChip("Свой сервер", selectedProvider == "custom") { selectedProvider = "custom" }
                                        }
                                        if (selectedProvider == "custom") {
                                            NordTextField(
                                                value = customUrlInput,
                                                onValueChange = { customUrlInput = it },
                                                label = "URL сервера",
                                                placeholder = "http://192.168.1.10:8787",
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            } else {
                                val dateFormatter = remember { SimpleDateFormat("dd.MM HH:mm:ss", Locale.getDefault()) }
                                val timeStr = remember(syncConfig.lastSyncedAt) {
                                    if (syncConfig.lastSyncedAt > 0L) {
                                        dateFormatter.format(Date(syncConfig.lastSyncedAt))
                                    } else "—"
                                }
                                Text(
                                    text = "Комната: ${syncConfig.roomId} · Провайдер: ${syncConfig.provider} · Синк: $timeStr",
                                    color = NordColors.TextMuted,
                                    fontSize = 12.sp
                                )

                                Surface(color = NordColors.Oled, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = syncToken,
                                        color = NordColors.Blue,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(onClick = {
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareUrl)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Поделиться ссылкой синхронизации"))
                                    }) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Ссылка", fontSize = 12.sp)
                                    }
                                    OutlinedButton(onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("NORD SHEETS Sync", shareUrl))
                                        onShowToast("Ссылка #sync= скопирована")
                                    }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Копировать", fontSize = 12.sp)
                                    }
                                    OutlinedButton(onClick = onSyncNow) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Синхронизировать", fontSize = 12.sp)
                                    }
                                    OutlinedButton(
                                        onClick = onUnpairSync,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NordColors.RedDanger)
                                    ) {
                                        Text("Отвязать", fontSize = 12.sp)
                                    }
                                }
                            }

                            if (hasSyncBackup) {
                                OutlinedButton(
                                    onClick = onRestoreSyncBackup,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Откатить состояние до последнего синка", fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    // 2. MIDI & Stage Settings Card
                    Surface(
                        color = NordColors.Card,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, NordColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("MIDI и сцена", color = NordColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NordTextField(
                                    value = globalChannelText,
                                    onValueChange = { globalChannelText = it.filter { ch -> ch.isDigit() } },
                                    label = "MIDI-канал (1–16)",
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                                NordTextField(
                                    value = doubleTapText,
                                    onValueChange = { doubleTapText = it.filter { ch -> ch.isDigit() } },
                                    label = "Антидребезг (мс)",
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Text("Режим банков", color = NordColors.TextMuted, fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SettingChip("NS4 (A/B=0..G/H=3)", bankMode == "ns4") { bankMode = "ns4" }
                                SettingChip("1 банк = 1 LSB", bankMode == "lsb_per_bank") { bankMode = "lsb_per_bank" }
                            }

                            Text("Нумерация Program Change", color = NordColors.TextMuted, fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SettingChip("0-based (0–127)", pcNumbering == "0-based") { pcNumbering = "0-based" }
                                SettingChip("1-based (1–128)", pcNumbering == "1-based") { pcNumbering = "1-based" }
                            }
                        }
                    }

                    // 3. App Update Card
                    Surface(
                        color = NordColors.Card,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, NordColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Обновление приложения", color = NordColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            val curName = com.nordsheets.stage4.BuildConfig.VERSION_NAME
                            val curCode = com.nordsheets.stage4.BuildConfig.VERSION_CODE
                            val statusMsg = when {
                                isCheckingUpdate -> "Проверка обновлений..."
                                isDownloadingUpdate -> "Загрузка обновления (${(updateProgress * 100).toInt()}%)..."
                                appUpdateInfo != null -> "Доступно обновление v${appUpdateInfo.versionName} (${appUpdateInfo.versionCode})"
                                else -> "Установлена актуальная версия ($curName, код $curCode)"
                            }
                            val statusColor = when {
                                appUpdateInfo != null -> NordColors.GreenLed
                                isCheckingUpdate || isDownloadingUpdate -> NordColors.Blue
                                else -> NordColors.TextMuted
                            }
                            Text(statusMsg, color = statusColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onCheckUpdate(true) },
                                    enabled = !isCheckingUpdate && !isDownloadingUpdate,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Проверить", fontSize = 12.sp)
                                }
                                if (appUpdateInfo != null) {
                                    Button(
                                        onClick = onDownloadAndInstallUpdate,
                                        enabled = !isDownloadingUpdate,
                                        colors = ButtonDefaults.buttonColors(containerColor = NordColors.NordRed),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Установить", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // 4. Backup & Migration Card
                    Surface(
                        color = NordColors.Card,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, NordColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Резервная копия", color = NordColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { exportLauncher.launch("nord-sheets-backup.json") },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Экспорт JSON", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { importLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Импорт JSON", fontSize = 12.sp)
                                }
                            }
                            OutlinedButton(
                                onClick = { showResetConfirm = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NordColors.RedDanger),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Сбросить к демо", fontSize = 12.sp)
                            }
                        }
                    }
                }

                HorizontalDivider(color = NordColors.BorderStrong)
                Surface(color = NordColors.BgElev) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Закрыть", color = NordColors.TextMuted)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val nextCh = (globalChannelText.toIntOrNull() ?: settings.globalChannel).coerceIn(1, 16)
                                val nextGuard = (doubleTapText.toIntOrNull() ?: settings.doubleTapGuardMs).coerceIn(0, 2000)
                                onSaveSettings(
                                    settings.copy(
                                        globalChannel = nextCh,
                                        bankMode = bankMode,
                                        doubleTapGuardMs = nextGuard,
                                        pcNumbering = pcNumbering
                                    )
                                )
                                onDismiss()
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

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = NordColors.Card,
            title = { Text("Сбросить все сет-листы?", color = NordColors.TextPrimary) },
            text = { Text("Текущие сет-листы и песни будут заменены демонстрационным набором.", color = NordColors.TextMuted) },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    onResetDemo()
                    onDismiss()
                }) { Text("Сбросить", color = NordColors.RedDanger) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun SettingChip(label: String, selected: Boolean, onClick: () -> Unit) {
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
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}
