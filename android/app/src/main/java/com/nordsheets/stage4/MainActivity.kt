package com.nordsheets.stage4

import android.content.Intent
import android.hardware.usb.UsbManager
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.EditText
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.lazy.rememberLazyListState
import com.nordsheets.stage4.ui.components.QuickSoundsPanel
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nordsheets.stage4.ui.MainUiState
import com.nordsheets.stage4.ui.MainViewModel
import com.nordsheets.stage4.ui.UiMode
import com.nordsheets.stage4.ui.components.BottomTransportBar
import com.nordsheets.stage4.ui.components.ChartImportDialog
import com.nordsheets.stage4.ui.components.ChartsStageView
import com.nordsheets.stage4.ui.components.HeaderBar
import com.nordsheets.stage4.ui.components.MidiDrawerPanel
import com.nordsheets.stage4.ui.components.MidiLogPanel
import com.nordsheets.stage4.ui.components.OrganizerDialog
import com.nordsheets.stage4.ui.components.QuickChartDialog
import com.nordsheets.stage4.ui.components.SetlistBar
import com.nordsheets.stage4.ui.components.SettingsAndSyncDialog
import com.nordsheets.stage4.ui.components.SongEditorDialog
import com.nordsheets.stage4.ui.components.SongStageGrid
import com.nordsheets.stage4.ui.theme.NordColors
import com.nordsheets.stage4.ui.theme.NordSheetsTheme
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private val pedalScrollEvents = MutableSharedFlow<Int>(extraBufferCapacity = 8)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        handleIntent(intent)

        setContent {
            NordSheetsTheme {
                NordSheetsRootScreen(
                    viewModel = viewModel,
                    pedalScrollEvents = pedalScrollEvents
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                intent.dataString?.let { viewModel.handleIncomingSharedText(it) }
            }
            UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                viewModel.refreshMidiPorts()
            }
            Intent.ACTION_SEND -> {
                if (intent.type == "text/plain") {
                    intent.getStringExtra(Intent.EXTRA_TEXT)?.let {
                        viewModel.handleIncomingSharedText(it)
                    }
                }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val ui = viewModel.ui.value
        val modalOpen = ui.quickSoundsOpen || ui.editingSong != null || ui.organizerOpen || ui.settingsOpen || ui.chartImportOpen || ui.quickChartSongId != null
        val textFocused = currentFocus is EditText

        if (!modalOpen && !textFocused && event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_PAGE_UP -> {
                    if (ui.chartsFocusActive && event.keyCode == KeyEvent.KEYCODE_PAGE_UP) {
                        pedalScrollEvents.tryEmit(-360)
                    } else {
                        viewModel.prevSong()
                    }
                    return true
                }
                KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_PAGE_DOWN, KeyEvent.KEYCODE_SPACE -> {
                    if (ui.chartsFocusActive && event.keyCode == KeyEvent.KEYCODE_PAGE_DOWN) {
                        pedalScrollEvents.tryEmit(360)
                    } else {
                        viewModel.nextSong()
                    }
                    return true
                }
                KeyEvent.KEYCODE_DPAD_UP -> {
                    if (ui.chartsFocusActive) {
                        pedalScrollEvents.tryEmit(-240)
                        return true
                    }
                }
                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    if (ui.chartsFocusActive) {
                        pedalScrollEvents.tryEmit(240)
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }
}

@Composable
private fun NordSheetsRootScreen(
    viewModel: MainViewModel,
    pedalScrollEvents: MutableSharedFlow<Int>
) {
    val ui: MainUiState by viewModel.ui.collectAsStateWithLifecycle()
    val midiState by viewModel.midiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val chartsScrollState = rememberScrollState()
    val songListState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { ev ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val res = snackbarHostState.showSnackbar(
                message = ev.message,
                actionLabel = ev.actionLabel,
                duration = if (ev.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (res == SnackbarResult.ActionPerformed) {
                ev.onAction?.invoke()
            }
        }
    }

    LaunchedEffect(Unit) {
        pedalScrollEvents.collect { delta ->
            val target = (chartsScrollState.value + delta).coerceIn(0, chartsScrollState.maxValue)
            scope.launch { chartsScrollState.animateScrollTo(target) }
        }
    }

    val activeSetlist = ui.activeSetlist
    val activeSong = ui.activeSong

    // Одно окно Activity (enableEdgeToEdge) — единственный источник системных инсетов.
    // Scaffold раздаёт их декларативно: bottomBar сам держит navigationBars, контент получает
    // innerPadding (статус-бар/cutout сверху, фактическая высота докбара снизу).
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = NordColors.Bg,
            contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
            bottomBar = {
                BottomTransportBar(
                    setlist = activeSetlist,
                    activeSong = activeSong,
                    chartsFocusActive = ui.chartsFocusActive && activeSetlist.chartsMode,
                    onPrev = viewModel::prevSong,
                    onNext = viewModel::nextSong,
                    onCenterClick = {
                        activeSong?.let { viewModel.selectAndTriggerSong(it.id, bypassGuard = true) }
                    },
                    onOpenQuickChart = viewModel::openQuickChart
                )
            },
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(12.dp),
                        containerColor = NordColors.SurfaceHighest,
                        contentColor = NordColors.TextPrimary,
                        actionColor = NordColors.NordRedOnTonal
                    )
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                HeaderBar(
                    chartsModeEnabled = activeSetlist.chartsMode,
                    chartsFocusActive = ui.chartsFocusActive,
                    syncUiState = ui.syncUiState,
                    midiState = midiState,
                    onToggleChartsView = viewModel::toggleChartsFocus,
                    onOpenQuickSounds = viewModel::openQuickSounds,
                    onSyncClick = {
                        if (ui.syncConfig.enabled && ui.syncConfig.roomId.isNotBlank()) {
                            viewModel.syncNow(interactive = true)
                        } else {
                            viewModel.openSettings()
                        }
                    },
                    onMidiPillClick = viewModel::toggleMidiDrawer
                )

                MidiDrawerPanel(
                    visible = ui.midiDrawerOpen,
                    midiState = midiState,
                    onSelectPort = viewModel::selectMidiPort,
                    onRefreshPorts = viewModel::refreshMidiPorts,
                    onPanic = viewModel::sendPanic,
                    onToggleLog = viewModel::toggleLogPanel,
                    onOpenSettings = viewModel::openSettings
                )

                MidiLogPanel(
                    visible = ui.logPanelOpen,
                    midiState = midiState,
                    onClear = viewModel::clearMidiLog,
                    onClose = viewModel::closeLogPanel
                )

                val showCharts = ui.chartsFocusActive && activeSetlist.chartsMode
                AnimatedContent(
                    targetState = showCharts,
                    transitionSpec = {
                        if (targetState) {
                            (slideInHorizontally(tween(260)) { it / 5 } + fadeIn(tween(260))) togetherWith
                                (slideOutHorizontally(tween(200)) { -it / 5 } + fadeOut(tween(160)))
                        } else {
                            (slideInHorizontally(tween(260)) { -it / 5 } + fadeIn(tween(260))) togetherWith
                                (slideOutHorizontally(tween(200)) { it / 5 } + fadeOut(tween(160)))
                        }
                    },
                    label = "chartsToggle",
                    modifier = Modifier.weight(1f)
                ) { charts ->
                    if (charts) {
                        ChartsStageView(
                            song = activeSong,
                            chartFontSp = ui.chartFontSp,
                            activeFilter = ui.activeChartFilter,
                            scrollState = chartsScrollState,
                            getAttachmentFile = viewModel::getAttachmentFile,
                            onSelectFilter = viewModel::setChartFilter,
                            onTranspose = viewModel::transposeActiveSong,
                            onFontChange = viewModel::changeChartFont,
                            onEditSong = { songId -> viewModel.openSongEditor(songId) },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            SetlistBar(
                                setlists = ui.appState.setlists,
                                activeSetlist = activeSetlist,
                                uiMode = ui.uiMode,
                                menuExpanded = ui.setlistMenuOpen,
                                onSelectSetlist = viewModel::selectSetlist,
                                onToggleMenu = viewModel::toggleSetlistMenu,
                                onSetUiMode = viewModel::setUiMode,
                                onAddSong = { viewModel.openSongEditor(null) },
                                onCreateSetlist = viewModel::createSetlist,
                                onRenameSetlist = viewModel::renameActiveSetlist,
                                onDuplicateSetlist = viewModel::duplicateActiveSetlist,
                                onDeleteSetlist = viewModel::deleteActiveSetlist,
                                onOpenOrganizer = { viewModel.openOrganizer(0) },
                                onOpenGigBuilder = { viewModel.openOrganizer(1) },
                                onToggleChartsMode = viewModel::toggleActiveSetlistChartsMode,
                                onSetLocked = viewModel::setActiveSetlistLocked
                            )

                                SongStageGrid(
                                    setlist = activeSetlist,
                                    activeSongId = ui.activeSongId,
                                    uiMode = ui.uiMode,
                                    onSongClick = { songId -> viewModel.selectAndTriggerSong(songId) },
                                    onBadgeTap = { songId ->
                                        if (ui.uiMode == UiMode.EDIT) viewModel.openSongEditor(songId)
                                        else viewModel.onSongBadgeTapped(songId)
                                    },
                                    onOpenQuickChart = viewModel::openQuickChart,
                                    onEditSong = { songId -> viewModel.openSongEditor(songId) },
                                    onDuplicateSong = viewModel::duplicateSong,
                                    onDeleteSong = viewModel::deleteSong,
                                    onReorderSong = viewModel::reorderSong,
                                    onStartDragHaptic = { viewModel.haptic.trigger(com.nordsheets.stage4.ui.HapticKind.DRAG) },
                                    onDragSwapHaptic = { viewModel.haptic.trigger(com.nordsheets.stage4.ui.HapticKind.TAP) },
                                    lazyListState = songListState,
                                    modifier = Modifier.weight(1f)
                                )
                        }
                    }
                }
            }
        }
        // Полноэкранные панели — соседи Scaffold в том же окне, поэтому инсеты у них
        // те же, что и у главного экрана (см. FullScreenPanel).

        // Quick Chart Modal (in List mode)
        ui.quickChartSongId?.let { qId ->
            activeSetlist.songs.firstOrNull { it.id == qId }?.let { qSong ->
                QuickChartDialog(
                    song = qSong,
                    chartFontSp = ui.chartFontSp,
                    getAttachmentFile = viewModel::getAttachmentFile,
                    onTranspose = { delta -> viewModel.transposeSong(qSong.id, delta) },
                    onFontChange = viewModel::changeChartFont,
                    onEditSong = { songId -> viewModel.openSongEditor(songId) },
                    onDismiss = viewModel::closeQuickChart
                )
            }
        }

        if (ui.quickSoundsOpen) {
            QuickSoundsPanel(
                sounds = ui.appState.quickSounds,
                onTrigger = viewModel::triggerQuickSound,
                onEdit = viewModel::openQuickSoundEditor,
                onDelete = viewModel::deleteQuickSound,
                onDismiss = viewModel::closeQuickSounds
            )
        }

        // Modals
        ui.editingSong?.let { draft ->
            SongEditorDialog(
                song = draft,
                isNew = ui.isCreatingSong,
                quickMode = ui.editingQuick,
                settings = ui.appState.settings,
                onUpdateDraft = viewModel::updateEditingSong,
                onRememberLastBank = viewModel::rememberLastBank,
                onImportAttachment = { uri -> viewModel.importAttachmentForDraft(uri) },
                onRemoveAttachment = viewModel::removeAttachmentFromDraft,
                onOpenChartImport = { viewModel.openChartImport() },
                onTestMidi = viewModel::testDraftMidi,
                onCancel = viewModel::cancelEditingSong,
                onSave = viewModel::saveEditingSong,
                onHaptic = viewModel.haptic::trigger
            )
        }

        if (ui.chartImportOpen) {
            ChartImportDialog(
                initialQueryTitle = ui.editingSong?.title.orEmpty(),
                prefill = ui.pendingChartImport,
                onFetchUrl = viewModel::fetchChordsFromUrl,
                onApplyIReal = viewModel::applyIRealImportToDraft,
                onApplyText = viewModel::applyTextImportToDraft,
                onDismiss = viewModel::closeChartImport
            )
        }

        if (ui.organizerOpen) {
            OrganizerDialog(
                setlists = ui.appState.setlists,
                activeSetlistId = activeSetlist.id,
                initialTab = ui.organizerInitialTab,
                onTransferSong = viewModel::transferSongBetweenSetlists,
                onCreateSetlist = viewModel::createSetlistFromOrganizer,
                onCommitBuilder = viewModel::commitGigBuilder,
                onDismiss = viewModel::closeOrganizer
            )
        }

        if (ui.settingsOpen) {
            val shareUrl = remember(ui.syncConfig) { viewModel.buildShareSyncUrl() }
            val syncToken = remember(ui.syncConfig) { viewModel.encodeCurrentSyncToken() }
            SettingsAndSyncDialog(
                settings = ui.appState.settings,
                syncConfig = ui.syncConfig,
                syncUiState = ui.syncUiState,
                syncLastError = ui.syncLastError,
                hasSyncBackup = ui.hasSyncBackup,
                shareUrl = shareUrl,
                syncToken = syncToken,
                appUpdateInfo = ui.appUpdateInfo,
                isCheckingUpdate = ui.isCheckingUpdate,
                isDownloadingUpdate = ui.isDownloadingUpdate,
                updateProgress = ui.updateProgress,
                onCreateSyncPair = viewModel::createSyncPair,
                onJoinSyncPair = viewModel::joinSyncPair,
                onSyncNow = { viewModel.syncNow(interactive = true) },
                onUnpairSync = viewModel::unpairSync,
                onRestoreSyncBackup = viewModel::restoreSyncBackup,
                onSaveSettings = viewModel::saveSettings,
                onExportJsonText = viewModel::exportJsonText,
                onImportJsonUri = viewModel::importJsonFromUri,
                onResetDemo = viewModel::resetToDemo,
                onCheckUpdate = { interactive -> viewModel.checkForAppUpdate(interactive) },
                onDownloadAndInstallUpdate = viewModel::downloadAndInstallAppUpdate,
                onShowToast = { msg -> viewModel.showToast(msg) },
                onDismiss = viewModel::closeSettings
            )
        }
    }
}


