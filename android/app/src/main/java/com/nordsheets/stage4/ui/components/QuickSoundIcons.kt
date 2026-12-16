package com.nordsheets.stage4.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nordsheets.stage4.model.Song
import com.nordsheets.stage4.ui.theme.NordColors

/**
 * Набор иконок музыкальных инструментов для плиток «Избранных звуков».
 * Ключ хранится в [Song.icon]; пустая строка — автоопределение по названию/патчу.
 */
enum class QuickSoundIcon(
    val key: String,
    val label: String,
    val accent: Color
) {
    PIANO("piano", "Рояль", Color(0xFFFBBF24)),
    ORGAN("organ", "Орган", Color(0xFFFB923C)),
    SYNTH("synth", "Синтезатор", Color(0xFF38BDF8)),
    GUITAR("guitar", "Гитара", Color(0xFF34D399)),
    BASS("bass", "Бас", Color(0xFF2DD4BF)),
    STRINGS("strings", "Струнные", Color(0xFFA78BFA)),
    BRASS("brass", "Труба", Color(0xFFFACC15)),
    WIND("wind", "Флейта", Color(0xFF22D3EE)),
    VOCAL("vocal", "Вокал", Color(0xFFF472B6)),
    DRUMS("drums", "Ударные", Color(0xFFEF4444)),
    PAD("pad", "Пэд / эмбиент", Color(0xFF818CF8)),
    OTHER("other", "Другое", Color(0xFFA0A4AD));

    companion object {
        fun fromKey(key: String): QuickSoundIcon? =
            entries.firstOrNull { it.key == key.trim().lowercase() }

        /** Иконка для карточки: явный выбор пользователя, иначе подсказка по названию. */
        fun resolve(song: Song): QuickSoundIcon {
            fromKey(song.icon)?.let { return it }
            val text = song.title.lowercase()
            return when {
                text.containsAny("орган", "organ") -> ORGAN
                text.containsAny("рояль", "пиано", "форте", "piano", "grand", "ф-но") -> PIANO
                text.containsAny("бас", "bass") -> BASS
                text.containsAny("гитар", "guitar", "strum") -> GUITAR
                text.containsAny("струн", "скрип", "виолон", "strings", "string", "violin", "cello") -> STRINGS
                text.containsAny("сакс", "труб", "тромб", "горн", "brass", "trumpet", "horn", "sax") -> BRASS
                text.containsAny("флейт", "кларнет", "гобой", "дух", "flute", "wind", "clarinet") -> WIND
                text.containsAny("вокал", "голос", "микр", "vocal", "voice", "mic", "choir", "хор") -> VOCAL
                text.containsAny("удар", "бараб", "перкус", "drum", "perc") -> DRUMS
                text.containsAny("пэд", "эмбиент", "подуш", "pad", "ambient", "atmo") -> PAD
                text.containsAny("синт", "лид", "арп", "synth", "lead", "arp", "бит", "beat", "моно", "mono") -> SYNTH
                else -> OTHER
            }
        }

        private fun String.containsAny(vararg needles: String): Boolean =
            needles.any { contains(it) }
    }
}

