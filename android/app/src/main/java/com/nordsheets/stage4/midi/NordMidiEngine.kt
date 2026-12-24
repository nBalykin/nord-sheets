package com.nordsheets.stage4.midi

import android.content.Context
import android.content.pm.PackageManager
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiInputPort
import android.media.midi.MidiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Immutable
import com.nordsheets.stage4.model.AppSettings
import com.nordsheets.stage4.model.MidiLogEntry
import com.nordsheets.stage4.model.Setlist
import com.nordsheets.stage4.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

@Immutable
data class MidiPortInfo(
    val id: String,
    val name: String,
    val deviceInfo: MidiDeviceInfo,
    val portNumber: Int
)

enum class TxFlashMode {
    NONE,
    TX,
    SIM
}

@Immutable
data class MidiConnectionState(
    val midiSupported: Boolean = false,
    val ports: List<MidiPortInfo> = emptyList(),
    val selectedPortId: String = "",
    val selectedPortName: String = "",
    val isPortOpen: Boolean = false,
    val txFlash: TxFlashMode = TxFlashMode.NONE,
    val logEntries: List<MidiLogEntry> = emptyList(),
    val diagnosticError: String? = null
)

class NordMidiEngine(
    context: Context,
    private val onPortSelectionChanged: (portId: String, portName: String) -> Unit,
    private val onSimTriggered: () -> Unit
) {
    private val appContext = context.applicationContext
    private val midiFeatureSupported = appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_MIDI)
    private val midiManager = appContext.getSystemService(Context.MIDI_SERVICE) as? MidiManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val midiDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + midiDispatcher)
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private val nextLogId = AtomicLong(1L)

    private var openDevice: MidiDevice? = null
    private var openInputPort: MidiInputPort? = null
    private var openPortId: String = ""
    private var lastSentMainVol: Int? = null
    private var pendingScheduleJob: Job? = null
    private var flashClearJob: Job? = null

    private var preferredPortId: String = ""
    private var preferredPortName: String = ""

    private val _state = MutableStateFlow(
        MidiConnectionState(
            midiSupported = midiManager != null,
            diagnosticError = when {
                midiManager == null -> "Системный сервис Android MIDI недоступен на этом устройстве."
                !midiFeatureSupported -> "Система сообщает об отсутствии FEATURE_MIDI (используется режим симуляции без кабеля)."
                else -> null
            }
        )
    )
    val state: StateFlow<MidiConnectionState> = _state.asStateFlow()

    private val deviceCallback = object : MidiManager.DeviceCallback() {
        override fun onDeviceAdded(device: MidiDeviceInfo) {
            refreshPorts(autoSelect = true)
        }

        override fun onDeviceRemoved(device: MidiDeviceInfo) {
            if (openDevice?.info?.id == device.id) {
                closeCurrentPort()
            }
            refreshPorts(autoSelect = true)
        }
    }

    init {
        registerCallbacks()
        refreshPorts(autoSelect = true)
    }

    fun updatePreferredPort(portId: String, portName: String) {
        preferredPortId = portId
        preferredPortName = portName
    }

    @Suppress("DEPRECATION")
    private fun registerCallbacks() {
        val mgr = midiManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                mgr.registerDeviceCallback(
                    MidiManager.TRANSPORT_MIDI_BYTE_STREAM,
                    { runnable -> mainHandler.post(runnable) },
                    deviceCallback
                )
            } else {
                mgr.registerDeviceCallback(deviceCallback, mainHandler)
            }
        } catch (e: Exception) {
            _state.update { it.copy(diagnosticError = "Ошибка регистрации MIDI callback: ${e.message}") }
        }
    }

    @Suppress("DEPRECATION")
    private fun listAllDevices(): Collection<MidiDeviceInfo> {
        val mgr = midiManager ?: return emptyList()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            mgr.getDevicesForTransport(MidiManager.TRANSPORT_MIDI_BYTE_STREAM)
        } else {
            mgr.devices.toList()
        }
    }

    fun refreshPorts(autoSelect: Boolean = true) {
        val devices = listAllDevices()
        val ports = mutableListOf<MidiPortInfo>()
        for (dev in devices) {
            val props = dev.properties
            val devName = props.getString(MidiDeviceInfo.PROPERTY_NAME)
                ?: props.getString(MidiDeviceInfo.PROPERTY_PRODUCT)
                ?: props.getString(MidiDeviceInfo.PROPERTY_MANUFACTURER)
                ?: "MIDI Device ${dev.id}"

            val inputPorts = dev.ports.filter { it.type == MidiDeviceInfo.PortInfo.TYPE_INPUT }
            for (p in inputPorts) {
                val pName = p.name?.takeIf { it.isNotBlank() }?.let { "$devName ($it)" } ?: devName
                ports.add(
                    MidiPortInfo(
                        id = "${dev.id}:${p.portNumber}",
                        name = pName,
                        deviceInfo = dev,
                        portNumber = p.portNumber
                    )
                )
            }
        }

        _state.update { it.copy(ports = ports) }

        if (ports.isEmpty()) {
            closeCurrentPort()
            _state.update { it.copy(selectedPortId = "", isPortOpen = false) }
            return
        }

        val currentStillPresent = ports.firstOrNull { it.id == openPortId }
        if (currentStillPresent != null && openInputPort != null) {
            _state.update {
                it.copy(
                    selectedPortId = currentStillPresent.id,
                    selectedPortName = currentStillPresent.name,
                    isPortOpen = true
                )
            }
            return
        }

        if (autoSelect) {
            val matched = ports.firstOrNull { it.id == preferredPortId }
                ?: preferredPortName.takeIf { it.isNotBlank() }?.let { name ->
                    ports.firstOrNull { it.name == name }
                }
                ?: ports.firstOrNull { it.name.contains("Nord", ignoreCase = true) }
                ?: if (ports.size == 1) ports.first() else null

            if (matched != null) {
                selectPort(matched.id)
            }
        }
    }

    fun selectPort(portId: String) {
        if (portId.isBlank()) {
            closeCurrentPort()
            preferredPortId = ""
            preferredPortName = ""
            onPortSelectionChanged("", "")
            _state.update { it.copy(selectedPortId = "", selectedPortName = "", isPortOpen = false) }
            return
        }

        val target = _state.value.ports.firstOrNull { it.id == portId } ?: return
        if (openPortId == target.id && openInputPort != null) return

        closeCurrentPort()
        val mgr = midiManager ?: return

        mgr.openDevice(target.deviceInfo, { device ->
            if (device == null) {
                _state.update {
                    it.copy(
                        isPortOpen = false,
                        diagnosticError = "Не удалось открыть порт ${target.name}"
                    )
                }
                return@openDevice
            }
            val inputPort = device.openInputPort(target.portNumber)
            if (inputPort == null) {
                try { device.close() } catch (_: Exception) {}
                _state.update {
                    it.copy(
                        isPortOpen = false,
                        diagnosticError = "Порт ${target.name} занят другим приложением"
                    )
                }
                return@openDevice
            }
            openDevice = device
            openInputPort = inputPort
            openPortId = target.id
            preferredPortId = target.id
            preferredPortName = target.name
            onPortSelectionChanged(target.id, target.name)
            _state.update {
                it.copy(
                    selectedPortId = target.id,
                    selectedPortName = target.name,
                    isPortOpen = true,
                    diagnosticError = null
                )
            }
        }, mainHandler)
    }

    private fun closeCurrentPort() {
        try { openInputPort?.close() } catch (_: Exception) {}
        try { openDevice?.close() } catch (_: Exception) {}
        openInputPort = null
        openDevice = null
        openPortId = ""
    }

    private fun flashTxLed(isSimulation: Boolean) {
        flashClearJob?.cancel()
        _state.update { it.copy(txFlash = if (isSimulation) TxFlashMode.SIM else TxFlashMode.TX) }
        flashClearJob = scope.launch {
            delay(240)
            _state.update { it.copy(txFlash = TxFlashMode.NONE) }
        }
    }

    private fun appendLog(entry: MidiLogEntry) {
        _state.update { st ->
            val updated = (listOf(entry) + st.logEntries).take(150)
            st.copy(logEntries = updated)
        }
    }

    fun clearLog() {
        _state.update { it.copy(logEntries = emptyList()) }
    }

    private fun sendMidiBytes(bytes: ByteArray, ch: Int, cmd: String, valueStr: String) {
        val timeStr = timeFormat.format(Date())
        val port = openInputPort
        var modeText = "TX"
        var isSim = false
        var isErr = false

        if (port != null) {
            try {
                port.send(bytes, 0, bytes.size)
                flashTxLed(false)
            } catch (e: Exception) {
                modeText = "ERR: ${e.message ?: "TX"}"
                isErr = true
                closeCurrentPort()
                _state.update { it.copy(isPortOpen = false) }
            }
        } else {
            modeText = "НЕТ ПОРТА (SIM)"
            isSim = true
            flashTxLed(true)
        }

        appendLog(
            MidiLogEntry(
                id = nextLogId.getAndIncrement(),
                time = timeStr,
                modeText = modeText,
                isSim = isSim,
                isError = isErr,
                channel = ch,
                cmd = cmd,
                value = valueStr,
                hex = NordMidiMapper.toHexBytes(bytes)
            )
        )
    }

    private fun sendCC(channel: Int, cc: Int, value: Int, label: String = "") {
        val ch = NordMidiMapper.clampMidi(channel, 1, 16)
        val ccNum = NordMidiMapper.clampMidi(cc, 0, 127)
        val valNum = NordMidiMapper.clampMidi(value, 0, 127)
        val bytes = byteArrayOf((0xB0 or (ch - 1)).toByte(), ccNum.toByte(), valNum.toByte())
        val presetName = label.ifBlank { NordMidiConstants.CC_NAME_MAP[ccNum].orEmpty() }
        val cmdText = if (presetName.isNotEmpty()) "CC $ccNum ($presetName)" else "CC $ccNum"
        sendMidiBytes(bytes, ch, cmdText, valNum.toString())
    }

    private fun sendNRPN(channel: Int, msb: Int, lsb: Int, value: Int, label: String = "") {
        val prefix = if (label.isNotEmpty()) "$label · " else ""
        sendCC(channel, 99, msb, "${prefix}NRPN MSB")
        sendCC(channel, 98, lsb, "${prefix}NRPN LSB")
        sendCC(channel, 6, 0, "${prefix}Data MSB")
        sendCC(channel, 38, value, "${prefix}Data LSB")
    }

    private fun sendProgramChange(channel: Int, pc: Int) {
        val ch = NordMidiMapper.clampMidi(channel, 1, 16)
        val pcNum = NordMidiMapper.clampMidi(pc, 0, 127)
        val bytes = byteArrayOf((0xC0 or (ch - 1)).toByte(), pcNum.toByte())
        sendMidiBytes(bytes, ch, "Program Change", "$pcNum (#${pcNum + 1})")
    }

    fun triggerSongMidi(
        song: Song,
        activeSetlist: Setlist?,
        settings: AppSettings,
        isTest: Boolean = false
    ) {
        pendingScheduleJob?.cancel()
        if (openInputPort == null && !isTest) {
            onSimTriggered()
        }

        val globalCh = NordMidiMapper.clampMidi(settings.globalChannel, 1, 16)
        val progInfo = NordMidiMapper.computeNordMidi(song.program, settings.bankMode)
        val progCh = song.program.channel ?: globalCh
        val enabledCCs = song.ccList.filter { it.enabled }.toMutableList()

        val hasOwnMainVol = enabledCCs.any { it.cc == NordMidiConstants.MAIN_VOLUME_CC }
        val setlistHasMainVol = activeSetlist?.songs?.any { s ->
            s.ccList.any { it.enabled && it.cc == NordMidiConstants.MAIN_VOLUME_CC }
        } == true

        if (!hasOwnMainVol && (setlistHasMainVol || (lastSentMainVol != null && lastSentMainVol != 127))) {
            enabledCCs.add(
                com.nordsheets.stage4.model.CcItem(
                    id = "auto_main_vol",
                    enabled = true,
                    channel = progCh,
                    cc = NordMidiConstants.MAIN_VOLUME_CC,
                    value = 127,
                    delayMs = 0,
                    label = "Main Volume (авто 127)"
                )
            )
        }

        pendingScheduleJob = scope.launch {
            fun sendProg() {
                if (progInfo != null) {
                    if (progInfo.sendMsb) sendCC(progCh, 0, progInfo.msb, "Bank MSB")
                    if (progInfo.sendLsb) sendCC(progCh, 32, progInfo.lsb, "Bank LSB")
                    sendProgramChange(progCh, progInfo.pc)
                }
            }

            suspend fun sendAllCCs() {
                if (enabledCCs.isEmpty()) return
                val grouped = enabledCCs.groupBy { NordMidiMapper.clampMidi(it.delayMs, 0, 10000) }
                val sortedDelays = grouped.keys.sorted()
                var elapsed = 0L
                for (targetDelay in sortedDelays) {
                    val waitMs = targetDelay.toLong() - elapsed
                    if (waitMs > 0) {
                        delay(waitMs)
                        elapsed += waitMs
                    }
                    for (item in grouped[targetDelay].orEmpty()) {
                        val ch = item.channel ?: globalCh
                        if (item.nrpnMsb != null && item.nrpnLsb != null) {
                            sendNRPN(
                                ch,
                                item.nrpnMsb,
                                item.nrpnLsb,
                                item.value,
                                item.label.ifBlank { "NRPN ${item.nrpnMsb}:${item.nrpnLsb}" }
                            )
                            continue
                        }
                        if (item.cc == NordMidiConstants.COMPRESSOR_AMOUNT_CC) {
                            item.compEnable?.let { en ->
                                sendNRPN(ch, 2, 96, if (en) 127 else 0, "Comp Enable")
                            }
                            item.compFast?.let { fast ->
                                sendNRPN(ch, 2, 97, if (fast) 127 else 0, "Comp Fast")
                            }
                        }
                        sendCC(ch, item.cc, item.value, item.label)
                        if (item.cc == NordMidiConstants.MAIN_VOLUME_CC) {
                            lastSentMainVol = NordMidiMapper.clampMidi(item.value, 0, 127)
                        }
                    }
                }
            }

            if (song.program.order == "after_cc") {
                sendAllCCs()
                sendProg()
            } else {
                sendProg()
                val pauseMs = if (progInfo != null) song.program.delayAfterMs.coerceAtLeast(0).toLong() else 0L
                if (pauseMs > 0 && enabledCCs.isNotEmpty()) {
                    delay(pauseMs)
                }
                sendAllCCs()
            }
        }
    }

    fun sendPanic(globalChannel: Int) {
        pendingScheduleJob?.cancel()
        val ch = NordMidiMapper.clampMidi(globalChannel, 1, 16)
        scope.launch {
            sendCC(ch, 123, 0, "All Notes Off")
            sendCC(ch, 120, 0, "All Sound Off")
            sendCC(ch, 64, 0, "Sustain Off")
        }
    }

    fun release() {
        pendingScheduleJob?.cancel()
        flashClearJob?.cancel()
        closeCurrentPort()
        try {
            midiManager?.unregisterDeviceCallback(deviceCallback)
        } catch (_: Exception) {}
    }
}
