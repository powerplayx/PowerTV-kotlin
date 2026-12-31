package com.powerplayx.powertv.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.powerplayx.powertv.BuildConfig
import com.powerplayx.powertv.ui.components.ActionButton
import com.powerplayx.powertv.ui.components.ActionButtonStyle
import com.powerplayx.powertv.ui.components.MessagePill
import com.powerplayx.powertv.ui.components.PowerLogo
import com.powerplayx.powertv.ui.components.UpdateDialog
import com.powerplayx.powertv.ui.screens.ChannelEditorScreen
import com.powerplayx.powertv.ui.screens.HomeScreen
import com.powerplayx.powertv.ui.screens.PlayerRemoteToolbar
import com.powerplayx.powertv.ui.screens.PlayerScreen
import com.powerplayx.powertv.ui.theme.PowerAccent
import com.powerplayx.powertv.ui.theme.PowerBg
import com.powerplayx.powertv.ui.theme.PowerDanger
import com.powerplayx.powertv.ui.theme.PowerDim
import com.powerplayx.powertv.ui.theme.PowerMuted
import com.powerplayx.powertv.ui.theme.PowerText
import com.powerplayx.powertv.update.UpdateInstaller
import com.powerplayx.powertv.update.UpdateStage
import java.io.File

@Composable
fun PowerTvRoot(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val gridState = rememberLazyGridState()
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onLocationPermissionResult(granted)
    }
    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        if (UpdateInstaller.canInstall(context)) viewModel.requestInstall()
    }
    val installerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        // The dialog stays ready to retry if Android's installer was cancelled.
    }

    LaunchedEffect(state.initialized) {
        if (state.initialized && BuildConfig.AUTO_UPDATE_CHECK) {
            viewModel.checkForUpdates()
        }
    }

    LaunchedEffect(
        state.update.stage,
        state.update.installRequested,
        state.update.downloadedPath,
    ) {
        val update = state.update
        if (update.stage != UpdateStage.READY || !update.installRequested) return@LaunchedEffect
        val path = update.downloadedPath ?: return@LaunchedEffect
        viewModel.consumeInstallRequest()
        if (!UpdateInstaller.canInstall(context)) {
            val settingsIntent = UpdateInstaller.unknownSourcesSettings(context)
            if (settingsIntent == null) {
                viewModel.reportInstallError(
                    "Android's app-install settings are unavailable on this device.",
                )
            } else {
                runCatching { unknownSourcesLauncher.launch(settingsIntent) }
                    .onFailure {
                        viewModel.reportInstallError(
                            it.message ?: "Could not open Android's app-install settings.",
                        )
                    }
            }
        } else {
            val installIntent = runCatching {
                UpdateInstaller.installIntent(context, File(path))
            }.getOrNull()
            if (installIntent == null || installIntent.resolveActivity(context.packageManager) == null) {
                viewModel.reportInstallError(
                    "No package installer is available on this device.",
                )
            } else {
                runCatching { installerLauncher.launch(installIntent) }
                    .onFailure {
                        viewModel.reportInstallError(
                            it.message ?: "Could not open Android's package installer.",
                        )
                    }
            }
        }
    }

    val updateDialogVisible = state.update.visible
    DisposableEffect(updateDialogVisible) {
        PlayerRemoteToolbar.modalOverlayActive = updateDialogVisible
        onDispose {
            if (updateDialogVisible) PlayerRemoteToolbar.modalOverlayActive = false
        }
    }

    LaunchedEffect(state.locationPermissionRequestPending) {
        if (state.locationPermissionRequestPending) {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    LaunchedEffect(state.filterRevision, state.channels.isNotEmpty()) {
        // A filter/sort change should return to the top. Do not scroll on the
        // initial load when the grid is already at item 0: that unnecessary
        // re-layout can race the guide's initial focus request.
        // Returning from the player keeps the played channel as the target.
        if (state.guideFocusChannelId != null) return@LaunchedEffect
        if (state.filterRevision > 0 &&
            state.channels.isNotEmpty() &&
            (gridState.firstVisibleItemIndex != 0 || gridState.firstVisibleItemScrollOffset != 0)
        ) {
            runCatching { gridState.scrollToItem(0) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PowerBg),
    ) {
        when {
            !state.initialized -> {
                if (state.initError != null) {
                    StartupError(
                        message = state.initError.orEmpty(),
                        onRetry = viewModel::retryInitialize,
                    )
                } else {
                    StartupLoading()
                }
            }

            else -> {
                val playerUi = state.player
                if (playerUi != null) {
                    PlayerScreen(
                        playerUi = playerUi,
                        viewModel = viewModel,
                        inputActive = state.screen == MainScreen.PLAYER &&
                            !state.channelGuideVisible,
                    )
                }
                when (state.screen) {
                    MainScreen.HOME -> HomeScreen(
                        state = state,
                        gridState = gridState,
                        viewModel = viewModel,
                    )

                    MainScreen.PLAYER -> if (state.channelGuideVisible && playerUi != null) {
                        HomeScreen(
                            state = state,
                            gridState = gridState,
                            viewModel = viewModel,
                            overlay = true,
                            onDismissOverlay = viewModel::closeChannelGuide,
                        )
                    }

                    MainScreen.EDITOR -> if (state.editor != null) {
                        ChannelEditorScreen(state = state, viewModel = viewModel)
                    }
                }
            }
        }

        val message = state.message
        if (message != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 24.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                MessagePill(message = message, onDismiss = viewModel::dismissMessage)
            }
        }

        if (updateDialogVisible) {
            UpdateDialog(
                update = state.update,
                currentVersion = BuildConfig.VERSION_NAME,
                installPermissionRequired = state.update.stage == UpdateStage.READY &&
                    !UpdateInstaller.canInstall(context),
                onUpdate = viewModel::downloadUpdate,
                onRetry = viewModel::downloadUpdate,
                onInstall = viewModel::requestInstall,
                onLater = viewModel::dismissUpdate,
            )
        }
    }
}

@Composable
private fun StartupLoading() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PowerBg),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PowerLogo()
            Spacer(Modifier.height(34.dp))
            CircularProgressIndicator(
                color = PowerAccent,
                strokeWidth = 3.dp,
                modifier = Modifier.size(40.dp),
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Preparing your 44,614-channel guide…",
                color = PowerText,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "On first launch the bundled catalogue is copied to this device.",
                color = PowerMuted,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun StartupError(
    message: String,
    onRetry: () -> Unit,
) {
    val retryFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(160)
        runCatching { retryFocus.requestFocus() }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PowerBg)
            .padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = PowerDanger,
                modifier = Modifier.size(52.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "PowerTV could not open the catalogue",
                color = PowerText,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = message,
                color = PowerMuted,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Check that the device has enough free storage, then try again.",
                color = PowerDim,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            ActionButton(
                text = "Try again",
                icon = Icons.Rounded.Refresh,
                onClick = onRetry,
                style = ActionButtonStyle.PRIMARY,
                focusRequester = retryFocus,
            )
        }
    }
}
