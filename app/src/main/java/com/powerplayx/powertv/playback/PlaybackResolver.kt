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
) {
    val hasDirect: Boolean get() = attempts.isNotEmpty()
    val hasYouTube: Boolean get() = youtubeEmbeds.isNotEmpty()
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

        fun addEmbed(embedUrl: String?) {
            if (embedUrl != null && embedUrl !in embeds) embeds += embedUrl
        }

        fun addHttpCandidate(candidate: String?) {
            val url = candidate?.trim().orEmpty()
            if (url.isEmpty() || !httpUrl.matches(url)) return
            val embed = youtubeEmbed(url)
            if (embed != null) {
                addEmbed(embed)
            } else if (url !in urls) {
                urls += url
            }
        }
        addHttpCandidate(channel.url)
        channel.streamUrls.forEach(::addHttpCandidate)
        channel.youtubeUrls.forEach { addEmbed(youtubeEmbed(it)) }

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
     * Converts a YouTube embed/watch/live/short URL into a privacy-enhanced
     * embed URL that can be shown in the app's WebView fallback.
     */
    fun youtubeEmbed(raw: String?): String? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty() || !httpUrl.matches(value)) return null
        val uri = runCatching { URI(value) }.getOrNull() ?: return null
        val host = uri.host.orEmpty().lowercase()
            .removePrefix("www.")
            .removePrefix("m.")
        if (host != "youtube.com" && host != "youtu.be" && host != "youtube-nocookie.com") return null
        val segments = uri.path.orEmpty().split('/').filter { it.isNotBlank() }
        val id = when {
            host == "youtu.be" -> segments.firstOrNull()
            segments.firstOrNull() == "watch" -> queryValue(uri.rawQuery, "v")
            segments.firstOrNull() in setOf("embed", "shorts", "live", "v") -> segments.getOrNull(1)
            else -> null
        } ?: return null
        if (!videoId.matches(id)) return null
        return "https://www.youtube-nocookie.com/embed/$id?autoplay=1&playsinline=1&rel=0&modestbranding=1"
    }

    private fun queryValue(query: String?, key: String): String? {
        if (query.isNullOrBlank()) return null
        return query.split('&')
            .firstOrNull { it.substringBefore('=') == key }
            ?.substringAfter('=', "")
            ?.takeIf { it.isNotEmpty() }
    }

    private const val MAX_ATTEMPTS = 10
    private const val MAX_YOUTUBE_EMBEDS = 6
}
