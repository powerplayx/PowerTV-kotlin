package com.powerplayx.powertv.ui

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.powerplayx.powertv.data.Channel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MainViewModelGuideOverlayTest {
    @Test
    fun channelGuideKeepsTheCurrentPlayerUntilAnotherChannelOpens() {
        val viewModel = MainViewModel(ApplicationProvider.getApplicationContext<Application>())
        val first = testChannel("overlay-first")
        val second = testChannel("overlay-second")

        viewModel.openPlayer(first)
        assertEquals(first.id, viewModel.state.value.player?.channel?.id)

        viewModel.openChannelGuide()
        assertTrue(viewModel.state.value.channelGuideVisible)
        assertEquals(MainScreen.PLAYER, viewModel.state.value.screen)
        assertEquals(first.id, viewModel.state.value.player?.channel?.id)
        assertEquals(first.id, viewModel.state.value.guideFocusChannelId)

        viewModel.closeChannelGuide()
        assertFalse(viewModel.state.value.channelGuideVisible)
        assertNull(viewModel.state.value.guideFocusChannelId)
        assertEquals(first.id, viewModel.state.value.player?.channel?.id)

        viewModel.openChannelGuide()
        viewModel.openPlayer(second)
        assertFalse(viewModel.state.value.channelGuideVisible)
        assertEquals(second.id, viewModel.state.value.player?.channel?.id)
        assertEquals(MainScreen.PLAYER, viewModel.state.value.screen)
    }

    @Test
    fun closingThePlayerStopsPlaybackAndClearsTheGuideOverlay() {
        val viewModel = MainViewModel(ApplicationProvider.getApplicationContext<Application>())
        val channel = testChannel("overlay-stop")

        viewModel.openPlayer(channel)
        viewModel.openChannelGuide()
        viewModel.closePlayer()

        assertNull(viewModel.state.value.player)
        assertFalse(viewModel.state.value.channelGuideVisible)
        assertEquals(MainScreen.HOME, viewModel.state.value.screen)
        assertEquals(channel.id, viewModel.state.value.guideFocusChannelId)
    }

    private fun testChannel(id: String): Channel = Channel(
        id = id,
        name = "Test $id",
        url = "https://example.invalid/live.m3u8",
        logo = "",
        logoRemote = "",
        cat = "general",
        catName = "General",
        country = "TH",
        countryName = "Thailand",
        flag = "🇹🇭",
        lang = "",
        group = "",
        hd = false,
        source = "ui-test",
    )
}
