package com.nordsheets.stage4.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nordsheets.stage4.charts.ChordTransposer
import com.nordsheets.stage4.charts.IRealBar
import com.nordsheets.stage4.charts.IRealParser
import com.nordsheets.stage4.charts.IRealToken
import com.nordsheets.stage4.midi.NordMidiMapper
import com.nordsheets.stage4.model.AttachmentMeta
import com.nordsheets.stage4.model.IRealChart
import com.nordsheets.stage4.model.Song
import com.nordsheets.stage4.ui.theme.NordColors
import com.nordsheets.stage4.ui.theme.screenBottomPadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private data class DecodedBitmapHolder(
    val bitmap: Bitmap,
    val imageBitmap: ImageBitmap
)

@Immutable
private sealed class FormattedBarToken {
    @Immutable data class Chord(val text: String, val small: Boolean) : FormattedBarToken()
    data object Repeat1 : FormattedBarToken()
    data object Repeat2 : FormattedBarToken()
    data object Slash : FormattedBarToken()
    data object NoChord : FormattedBarToken()
}

@Composable
fun ChartsStageView(
    song: Song?,
    chartFontSp: Int,
    activeFilter: String,
    scrollState: ScrollState,
    getAttachmentFile: (String) -> File?,
    onSelectFilter: (String) -> Unit,
    onTranspose: (Int) -> Unit,
    onFontChange: (Int) -> Unit,
    onEditSong: (String) -> Unit,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 186.dp
) {
    if (song == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Выберите песню внизу или переключитесь на «Список».",
                color = NordColors.TextMuted,
                fontSize = 15.sp,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val hasIReal = song.ireal != null && song.ireal.raw.isNotBlank()
    val hasText = song.chartText.isNotBlank()
    val hasAtts = song.attachments.isNotEmpty()
    val transpose = song.chartTranspose

    Column(modifier = modifier.fillMaxSize()) {
        // Toolbar
        Surface(color = NordColors.BgElev, modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Filter Chips
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChartFilterChip("Всё", activeFilter == "all") { onSelectFilter("all") }
                        if (hasIReal) {
                            ChartFilterChip("iReal", activeFilter == "ireal") { onSelectFilter("ireal") }
                        }
                        if (hasText) {
                            ChartFilterChip("Цифровка", activeFilter == "text") { onSelectFilter("text") }
                        }
                        song.attachments.forEach { att ->
                            ChartFilterChip(att.name.take(14), activeFilter == att.id) {
                                onSelectFilter(att.id)
                            }
                        }
                    }

                    // Transpose controls (-1 / 0 / +1)
                    if (hasIReal || hasText) {
                        Surface(
                            color = NordColors.Card,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, NordColors.Border)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "−",
                                    color = NordColors.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    modifier = Modifier
                                        .pointerInput(song.id) { detectTapGestures { onTranspose(-1) } }
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                                Text(
                                    text = if (transpose > 0) "+$transpose" else "$transpose",
                                    color = if (transpose != 0) NordColors.NordRedBright else NordColors.TextMuted,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier
                                        .pointerInput(song.id) { detectTapGestures { onTranspose(0) } }
                                        .padding(horizontal = 4.dp)
                                )
                                Text(
                                    text = "+",
                                    color = NordColors.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    modifier = Modifier
                                        .pointerInput(song.id) { detectTapGestures { onTranspose(1) } }
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // Font A- / A+
                    if (hasText) {
                        Surface(
                            color = NordColors.Card,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, NordColors.Border)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "A-",
                                    color = NordColors.TextMuted,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier
                                        .pointerInput(Unit) { detectTapGestures { onFontChange(-1) } }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                                Text(
                                    text = "A+",
                                    color = NordColors.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier
                                        .pointerInput(Unit) { detectTapGestures { onFontChange(1) } }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { onEditSong(song.id) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Редактировать", tint = NordColors.TextPrimary, modifier = Modifier.size(18.dp))
                    }
                }
                HorizontalDivider(color = NordColors.Border)
            }
        }

        // Scrollable Content
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!hasIReal && !hasText && !hasAtts) {
                Surface(
                    color = NordColors.Card,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NordColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Ноты и аккорды пока не добавлены", color = NordColors.TextPrimary, fontWeight = FontWeight.Bold)
                        Text("Нажмите ✎ выше, чтобы вставить цифровку, iReal Pro или прикрепить PDF/фото.", color = NordColors.TextMuted, fontSize = 13.sp)
                    }
                }
            }

            if (hasIReal && (activeFilter == "all" || activeFilter == "ireal")) {
                IRealChartCard(ireal = song.ireal!!, transpose = transpose)
            }

            if (hasText && (activeFilter == "all" || activeFilter == "text")) {
                TextChartCard(rawText = song.chartText, transpose = transpose, fontSizeSp = chartFontSp)
            }

            song.attachments.forEach { att ->
                if (activeFilter == "all" || activeFilter == att.id) {
                    val file = getAttachmentFile(att.id)
                    AttachmentCard(meta = att, file = file)
                }
            }
        }
    }
}

