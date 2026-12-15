package com.nordsheets.stage4.sync

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val sha256: String,
    val size: Long
)

object UpdateManager {
    private const val LATEST_JSON_URL = "https://github.com/nBalykin/nord-sheets/releases/download/android-latest/latest.json"

    suspend fun checkForUpdate(currentVersionCode: Int): AppUpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL(LATEST_JSON_URL)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 15000
                requestMethod = "GET"
                setRequestProperty("Connection", "close")
            }
            try {
                if (connection.responseCode != 200) return@runCatching null
                val jsonText = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val obj = JSONObject(jsonText)
                val remoteCode = obj.optInt("versionCode", 0)
                val remoteName = obj.optString("versionName", "")
                val apkFilename = obj.optString("apk", "nord-sheets-stage4-release.apk")
                val sha256 = obj.optString("sha256", "")
                val size = obj.optLong("size", 0L)

                if (remoteCode > currentVersionCode) {
                    val apkUrl = "https://github.com/nBalykin/nord-sheets/releases/download/android-latest/$apkFilename"
                    AppUpdateInfo(remoteCode, remoteName, apkUrl, sha256, size)
                } else {
                    null
                }
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

    suspend fun downloadAndInstallUpdate(
        context: Context,
        updateInfo: AppUpdateInfo,
        onProgress: (Float) -> Unit,
        onError: (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val cacheDir = context.cacheDir
            val apkFile = File(cacheDir, "update-${updateInfo.versionCode}.apk")
            if (apkFile.exists()) apkFile.delete()

            val url = URL(updateInfo.apkUrl)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 20000
                readTimeout = 30000
                requestMethod = "GET"
                setRequestProperty("Connection", "close")
            }

            try {
                if (connection.responseCode != 200) {
                    throw IllegalStateException("HTTP error code ${connection.responseCode}")
                }
                val fileLength = connection.contentLength.let { if (it > 0) it.toLong() else updateInfo.size }
                val inputStream = connection.inputStream
                val outputStream = apkFile.outputStream()

                val data = ByteArray(8192)
                var total: Long = 0
                var count: Int
                while (inputStream.read(data).also { count = it } != -1) {
                    total += count.toLong()
                    outputStream.write(data, 0, count)
                    if (fileLength > 0) {
                        onProgress(total.toFloat() / fileLength.toFloat())
                    }
                }
                outputStream.flush()
                outputStream.close()
                inputStream.close()

                // Verify SHA256 if provided
                if (updateInfo.sha256.isNotBlank()) {
                    val calculatedSha = sha256Hex(apkFile)
                    if (!calculatedSha.equals(updateInfo.sha256, ignoreCase = true)) {
                        throw SecurityException("SHA-256 verification failed (expected ${updateInfo.sha256}, got $calculatedSha)")
                    }
                }

                // Trigger install intent on Main thread
                withContext(Dispatchers.Main) {
                    val apkUri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        apkFile
                    )
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(apkUri, "application/vnd.android.package-archive")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }
            } finally {
                connection.disconnect()
            }
        }.onFailure { err ->
            withContext(Dispatchers.Main) {
                onError(err.message ?: "Не удалось установить обновление")
            }
        }
    }

    private fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { fis ->
            val buffer =ByteArray(8192)
            var bytesRead: Int
            while (fis.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
