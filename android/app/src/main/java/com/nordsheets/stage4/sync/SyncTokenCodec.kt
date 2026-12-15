package com.nordsheets.stage4.sync

import com.nordsheets.stage4.model.NordJson
import com.nordsheets.stage4.model.SyncConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.Base64

@Serializable
private data class SyncTokenPayload(
    val p: String = "t",
    val id: String = "",
    val k: String? = null,
    val u: String? = null
)

object SyncTokenCodec {
    private const val PWA_BASE_URL = "https://nbalykin.github.io/nord-sheets/"
    private val HASH_RE = Regex("""#sync=([A-Za-z0-9\-_]+)""")

    fun encodeSyncToken(cfg: SyncConfig): String {
        val providerCode = when (cfg.provider) {
            "custom" -> "c"
            "jsonblob" -> "j"
            else -> "t"
        }
        val json = buildJsonObject {
            put("p", providerCode)
            put("id", cfg.roomId)
            if (cfg.writeKey.isNotBlank()) put("k", cfg.writeKey)
            if (cfg.provider == "custom" && cfg.apiBaseUrl.isNotBlank()) put("u", cfg.apiBaseUrl)
        }.toString()
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.toByteArray(Charsets.UTF_8))
    }

    fun decodeSyncToken(tokenStr: String?): SyncConfig? {
        val clean = tokenStr?.trim().orEmpty()
        if (clean.isEmpty()) return null
        val token = HASH_RE.find(clean)?.groupValues?.get(1)
            ?: clean.replaceFirst(Regex("""^sync=""", RegexOption.IGNORE_CASE), "")

        return try {
            val bytes = Base64.getUrlDecoder().decode(token)
            val json = String(bytes, Charsets.UTF_8)
            val obj = NordJson.decodeFromString<SyncTokenPayload>(json)
            if (obj.id.isBlank()) return null
            val provider = when (obj.p) {
                "c" -> "custom"
                "t" -> "textdb"
                else -> "jsonblob"
            }
            val apiBaseUrl = if (provider == "custom") obj.u.orEmpty().trimEnd('/') else ""
            if (provider == "custom" && apiBaseUrl.isBlank()) return null
            SyncConfig(
                enabled = true,
                provider = provider,
                apiBaseUrl = apiBaseUrl,
                roomId = obj.id,
                writeKey = obj.k.orEmpty(),
                lastSyncedAt = 0L
            )
        } catch (_: Exception) {
            null
        }
    }

    fun buildShareSyncUrl(cfg: SyncConfig): String {
        if (!cfg.enabled || cfg.roomId.isBlank()) return ""
        val token = encodeSyncToken(cfg)
        return "${PWA_BASE_URL}#sync=$token"
    }
}
