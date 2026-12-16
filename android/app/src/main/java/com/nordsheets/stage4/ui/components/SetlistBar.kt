package com.nordsheets.stage4.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nordsheets.stage4.model.Setlist
import com.nordsheets.stage4.ui.UiMode
import com.nordsheets.stage4.ui.theme.NordColors

@Composable
fun SetlistBar(
    setlists: List<Setlist>,
    activeSetlist: Setlist,
    uiMode: UiMode,
    menuExpanded: Boolean,
    onSelectSetlist: (String) -> Unit,
    onToggleMenu: () -> Unit,
    onSetUiMode: (UiMode) -> Unit,
    onAddSong: () -> Unit,
    onCreateSetlist: (String) -> Unit,
    onRenameSetlist: (String) -> Unit,
    onDuplicateSetlist: () -> Unit,
    onDeleteSetlist: () -> Unit,
    onOpenOrganizer: () -> Unit,
    onOpenGigBuilder: () -> Unit,
    onToggleChartsMode: (Boolean) -> Unit,
    onSetLocked: (Boolean) -> Unit
) {
    var setlistDropdownOpen by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showUnlockConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Row 1: Setlist Selector (full width, like HTML) + Setlist Menu (...)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                Surface(
                    onClick = { setlistDropdownOpen = true },
                    color = NordColors.Card,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NordColors.BorderStrong),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (activeSetlist.locked) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = NordColors.Amber, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = "${activeSetlist.name} (${activeSetlist.songs.size})",
                                color = NordColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = NordColors.TextMuted)
                    }
                }

                DropdownMenu(
                    expanded = setlistDropdownOpen,
                    onDismissRequest = { setlistDropdownOpen = false },
                    containerColor = NordColors.CardHover,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NordColors.BorderStrong)
                ) {
                    setlists.forEach { sl ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = (if (sl.locked) "🔒 " else "") + "${sl.name} (${sl.songs.size})",
                                    color = if (sl.id == activeSetlist.id) NordColors.NordRedOnTonal else NordColors.TextPrimary,
                                    fontWeight = if (sl.id == activeSetlist.id) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                setlistDropdownOpen = false
                                onSelectSetlist(sl.id)
                            }
                        )
                    }
                }
            }

            // Menu button (...)
            Surface(
                onClick = onToggleMenu,
                color = if (menuExpanded) NordColors.SurfaceHighest else NordColors.Card,
                shape = CircleShape,
                border = BorderStroke(1.dp, NordColors.BorderStrong),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.MoreVert,
                        contentDescription = "Меню сет-листа",
                        tint = if (menuExpanded) NordColors.TextPrimary else NordColors.TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Row 2: Stage/Edit Switch + Quick Setlist Builder + Add Song
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Stage / Edit Segmented Switch
            Surface(
                color = NordColors.BgElev,
                shape = CircleShape,
                border = BorderStroke(1.dp, NordColors.BorderStrong),
                modifier = Modifier.height(40.dp)
            ) {
                Row(modifier = Modifier.fillMaxHeight().padding(3.dp)) {
                    val stageActive = uiMode == UiMode.STAGE
                    Surface(
                        onClick = { onSetUiMode(UiMode.STAGE) },
                        color = animateColorAsState(if (stageActive) Color(0xFF454A54) else Color.Transparent, tween(200), label = "stageSeg").value,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 13.dp)
                        ) {
                            Text(
                                text = "Сцена",
                                color = animateColorAsState(if (stageActive) NordColors.TextPrimary else NordColors.TextMuted, tween(200), label = "stageTxt").value,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Surface(
                        onClick = { onSetUiMode(UiMode.EDIT) },
                        color = animateColorAsState(if (!stageActive) NordColors.SurfaceHighest else Color.Transparent, tween(200), label = "editSeg").value,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 13.dp)
                        ) {
                            Text(
                                text = "Правка",
                                color = animateColorAsState(if (!stageActive) NordColors.TextPrimary else NordColors.TextMuted, tween(200), label = "editTxt").value,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // Quick Setlist Builder / Organizer Button (круглая иконка без текста)
            Surface(
                onClick = onOpenGigBuilder,
                color = NordColors.BlueBg,
                shape = CircleShape,
                border = BorderStroke(1.dp, NordColors.Blue.copy(alpha = 0.34f)),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = "Сборка сет-листа",
                        tint = Color(0xFFBAE6FD),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Add Song (круглая иконка: нота с плюсом)
            Surface(
                onClick = onAddSong,
                color = NordColors.NordRedTonal,
                shape = CircleShape,
                border = BorderStroke(1.dp, NordColors.NordRedBright.copy(alpha = 0.32f)),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = MusicNotePlusIcon,
                        contentDescription = "Добавить песню",
                        tint = NordColors.NordRedOnTonal,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Collapsible Setlist Menu
        AnimatedVisibility(
            visible = menuExpanded,
            enter = NordAnimSpecs.PanelEnter,
            exit = NordAnimSpecs.PanelExit
        ) {
            Surface(
                color = NordColors.Card,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, NordColors.BorderStrong),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SetlistMenuActionButton(
                            icon = Icons.Rounded.Add,
                            label = "Новый",
                            onClick = { showCreateDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                        SetlistMenuActionButton(
                            icon = Icons.Rounded.Edit,
                            label = "Имя",
                            onClick = { showRenameDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                        SetlistMenuActionButton(
                            icon = Icons.Rounded.ContentCopy,
                            label = "Копия",
                            onClick = onDuplicateSetlist,
                            modifier = Modifier.weight(1f)
                        )
                        SetlistMenuActionButton(
                            icon = Icons.Rounded.Delete,
                            label = "Удалить",
                            onClick = { showDeleteConfirm = true },
                            enabled = !activeSetlist.locked && setlists.size > 1,
                            contentColor = NordColors.RedDanger,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Режим «Пюпитр»", color = NordColors.TextPrimary, fontSize = 13.sp)
                        Switch(
                            checked = activeSetlist.chartsMode,
                            onCheckedChange = onToggleChartsMode
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("🔒 Защита от удаления", color = NordColors.TextPrimary, fontSize = 13.sp)
                        Switch(
                            checked = activeSetlist.locked,
                            onCheckedChange = { target ->
                                if (!target && activeSetlist.locked) {
                                    showUnlockConfirm = true
                                } else {
                                    onSetLocked(target)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = NordColors.Card,
            title = { Text("Новый сет-лист", color = NordColors.TextPrimary) },
            text = {
                NordTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Название",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        onCreateSetlist(name)
                        showCreateDialog = false
                    }
                }) { Text("Создать") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Отмена") }
            }
        )
    }

    if (showRenameDialog) {
        var name by remember(activeSetlist.id) { mutableStateOf(activeSetlist.name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = NordColors.Card,
            title = { Text("Переименовать сет-лист", color = NordColors.TextPrimary) },
            text = {
                NordTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Название",
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        onRenameSetlist(name)
                        showRenameDialog = false
                    }
                }) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Отмена") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = NordColors.Card,
            title = { Text("Удалить сет-лист?", color = NordColors.TextPrimary) },
            text = { Text("Удалить «${activeSetlist.name}» и все его песни?", color = NordColors.TextMuted) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteSetlist()
                }) { Text("Удалить", color = NordColors.RedDanger) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Отмена") }
            }
        )
    }

    if (showUnlockConfirm) {
        AlertDialog(
            onDismissRequest = { showUnlockConfirm = false },
            containerColor = NordColors.Card,
            title = { Text("Снять защиту 🔒?", color = NordColors.TextPrimary) },
            text = { Text("После снятия защиты сет-лист и песни в нём можно будет удалить или перезаписать.", color = NordColors.TextMuted) },
            confirmButton = {
                TextButton(onClick = {
                    showUnlockConfirm = false
                    onSetLocked(false)
                }) { Text("Снять защиту", color = NordColors.Amber) }
            },
            dismissButton = {
                TextButton(onClick = { showUnlockConfirm = false }) { Text("Отмена") }
            }
        )
    }
}

// Кастомная иконка «нота с плюсом» в стиле Material Rounded (24×24, скруглённые штрихи).
private val MusicNotePlusIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "MusicNotePlus",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Головка ноты (слегка наклонённый овал)
        path(fill = SolidColor(Color.Black)) {
            moveTo(4.70f, 17.35f)
            curveTo(4.75f, 15.95f, 6.20f, 14.85f, 7.95f, 14.85f)
            curveTo(9.70f, 14.85f, 11.08f, 16.00f, 11.03f, 17.40f)
            curveTo(10.98f, 18.80f, 9.53f, 19.90f, 7.78f, 19.90f)
            curveTo(6.03f, 19.90f, 4.65f, 18.75f, 4.70f, 17.35f)
            close()
        }
        // Штиль и флажок ноты
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(10.55f, 17.10f)
            lineTo(10.55f, 4.90f)
            curveTo(12.75f, 5.45f, 14.15f, 6.90f, 13.80f, 9.35f)
        }
        // Плюс в правом верхнем углу
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(16.80f, 5.80f)
            lineTo(20.40f, 5.80f)
            moveTo(18.60f, 4.00f)
            lineTo(18.60f, 7.60f)
        }
    }.build()
}

@Composable
private fun SetlistMenuActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentColor: Color = NordColors.TextPrimary
) {
    val effectiveColor = if (enabled) contentColor else NordColors.TextMuted.copy(alpha = 0.45f)
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = NordColors.CardHover,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            1.dp,
            if (enabled) NordColors.BorderStrong else NordColors.Border.copy(alpha = 0.4f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = effectiveColor, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(3.dp))
            Text(
                text = label,
                color = effectiveColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

