package com.nordsheets.stage4.model

import com.nordsheets.stage4.charts.ChordTransposer
import com.nordsheets.stage4.midi.NordMidiConstants
import com.nordsheets.stage4.midi.NordMidiMapper.clampMidi
import java.util.UUID

object DemoData {
    fun uid(prefix: String = "id"): String {
        val rnd = UUID.randomUUID().toString().replace("-", "").take(6)
        val ts = System.currentTimeMillis().toString(36).takeLast(4)
        return "${prefix}_${rnd}${ts}"
    }

    fun createDemoState(): AppState {
        val sl1Id = uid("sl")
        val sl2Id = uid("sl")
        return AppState(
            schemaVersion = 1,
            updatedAt = 0L,
            settings = AppSettings(),
            activeSetlistId = sl1Id,
            setlists = listOf(
                Setlist(
                    id = sl1Id,
                    name = "Сетлист — Демо Nord Stage 4",
                    chartsMode = false,
                    locked = false,
                    songs = listOf(
                        Song(
                            id = uid("song"),
                            title = "Intro / Piano Ballad",
                            key = "Cmaj",
                            bpm = "74",
                            note = "Мягкий рояль, Layer Scene I",
                            program = ProgramConfig(
                                enabled = true,
                                mode = "nord_program",
                                bank = "A",
                                page = 2,
                                slot = 6,
                                liveSlot = 1,
                                delayAfterMs = 50,
                                raw = RawProgram(true, 0, true, 0, 13)
                            ),
                            ccList = listOf(
                                CcItem(uid("cc"), true, null, 8, 0, 0, "Layer Scene"),
                                CcItem(uid("cc"), true, null, 7, 118, 0, "Main Volume")
                            )
                        ),
                        Song(
                            id = uid("song"),
                            title = "Neon Drive",
                            key = "Am",
                            bpm = "122",
                            note = "Синт-лид + Layer Scene II в припеве",
                            program = ProgramConfig(
                                enabled = true,
                                mode = "nord_program",
                                bank = "B",
                                page = 1,
                                slot = 3,
                                liveSlot = 1,
                                delayAfterMs = 50,
                                raw = RawProgram(true, 0, true, 0, 66)
                            ),
                            ccList = listOf(
                                CcItem(uid("cc"), true, null, 8, 127, 0, "Layer Scene")
                            )
                        ),
                        Song(
                            id = uid("song"),
                            title = "Funky Organ Groove",
                            key = "Em",
                            bpm = "108",
                            note = "B3 + Control Pedal на 100",
                            program = ProgramConfig(
                                enabled = true,
                                mode = "nord_program",
                                bank = "C",
                                page = 4,
                                slot = 2,
                                liveSlot = 1,
                                delayAfterMs = 50,
                                raw = RawProgram(true, 0, true, 1, 25)
                            ),
                            ccList = listOf(
                                CcItem(uid("cc"), true, null, 11, 100, 0, "Control Pedal")
                            )
                        ),
                        Song(
                            id = uid("song"),
                            title = "Atmosphere Pad",
                            key = "D",
                            bpm = "90",
                            note = "Задержка CC после смены банка",
                            program = ProgramConfig(
                                enabled = true,
                                mode = "nord_program",
                                bank = "D",
                                page = 1,
                                slot = 5,
                                liveSlot = 1,
                                delayAfterMs = 50,
                                raw = RawProgram(true, 0, true, 1, 68)
                            ),
                            ccList = listOf(
                                CcItem(uid("cc"), true, null, 7, 110, 0, "Main Volume")
                            )
                        ),
                        Song(
                            id = uid("song"),
                            title = "Live Jam Patch",
                            key = "G",
                            bpm = "116",
                            note = "Быстрый слот Live 1",
                            program = ProgramConfig(
                                enabled = true,
                                mode = "nord_live",
                                bank = "A",
                                page = 1,
                                slot = 1,
                                liveSlot = 1,
                                delayAfterMs = 50,
                                raw = RawProgram(true, 1, true, 0, 0)
                            ),
                            ccList = emptyList()
                        )
                    )
                ),
                Setlist(
                    id = sl2Id,
                    name = "Акустика / Запасной",
                    chartsMode = false,
                    locked = false,
                    songs = listOf(
                        Song(
                            id = uid("song"),
                            title = "Grand Piano Pure",
                            key = "F",
                            bpm = "80",
                            note = "Чистый рояль A 11",
                            program = ProgramConfig(
                                enabled = true,
                                mode = "nord_program",
                                bank = "A",
                                page = 1,
                                slot = 1,
                                liveSlot = 1,
                                delayAfterMs = 50,
                                raw = RawProgram(true, 0, true, 0, 0)
                            ),
                            ccList = emptyList()
                        )
                    )
                )
            )
        )
    }