@Composable
private fun ChartFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = if (selected) NordColors.NordRedTonal else NordColors.Card,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (selected) NordColors.NordRedBright else NordColors.Border)
    ) {
        Text(
            text = label,
            color = if (selected) NordColors.NordRedOnTonal else NordColors.TextMuted,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun IRealChartCard(ireal: IRealChart, transpose: Int) {
    val bars = remember(ireal.raw) {
        val tokens = IRealParser.parseIRealChordStream(ireal.raw)
        IRealParser.buildIRealBars(tokens)
    }

    Surface(
        color = NordColors.Card,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, NordColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(modifier = Modifier.padding(12.dp)) {
            val cols = if (maxWidth >= 600.dp) 4 else 2
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Meta header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ireal.title.ifBlank { "iReal Pro" },
                        color = NordColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    val metaText = listOfNotNull(
                        ireal.style.takeIf { it.isNotBlank() },
                        ireal.key.takeIf { it.isNotBlank() }?.let {
                            if (transpose != 0) ChordTransposer.transposeChord(it, transpose) else it
                        }
                    ).joinToString(" · ")
                    if (metaText.isNotBlank()) {
                        Text(metaText, color = NordColors.Blue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Group bars into rows (respecting lineBreak)
                val rows = remember(bars, cols) {
                    val out = mutableListOf<List<IRealBar>>()
                    var current = mutableListOf<IRealBar>()
                    for (bar in bars) {
                        if (bar.lineBreak && current.isNotEmpty()) {
                            out.add(current)
                            current = mutableListOf()
                        }
                        current.add(bar)
                        if (current.size >= cols) {
                            out.add(current)
                            current = mutableListOf()
                        }
                    }
                    if (current.isNotEmpty()) out.add(current)
                    out
                }

                rows.forEach { rowBars ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowBars.forEach { bar ->
                            IRealBarCell(bar = bar, transpose = transpose, modifier = Modifier.weight(1f))
                        }
                        repeat(cols - rowBars.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IRealBarCell(bar: IRealBar, transpose: Int, modifier: Modifier = Modifier) {
    Surface(
        color = NordColors.Oled,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(
            width = if (bar.openBar == "{" || bar.closeBar == "}") 1.5.dp else 1.dp,
            color = if (bar.openBar == "{" || bar.closeBar == "}") NordColors.Amber.copy(alpha = 0.55f) else NordColors.Border
        ),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
            // Top badges: Section / Ending / TimeSig
            val hasTopMeta = bar.section.isNotEmpty() || bar.ending.isNotEmpty() || bar.timeSig.isNotEmpty() || bar.symbols.isNotEmpty()
            if (hasTopMeta) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (bar.section.isNotEmpty()) {
                        Surface(color = NordColors.NordRed, shape = RoundedCornerShape(4.dp)) {
                            Text(
                                text = bar.section,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (bar.ending.isNotEmpty()) {
                        Surface(color = NordColors.AmberBg, shape = RoundedCornerShape(4.dp)) {
                            Text(
                                text = bar.ending,
                                color = NordColors.Amber,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (bar.timeSig.isNotEmpty()) {
                        Text(bar.timeSig, color = NordColors.Blue, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    bar.symbols.forEach { sym ->
                        val label = when (sym) {
                            "segno" -> "𝄋"
                            "coda" -> "𝄌"
                            "fermata" -> "𝄐"
                            "fine" -> "Fine"
                            else -> sym
                        }
                        Text(label, color = NordColors.Amber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            // Chords line
            val formattedTokens = remember(bar.items, transpose) {
                bar.items.mapNotNull { tok ->
                    when (tok) {
                        is IRealToken.Chord -> {
                            val transposed = ChordTransposer.transposeChord(tok.text, transpose)
                            val display = IRealParser.formatIRealChordDisplay(transposed)
                            FormattedBarToken.Chord(
                                text = if (tok.paren) "($display)" else display,
                                small = tok.small
                            )
                        }
                        is IRealToken.Repeat1 -> FormattedBarToken.Repeat1
                        is IRealToken.Repeat2 -> FormattedBarToken.Repeat2
                        is IRealToken.Slash -> FormattedBarToken.Slash
                        is IRealToken.NoChord -> FormattedBarToken.NoChord
                        else -> null
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (bar.openBar == "{") Text("𝄆", color = NordColors.Amber, fontWeight = FontWeight.Bold)
                else if (bar.openBar == "[") Text("‖", color = NordColors.TextMuted, fontWeight = FontWeight.Bold)

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (formattedTokens.isEmpty()) {
                        Text(" ", fontSize = 16.sp)
                    } else {
                        formattedTokens.forEach { tok ->
                            when (tok) {
                                is FormattedBarToken.Chord -> {
                                    Text(
                                        text = tok.text,
                                        color = NordColors.TextPrimary,
                                        fontSize = if (tok.small) 13.sp else 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                FormattedBarToken.Repeat1 -> Text("%", color = NordColors.TextMuted, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                FormattedBarToken.Repeat2 -> Text("𝄎", color = NordColors.TextMuted, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                FormattedBarToken.Slash -> Text("/", color = NordColors.TextDim, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                FormattedBarToken.NoChord -> Text("N.C.", color = NordColors.TextDim, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                when (bar.closeBar) {
                    "}" -> Text("𝄇", color = NordColors.Amber, fontWeight = FontWeight.Bold)
                    "]" -> Text("‖", color = NordColors.TextMuted, fontWeight = FontWeight.Bold)
                    "Z" -> Text("𝄂", color = NordColors.NordRedBright, fontWeight = FontWeight.Bold)
                }
            }

            if (bar.comments.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = bar.comments.joinToString(" · "),
                    color = NordColors.TextDim,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun TextChartCard(rawText: String, transpose: Int, fontSizeSp: Int) {
    val styledText = remember(rawText, transpose) {
        val transposed = ChordTransposer.transposeChartText(rawText, transpose)
        val lines = transposed.split("\n")
        buildAnnotatedString {
            lines.forEachIndexed { idx, line ->
                val trimmed = line.trim()
                val isSectionHeader = trimmed.startsWith("[") && trimmed.endsWith("]") && trimmed.length <= 40
                val isChordLine = !isSectionHeader && ChordTransposer.isTextChordLine(line)
                when {
                    trimmed.isEmpty() -> { /* Preserve blank spacing with newline */ }
                    isSectionHeader -> {
                        withStyle(SpanStyle(color = NordColors.NordRedBright, fontWeight = FontWeight.ExtraBold)) {
                            append(trimmed)
                        }
                    }
                    isChordLine -> {
                        withStyle(SpanStyle(color = NordColors.Blue, fontWeight = FontWeight.Bold)) {
                            append(line)
                        }
                    }
                    else -> {
                        withStyle(SpanStyle(color = NordColors.TextPrimary)) {
                            append(line)
                        }
                    }
                }
                if (idx < lines.lastIndex) append('\n')
            }
        }
    }

    Surface(
        color = NordColors.Card,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, NordColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = styledText,
            fontFamily = FontFamily.Monospace,
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp * 1.34f).sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        )
    }
}

@Composable
private fun AttachmentCard(meta: AttachmentMeta, file: File?) {
    val isPdf = meta.type.contains("pdf", ignoreCase = true) || meta.name.endsWith(".pdf", ignoreCase = true)

    Surface(
        color = NordColors.Card,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, NordColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = meta.name,
                color = NordColors.TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )

            if (file == null || !file.exists()) {
                Text(
                    text = "Файл отсутствует на этом устройстве (локальные PDF/фото не передаются через облачную синхронизацию).",
                    color = NordColors.Amber,
                    fontSize = 12.sp
                )
            } else if (isPdf) {
                NativePdfViewer(file = file)
            } else {
                ZoomableImageViewer(file = file)
            }
        }
    }
}

@Composable
private fun ZoomableImageViewer(file: File) {
    var holder by remember(file.absolutePath) { mutableStateOf<DecodedBitmapHolder?>(null) }
    var scale by remember(file.absolutePath) { mutableFloatStateOf(1f) }
    val density = LocalDensity.current
    val screenWidthPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }.toInt()
    val maxDimPx = (screenWidthPx * 2).coerceIn(1080, 2048)

    DisposableEffect(file.absolutePath) {
        onDispose {
            val prev = holder
            holder = null
            prev?.bitmap?.let { if (!it.isRecycled) it.recycle() }
        }
    }

    LaunchedEffect(file.absolutePath) {
        val decoded = withContext(Dispatchers.IO) {
            runCatching {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
                var sample = 1
                while (boundsOpts.outWidth / sample > maxDimPx || boundsOpts.outHeight / sample > maxDimPx) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    if (!file.name.endsWith(".png", ignoreCase = true)) {
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                }
                BitmapFactory.decodeFile(file.absolutePath, decodeOpts)?.let { bmp ->
                    DecodedBitmapHolder(bmp, bmp.asImageBitmap())
                }
            }.getOrNull()
        }
        val prev = holder
        holder = decoded
        if (prev != null && prev !== decoded && !prev.bitmap.isRecycled) {
            prev.bitmap.recycle()
        }
    }

    val current = holder
    if (current == null || current.bitmap.isRecycled) {
        Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = NordColors.NordRed)
        }
    } else {
        Image(
            bitmap = current.imageBitmap,
            contentDescription = file.name,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .pointerInput(file.absolutePath) {
                    detectTapGestures(
                        onDoubleTap = { scale = if (scale > 1.1f) 1f else 1.85f }
                    )
                }
                .pointerInput(file.absolutePath) {
                    detectTransformGestures { _, _, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 3f)
                    }
                }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        )
    }
}

@Composable
private fun NativePdfViewer(file: File) {
    var pages by remember(file.absolutePath) { mutableStateOf<List<DecodedBitmapHolder>>(emptyList()) }
    var errorMsg by remember(file.absolutePath) { mutableStateOf<String?>(null) }
    var loading by remember(file.absolutePath) { mutableStateOf(true) }
    val density = LocalDensity.current
    val screenWidthPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }.toInt()
    val targetW = screenWidthPx.coerceIn(900, 1440)

    DisposableEffect(file.absolutePath) {
        onDispose {
            val prev = pages
            pages = emptyList()
            prev.forEach { if (!it.bitmap.isRecycled) it.bitmap.recycle() }
        }
    }

    LaunchedEffect(file.absolutePath) {
        loading = true
        errorMsg = null
        val rendered = mutableListOf<DecodedBitmapHolder>()
        val result = withContext(Dispatchers.IO) {
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val count = renderer.pageCount.coerceAtMost(24)
                        for (i in 0 until count) {
                            renderer.openPage(i).use { page ->
                                val targetH = ((page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)) * targetW).toInt().coerceAtLeast(1)
                                // Android PdfRenderer strictly requires ARGB_8888
                                val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                                Canvas(bmp).drawColor(android.graphics.Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                rendered.add(DecodedBitmapHolder(bmp, bmp.asImageBitmap()))
                            }
                        }
                    }
                }
                rendered.toList()
            }
        }
        result.onSuccess { newList ->
            val prev = pages
            pages = newList
            prev.forEach { if (!it.bitmap.isRecycled) it.bitmap.recycle() }
        }.onFailure { err ->
            rendered.forEach { if (!it.bitmap.isRecycled) it.bitmap.recycle() }
            errorMsg = err.message
        }
        loading = false
    }

    when {
        loading -> {
            Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NordColors.NordRed)
            }
        }
        errorMsg != null -> {
            Text("Ошибка открытия PDF: $errorMsg", color = NordColors.RedDanger, fontSize = 12.sp)
        }
        else -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pages.forEachIndexed { idx, holder ->
                    if (!holder.bitmap.isRecycled) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Image(
                                bitmap = holder.imageBitmap,
                                contentDescription = "Страница ${idx + 1}",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White)
                            )
                            Surface(
                                color = NordColors.Oled.copy(alpha = 0.75f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = "${idx + 1}/${pages.size}",
                                    color = NordColors.TextPrimary,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickChartDialog(
    song: Song,
    chartFontSp: Int,
    getAttachmentFile: (String) -> File?,
    onTranspose: (Int) -> Unit,
    onFontChange: (Int) -> Unit,
    onEditSong: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var filter by remember(song.id) { mutableStateOf("all") }
    val scrollState = rememberScrollState()
    val patchText = NordMidiMapper.formatNordPatch(song.program)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(color = NordColors.Bg, modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(bottom = screenBottomPadding())
                    .imePadding()
            ) {
                Surface(color = NordColors.BgElev) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                color = NordColors.TextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = patchText,
                                color = NordColors.NordRedBright,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = NordColors.TextMuted)
                        }
                    }
                }
                HorizontalDivider(color = NordColors.Border)

                ChartsStageView(
                    song = song,
                    chartFontSp = chartFontSp,
                    activeFilter = filter,
                    scrollState = scrollState,
                    getAttachmentFile = getAttachmentFile,
                    onSelectFilter = { filter = it },
                    onTranspose = onTranspose,
                    onFontChange = onFontChange,
                    onEditSong = {
                        onDismiss()
                        onEditSong(it)
                    },
                    bottomContentPadding = 24.dp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
