package com.nordsheets.stage4.ui.components

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nordsheets.stage4.charts.ChartImportParser
import com.nordsheets.stage4.charts.DirectChordFetcher
import com.nordsheets.stage4.charts.IRealParser
import com.nordsheets.stage4.charts.ParsedIRealSong
import com.nordsheets.stage4.charts.ParsedImportedChart
import com.nordsheets.stage4.ui.PendingChartImportData
import com.nordsheets.stage4.ui.theme.NordColors
import com.nordsheets.stage4.ui.theme.screenBottomPadding
import kotlinx.coroutines.launch
import java.net.URLEncoder

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChartImportDialog(
    initialQueryTitle: String,
    prefill: PendingChartImportData?,
    onFetchUrl: suspend (String) -> Result<ParsedImportedChart>,
    onApplyIReal: (ParsedIRealSong, Boolean) -> Unit,
    onApplyText: (ParsedImportedChart, Boolean, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(prefill?.targetTab ?: 0) }

    // Tab 0: iReal Pro
    var irealInput by remember { mutableStateOf(prefill?.irealInput.orEmpty()) }
    var irealSearch by remember { mutableStateOf("") }
    var selectedIRealSong by remember { mutableStateOf<ParsedIRealSong?>(null) }
    var irealFillMeta by remember { mutableStateOf(true) }

    val parsedIRealSongs = remember(irealInput) {
        IRealParser.parseIRealUrl(irealInput)
    }
    LaunchedEffect(parsedIRealSongs) {
        selectedIRealSong = parsedIRealSongs.firstOrNull()
    }

    // Tab 1: Text / Direct URL Fetch
    val initialText = prefill?.textInput.orEmpty()
    val initialUrl = DirectChordFetcher.extractFirstUrl(initialText)
    val looksLikeUrl = !initialUrl.isNullOrBlank()

    var urlInput by remember { mutableStateOf(initialUrl.orEmpty()) }
    var textInput by remember { mutableStateOf(if (looksLikeUrl) "" else initialText) }
    var fetchingUrl by remember { mutableStateOf(false) }
    var fetchError by remember { mutableStateOf<String?>(null) }
    var fetchedOk by remember { mutableStateOf(false) }
    var fetchedMetaTitle by remember { mutableStateOf("") }
    var fetchedMetaArtist by remember { mutableStateOf("") }
    var fetchedMetaKey by remember { mutableStateOf("") }
    var textAppend by remember { mutableStateOf(false) }
    var textFillMeta by remember { mutableStateOf(true) }

    val clipboard = remember(context) {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    }

    suspend fun fetchUrlNow(raw: String) {
        if (fetchingUrl) return
        val target = DirectChordFetcher.extractFirstUrl(raw) ?: raw.trim()
        if (target.isBlank()) {
            fetchError = "Введите ссылку на страницу с аккордами"
            return
        }
        urlInput = target
        fetchingUrl = true
        fetchError = null
        fetchedOk = false
        try {
            onFetchUrl(target).onSuccess { parsed ->
                if (parsed.text.isBlank()) {
                    fetchError = "На странице не найдены аккорды. Откройте страницу песни и скопируйте ссылку на неё."
                } else {
                    textInput = parsed.text
                    fetchedMetaTitle = parsed.meta.title
                    fetchedMetaArtist = parsed.meta.artist
                    fetchedMetaKey = parsed.meta.key
                    fetchedOk = true
                }
            }.onFailure { err ->
                fetchError = err.message ?: "Не удалось загрузить страницу"
            }
        } catch (err: Exception) {
            fetchError = err.message ?: "Не удалось загрузить страницу"
        } finally {
            fetchingUrl = false
        }
    }

    fun pasteFromClipboard() {
        val clipText = runCatching {
            clipboard?.primaryClip
                ?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)
                ?.coerceToText(context)
                ?.toString()
        }.getOrNull().orEmpty()
        val url = DirectChordFetcher.extractFirstUrl(clipText)
        if (url.isNullOrBlank()) {
            fetchError = "В буфере обмена нет ссылки. Скопируйте ссылку на аккорды и попробуйте снова."
            return
        }
        urlInput = url
        scope.launch { fetchUrlNow(url) }
    }

    LaunchedEffect(Unit) {
        // Ссылка из «Поделиться» загружается сразу, без лишнего нажатия «Загрузить».
        if (looksLikeUrl && textInput.isBlank() && urlInput.isNotBlank()) {
            fetchUrlNow(urlInput)
        }
    }

    val irealFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader(Charsets.UTF_8).readText()
                }.orEmpty()
            }.onSuccess { irealInput = it }
        }
    }

    val textFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader(Charsets.UTF_8).readText()
                }.orEmpty()
            }.onSuccess { textInput = it }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(color = NordColors.Bg, modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .imePadding()
            ) {
                Surface(color = NordColors.BgElev) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Импорт", color = NordColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = NordColors.TextMuted)
                        }
                    }
                }

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = NordColors.BgElev,
                    contentColor = NordColors.NordRedBright
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("iReal Pro") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Цифровка / Сайт") }
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (selectedTab == 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { irealFilePicker.launch(arrayOf("text/*", "text/html", "*/*")) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Файл .html / .txt", fontSize = 12.sp)
                            }
                            OutlinedButton(onClick = { irealInput = "" }) {
                                Text("Очистить", fontSize = 12.sp)
                            }
                        }

                        NordTextField(
                            value = irealInput,
                            onValueChange = { irealInput = it },
                            label = "Ссылка irealb:// или HTML",
                            singleLine = false,
                            minLines = 4,
                            maxLines = 8,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = when {
                                irealInput.isBlank() -> "Вставьте ссылку irealb:// или выберите файл экспорта iReal Pro."
                                parsedIRealSongs.isEmpty() -> "Не удалось распознать песни iReal Pro."
                                else -> "Найдено песен: ${parsedIRealSongs.size}"
                            },
                            color = if (parsedIRealSongs.isNotEmpty()) NordColors.GreenLed else NordColors.TextMuted,
                            fontSize = 12.sp
                        )

                        if (parsedIRealSongs.size > 1) {
                            NordTextField(
                                value = irealSearch,
                                onValueChange = { irealSearch = it },
                                label = "Поиск по плейлисту",
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (parsedIRealSongs.isNotEmpty()) {
                            val filtered = remember(parsedIRealSongs, irealSearch) {
                                if (irealSearch.isBlank()) parsedIRealSongs
                                else parsedIRealSongs.filter {
                                    it.title.contains(irealSearch, ignoreCase = true) ||
                                        it.composer.contains(irealSearch, ignoreCase = true)
                                }
                            }
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                itemsIndexed(
                                    filtered,
                                    key = { idx, item -> "${idx}_${item.title}_${item.key}" },
                                    contentType = { _, _ -> "ireal_item" }
                                ) { _, item ->
                                    val isSel = selectedIRealSong == item
                                    Surface(
                                        onClick = { selectedIRealSong = item },
                                        color = if (isSel) NordColors.NordRedTonal else NordColors.Card,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, if (isSel) NordColors.NordRedBright else NordColors.Border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(item.title, color = NordColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            val sub = listOf(item.style, item.key, item.composer).filter { it.isNotBlank() }.joinToString(" · ")
                                            if (sub.isNotBlank()) {
                                                Text(sub, color = NordColors.TextMuted, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = irealFillMeta, onCheckedChange = { irealFillMeta = it })
                            Text("Заполнить пустые поля песни", color = NordColors.TextPrimary, fontSize = 13.sp)
                        }
                    } else {
                        // Прямая загрузка аккордов по ссылке (UG / Freetar / AmDm) без CORS.
                        Surface(
                            color = NordColors.Card,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NordColors.Blue.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Аккорды по ссылке",
                                    color = NordColors.Blue,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                NordTextField(
                                    value = urlInput,
                                    onValueChange = { urlInput = it },
                                    label = "Ссылка UG / Freetar / AmDm",
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { pasteFromClipboard() },
                                        enabled = !fetchingUrl,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Вставить", fontSize = 12.sp)
                                    }
                                    Button(
                                        onClick = { scope.launch { fetchUrlNow(urlInput) } },
                                        enabled = urlInput.isNotBlank() && !fetchingUrl,
                                        colors = ButtonDefaults.buttonColors(containerColor = NordColors.Blue),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (fetchingUrl) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.Black, strokeWidth = 2.dp)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Загрузка...", color = Color.Black)
                                        } else {
                                            Text("Загрузить", color = Color.Black, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Text(
                                    "Ссылку на песню Ultimate Guitar можно вставить как есть: аккорды придут через зеркало Freetar или напрямую с UG. Ссылки страниц поиска UG и Freetar тоже поддерживаются.",
                                    color = NordColors.TextMuted,
                                    fontSize = 11.sp
                                )
                                if (fetchError != null) {
                                    Text("Ошибка: $fetchError", color = NordColors.RedDanger, fontSize = 12.sp)
                                }
                                if (fetchedOk) {
                                    Text(
                                        "Аккорды загружены — проверьте текст ниже и нажмите «Применить».",
                                        color = NordColors.GreenLed,
                                        fontSize = 12.sp
                                    )
                                }

                                // Quick Search Links
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val q = URLEncoder.encode(initialQueryTitle.ifBlank { "chords" }, "UTF-8")
                                    QuickSearchChip("Найти на AmDm") {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://amdm.ru/search/?q=$q")))
                                    }
                                    QuickSearchChip("Freetar") {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://freetar.de/search?search_term=$q")))
                                    }
                                    QuickSearchChip("Ultimate Guitar") {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.ultimate-guitar.com/search.php?search_type=title&value=$q")))
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { textFilePicker.launch(arrayOf("text/*", "*/*")) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Файл .cho / .pro / .txt", fontSize = 12.sp)
                            }
                            OutlinedButton(onClick = { textInput = "" }) {
                                Text("Очистить", fontSize = 12.sp)
                            }
                        }

                        NordTextField(
                            value = textInput,
                            onValueChange = { textInput = it },
                            label = "Аккорды / ChordPro",
                            singleLine = false,
                            minLines = 6,
                            maxLines = 12,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = textAppend, onCheckedChange = { textAppend = it })
                            Text("Добавить к существующему тексту", color = NordColors.TextPrimary, fontSize = 13.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = textFillMeta, onCheckedChange = { textFillMeta = it })
                            Text("Заполнить пустые поля песни", color = NordColors.TextPrimary, fontSize = 13.sp)
                        }
                    }
                }

                HorizontalDivider(color = NordColors.BorderStrong)
                Surface(color = NordColors.BgElev) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = screenBottomPadding())
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Отмена", color = NordColors.TextMuted)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (selectedTab == 0) {
                                    selectedIRealSong?.let { onApplyIReal(it, irealFillMeta) }
                                } else {
                                    val parsed = ChartImportParser.parseImportedChordText(
                                        textInput,
                                        com.nordsheets.stage4.charts.ImportedChartMeta(
                                            title = fetchedMetaTitle,
                                            artist = fetchedMetaArtist,
                                            key = fetchedMetaKey
                                        )
                                    )
                                    onApplyText(parsed, textAppend, textFillMeta)
                                }
                            },
                            enabled = if (selectedTab == 0) selectedIRealSong != null else textInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = NordColors.NordRed)
                        ) {
                            Text("Применить", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSearchChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = NordColors.CardHover,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, NordColors.BorderStrong)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = NordColors.TextMuted, modifier = Modifier.size(13.dp))
            Text(label, color = NordColors.TextPrimary, fontSize = 11.sp)
        }
    }
}
