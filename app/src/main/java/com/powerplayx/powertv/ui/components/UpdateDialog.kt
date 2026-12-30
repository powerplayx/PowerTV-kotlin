package com.powerplayx.powertv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.powerplayx.powertv.ui.theme.PowerAccent
import com.powerplayx.powertv.ui.theme.PowerBorder
import com.powerplayx.powertv.ui.theme.PowerDanger
import com.powerplayx.powertv.ui.theme.PowerDim
import com.powerplayx.powertv.ui.theme.PowerMuted
import com.powerplayx.powertv.ui.theme.PowerSurface
import com.powerplayx.powertv.ui.theme.PowerText
import com.powerplayx.powertv.update.UpdateStage
import com.powerplayx.powertv.update.UpdateUiState
import com.powerplayx.powertv.update.formatUpdateBytes
import kotlinx.coroutines.delay

@Composable
fun UpdateDialog(
    update: UpdateUiState,
    currentVersion: String,
    installPermissionRequired: Boolean,
    onUpdate: () -> Unit,
    onRetry: () -> Unit,
    onInstall: () -> Unit,
    onLater: () -> Unit,
) {
    val release = update.release ?: return
    val actionFocus = remember { FocusRequester() }
    val installing = update.stage == UpdateStage.READY && update.installRequested

    LaunchedEffect(update.stage) {
        delay(140)
        runCatching { actionFocus.requestFocus() }
    }

    Dialog(
        onDismissRequest = onLater,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                shape = RoundedCornerShape(24.dp),
                color = PowerSurface,
                contentColor = PowerText,
                border = BorderStroke(1.dp, PowerBorder),
                shadowElevation = 24.dp,
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Text(
                        text = when (update.stage) {
                            UpdateStage.AVAILABLE -> "Update available"
                            UpdateStage.DOWNLOADING -> "Downloading update"
                            UpdateStage.READY -> "Update ready to install"
                            UpdateStage.FAILED -> "Update failed"
                            UpdateStage.IDLE -> "Update"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = PowerText,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = when (update.stage) {
                            UpdateStage.AVAILABLE -> {
                                val size = formatUpdateBytes(release.apkSizeBytes)
                                buildString {
                                    append("PowerTV ${release.versionName} is available from GitHub. ")
                                    append("You have $currentVersion.")
                                    if (size != null) append(" Download size: $size.")
                                }
                            }
                            UpdateStage.DOWNLOADING ->
                                "Downloading PowerTV ${release.versionName} from GitHub…"
                            UpdateStage.READY -> if (installPermissionRequired) {
                                "PowerTV ${release.versionName} is downloaded and verified. " +
                                    "Allow installs from PowerTV in Settings, then tap Install now. " +
                                    "Android will ask you to confirm before installing."
                            } else {
                                "PowerTV ${release.versionName} is downloaded and verified. " +
                                    "Tap Install now, then confirm Android's installation prompt."
                            }
                            UpdateStage.FAILED ->
                                "PowerTV ${release.versionName} could not be updated. " +
                                    (update.errorMessage ?: "Please try again.")
                            UpdateStage.IDLE -> ""
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = PowerMuted,
                    )

                    if (update.stage == UpdateStage.DOWNLOADING) {
                        val total = update.totalBytes?.takeIf { it > 0L }
                        val fraction = total?.let {
                            (update.downloadedBytes.toFloat() / it.toFloat()).coerceIn(0f, 1f)
                        }
                        Spacer(Modifier.height(18.dp))
                        if (fraction != null) {
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier.fillMaxWidth(),
                                color = PowerAccent,
                                trackColor = PowerBorder,
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = PowerAccent,
                                trackColor = PowerBorder,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        val downloaded = formatUpdateBytes(update.downloadedBytes) ?: "0 KB"
                        val totalLabel = formatUpdateBytes(total)
                        Text(
                            text = if (totalLabel != null) "$downloaded of $totalLabel" else downloaded,
                            color = PowerMuted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }

                    if (update.errorMessage != null &&
                        update.stage != UpdateStage.FAILED &&
                        update.stage != UpdateStage.DOWNLOADING
                    ) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = update.errorMessage,
                            color = PowerDanger,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }

                    val notes = release.notes?.let(::summarizeReleaseNotes).orEmpty()
                    if (update.stage == UpdateStage.AVAILABLE && notes.isNotBlank()) {
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = "WHAT'S NEW",
                            color = PowerDim,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = notes,
                            color = PowerText,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(Modifier.height(22.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        when (update.stage) {
                            UpdateStage.DOWNLOADING -> {
                                ActionButton(
                                    text = "Cancel",
                                    onClick = onLater,
                                    style = ActionButtonStyle.SECONDARY,
                                    compact = true,
                                    focusRequester = actionFocus,
                                )
                            }
                            UpdateStage.AVAILABLE,
                            UpdateStage.FAILED,
                            UpdateStage.READY,
                            -> {
                                ActionButton(
                                    text = "Later",
                                    onClick = onLater,
                                    style = ActionButtonStyle.SECONDARY,
                                    enabled = !installing,
                                    compact = true,
                                )
                                Spacer(Modifier.width(10.dp))
                                ActionButton(
                                    text = when (update.stage) {
                                        UpdateStage.READY -> "Install now"
                                        UpdateStage.FAILED -> "Try again"
                                        else -> "Update now"
                                    },
                                    onClick = when (update.stage) {
                                        UpdateStage.READY -> onInstall
                                        UpdateStage.FAILED -> onRetry
                                        else -> onUpdate
                                    },
                                    style = ActionButtonStyle.PRIMARY,
                                    enabled = !installing,
                                    compact = true,
                                    focusRequester = actionFocus,
                                )
                            }
                            UpdateStage.IDLE -> Unit
                        }
                    }
                }
            }
        }
    }
}

internal fun summarizeReleaseNotes(body: String, maxChars: Int = 760): String {
    val lines = body.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") && !it.startsWith("```") }
        .map { line ->
            val bullet = line.startsWith("- ") || line.startsWith("* ")
            val cleaned = line
                .replace(Regex("!?\\[([^]]*)]\\([^)]*\\)"), "$1")
                .replace("**", "")
                .replace("`", "")
                .trim()
                .trimStart('-', '*')
                .trim()
            if (bullet) "• $cleaned" else cleaned
        }
        .filter { it.isNotBlank() }
        .filterNot {
            it.startsWith("Reports:", ignoreCase = true) ||
                it.startsWith("See the ", ignoreCase = true)
        }
        .distinct()
    val summary = lines.joinToString("\n")
    return if (summary.length <= maxChars) summary else summary.take(maxChars).trimEnd() + "…"
}
