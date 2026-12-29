package com.powerplayx.powertv.playback

import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class YouTubeClip(
    val videoId: String,
    val startSeconds: Int,
    val endSeconds: Int,
)

/**
 * YouTube Clip links point at a clip ID rather than a video ID. The public
 * clip page contains the original video and the clip's start/end times; turn
 * those into a normal private-embed URL with the same timed range.
 */
object YouTubeClipResolver {
    private val clipIdPattern = Regex("^[A-Za-z0-9_-]{6,160}$")
    private val videoIdPattern = Regex("^[A-Za-z0-9_-]{11}$")
    private val externalVideoId = Regex("\"externalVideoId\":\"([A-Za-z0-9_-]{11})\"")
    private val currentVideoEndpoint = Regex(
        "\"currentVideoEndpoint\":\\{.{0,1600}?\"videoId\":\"([A-Za-z0-9_-]{11})\"",
        RegexOption.DOT_MATCHES_ALL,
    )
    private val clipConfig = Regex("\"clipConfig\":\\{([^{}]{1,600})\\}")
    private val postId = Regex("\"postId\":\"([A-Za-z0-9_-]+)\"")
    private val startTimeMs = Regex("\"startTimeMs\":\"(\\d+)\"")
    private val endTimeMs = Regex("\"endTimeMs\":\"(\\d+)\"")

    /** Canonical clip page URL, or null when [raw] is not a YouTube Clip URL. */
    fun link(raw: String?): String? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return null
        val uri = runCatching { URI(value) }.getOrNull() ?: return null
        if (uri.scheme?.lowercase() !in setOf("http", "https")) return null
        val host = uri.host.orEmpty().lowercase()
            .removePrefix("www.")
            .removePrefix("m.")
            .removePrefix("music.")
        if (host != "youtube.com") return null
        val segments = uri.path.orEmpty().split('/').filter { it.isNotBlank() }
        if (segments.firstOrNull() != "clip") return null
        val id = segments.getOrNull(1) ?: return null
        if (!clipIdPattern.matches(id)) return null
        return "https://www.youtube.com/clip/$id"
    }

    /**
     * Reads the original video and clip timing from YouTube's clip page.
     * Kept free of networking so the parser can be covered by JVM tests.
     */
    fun parsePage(html: String, expectedClipId: String? = null): YouTubeClip? {
        val videoId = (externalVideoId.find(html)?.groupValues?.get(1)
            ?: currentVideoEndpoint.find(html)?.groupValues?.get(1))
            ?.takeIf { videoIdPattern.matches(it) }
            ?: return null
        val config = clipConfig.find(html)?.groupValues?.get(1) ?: return null
        if (expectedClipId != null) {
            val foundPostId = postId.find(config)?.groupValues?.get(1)
            if (foundPostId != null && foundPostId != expectedClipId) return null
        }
        val start = startTimeMs.find(config)?.groupValues?.get(1)?.toLongOrNull() ?: return null
        val end = endTimeMs.find(config)?.groupValues?.get(1)?.toLongOrNull() ?: return null
        if (start < 0 || end <= start) return null
        return YouTubeClip(
            videoId = videoId,
            startSeconds = (start / 1_000L).toInt(),
            endSeconds = ((end + 999L) / 1_000L).toInt(),
        )
    }

    fun embedUrl(clip: YouTubeClip): String =
        PlaybackResolver.youtubeClipEmbed(clip.videoId, clip.startSeconds, clip.endSeconds)

    /** Resolves a clip URL into a privacy-enhanced YouTube embed URL. */
    fun resolve(raw: String, fetcher: (String) -> String? = ::fetchHtml): String? {
        val link = link(raw) ?: return null
        val clipId = link.substringAfterLast('/')
        val html = fetcher("$link?hl=en") ?: return null
        val clip = parsePage(html, expectedClipId = clipId) ?: return null
        return embedUrl(clip)
    }

    private fun fetchHtml(url: String): String? {
        val connection = runCatching { URL(url).openConnection() as HttpURLConnection }
            .getOrNull() ?: return null
        return try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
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
