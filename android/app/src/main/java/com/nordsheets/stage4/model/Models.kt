package com.nordsheets.stage4.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

val NordJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    isLenient = true
}

@Immutable
@Serializable
data class AppState(
    val schemaVersion: Int = 1,
    val updatedAt: Long = 0L,
    val settings: AppSettings = AppSettings(),
    val activeSetlistId: String = "",
    val setlists: List<Setlist> = emptyList(),
    // Избранные звуки: быстрый доступ к базовым патчам (Song используется как контейнер program+ccList).
    val quickSounds: List<Song> = emptyList(),
    // Время последнего изменения quickSounds (независимо от общего updatedAt для слияния при синке).
    val quickSoundsUpdatedAt: Long = 0L
)

@Immutable
@Serializable
data class AppSettings(
    val globalChannel: Int = 1,
    val bankMode: String = "ns4",
    val doubleTapGuardMs: Int = 350,
    val selectedPortId: String = "",
    val selectedPortName: String = "",
    val pcNumbering: String = "0-based",
    val lastBank: String = "A"
)

@Immutable
@Serializable
data class Setlist(
    val id: String = "",
    val name: String = "Сет-лист",
    val chartsMode: Boolean = false,
    val locked: Boolean = false,
    val songs: List<Song> = emptyList()
)

@Immutable
@Serializable
data class Song(
    val id: String = "",
    val title: String = "Без названия",
    val key: String = "",
    val bpm: String = "",
    val note: String = "",
    val program: ProgramConfig = ProgramConfig(),
    val ccList: List<CcItem> = emptyList(),
    val chartText: String = "",
    val chartTranspose: Int = 0,
    val ireal: IRealChart? = null,
    val attachments: List<AttachmentMeta> = emptyList(),
    // Иконка инструмента для плитки «Избранных звуков» (ключ QuickSoundIcon; пусто — авто).
    val icon: String = ""
)

@Immutable
@Serializable
data class ProgramConfig(
    val enabled: Boolean = true,
    val mode: String = "nord_program",
    val bank: String = "A",
    val page: Int = 1,
    val slot: Int = 1,
    val liveSlot: Int = 1,
    val channel: Int? = null,
    val order: String = "before_cc",
    val delayAfterMs: Int = 50,
    val raw: RawProgram = RawProgram()
)

@Immutable
@Serializable
data class RawProgram(
    val sendMsb: Boolean = true,
    val msb: Int = 0,
    val sendLsb: Boolean = true,
    val lsb: Int = 0,
    val pc: Int = 0
)

@Immutable
@Serializable
data class CcItem(
    val id: String = "",
    val enabled: Boolean = true,
    val channel: Int? = null,
    val cc: Int = 7,
    val value: Int = 127,
    val delayMs: Int = 0,
    val label: String = "",
    val compEnable: Boolean? = null,
    val compFast: Boolean? = null,
    val nrpnMsb: Int? = null,
    val nrpnLsb: Int? = null
)

@Immutable
@Serializable
data class IRealChart(
    val title: String = "",
    val composer: String = "",
    val style: String = "",
    val key: String = "",
    val transpose: Int = 0,
    val raw: String = ""
)

@Immutable
@Serializable
data class AttachmentMeta(
    val id: String = "",
    val name: String = "Файл",
    val type: String = "",
    val size: Long = 0L
)

@Immutable
@Serializable
data class SyncConfig(
    val enabled: Boolean = false,
    val provider: String = "textdb",
    val apiBaseUrl: String = "",
    val roomId: String = "",
    val writeKey: String = "",
    val lastSyncedAt: Long = 0L
)

@Serializable
data class SyncBackupEnvelope(
    val backedUpAt: Long = 0L,
    val reason: String = "",
    val state: AppState
)

@Serializable
data class CloudSyncPayload(
    val app: String = "nord-sheets",
    val updatedAt: Long = 0L,
    val state: AppState
)

@Serializable
data class CloudCompressedPayload(
    val app: String = "nord-sheets",
    val updatedAt: Long = 0L,
    val enc: String = "gzip-b64",
    val data: String
)

@Serializable
data class CloudCreateResponse(
    val id: String = "",
    val writeKey: String = "",
    val updatedAt: Long = 0L
)

@Serializable
data class CloudPullEnvelope(
    val id: String = "",
    val updatedAt: Long = 0L,
    val state: AppState? = null,
    val enc: String = "",
    val data: String = ""
)

@Immutable
data class MidiLogEntry(
    val id: Long = 0L,
    val time: String,
    val modeText: String,
    val isSim: Boolean,
    val isError: Boolean,
    val channel: Int,
    val cmd: String,
    val value: String,
    val hex: String
)

