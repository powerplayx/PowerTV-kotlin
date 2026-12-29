package com.powerplayx.powertv.playback

import com.powerplayx.powertv.data.Channel
import java.net.URI

/**
 * One attempt to play a stream. [forceHls] asks ExoPlayer to parse the URL as
 * an HLS manifest even when the URL has no .m3u8 suffix. A non-HLS-looking URL
 * is tried once with MIME inference and once forced as HLS before moving on.
 */
data class PlaybackAttempt(
    val url: String,
    val forceHls: Boolean,
)

data class PlaybackPlan(
    val attempts: List<PlaybackAttempt>,
    val youtubeEmbeds: List<String>,
    val youtubeClips: List<String> = emptyList(),
) {
    val hasDirect: Boolean get() = attempts.isNotEmpty()
    val hasYouTube: Boolean get() = youtubeEmbeds.isNotEmpty() || youtubeClips.isNotEmpty()
    val hasAnySource: Boolean get() = hasDirect || hasYouTube
}

/**
 * Pure playback planning, kept free of Android media classes for JVM tests.
 */
object PlaybackResolver {
    private val httpUrl = Regex("^https?://[^\\s]+$", RegexOption.IGNORE_CASE)
    private val videoId = Regex("^[A-Za-z0-9_-]{11}$")

    fun plan(channel: Channel): PlaybackPlan {
        val urls = ArrayList<String>()
        val embeds = ArrayList<String>()
        val clips = ArrayList<String>()

        fun addEmbed(embedUrl: String?) {
            if (embedUrl != null && embedUrl !in embeds) embeds += embedUrl
        }

        fun addYouTube(candidate: String?): Boolean {
            val url = candidate?.trim().orEmpty()
            if (url.isEmpty()) return false
            val embed = youtubeEmbed(url)
            if (embed != null) {
                addEmbed(embed)
                return true
            }
            val clip = YouTubeClipResolver.link(url)
            if (clip != null) {
                if (clip !in clips) clips += clip
                return true
            }
            return false
        }

        fun addHttpCandidate(candidate: String?) {
            val url = candidate?.trim().orEmpty()
            if (url.isEmpty() || !httpUrl.matches(url)) return
            if (addYouTube(url)) return
            if (url !in urls) urls += url
        }
        // The editable URL is the source the user chose. If it is a YouTube
        // link, imported direct fallbacks must not turn playback back into
        // ExoPlayer mode: an edited seed row can still carry its old HLS list.
        val primaryIsYouTube = youtubeEmbed(channel.url) != null ||
            YouTubeClipResolver.link(channel.url) != null
        addHttpCandidate(channel.url)
        channel.streamUrls.forEach { candidate ->
            if (primaryIsYouTube) {
                addYouTube(candidate)
            } else {
                addHttpCandidate(candidate)
            }
        }
        channel.youtubeUrls.forEach { addYouTube(it) }

        val attempts = ArrayList<PlaybackAttempt>()
        for (url in urls) {
            if (looksLikeHls(url)) {
                attempts += PlaybackAttempt(url, forceHls = true)
            } else {
                attempts += PlaybackAttempt(url, forceHls = false)
                attempts += PlaybackAttempt(url, forceHls = true)
            }
            if (attempts.size >= MAX_ATTEMPTS) break
        }

        return PlaybackPlan(
            attempts = attempts.take(MAX_ATTEMPTS),
            youtubeEmbeds = embeds.take(MAX_YOUTUBE_EMBEDS),
            youtubeClips = clips.take(MAX_YOUTUBE_EMBEDS),
        )
    }

    fun looksLikeHls(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains(".m3u8") ||
            lower.contains(".m3u?") ||
            lower.contains(".m3u&") ||
            lower.contains("/hls/") ||
            lower.contains("/hls?") ||
            lower.contains("playlist") ||
            lower.contains("manifest") ||
            lower.contains("master.")
    }

    /**
     * Converts YouTube video, Shorts, live, embed, watch and playlist URLs
     * into a privacy-enhanced embed URL for the app's WebView fallback.
     * Clips are resolved separately (they need the original video ID and
     * clip timing from the clip page).
     */
    fun youtubeEmbed(raw: String?): String? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty() || !httpUrl.matches(value)) return null
        val uri = runCatching { URI(value) }.getOrNull() ?: return null
        val host = uri.host.orEmpty().lowercase()
            .removePrefix("www.")
            .removePrefix("m.")
            .removePrefix("music.")
        if (host != "youtube.com" && host != "youtu.be" && host != "youtube-nocookie.com") return null
        val segments = uri.path.orEmpty().split('/').filter { it.isNotBlank() }
        if (segments.firstOrNull() == "clip") return null
        val playlistId = queryValue(uri.rawQuery, "list")
            ?.takeIf { playlistIdPattern.matches(it) }
        val id = when {
            host == "youtu.be" -> segments.firstOrNull()
            segments.firstOrNull() == "watch" -> queryValue(uri.rawQuery, "v")
            segments.firstOrNull() in setOf("embed", "shorts", "live", "v") -> segments.getOrNull(1)
            else -> null
        }
        val isPlaylistPath = segments.firstOrNull() == "playlist" ||
            (playlistId != null && segments.firstOrNull() in setOf("watch", "embed"))
        if (id == "videoseries" && segments.firstOrNull() == "embed") {
            return playlistId?.let(::youtubePlaylistEmbed)
        }
        if (id == null || !videoId.matches(id)) {
            return if (isPlaylistPath) playlistId?.let(::youtubePlaylistEmbed) else null
        }
        return youtubeVideoEmbed(id, playlistId)
    }

    private fun youtubeVideoEmbed(videoId: String, playlistId: String?): String =
        "https://www.youtube-nocookie.com/embed/$videoId?${youtubePlayerQuery(playlistId)}"

    private fun youtubePlaylistEmbed(playlistId: String): String =
        "https://www.youtube-nocookie.com/embed/videoseries?${youtubePlayerQuery(playlistId)}"

    internal fun youtubeClipEmbed(videoId: String, startSeconds: Int, endSeconds: Int): String =
        "https://www.youtube-nocookie.com/embed/$videoId?" +
            youtubePlayerQuery(startSeconds = startSeconds, endSeconds = endSeconds)

    private fun youtubePlayerQuery(
        playlistId: String? = null,
        startSeconds: Int? = null,
        endSeconds: Int? = null,
    ): String = buildList {
        if (playlistId != null) add("list=$playlistId")
        add("autoplay=1")
        add("playsinline=1")
        add("rel=0")
        add("modestbranding=1")
        if (startSeconds != null) add("start=$startSeconds")
        if (endSeconds != null) add("end=$endSeconds")
    }.joinToString("&")

    private fun queryValue(query: String?, key: String): String? {
        if (query.isNullOrBlank()) return null
        return query.split('&')
            .firstOrNull { it.substringBefore('=') == key }
            ?.substringAfter('=', "")
            ?.takeIf { it.isNotEmpty() }
    }

    private const val MAX_ATTEMPTS = 10
    private const val MAX_YOUTUBE_EMBEDS = 6
    private val playlistIdPattern = Regex("^[A-Za-z0-9_-]{2,200}$")
}