/** Рисует минималистичную линейную иконку инструмента в квадрате 24×24. */
@Composable
fun QuickSoundGlyph(
    icon: QuickSoundIcon,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier) {
        val unit = size.minDimension / 24f
        scale(unit, unit, pivot = Offset.Zero) {
            val stroke = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            when (icon) {
                QuickSoundIcon.PIANO -> {
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(2.5f, 6f),
                        size = Size(19f, 12f),
                        cornerRadius = CornerRadius(2f, 2f),
                        style = stroke
                    )
                    drawLine(tint, Offset(8.6f, 6f), Offset(8.6f, 18f), 1.6f, StrokeCap.Round)
                    drawLine(tint, Offset(15.4f, 6f), Offset(15.4f, 18f), 1.6f, StrokeCap.Round)
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(7.2f, 6.2f),
                        size = Size(2.6f, 6f),
                        cornerRadius = CornerRadius(1f, 1f)
                    )
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(14.2f, 6.2f),
                        size = Size(2.6f, 6f),
                        cornerRadius = CornerRadius(1f, 1f)
                    )
                }

                QuickSoundIcon.ORGAN -> {
                    val heights = listOf(10f, 7f, 4.5f, 7f, 10f)
                    heights.forEachIndexed { i, h ->
                        val x = 3.6f + i * 3.6f
                        drawRoundRect(
                            color = tint,
                            topLeft = Offset(x, 19f - h),
                            size = Size(2.4f, h),
                            cornerRadius = CornerRadius(1.2f, 1.2f),
                            style = Stroke(width = 1.6f)
                        )
                    }
                    drawLine(tint, Offset(2.5f, 20.5f), Offset(21.5f, 20.5f), 1.8f, StrokeCap.Round)
                }

                QuickSoundIcon.SYNTH -> {
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(2.5f, 6.5f),
                        size = Size(19f, 11.5f),
                        cornerRadius = CornerRadius(2.5f, 2.5f),
                        style = stroke
                    )
                    drawCircle(tint, 1.5f, Offset(7.3f, 10.3f), style = Stroke(1.5f))
                    drawCircle(tint, 1.5f, Offset(12f, 10.3f), style = Stroke(1.5f))
                    drawCircle(tint, 1.5f, Offset(16.7f, 10.3f), style = Stroke(1.5f))
                    drawLine(tint, Offset(5.5f, 14.3f), Offset(18.5f, 14.3f), 1.5f, StrokeCap.Round)
                    listOf(8.4f, 11.2f, 14f, 16.8f).forEach { x ->
                        drawLine(tint, Offset(x, 14.3f), Offset(x, 16.8f), 1.3f, StrokeCap.Round)
                    }
                }

                QuickSoundIcon.GUITAR, QuickSoundIcon.BASS -> {
                    val isBass = icon == QuickSoundIcon.BASS
                    rotate(-42f, pivot = Offset(12f, 12f)) {
                        val bodyW = if (isBass) 8.2f else 10f
                        val bodyH = if (isBass) 6.8f else 8.2f
                        val bodyTop = if (isBass) 13.2f else 12.4f
                        drawRoundRect(
                            color = tint,
                            topLeft = Offset(12f - bodyW / 2f, bodyTop),
                            size = Size(bodyW, bodyH),
                            cornerRadius = CornerRadius(bodyW / 2.4f, bodyW / 2.4f),
                            style = stroke
                        )
                        drawLine(
                            tint,
                            Offset(12f, bodyTop),
                            Offset(12f, if (isBass) 2.6f else 3.6f),
                            1.8f,
                            StrokeCap.Round
                        )
                        drawRoundRect(
                            color = tint,
                            topLeft = Offset(10f, if (isBass) 1.8f else 2.6f),
                            size = Size(4f, 3.4f),
                            cornerRadius = CornerRadius(1.2f, 1.2f),
                            style = Stroke(1.5f)
                        )
                        drawCircle(
                            tint,
                            radius = if (isBass) 1.1f else 1.4f,
                            center = Offset(12f, bodyTop + bodyH / 2f + 0.4f),
                            style = Stroke(1.5f)
                        )
                        if (isBass) {
                            drawLine(
                                tint,
                                Offset(12f - bodyW / 2f + 1.6f, bodyTop + bodyH - 1.4f),
                                Offset(12f + bodyW / 2f - 1.6f, bodyTop + bodyH - 1.4f),
                                1.4f,
                                StrokeCap.Round
                            )
                        }
                    }
                }

                QuickSoundIcon.STRINGS -> {
                    drawOval(
                        color = tint,
                        topLeft = Offset(7.6f, 10f),
                        size = Size(8.8f, 11f),
                        style = Stroke(1.7f)
                    )
                    drawLine(tint, Offset(12f, 10f), Offset(12f, 4.4f), 1.8f, StrokeCap.Round)
                    drawCircle(tint, 1.5f, Offset(12f, 3f), style = Stroke(1.6f))
                    drawLine(tint, Offset(10.2f, 14.2f), Offset(10.2f, 17f), 1.4f, StrokeCap.Round)
                    drawLine(tint, Offset(13.8f, 14.2f), Offset(13.8f, 17f), 1.4f, StrokeCap.Round)
                    drawLine(tint, Offset(12f, 14.8f), Offset(12f, 18.6f), 1.2f, StrokeCap.Round)
                }

                QuickSoundIcon.BRASS -> {
                    val bell = Path().apply {
                        moveTo(8.2f, 8.4f)
                        cubicTo(5f, 8.4f, 2.8f, 10.2f, 2.8f, 12f)
                        cubicTo(2.8f, 13.8f, 5f, 15.6f, 8.2f, 15.6f)
                    }
                    drawPath(bell, tint, style = stroke)
                    drawLine(tint, Offset(8.2f, 12f), Offset(20.6f, 12f), 1.8f, StrokeCap.Round)
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(19.4f, 10.7f),
                        size = Size(2.1f, 2.6f),
                        cornerRadius = CornerRadius(0.8f, 0.8f)
                    )
                    drawLine(tint, Offset(11.8f, 7.4f), Offset(11.8f, 12f), 1.7f, StrokeCap.Round)
                    drawLine(tint, Offset(14.6f, 7.4f), Offset(14.6f, 12f), 1.7f, StrokeCap.Round)
                    drawCircle(tint, 1.1f, Offset(11.8f, 6.9f), style = Stroke(1.4f))
                    drawCircle(tint, 1.1f, Offset(14.6f, 6.9f), style = Stroke(1.4f))
                }

                QuickSoundIcon.WIND -> {
                    drawLine(tint, Offset(4.2f, 12.4f), Offset(21f, 12.4f), 2f, StrokeCap.Round)
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(2.2f, 10.6f),
                        size = Size(3.4f, 3.6f),
                        cornerRadius = CornerRadius(1f, 1f),
                        style = Stroke(1.5f)
                    )
                    listOf(8.6f, 12.4f, 16.2f).forEach { x ->
                        drawLine(tint, Offset(x, 6.5f), Offset(x, 11.4f), 1.4f, StrokeCap.Round)
                        drawCircle(tint, 1.7f, Offset(x, 5.6f), style = Stroke(1.5f))
                    }
                }

                QuickSoundIcon.VOCAL -> {
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(9f, 2.8f),
                        size = Size(6f, 10.4f),
                        cornerRadius = CornerRadius(3f, 3f),
                        style = stroke
                    )
                    val cradle = Path().apply {
                        moveTo(7.4f, 10.4f)
                        cubicTo(7.4f, 14.8f, 16.6f, 14.8f, 16.6f, 10.4f)
                    }
                    drawPath(cradle, tint, style = stroke)
                    drawLine(tint, Offset(12f, 14.8f), Offset(12f, 19.4f), 1.8f, StrokeCap.Round)
                    drawLine(tint, Offset(8.4f, 20.4f), Offset(15.6f, 20.4f), 1.8f, StrokeCap.Round)
                }

                QuickSoundIcon.DRUMS -> {
                    drawOval(
                        color = tint,
                        topLeft = Offset(3.8f, 6.4f),
                        size = Size(16.4f, 5.4f),
                        style = Stroke(1.7f)
                    )
                    drawLine(tint, Offset(3.8f, 9.1f), Offset(3.8f, 15.4f), 1.7f, StrokeCap.Round)
                    drawLine(tint, Offset(20.2f, 9.1f), Offset(20.2f, 15.4f), 1.7f, StrokeCap.Round)
                    val bottom = Path().apply {
                        moveTo(3.8f, 15.4f)
                        cubicTo(3.8f, 19f, 20.2f, 19f, 20.2f, 15.4f)
                    }
                    drawPath(bottom, tint, style = stroke)
                    drawLine(tint, Offset(4.2f, 3.2f), Offset(11.4f, 7.6f), 1.6f, StrokeCap.Round)
                    drawLine(tint, Offset(19.8f, 3.2f), Offset(12.6f, 7.6f), 1.6f, StrokeCap.Round)
                }

                QuickSoundIcon.PAD -> {
                    val wave = Path().apply {
                        moveTo(2.6f, 12f)
                        cubicTo(6f, 4.6f, 9f, 4.6f, 12f, 12f)
                        cubicTo(15f, 19.4f, 18f, 19.4f, 21.4f, 12f)
                    }
                    drawPath(wave, tint, style = stroke)
                    val wave2 = Path().apply {
                        moveTo(2.6f, 17.2f)
                        cubicTo(5f, 13.6f, 7f, 13.6f, 9f, 17.2f)
                        cubicTo(11f, 20.8f, 13f, 20.8f, 15f, 17.2f)
                    }
                    drawPath(wave2, tint.copy(alpha = 0.65f), style = Stroke(1.5f, cap = StrokeCap.Round))
                }

                QuickSoundIcon.OTHER -> {
                    drawOval(
                        color = tint,
                        topLeft = Offset(5f, 15.2f),
                        size = Size(5.4f, 4.2f)
                    )
                    drawLine(tint, Offset(10.2f, 17.2f), Offset(10.2f, 4.2f), 1.9f, StrokeCap.Round)
                    val flag = Path().apply {
                        moveTo(10.2f, 4.2f)
                        cubicTo(14.2f, 4.8f, 16.4f, 7.4f, 15.4f, 11.2f)
                    }
                    drawPath(flag, tint, style = Stroke(1.9f, cap = StrokeCap.Round))
                }
            }
        }
    }
}

