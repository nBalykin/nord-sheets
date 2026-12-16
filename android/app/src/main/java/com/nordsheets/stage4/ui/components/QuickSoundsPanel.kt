package com.nordsheets.stage4.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nordsheets.stage4.midi.NordMidiMapper
import com.nordsheets.stage4.model.Song
import com.nordsheets.stage4.ui.theme.NordColors

/**
 * «Избранные звуки»: полноэкранная панель с крупными кнопками заранее назначенных патчей.
 * Тап по плитке отправляет MIDI и закрывает панель. В режиме правки плитки открывают редактор,
 * доступны удаление и добавление новых звуков.
 */
@Composable
fun QuickSoundsPanel(
    sounds: List<Song>,
    onTrigger: (String) -> Unit,
    onEdit: (String?) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var editMode by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Song?>(null) }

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
                            .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Star, null, tint = NordColors.Amber, modifier = Modifier.size(22.dp))
                        Text(
                            text = "Избранные звуки",
                            color = NordColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 8.dp)
                        )
                        IconButton(onClick = { editMode = !editMode }) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Правка",
                                tint = if (editMode) NordColors.NordRedOnTonal else NordColors.TextMuted
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = NordColors.TextMuted)
                        }
                    }
                }
                HorizontalDivider(color = NordColors.Border)

                if (sounds.isEmpty() && !editMode) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Пока пусто. Нажмите ✎ вверху, чтобы назначить базовые патчи для быстрого доступа.",
                            color = NordColors.TextMuted,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(sounds, key = { it.id }) { snd ->
                            SoundTile(
                                song = snd,
                                editMode = editMode,
                                onClick = { if (editMode) onEdit(snd.id) else onTrigger(snd.id) },
                                onDelete = { pendingDelete = snd }
                            )
                        }
                        if (editMode) {
                            item(span = { GridItemSpan(2) }) {
                                Surface(
                                    onClick = { onEdit(null) },
                                    color = NordColors.NordRedTonal,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, NordColors.NordRedBright.copy(alpha = 0.32f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Rounded.Add, null, tint = NordColors.NordRedOnTonal)
                                        Text(
                                            text = "Добавить звук",
                                            color = NordColors.NordRedOnTonal,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(start = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        pendingDelete?.let { snd ->
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { pendingDelete = null },
                containerColor = NordColors.CardHover,
                title = { Text("Удалить «${snd.title}»?", color = NordColors.TextPrimary) },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = {
                        onDelete(snd.id)
                        pendingDelete = null
                    }) { Text("Удалить", color = NordColors.NordRedOnTonal) }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(onClick = { pendingDelete = null }) {
                        Text("Отмена", color = NordColors.TextMuted)
                    }
                }
            )
        }
    }
}

@Composable
private fun SoundTile(
    song: Song,
    editMode: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val patchText = remember(song.program) { NordMidiMapper.formatNordPatch(song.program) }
    val instrument = remember(song.icon, song.title) { QuickSoundIcon.resolve(song) }
    Surface(
        onClick = onClick,
        color = NordColors.Card,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (editMode) NordColors.BorderStrong else NordColors.Amber.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(108.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = if (editMode) 28.dp else 0.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(
                                color = instrument.accent.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        QuickSoundGlyph(
                            icon = instrument,
                            tint = instrument.accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Text(
                        text = song.title,
                        color = NordColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 10.dp)
                    )
                }
                Surface(
                    color = NordColors.Oled,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, androidx.compose.ui.graphics.Color(0x30FFFFFF))
                ) {
                    Text(
                        text = patchText,
                        color = androidx.compose.ui.graphics.Color(0xFFD1D5DB),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            if (editMode) {
                Surface(
                    onClick = onDelete,
                    color = NordColors.SurfaceHighest,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Удалить",
                            tint = NordColors.TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

