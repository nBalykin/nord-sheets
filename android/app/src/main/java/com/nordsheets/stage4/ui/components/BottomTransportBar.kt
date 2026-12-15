package com.nordsheets.stage4.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onCenterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val total = setlist.songs.size
    val activeIdx = if (activeSong == null) -1 else setlist.songs.indexOfFirst { it.id == activeSong.id }
    val counterText = if (activeIdx >= 0) "${activeIdx + 1} / $total" else "0 / $total"
    val patchText = if (activeSong != null) NordMidiMapper.formatNordPatch(activeSong.program) else "—"

    Surface(
        color = NordColors.BgElev,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = NordColors.BorderStrong)

            if (activeSong != null && activeSong.note.isNotBlank()) {
                Surface(
                    color = NordColors.NordRedTonal,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = activeSong.note,
                        color = NordColors.NordRedOnTonal,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onPrev,
                    enabled = total > 0,
                    color = NordColors.CardHover,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NordColors.BorderStrong)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Предыдущая песня",
                        tint = NordColors.TextPrimary,
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .size(26.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = activeSong != null, onClick = onCenterClick)
                        .padding(horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = activeSong?.title ?: "Выберите песню",
                        color = NordColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = patchText,
                            color = NordColors.NordRedBright,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = counterText,
                            color = NordColors.TextMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    onClick = onNext,
                    enabled = total > 0,
                    color = NordColors.CardHover,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NordColors.BorderStrong)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Следующая песня",
                        tint = NordColors.TextPrimary,
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .size(26.dp)
                    )
                }
            }
        }
    }
}