    fun normalizeSong(raw: Song): Song {
        val p = raw.program
        val normalizedIReal = raw.ireal?.takeIf { it.raw.isNotBlank() }?.let { ir ->
            IRealChart(
                title = ir.title,
                composer = ir.composer,
                style = ir.style,
                key = ir.key,
                transpose = ChordTransposer.clampTranspose(ir.transpose),
                raw = ir.raw
            )
        }
        return Song(
            id = raw.id.ifBlank { uid("song") },
            title = raw.title.ifBlank { "Без названия" },
            key = raw.key,
            bpm = raw.bpm,
            note = raw.note,
            program = ProgramConfig(
                enabled = p.enabled,
                mode = if (p.mode in listOf("nord_program", "nord_live", "raw")) p.mode else "nord_program",
                bank = if (p.bank in NordMidiConstants.BANKS) p.bank else "A",
                page = clampMidi(p.page, 1, 8),
                slot = clampMidi(p.slot, 1, 8),
                liveSlot = clampMidi(p.liveSlot, 1, 8),
                channel = p.channel?.let { clampMidi(it, 1, 16) },
                order = if (p.order == "after_cc") "after_cc" else "before_cc",
                delayAfterMs = clampMidi(p.delayAfterMs, 0, 5000),
                raw = RawProgram(
                    sendMsb = p.raw.sendMsb,
                    msb = clampMidi(p.raw.msb),
                    sendLsb = p.raw.sendLsb,
                    lsb = clampMidi(p.raw.lsb),
                    pc = clampMidi(p.raw.pc)
                )
            ),
            ccList = raw.ccList.map { c ->
                CcItem(
                    id = c.id.ifBlank { uid("cc") },
                    enabled = c.enabled,
                    channel = c.channel?.let { clampMidi(it, 1, 16) },
                    cc = clampMidi(c.cc),
                    value = clampMidi(c.value),
                    delayMs = clampMidi(c.delayMs, 0, 10000),
                    label = c.label,
                    compEnable = c.compEnable,
                    compFast = c.compFast,
                    nrpnMsb = c.nrpnMsb?.let { clampMidi(it) },
                    nrpnLsb = c.nrpnLsb?.let { clampMidi(it) }
                )
            },
            chartText = raw.chartText,
            chartTranspose = ChordTransposer.clampTranspose(raw.chartTranspose),
            icon = raw.icon.trim().lowercase(),
            ireal = normalizedIReal,
            attachments = raw.attachments
                .filter { it.id.isNotBlank() }
                .map { a ->
                    AttachmentMeta(
                        id = a.id,
                        name = a.name.ifBlank { "Файл" },
                        type = a.type,
                        size = a.size.coerceAtLeast(0L)
                    )
                }
        )
    }

    fun normalizeStateObject(parsed: AppState?, fallbackUpdatedAt: Long = 1L): AppState? {
        if (parsed == null || parsed.setlists.isEmpty()) return null
        val setlists = parsed.setlists.map { sl ->
            Setlist(
                id = sl.id.ifBlank { uid("sl") },
                name = sl.name.ifBlank { "Сет-лист" },
                chartsMode = sl.chartsMode,
                locked = sl.locked,
                songs = sl.songs.map { normalizeSong(it) }
            )
        }
        val activeId = if (setlists.any { it.id == parsed.activeSetlistId }) {
            parsed.activeSetlistId
        } else {
            setlists.first().id
        }
        val s = parsed.settings
        val updatedAt = if (parsed.updatedAt >= 0L) parsed.updatedAt else fallbackUpdatedAt
        val effectiveBaseTs = if (updatedAt > 0L) updatedAt else fallbackUpdatedAt
        val quickSounds = parsed.quickSounds.map { normalizeSong(it) }
        val quickSoundsUpdatedAt = when {
            parsed.quickSoundsUpdatedAt > 0L -> parsed.quickSoundsUpdatedAt
            quickSounds.isNotEmpty() -> effectiveBaseTs
            else -> 0L
        }
        return AppState(
            schemaVersion = 1,
            updatedAt = updatedAt,
            settings = AppSettings(
                globalChannel = clampMidi(s.globalChannel, 1, 16),
                bankMode = if (s.bankMode == "lsb_per_bank") "lsb_per_bank" else "ns4",
                doubleTapGuardMs = clampMidi(s.doubleTapGuardMs, 0, 2000),
                selectedPortId = s.selectedPortId,
                selectedPortName = s.selectedPortName,
                pcNumbering = if (s.pcNumbering == "1-based") "1-based" else "0-based",
                lastBank = if (s.lastBank in NordMidiConstants.BANKS) s.lastBank else "A"
            ),
            activeSetlistId = activeId,
            setlists = setlists,
            quickSounds = quickSounds,
            quickSoundsUpdatedAt = quickSoundsUpdatedAt
        )
    }
}

