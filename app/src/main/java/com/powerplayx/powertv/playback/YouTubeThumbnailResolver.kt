package com.powerplayx.powertv.playback

import com.powerplayx.powertv.data.Channel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/**
 * Derives a channel image from a YouTube stream URL. Single-video links can
 * be answered immediately; playlists need their oEmbed thumbnail and Clips
 * need the original video ID from the clip page, so those two are fetched on
 * an IO dispatcher and cached.
 */
object YouTubeThumbnailResolver {
    private val embedVideoId = Regex("/embed/([A-Za-z0-9_-]{11})(?:\\?|$)")
    private val listParam = Regex("[?&]list=([A-Za-z0-9_-]{2,200})")
    private val oEmbedThumbnail = Regex("\"thumbnail_url\"\\s*:\\s*\"([^\"]+)\"")
    private val pageVideoId = Regex("\"videoId\":\"([A-Za-z0-9_-]{11})\"")
    private val allowedThumbnail = Regex("^https://[A-Za-z0-9.-]+\\.(?:ytimg|youtube)\\.com/[^\\s]+$")
    private val cache = ConcurrentHashMap<String, String>()

    fun thumbnailUrl(videoId: String): String =
        "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

    fun isThumbnailUrl(url: String?): Boolean =
        url?.startsWith("https://i.ytimg.com/vi/") == true

    fun videoIdFromEmbed(embedUrl: String?): String? =
        embedUrl?.let { embedVideoId.find(it)?.groupValues?.get(1) }
            ?.takeIf { it != "videoseries" }

    /** Non-suspending thumbnail for plain video/Shorts/live/embed links. */
    fun immediate(channel: Channel): String? {
        for (embed in PlaybackResolver.plan(channel).youtubeEmbeds) {
            if (embed.contains("/embed/videoseries?")) continue
            videoIdFromEmbed(embed)?.let { return thumbnailUrl(it) }
        }
        return null
    }

    /** Resolves the thumbnail for the first YouTube source on the channel. */
    suspend fun resolve(channel: Channel): String? = withContext(Dispatchers.IO) {
        val plan = PlaybackResolver.plan(channel)
        for (embed in plan.youtubeEmbeds) {
            if (embed.contains("/embed/videoseries?")) {
                val playlistId = listParam.find(embed)?.groupValues?.get(1) ?: continue
                fetchPlaylistThumbnail(playlistId)?.let { return@withContext it }
            } else {
                videoIdFromEmbed(embed)?.let { return@withContext thumbnailUrl(it) }
            }
        }
        for (clipLink in plan.youtubeClips) {
            val embed = YouTubeClipResolver.resolve(clipLink) ?: continue
            videoIdFromEmbed(embed)?.let { return@withContext thumbnailUrl(it) }
        }
        null
    }

    internal fun parseOEmbedThumbnail(json: String): String? {
        val value = oEmbedThumbnail.find(json)?.groupValues?.get(1) ?: return null
        val url = value
            .replace("\\/", "/")
            .replace("\\u0026", "&", ignoreCase = true)
        return url.takeIf { allowedThumbnail.matches(it) }
    }

    internal fun firstVideoIdFromPlaylistPage(html: String): String? =
        pageVideoId.find(html)?.groupValues?.get(1)

    private fun fetchPlaylistThumbnail(playlistId: String): String? {
        val key = "playlist:$playlistId"
        cache[key]?.let { return it }
        val playlistPage = "https://www.youtube.com/playlist?list=$playlistId"
        val endpoint = "https://www.youtube.com/oembed?format=json&url=" +
            URLEncoder.encode(playlistPage, Charsets.UTF_8.name())
        val body = fetchText(endpoint)
        val thumbnail = body?.let(::parseOEmbedThumbnail) ?: run {
            // YouTube Mix / RD... playlists return 404 from oEmbed. Their
            // playlist page still starts with the first item, whose video ID
            // gives the same reliable hqdefault thumbnail.
            // RD Mix links need playnext=1 to expand the list in the page;
            // the bare playlist URL returns a shell without video entries.
            val page = fetchText("$playlistPage&playnext=1") ?: return null
            firstVideoIdFromPlaylistPage(page)?.let { return thumbnailUrl(it) }
            return null
        }
        cache[key] = thumbnail
        return thumbnail
    }

    private fun fetchText(url: String): String? {
        val connection = runCatching { URL(url).openConnection() as HttpURLConnection }
            .getOrNull() ?: return null
        return try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13)")
            connection.setRequestProperty("Accept-Language", "en-US,en;q=0.9")
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }
}
