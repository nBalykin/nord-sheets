package com.nordsheets.stage4.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nordsheets.stage4.midi.NordMidiMapper
import com.nordsheets.stage4.model.Setlist
import com.nordsheets.stage4.model.Song
import com.nordsheets.stage4.ui.theme.NordColors

@Composable
fun BottomTransportBar(
    setlist: Setlist,
    activeSong: Song?,
    chartsFocusActive: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onCenterClick: () -> Unit,
    onOpenQuickChart: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val total = setlist.songs.size
    val activeIdx = if (activeSong == null) -1 else setlist.songs.indexOfFirst { it.id == activeSong.id }
    val counterText = if (activeIdx >= 0) "${activeIdx + 1} / $total" else "0 / $total"
    val patchText = if (activeSong != null) NordMidiMapper.formatNordPatch(activeSong.program) else "—"
    val activeHasChart = activeSong != null && (
        activeSong.chartText.isNotBlank() ||
            (activeSong.ireal != null && activeSong.ireal.raw.isNotBlank()) ||
            activeSong.attachments.isNotEmpty()
        )
    val nextSong = when {
        total == 0 -> null
        activeIdx < 0 -> setlist.songs.firstOrNull()
        activeIdx + 1 < total -> setlist.songs[activeIdx + 1]
        else -> null
    }

    Surface(
        color = NordColors.BgElev,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.windowInsetsPadding(
                WindowInsets.navigationBars.union(
                    WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                )
            )
        ) {
            HorizontalDivider(color = NordColors.BorderStrong)

            // Active song stage note strip
            if (activeSong != null && activeSong.note.isNotBlank()) {
                Surface(
                    color = NordColors.AmberBg,
                    border = BorderStroke(1.dp, NordColors.Amber.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, top = 8.dp)
                ) {
                    Text(
                        text = activeSong.note,
                        color = NordColors.Amber,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Next song strip in Music Stand focus mode
            if (chartsFocusActive && total > 0) {
                Surface(
                    onClick = onNext,
                    enabled = nextSong != null,
                    color = NordColors.Card,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NordColors.Border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, top = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (nextSong != null) {
                            Text(
                                text = "Далее →",
                                color = NordColors.TextDim,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = nextSong.title,
                                color = NordColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = NordMidiMapper.formatNordPatch(nextSong.program),
                                color = NordColors.NordRedOnTonal,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        } else {
                            Text(
                                text = "Конец сет-листа",
                                color = NordColors.TextDim,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Stage-sized 1.5x Transport Row (78dp tall hit targets)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onPrev,
                    enabled = total > 0,
                    color = NordColors.CardHover,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NordColors.BorderStrong),
                    modifier = Modifier
                        .width(76.dp)
                        .height(78.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Предыдущая песня",
                            tint = NordColors.TextPrimary,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                Surface(
                    onClick = onCenterClick,
                    enabled = activeSong != null,
                    color = NordColors.Card,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NordColors.Border),
                    modifier = Modifier
                        .weight(1f)
                        .height(78.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            modifier = Modifier.heightIn(min = 26.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = activeSong?.title ?: "Выберите песню",
                                color = NordColors.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (activeHasChart && !chartsFocusActive && activeSong != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(NordColors.NordRedTonal)
                                        .border(1.dp, NordColors.NordRedBright.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                        .clickable { onOpenQuickChart(activeSong.id) }
                                        .padding(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = "Открыть ноты",
                                        tint = NordColors.NordRedOnTonal,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = patchText,
                                color = NordColors.NordRedBright,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = counterText,
                                color = NordColors.TextMuted,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Surface(
                    onClick = onNext,
                    enabled = total > 0,
                    color = NordColors.CardHover,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NordColors.BorderStrong),
                    modifier = Modifier
                        .width(76.dp)
                        .height(78.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Следующая песня",
                            tint = NordColors.TextPrimary,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }
        }
    }
}
