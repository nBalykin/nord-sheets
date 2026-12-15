package com.nordsheets.stage4.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nordsheets.stage4.model.AppState
import com.nordsheets.stage4.model.DemoData
import com.nordsheets.stage4.model.NordJson
import com.nordsheets.stage4.model.SyncBackupEnvelope
import com.nordsheets.stage4.model.SyncConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File

private val Context.nordDataStore by preferencesDataStore(name = "nord_stage4_prefs")

class StateRepository(context: Context) {
    private val appContext = context.applicationContext
    private val stateFile = File(appContext.filesDir, "nord_stage4_sheets_v1.json")
    private val backupFile = File(appContext.filesDir, "nord_stage4_sheets_prev_backup_v1.json")

    private object Keys {
        val SYNC_CONFIG_JSON = stringPreferencesKey("nord_stage4_sync_cfg_v1")
        val CHART_FONT_SP = intPreferencesKey("nord_stage4_chart_font_v1")
        val SIM_TOAST_MUTE_UNTIL = longPreferencesKey("nord_stage4_sim_toast_mute_until_v1")
    }

    suspend fun loadState(): AppState = withContext(Dispatchers.IO) {
        if (!stateFile.exists()) {
            return@withContext DemoData.createDemoState()
        }
        return@withContext try {
            val raw = stateFile.readText(Charsets.UTF_8)
            val parsed = NordJson.decodeFromString<AppState>(raw)
            DemoData.normalizeStateObject(parsed, 1L) ?: DemoData.createDemoState()
        } catch (_: Exception) {
            DemoData.createDemoState()
        }
    }

    suspend fun saveState(state: AppState) = withContext(Dispatchers.IO) {
        val jsonText = NordJson.encodeToString(AppState.serializer(), state)
        val tmp = File(stateFile.parentFile, "${stateFile.name}.tmp")
        tmp.writeText(jsonText, Charsets.UTF_8)
        if (!tmp.renameTo(stateFile)) {
            stateFile.writeText(jsonText, Charsets.UTF_8)
            tmp.delete()
        }
    }

    fun hasSyncBackup(): Boolean = backupFile.exists()

    suspend fun backupBeforeSync(reason: String, state: AppState) = withContext(Dispatchers.IO) {
        runCatching {
            val envelope = SyncBackupEnvelope(
                backedUpAt = System.currentTimeMillis(),
                reason = reason,
                state = state
            )
            backupFile.writeText(
                NordJson.encodeToString(SyncBackupEnvelope.serializer(), envelope),
                Charsets.UTF_8
            )
        }
    }

    suspend fun loadSyncBackup(): AppState? = withContext(Dispatchers.IO) {
        if (!backupFile.exists()) return@withContext null
        return@withContext try {
            val raw = backupFile.readText(Charsets.UTF_8)
            val env = NordJson.decodeFromString<SyncBackupEnvelope>(raw)
            DemoData.normalizeStateObject(env.state, System.currentTimeMillis())
        } catch (_: Exception) {
            null
        }
    }

    suspend fun loadSyncConfig(): SyncConfig {
        val raw = appContext.nordDataStore.data.first()[Keys.SYNC_CONFIG_JSON] ?: return SyncConfig()
        return try {
            val cfg = NordJson.decodeFromString<SyncConfig>(raw)
            val provider = when (cfg.provider) {
                "custom" -> "custom"
                "jsonblob" -> "jsonblob"
                else -> "textdb"
            }
            cfg.copy(
                enabled = cfg.enabled && cfg.roomId.isNotBlank(),
                provider = provider,
                apiBaseUrl = cfg.apiBaseUrl.trimEnd('/')
            )
        } catch (_: Exception) {
            SyncConfig()
        }
    }

    suspend fun saveSyncConfig(config: SyncConfig) {
        val encoded = NordJson.encodeToString(SyncConfig.serializer(), config)
        appContext.nordDataStore.edit { prefs ->
            prefs[Keys.SYNC_CONFIG_JSON] = encoded
        }
    }

    suspend fun loadChartFontSp(): Int {
        val v = appContext.nordDataStore.data.first()[Keys.CHART_FONT_SP] ?: 17
        return v.coerceIn(13, 30)
    }

    suspend fun saveChartFontSp(sizeSp: Int) {
        appContext.nordDataStore.edit { prefs ->
            prefs[Keys.CHART_FONT_SP] = sizeSp.coerceIn(13, 30)
        }
    }

    suspend fun loadSimToastMuteUntil(): Long {
        return appContext.nordDataStore.data.first()[Keys.SIM_TOAST_MUTE_UNTIL] ?: 0L
    }

    suspend fun saveSimToastMuteUntil(untilMs: Long) {
        appContext.nordDataStore.edit { prefs ->
            prefs[Keys.SIM_TOAST_MUTE_UNTIL] = untilMs
        }
    }

    fun exportStateJson(state: AppState): String =
        NordJson.encodeToString(AppState.serializer(), state)

    fun parseImportedStateJson(rawJson: String): AppState? {
        return try {
            val parsed = NordJson.decodeFromString<AppState>(rawJson)
            DemoData.normalizeStateObject(parsed, System.currentTimeMillis())
        } catch (_: Exception) {
            null
        }
    }
}
