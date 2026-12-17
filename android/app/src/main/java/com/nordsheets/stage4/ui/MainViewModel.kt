package com.nordsheets.stage4.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nordsheets.stage4.charts.ChordTransposer
import com.nordsheets.stage4.charts.DirectChordFetcher
import com.nordsheets.stage4.charts.IRealParser
import com.nordsheets.stage4.charts.ParsedImportedChart
import com.nordsheets.stage4.charts.ParsedIRealSong
import com.nordsheets.stage4.data.AttachmentStorage
import com.nordsheets.stage4.data.StateRepository
import com.nordsheets.stage4.midi.MidiConnectionState
import com.nordsheets.stage4.midi.NordMidiEngine
import com.nordsheets.stage4.model.AppSettings
import com.nordsheets.stage4.model.AppState
import com.nordsheets.stage4.model.AttachmentMeta
import com.nordsheets.stage4.model.DemoData
import com.nordsheets.stage4.model.IRealChart
import com.nordsheets.stage4.model.Setlist
import com.nordsheets.stage4.model.Song
import com.nordsheets.stage4.model.SyncConfig
import com.nordsheets.stage4.sync.CloudSyncEngine
import com.nordsheets.stage4.sync.SyncTokenCodec
import com.nordsheets.stage4.sync.SyncUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class UiMode {
    STAGE,
    EDIT
}

