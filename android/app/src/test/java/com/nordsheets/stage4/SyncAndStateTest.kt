package com.nordsheets.stage4

import com.nordsheets.stage4.model.AppState
import com.nordsheets.stage4.model.CloudSyncPayload
import com.nordsheets.stage4.model.DemoData
import com.nordsheets.stage4.model.NordJson
import com.nordsheets.stage4.model.SyncConfig
import com.nordsheets.stage4.sync.CloudSyncEngine
import com.nordsheets.stage4.sync.SyncTokenCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncAndStateTest {

    @Test
    fun syncToken_roundTripAllProviders() {
        val textdb = SyncConfig(enabled = true, provider = "textdb", roomId = "ns4_123456")
        val token1 = SyncTokenCodec.encodeSyncToken(textdb)
        val decodedJson = String(java.util.Base64.getUrlDecoder().decode(token1), Charsets.UTF_8)
        assertFalse("Sync token should omit null fields", decodedJson.contains("null"))
        val decoded1 = SyncTokenCodec.decodeSyncToken("https://nbalykin.github.io/nord-sheets/#sync=$token1")
        assertNotNull(decoded1)
        assertEquals("textdb", decoded1!!.provider)
        assertEquals("ns4_123456", decoded1.roomId)

        val custom = SyncConfig(
            enabled = true,
            provider = "custom",
            apiBaseUrl = "http://192.168.1.5:8787",
            roomId = "roomAbc",
            writeKey = "secret99"
        )
        val token2 = SyncTokenCodec.encodeSyncToken(custom)
        val decoded2 = SyncTokenCodec.decodeSyncToken(token2)
        assertNotNull(decoded2)
        assertEquals("custom", decoded2!!.provider)
        assertEquals("http://192.168.1.5:8787", decoded2.apiBaseUrl)
        assertEquals("roomAbc", decoded2.roomId)
        assertEquals("secret99", decoded2.writeKey)

        assertNull(SyncTokenCodec.decodeSyncToken("not-a-valid-token"))
    }

    @Test
    fun textdbRequestBody_usesExactTextPlainWithoutCharset() {
        val body = CloudSyncEngine.createPlainTextBody("{\"ok\":true}")
        assertEquals("text/plain", body.contentType()?.toString())
        assertEquals(11L, body.contentLength())
    }

    @Test
    fun textdbPayload_gzipBase64RoundTripAndLegacyFallback() {
        val demo = DemoData.createDemoState()
        val bigSongs = (1..25).map { idx ->
            demo.setlists.first().songs.first().copy(
                id = "song_$idx",
                title = "Song Number $idx",
                chartText = "[Verse]\nAm F C G\nSample chord chart line $idx repeated for compression test.\n"
            )
        }
        val state = demo.copy(
            updatedAt = 1797340000000L,
            setlists = listOf(demo.setlists.first().copy(songs = bigSongs))
        )

        val compressedJson = CloudSyncEngine.serializeTextDbPayload(state)
        val rawJson = NordJson.encodeToString(
            CloudSyncPayload.serializer(),
            CloudSyncPayload(app = "nord-sheets", updatedAt = state.updatedAt, state = state)
        )
        assertTrue(compressedJson.contains("\"enc\":\"gzip-b64\""))
        assertTrue("Compressed payload should be much smaller than raw", compressedJson.length < rawJson.length / 2)

        val pulledCompressed = CloudSyncEngine.parsePullEnvelope(compressedJson)
        assertEquals(state.updatedAt, pulledCompressed.updatedAt)
        assertEquals(25, pulledCompressed.state.setlists.first().songs.size)
        assertEquals("Song Number 12", pulledCompressed.state.setlists.first().songs[11].title)

        val pulledLegacy = CloudSyncEngine.parsePullEnvelope(rawJson)
        assertEquals(state.updatedAt, pulledLegacy.updatedAt)
        assertEquals(25, pulledLegacy.state.setlists.first().songs.size)
    }

    @Test
    fun appState_jsonRoundTripPreservesSchemaV1() {
        val demo = DemoData.createDemoState()
        val json = NordJson.encodeToString(AppState.serializer(), demo)
        assertTrue(json.contains("\"schemaVersion\":1"))
        val decoded = NordJson.decodeFromString<AppState>(json)
        val normalized = DemoData.normalizeStateObject(decoded)
        assertNotNull(normalized)
        assertEquals(demo.setlists.size, normalized!!.setlists.size)
        assertEquals(demo.setlists.first().songs.size, normalized.setlists.first().songs.size)
        assertEquals("ns4", normalized.settings.bankMode)
    }

    @Test
    fun quickSounds_roundTripAndLegacyTimestampFallbackPreserveFields() {
        val demo = DemoData.createDemoState()
        val quick = demo.setlists.first().songs.first().copy(
            id = "quick_1",
            title = "Рояль",
            icon = "piano",
            attachments = emptyList()
        )
        val legacyState = demo.copy(
            updatedAt = 1797340000123L,
            quickSounds = listOf(quick),
            quickSoundsUpdatedAt = 0L
        )
        val json = NordJson.encodeToString(AppState.serializer(), legacyState)
        assertTrue(json.contains("\"quickSounds\""))
        assertTrue(json.contains("\"icon\":\"piano\""))

        val decoded = NordJson.decodeFromString<AppState>(json)
        val normalized = DemoData.normalizeStateObject(decoded)
        assertNotNull(normalized)
        assertEquals(1, normalized!!.quickSounds.size)
        assertEquals("quick_1", normalized.quickSounds.first().id)
        assertEquals("piano", normalized.quickSounds.first().icon)
        assertEquals(1797340000123L, normalized.quickSoundsUpdatedAt)

        val explicitTs = DemoData.normalizeStateObject(
            legacyState.copy(quickSoundsUpdatedAt = 1797340000999L)
        )
        assertEquals(1797340000999L, explicitTs!!.quickSoundsUpdatedAt)
    }
}
