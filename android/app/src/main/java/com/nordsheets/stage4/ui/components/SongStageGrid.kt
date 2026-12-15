package com.nordsheets.stage4.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.nordsheets.stage4.midi.NordMidiMapper
import com.nordsheets.stage4.model.Setlist
import com.nordsheets.stage4.model.Song
import com.nordsheets.stage4.ui.UiMode
import com.nordsheets.stage4.ui.theme.NordColors
import kotlin.math.abs

private class DragDropListState(
    val lazyListState: LazyListState,
    private val onMoveState: State<(Int, Int) -> Unit>,
    private val onSwapHapticState: State<() -> Unit>,
    private val edgeZonePx: Float,
    private val bottomGuardPx: Float
) {
    var draggingItemKey by mutableStateOf<Any?>(null)
        private set
    private var draggingItemIndex by mutableStateOf<Int?>(null)
    private var draggingItemInitialOffset by mutableStateOf(0)
    private var draggedDistance by mutableFloatStateOf(0f)
    var overscrollSpeedPxPerSec by mutableFloatStateOf(0f)
        private set

    fun findItemAtY(pointerY: Float): LazyListItemInfo? {
        val layoutInfo = lazyListState.layoutInfo
        val contentY = pointerY + layoutInfo.viewportStartOffset
        return layoutInfo.visibleItemsInfo.firstOrNull { item ->
            contentY >= item.offset && contentY <= item.offset + item.size
        }
    }

    fun onDragStart(item: LazyListItemInfo) {
        draggingItemKey = item.key
        draggingItemIndex = item.index
        draggingItemInitialOffset = item.offset
        draggedDistance = 0f
        overscrollSpeedPxPerSec = 0f
    }

    fun onDrag(deltaY: Float) {
        if (draggingItemKey == null) return
        draggedDistance += deltaY
        checkForSwap()
        updateOverscroll()
    }

    fun onDragEnd() {
        draggingItemKey = null
        draggingItemIndex = null
        draggingItemInitialOffset = 0
        draggedDistance = 0f
        overscrollSpeedPxPerSec = 0f
    }

    fun itemDisplacement(key: Any): Float {
        if (key != draggingItemKey) return 0f
        val currentItem = currentDraggingItemInfo() ?: return 0f
        val targetOffset = draggingItemInitialOffset + draggedDistance
        return targetOffset - currentItem.offset
    }

    fun checkForSwap() {
        val key = draggingItemKey ?: return
        val currentItem = currentDraggingItemInfo() ?: return
        val fromIndex = draggingItemIndex ?: currentItem.index
        val currentCenter = draggingItemInitialOffset + draggedDistance + currentItem.size / 2f

        val targetItem = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { item ->
            item.key != key && (
                (item.index > fromIndex && currentCenter > item.offset + item.size / 2f) ||
                    (item.index < fromIndex && currentCenter < item.offset + item.size / 2f)
                )
        } ?: return

        val toIndex = targetItem.index
        val firstVisibleIndex = lazyListState.firstVisibleItemIndex
        val firstVisibleOffset = lazyListState.firstVisibleItemScrollOffset

        draggingItemIndex = toIndex
        onMoveState.value.invoke(fromIndex, toIndex)
        onSwapHapticState.value.invoke()

        if (fromIndex == firstVisibleIndex || toIndex == firstVisibleIndex) {
            lazyListState.requestScrollToItem(firstVisibleIndex, firstVisibleOffset)
        }
    }

    private fun updateOverscroll() {
        val currentItem = currentDraggingItemInfo()
        if (currentItem == null) {
            overscrollSpeedPxPerSec = 0f
            return
        }
        val layoutInfo = lazyListState.layoutInfo
        val currentTop = draggingItemInitialOffset + draggedDistance
        val currentBottom = currentTop + currentItem.size
        val topEdge = layoutInfo.viewportStartOffset + edgeZonePx
        val bottomTriggerLimit = (layoutInfo.viewportEndOffset - bottomGuardPx)
            .coerceAtLeast(layoutInfo.viewportStartOffset + edgeZonePx * 2f)
        val bottomEdge = bottomTriggerLimit - edgeZonePx
        val maxSpeed = 900f

        overscrollSpeedPxPerSec = when {
            currentTop < topEdge && lazyListState.canScrollBackward -> {
                val ratio = ((topEdge - currentTop) / edgeZonePx).coerceIn(0f, 1f)
                -maxSpeed * ratio
            }
            currentBottom > bottomEdge && lazyListState.canScrollForward -> {
                val ratio = ((currentBottom - bottomEdge) / edgeZonePx).coerceIn(0f, 1f)
                maxSpeed * ratio
            }
            else -> 0f
        }
    }

    private fun currentDraggingItemInfo(): LazyListItemInfo? {
        val key = draggingItemKey ?: return null
        return lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }
    }
}

