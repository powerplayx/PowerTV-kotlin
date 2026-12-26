package com.powerplayx.powertv.util

import com.powerplayx.powertv.data.ChannelDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelValidatorTest {
    private fun draft(
        name: String = "Power News",
        url: String = "https://example.com/live.m3u8",
        logo: String = "",
    ) = ChannelDraft(name = name, url = url, logo = logo)

    @Test
    fun newChannelRequiresNameAndPlayableHttpUrl() {
        val errors = ChannelValidator.validate(ChannelDraft(), isNew = true)
        assertTrue(errors.containsKey(ChannelField.NAME))
        assertTrue(errors.containsKey(ChannelField.STREAM_URL))
    }

    @Test
    fun validNewChannelPasses() {
        assertTrue(ChannelValidator.validate(draft(), isNew = true).isEmpty())
        assertTrue(
            ChannelValidator.validate(
                draft(url = "http://200.59.191.177:8000/play/index.m3u8"),
                isNew = true,
            ).isEmpty(),
        )
    }

    @Test
    fun existingLegacyRowCanBeRenamedWithoutBreakingItsUrl() {
        assertTrue(
            ChannelValidator.validate(
                draft(name = "Renamed", url = ""),
                isNew = false,
                originalUrl = "",
            ).isEmpty(),
        )
        assertTrue(
            ChannelValidator.validate(
                draft(name = "Renamed", url = "rtmp://legacy.example/live/stream"),
                isNew = false,
                originalUrl = "rtmp://legacy.example/live/stream",
            ).isEmpty(),
        )
    }

    @Test
    fun clearingOrChangingALegacyUrlToAnInvalidOneIsRejected() {
        val cleared = ChannelValidator.validate(
            draft(url = ""),
            isNew = false,
            originalUrl = "https://example.com/live.m3u8",
        )
        assertTrue(cleared.containsKey(ChannelField.STREAM_URL))

        val changedToRtmp = ChannelValidator.validate(
            draft(url = "rtmp://legacy.example/live/stream"),
            isNew = false,
            originalUrl = "https://example.com/live.m3u8",
        )
        assertTrue(changedToRtmp.containsKey(ChannelField.STREAM_URL))
    }

    @Test
    fun nameLengthIsCappedAtOneHundredTwentyCharacters() {
        assertFalse(ChannelValidator.validate(draft(name = "a".repeat(120)), isNew = true).isNotEmpty())
        assertTrue(
            ChannelValidator.validate(draft(name = "a".repeat(121)), isNew = true)
                .containsKey(ChannelField.NAME),
        )
    }

    @Test
    fun logoAllowsServerPathsAndHttpImagesOnly() {
        assertTrue(ChannelValidator.validate(draft(logo = "channels/123.png"), isNew = true).isEmpty())
        assertTrue(
            ChannelValidator.validate(
                draft(logo = "https://cdn.example/logo.png"),
                isNew = true,
            ).isEmpty(),
        )
        assertTrue(
            ChannelValidator.validate(
                draft(logo = "javascript:alert(1)"),
                isNew = true,
            ).containsKey(ChannelField.LOGO),
        )
        assertTrue(
            ChannelValidator.validate(
                draft(logo = "channels/has space.png"),
                isNew = true,
            ).containsKey(ChannelField.LOGO),
        )
        assertEquals(
            "Enter an https:// image URL or a server-relative path such as channels/123.png.",
            ChannelValidator.validate(draft(logo = "data:image/png;base64,abc"), isNew = true)
                .getValue(ChannelField.LOGO),
        )
    }
}
