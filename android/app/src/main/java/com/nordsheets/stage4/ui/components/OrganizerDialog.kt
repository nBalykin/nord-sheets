package com.nordsheets.stage4.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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

    // Tab 0 state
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
    var nextQueueUid by remember { mutableStateOf(1L) }
    val pickedQueue = remember { mutableStateListOf<QueuedSongItem>() }
    var builderTargetId by remember { mutableStateOf<String?>(null) } // null = new setlist
    var builderNewName by remember { mutableStateOf("Выступление") }
    var builderReplace by remember { mutableStateOf(false) }

    val targetForBuilder = setlists.firstOrNull { it.id == builderTargetId }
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
                    .navigationBarsPadding()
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
                        Text("Сет-листы", color = NordColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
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
                        text = { Text("Перенос", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Сборка сет-листа", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }

                if (selectedTab == 0) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OrgToggleChip(
                                label = if (sourceSetlist.locked) "Переместить (🔒)" else "Переместить",
                                selected = effectiveMove,
                                enabled = !sourceSetlist.locked,
                                onClick = { moveMode = true }
                            )
                            OrgToggleChip(
                                label = "Копировать",
                                selected = !effectiveMove,
                                enabled = true,
                                onClick = { moveMode = false }
                            )
                        }

                        // Source Pane
                        SetlistSelectorRow(
                            label = "Источник (${sourceSetlist.songs.size})",
                            setlists = setlists,
                            selectedId = sourceSetlist.id,
                            onSelect = { sourceId = it }
                        )
                        TransferSongList(
                            songs = sourceSetlist.songs,
                            actionIcon = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "В цель", tint = NordColors.NordRedBright) },
                            onAction = { song ->
                                onTransferSong(sourceSetlist.id, targetSetlist.id, song.id, effectiveMove)
                            }
                        )

                        // Target Pane
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                SetlistSelectorRow(
                                    label = "Цель (${targetSetlist.songs.size})",
                                    setlists = setlists,
                                    selectedId = targetSetlist.id,
                                    onSelect = { targetId = it }
                                )
                            }
                            OutlinedButton(onClick = { showNewTargetDialog = true }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Новый", fontSize = 12.sp)
                            }
                        }

                        TransferSongList(
                            songs = targetSetlist.songs,
                            actionIcon = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "В источник", tint = NordColors.Blue) },
                            onAction = { song ->
                                val canMoveBack = moveMode && !targetSetlist.locked
                                onTransferSong(targetSetlist.id, sourceSetlist.id, song.id, canMoveBack)
                            }
                        )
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

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NordTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = "Поиск песни или патча",
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Pool Filter
                        var filterOpen by remember { mutableStateOf(false) }
                        Box {
                            Surface(
                                onClick = { filterOpen = true },
                                color = NordColors.Card,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, NordColors.BorderStrong),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val filterLabel = if (filterSetlistId == "all") "Все сет-листы (${allPoolSongs.size})"
                                else "${setlists.firstOrNull { it.id == filterSetlistId }?.name ?: ""} (${allPoolSongs.size})"
                                Text(
                                    text = "Фильтр: $filterLabel ▾",
                                    color = NordColors.TextPrimary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = filterOpen,
                                onDismissRequest = { filterOpen = false },
                                containerColor = NordColors.CardHover
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Все сет-листы", color = NordColors.TextPrimary) },
                                    onClick = { filterSetlistId = "all"; filterOpen = false }
                                )
                                setlists.forEach { sl ->
                                    DropdownMenuItem(
                                        text = { Text(sl.name, color = NordColors.TextPrimary) },
                                        onClick = { filterSetlistId = sl.id; filterOpen = false }
                                    )
                                }
                            }
                        }

                        // Pool List
                        Surface(
                            color = NordColors.Card,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NordColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 200.dp)
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(allPoolSongs, key = { it.key }, contentType = { "pool_song" }) { item ->
                                    Surface(
                                        onClick = { pickedQueue.add(QueuedSongItem(uid = nextQueueUid++, song = item.song)) },
                                        color = NordColors.BgElev,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, NordColors.Border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(item.song.title, color = NordColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(item.setlistName, color = NordColors.TextDim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Text(
                                                item.patchText,
                                                color = NordColors.NordRedBright,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Icon(Icons.Rounded.Add, contentDescription = "Добавить", tint = NordColors.GreenLed, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }

                        // Target Selector
                        var targetMenuOpen by remember { mutableStateOf(false) }
                        Box {
                            Surface(
                                onClick = { targetMenuOpen = true },
                                color = NordColors.Card,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, NordColors.BorderStrong),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val tLabel = targetForBuilder?.let { (if (it.locked) "🔒 " else "") + it.name } ?: "+ Новый сет-лист"
                                Text(
                                    text = "Куда сохранить: $tLabel ▾",
                                    color = NordColors.TextPrimary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = targetMenuOpen,
                                onDismissRequest = { targetMenuOpen = false },
                                containerColor = NordColors.CardHover
                            ) {
                                DropdownMenuItem(
                                    text = { Text("+ Новый сет-лист", color = NordColors.GreenLed, fontWeight = FontWeight.Bold) },
                                    onClick = { builderTargetId = null; targetMenuOpen = false }
                                )
                                setlists.forEach { sl ->
                                    DropdownMenuItem(
                                        text = { Text((if (sl.locked) "🔒 " else "") + sl.name, color = NordColors.TextPrimary) },
                                        onClick = { builderTargetId = sl.id; targetMenuOpen = false }
                                    )
                                }
                            }
                        }

                        if (builderTargetId == null) {
                            NordTextField(
                                value = builderNewName,
                                onValueChange = { builderNewName = it },
                                label = "Название нового сет-листа",
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OrgToggleChip("Дописать в конец", !effectiveReplace, true) { builderReplace = false }
                                OrgToggleChip(
                                    label = if (targetForBuilder?.locked == true) "Перезаписать (🔒)" else "Перезаписать",
                                    selected = effectiveReplace,
                                    enabled = targetForBuilder?.locked != true,
                                    onClick = { builderReplace = true }
                                )
                            }
                        }

                        // Picked Queue
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Выбрано песен: ${pickedQueue.size}", color = NordColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            if (pickedQueue.isNotEmpty()) {
                                TextButton(onClick = { pickedQueue.clear() }) {
                                    Text("Очистить", color = NordColors.RedDanger, fontSize = 12.sp)
                                }
                            }
                        }

                        Surface(
                            color = NordColors.Card,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, NordColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (pickedQueue.isEmpty()) {
                                Text(
                                    text = "Нажмите на песни выше, чтобы собрать порядок выступления.",
                                    color = NordColors.TextDim,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(14.dp)
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 200.dp)
                                        .padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    itemsIndexed(
                                        pickedQueue,
                                        key = { _, q -> q.uid },
                                        contentType = { _, _ -> "queued_song" }
                                    ) { idx, qItem ->
                                        val song = qItem.song
                                        Surface(
                                            color = NordColors.BgElev,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text("#${idx + 1}", color = NordColors.NordRedBright, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                Text(
                                                    song.title,
                                                    color = NordColors.TextPrimary,
                                                    fontSize = 13.sp,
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
                                                    modifier = Modifier.size(28.dp)
                                                ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                                IconButton(
                                                    onClick = {
                                                        if (idx < pickedQueue.lastIndex) {
                                                            val item = pickedQueue.removeAt(idx)
                                                            pickedQueue.add(idx + 1, item)
                                                        }
                                                    },
                                                    enabled = idx < pickedQueue.lastIndex,
                                                    modifier = Modifier.size(28.dp)
                                                ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                                IconButton(
                                                    onClick = { pickedQueue.removeAt(idx) },
                                                    modifier = Modifier.size(28.dp)
                                                ) { Icon(Icons.Rounded.Close, contentDescription = null, tint = NordColors.RedDanger, modifier = Modifier.size(16.dp)) }
                                            }
                                        }
                                    }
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
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.End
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
                            Button(
                                onClick = {
                                    onCommitBuilder(
                                        pickedQueue.map { it.song },
                                        builderTargetId,
                                        builderNewName,
                                        effectiveReplace
                                    )
                                },
                                enabled = pickedQueue.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = NordColors.NordRed)
                            ) {
                                Text("Собрать (${pickedQueue.size})", color = Color.White, fontWeight = FontWeight.Bold)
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
private fun OrgToggleChip(label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = if (selected) NordColors.NordRedTonal else NordColors.Card,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (selected) NordColors.NordRedBright else NordColors.Border)
    ) {
        Text(
            text = label,
            color = when {
                !enabled -> NordColors.TextDim
                selected -> NordColors.NordRedOnTonal
                else -> NordColors.TextMuted
            },
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun SetlistSelectorRow(
    label: String,
    setlists: List<Setlist>,
    selectedId: String,
    onSelect: (String) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val selected = setlists.firstOrNull { it.id == selectedId } ?: setlists.first()

    Box {
        Surface(
            onClick = { open = true },
            color = NordColors.Card,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, NordColors.BorderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "$label: ${(if (selected.locked) "🔒 " else "")}${selected.name} ▾",
                color = NordColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = NordColors.CardHover
        ) {
            setlists.forEach { sl ->
                DropdownMenuItem(
                    text = { Text((if (sl.locked) "🔒 " else "") + sl.name, color = NordColors.TextPrimary) },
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
        color = NordColors.Card,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, NordColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (songs.isEmpty()) {
            Text(
                text = "Нет песен",
                color = NordColors.TextDim,
                fontSize = 12.sp,
                modifier = Modifier.padding(12.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 180.dp)
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(songs, key = { it.id }, contentType = { "transfer_song" }) { song ->
                    Surface(
                        onClick = { onAction(song) },
                        color = NordColors.BgElev,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = song.title,
                                color = NordColors.TextPrimary,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = NordMidiMapper.formatNordPatch(song.program),
                                color = NordColors.NordRedBright,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            actionIcon()
                        }
                    }
                }
            }
        }
    }
}
