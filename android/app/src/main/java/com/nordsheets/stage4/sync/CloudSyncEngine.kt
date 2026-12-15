package com.nordsheets.stage4.sync

import com.nordsheets.stage4.model.AppState
import com.nordsheets.stage4.model.CloudCompressedPayload
import com.nordsheets.stage4.model.CloudCreateResponse
import com.nordsheets.stage4.model.CloudPullEnvelope
import com.nordsheets.stage4.model.CloudSyncPayload
import com.nordsheets.stage4.model.NordJson
import com.nordsheets.stage4.model.SyncConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

enum class SyncUiState {
    OFF,
    SYNCED,
    SYNCING,
    ERROR
}

data class CloudCreateResult(
    val roomId: String,
    val writeKey: String,
    val updatedAt: Long
)

data class CloudPullResult(
    val updatedAt: Long,
    val state: AppState
)

object CloudSyncEngine {
    private const val TEXTDB_API_URL = "https://textdb.dev/api/data"
    private const val JSONBLOB_API_URL = "https://jsonblob.com/api/jsonBlob"
    private const val RETRY_DELAY_MS = 1200L

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    // IMPORTANT: textdb.dev fails/hangs on POST when "; charset=utf-8" is appended to Content-Type.
    private val TEXT_PLAIN_EXACT_MEDIA = "text/plain".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .writeTimeout(18, TimeUnit.SECONDS)
        .callTimeout(22, TimeUnit.SECONDS)
        .build()

    private val random = SecureRandom()

    internal fun createPlainTextBody(text: String): RequestBody =
        text.toByteArray(Charsets.UTF_8).toRequestBody(TEXT_PLAIN_EXACT_MEDIA)

    private fun createJsonBody(text: String): RequestBody =
        text.toByteArray(Charsets.UTF_8).toRequestBody(JSON_MEDIA)

    private suspend fun executeWithRetry(request: Request, retries: Int = 1): Response {
        var lastErr: Exception? = null
        for (attempt in 0..retries) {
            try {
                val resp = client.newCall(request).execute()
                val retryableStatus = resp.code in listOf(429, 502, 503, 504)
                if (retryableStatus && attempt < retries) {
                    resp.close()
                    delay(RETRY_DELAY_MS)
                    continue
                }
                return resp
            } catch (err: IOException) {
                lastErr = err
                if (attempt < retries) {
                    delay(RETRY_DELAY_MS)
                    continue
                }
                throw toReadableNetworkError(err)
            }
        }
        throw toReadableNetworkError(lastErr ?: IOException("Ошибка сети"))
    }

    private fun toReadableNetworkError(err: Exception): Exception {
        return when (err) {
            is SocketTimeoutException -> IOException("Таймаут сети", err)
            else -> {
                val msg = err.message.orEmpty()
                if (msg.contains("timeout", ignoreCase = true) || msg.contains("timed out", ignoreCase = true)) {
                    IOException("Таймаут сети", err)
                } else {
                    err
                }
            }
        }
    }

