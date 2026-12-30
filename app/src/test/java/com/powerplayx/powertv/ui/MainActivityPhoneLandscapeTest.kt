package com.powerplayx.powertv.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.powerplayx.powertv.BuildConfig
import com.powerplayx.powertv.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Regression check for a typical 892x412dp phone landscape window: the guide
 * chrome must stay compact enough to show a channel card immediately, and the
 * old category chip strip must be a searchable dropdown.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w892dp-h412dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityPhoneLandscapeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun guideShowsChannelAndCategoryUsesDropdown() {
        composeRule.waitUntil(timeoutMillis = 60_000) {
            composeRule.onAllNodesWithText("All channels").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("#1 HITS 70s").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        saveScreenshot("phone-landscape-guide")

        composeRule.onNodeWithText("All channels").assertIsDisplayed()
        composeRule.onNodeWithText("Search").assertIsDisplayed()
        composeRule.onNodeWithText("Sync Channels").assertIsDisplayed()
        composeRule.onNodeWithText("v${BuildConfig.VERSION_NAME}").assertIsDisplayed()
        composeRule.onNodeWithText("All categories").assertIsDisplayed()
        composeRule.onNodeWithText("All letters").assertIsDisplayed()
        composeRule.onNodeWithText("Try PowerPOS — sign up by email").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("TV channels").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Radio channels").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("YouTube channels").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Favorite channels").assertIsDisplayed()
        val tv = composeRule.onNodeWithContentDescription("TV channels").fetchSemanticsNode().boundsInRoot
        val radio = composeRule.onNodeWithContentDescription("Radio channels").fetchSemanticsNode().boundsInRoot
        val youtube = composeRule.onNodeWithContentDescription("YouTube channels").fetchSemanticsNode().boundsInRoot
        val favorite = composeRule.onNodeWithContentDescription("Favorite channels").fetchSemanticsNode().boundsInRoot
        assertTrue("TV should precede Radio", tv.left < radio.left)
        assertTrue("Radio should precede YouTube", radio.left < youtube.left)
        assertTrue("YouTube should precede Favorite", youtube.left < favorite.left)
        composeRule.onNodeWithText("Sort: A–Z").assertIsDisplayed()
        composeRule.onNodeWithText("100 channels per page", substring = true).assertIsDisplayed()
        // The first channel is visible without scrolling on the phone landscape.
        composeRule.onNodeWithText("#1 HITS 70s").assertIsDisplayed()

        composeRule.onNodeWithText("All categories").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Filter by category").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Filter by category").assertIsDisplayed()
        composeRule.onNodeWithText("Search categories…").assertExists()
        // Favorites is a separate icon toggle, not a category-row option.
        assertTrue(composeRule.onAllNodesWithText("Favorites").fetchSemanticsNodes().isEmpty())
        saveScreenshot("phone-landscape-category-dropdown")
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
}
