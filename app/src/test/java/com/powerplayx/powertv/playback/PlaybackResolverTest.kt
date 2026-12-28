package com.powerplayx.powertv.playback

import androidx.media3.common.PlaybackException
import com.powerplayx.powertv.data.Channel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackResolverTest {
    private fun channel(
        url: String = "",
        streamUrls: List<String> = emptyList(),
        youtubeUrls: List<String> = emptyList(),
    ) = Channel(
        id = "test",
        name = "Test TV",
        url = url,
        logo = "",
        logoRemote = "",
        cat = "general",
        catName = "General",
        country = "US",
        countryName = "United States",
        flag = "",
        lang = "",
        group = "",
        hd = false,
        source = "test",
        streamUrls = streamUrls,
        youtubeUrls = youtubeUrls,
    )

    @Test
    fun hlsUrlsUseASingleForcedHlsAttempt() {
        val plan = PlaybackResolver.plan(channel(url = "https://cdn.example/live/index.m3u8"))
        assertEquals(listOf(PlaybackAttempt("https://cdn.example/live/index.m3u8", forceHls = true)), plan.attempts)
        assertTrue(plan.hasDirect)
        assertFalse(plan.hasYouTube)
    }

    @Test
    fun genericUrlsTryInferenceThenHls() {
        val plan = PlaybackResolver.plan(channel(url = "https://cdn.example/live/123"))
        assertEquals(
            listOf(
                PlaybackAttempt("https://cdn.example/live/123", forceHls = false),
                PlaybackAttempt("https://cdn.example/live/123", forceHls = true),
            ),
            plan.attempts,
        )
    }

    @Test
    fun directUrlsAreDeduplicatedAndNonHttpSchemesAreSkipped() {
        val plan = PlaybackResolver.plan(
            channel(
                url = "rtmp://legacy.example/live/1",
                streamUrls = listOf(
                    "https://cdn.example/a.m3u8",
                    "https://cdn.example/a.m3u8",
                    "rtsp://legacy.example/2",
                    "http://cdn.example/b.m3u8",
                ),
            ),
        )
        assertEquals(
            listOf(
                PlaybackAttempt("https://cdn.example/a.m3u8", forceHls = true),
                PlaybackAttempt("http://cdn.example/b.m3u8", forceHls = true),
            ),
            plan.attempts,
        )
    }

    @Test
    fun attemptListIsCapped() {
        val urls = (1..20).map { "https://cdn.example/stream$it" }
        val plan = PlaybackResolver.plan(channel(streamUrls = urls))
        assertEquals(10, plan.attempts.size)
    }

    @Test
    fun youTubeFallbackIsUsedWhenNoDirectUrlExists() {
        val plan = PlaybackResolver.plan(
            channel(
                url = "",
                youtubeUrls = listOf("https://www.youtube-nocookie.com/embed/2OYg4CHOKJQ"),
            ),
        )
        assertFalse(plan.hasDirect)
        assertTrue(plan.hasYouTube)
        assertEquals(1, plan.youtubeEmbeds.size)
        assertTrue(plan.youtubeEmbeds.single().startsWith("https://www.youtube-nocookie.com/embed/2OYg4CHOKJQ?"))
    }

    @Test
    fun youTubeWatchUrlInTheEditableStreamFieldBecomesAnEmbedFallback() {
        val plan = PlaybackResolver.plan(
            channel(
                url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                streamUrls = listOf("https://youtu.be/dQw4w9WgXcQ"),
            ),
        )
        assertFalse(plan.hasDirect)
        assertTrue(plan.hasYouTube)
        assertEquals(1, plan.youtubeEmbeds.size)
        assertTrue(plan.youtubeEmbeds.single().startsWith("https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ?"))
    }

    @Test
    fun youTubeEmbedSupportsAllCommonUrlForms() {
        val expected = "https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ?"
        val forms = listOf(
            "https://www.youtube.com/embed/dQw4w9WgXcQ",
            "https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ?rel=0",
            "https://youtu.be/dQw4w9WgXcQ?t=5",
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=abc",
            "https://m.youtube.com/watch?list=abc&v=dQw4w9WgXcQ",
            "https://www.youtube.com/live/dQw4w9WgXcQ?feature=share",
            "https://www.youtube.com/shorts/dQw4w9WgXcQ",
        )
        for (form in forms) {
            val embed = PlaybackResolver.youtubeEmbed(form)
            assertNotNull(form, embed)
            assertTrue(form, embed!!.startsWith(expected))
        }
    }

    @Test
    fun nonYouTubeAndMalformedLinksAreRejected() {
        assertNull(PlaybackResolver.youtubeEmbed("https://example.com/embed/dQw4w9WgXcQ"))
        assertNull(PlaybackResolver.youtubeEmbed("https://youtu.be/too-short"))
        assertNull(PlaybackResolver.youtubeEmbed("javascript:alert(1)"))
        assertNull(PlaybackResolver.youtubeEmbed(""))
    }

    @Test
    fun retryPolicyRetriesTransientNetworkErrorsWithBoundedBackoff() {
        assertEquals(6, PlaybackRetryPolicy.reconnectDelaysMs.size)
        assertEquals(60_000L, PlaybackRetryPolicy.reconnectDelaysMs.sum())
        assertTrue(
            PlaybackRetryPolicy.reconnectDelaysMs.toList()
                .zipWithNext()
                .all { (a, b) -> b > a },
        )
        assertTrue(PlaybackRetryPolicy.isTransientError(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT))
        assertTrue(PlaybackRetryPolicy.isTransientError(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS))
        assertTrue(PlaybackRetryPolicy.isTransientError(PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE))
        assertTrue(PlaybackRetryPolicy.isTransientError(PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED))
        assertTrue(PlaybackRetryPolicy.isTransientError(PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW))
        assertFalse(PlaybackRetryPolicy.isTransientError(PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED))
        assertFalse(PlaybackRetryPolicy.isTransientError(null))
    }
}
