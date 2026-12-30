package com.powerplayx.powertv.ui

import com.powerplayx.powertv.ui.screens.shouldFocusChannelSelectInitially
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerFocusPolicyTest {
    @Test
    fun videoChannelsOpenWithSelectChannelFocused() {
        assertTrue(shouldFocusChannelSelectInitially(isAudioOnly = false, retryTick = 0))
    }

    @Test
    fun radioAndReconnectRetriesKeepSurfaceFocus() {
        assertFalse(shouldFocusChannelSelectInitially(isAudioOnly = true, retryTick = 0))
        assertFalse(shouldFocusChannelSelectInitially(isAudioOnly = false, retryTick = 1))
        assertFalse(shouldFocusChannelSelectInitially(isAudioOnly = true, retryTick = 2))
    }
}
