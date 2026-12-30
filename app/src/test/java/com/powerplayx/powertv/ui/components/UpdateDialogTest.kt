package com.powerplayx.powertv.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.powerplayx.powertv.ui.theme.PowerTvTheme
import com.powerplayx.powertv.update.UpdateRelease
import com.powerplayx.powertv.update.UpdateStage
import com.powerplayx.powertv.update.UpdateUiState
import com.powerplayx.powertv.update.UpdateVersion
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w1280dp-h720dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UpdateDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val release = UpdateRelease(
        tagName = "v2.93",
        version = UpdateVersion(2, 93),
        versionName = "2.93",
        notes = "## PowerTV 2.93\n\n### Fixes\n- Faster updates\n- Better remote focus",
        apkName = "PowerTV-kotlin-2.93.apk",
        apkUrl = "https://example.com/PowerTV-kotlin-2.93.apk",
        apkSizeBytes = 18_800_000L,
        sha256 = "a".repeat(64),
        checksumUrl = null,
    )

    @Test
    fun availableDialogShowsReleaseNotesAndActions() {
        var updates = 0
        var later = 0
        composeRule.setContent {
            PowerTvTheme {
                UpdateDialog(
                    update = UpdateUiState(stage = UpdateStage.AVAILABLE, release = release),
                    currentVersion = "2.92",
                    installPermissionRequired = false,
                    onUpdate = { updates++ },
                    onRetry = {},
                    onInstall = {},
                    onLater = { later++ },
                )
            }
        }

        composeRule.onNodeWithText("Update available").assertIsDisplayed()
        composeRule.onNodeWithText(
            "PowerTV 2.93 is available from GitHub. You have 2.92. Download size: 18.8 MB.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Faster updates", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Better remote focus", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Update now").performClick()
        composeRule.onNodeWithText("Later").performClick()

        assertEquals(1, updates)
        assertEquals(1, later)
    }

    @Test
    fun downloadingDialogShowsProgressAndCancel() {
        var later = 0
        composeRule.setContent {
            PowerTvTheme {
                UpdateDialog(
                    update = UpdateUiState(
                        stage = UpdateStage.DOWNLOADING,
                        release = release,
                        downloadedBytes = 5_000_000L,
                        totalBytes = 20_000_000L,
                    ),
                    currentVersion = "2.92",
                    installPermissionRequired = false,
                    onUpdate = {},
                    onRetry = {},
                    onInstall = {},
                    onLater = { later++ },
                )
            }
        }

        composeRule.onNodeWithText("Downloading update").assertIsDisplayed()
        composeRule.onNodeWithText("5.0 MB of 20.0 MB").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()

        assertEquals(1, later)
    }

    @Test
    fun readyDialogShowsTheInstallPermissionPrompt() {
        var installs = 0
        composeRule.setContent {
            PowerTvTheme {
                UpdateDialog(
                    update = UpdateUiState(
                        stage = UpdateStage.READY,
                        release = release,
                        downloadedPath = "/tmp/PowerTV-kotlin-2.93.apk",
                    ),
                    currentVersion = "2.92",
                    installPermissionRequired = true,
                    onUpdate = {},
                    onRetry = {},
                    onInstall = { installs++ },
                    onLater = {},
                )
            }
        }

        composeRule.onNodeWithText("Update ready to install").assertIsDisplayed()
        composeRule.onNodeWithText("Allow installs from PowerTV", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Install now").performClick()

        assertEquals(1, installs)
    }
}