    private fun encodeUrlPart(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun generateSyncRoomId(): String {
        val bytes = ByteArray(12)
        random.nextBytes(bytes)
        return "ns4_" + bytes.joinToString("") { "%02x".format(it) }
    }

    private fun sanitizeStateForCloud(state: AppState): AppState = state.copy(
        settings = state.settings.copy(
            selectedPortId = "",
            selectedPortName = ""
        )
    )

    private fun buildCloudPayload(state: AppState): CloudSyncPayload = CloudSyncPayload(
        app = "nord-sheets",
        updatedAt = state.updatedAt,
        state = sanitizeStateForCloud(state)
    )

    internal fun encodeGzipBase64(plainText: String): String {
        val raw = plainText.toByteArray(Charsets.UTF_8)
        val baos = ByteArrayOutputStream()
        GZIPOutputStream(baos).use { gzip ->
            gzip.write(raw)
        }
        return Base64.getEncoder().encodeToString(baos.toByteArray())
    }

    internal fun decodeGzipBase64(encoded: String): String {
        val compressed = Base64.getDecoder().decode(encoded)
        GZIPInputStream(ByteArrayInputStream(compressed)).use { gzip ->
            return gzip.readBytes().toString(Charsets.UTF_8)
        }
    }

    internal fun serializeTextDbPayload(state: AppState): String {
        val sanitized = sanitizeStateForCloud(state)
        val stateJson = NordJson.encodeToString(AppState.serializer(), sanitized)
        val compressed = encodeGzipBase64(stateJson)
        val env = CloudCompressedPayload(
            app = "nord-sheets",
            updatedAt = state.updatedAt,
            enc = "gzip-b64",
            data = compressed
        )
        return NordJson.encodeToString(CloudCompressedPayload.serializer(), env)
    }

    internal fun parsePullEnvelope(body: String): CloudPullResult {
        val env = NordJson.decodeFromString<CloudPullEnvelope>(body)
        val remoteState = when {
            env.enc == "gzip-b64" && env.data.isNotBlank() -> {
                val decodedJson = decodeGzipBase64(env.data)
                NordJson.decodeFromString<AppState>(decodedJson)
            }
            env.state != null -> env.state
            else -> error("В облаке нет данных сет-листов")
        }
        val ts = when {
            env.updatedAt > 0L -> env.updatedAt
            remoteState.updatedAt > 0L -> remoteState.updatedAt
            else -> 0L
        }
        return CloudPullResult(updatedAt = ts, state = remoteState)
    }

    suspend fun createRoom(cfg: SyncConfig, state: AppState): Result<CloudCreateResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                when (cfg.provider) {
                    "custom" -> {
                        val payload = buildCloudPayload(state)
                        val payloadJson = NordJson.encodeToString(CloudSyncPayload.serializer(), payload)
                        val base = cfg.apiBaseUrl.trimEnd('/')
                        if (base.isBlank()) error("Укажите URL сервера синхронизации")
                        val req = Request.Builder()
                            .url("$base/api/sync")
                            .post(createJsonBody(payloadJson))
                            .build()
                        executeWithRetry(req).use { resp ->
                            if (!resp.isSuccessful) error("HTTP ${resp.code}")
                            val body = resp.body?.string().orEmpty()
                            val data = NordJson.decodeFromString<CloudCreateResponse>(body)
                            if (data.id.isBlank()) error("Сервер не вернул ID комнаты")
                            CloudCreateResult(
                                roomId = data.id,
                                writeKey = data.writeKey,
                                updatedAt = if (data.updatedAt > 0L) data.updatedAt else payload.updatedAt
                            )
                        }
                    }

                    "textdb" -> {
                        val roomId = generateSyncRoomId()
                        val payloadJson = serializeTextDbPayload(state)
                        val req = Request.Builder()
                            .url("$TEXTDB_API_URL/${encodeUrlPart(roomId)}")
                            .header("Connection", "close")
                            .post(createPlainTextBody(payloadJson))
                            .build()
                        executeWithRetry(req).use { resp ->
                            if (!resp.isSuccessful) error("Облако вернуло HTTP ${resp.code}")
                            resp.body?.string()
                            CloudCreateResult(roomId = roomId, writeKey = "", updatedAt = state.updatedAt)
                        }
                    }

                    else -> {
                        val payload = buildCloudPayload(state)
                        val payloadJson = NordJson.encodeToString(CloudSyncPayload.serializer(), payload)
                        val req = Request.Builder()
                            .url(JSONBLOB_API_URL)
                            .post(createJsonBody(payloadJson))
                            .build()
                        executeWithRetry(req).use { resp ->
                            if (!resp.isSuccessful) error("Облако вернуло HTTP ${resp.code}")
                            var roomId = resp.header("X-jsonblob-id").orEmpty()
                            if (roomId.isBlank()) {
                                val loc = resp.header("Location").orEmpty()
                                roomId = Regex("""([A-Za-z0-9_-]+)/?$""").find(loc)?.groupValues?.get(1).orEmpty()
                            }
                            if (roomId.isBlank()) error("Не удалось получить ID облачной комнаты")
                            CloudCreateResult(roomId = roomId, writeKey = "", updatedAt = payload.updatedAt)
                        }
                    }
                }
            }
        }

    suspend fun pullRoom(cfg: SyncConfig): Result<CloudPullResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = when (cfg.provider) {
                    "custom" -> "${cfg.apiBaseUrl.trimEnd('/')}/api/sync/${encodeUrlPart(cfg.roomId)}"
                    "textdb" -> "$TEXTDB_API_URL/${encodeUrlPart(cfg.roomId)}"
                    else -> "$JSONBLOB_API_URL/${encodeUrlPart(cfg.roomId)}"
                }
                val builder = Request.Builder().url(url).get()
                if (cfg.provider == "textdb") {
                    builder.header("Connection", "close")
                }
                executeWithRetry(builder.build()).use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val body = resp.body?.string().orEmpty()
                    if (body.isBlank()) error("В облаке нет данных сет-листов")
                    parsePullEnvelope(body)
                }
            }
        }

    suspend fun pushRoom(cfg: SyncConfig, state: AppState): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                when (cfg.provider) {
                    "custom" -> {
                        val payload = buildCloudPayload(state)
                        val payloadJson = NordJson.encodeToString(CloudSyncPayload.serializer(), payload)
                        val bodyKb = maxOf(1, (payloadJson.toByteArray(Charsets.UTF_8).size + 512) / 1024)
                        val url = "${cfg.apiBaseUrl.trimEnd('/')}/api/sync/${encodeUrlPart(cfg.roomId)}"
                        val builder = Request.Builder()
                            .url(url)
                            .put(createJsonBody(payloadJson))
                        if (cfg.writeKey.isNotBlank()) {
                            builder.header("X-Sync-Key", cfg.writeKey)
                        }
                        executeWithRetry(builder.build()).use { resp ->
                            if (resp.code == 413) error("Слишком большой размер ($bodyKb КБ, HTTP 413)")
                            if (!resp.isSuccessful) error("HTTP ${resp.code}")
                        }
                    }

                    "textdb" -> {
                        val payloadJson = serializeTextDbPayload(state)
                        val bodyKb = maxOf(1, (payloadJson.toByteArray(Charsets.UTF_8).size + 512) / 1024)
                        val url = "$TEXTDB_API_URL/${encodeUrlPart(cfg.roomId)}"
                        val req = Request.Builder()
                            .url(url)
                            .header("Connection", "close")
                            .post(createPlainTextBody(payloadJson))
                            .build()
                        executeWithRetry(req).use { resp ->
                            if (resp.code == 413) error("Слишком большой размер ($bodyKb КБ, HTTP 413)")
                            if (!resp.isSuccessful) error("HTTP ${resp.code}")
                            resp.body?.string()
                            Unit
                        }
                    }

                    else -> {
                        val payload = buildCloudPayload(state)
                        val payloadJson = NordJson.encodeToString(CloudSyncPayload.serializer(), payload)
                        val bodyKb = maxOf(1, (payloadJson.toByteArray(Charsets.UTF_8).size + 512) / 1024)
                        val url = "$JSONBLOB_API_URL/${encodeUrlPart(cfg.roomId)}"
                        val req = Request.Builder()
                            .url(url)
                            .put(createJsonBody(payloadJson))
                            .build()
                        executeWithRetry(req).use { resp ->
                            if (resp.code == 413) error("Слишком большой размер ($bodyKb КБ, HTTP 413)")
                            if (!resp.isSuccessful) error("HTTP ${resp.code}")
                        }
                    }
                }
            }
        }
}
