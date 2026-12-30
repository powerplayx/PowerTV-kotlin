package com.powerplayx.powertv.update

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

object UpdateDownloader {
    private val sha256Pattern = Regex("^[0-9a-f]{64}$")
    private val safeNamePattern = Regex("[^A-Za-z0-9._-]")

    suspend fun download(
        context: Context,
        release: UpdateRelease,
        onProgress: (downloaded: Long, total: Long?) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val expected = release.sha256?.lowercase()
            ?.takeIf { sha256Pattern.matches(it) }
            ?: throw IOException("The update checksum is unavailable.")
        val apkUrl = release.apkUrl
        if (!apkUrl.startsWith("https://")) {
            throw IOException("The update download is not secure.")
        }

        cleanup(context)
        val directory = File(context.filesDir, "updates").apply { mkdirs() }
        val safeName = release.apkName
            .replace(safeNamePattern, "_")
            .let { if (it.endsWith(".apk")) it else "PowerTV-update.apk" }
        val target = File(directory, safeName)
        val partial = File(directory, "$safeName.part")
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/octet-stream")
                setRequestProperty("User-Agent", "PowerTV-Android-Update")
            }
            val response = connection.responseCode
            if (response !in 200..299) {
                throw IOException("GitHub returned HTTP $response for the update.")
            }
            val total = connection.getHeaderField("Content-Length")
                ?.toLongOrNull()
                ?.takeIf { it > 0L }
                ?: release.apkSizeBytes
            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            var lastReported = -1L
            connection.inputStream.use { input ->
                FileOutputStream(partial).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        digest.update(buffer, 0, count)
                        downloaded += count
                        if (lastReported < 0 ||
                            downloaded - lastReported >= 256 * 1024 ||
                            downloaded == total
                        ) {
                            lastReported = downloaded
                            onProgress(downloaded, total)
                        }
                    }
                }
            }
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            if (actual != expected) {
                throw IOException("The downloaded update failed its checksum check.")
            }
            if (!partial.renameTo(target)) {
                partial.copyTo(target, overwrite = true)
                partial.delete()
            }
            onProgress(target.length(), target.length())
            target
        } catch (error: Throwable) {
            partial.delete()
            throw error
        } finally {
            connection?.disconnect()
        }
    }

    fun cleanup(context: Context) {
        File(context.filesDir, "updates")
            .listFiles()
            ?.forEach { it.deleteRecursively() }
    }
}
