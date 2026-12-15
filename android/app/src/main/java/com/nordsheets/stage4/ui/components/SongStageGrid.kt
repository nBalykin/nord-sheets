package com.nordsheets.stage4.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.nordsheets.stage4.midi.NordMidiMapper
import com.nordsheets.stage4.model.Setlist
import com.nordsheets.stage4.model.Song
import com.nordsheets.stage4.ui.UiMode
import com.nordsheets.stage4.ui.theme.NordColors

@Composable
fun SongStageGrid(
    setlist: Setlist,
    activeSongId: String?,
    uiMode: UiMode,
    onSongClick: (String) -> Unit,
    onBadgeTap: (String) -> Unit,
    onOpenQuickChart: (String) -> Unit,
    onEditSong: (String) -> Unit,
    onDuplicateSong: (String) -> Unit,
    onDeleteSong: (String) -> Unit,
    onReorderSong: (Int, Int) -> Unit,
    onStartDragHaptic: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDeleteSong by remember { mutableStateOf<Song?>(null) }
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    if (setlist.songs.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Сет-лист пуст. Нажмите «+ Песня».",
                color = NordColors.TextMuted,
                fontSize = 14.sp
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 160.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(
            setlist.songs,
            key = { _, song -> song.id },
            contentType = { _, _ -> uiMode }
        ) { index, song ->
            val isActive = song.id == activeSongId
            val isDragging = draggingIndex == index
            val patchText = remember(song.program) { NordMidiMapper.formatNordPatch(song.program) }
            val metaLine = remember(song.key, song.bpm, song.ccList) {
                val enabledCcCount = song.ccList.count { it.enabled }
                buildList {
                    if (song.key.isNotBlank()) add(song.key)
                    if (song.bpm.isNotBlank()) add("${song.bpm} BPM")
                    if (enabledCcCount > 0) add("$enabledCcCount CC")
                }.joinToString(" · ")
            }
            val hasChart = remember(song.chartText, song.ireal, song.attachments) {
                song.chartText.isNotBlank() ||
                    (song.ireal != null && song.ireal.raw.isNotBlank()) ||
                    song.attachments.isNotEmpty()
            }

            val dragModifier = if (uiMode == UiMode.EDIT) {
                Modifier
                    .zIndex(if (isDragging) 10f else 0f)
                    .graphicsLayer {
                        if (isDragging) {
                            translationY = dragOffsetY
                            scaleX = 1.02f
                            scaleY = 1.02f
                        }
                    }
                    .pointerInput(song.id, setlist.songs.size) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                draggingIndex = index
                                dragOffsetY = 0f
                                onStartDragHaptic()
                            },
                            onDragEnd = {
                                draggingIndex = null
                                dragOffsetY = 0f
                            },
                            onDragCancel = {
                                draggingIndex = null
                                dragOffsetY = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragOffsetY += dragAmount.y
                                val cur = draggingIndex ?: return@detectDragGesturesAfterLongPress
                                val stepPx = 150f
                                if (dragOffsetY > stepPx && cur < setlist.songs.lastIndex) {
                                    onReorderSong(cur, cur + 1)
                                    draggingIndex = cur + 1
                                    dragOffsetY -= stepPx
                                } else if (dragOffsetY < -stepPx && cur > 0) {
                                    onReorderSong(cur, cur - 1)
                                    draggingIndex = cur - 1
                                    dragOffsetY += stepPx
                                }
                            }
                        )
                    }
            } else {
                Modifier
            }

            Surface(
                color = if (isActive) NordColors.CardHover else NordColors.Card,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = if (isActive) 1.5.dp else 1.dp,
                    color = if (isActive) NordColors.NordRed else NordColors.Border
                ),
                modifier = dragModifier
                    .fillMaxWidth()
                    .pointerInput(song.id, uiMode) {
                        detectTapGestures(
                            onTap = {
                                if (uiMode == UiMode.EDIT) onEditSong(song.id)
                                else onSongClick(song.id)
                            }
                        )
                    }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (uiMode == UiMode.EDIT) {
                            Icon(
                                imageVector = Icons.Rounded.DragHandle,
                                contentDescription = "Перетащить",
                                tint = NordColors.TextDim,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    color = if (isActive) NordColors.NordRedOnTonal else NordColors.TextDim,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = song.title,
                                    color = NordColors.TextPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (metaLine.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = metaLine,
                                    color = NordColors.TextMuted,
                                    fontSize = 12.sp
                                )
                            }

                            if (song.note.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = song.note,
                                    color = NordColors.TextDim,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (hasChart && uiMode == UiMode.STAGE) {
                            Surface(
                                onClick = { onOpenQuickChart(song.id) },
                                color = if (isActive) NordColors.NordRedTonal else NordColors.BgElev,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isActive) NordColors.NordRedBright.copy(alpha = 0.45f) else NordColors.Border
                                )
                            ) {
                                Box(modifier = Modifier.padding(7.dp)) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = "Открыть ноты",
                                        tint = if (isActive) NordColors.NordRedOnTonal else NordColors.TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Nord Patch Badge (double tap opens editor in Stage mode)
                        Surface(
                            color = NordColors.Oled,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isActive) NordColors.NordRedBright else NordColors.BorderStrong
                            ),
                            modifier = Modifier.pointerInput(song.id) {
                                detectTapGestures(onTap = { onBadgeTap(song.id) })
                            }
                        ) {
                            Text(
                                text = patchText,
                                color = if (song.program.enabled) NordColors.NordRedBright else NordColors.TextMuted,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (uiMode == UiMode.EDIT) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onReorderSong(index, index - 1) },
                                enabled = index > 0,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Вверх", tint = NordColors.TextMuted)
                            }
                            IconButton(
                                onClick = { onReorderSong(index, index + 1) },
                                enabled = index < setlist.songs.lastIndex,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Вниз", tint = NordColors.TextMuted)
                            }
                            IconButton(
                                onClick = { onEditSong(song.id) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Редактировать", tint = NordColors.TextPrimary)
                            }
                            IconButton(
                                onClick = { onDuplicateSong(song.id) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Дублировать", tint = NordColors.TextMuted)
                            }
                            IconButton(
                                onClick = { pendingDeleteSong = song },
                                enabled = !setlist.locked,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Удалить",
                                    tint = if (setlist.locked) NordColors.TextDim else NordColors.RedDanger
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteSong?.let { songToDel ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSong = null },
            containerColor = NordColors.Card,
            title = { Text("Удалить песню?", color = NordColors.TextPrimary) },
            text = { Text("Удалить «${songToDel.title}» из сет-листа?", color = NordColors.TextMuted) },
            confirmButton = {
                TextButton(onClick = {
                    val id = songToDel.id
                    pendingDeleteSong = null
                    onDeleteSong(id)
                }) { Text("Удалить", color = NordColors.RedDanger) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSong = null }) { Text("Отмена") }
            }
        )
    }
}