@Composable
private fun rememberDragDropListState(
    lazyListState: LazyListState,
    onMove: (Int, Int) -> Unit,
    onSwapHaptic: () -> Unit,
    edgeZonePx: Float,
    bottomGuardPx: Float
): DragDropListState {
    val onMoveState = rememberUpdatedState(onMove)
    val onSwapHapticState = rememberUpdatedState(onSwapHaptic)
    return remember(lazyListState, edgeZonePx, bottomGuardPx) {
        DragDropListState(
            lazyListState = lazyListState,
            onMoveState = onMoveState,
            onSwapHapticState = onSwapHapticState,
            edgeZonePx = edgeZonePx,
            bottomGuardPx = bottomGuardPx
        )
    }
}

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
    onDragSwapHaptic: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var pendingDeleteSong by remember { mutableStateOf<Song?>(null) }

    if (setlist.songs.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Сет-лист пуст. Нажмите круглую кнопку с нотой, чтобы добавить песню.",
                color = NordColors.TextMuted,
                fontSize = 14.sp
            )
        }
        return
    }

    val lazyListState = rememberLazyListState()
    val density = LocalDensity.current
    val edgeZonePx = with(density) { 64.dp.toPx() }
    val bottomGuardPx = with(density) { 108.dp.toPx() }
    val handleHitWidthPx = with(density) { 56.dp.toPx() }
    val menuExcludeWidthPx = with(density) { 52.dp.toPx() }
    val dragShadowPx = with(density) { 12.dp.toPx() }

    val dragState = rememberDragDropListState(
        lazyListState = lazyListState,
        onMove = onReorderSong,
        onSwapHaptic = onDragSwapHaptic,
        edgeZonePx = edgeZonePx,
        bottomGuardPx = bottomGuardPx
    )

    val onStartDragHapticState = rememberUpdatedState(onStartDragHaptic)

    LaunchedEffect(uiMode) {
        if (uiMode != UiMode.EDIT && dragState.draggingItemKey != null) {
            dragState.onDragEnd()
        }
    }

    LaunchedEffect(dragState.draggingItemKey) {
        if (dragState.draggingItemKey == null) return@LaunchedEffect
        var lastFrameNanos = 0L
        while (dragState.draggingItemKey != null) {
            withFrameNanos { frameNanos ->
                val speed = dragState.overscrollSpeedPxPerSec
                if (lastFrameNanos != 0L && speed != 0f) {
                    val dtSeconds = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val delta = speed * dtSeconds
                    if (delta != 0f) {
                        val consumed = lazyListState.dispatchRawDelta(delta)
                        if (consumed != 0f) {
                            dragState.checkForSwap()
                        }
                    }
                }
                lastFrameNanos = frameNanos
            }
        }
    }

    val listDragModifier = if (uiMode == UiMode.EDIT) {
        Modifier.pointerInput(uiMode) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val hitItem = dragState.findItemAtY(down.position.y) ?: return@awaitEachGesture
                val inHandle = down.position.x <= handleHitWidthPx
                val inMenuArea = down.position.x >= size.width - menuExcludeWidthPx
                if (inMenuArea) return@awaitEachGesture

                val activePointerId = down.id
                val touchSlop = viewConfiguration.touchSlop

                try {
                    if (inHandle) {
                        val handleSlop = touchSlop * 0.35f
                        var totalDx = 0f
                        var totalDy = 0f
                        var started = false
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == activePointerId } ?: break
                            if (!change.pressed) break
                            totalDx += change.position.x - change.previousPosition.x
                            totalDy += change.position.y - change.previousPosition.y
                            if (abs(totalDy) >= handleSlop && abs(totalDy) >= abs(totalDx)) {
                                event.changes.forEach { it.consume() }
                                dragState.onDragStart(hitItem)
                                onStartDragHapticState.value.invoke()
                                dragState.onDrag(totalDy)
                                started = true
                                break
                            }
                            if (abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy)) {
                                return@awaitEachGesture
                            }
                        }
                        if (!started) return@awaitEachGesture
                    } else {
                        var totalDx = 0f
                        var totalDy = 0f
                        val abortedEarly = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == activePointerId } ?: return@withTimeoutOrNull true
                                if (!change.pressed) return@withTimeoutOrNull true
                                totalDx += change.position.x - change.previousPosition.x
                                totalDy += change.position.y - change.previousPosition.y
                                if (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop) {
                                    return@withTimeoutOrNull true
                                }
                            }
                            @Suppress("UNREACHABLE_CODE")
                            true
                        }
                        if (abortedEarly == true) return@awaitEachGesture
                        dragState.onDragStart(hitItem)
                        onStartDragHapticState.value.invoke()
                    }

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == activePointerId }
                        event.changes.forEach { it.consume() }
                        if (change == null || !change.pressed) break
                        val dy = change.position.y - change.previousPosition.y
                        if (dy != 0f) {
                            dragState.onDrag(dy)
                        }
                    }
                } finally {
                    dragState.onDragEnd()
                }
            }
        }
    } else {
        Modifier
    }

    LazyColumn(
        state = lazyListState,
        modifier = modifier
            .fillMaxSize()
            .then(listDragModifier),
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 4.dp,
            bottom = 12.dp
        ),
        verticalArrangement = Arrangement.spacedBy(if (uiMode == UiMode.EDIT) 7.dp else 9.dp)
    ) {
        itemsIndexed(
            setlist.songs,
            key = { _, song -> song.id },
            contentType = { _, _ -> uiMode }
        ) { index, song ->
            val isActive = song.id == activeSongId
            val isDragging = uiMode == UiMode.EDIT && dragState.draggingItemKey == song.id
            val patchText = remember(song.program) { NordMidiMapper.formatNordPatch(song.program) }
            val enabledCcCount = remember(song.ccList) { song.ccList.count { it.enabled } }
            val bpmText = remember(song.bpm) {
                if (song.bpm.isNotBlank()) "${song.bpm} BPM" else ""
            }
            // Тональность — в скобках сразу после названия: «Широкая река (Dm)».
            val titleText = remember(song.title, song.key) {
                buildAnnotatedString {
                    append(song.title)
                    if (song.key.isNotBlank()) {
                        withStyle(SpanStyle(color = NordColors.TextMuted, fontSize = 13.sp)) {
                            append(" (${song.key})")
                        }
                    }
                }
            }
            val hasChart = remember(song.chartText, song.ireal, song.attachments) {
                song.chartText.isNotBlank() ||
                    (song.ireal != null && song.ireal.raw.isNotBlank()) ||
                    song.attachments.isNotEmpty()
            }

            val badgeIsActive = isActive && uiMode == UiMode.STAGE
            val badgeBg = if (badgeIsActive) NordColors.NordRed else NordColors.Oled
            val badgeBorder = if (badgeIsActive) Color(0xFFFF7780) else Color(0x30FFFFFF)
            val badgeTextColor = when {
                badgeIsActive -> Color.White
                song.program.enabled -> Color(0xFFD1D5DB)
                else -> NordColors.TextMuted
            }

            val cardShape = RoundedCornerShape(14.dp)
            val badgeShape = RoundedCornerShape(8.dp)
            val itemOrderModifier = if (isDragging) {
                Modifier
                    .zIndex(10f)
                    .graphicsLayer {
                        translationY = dragState.itemDisplacement(song.id)
                        scaleX = 1.02f
                        scaleY = 1.02f
                        shadowElevation = dragShadowPx
                        shape = cardShape
                    }
            } else {
                Modifier.animateItem()
            }

            Surface(
                color = if (isDragging || (isActive && uiMode == UiMode.STAGE)) NordColors.CardHover else NordColors.Card,
                shape = cardShape,
                border = BorderStroke(
                    width = when {
                        isDragging -> 1.5.dp
                        isActive && uiMode == UiMode.STAGE -> 1.5.dp
                        else -> 1.dp
                    },
                    color = when {
                        isDragging -> NordColors.NordRedBright
                        isActive && uiMode == UiMode.STAGE -> NordColors.NordRed.copy(alpha = 0.65f)
                        isActive && uiMode == UiMode.EDIT -> NordColors.BorderStrong
                        else -> NordColors.Border
                    }
                ),
                modifier = itemOrderModifier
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
                if (uiMode == UiMode.EDIT) {
                    var menuOpen by remember(song.id) { mutableStateOf(false) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.width(38.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DragIndicator,
                                contentDescription = "Перетащить",
                                tint = if (isDragging) NordColors.NordRedBright else NordColors.TextDim,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(22.dp)
                                .background(
                                    if (isDragging) NordColors.NordRed.copy(alpha = 0.45f)
                                    else NordColors.Border
                                )
                        )
                        Spacer(Modifier.width(8.dp))

                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(
                                text = "#${index + 1}",
                                color = if (isActive) NordColors.NordRedOnTonal else NordColors.TextDim,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = titleText,
                                color = NordColors.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        if (enabledCcCount > 0) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .background(NordColors.GreenLed, CircleShape)
                                )
                                Text(
                                    text = "$enabledCcCount CC",
                                    color = NordColors.TextMuted,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                        }

                        Surface(
                            color = badgeBg,
                            shape = badgeShape,
                            border = BorderStroke(1.dp, badgeBorder),
                            modifier = Modifier.pointerInput(song.id) {
                                detectTapGestures(onTap = { onBadgeTap(song.id) })
                            }
                        ) {
                            Text(
                                text = patchText,
                                color = badgeTextColor,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 52.dp)
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }

                        Spacer(Modifier.width(2.dp))

                        Box {
                            IconButton(
                                onClick = { menuOpen = true },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Действия с песней",
                                    tint = NordColors.TextMuted,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = menuOpen,
                                onDismissRequest = { menuOpen = false },
                                containerColor = NordColors.CardHover,
                                shape = cardShape,
                                border = BorderStroke(1.dp, NordColors.BorderStrong)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Редактировать", color = NordColors.TextPrimary) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.Edit,
                                            contentDescription = null,
                                            tint = NordColors.TextPrimary
                                        )
                                    },
                                    onClick = {
                                        menuOpen = false
                                        onEditSong(song.id)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Дублировать", color = NordColors.TextPrimary) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.ContentCopy,
                                            contentDescription = null,
                                            tint = NordColors.TextMuted
                                        )
                                    },
                                    onClick = {
                                        menuOpen = false
                                        onDuplicateSong(song.id)
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "Вверх",
                                            color = if (index > 0) NordColors.TextPrimary else NordColors.TextDim
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.ArrowUpward,
                                            contentDescription = null,
                                            tint = if (index > 0) NordColors.TextMuted else NordColors.TextDim
                                        )
                                    },
                                    enabled = index > 0,
                                    onClick = {
                                        menuOpen = false
                                        onReorderSong(index, index - 1)
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "Вниз",
                                            color = if (index < setlist.songs.lastIndex) NordColors.TextPrimary else NordColors.TextDim
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.ArrowDownward,
                                            contentDescription = null,
                                            tint = if (index < setlist.songs.lastIndex) NordColors.TextMuted else NordColors.TextDim
                                        )
                                    },
                                    enabled = index < setlist.songs.lastIndex,
                                    onClick = {
                                        menuOpen = false
                                        onReorderSong(index, index + 1)
                                    }
                                )
                                HorizontalDivider(color = NordColors.Border)
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (setlist.locked) "Удалить (заблокировано)" else "Удалить",
                                            color = if (setlist.locked) NordColors.TextDim else NordColors.RedDanger
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = null,
                                            tint = if (setlist.locked) NordColors.TextDim else NordColors.RedDanger
                                        )
                                    },
                                    enabled = !setlist.locked,
                                    onClick = {
                                        menuOpen = false
                                        pendingDeleteSong = song
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    color = if (isActive) NordColors.NordRedOnTonal else NordColors.TextDim,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = titleText,
                                        color = NordColors.TextPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    // Сценическая заметка идёт сразу под названием и по его левому краю.
                                    if (song.note.isNotBlank()) {
                                        Text(
                                            text = song.note,
                                            color = NordColors.TextDim,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (bpmText.isNotEmpty()) {
                                    Text(
                                        text = bpmText,
                                        color = NordColors.TextDim,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                // Счётчик CC — левее вложений.
                                if (enabledCcCount > 0) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .background(NordColors.GreenLed, CircleShape)
                                        )
                                        Text(
                                            text = "$enabledCcCount CC",
                                            color = if (isActive) NordColors.TextPrimary else NordColors.TextMuted,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                // Вложения — сразу слева от номера патча.
                                if (hasChart) {
                                    Surface(
                                        color = if (isActive) Color(0x1AFFFFFF) else NordColors.BgElev,
                                        shape = badgeShape,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isActive) NordColors.BorderStrong else NordColors.Border
                                        ),
                                        modifier = Modifier
                                            .clip(badgeShape)
                                            .clickable { onOpenQuickChart(song.id) }
                                    ) {
                                        Box(modifier = Modifier.padding(6.dp)) {
                                            Icon(
                                                imageVector = Icons.Rounded.Description,
                                                contentDescription = "Открыть ноты",
                                                tint = if (isActive) NordColors.TextPrimary else NordColors.TextMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                // Nord Patch Badge (double tap opens editor in Stage mode)
                                Surface(
                                    color = badgeBg,
                                    shape = badgeShape,
                                    border = BorderStroke(1.dp, badgeBorder),
                                    modifier = Modifier.pointerInput(song.id) {
                                        detectTapGestures(onTap = { onBadgeTap(song.id) })
                                    }
                                ) {
                                    Text(
                                        text = patchText,
                                        color = badgeTextColor,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 58.dp)
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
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
