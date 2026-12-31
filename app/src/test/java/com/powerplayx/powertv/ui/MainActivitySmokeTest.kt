package com.powerplayx.powertv.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import com.powerplayx.powertv.BuildConfig
import com.powerplayx.powertv.MainActivity
import com.powerplayx.powertv.data.Channel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowApplication
import org.robolectric.shadows.ShadowToast
import java.io.File

/**
 * Launches the real MainActivity on Robolectric's Android 15 runtime. This
 * catches composition / resource / database-copy crashes without a device.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivitySmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun guideLoadsFromSeedAndOpensTheChannelEditor() {
        composeRule.waitUntil(timeoutMillis = 60_000) {
            composeRule.onAllNodesWithText("All channels").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("#1 HITS 70s").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("All channels").assertIsDisplayed()
        composeRule.onNodeWithText("All categories").assertExists()
        composeRule.onNodeWithText("All letters").assertExists()
        composeRule.onNodeWithText("Try PowerPOS — sign up by email").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("TV channels").assertExists()
        composeRule.onNodeWithContentDescription("Radio channels").assertExists()
        composeRule.onNodeWithContentDescription("Favorite channels").assertExists()
        composeRule.onNodeWithContentDescription("YouTube channels").assertExists()
        assertGuideFilterOrder()
        composeRule.onNodeWithText("Sort: A–Z").assertExists()
        composeRule.onNodeWithText("Add channel").assertExists()
        composeRule.onNodeWithText("Sync Channels").assertExists()
        composeRule.onNodeWithText("Sync Channels").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Sync Channels?").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Sync Channels?").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("v${BuildConfig.VERSION_NAME}").assertIsDisplayed()
        composeRule.onNodeWithText("100 channels per page", substring = true).assertExists()
        composeRule.activityRule.scenario.onActivity { activity ->
            val viewModel = ViewModelProvider(activity)[MainViewModel::class.java]
            assertEquals(100, viewModel.state.value.channels.size)
            assertEquals(0, viewModel.state.value.page)
            assertEquals(447, viewModel.state.value.pageCount)
            assertTrue(viewModel.state.value.hasNext)
        }

        // The YouTube icon filters to the catalogue's YouTube-primary rows.
        composeRule.onNodeWithContentDescription("YouTube channels").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            var ready = false
            composeRule.activityRule.scenario.onActivity { activity ->
                val state = ViewModelProvider(activity)[MainViewModel::class.java].state.value
                ready = state.filter.youtubeOnly &&
                    !state.loading &&
                    state.total == 4329 &&
                    state.channels.size == 100
            }
            ready
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("YouTube channels").assertIsDisplayed()
        composeRule.activityRule.scenario.onActivity { activity ->
            val state = ViewModelProvider(activity)[MainViewModel::class.java].state.value
            assertTrue(state.filter.youtubeOnly)
            assertEquals(4329, state.total)
            assertEquals(100, state.channels.size)
            assertTrue(state.channels.all { it.youtubeUrls.isNotEmpty() })
        }
        composeRule.onNodeWithContentDescription("YouTube channels").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            var off = false
            composeRule.activityRule.scenario.onActivity { activity ->
                val state = ViewModelProvider(activity)[MainViewModel::class.java].state.value
                off = !state.filter.youtubeOnly && state.total == 44614
            }
            off
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("All channels").assertIsDisplayed()

        saveScreenshot("01-guide")

        // True pagination: Next replaces the page with the next 100 channels.
        var firstPageFirstId = ""
        composeRule.activityRule.scenario.onActivity { activity ->
            firstPageFirstId =
                ViewModelProvider(activity)[MainViewModel::class.java].state.value.channels.first().id
        }
        composeRule.onNodeWithContentDescription("Next page").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            var page = -1
            composeRule.activityRule.scenario.onActivity { activity ->
                page = ViewModelProvider(activity)[MainViewModel::class.java].state.value.page
            }
            page == 1
        }
        composeRule.waitForIdle()
        composeRule.activityRule.scenario.onActivity { activity ->
            val state = ViewModelProvider(activity)[MainViewModel::class.java].state.value
            assertEquals(100, state.channels.size)
            assertTrue(state.channels.first().id != firstPageFirstId)
            assertTrue(state.hasPrevious)
        }
        composeRule.onNodeWithContentDescription("Previous page").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            var page = -1
            composeRule.activityRule.scenario.onActivity { activity ->
                page = ViewModelProvider(activity)[MainViewModel::class.java].state.value.page
            }
            page == 0
        }
        composeRule.waitForIdle()
        composeRule.activityRule.scenario.onActivity { activity ->
            val state = ViewModelProvider(activity)[MainViewModel::class.java].state.value
            assertEquals(100, state.channels.size)
            assertEquals(firstPageFirstId, state.channels.first().id)
        }

        composeRule.onNodeWithText("Add channel").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Channel details").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Channel name *").assertExists()
        composeRule.onNodeWithText("Stream URL *").assertExists()
        composeRule.onNodeWithText("Logo URL or server path").assertExists()
        composeRule.onNodeWithText("Save").assertExists()
        saveScreenshot("02-add-channel")

        composeRule.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("All channels").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("All channels").assertIsDisplayed()

        // The player screen must render and leave cleanly even when a channel
        // has no playable URL. (ExoPlayer itself is exercised on real devices.)
        composeRule.activityRule.scenario.onActivity { activity ->
            val viewModel = ViewModelProvider(activity)[MainViewModel::class.java]
            viewModel.openPlayer(
                Channel(
                    id = "ui-test-no-source",
                    name = "Test Channel",
                    url = "",
                    logo = "",
                    logoRemote = "",
                    cat = "general",
                    catName = "General",
                    country = "US",
                    countryName = "United States",
                    flag = "🇺🇸",
                    lang = "",
                    group = "",
                    hd = false,
                    source = "ui-test",
                ),
            )
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Playback unavailable").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Playback unavailable").assertIsDisplayed()
        composeRule.onNodeWithText("Test Channel").assertExists()
        saveScreenshot("03-player-error")
        composeRule.onNodeWithText("Back to guide").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("All channels").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("All channels").assertIsDisplayed()

        // A playing YouTube channel keeps a dedicated left-edge arrow that
        // returns to channel selection even when the auto-hiding controls hide.
        composeRule.activityRule.scenario.onActivity { activity ->
            val viewModel = ViewModelProvider(activity)[MainViewModel::class.java]
            viewModel.openPlayer(
                Channel(
                    id = "ui-test-youtube",
                    name = "YouTube Test",
                    url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                    logo = "",
                    logoRemote = "",
                    cat = "general",
                    catName = "General",
                    country = "US",
                    countryName = "United States",
                    flag = "🇺🇸",
                    lang = "",
                    group = "",
                    hd = false,
                    source = "ui-test",
                ),
            )
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithContentDescription("Select channel")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Select channel").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Mute audio").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Capture TV screen").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Record TV screen").assertIsDisplayed()
        assertEquals(
            1,
            composeRule.onAllNodesWithContentDescription("Add to favorites").fetchSemanticsNodes().size,
        )
        // The player uses the same toolbar in YouTube mode: Select channel is
        // the back path, and neither old back-arrow button exists.
        composeRule.onNodeWithContentDescription("Back to guide").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Back to channel selection").assertDoesNotExist()

        // The mute icon must also work while YouTube is playing.
        composeRule.onNodeWithContentDescription("Mute audio").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithContentDescription("Unmute audio")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Unmute audio").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithContentDescription("Mute audio")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Recording must ask for microphone permission before opening the
        // screen-capture prompt; denying it must not start a silent recording.
        ShadowToast.reset()
        ShadowApplication.getInstance().denyPermissions(Manifest.permission.RECORD_AUDIO)
        composeRule.onNodeWithContentDescription("Record TV screen").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            var requested = false
            composeRule.activityRule.scenario.onActivity { activity ->
                requested = shadowOf(activity).lastRequestedPermission
                    ?.requestedPermissions
                    ?.contains(Manifest.permission.RECORD_AUDIO) == true
            }
            requested
        }
        composeRule.activityRule.scenario.onActivity { activity ->
            val request = shadowOf(activity).lastRequestedPermission
            assertNotNull("Microphone permission request should exist", request)
            activity.onRequestPermissionsResult(
                request.requestCode,
                request.requestedPermissions,
                IntArray(request.requestedPermissions.size) { PackageManager.PERMISSION_DENIED },
            )
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            ShadowToast.getTextOfLatestToast()?.contains("Microphone permission is required") == true
        }

        // The toolbar and its Select channel action auto-hide together.
        // Advancing past the YouTube delay must hide them; activity restores them.
        composeRule.mainClock.advanceTimeBy(7_000)
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Select channel").assertDoesNotExist()
        composeRule.activityRule.scenario.onActivity { activity ->
            val webView = findWebView(activity.window.decorView)
            assertNotNull("YouTube WebView should be attached", webView)
            val now = android.os.SystemClock.uptimeMillis()
            val hover = MotionEvent.obtain(now, now, MotionEvent.ACTION_HOVER_MOVE, 640f, 360f, 0)
            hover.source = InputDevice.SOURCE_MOUSE
            webView!!.dispatchGenericMotionEvent(hover)
            hover.recycle()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithContentDescription("Select channel")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Select channel").assertIsDisplayed()

        // Hide again and dispatch the actual hover-move path a physical mouse
        // uses. Merely moving the pointer, without a click, must restore both.
        composeRule.mainClock.advanceTimeBy(7_000)
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Select channel").assertDoesNotExist()
        composeRule.activityRule.scenario.onActivity { activity ->
            val webView = findWebView(activity.window.decorView)
            assertNotNull("YouTube WebView should be attached", webView)
            val now = android.os.SystemClock.uptimeMillis()
            val hover = MotionEvent.obtain(now, now, MotionEvent.ACTION_HOVER_MOVE, 640f, 360f, 0)
            hover.source = InputDevice.SOURCE_MOUSE
            val dispatchHover = ViewGroup::class.java.getDeclaredMethod(
                "dispatchHoverEvent",
                MotionEvent::class.java,
            )
            dispatchHover.isAccessible = true
            dispatchHover.invoke(webView, hover)
            hover.recycle()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithContentDescription("Select channel")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Select channel").assertIsDisplayed()
        saveScreenshot("04-player-toolbar")

        // On a TV remote the YouTube iframe keeps D-pad focus. Hide the
        // toolbar, re-show it with MENU/INFO, leave it with D-pad Up, then
        // enter it directly with D-pad Down. RIGHT twice selects Mute, OK
        // toggles it twice, and LEFT twice returns to Select channel, where OK
        // leaves the player.
        composeRule.mainClock.advanceTimeBy(7_000)
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Select channel").assertDoesNotExist()
        composeRule.activityRule.scenario.onActivity { activity ->
            fun pressRemote(code: Int) {
                assertTrue(
                    "Remote key down $code should be handled by the YouTube player",
                    activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code)),
                )
                assertTrue(
                    "Remote key up $code should be handled by the YouTube player",
                    activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code)),
                )
            }
            pressRemote(KeyEvent.KEYCODE_INFO)
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithContentDescription("Select channel")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Select channel").assertIsDisplayed()
        // D-pad Up leaves the app toolbar and hands the key back to YouTube.
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP))
            activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_UP))
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithContentDescription("Select channel")
                .fetchSemanticsNodes().isEmpty()
        }
        // A second Up while YouTube owns focus must not wake the PowerTV
        // overlay; Up belongs to the embedded player in this state.
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP))
            activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_UP))
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Select channel").assertDoesNotExist()
        // D-pad Down alone enters the app toolbar on Select channel.
        composeRule.activityRule.scenario.onActivity { activity ->
            fun press(code: Int): Boolean {
                val down = activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
                val up = activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
                return down && up
            }
            assertTrue("D-pad Down should enter the app toolbar", press(KeyEvent.KEYCODE_DPAD_DOWN))
            assertTrue("D-pad Right should move to Favorite", press(KeyEvent.KEYCODE_DPAD_RIGHT))
            assertTrue("D-pad Right should move to Mute", press(KeyEvent.KEYCODE_DPAD_RIGHT))
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithContentDescription("Select channel")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Select channel").assertIsDisplayed()
        composeRule.activityRule.scenario.onActivity { activity ->
            assertTrue(activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER)))
            assertTrue(activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER)))
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithContentDescription("Unmute audio")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.activityRule.scenario.onActivity { activity ->
            assertTrue(activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER)))
            assertTrue(activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER)))
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithContentDescription("Mute audio")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.activityRule.scenario.onActivity { activity ->
            assertTrue(activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT)))
            assertTrue(activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_LEFT)))
            assertTrue(activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT)))
            assertTrue(activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_LEFT)))
            assertTrue(activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER)))
            activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER))
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("All channels").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("All channels").assertIsDisplayed()

        // Select channel now overlays the guide on the still-playing player.
        composeRule.activityRule.scenario.onActivity { activity ->
            assertNotNull(
                "YouTube WebView should remain attached behind the guide overlay",
                findWebView(activity.window.decorView),
            )
            val state = ViewModelProvider(activity)[MainViewModel::class.java].state.value
            assertEquals("ui-test-youtube", state.player?.channel?.id)
            assertTrue(state.channelGuideVisible)
            assertEquals(MainScreen.PLAYER, state.screen)
        }

        // BACK closes the guide overlay and resumes the same still-playing channel.
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("All channels").fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Exit PowerTV?").assertDoesNotExist()
        composeRule.activityRule.scenario.onActivity { activity ->
            assertNotNull(
                "YouTube WebView should stay attached after closing the guide",
                findWebView(activity.window.decorView),
            )
            val state = ViewModelProvider(activity)[MainViewModel::class.java].state.value
            assertEquals("ui-test-youtube", state.player?.channel?.id)
            assertTrue(!state.channelGuideVisible)
            assertEquals(MainScreen.PLAYER, state.screen)
        }

        // BACK from the player still closes playback and returns to the normal guide.
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("All channels").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("All channels").assertIsDisplayed()
        composeRule.activityRule.scenario.onActivity { activity ->
            val state = ViewModelProvider(activity)[MainViewModel::class.java].state.value
            assertTrue(state.player == null)
            assertTrue(!state.channelGuideVisible)
        }

        // BACK from the normal guide asks before closing the app; Cancel keeps it open.
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Exit PowerTV?").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Exit PowerTV?").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Exit PowerTV?").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText("All channels").assertIsDisplayed()
    }

    private fun saveScreenshot(name: String) {
        composeRule.waitForIdle()
        val directory = File("build/outputs/screenshots").apply { mkdirs() }
        composeRule.activityRule.scenario.onActivity { activity ->
            val view = activity.window.decorView
            if (view.width > 0 && view.height > 0) {
                val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                view.draw(canvas)
                val output = File(directory, "$name.png")
                output.outputStream().use { stream ->
                    assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream))
                }
            }
        }
    }

    private fun assertGuideFilterOrder() {
        val tv = composeRule.onNodeWithContentDescription("TV channels").fetchSemanticsNode().boundsInRoot
        val radio = composeRule.onNodeWithContentDescription("Radio channels").fetchSemanticsNode().boundsInRoot
        val youtube = composeRule.onNodeWithContentDescription("YouTube channels").fetchSemanticsNode().boundsInRoot
        val favorite = composeRule.onNodeWithContentDescription("Favorite channels").fetchSemanticsNode().boundsInRoot
        assertTrue("TV should precede Radio", tv.left < radio.left)
        assertTrue("Radio should precede YouTube", radio.left < youtube.left)
        assertTrue("YouTube should precede Favorite", youtube.left < favorite.left)
    }

    private fun findWebView(view: View): WebView? {
        if (view is WebView) return view
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                findWebView(view.getChildAt(index))?.let { return it }
            }
        }
        return null
    }
}
