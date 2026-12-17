package com.nordsheets.stage4.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nordsheets.stage4.model.Song
import com.nordsheets.stage4.ui.theme.NordColors

/** Строит [ImageVector] из SVG-пути (viewport 24×24 для MDI, 512×512 для game-icons). */
private fun iconVector(pathData: String, viewport: Float): ImageVector =
    ImageVector.Builder(
        name = "quick-sound",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = viewport,
        viewportHeight = viewport
    ).addPath(PathParser().parsePathString(pathData).toNodes(), PathFillType.NonZero, fill = SolidColor(Color.White)).build()

private fun mdiVector(pathData: String): ImageVector = iconVector(pathData, 24f)

/** Глиф из Game-icons.net (CC BY 3.0), viewport 512×512. */
internal fun gameIconVector(pathData: String): ImageVector = iconVector(pathData, 512f)

/**
 * Набор иконок музыкальных инструментов для плиток «Избранных звуков».
 * SVG-пути из Material Design Icons v7.4.47 (Apache 2.0) и Game-icons.net (CC BY 3.0,
 * авторы Delapouite, Lorc, Skoll и др. — https://game-icons.net) — без новых зависимостей.
 * Ключ хранится в [Song.icon]; пустая строка — автоопределение по названию/патчу.
 * Существующие ключи (piano, organ, synth, guitar, bass, strings, brass, wind, vocal,
 * drums, pad, other) не переименовывать — они уже сохранены в пользовательских данных.
 */