/** Компактный горизонтальный выбор иконки для редактора избранного звука. */
@Composable
fun QuickSoundIconPicker(
    selectedKey: String,
    onSelect: (String) -> Unit
) {
    val selected = QuickSoundIcon.fromKey(selectedKey)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Иконка",
                color = NordColors.TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = selected?.label ?: "Авто",
                color = selected?.accent ?: NordColors.Amber,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 0.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "auto") {
                QuickIconChoice(
                    selected = selectedKey.isBlank(),
                    accent = NordColors.Amber,
                    label = "Авто",
                    onClick = { onSelect("") }
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = "Авто",
                        tint = if (selectedKey.isBlank()) NordColors.Amber else NordColors.TextMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            items(QuickSoundIcon.entries, key = { it.key }) { icon ->
                val isSelected = selected == icon
                QuickIconChoice(
                    selected = isSelected,
                    accent = icon.accent,
                    label = icon.label,
                    onClick = { onSelect(icon.key) }
                ) {
                    QuickSoundGlyph(
                        icon = icon,
                        tint = if (isSelected) icon.accent else NordColors.TextMuted,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickIconChoice(
    selected: Boolean,
    accent: Color,
    label: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) accent.copy(alpha = 0.18f) else NordColors.BgElev,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) accent else NordColors.BorderStrong
        ),
        modifier = Modifier
            .size(48.dp)
            .semantics { contentDescription = label }
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}