data class ToastEvent(
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

@Immutable
data class PendingChartImportData(
    val irealInput: String = "",
    val textInput: String = "",
    val targetTab: Int = 0 // 0 = iReal, 1 = Text/URL
)

@Immutable
data class MainUiState(
    val appState: AppState = DemoData.createDemoState(),
    val isLoaded: Boolean = false,
    val uiMode: UiMode = UiMode.STAGE,
    val chartsFocusActive: Boolean = false,
    val activeSongId: String? = null,
    val chartFontSp: Int = 17,
    val activeChartFilter: String = "all",
    val midiDrawerOpen: Boolean = false,
    val logPanelOpen: Boolean = false,
    val setlistMenuOpen: Boolean = false,
    val editingSong: Song? = null,
    val isCreatingSong: Boolean = false,
    val editingQuick: Boolean = false,
    val quickSoundsOpen: Boolean = false,
    val organizerOpen: Boolean = false,
    val organizerInitialTab: Int = 0,
    val quickChartSongId: String? = null,
    val settingsOpen: Boolean = false,
    val chartImportOpen: Boolean = false,
    val pendingChartImport: PendingChartImportData? = null,
    val syncConfig: SyncConfig = SyncConfig(),
    val syncUiState: SyncUiState = SyncUiState.OFF,
    val syncLastError: String = "",
    val hasSyncBackup: Boolean = false,
    val appUpdateInfo: com.nordsheets.stage4.sync.AppUpdateInfo? = null,
    val isCheckingUpdate: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val updateProgress: Float = 0f
) {
    val activeSetlist: Setlist
        get() = appState.setlists.firstOrNull { it.id == appState.activeSetlistId }
            ?: appState.setlists.first()

    val activeSong: Song?
        get() = activeSetlist.songs.firstOrNull { it.id == activeSongId }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = StateRepository(application)
    val attachmentStorage = AttachmentStorage(application)
    val haptic = HapticHelper(application)

    private val _ui = MutableStateFlow(MainUiState())
    val ui: StateFlow<MainUiState> = _ui.asStateFlow()

    private val _toastEvents = MutableSharedFlow<ToastEvent>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<ToastEvent> = _toastEvents.asSharedFlow()

    private val midiEngine = NordMidiEngine(
        context = application,
        onPortSelectionChanged = { id, name ->
            viewModelScope.launch {
                val cur = _ui.value.appState
                if (cur.settings.selectedPortId != id || cur.settings.selectedPortName != name) {
                    val updated = cur.copy(
                        settings = cur.settings.copy(selectedPortId = id, selectedPortName = name)
                    )
                    _ui.update { it.copy(appState = updated) }
                    repo.saveState(updated)
                }
            }
        },
        onSimTriggered = {
            if (System.currentTimeMillis() >= simToastMuteUntil) {
                showToast(
                    message = "Порт MIDI не выбран — команды записаны в MIDI Лог (SIM)",
                    actionLabel = "Скрыть 10 мин",
                    onAction = { muteSimToastFor10Min() }
                )
            }
        }
    )

    val midiState: StateFlow<MidiConnectionState> = midiEngine.state

    private var simToastMuteUntil = 0L
    private var lastTriggerAt = 0L
    private var lastBadgeTapSongId: String? = null
    private var lastBadgeTapAt = 0L
    private var syncPushJob: Job? = null
    private var syncInFlight = false
    private var lastAutoPullAt = 0L
    private var pendingRemoteApplyAfterEdit = false

    private val draftPendingAdds = mutableSetOf<String>()
    private val draftPendingDeletes = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            val loadedState = repo.loadState()
            val syncCfg = repo.loadSyncConfig()
            val fontSp = repo.loadChartFontSp()
            simToastMuteUntil = repo.loadSimToastMuteUntil()

            midiEngine.updatePreferredPort(
                loadedState.settings.selectedPortId,
                loadedState.settings.selectedPortName
            )
            midiEngine.refreshPorts(autoSelect = true)

            val activeSl = loadedState.setlists.firstOrNull { it.id == loadedState.activeSetlistId }
                ?: loadedState.setlists.first()

            _ui.update {
                it.copy(
                    appState = loadedState,
                    isLoaded = true,
                    chartsFocusActive = activeSl.chartsMode,
                    chartFontSp = fontSp,
                    syncConfig = syncCfg,
                    syncUiState = if (syncCfg.enabled && syncCfg.roomId.isNotBlank()) SyncUiState.SYNCED else SyncUiState.OFF,
                    hasSyncBackup = repo.hasSyncBackup()
                )
            }

            if (syncCfg.enabled && syncCfg.roomId.isNotBlank()) {
                syncNow(interactive = false)
            }

            // Check for app updates in background (at most once every 12 hours)
            val prefs = application.getSharedPreferences("nord_sheets_update_prefs", android.content.Context.MODE_PRIVATE)
            val lastCheck = prefs.getLong("last_update_check_at", 0L)
            val now = System.currentTimeMillis()
            if (now - lastCheck > 12 * 60 * 60 * 1000L) {
                prefs.edit().putLong("last_update_check_at", now).apply()
                checkForAppUpdate(interactive = false)
            }
        }
    }

    fun showToast(message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        _toastEvents.tryEmit(ToastEvent(message, actionLabel, onAction))
    }

    private fun muteSimToastFor10Min() {
        val until = System.currentTimeMillis() + 10 * 60 * 1000L
        simToastMuteUntil = until
        viewModelScope.launch { repo.saveSimToastMuteUntil(until) }
        haptic.trigger(HapticKind.TAP)
    }

    private fun commitState(newState: AppState, touchTimestamp: Boolean = true) {
        val finalState = if (touchTimestamp) {
            newState.copy(updatedAt = System.currentTimeMillis())
        } else {
            newState
        }
        _ui.update { it.copy(appState = finalState) }
        viewModelScope.launch {
            repo.saveState(finalState)
        }
        if (touchTimestamp) {
            scheduleSyncPush()
        }
    }

    // ---------------- UI Navigation & Drawers ----------------

    fun setUiMode(mode: UiMode) {
        _ui.update { it.copy(uiMode = mode) }
        haptic.trigger(HapticKind.TAP)
    }

    fun toggleChartsFocus() {
        _ui.update { st ->
            if (!st.activeSetlist.chartsMode) st
            else st.copy(chartsFocusActive = !st.chartsFocusActive, activeChartFilter = "all")
        }
        haptic.trigger(HapticKind.TAP)
    }

    fun setChartFilter(filter: String) {
        _ui.update { it.copy(activeChartFilter = filter) }
    }

    fun changeChartFont(delta: Int) {
        val next = (_ui.value.chartFontSp + delta).coerceIn(13, 30)
        _ui.update { it.copy(chartFontSp = next) }
        viewModelScope.launch { repo.saveChartFontSp(next) }
    }

    fun toggleMidiDrawer() {
        _ui.update { it.copy(midiDrawerOpen = !it.midiDrawerOpen) }
    }

    fun closeMidiDrawer() {
        _ui.update { it.copy(midiDrawerOpen = false) }
    }

    fun toggleLogPanel() {
        _ui.update { it.copy(logPanelOpen = !it.logPanelOpen) }
    }

    fun closeLogPanel() {
        _ui.update { it.copy(logPanelOpen = false) }
    }

    fun toggleSetlistMenu() {
        _ui.update { it.copy(setlistMenuOpen = !it.setlistMenuOpen) }
    }

    fun openOrganizer(initialTab: Int = 0) {
        _ui.update { it.copy(organizerOpen = true, organizerInitialTab = initialTab, setlistMenuOpen = false) }
    }

    fun closeOrganizer() {
        _ui.update { it.copy(organizerOpen = false) }
    }

    fun openQuickChart(songId: String) {
        _ui.update { it.copy(quickChartSongId = songId) }
        haptic.trigger(HapticKind.TAP)
    }

    fun closeQuickChart() {
        _ui.update { it.copy(quickChartSongId = null) }
    }

    fun openSettings() {
        _ui.update {
            it.copy(
                settingsOpen = true,
                midiDrawerOpen = false,
                hasSyncBackup = repo.hasSyncBackup()
            )
        }
    }

    fun closeSettings() {
        _ui.update { it.copy(settingsOpen = false) }
    }

    // ---------------- MIDI Controls ----------------

    fun refreshMidiPorts() {
        midiEngine.refreshPorts(autoSelect = true)
    }

    fun selectMidiPort(portId: String) {
        midiEngine.selectPort(portId)
    }

    fun clearMidiLog() {
        midiEngine.clearLog()
    }

    fun sendPanic() {
        midiEngine.sendPanic(_ui.value.appState.settings.globalChannel)
        haptic.trigger(HapticKind.CONFIRM)
        showToast("Panic отправлен на канал ${_ui.value.appState.settings.globalChannel}")
    }

    fun selectAndTriggerSong(songId: String, bypassGuard: Boolean = false) {
        val now = System.currentTimeMillis()
        val guardMs = _ui.value.appState.settings.doubleTapGuardMs
        if (!bypassGuard && guardMs > 0 && now - lastTriggerAt < guardMs) {
            return
        }
        val sl = _ui.value.activeSetlist
        val song = sl.songs.firstOrNull { it.id == songId } ?: return
        lastTriggerAt = now
        _ui.update { it.copy(activeSongId = songId, activeChartFilter = "all") }
        midiEngine.triggerSongMidi(song, sl, _ui.value.appState.settings, isTest = false)
        haptic.trigger(HapticKind.TAP)
    }

    fun onSongBadgeTapped(songId: String) {
        val now = System.currentTimeMillis()
        if (lastBadgeTapSongId == songId && now - lastBadgeTapAt <= 400L) {
            lastBadgeTapSongId = null
            lastBadgeTapAt = 0L
            openSongEditor(songId)
        } else {
            lastBadgeTapSongId = songId
            lastBadgeTapAt = now
            selectAndTriggerSong(songId)
        }
    }

    fun prevSong() {
        val songs = _ui.value.activeSetlist.songs
        if (songs.isEmpty()) return
        val curIdx = songs.indexOfFirst { it.id == _ui.value.activeSongId }
        val nextIdx = if (curIdx <= 0) 0 else curIdx - 1
        selectAndTriggerSong(songs[nextIdx].id, bypassGuard = true)
    }

    fun nextSong() {
        val songs = _ui.value.activeSetlist.songs
        if (songs.isEmpty()) return
        val curIdx = songs.indexOfFirst { it.id == _ui.value.activeSongId }
        val nextIdx = if (curIdx < 0) 0 else minOf(songs.lastIndex, curIdx + 1)
        selectAndTriggerSong(songs[nextIdx].id, bypassGuard = true)
    }

    // ---------------- Setlists CRUD & Protection ----------------

    fun selectSetlist(setlistId: String) {
        val cur = _ui.value.appState
        val target = cur.setlists.firstOrNull { it.id == setlistId } ?: return
        commitState(cur.copy(activeSetlistId = target.id), touchTimestamp = true)
        _ui.update {
            it.copy(
                activeSongId = null,
                chartsFocusActive = target.chartsMode,
                activeChartFilter = "all"
            )
        }
    }

    fun createSetlist(name: String) {
        val clean = name.trim().ifEmpty { return }
        val newSl = Setlist(id = DemoData.uid("sl"), name = clean)
        val cur = _ui.value.appState
        commitState(
            cur.copy(
                activeSetlistId = newSl.id,
                setlists = cur.setlists + newSl
            )
        )
        _ui.update { it.copy(activeSongId = null, chartsFocusActive = false, setlistMenuOpen = false) }
        showToast("Сет-лист «$clean» создан")
    }

    fun renameActiveSetlist(name: String) {
        val clean = name.trim().ifEmpty { return }
        val cur = _ui.value.appState
        val activeId = _ui.value.activeSetlist.id
        commitState(
            cur.copy(
                setlists = cur.setlists.map { sl ->
                    if (sl.id == activeId) sl.copy(name = clean) else sl
                }
            )
        )
        showToast("Переименовано")
    }

    fun duplicateActiveSetlist() {
        val src = _ui.value.activeSetlist
        val copySl = src.copy(
            id = DemoData.uid("sl"),
            name = "${src.name} (копия)",
            locked = false,
            songs = src.songs.map { s -> s.copy(id = DemoData.uid("song")) }
        )
        val cur = _ui.value.appState
        commitState(
            cur.copy(
                activeSetlistId = copySl.id,
                setlists = cur.setlists + copySl
            )
        )
        _ui.update { it.copy(activeSongId = null, chartsFocusActive = copySl.chartsMode) }
        showToast("Сет-лист дублирован")
    }

    fun deleteActiveSetlist() {
        val cur = _ui.value.appState
        val target = _ui.value.activeSetlist
        if (target.locked) {
            showToast("Сет-лист защищён 🔒. Сначала снимите защиту.")
            return
        }
        if (cur.setlists.size <= 1) {
            showToast("Нельзя удалить последний сет-лист")
            return
        }
        val remaining = cur.setlists.filterNot { it.id == target.id }
        val nextActive = remaining.first()
        commitState(
            cur.copy(
                activeSetlistId = nextActive.id,
                setlists = remaining
            )
        )
        _ui.update {
            it.copy(
                activeSongId = null,
                chartsFocusActive = nextActive.chartsMode,
                setlistMenuOpen = false
            )
        }
        pruneUnusedAttachments()
        showToast("Сет-лист удалён")
    }

    fun toggleActiveSetlistChartsMode(enabled: Boolean) {
        val cur = _ui.value.appState
        val activeId = _ui.value.activeSetlist.id
        commitState(
            cur.copy(
                setlists = cur.setlists.map { sl ->
                    if (sl.id == activeId) sl.copy(chartsMode = enabled) else sl
                }
            )
        )
        _ui.update { it.copy(chartsFocusActive = enabled, activeChartFilter = "all") }
    }

    fun setActiveSetlistLocked(locked: Boolean) {
        val cur = _ui.value.appState
        val activeId = _ui.value.activeSetlist.id
        commitState(
            cur.copy(
                setlists = cur.setlists.map { sl ->
                    if (sl.id == activeId) sl.copy(locked = locked) else sl
                }
            )
        )
        showToast(if (locked) "Защита от удаления включена 🔒" else "Защита от удаления снята")
    }

    // ---------------- Songs CRUD & Reorder ----------------

    fun reorderSong(fromIndex: Int, toIndex: Int) {
        val sl = _ui.value.activeSetlist
        if (fromIndex !in sl.songs.indices || toIndex !in sl.songs.indices || fromIndex == toIndex) return
        val mutable = sl.songs.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        val cur = _ui.value.appState
        commitState(
            cur.copy(
                setlists = cur.setlists.map {
                    if (it.id == sl.id) it.copy(songs = mutable) else it
                }
            )
        )
    }

    fun duplicateSong(songId: String) {
        val sl = _ui.value.activeSetlist
        val idx = sl.songs.indexOfFirst { it.id == songId }
        if (idx == -1) return
        val src = sl.songs[idx]
        val copy = src.copy(
            id = DemoData.uid("song"),
            title = "${src.title} (копия)",
            ccList = src.ccList.map { it.copy(id = DemoData.uid("cc")) }
        )
        val mutable = sl.songs.toMutableList()
        mutable.add(idx + 1, copy)
        val cur = _ui.value.appState
        commitState(
            cur.copy(
                setlists = cur.setlists.map {
                    if (it.id == sl.id) it.copy(songs = mutable) else it
                }
            )
        )
        showToast("Песня дублирована")
    }

    fun deleteSong(songId: String) {
        val sl = _ui.value.activeSetlist
        if (sl.locked) {
            showToast("Сет-лист защищён 🔒 — удаление песен заблокировано")
            return
        }
        val cur = _ui.value.appState
        commitState(
            cur.copy(
                setlists = cur.setlists.map {
                    if (it.id == sl.id) it.copy(songs = it.songs.filterNot { s -> s.id == songId }) else it
                }
            )
        )
        if (_ui.value.activeSongId == songId) {
            _ui.update { it.copy(activeSongId = null) }
        }
        pruneUnusedAttachments()
        showToast("Песня удалена")
    }

    fun transposeActiveSong(delta: Int) {
        val song = _ui.value.activeSong ?: return
        transposeSong(song.id, delta)
    }

    fun transposeSong(songId: String, delta: Int) {
        val sl = _ui.value.activeSetlist
        val song = sl.songs.firstOrNull { it.id == songId } ?: return
        val nextTranspose = if (delta == 0) 0 else ChordTransposer.clampTranspose(song.chartTranspose + delta)
        val nextIReal = song.ireal?.copy(transpose = nextTranspose)
        val updatedSong = song.copy(chartTranspose = nextTranspose, ireal = nextIReal)
        val cur = _ui.value.appState
        commitState(
            cur.copy(
                setlists = cur.setlists.map {
                    if (it.id == sl.id) {
                        it.copy(songs = it.songs.map { s -> if (s.id == song.id) updatedSong else s })
                    } else it
                }
            )
        )
        haptic.trigger(HapticKind.TAP)
    }

    // ---------------- Song Editor ----------------

    fun openSongEditor(songId: String?) {
        draftPendingAdds.clear()
        draftPendingDeletes.clear()
        val curSettings = _ui.value.appState.settings
        if (songId == null) {
            val newSong = Song(
                id = DemoData.uid("song"),
                title = "",
                program = com.nordsheets.stage4.model.ProgramConfig(
                    enabled = true,
                    mode = "nord_program",
                    bank = curSettings.lastBank,
                    page = 1,
                    slot = 1,
                    liveSlot = 1,
                    delayAfterMs = 50
                )
            )
            _ui.update { it.copy(editingSong = newSong, isCreatingSong = true) }
        } else {
            val existing = _ui.value.activeSetlist.songs.firstOrNull { it.id == songId } ?: return
            _ui.update { it.copy(editingSong = existing, isCreatingSong = false) }
        }
    }

    // ---------------- Избранные звуки ----------------

    fun openQuickSounds() {
        _ui.update { it.copy(quickSoundsOpen = true, midiDrawerOpen = false) }
        haptic.trigger(HapticKind.TAP)
    }

    fun closeQuickSounds() {
        _ui.update { it.copy(quickSoundsOpen = false) }
    }

    fun triggerQuickSound(soundId: String) {
        val snd = _ui.value.appState.quickSounds.firstOrNull { it.id == soundId } ?: return
        lastTriggerAt = System.currentTimeMillis()
        midiEngine.triggerSongMidi(snd, null, _ui.value.appState.settings, isTest = false)
        haptic.trigger(HapticKind.CONFIRM)
        _ui.update { it.copy(quickSoundsOpen = false) }
        showToast("Выбран звук: ${snd.title}")
    }

    fun openQuickSoundEditor(soundId: String?) {
        draftPendingAdds.clear()
        draftPendingDeletes.clear()
        val cur = _ui.value.appState
        val existing = soundId?.let { id -> cur.quickSounds.firstOrNull { it.id == id } }
        val draft = existing ?: Song(
            id = DemoData.uid("quick"),
            title = "",
            program = com.nordsheets.stage4.model.ProgramConfig(
                enabled = true,
                mode = "nord_program",
                bank = cur.settings.lastBank,
                page = 1,
                slot = 1,
                liveSlot = 1,
                delayAfterMs = 50
            )
        )
        _ui.update { it.copy(editingSong = draft, isCreatingSong = existing == null, editingQuick = true) }
    }

    fun deleteQuickSound(soundId: String) {
        val cur = _ui.value.appState
        val now = System.currentTimeMillis()
        commitState(
            cur.copy(
                quickSounds = cur.quickSounds.filterNot { it.id == soundId },
                quickSoundsUpdatedAt = now
            )
        )
        haptic.trigger(HapticKind.CONFIRM)
    }

    fun updateEditingSong(transform: (Song) -> Song) {
        _ui.update { st ->
            val ed = st.editingSong ?: return@update st
            st.copy(editingSong = transform(ed))
        }
    }

    fun rememberLastBank(bank: String) {
        val cur = _ui.value.appState
        if (cur.settings.lastBank != bank) {
            commitState(
                cur.copy(settings = cur.settings.copy(lastBank = bank)),
                touchTimestamp = false
            )
        }
    }

    suspend fun importAttachmentForDraft(uri: Uri): AttachmentMeta? {
        return try {
            val resolver = getApplication<Application>().contentResolver
            val meta = attachmentStorage.importFromUri(resolver, uri)
            draftPendingAdds.add(meta.id)
            updateEditingSong { s -> s.copy(attachments = s.attachments + meta) }
            showToast("Файл «${meta.name}» добавлен")
            meta
        } catch (e: Exception) {
            showToast("Ошибка чтения файла: ${e.message}")
            null
        }
    }

    fun removeAttachmentFromDraft(attId: String) {
        if (attId in draftPendingAdds) {
            draftPendingAdds.remove(attId)
            viewModelScope.launch { attachmentStorage.deleteAttachment(attId) }
        } else {
            draftPendingDeletes.add(attId)
        }
        updateEditingSong { s ->
            s.copy(attachments = s.attachments.filterNot { it.id == attId })
        }
    }

    fun testDraftMidi(song: Song) {
        val normalized = DemoData.normalizeSong(song)
        midiEngine.triggerSongMidi(normalized, _ui.value.activeSetlist, _ui.value.appState.settings, isTest = true)
        haptic.trigger(HapticKind.CONFIRM)
        val mState = midiState.value
        showToast(
            if (mState.isPortOpen) "Отправлено в ${mState.selectedPortName}"
            else "Порт не выбран — проверено в MIDI Логе (симуляция)"
        )
    }

    fun saveEditingSong(edited: Song) {
        if (_ui.value.editingQuick) {
            saveQuickSound(edited)
            return
        }
        val normalized = DemoData.normalizeSong(
            edited.copy(title = edited.title.trim().ifEmpty { "Без названия" })
        )
        val sl = _ui.value.activeSetlist
        val cur = _ui.value.appState
        val isNew = _ui.value.isCreatingSong
        val updatedSongs = if (isNew) {
            sl.songs + normalized
        } else {
            sl.songs.map { if (it.id == normalized.id) normalized else it }
        }
        val nextLastBank = if (normalized.program.mode == "nord_program") normalized.program.bank else cur.settings.lastBank

        draftPendingAdds.clear()
        val toDelete = draftPendingDeletes.toSet()
        draftPendingDeletes.clear()

        _ui.update {
            it.copy(
                editingSong = null,
                isCreatingSong = false,
                activeSongId = if (isNew) normalized.id else it.activeSongId
            )
        }

        commitState(
            cur.copy(
                settings = cur.settings.copy(lastBank = nextLastBank),
                setlists = cur.setlists.map { if (it.id == sl.id) it.copy(songs = updatedSongs) else it }
            )
        )
        if (toDelete.isNotEmpty()) {
            pruneUnusedAttachments()
        }
        haptic.trigger(HapticKind.CONFIRM)
        showToast("Песня сохранена")
        if (pendingRemoteApplyAfterEdit) {
            pendingRemoteApplyAfterEdit = false
            syncNow(interactive = false)
        }
    }

    private fun saveQuickSound(edited: Song) {
        val normalized = DemoData.normalizeSong(
            edited.copy(title = edited.title.trim().ifEmpty { "Без названия" }, attachments = emptyList())
        )
        val cur = _ui.value.appState
        val isNew = _ui.value.isCreatingSong
        val list = if (isNew) cur.quickSounds + normalized
        else cur.quickSounds.map { if (it.id == normalized.id) normalized else it }
        val nextLastBank = if (normalized.program.mode == "nord_program") normalized.program.bank else cur.settings.lastBank
        val now = System.currentTimeMillis()
        draftPendingAdds.clear()
        draftPendingDeletes.clear()
        _ui.update { it.copy(editingSong = null, isCreatingSong = false, editingQuick = false) }
        commitState(
            cur.copy(
                settings = cur.settings.copy(lastBank = nextLastBank),
                quickSounds = list,
                quickSoundsUpdatedAt = now
            )
        )
        haptic.trigger(HapticKind.CONFIRM)
        showToast("Избранный звук сохранён")
        if (pendingRemoteApplyAfterEdit) {
            pendingRemoteApplyAfterEdit = false
            syncNow(interactive = false)
        }
    }

    fun cancelEditingSong() {
        val toCleanup = draftPendingAdds.toList()
        draftPendingAdds.clear()
        draftPendingDeletes.clear()
        if (toCleanup.isNotEmpty()) {
            viewModelScope.launch {
                toCleanup.forEach { attachmentStorage.deleteAttachment(it) }
            }
        }
        _ui.update { it.copy(editingSong = null, isCreatingSong = false, editingQuick = false) }
        if (pendingRemoteApplyAfterEdit) {
            pendingRemoteApplyAfterEdit = false
            syncNow(interactive = false)
        }
    }

    fun getAttachmentFile(id: String): File? = attachmentStorage.getFile(id)

    private fun pruneUnusedAttachments() {
        val referenced = _ui.value.appState.setlists
            .flatMap { it.songs }
            .flatMap { it.attachments }
            .map { it.id }
            .toSet()
        viewModelScope.launch {
            attachmentStorage.pruneOrphans(referenced)
        }
    }

    // ---------------- Chart Import ----------------

    fun openChartImport(prefill: PendingChartImportData? = null) {
        _ui.update { it.copy(chartImportOpen = true, pendingChartImport = prefill) }
    }

    fun closeChartImport() {
        _ui.update { it.copy(chartImportOpen = false, pendingChartImport = null) }
    }

    suspend fun fetchChordsFromUrl(url: String): Result<ParsedImportedChart> =
        DirectChordFetcher.fetchFromUrl(url)

    fun applyIRealImportToDraft(song: ParsedIRealSong, fillMeta: Boolean) {
        val currentDraft = _ui.value.editingSong ?: return
        val chart = IRealChart(
            title = song.title,
            composer = song.composer,
            style = song.style,
            key = song.key,
            transpose = 0,
            raw = song.raw
        )
        updateEditingSong { ed ->
            ed.copy(
                title = if (fillMeta && ed.title.isBlank()) song.title else ed.title,
                key = if (fillMeta && ed.key.isBlank() && song.key.isNotBlank()) song.key else ed.key,
                bpm = if (fillMeta && ed.bpm.isBlank() && song.bpm.isNotBlank()) song.bpm else ed.bpm,
                ireal = chart
            )
        }
        closeChartImport()
        haptic.trigger(HapticKind.CONFIRM)
        showToast("iReal Pro «${song.title}» импортирован")
    }

    fun applyTextImportToDraft(parsed: ParsedImportedChart, append: Boolean, fillMeta: Boolean) {
        updateEditingSong { ed ->
            val nextText = if (append && ed.chartText.isNotBlank()) {
                "${ed.chartText.trimEnd()}\n\n${parsed.text}"
            } else {
                parsed.text
            }
            ed.copy(
                title = if (fillMeta && ed.title.isBlank() && parsed.meta.title.isNotBlank()) parsed.meta.title else ed.title,
                key = if (fillMeta && ed.key.isBlank() && parsed.meta.key.isNotBlank()) parsed.meta.key else ed.key,
                bpm = if (fillMeta && ed.bpm.isBlank() && parsed.meta.bpm.isNotBlank()) parsed.meta.bpm else ed.bpm,
                chartText = nextText
            )
        }
        closeChartImport()
        haptic.trigger(HapticKind.CONFIRM)
        showToast("Цифровка импортирована")
    }

    // ---------------- Organizer & Gig Builder ----------------

    fun transferSongBetweenSetlists(sourceId: String, targetId: String, songId: String, move: Boolean) {
        if (sourceId == targetId) return
        val cur = _ui.value.appState
        val srcSl = cur.setlists.firstOrNull { it.id == sourceId } ?: return
        val song = srcSl.songs.firstOrNull { it.id == songId } ?: return
        if (move && srcSl.locked) {
            showToast("Исходный сет-лист защищён 🔒 — перенос заблокирован")
            return
        }
        val cloned = if (move) song else song.copy(
            id = DemoData.uid("song"),
            ccList = song.ccList.map { it.copy(id = DemoData.uid("cc")) }
        )
        val nextSetlists = cur.setlists.map { sl ->
            when (sl.id) {
                sourceId -> if (move) sl.copy(songs = sl.songs.filterNot { it.id == songId }) else sl
                targetId -> sl.copy(songs = sl.songs + cloned)
                else -> sl
            }
        }
        commitState(cur.copy(setlists = nextSetlists))
        haptic.trigger(HapticKind.TAP)
    }

    fun createSetlistFromOrganizer(name: String): String? {
        val clean = name.trim().ifEmpty { return null }
        val newSl = Setlist(id = DemoData.uid("sl"), name = clean)
        val cur = _ui.value.appState
        commitState(cur.copy(setlists = cur.setlists + newSl))
        return newSl.id
    }

    fun checkForAppUpdate(interactive: Boolean) {
        if (_ui.value.isCheckingUpdate) return
        viewModelScope.launch {
            _ui.update { it.copy(isCheckingUpdate = true) }
            val currentCode = com.nordsheets.stage4.BuildConfig.VERSION_CODE
            val info = com.nordsheets.stage4.sync.UpdateManager.checkForUpdate(currentCode)
            _ui.update { it.copy(isCheckingUpdate = false, appUpdateInfo = info) }
            if (interactive) {
                if (info != null) {
                    showToast("Доступно обновление v${info.versionName}")
                } else {
                    showToast("Установлена актуальная версия")
                }
            }
        }
    }

    fun downloadAndInstallAppUpdate() {
        val info = _ui.value.appUpdateInfo ?: return
        if (_ui.value.isDownloadingUpdate) return
        viewModelScope.launch {
            _ui.update { it.copy(isDownloadingUpdate = true, updateProgress = 0f) }
            val context = getApplication<android.app.Application>()
            com.nordsheets.stage4.sync.UpdateManager.downloadAndInstallUpdate(
                context = context,
                updateInfo = info,
                onProgress = { progress ->
                    _ui.update { it.copy(updateProgress = progress) }
                },
                onError = { err ->
                    _ui.update { it.copy(isDownloadingUpdate = false, updateProgress = 0f) }
                    showToast("Ошибка обновления: $err")
                }
            )
            // If download succeeds, installation intent starts on Main thread
            _ui.update { it.copy(isDownloadingUpdate = false) }
        }
    }

    fun commitGigBuilder(
        pickedSongs: List<Song>,
        targetSetlistId: String?, // null = create new
        newSetlistName: String,
        replaceExisting: Boolean
    ) {
        if (pickedSongs.isEmpty()) {
            showToast("Добавьте хотя бы одну песню")
            return
        }
        val cur = _ui.value.appState
        val clonedSongs = pickedSongs.map { s ->
            s.copy(
                id = DemoData.uid("song"),
                ccList = s.ccList.map { it.copy(id = DemoData.uid("cc")) }
            )
        }

        if (targetSetlistId == null) {
            val cleanName = newSetlistName.trim().ifEmpty { "Выступление" }
            val newSl = Setlist(id = DemoData.uid("sl"), name = cleanName, songs = clonedSongs)
            commitState(
                cur.copy(
                    activeSetlistId = newSl.id,
                    setlists = cur.setlists + newSl
                )
            )
            _ui.update { it.copy(activeSongId = null, chartsFocusActive = false, organizerOpen = false) }
            showToast("Создан сет-лист «$cleanName» (${clonedSongs.size})")
        } else {
            val targetSl = cur.setlists.firstOrNull { it.id == targetSetlistId } ?: return
            if (replaceExisting && targetSl.locked) {
                showToast("Целевой сет-лист защищён 🔒 — перезапись отключена")
                return
            }
            val nextSongs = if (replaceExisting) clonedSongs else targetSl.songs + clonedSongs
            commitState(
                cur.copy(
                    activeSetlistId = targetSl.id,
                    setlists = cur.setlists.map { if (it.id == targetSl.id) it.copy(songs = nextSongs) else it }
                )
            )
            _ui.update { it.copy(activeSongId = null, chartsFocusActive = targetSl.chartsMode, organizerOpen = false) }
            showToast("Сет-лист «${targetSl.name}» обновлён (${nextSongs.size})")
        }
        haptic.trigger(HapticKind.CONFIRM)
    }

    // ---------------- Settings, Export / Import & Reset ----------------

    fun saveSettings(newSettings: AppSettings) {
        val cur = _ui.value.appState
        commitState(cur.copy(settings = newSettings))
        showToast("Настройки сохранены")
    }

    fun exportJsonText(): String = repo.exportStateJson(_ui.value.appState)

    fun importJsonFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val text = getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("Не удалось прочитать файл")
                val parsed = repo.parseImportedStateJson(text) ?: error("Неверный формат JSON NORD SHEETS")
                val curSettings = _ui.value.appState.settings
                val merged = parsed.copy(
                    updatedAt = System.currentTimeMillis(),
                    settings = parsed.settings.copy(
                        selectedPortId = curSettings.selectedPortId,
                        selectedPortName = curSettings.selectedPortName
                    )
                )
                commitState(merged, touchTimestamp = true)
                val activeSl = merged.setlists.firstOrNull { it.id == merged.activeSetlistId } ?: merged.setlists.first()
                _ui.update {
                    it.copy(
                        activeSongId = null,
                        chartsFocusActive = activeSl.chartsMode,
                        activeChartFilter = "all"
                    )
                }
                pruneUnusedAttachments()
                haptic.trigger(HapticKind.CONFIRM)
                showToast("Сет-листы импортированы (${merged.setlists.size})")
            } catch (e: Exception) {
                showToast("Ошибка импорта: ${e.message}")
            }
        }
    }

    fun resetToDemo() {
        val curSettings = _ui.value.appState.settings
        val demo = DemoData.createDemoState()
        val restored = demo.copy(
            updatedAt = System.currentTimeMillis(),
            settings = demo.settings.copy(
                selectedPortId = curSettings.selectedPortId,
                selectedPortName = curSettings.selectedPortName
            )
        )
        commitState(restored, touchTimestamp = true)
        _ui.update { it.copy(activeSongId = null, chartsFocusActive = false, activeChartFilter = "all") }
        pruneUnusedAttachments()
        showToast("Сброшено к демо-сет-листу")
    }

    // ---------------- Cloud Sync ----------------

    private fun saveSyncConfig(cfg: SyncConfig) {
        _ui.update {
            it.copy(
                syncConfig = cfg,
                syncUiState = if (cfg.enabled && cfg.roomId.isNotBlank()) SyncUiState.SYNCED else SyncUiState.OFF
            )
        }
        viewModelScope.launch { repo.saveSyncConfig(cfg) }
    }

    fun createSyncPair(provider: String, customUrl: String) {
        viewModelScope.launch {
            _ui.update { it.copy(syncUiState = SyncUiState.SYNCING, syncLastError = "") }
            val cfgDraft = SyncConfig(
                enabled = false,
                provider = provider,
                apiBaseUrl = customUrl.trim().trimEnd('/')
            )
            val res = CloudSyncEngine.createRoom(cfgDraft, _ui.value.appState)
            res.onSuccess { created ->
                val activeCfg = cfgDraft.copy(
                    enabled = true,
                    roomId = created.roomId,
                    writeKey = created.writeKey,
                    lastSyncedAt = System.currentTimeMillis()
                )
                saveSyncConfig(activeCfg)
                haptic.trigger(HapticKind.CONFIRM)
                showToast("Пара синхронизации создана")
            }.onFailure { err ->
                _ui.update {
                    it.copy(
                        syncUiState = SyncUiState.ERROR,
                        syncLastError = err.message ?: "Ошибка создания комнаты"
                    )
                }
                showToast("Ошибка создания пары: ${err.message}")
            }
        }
    }

    fun joinSyncPair(tokenOrUrl: String) {
        val decoded = SyncTokenCodec.decodeSyncToken(tokenOrUrl)
        if (decoded == null) {
            showToast("Неверный код или ссылка синхронизации")
            return
        }
        saveSyncConfig(decoded)
        syncNow(interactive = true)
    }

    fun unpairSync() {
        syncPushJob?.cancel()
        saveSyncConfig(SyncConfig())
        _ui.update { it.copy(syncUiState = SyncUiState.OFF, syncLastError = "") }
        showToast("Устройство отвязано от облака")
    }

    fun restoreSyncBackup() {
        viewModelScope.launch {
            val backup = repo.loadSyncBackup()
            if (backup == null) {
                showToast("Резервная копия не найдена")
                return@launch
            }
            val curSettings = _ui.value.appState.settings
            val now = System.currentTimeMillis()
            val restored = backup.copy(
                updatedAt = now,
                quickSoundsUpdatedAt = now,
                settings = backup.settings.copy(
                    selectedPortId = curSettings.selectedPortId,
                    selectedPortName = curSettings.selectedPortName
                )
            )
            commitState(restored, touchTimestamp = true)
            val activeSl = restored.setlists.firstOrNull { it.id == restored.activeSetlistId } ?: restored.setlists.first()
            _ui.update {
                it.copy(
                    activeSongId = null,
                    chartsFocusActive = activeSl.chartsMode,
                    activeChartFilter = "all"
                )
            }
            showToast("Локальная копия восстановлена")
        }
    }

    fun buildShareSyncUrl(): String = SyncTokenCodec.buildShareSyncUrl(_ui.value.syncConfig)

    fun encodeCurrentSyncToken(): String = SyncTokenCodec.encodeSyncToken(_ui.value.syncConfig)

    fun onAppResumed() {
        midiEngine.refreshPorts(autoSelect = true)
        val cfg = _ui.value.syncConfig
        if (!cfg.enabled || cfg.roomId.isBlank()) return
        val now = System.currentTimeMillis()
        if (now - lastAutoPullAt > 15_000L) {
            lastAutoPullAt = now
            syncNow(interactive = false)
        }
    }

    private fun scheduleSyncPush() {
        val cfg = _ui.value.syncConfig
        if (!cfg.enabled || cfg.roomId.isBlank()) return
        syncPushJob?.cancel()
        syncPushJob = viewModelScope.launch {
            delay(15_000L)
            syncNow(interactive = false)
        }
    }

    private suspend fun applyPulledState(merged: AppState, cfg: SyncConfig) {
        repo.saveState(merged)
        val activeSl = merged.setlists.firstOrNull { it.id == merged.activeSetlistId }
            ?: merged.setlists.first()
        val updatedCfg = cfg.copy(lastSyncedAt = System.currentTimeMillis())
        repo.saveSyncConfig(updatedCfg)
        _ui.update { st ->
            val keepSongId = st.activeSongId?.takeIf { id -> activeSl.songs.any { it.id == id } }
            st.copy(
                appState = merged,
                activeSongId = keepSongId,
                chartsFocusActive = activeSl.chartsMode,
                syncConfig = updatedCfg,
                syncUiState = SyncUiState.SYNCED,
                hasSyncBackup = repo.hasSyncBackup()
            )
        }
    }

    fun syncNow(interactive: Boolean = true) {
        val cfg = _ui.value.syncConfig
        if (!cfg.enabled || cfg.roomId.isBlank()) return
        syncPushJob?.cancel()
        if (syncInFlight) return

        viewModelScope.launch {
            syncInFlight = true
            _ui.update { it.copy(syncUiState = SyncUiState.SYNCING, syncLastError = "") }
            try {
                val pullRes = CloudSyncEngine.pullRoom(cfg)
                val remote = pullRes.getOrThrow()
                val localState = _ui.value.appState
                val remoteTs = remote.updatedAt
                val localTs = localState.updatedAt
                val normalizedRemote = DemoData.normalizeStateObject(
                    remote.state,
                    if (remoteTs > 0L) remoteTs else System.currentTimeMillis()
                ) ?: error("Некорректный формат удалённых данных")
                val remoteState = normalizedRemote.copy(
                    updatedAt = if (remoteTs > 0L) remoteTs else normalizedRemote.updatedAt,
                    settings = normalizedRemote.settings.copy(
                        selectedPortId = localState.settings.selectedPortId,
                        selectedPortName = localState.settings.selectedPortName
                    )
                )
                val localQuickTs = localState.quickSoundsUpdatedAt
                val remoteQuickTs = remoteState.quickSoundsUpdatedAt

                if (remoteTs > localTs) {
                    if (_ui.value.editingSong != null) {
                        pendingRemoteApplyAfterEdit = true
                        _ui.update { it.copy(syncUiState = SyncUiState.SYNCED) }
                        if (interactive) showToast("Обновление применится после закрытия редактора")
                    } else if (localQuickTs > remoteQuickTs) {
                        // Общий стейт новее в облаке, но избранные звуки изменены локально позже — не теряем их.
                        val merged = remoteState.copy(
                            quickSounds = localState.quickSounds,
                            quickSoundsUpdatedAt = localQuickTs,
                            updatedAt = maxOf(System.currentTimeMillis(), remoteTs + 1L, localTs + 1L)
                        )
                        if (localState.updatedAt > 0L) {
                            repo.backupBeforeSync("remote_pull", localState)
                        }
                        applyPulledState(merged, cfg)
                        CloudSyncEngine.pushRoom(cfg, merged).getOrThrow()
                        _ui.update { it.copy(syncUiState = SyncUiState.SYNCED) }
                        showToast("Синхронизировано из облака")
                    } else {
                        if (localState.updatedAt > 0L) {
                            repo.backupBeforeSync("remote_pull", localState)
                        }
                        applyPulledState(remoteState, cfg)
                        showToast("Синхронизировано из облака")
                    }
                } else if (localTs > remoteTs) {
                    val mergedLocal = if (remoteQuickTs > localQuickTs) {
                        // Избранные звуки новее в облаке — подтягиваем их перед отправкой локальных изменений.
                        localState.copy(
                            quickSounds = remoteState.quickSounds,
                            quickSoundsUpdatedAt = remoteQuickTs
                        )
                    } else {
                        localState
                    }
                    if (mergedLocal !== localState) {
                        if (localState.updatedAt > 0L) {
                            repo.backupBeforeSync("remote_pull", localState)
                        }
                        repo.saveState(mergedLocal)
                        _ui.update { it.copy(appState = mergedLocal) }
                    }
                    CloudSyncEngine.pushRoom(cfg, mergedLocal).getOrThrow()
                    val updatedCfg = cfg.copy(lastSyncedAt = System.currentTimeMillis())
                    repo.saveSyncConfig(updatedCfg)
                    _ui.update { it.copy(syncConfig = updatedCfg, syncUiState = SyncUiState.SYNCED) }
                    if (interactive) showToast("Изменения отправлены в облако")
                } else if (localQuickTs > remoteQuickTs) {
                    val pushed = localState.copy(
                        updatedAt = maxOf(System.currentTimeMillis(), localTs + 1L)
                    )
                    CloudSyncEngine.pushRoom(cfg, pushed).getOrThrow()
                    repo.saveState(pushed)
                    val updatedCfg = cfg.copy(lastSyncedAt = System.currentTimeMillis())
                    repo.saveSyncConfig(updatedCfg)
                    _ui.update {
                        it.copy(
                            appState = pushed,
                            syncConfig = updatedCfg,
                            syncUiState = SyncUiState.SYNCED
                        )
                    }
                    if (interactive) showToast("Изменения отправлены в облако")
                } else if (remoteQuickTs > localQuickTs) {
                    if (_ui.value.editingSong != null) {
                        pendingRemoteApplyAfterEdit = true
                        _ui.update { it.copy(syncUiState = SyncUiState.SYNCED) }
                        if (interactive) showToast("Обновление применится после закрытия редактора")
                    } else {
                        if (localState.updatedAt > 0L) {
                            repo.backupBeforeSync("remote_pull", localState)
                        }
                        applyPulledState(remoteState, cfg)
                        showToast("Синхронизировано из облака")
                    }
                } else {
                    val updatedCfg = cfg.copy(lastSyncedAt = System.currentTimeMillis())
                    repo.saveSyncConfig(updatedCfg)
                    _ui.update { it.copy(syncConfig = updatedCfg, syncUiState = SyncUiState.SYNCED) }
                    if (interactive) showToast("Всё уже синхронизировано")
                }
            } catch (err: Exception) {
                val msg = err.message ?: "Ошибка сети"
                _ui.update { it.copy(syncUiState = SyncUiState.ERROR, syncLastError = msg) }
                if (interactive) showToast("Ошибка синхронизации: $msg")
            } finally {
                syncInFlight = false
            }
        }
    }

    // ---------------- Incoming Deep Links & Share Intents ----------------

    fun handleIncomingSharedText(rawText: String?) {
        val text = rawText?.trim().orEmpty()
        if (text.isEmpty()) return

        if (text.contains("#sync=", ignoreCase = true) || SyncTokenCodec.decodeSyncToken(text) != null) {
            joinSyncPair(text)
            return
        }

        if (text.contains("irealb://", ignoreCase = true) || text.contains("irealbook://", ignoreCase = true)) {
            val songs = IRealParser.parseIRealUrl(text)
            if (songs.size == 1) {
                val parsed = songs.first()
                val newSong = Song(
                    id = DemoData.uid("song"),
                    title = parsed.title,
                    key = parsed.key,
                    bpm = parsed.bpm,
                    program = com.nordsheets.stage4.model.ProgramConfig(
                        enabled = true,
                        bank = _ui.value.appState.settings.lastBank
                    ),
                    ireal = IRealChart(
                        title = parsed.title,
                        composer = parsed.composer,
                        style = parsed.style,
                        key = parsed.key,
                        transpose = 0,
                        raw = parsed.raw
                    )
                )
                _ui.update { it.copy(editingSong = newSong, isCreatingSong = true) }
                showToast("Открыт iReal Pro «${parsed.title}» — выберите патч и сохраните")
                return
            } else {
                openSongEditor(null)
                openChartImport(PendingChartImportData(irealInput = text, targetTab = 0))
                return
            }
        }

        // URL or chord text shared from browser / Freetar / UG / AmDm
        if (_ui.value.editingSong == null) {
            openSongEditor(null)
        }
        val sharedUrl = DirectChordFetcher.extractFirstUrl(text)
        openChartImport(PendingChartImportData(textInput = sharedUrl ?: text, targetTab = 1))
    }

    override fun onCleared() {
        super.onCleared()
        midiEngine.release()
    }
}