enum class QuickSoundIcon(
    val key: String,
    val label: String,
    val accent: Color,
    val imageVector: ImageVector
) {
    // Клавишные
    PIANO("piano", "Пианино", Color(0xFFFBBF24), mdiVector("M20 2H4C2.9 2 2 2.9 2 4V20C2 21.11 2.9 22 4 22H20C21.11 22 22 21.11 22 20V4C22 2.9 21.11 2 20 2M14.74 14H15V20H9V14H9.31C9.86 14 10.3 13.56 10.3 13V4H13.75V13C13.75 13.56 14.19 14 14.74 14M4 4H6.8V13C6.8 13.56 7.24 14 7.79 14H8V20H4V4M20 20H16V14H16.26C16.81 14 17.25 13.56 17.25 13V4H20V20Z")),
    GRAND("grand", "Рояль", Color(0xFFFCD34D), QuickSoundIconData.GRAND_PIANO),
    EPIANO("epiano", "El. piano", Color(0xFFF59E0B), QuickSoundIconData.MUSICAL_KEYBOARD),
    KEYS("keys", "Клавиши", Color(0xFFFDE68A), QuickSoundIconData.PIANO_KEYS),
    ORGAN("organ", "Орган / Hammond", Color(0xFFFB923C), QuickSoundIconData.PIPE_ORGAN),
    ACCORDION("accordion", "Аккордеон", Color(0xFFFF8A4C), QuickSoundIconData.ACCORDION),
    SYNTH("synth", "Синтезатор", Color(0xFF38BDF8), mdiVector("M11 22V6.83L2 16V13.17L13 2V17.17L22 8V10.83L11 22Z")),
    PAD("pad", "Пэд / эмбиент", Color(0xFF818CF8), mdiVector("M16.5,21C13.5,21 12.31,16.76 11.05,12.28C10.14,9.04 9,5 7.5,5C4.11,5 4,11.93 4,12H2C2,11.63 2.06,3 7.5,3C10.5,3 11.71,7.25 12.97,11.74C13.83,14.8 15,19 16.5,19C19.94,19 20.03,12.07 20.03,12H22.03C22.03,12.37 21.97,21 16.5,21Z")),
    WAVE("wave", "Форма волны", Color(0xFF7DD3FC), QuickSoundIconData.AMPLITUDE),
    ARP("arp", "Арпеджио", Color(0xFF6366F1), QuickSoundIconData.MUSIC_SPELL),

    // Гитары и струнные
    GUITAR("guitar", "Гитара", Color(0xFF34D399), mdiVector("M19.59,3H22V5H20.41L16.17,9.24C15.8,8.68 15.32,8.2 14.76,7.83L19.59,3M12,8A4,4 0 0,1 16,12C16,13.82 14.77,15.42 13,15.87V16A5,5 0 0,1 8,21A5,5 0 0,1 3,16A5,5 0 0,1 8,11H8.13C8.58,9.24 10.17,8 12,8M12,10.5A1.5,1.5 0 0,0 10.5,12A1.5,1.5 0 0,0 12,13.5A1.5,1.5 0 0,0 13.5,12A1.5,1.5 0 0,0 12,10.5M6.94,14.24L6.23,14.94L9.06,17.77L9.77,17.06L6.94,14.24Z")),
    ACOUSTIC("acoustic", "Акустика", Color(0xFF6EE7B7), QuickSoundIconData.GUITAR),
    ELECTRIC("electric", "Электрогитара", Color(0xFF10B981), mdiVector("M19.59,3H22V5H20.41L15.12,10.29L13.71,8.9L19.59,3M12,9C12.26,9 12.5,9.1 12.71,9.3L14.71,11.3C14.89,11.5 15,11.73 15,12L14.9,12.4L10.9,20.4C10.71,20.75 10.36,20.93 10,20.93C9.65,20.93 9.29,20.75 9.11,20.4L7.25,16.7L3.55,14.9C3.18,14.7 3,14.35 3,14C3,13.65 3.18,13.3 3.55,13.1L11.55,9.1C11.69,9 11.84,9 12,9M9.35,11.82L8.65,12.5L11.5,15.35L12.18,14.65L9.35,11.82M7.94,13.23L7.23,13.94L10.06,16.77L10.77,16.06L7.94,13.23Z")),
    BASS("bass", "Бас", Color(0xFF2DD4BF), mdiVector("M19.59,3H22V5H20.41L16.17,9.24C15.8,8.68 15.32,8.2 14.76,7.83L19.59,3M12,8A4,4 0 0,1 16,12C16,13.82 14.77,15.42 13,15.87V16A5,5 0 0,1 8,21A5,5 0 0,1 3,16A5,5 0 0,1 8,11H8.13C8.58,9.24 10.17,8 12,8M12,10.5A1.5,1.5 0 0,0 10.5,12A1.5,1.5 0 0,0 12,13.5A1.5,1.5 0 0,0 13.5,12A1.5,1.5 0 0,0 12,10.5M6.94,14.24L6.23,14.94L9.06,17.77L9.77,17.06L6.94,14.24Z")),
    BANJO("banjo", "Банджо", Color(0xFF84CC16), QuickSoundIconData.BANJO),
    STRINGS("strings", "Струнные", Color(0xFFA78BFA), mdiVector("M11,2A1,1 0 0,0 10,3V5L10,9A0.5,0.5 0 0,0 10.5,9.5H12A0.5,0.5 0 0,1 12.5,10A0.5,0.5 0 0,1 12,10.5H10.5C9.73,10.5 9,9.77 9,9V5.16C7.27,5.6 6,7.13 6,9V10.5A2.5,2.5 0 0,1 8.5,13A2.5,2.5 0 0,1 6,15.5V17C6,19.77 8.23,22 11,22H13C15.77,22 18,19.77 18,17V15.5A2.5,2.5 0 0,1 15.5,13A2.5,2.5 0 0,1 18,10.5V9C18,6.78 16.22,5 14,5V3A1,1 0 0,0 13,2H11M10.75,16.5H13.25L12.75,20H11.25L10.75,16.5Z")),
    VIOLIN("violin", "Скрипка", Color(0xFFC4B5FD), QuickSoundIconData.VIOLIN),
    VIOLA("viola", "Альт", Color(0xFF8B5CF6), QuickSoundIconData.VIOLA),
    HARP("harp", "Арфа", Color(0xFFE879F9), QuickSoundIconData.HARP),

    // Духовые
    BRASS("brass", "Медь / духовые", Color(0xFFFACC15), mdiVector("M22 6C21 11 15 11 15 11H4C3 11 2 10 2 10H1V14H2C2 14 3 13 4 13H4.3C4.1 13.3 4 13.6 4 14V16C4 17.1 4.9 18 6 18H7V19H9V18H10V19H12V18H13V19H15V18H16C17.1 18 18 17.1 18 16V14C18 13.9 18 13.7 17.9 13.6C19.6 14.2 21.4 15.4 22 18H23V6H22M6 16.5C5.7 16.5 5.5 16.3 5.5 16V14C5.5 13.7 5.7 13.5 6 13.5H7V16.5H6M9 16.5V13.5H10V16.5H9M12 16.5V13.5H13V16.5H12M16.5 16C16.5 16.3 16.3 16.5 16 16.5H15V13.5H16C16.3 13.5 16.5 13.7 16.5 14V16M9 10H7V9H9V10M12 10H10V9H12V10M15 10H13V9H15V10Z")),
    TRUMPET("trumpet", "Труба", Color(0xFFFDE047), QuickSoundIconData.TRUMPET),
    TROMBONE("trombone", "Тромбон", Color(0xFFEAB308), QuickSoundIconData.TROMBONE),
    TUBA("tuba", "Туба", Color(0xFFD97706), QuickSoundIconData.TUBA),
    HORN("horn", "Валторна", Color(0xFFF59E0B), QuickSoundIconData.FRENCH_HORN),
    HUNTING("hunting", "Охотничий рог", Color(0xFFD6A15C), QuickSoundIconData.HUNTING_HORN),
    SAX("sax", "Саксофон", Color(0xFFF472B6), QuickSoundIconData.SAXOPHONE),
    WIND("wind", "Духовые", Color(0xFF22D3EE), mdiVector("M4,2A1,1 0 0,0 3,3A1,1 0 0,0 4,4A3,3 0 0,1 7,7V8.66L7,15.5C7,19.1 9.9,22 13.5,22C17.1,22 20,19.1 20,15.5V13A1,1 0 0,0 21,12A1,1 0 0,0 20,11H14A1,1 0 0,0 13,12A1,1 0 0,0 14,13V15A1,1 0 0,1 13,16A1,1 0 0,1 12,15V11A1,1 0 0,0 13,10A1,1 0 0,0 12,9V8A1,1 0 0,0 13,7A1,1 0 0,0 12,6V5.5A3.5,3.5 0 0,0 8.5,2H4Z")),
    FLUTE("flute", "Флейта", Color(0xFF67E8F9), QuickSoundIconData.FLUTE),
    CLARINET("clarinet", "Кларнет", Color(0xFF22D3EE), QuickSoundIconData.CLARINET),
    BASSOON("bassoon", "Фагот", Color(0xFF06B6D4), QuickSoundIconData.BASSOON),
    PANFLUTE("panflute", "Пан-флейта", Color(0xFF0EA5E9), QuickSoundIconData.PAN_FLUTE),

    // Голос
    VOCAL("vocal", "Вокал", Color(0xFFF472B6), mdiVector("M9,3A4,4 0 0,1 13,7H5A4,4 0 0,1 9,3M11.84,9.82L11,18H10V19A2,2 0 0,0 12,21A2,2 0 0,0 14,19V14A4,4 0 0,1 18,10H20L19,11L20,12H18A2,2 0 0,0 16,14V19A4,4 0 0,1 12,23A4,4 0 0,1 8,19V18H7L6.16,9.82C5.67,9.32 5.31,8.7 5.13,8H12.87C12.69,8.7 12.33,9.32 11.84,9.82M9,11A1,1 0 0,0 8,12A1,1 0 0,0 9,13A1,1 0 0,0 10,12A1,1 0 0,0 9,11Z")),
    MIC("mic", "Микрофон", Color(0xFFF9A8D4), QuickSoundIconData.MICROPHONE),
    RETROMIC("retromic", "Ретро-микрофон", Color(0xFFFBCFE8), QuickSoundIconData.OLD_MICROPHONE),
    SING("sing", "Вокализ", Color(0xFFDB2777), QuickSoundIconData.SING),

    // Ударные и перкуссия
    DRUMS("drums", "Ударные", Color(0xFFEF4444), QuickSoundIconData.DRUM_KIT),
    TAMBOURINE("tambourine", "Тамбурин", Color(0xFFFB7185), QuickSoundIconData.TAMBOURINE),
    MARACAS("maracas", "Маракасы", Color(0xFFF43F5E), QuickSoundIconData.MARACAS),
    GONG("gong", "Гонг", Color(0xFFDC2626), QuickSoundIconData.GONG),
    XYLOPHONE("xylophone", "Ксилофон", Color(0xFFF87171), QuickSoundIconData.XYLOPHONE),

    // Прочее
    NOTES("notes", "Ноты", Color(0xFF94A3B8), QuickSoundIconData.MUSICAL_NOTES),
    SCORE("score", "Партитура", Color(0xFFCBD5E1), QuickSoundIconData.MUSICAL_SCORE),
    WAVES("waves", "Волны", Color(0xFF60A5FA), QuickSoundIconData.SOUND_WAVES),
    OTHER("other", "Другое", Color(0xFFA0A4AD), mdiVector("M12 3V13.55C11.41 13.21 10.73 13 10 13C7.79 13 6 14.79 6 17S7.79 21 10 21 14 19.21 14 17V7H18V3H12Z"));

    companion object {
        fun fromKey(key: String): QuickSoundIcon? =
            entries.firstOrNull { it.key == key.trim().lowercase() }

        /** Иконка для карточки: явный выбор пользователя, иначе подсказка по названию. */
        fun resolve(song: Song): QuickSoundIcon {
            fromKey(song.icon)?.let { return it }
            val text = song.title.lowercase()
            return when {
                text.containsAny("орган", "organ", "хаммонд", "hammond") -> ORGAN
                text.containsAny("аккордеон", "баян", "гармон", "accordion") -> ACCORDION
                text.containsAny("рояль", "grand") -> GRAND
                text.containsAny("электропиано", "электро-пиано", "electric piano", "rhodes", "родес", "wurl", "epiano") -> EPIANO
                text.containsAny("пианино", "пиано", "форте", "piano", "ф-но") -> PIANO
                text.containsAny("банджо", "banjo") -> BANJO
                text.containsAny("электрогитар", "electric guitar") -> ELECTRIC
                text.containsAny("акуст", "acoustic") -> ACOUSTIC
                text.containsAny("бас", "bass") -> BASS
                text.containsAny("гитар", "guitar", "strum") -> GUITAR
                text.containsAny("арф", "harp") -> HARP
                text.containsAny("скрип", "violin") -> VIOLIN
                text.containsAny("альт", "виолончел", "cello", "viola") -> VIOLA
                text.containsAny("струн", "strings", "string") -> STRINGS
                text.containsAny("сакс", "sax") -> SAX
                text.containsAny("тромбон", "trombone") -> TROMBONE
                text.containsAny("туба", "tuba") -> TUBA
                text.containsAny("валторн", "french horn", "horn") -> HORN
                text.containsAny("труб", "trumpet") -> TRUMPET
                text.containsAny("горн", "brass", "медн") -> BRASS
                text.containsAny("флейт", "flute") -> FLUTE
                text.containsAny("кларнет", "clarinet") -> CLARINET
                text.containsAny("фагот", "bassoon") -> BASSOON
                text.containsAny("гобой", "дух", "wind", "oboe") -> WIND
                text.containsAny("ксилофон", "xylophone") -> XYLOPHONE
                text.containsAny("гонг", "gong") -> GONG
                text.containsAny("тамбурин", "tambourine") -> TAMBOURINE
                text.containsAny("маракас", "maracas") -> MARACAS
                text.containsAny("удар", "бараб", "перкус", "drum", "perc") -> DRUMS
                text.containsAny("вокализ", "sing") -> SING
                text.containsAny("вокал", "голос", "микр", "vocal", "voice", "mic", "choir", "хор") -> VOCAL
                text.containsAny("пэд", "эмбиент", "подуш", "pad", "ambient", "atmo") -> PAD
                text.containsAny("арп", "arp", "spell") -> ARP
                text.containsAny("синт", "лид", "synth", "lead", "бит", "beat", "моно", "mono") -> SYNTH
                else -> OTHER
            }
        }

        private fun String.containsAny(vararg needles: String): Boolean =
            needles.any { contains(it) }
    }
}

/** Рисует иконку инструмента (готовый SVG-глиф MDI/game-icons, закрашивается [tint]). */
@Composable
fun QuickSoundGlyph(
    icon: QuickSoundIcon,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = icon.imageVector,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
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
        Text(
            text = "Иконки: Material Design Icons (Apache 2.0) · Game-icons.net (CC BY 3.0, Delapouite, Lorc, Skoll и др.)",
            color = NordColors.TextMuted,
            fontSize = 10.sp
        )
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
