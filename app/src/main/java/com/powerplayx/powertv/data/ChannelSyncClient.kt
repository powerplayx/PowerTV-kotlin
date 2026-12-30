package com.powerplayx.powertv.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

/** Downloads the server channel catalogue for the in-app Sync Channels action. */
object ChannelSyncClient {
    const val CHANNELS_URL = "https://powerplayx.com/PowerTV/powertv-channels.sqlite"
    private const val MAX_DOWNLOAD_BYTES = 64L * 1024 * 1024
    private const val PROGRESS_STEP_BYTES = 256L * 1024

    suspend fun download(
        context: Context,
        url: String = CHANNELS_URL,
        onProgress: (downloaded: Long, total: Long?) -> Unit = { _, _ -> },
    ): File = withContext(Dispatchers.IO) {
        if (!url.startsWith("https://")) {
            throw IOException("The channel database download is not secure.")
        }
        val directory = File(context.cacheDir, "channel-sync").apply { mkdirs() }
        directory.listFiles()?.forEach { it.deleteRecursively() }
        val target = File(directory, "powertv-channels.sqlite")
        val partial = File(directory, "powertv-channels.sqlite.part")
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 60_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/octet-stream")
                setRequestProperty("User-Agent", "PowerTV-Android-ChannelSync")
                setRequestProperty("Cache-Control", "no-cache")
            }
            val response = connection.responseCode
            if (response !in 200..299) {
                throw IOException("The channel server returned HTTP $response.")
            }
            val total = connection.getHeaderField("Content-Length")
                ?.toLongOrNull()
                ?.takeIf { it > 0L }
            if (total != null && total > MAX_DOWNLOAD_BYTES) {
                throw IOException("The channel database download is unexpectedly large.")
            }
            var downloaded = 0L
            var lastReported = -1L
            connection.inputStream.use { input ->
                FileOutputStream(partial).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        downloaded += count
                        if (downloaded > MAX_DOWNLOAD_BYTES) {
                            throw IOException("The channel database download is unexpectedly large.")
                        }
                        output.write(buffer, 0, count)
                        if (lastReported < 0 ||
                            downloaded - lastReported >= PROGRESS_STEP_BYTES ||
                            downloaded == total
                        ) {
                            lastReported = downloaded
                            onProgress(downloaded, total)
                        }
                    }
                }
            }
            onProgress(downloaded, total)
            if (downloaded <= 0L) throw IOException("The channel server returned an empty database.")
            if (!partial.renameTo(target)) {
                partial.copyTo(target, overwrite = true)
                partial.delete()
            }
            target
        } catch (error: Throwable) {
            partial.delete()
            throw error
        } finally {
            connection?.disconnect()
        }
    }

    fun cleanup(context: Context) {
        File(context.cacheDir, "channel-sync").deleteRecursively()
    }
}
