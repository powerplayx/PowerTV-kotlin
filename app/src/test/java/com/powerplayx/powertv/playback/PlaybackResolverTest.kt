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
    fun primaryYouTubeUrlOverridesStaleHiddenDirectStreams() {
        // A seed row edited to a YouTube URL can still carry its imported
        // direct stream list. The editable URL must win for playback just as
        // it does for the guide's YouTube filter.
        val video = PlaybackResolver.plan(
            channel(
                url = "https://youtu.be/0o0HeD840_U?si=test",
                streamUrls = listOf("https://live.example/old-channel.m3u8"),
                youtubeUrls = listOf("https://www.youtube-nocookie.com/embed/2OYg4CHOKJQ"),
            ),
        )
        assertFalse(video.hasDirect)
        assertTrue(video.attempts.isEmpty())
        assertEquals(2, video.youtubeEmbeds.size)
        assertTrue(video.youtubeEmbeds.first().startsWith("https://www.youtube-nocookie.com/embed/0o0HeD840_U?"))

        val clip = PlaybackResolver.plan(
            channel(
                url = "https://www.youtube.com/clip/UgkxU2HSeGL_NvmDJ-nQJrlLwllwMDBdGZFs",
                streamUrls = listOf("https://live.example/old-channel.m3u8"),
            ),
        )
        assertFalse(clip.hasDirect)
        assertTrue(clip.hasYouTube)
        assertEquals(1, clip.youtubeClips.size)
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
    fun playlistUrlsBecomePlaylistEmbedsOrVideoListEmbeds() {
        val playlistId = "PL1234567890AbCdEf"
        val barePlaylist = PlaybackResolver.plan(
            channel(url = "https://www.youtube.com/playlist?list=$playlistId&si=share"),
        )
        assertFalse(barePlaylist.hasDirect)
        assertTrue(barePlaylist.hasYouTube)
        assertEquals(
            "https://www.youtube-nocookie.com/embed/videoseries?list=$playlistId" +
                "&autoplay=1&playsinline=1&rel=0&modestbranding=1",
            barePlaylist.youtubeEmbeds.single(),
        )

        // A watch link copied from a playlist keeps the current video and
        // passes the list to the embedded player so it can continue through it.
        val watchInPlaylist = PlaybackResolver.youtubeEmbed(
            "https://music.youtube.com/watch?v=dQw4w9WgXcQ&list=$playlistId",
        )
        assertEquals(
            "https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ?list=$playlistId" +
                "&autoplay=1&playsinline=1&rel=0&modestbranding=1",
            watchInPlaylist,
        )
        assertEquals(
            "https://www.youtube-nocookie.com/embed/videoseries?list=$playlistId" +
                "&autoplay=1&playsinline=1&rel=0&modestbranding=1",
            PlaybackResolver.youtubeEmbed(
                "https://www.youtube-nocookie.com/embed/videoseries?list=$playlistId",
            ),
        )
        assertEquals(
            "https://www.youtube-nocookie.com/embed/videoseries?list=$playlistId" +
                "&autoplay=1&playsinline=1&rel=0&modestbranding=1",
            PlaybackResolver.youtubeEmbed("https://www.youtube.com/watch?list=$playlistId"),
        )
        assertNull(PlaybackResolver.youtubeEmbed("https://www.youtube.com/playlist?list=has spaces"))
    }

    @Test
    fun youTubeClipUrlIsPlannedAndPageParsingBuildsTimedEmbed() {
        val clipId = "Ugkxv7BLucV2Yhqej6SGjNBs9nxjlujf2vaF"
        val clipUrl = "https://youtube.com/clip/$clipId?si=kNcE5aUDKO8bVkBL"
        val canonical = "https://www.youtube.com/clip/$clipId"
        assertEquals(canonical, YouTubeClipResolver.link(clipUrl))
        assertNull(PlaybackResolver.youtubeEmbed(clipUrl))

        val plan = PlaybackResolver.plan(channel(url = clipUrl))
        assertFalse(plan.hasDirect)
        assertTrue(plan.hasYouTube)
        assertTrue(plan.youtubeEmbeds.isEmpty())
        assertEquals(listOf(canonical), plan.youtubeClips)

        val html = "<html><script>VAR {\"externalVideoId\":\"oxk3gWznyI8\"," +
            "\"clipConfig\":{\"postId\":\"$clipId\",\"startTimeMs\":\"90500\",\"endTimeMs\":\"121250\"}};</script></html>"
        val clip = YouTubeClipResolver.parsePage(html, expectedClipId = clipId)
        assertNotNull(clip)
        assertEquals(YouTubeClip("oxk3gWznyI8", 90, 122), clip)
        assertEquals(
            "https://www.youtube-nocookie.com/embed/oxk3gWznyI8" +
                "?autoplay=1&playsinline=1&rel=0&modestbranding=1&start=90&end=122",
            YouTubeClipResolver.resolve(clipUrl) { requested ->
                assertTrue(requested.endsWith("?hl=en"))
                html
            },
        )
        assertNull(YouTubeClipResolver.parsePage(html, expectedClipId = "UgkxDifferentClipId000000000000000000000000"))
        assertNull(YouTubeClipResolver.resolve(clipUrl) { "<html>not a clip page</html>" })

        // Older/minimal clip pages expose the original video in the current
        // video endpoint rather than externalVideoId.
        val endpointHtml = "\"currentVideoEndpoint\":{\"watchEndpoint\":{\"videoId\":\"oxk3gWznyI8\"}}" +
            "\"clipConfig\":{\"postId\":\"$clipId\",\"startTimeMs\":\"0\",\"endTimeMs\":\"15000\"}"
        assertEquals(YouTubeClip("oxk3gWznyI8", 0, 15), YouTubeClipResolver.parsePage(endpointHtml))
    }

    @Test
    fun youTubeThumbnailsWorkForVideoFormsButNotPlaylistsOrClips() {
        val expected = "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg"
        val videoForms = listOf(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            "https://youtu.be/dQw4w9WgXcQ",
            "https://www.youtube.com/embed/dQw4w9WgXcQ",
            "https://www.youtube.com/shorts/dQw4w9WgXcQ",
            "https://www.youtube.com/live/dQw4w9WgXcQ",
            "https://music.youtube.com/watch?v=dQw4w9WgXcQ",
        )
        for (form in videoForms) {
            assertEquals(form, expected, YouTubeThumbnailResolver.immediate(channel(url = form)))
        }
        assertEquals(
            expected,
            YouTubeThumbnailResolver.immediate(
                channel(url = "", youtubeUrls = listOf("https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ")),
            ),
        )
        assertNull(
            YouTubeThumbnailResolver.immediate(
                channel(url = "https://www.youtube.com/playlist?list=PL1234567890AbCdEf"),
            ),
        )
        assertNull(
            YouTubeThumbnailResolver.immediate(
                channel(url = "https://www.youtube.com/clip/UgkxU2HSeGL_NvmDJ-nQJrlLwllwMDBdGZFs"),
            ),
        )
        assertNull(YouTubeThumbnailResolver.immediate(channel(url = "https://cdn.example/live.m3u8")))
        assertNull(YouTubeThumbnailResolver.videoIdFromEmbed("https://www.youtube-nocookie.com/embed/videoseries?list=PL1"))
        assertTrue(YouTubeThumbnailResolver.isThumbnailUrl(expected))
        assertFalse(YouTubeThumbnailResolver.isThumbnailUrl("https://powerplayx.com/PowerTV/channels/1.png"))
    }

    @Test
    fun youTubePlaylistThumbnailIsExtractedFromEscapedOEmbedJson() {
        val json = "{\"title\":\"Day Loading\",\"thumbnail_url\":" +
            "\"https:\\/\\/i.ytimg.com\\/vi\\/NiXD4xVJM5Y\\/hqdefault.jpg\",\"width\":480}"
        assertEquals(
            "https://i.ytimg.com/vi/NiXD4xVJM5Y/hqdefault.jpg",
            YouTubeThumbnailResolver.parseOEmbedThumbnail(json),
        )
        assertNull(
            YouTubeThumbnailResolver.parseOEmbedThumbnail(
                "{\"thumbnail_url\":\"https://evil.example/thumb.jpg\"}",
            ),
        )
    }

    @Test
    fun youTubeMixPlaylistThumbnailFallsBackToFirstPageVideoId() {
        val html = "<script>{\"videoId\":\"sY-On3f-WfA\",\"playlistId\":\"RDEMdIMzeyhksXSb2kk320xbtA\"}</script>"
        assertEquals("sY-On3f-WfA", YouTubeThumbnailResolver.firstVideoIdFromPlaylistPage(html))
        assertNull(YouTubeThumbnailResolver.firstVideoIdFromPlaylistPage("<html>no video</html>"))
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
