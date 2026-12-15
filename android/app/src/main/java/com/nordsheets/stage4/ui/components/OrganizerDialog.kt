package com.nordsheets.stage4.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nordsheets.stage4.midi.NordMidiMapper
import com.nordsheets.stage4.model.Setlist
import com.nordsheets.stage4.model.Song
import com.nordsheets.stage4.ui.theme.NordColors
import com.nordsheets.stage4.ui.theme.screenBottomPadding

private val TRANSFER_MODE_OPTIONS = listOf("Переместить", "Копировать")
private val BUILDER_DEST_OPTIONS = listOf("Новый", "В существующий")
private val BUILDER_WRITE_OPTIONS = listOf("Дописать", "Заменить")

private data class PoolSongItem(
    val key: String,
    val setlistName: String,
    val song: Song,
    val patchText: String
)

private data class QueuedSongItem(
    val uid: Long,
    val song: Song
)

@Composable
fun OrganizerDialog(
    setlists: List<Setlist>,
    activeSetlistId: String,
    initialTab: Int = 0,
    onTransferSong: (sourceId: String, targetId: String, songId: String, move: Boolean) -> Unit,
    onCreateSetlist: (String) -> String?,
    onCommitBuilder: (pickedSongs: List<Song>, targetSetlistId: String?, newSetlistName: String, replaceExisting: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

    // Tab 0 state (Transfer)
    var sourceId by remember { mutableStateOf(activeSetlistId) }
    var targetId by remember {
        mutableStateOf(setlists.firstOrNull { it.id != activeSetlistId }?.id ?: activeSetlistId)
    }
    var moveMode by remember { mutableStateOf(true) }
    var showNewTargetDialog by remember { mutableStateOf(false) }

    val sourceSetlist = setlists.firstOrNull { it.id == sourceId } ?: setlists.first()
    val targetSetlist = setlists.firstOrNull { it.id == targetId } ?: setlists.first()
    val effectiveMove = moveMode && !sourceSetlist.locked

    // Tab 1 state (Gig Builder)
    var searchQuery by remember { mutableStateOf("") }
    var filterSetlistId by remember { mutableStateOf("all") }
    var nextQueueUid by remember { mutableLongStateOf(1L) }
    val pickedQueue = remember { mutableStateListOf<QueuedSongItem>() }
    var builderCreateNew by remember { mutableStateOf(true) }
    var builderExistingTargetId by remember { mutableStateOf(activeSetlistId) }
    var builderNewName by remember { mutableStateOf("Выступление") }
    var builderReplace by remember { mutableStateOf(false) }

    val effectiveTargetId = if (builderCreateNew) null else builderExistingTargetId
    val targetForBuilder = setlists.firstOrNull { it.id == effectiveTargetId }
    val effectiveReplace = builderReplace && (targetForBuilder?.locked != true)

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
                        Text(
                            text = "Сет-листы",
                            color = NordColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Закрыть",
                                tint = NordColors.TextMuted
                            )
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
                        text = { Text("Перенос", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Сборка", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
                HorizontalDivider(color = NordColors.Border)

                if (selectedTab == 0) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Section 1: Mode
                        NordSectionCard(title = "Режим") {
                            NordSegmentedControl(
                                options = TRANSFER_MODE_OPTIONS,
                                selectedIndex = if (effectiveMove) 0 else 1,
                                disabledIndices = if (sourceSetlist.locked) setOf(0) else emptySet(),
                                lockedIndices = if (sourceSetlist.locked) setOf(0) else emptySet(),
                                onSelect = { idx -> moveMode = (idx == 0) }
                            )
                            if (sourceSetlist.locked) {
                                Text(
                                    text = "Исходный сет-лист защищён — доступно только копирование.",
                                    color = NordColors.TextMuted,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        // Section 2: Source Setlist
                        NordSectionCard(
                            title = "Откуда",
                            trailing = { NordCountBadge(text = "${sourceSetlist.songs.size}") }
                        ) {
                            SetlistDropdownSelector(
                                setlists = setlists,
                                selectedId = sourceSetlist.id,
                                onSelect = { sourceId = it }
                            )
                            TransferSongList(
                                songs = sourceSetlist.songs,
                                actionIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "В целевой",
                                        tint = NordColors.NordRedBright,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                onAction = { song ->
                                    onTransferSong(sourceSetlist.id, targetSetlist.id, song.id, effectiveMove)
                                }
                            )
                        }

                        // Section 3: Target Setlist
                        NordSectionCard(
                            title = "Куда",
                            trailing = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        onClick = { showNewTargetDialog = true },
                                        color = NordColors.InputBg,
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, NordColors.BorderStrong)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = null,
                                                tint = NordColors.TextPrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Новый",
                                                color = NordColors.TextPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    NordCountBadge(text = "${targetSetlist.songs.size}")
                                }
                            }
                        ) {
                            SetlistDropdownSelector(
                                setlists = setlists,
                                selectedId = targetSetlist.id,
                                onSelect = { targetId = it }
                            )
                            TransferSongList(
                                songs = targetSetlist.songs,
                                actionIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = "В исходный",
                                        tint = NordColors.Blue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                onAction = { song ->
                                    val canMoveBack = moveMode && !targetSetlist.locked
                                    onTransferSong(targetSetlist.id, sourceSetlist.id, song.id, canMoveBack)
                                }
                            )
                        }
                    }
                } else {
                    val allPoolSongs = remember(setlists, filterSetlistId, searchQuery) {
                        val list = if (filterSetlistId == "all") {
                            setlists.flatMap { sl ->
                                sl.songs.map { s ->
                                    PoolSongItem(
                                        key = "${sl.id}:${s.id}",
                                        setlistName = sl.name,
                                        song = s,
                                        patchText = NordMidiMapper.formatNordPatch(s.program)
                                    )
                                }
                            }
                        } else {
                            setlists.firstOrNull { it.id == filterSetlistId }
                                ?.let { sl ->
                                    sl.songs.map { s ->
                                        PoolSongItem(
                                            key = "${sl.id}:${s.id}",
                                            setlistName = sl.name,
                                            song = s,
                                            patchText = NordMidiMapper.formatNordPatch(s.program)
                                        )
                                    }
                                }
                                ?: emptyList()
                        }
                        if (searchQuery.isBlank()) list
                        else list.filter { item ->
                            item.song.title.contains(searchQuery, ignoreCase = true) ||
                                item.patchText.contains(searchQuery, ignoreCase = true)
                        }
                    }

                    val pickedCountBySongId by remember {
                        derivedStateOf {
                            pickedQueue.groupingBy { it.song.id }.eachCount()
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Section 1: Catalog
                        NordSectionCard(
                            title = "Каталог",
                            trailing = { NordCountBadge(text = "${allPoolSongs.size}") }
                        ) {
                            NordTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = "Поиск песни или патча",
                                singleLine = true,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                trailingIcon = if (searchQuery.isNotEmpty()) {
                                    {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Очистить поиск",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                } else null,
                                modifier = Modifier.fillMaxWidth()
                            )

                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item(key = "filter_all") {
                                    PoolFilterChip(
                                        label = "Все",
                                        selected = filterSetlistId == "all",
                                        locked = false,
                                        onClick = { filterSetlistId = "all" }
                                    )
                                }
                                items(setlists, key = { "filter_${it.id}" }) { sl ->
                                    PoolFilterChip(
                                        label = sl.name,
                                        selected = filterSetlistId == sl.id,
                                        locked = sl.locked,
                                        onClick = { filterSetlistId = sl.id }
                                    )
                                }
                            }

                            Surface(
                                color = NordColors.BgElev,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, NordColors.Border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (allPoolSongs.isEmpty()) {
                                    Text(
                                        text = "Ничего не найдено",
                                        color = NordColors.TextMuted,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                } else {
                                    val showSetlistSubtitle = filterSetlistId == "all"
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 260.dp)
                                    ) {
                                        itemsIndexed(
                                            allPoolSongs,
                                            key = { _, item -> item.key },
                                            contentType = { _, _ -> "pool_song" }
                                        ) { index, item ->
                                            val pickedCount = pickedCountBySongId[item.song.id] ?: 0
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        pickedQueue.add(
                                                            QueuedSongItem(
                                                                uid = nextQueueUid++,
                                                                song = item.song
                                                            )
                                                        )
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = item.song.title,
                                                        color = NordColors.TextPrimary,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 14.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (showSetlistSubtitle) {
                                                        Text(
                                                            text = item.setlistName,
                                                            color = NordColors.TextMuted,
                                                            fontSize = 12.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = item.patchText,
                                                    color = NordColors.NordRedBright,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (pickedCount > 0) {
                                                    Surface(
                                                        color = NordColors.GreenBg,
                                                        shape = CircleShape
                                                    ) {
                                                        Text(
                                                            text = "×$pickedCount",
                                                            color = NordColors.GreenLed,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Icon(
                                                    imageVector = Icons.Rounded.Add,
                                                    contentDescription = "Добавить",
                                                    tint = NordColors.GreenLed,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            if (index < allPoolSongs.lastIndex) {
                                                HorizontalDivider(
                                                    color = NordColors.Border,
                                                    modifier = Modifier.padding(horizontal = 12.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Section 2: Queue / Order
                        NordSectionCard(
                            title = "Порядок",
                            trailing = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (pickedQueue.isNotEmpty()) {
                                        Surface(
                                            onClick = { pickedQueue.clear() },
                                            color = NordColors.RedBg,
                                            shape = CircleShape
                                        ) {
                                            Text(
                                                text = "Очистить",
                                                color = NordColors.RedDanger,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    NordCountBadge(
                                        text = "${pickedQueue.size}",
                                        accent = pickedQueue.isNotEmpty()
                                    )
                                }
                            }
                        ) {
                            if (pickedQueue.isEmpty()) {
                                Text(
                                    text = "Добавьте песни из каталога выше",
                                    color = NordColors.TextMuted,
                                    fontSize = 13.sp
                                )
                            } else {
                                Surface(
                                    color = NordColors.BgElev,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, NordColors.Border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 240.dp)
                                    ) {
                                        itemsIndexed(
                                            pickedQueue,
                                            key = { _, q -> q.uid },
                                            contentType = { _, _ -> "queued_song" }
                                        ) { idx, qItem ->
                                            val song = qItem.song
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "${idx + 1}",
                                                    color = NordColors.NordRedBright,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    modifier = Modifier.width(24.dp)
                                                )
                                                Text(
                                                    text = song.title,
                                                    color = NordColors.TextPrimary,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(
                                                    onClick = {
                                                        if (idx > 0) {
                                                            val item = pickedQueue.removeAt(idx)
                                                            pickedQueue.add(idx - 1, item)
                                                        }
                                                    },
                                                    enabled = idx > 0,
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.ArrowUpward,
                                                        contentDescription = "Выше",
                                                        tint = if (idx > 0) NordColors.TextPrimary else NordColors.TextDim,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        if (idx < pickedQueue.lastIndex) {
                                                            val item = pickedQueue.removeAt(idx)
                                                            pickedQueue.add(idx + 1, item)
                                                        }
                                                    },
                                                    enabled = idx < pickedQueue.lastIndex,
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.ArrowDownward,
                                                        contentDescription = "Ниже",
                                                        tint = if (idx < pickedQueue.lastIndex) NordColors.TextPrimary else NordColors.TextDim,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { pickedQueue.removeAt(idx) },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = "Убрать",
                                                        tint = NordColors.RedDanger,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            if (idx < pickedQueue.lastIndex) {
                                                HorizontalDivider(
                                                    color = NordColors.Border,
                                                    modifier = Modifier.padding(horizontal = 12.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Section 3: Destination
                        NordSectionCard(title = "Куда сохранить") {
                            NordSegmentedControl(
                                options = BUILDER_DEST_OPTIONS,
                                selectedIndex = if (builderCreateNew) 0 else 1,
                                disabledIndices = if (setlists.isEmpty()) setOf(1) else emptySet(),
                                onSelect = { idx ->
                                    builderCreateNew = (idx == 0)
                                    if (!builderCreateNew && setlists.none { it.id == builderExistingTargetId }) {
                                        builderExistingTargetId = setlists.firstOrNull()?.id ?: activeSetlistId
                                    }
                                }
                            )

                            if (builderCreateNew) {
                                NordTextField(
                                    value = builderNewName,
                                    onValueChange = { builderNewName = it },
                                    label = "Название",
                                    placeholder = "Выступление",
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                SetlistDropdownSelector(
                                    setlists = setlists,
                                    selectedId = builderExistingTargetId,
                                    onSelect = { builderExistingTargetId = it }
                                )

                                val replaceLocked = targetForBuilder?.locked == true
                                NordSegmentedControl(
                                    options = BUILDER_WRITE_OPTIONS,
                                    selectedIndex = if (effectiveReplace) 1 else 0,
                                    disabledIndices = if (replaceLocked) setOf(1) else emptySet(),
                                    lockedIndices = if (replaceLocked) setOf(1) else emptySet(),
                                    onSelect = { idx -> builderReplace = (idx == 1) }
                                )
                                if (replaceLocked) {
                                    Text(
                                        text = "Сет-лист защищён — доступно только добавление в конец.",
                                        color = NordColors.TextMuted,
                                        fontSize = 12.sp
                                    )
                                }
                            }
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
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedTab == 0) {
                            Button(
                                onClick = onDismiss,
                                colors = ButtonDefaults.buttonColors(containerColor = NordColors.NordRed)
                            ) {
                                Text("Готово", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            TextButton(onClick = onDismiss) {
                                Text("Отмена", color = NordColors.TextMuted)
                            }
                            Spacer(Modifier.width(8.dp))
                            val actionLabel = if (builderCreateNew) {
                                "Создать (${pickedQueue.size})"
                            } else {
                                "Сохранить (${pickedQueue.size})"
                            }
                            Button(
                                onClick = {
                                    onCommitBuilder(
                                        pickedQueue.map { it.song },
                                        effectiveTargetId,
                                        builderNewName,
                                        effectiveReplace
                                    )
                                },
                                enabled = pickedQueue.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = NordColors.NordRed)
                            ) {
                                Text(actionLabel, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewTargetDialog) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewTargetDialog = false },
            containerColor = NordColors.Card,
            title = { Text("Новый сет-лист", color = NordColors.TextPrimary) },
            text = {
                NordTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = "Название",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val createdId = onCreateSetlist(newName)
                    if (createdId != null) {
                        targetId = createdId
                        showNewTargetDialog = false
                    }
                }) { Text("Создать") }
            },
            dismissButton = {
                TextButton(onClick = { showNewTargetDialog = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun PoolFilterChip(
    label: String,
    selected: Boolean,
    locked: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) NordColors.NordRedTonal else NordColors.InputBg,
        shape = CircleShape,
        border = BorderStroke(1.dp, if (selected) NordColors.NordRedBright else NordColors.Border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (locked) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (selected) NordColors.NordRedOnTonal else NordColors.Amber,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                color = if (selected) NordColors.NordRedOnTonal else NordColors.TextMuted,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SetlistDropdownSelector(
    setlists: List<Setlist>,
    selectedId: String,
    onSelect: (String) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val selected = setlists.firstOrNull { it.id == selectedId } ?: setlists.first()

    Box(modifier = Modifier.fillMaxWidth()) {
        NordDropdownField(
            value = selected.name,
            locked = selected.locked,
            trailingText = "${selected.songs.size}",
            expanded = open,
            onClick = { open = true }
        )
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = NordColors.CardHover
        ) {
            setlists.forEach { sl ->
                DropdownMenuItem(
                    leadingIcon = if (sl.locked) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Защищён",
                                tint = NordColors.Amber,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    text = {
                        Text(
                            text = sl.name,
                            color = NordColors.TextPrimary,
                            fontWeight = if (sl.id == selected.id) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    trailingIcon = {
                        Text(
                            text = "${sl.songs.size}",
                            color = NordColors.TextMuted,
                            fontSize = 12.sp
                        )
                    },
                    onClick = {
                        open = false
                        onSelect(sl.id)
                    }
                )
            }
        }
    }
}

@Composable
private fun TransferSongList(
    songs: List<Song>,
    actionIcon: @Composable () -> Unit,
    onAction: (Song) -> Unit
) {
    Surface(
        color = NordColors.BgElev,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, NordColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (songs.isEmpty()) {
            Text(
                text = "Нет песен",
                color = NordColors.TextMuted,
                fontSize = 13.sp,
                modifier = Modifier.padding(14.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
            ) {
                itemsIndexed(
                    songs,
                    key = { _, song -> song.id },
                    contentType = { _, _ -> "transfer_song" }
                ) { index, song ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAction(song) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = song.title,
                            color = NordColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = NordMidiMapper.formatNordPatch(song.program),
                            color = NordColors.NordRedBright,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        actionIcon()
                    }
                    if (index < songs.lastIndex) {
                        HorizontalDivider(
                            color = NordColors.Border,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
            }
        }
    }
}
