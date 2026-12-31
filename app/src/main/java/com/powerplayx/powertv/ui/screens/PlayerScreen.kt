package com.powerplayx.powertv.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.media.AudioManager
import android.media.projection.MediaProjectionManager
import android.media.projection.MediaProjectionConfig
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent as AndroidKeyEvent
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.powerplayx.powertv.R
import com.powerplayx.powertv.data.Channel
import com.powerplayx.powertv.playback.PlaybackAttempt
import com.powerplayx.powertv.playback.PlaybackPlan
import com.powerplayx.powertv.playback.PlaybackResolver
import com.powerplayx.powertv.playback.PlaybackRetryPolicy
import com.powerplayx.powertv.playback.YouTubeClipResolver
import com.powerplayx.powertv.playback.YouTubeThumbnailResolver
import com.powerplayx.powertv.recording.ScreenRecordingController
import com.powerplayx.powertv.ui.MainViewModel
import com.powerplayx.powertv.ui.PlayerUi
import com.powerplayx.powertv.ui.components.ActionButton
import com.powerplayx.powertv.ui.components.ActionButtonStyle
import com.powerplayx.powertv.ui.components.AudioOnlyVisualizer
import com.powerplayx.powertv.ui.components.AudioVisualizerMode
import com.powerplayx.powertv.ui.components.LabelBadge
import com.powerplayx.powertv.ui.components.TvIconButton
import com.powerplayx.powertv.ui.components.rememberAudioVisualizerSignal
import com.powerplayx.powertv.ui.components.rememberChannelImageUrl
import com.powerplayx.powertv.ui.components.resolveInitialAudioVisualizerMode
import com.powerplayx.powertv.ui.theme.PowerAccent
import com.powerplayx.powertv.ui.theme.PowerBorder
import com.powerplayx.powertv.ui.theme.PowerDanger
import com.powerplayx.powertv.ui.theme.PowerDim
import com.powerplayx.powertv.ui.theme.PowerGold
import com.powerplayx.powertv.ui.theme.PowerMuted
import com.powerplayx.powertv.ui.theme.PowerOnAccent
import com.powerplayx.powertv.ui.theme.PowerSurface
import com.powerplayx.powertv.ui.theme.PowerText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

private enum class PlayerMode {
    DIRECT,
    YOUTUBE,
    NONE,
}

private const val STREAM_ENDED_CODE = PlaybackRetryPolicy.STREAM_ENDED_CODE
private const val PLAYER_PREFS = "power_tv_player"
private const val KEY_PLAYER_MUTED = "muted"
private const val KEY_VISUALIZER_MODE = "visualizer_mode"
private const val PLAYBACK_LOG_TAG = "PowerTVPlayback"

@Composable
fun PlayerScreen(
    playerUi: PlayerUi,
    viewModel: MainViewModel,
    inputActive: Boolean = true,
) {
    key(playerUi.channel.id) {
        PlayerContent(
            playerUi = playerUi,
            viewModel = viewModel,
            inputActive = inputActive,
        )
    }
}

@androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])
@Composable
private fun PlayerContent(
    playerUi: PlayerUi,
    viewModel: MainViewModel,
    inputActive: Boolean,
) {
    val channel = playerUi.channel
    val context = LocalContext.current
    val compact = LocalConfiguration.current.screenWidthDp < 640
    val playerPrefs = remember(context) {
        context.getSharedPreferences(PLAYER_PREFS, Context.MODE_PRIVATE)
    }
    val plan: PlaybackPlan = remember(channel.id, channel.url, channel.streamUrls, channel.youtubeUrls) {
        PlaybackResolver.plan(channel)
    }
    val initialMode = when {
        plan.hasDirect -> PlayerMode.DIRECT
        plan.hasYouTube -> PlayerMode.YOUTUBE
        else -> PlayerMode.NONE
    }
    var mode by remember { mutableStateOf(initialMode) }
    var errorMessage by remember {
        mutableStateOf(
            if (!plan.hasAnySource) {
                "This channel has no playable stream URL. Choose another channel, or add a stream URL to this channel from the guide."
            } else {
                null
            },
        )
    }
    var attemptIndex by remember { mutableIntStateOf(0) }
    var retryTick by remember { mutableIntStateOf(0) }
    var silentRetryRound by remember { mutableIntStateOf(0) }
    var ytReload by remember { mutableIntStateOf(0) }
    var youtubeEmbedUrl by remember { mutableStateOf(plan.youtubeEmbeds.firstOrNull()) }
    var youtubeResolveBusy by remember {
        mutableStateOf(
            initialMode == PlayerMode.YOUTUBE &&
                plan.youtubeEmbeds.isEmpty() &&
                plan.youtubeClips.isNotEmpty(),
        )
    }
    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember {
        mutableStateOf(playerPrefs.getBoolean(KEY_PLAYER_MUTED, false))
    }
    val mutedState = rememberUpdatedState(isMuted)
    var isBuffering by remember { mutableStateOf(initialMode == PlayerMode.DIRECT) }
    var errorEvent by remember { mutableIntStateOf(0) }
    var lastErrorCode by remember { mutableStateOf<Int?>(null) }
    var controlsVisible by remember { mutableStateOf(true) }
    var controlsActivityTick by remember { mutableIntStateOf(0) }
    var lastControlsWakeAt by remember { mutableLongStateOf(0L) }
    val directTapStartedWithControls = remember { booleanArrayOf(false) }
    var focusedControl by remember { mutableStateOf<String?>(null) }
    var remoteToolbarIndex by remember { mutableStateOf<Int?>(null) }
    var rootFocused by remember { mutableStateOf(false) }
    fun wakeControls() {
        val now = SystemClock.elapsedRealtime()
        if (!controlsVisible || now - lastControlsWakeAt >= 250L) {
            lastControlsWakeAt = now
            controlsVisible = true
            controlsActivityTick += 1
        }
    }
    var visualizerMode by remember {
        mutableStateOf(
            resolveInitialAudioVisualizerMode(playerPrefs.getString(KEY_VISUALIZER_MODE, null)),
        )
    }
    var pendingVisualizerMode by remember { mutableStateOf<AudioVisualizerMode?>(null) }
    var hasAudioCapturePermission by remember { mutableStateOf(hasRecordAudioPermission(context)) }
    var suppressVisualizerTapUntil by remember { mutableLongStateOf(0L) }
    var lastVisualizerTapAt by remember { mutableLongStateOf(0L) }
    var capturedPreview by remember { mutableStateOf<Bitmap?>(null) }
    var captureInProgress by remember { mutableStateOf(false) }
    var playerSurfaceView by remember { mutableStateOf<SurfaceView?>(null) }
    val youTubeWebView = remember { arrayOfNulls<WebView>(1) }
    val captureScope = rememberCoroutineScope()
    val recordingState by ScreenRecordingController.state.collectAsState()

    val rootFocus = remember { FocusRequester() }
    val channelSelectFocus = remember { FocusRequester() }
    val retryFocus = remember { FocusRequester() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasAudioCapturePermission = granted
        if (granted) {
            suppressVisualizerTapUntil = SystemClock.elapsedRealtime() + 700L
            pendingVisualizerMode?.let { selectedMode ->
                visualizerMode = selectedMode
                playerPrefs.edit()
                    .putString(KEY_VISUALIZER_MODE, selectedMode.name)
                    .apply()
            }
        }
        pendingVisualizerMode = null
    }
    fun changeVisualizerMode(direction: Int) {
        val nextMode = if (direction >= 0) visualizerMode.next() else visualizerMode.previous()
        if (nextMode != AudioVisualizerMode.NONE && !hasAudioCapturePermission) {
            pendingVisualizerMode = nextMode
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            pendingVisualizerMode = null
            visualizerMode = nextMode
            playerPrefs.edit()
                .putString(KEY_VISUALIZER_MODE, nextMode.name)
                .apply()
        }
        wakeControls()
    }
    val projectionManager = remember(context) {
        context.getSystemService(MediaProjectionManager::class.java)
    }
    val screenRecordLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            ScreenRecordingController.start(context, result.resultCode, data, channel.name)
        } else {
            Toast.makeText(
                context,
                "Screen recording permission was not granted.",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    fun launchScreenRecordingPrompt() {
        val manager = projectionManager
        if (manager == null) {
            Toast.makeText(context, "Screen recording is unavailable on this device.", Toast.LENGTH_SHORT).show()
            return
        }
        val captureIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // Android 14+ defaults the picker to a single app, which cannot
            // select PowerTV itself. The recorder needs the full display.
            manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
        } else {
            manager.createScreenCaptureIntent()
        }
        runCatching {
            screenRecordLauncher.launch(captureIntent)
        }.onFailure {
            Toast.makeText(context, "Could not open the screen-recording prompt.", Toast.LENGTH_SHORT).show()
        }
    }
    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasAudioCapturePermission = granted
        if (granted) {
            suppressVisualizerTapUntil = SystemClock.elapsedRealtime() + 700L
            wakeControls()
            // Audio playback capture needs RECORD_AUDIO. Only open the
            // screen-sharing prompt once PowerTV can also record the sound.
            launchScreenRecordingPrompt()
        } else {
            wakeControls()
            Toast.makeText(
                context,
                "Microphone permission is required to record sound. PowerTV did not start a silent recording.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            if (ScreenRecordingController.state.value.isRecording) {
                ScreenRecordingController.stop(context)
            }
        }
    }

    val audioSessionId = remember(channel.id, mode, retryTick, channel.isAudioOnly) {
        if (mode == PlayerMode.DIRECT && channel.isAudioOnly) {
            runCatching {
                context.getSystemService(AudioManager::class.java)?.generateAudioSessionId() ?: 0
            }.getOrDefault(0)
        } else {
            0
        }
    }
    val exoPlayer: ExoPlayer? = remember(channel.id, mode, retryTick, audioSessionId) {
        if (mode == PlayerMode.DIRECT) createExoPlayer(context, audioSessionId) else null
    }
    val visualizerSignal = rememberAudioVisualizerSignal(
        enabled = channel.isAudioOnly &&
            mode == PlayerMode.DIRECT &&
            hasAudioCapturePermission &&
            visualizerMode != AudioVisualizerMode.NONE,
        audioSessionId = audioSessionId,
    )

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_ENDED) {
                    lastErrorCode = STREAM_ENDED_CODE
                    errorEvent += 1
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.w(PLAYBACK_LOG_TAG, "player error code=${error.errorCode}")
                isBuffering = false
                isPlaying = false
                lastErrorCode = error.errorCode
                errorEvent += 1
            }
        }
        exoPlayer?.addListener(listener)
        onDispose {
            exoPlayer?.removeListener(listener)
            exoPlayer?.release()
        }
    }

    LaunchedEffect(exoPlayer, attemptIndex, retryTick, mode) {
        if (exoPlayer == null || mode != PlayerMode.DIRECT) return@LaunchedEffect
        val attempt = plan.attempts.getOrNull(attemptIndex) ?: return@LaunchedEffect
        isBuffering = true
        isPlaying = false
        exoPlayer.setMediaItem(attempt.toMediaItem())
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    LaunchedEffect(exoPlayer, isMuted) {
        exoPlayer?.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(errorEvent) {
        if (errorEvent == 0) return@LaunchedEffect
        if (mode == PlayerMode.DIRECT) {
            if (attemptIndex < plan.attempts.lastIndex) {
                attemptIndex += 1
            } else if (plan.hasYouTube) {
                mode = PlayerMode.YOUTUBE
                isBuffering = false
                isPlaying = false
            } else {
                val liveEnded = lastErrorCode == STREAM_ENDED_CODE &&
                    exoPlayer?.isCurrentMediaItemLive == true
                val transient = liveEnded ||
                    (lastErrorCode != STREAM_ENDED_CODE &&
                        PlaybackRetryPolicy.isTransientError(lastErrorCode))
                if (transient && silentRetryRound < PlaybackRetryPolicy.reconnectDelaysMs.size) {
                    // Stay on the player screen: reconnect silently with
                    // increasing delays before treating the failure as real.
                    val waitMs = PlaybackRetryPolicy.reconnectDelaysMs[silentRetryRound]
                    silentRetryRound += 1
                    Log.i(
                        PLAYBACK_LOG_TAG,
                        "silent reconnect round=$silentRetryRound waitMs=$waitMs attempt=${plan.attempts.getOrNull(attemptIndex)?.url}",
                    )
                    isBuffering = true
                    isPlaying = false
                    delay(waitMs)
                    attemptIndex = 0
                    retryTick += 1
                } else {
                    Log.w(PLAYBACK_LOG_TAG, "showing error panel code=$lastErrorCode")
                    errorMessage = playbackErrorMessage(lastErrorCode)
                }
            }
        }
    }

    // A stream that has been playing normally for a few seconds gets a fresh
    // silent-reconnect budget for a later outage.
    LaunchedEffect(isPlaying, exoPlayer) {
        if (isPlaying) {
            delay(3_000)
            if (isPlaying) silentRetryRound = 0
        }
    }

    LaunchedEffect(mode, ytReload, plan.youtubeEmbeds, plan.youtubeClips) {
        if (mode != PlayerMode.YOUTUBE) return@LaunchedEffect
        val immediate = plan.youtubeEmbeds.firstOrNull()
        if (immediate != null) {
            youtubeEmbedUrl = immediate
            youtubeResolveBusy = false
            return@LaunchedEffect
        }
        val clipLink = plan.youtubeClips.firstOrNull()
        if (clipLink == null) {
            youtubeEmbedUrl = null
            youtubeResolveBusy = false
            return@LaunchedEffect
        }
        youtubeEmbedUrl = null
        youtubeResolveBusy = true
        val resolved = withContext(Dispatchers.IO) {
            YouTubeClipResolver.resolve(clipLink)
        }
        if (resolved != null) {
            youtubeEmbedUrl = resolved
            youtubeResolveBusy = false
            errorMessage = null
        } else {
            youtubeResolveBusy = false
            errorMessage = "Could not load this YouTube clip. Check the connection and try again."
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        var resumeOnStart = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if (ScreenRecordingController.state.value.isRecording) {
                        ScreenRecordingController.stop(context)
                    }
                    resumeOnStart = exoPlayer?.playWhenReady == true
                    exoPlayer?.pause()
                }

                Lifecycle.Event.ON_START -> {
                    hasAudioCapturePermission = hasRecordAudioPermission(context)
                    if (resumeOnStart && exoPlayer != null) {
                        exoPlayer.play()
                        resumeOnStart = false
                    }
                }

                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(mode, retryTick, inputActive) {
        if (mode == PlayerMode.DIRECT && inputActive) {
            delay(70)
            runCatching {
                if (controlsVisible &&
                    shouldFocusChannelSelectInitially(channel.isAudioOnly, retryTick)
                ) {
                    channelSelectFocus.requestFocus()
                } else {
                    rootFocus.requestFocus()
                }
            }
        }
    }

    LaunchedEffect(mode, ytReload, inputActive) {
        if (mode == PlayerMode.YOUTUBE && inputActive) {
            delay(70)
            runCatching { youTubeWebView[0]?.requestFocus() }
        }
    }

    LaunchedEffect(inputActive) {
        if (!inputActive) {
            controlsVisible = false
            focusedControl = null
            remoteToolbarIndex = null
        }
    }

    LaunchedEffect(mode) {
        if (mode != PlayerMode.YOUTUBE) remoteToolbarIndex = null
    }

    LaunchedEffect(errorMessage, inputActive) {
        if (errorMessage != null && inputActive) {
            remoteToolbarIndex = null
            delay(130)
            runCatching { retryFocus.requestFocus() }
        }
    }

    fun togglePlayback() {
        if (mode != PlayerMode.DIRECT || errorMessage != null) return
        val exo = exoPlayer ?: return
        if (exo.isPlaying) exo.pause() else exo.play()
        controlsVisible = true
    }

    fun toggleMute() {
        if (errorMessage != null) return
        isMuted = !isMuted
        playerPrefs.edit().putBoolean(KEY_PLAYER_MUTED, isMuted).apply()
        exoPlayer?.volume = if (isMuted) 0f else 1f
        controlsVisible = true
    }

    fun captureCurrentScreen() {
        if (captureInProgress || capturedPreview != null || errorMessage != null) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            Toast.makeText(
                context,
                "Screen capture requires Android 8.0 or newer.",
                Toast.LENGTH_SHORT,
            ).show()
            return
        }
        captureInProgress = true
        viewModel.dismissVisibleMessage()
        controlsVisible = false
        captureScope.launch {
            try {
                // Let the controls overlay leave composition before copying
                // the window, so the saved image shows only the TV picture.
                delay(200)
                val raw = capturePlayerWindow(context, playerSurfaceView)
                if (raw == null) {
                    Toast.makeText(
                        context,
                        "Screen capture failed. Try again while the channel is showing.",
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    capturedPreview = downscaleCapture(raw)
                }
            } finally {
                captureInProgress = false
                controlsVisible = true
            }
        }
    }

    fun hideControls() {
        if (mode == PlayerMode.DIRECT) {
            runCatching { rootFocus.requestFocus() }
        }
        focusedControl = null
        remoteToolbarIndex = null
        controlsVisible = false
    }

    fun onControlFocus(name: String, focused: Boolean) {
        if (focused) {
            focusedControl = name
        } else if (focusedControl == name) {
            focusedControl = null
        }
    }

    fun retryPlayback() {
        if (mode == PlayerMode.NONE) return
        errorMessage = null
        if (mode == PlayerMode.YOUTUBE) {
            ytReload += 1
        } else {
            silentRetryRound = 0
            attemptIndex = 0
            isBuffering = true
            retryTick += 1
        }
    }

    fun toggleRecording() {
        val recording = ScreenRecordingController.state.value
        if (recording.isStopping) return
        if (recording.isRecording) {
            ScreenRecordingController.stop(context)
            controlsVisible = true
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            Toast.makeText(
                context,
                "Screen recording requires Android 10 or newer.",
                Toast.LENGTH_SHORT,
            ).show()
            return
        }
        if (!hasRecordAudioPermission(context)) {
            wakeControls()
            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        wakeControls()
        launchScreenRecordingPrompt()
    }

    fun runRemoteToolbarAction(index: Int) {
        when (index) {
            0 -> {
                remoteToolbarIndex = null
                viewModel.openChannelGuide()
            }
            1 -> viewModel.toggleFavorite(channel.id)
            2 -> toggleMute()
            3 -> {
                remoteToolbarIndex = null
                captureCurrentScreen()
            }
            4 -> {
                remoteToolbarIndex = null
                toggleRecording()
            }
        }
    }

    val remoteToolbarKeyHandler: (Int, Int) -> Boolean = remoteKey@{ keyCode, action ->
        if (mode != PlayerMode.YOUTUBE) return@remoteKey false
        if (capturedPreview != null) return@remoteKey false
        val down = action == AndroidKeyEvent.ACTION_DOWN
        if (keyCode == AndroidKeyEvent.KEYCODE_INFO || keyCode == AndroidKeyEvent.KEYCODE_MENU) {
            if (down && errorMessage == null) {
                wakeControls()
                remoteToolbarIndex = 0
            }
            return@remoteKey true
        }
        if (remoteToolbarIndex == null) {
            if (down && errorMessage == null && keyCode == AndroidKeyEvent.KEYCODE_DPAD_DOWN) {
                wakeControls()
                remoteToolbarIndex = 0
                return@remoteKey true
            }
            if (down && keyCode == AndroidKeyEvent.KEYCODE_DPAD_UP && controlsVisible) {
                // Leave the touch-opened overlay and put native focus back on
                // the embed so YouTube receives the full Up key.
                controlsVisible = false
                youTubeWebView[0]?.requestFocus()
                return@remoteKey false
            }
            return@remoteKey false
        }
        val currentIndex = remoteToolbarIndex ?: return@remoteKey false
        when (keyCode) {
            AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
                if (down) {
                    remoteToolbarIndex = (currentIndex + 4) % 5
                    controlsVisible = true
                }
                true
            }
            AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                if (down) {
                    remoteToolbarIndex = (currentIndex + 1) % 5
                    controlsVisible = true
                }
                true
            }
            AndroidKeyEvent.KEYCODE_DPAD_CENTER,
            AndroidKeyEvent.KEYCODE_ENTER,
            AndroidKeyEvent.KEYCODE_NUMPAD_ENTER,
            -> {
                if (down) runRemoteToolbarAction(currentIndex)
                true
            }
            AndroidKeyEvent.KEYCODE_DPAD_UP -> {
                if (down) {
                    remoteToolbarIndex = null
                    controlsVisible = false
                    youTubeWebView[0]?.requestFocus()
                }
                // Let YouTube receive both halves of the Up key. The handler
                // stays out of the way once the app toolbar has closed.
                false
            }
            AndroidKeyEvent.KEYCODE_DPAD_DOWN -> true
            AndroidKeyEvent.KEYCODE_BACK -> {
                if (down) {
                    remoteToolbarIndex = null
                    controlsVisible = false
                }
                true
            }
            else -> false
        }
    }

    DisposableEffect(mode, inputActive) {
        if (mode == PlayerMode.YOUTUBE && inputActive) {
            val handler: (Int, Int) -> Boolean = { keyCode, action ->
                remoteToolbarKeyHandler(keyCode, action)
            }
            PlayerRemoteToolbar.onKey = handler
            onDispose {
                if (PlayerRemoteToolbar.onKey === handler) PlayerRemoteToolbar.onKey = null
            }
        } else {
            onDispose {}
        }
    }

    BackHandler(enabled = inputActive) {
        if (ScreenRecordingController.state.value.isRecording) {
            ScreenRecordingController.stop(context)
            controlsVisible = true
        } else if (focusedControl != null) {
            hideControls()
        } else {
            viewModel.closePlayer()
        }
    }

    val rootKeyHandler: (androidx.compose.ui.input.key.KeyEvent) -> Boolean = { event ->
        val nativeKey = event.nativeKeyEvent
        val code = nativeKey.keyCode
        val down = event.type == KeyEventType.KeyDown
        if (errorMessage != null) {
            false
        } else {
            when (code) {
                AndroidKeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                AndroidKeyEvent.KEYCODE_HEADSETHOOK,
                -> {
                    if (down) togglePlayback()
                    true
                }

                AndroidKeyEvent.KEYCODE_MEDIA_PLAY -> {
                    if (down) {
                        exoPlayer?.play()
                        controlsVisible = true
                    }
                    true
                }

                AndroidKeyEvent.KEYCODE_MEDIA_PAUSE -> {
                    if (down) {
                        exoPlayer?.pause()
                        controlsVisible = true
                    }
                    true
                }

                AndroidKeyEvent.KEYCODE_CHANNEL_UP -> {
                    if (down) viewModel.zapPlayer(-1)
                    true
                }

                AndroidKeyEvent.KEYCODE_CHANNEL_DOWN -> {
                    if (down) viewModel.zapPlayer(1)
                    true
                }

                AndroidKeyEvent.KEYCODE_MENU,
                AndroidKeyEvent.KEYCODE_INFO,
                -> {
                    if (down) {
                        controlsVisible = true
                        if (channel.isAudioOnly && mode == PlayerMode.DIRECT && rootFocused) {
                            runCatching { channelSelectFocus.requestFocus() }
                        }
                    }
                    true
                }

                AndroidKeyEvent.KEYCODE_DPAD_CENTER,
                AndroidKeyEvent.KEYCODE_ENTER,
                AndroidKeyEvent.KEYCODE_NUMPAD_ENTER,
                -> {
                    if (down && rootFocused && mode == PlayerMode.DIRECT) {
                        viewModel.openChannelGuide()
                        true
                    } else {
                        false
                    }
                }

                AndroidKeyEvent.KEYCODE_DPAD_DOWN -> {
                    if (down && rootFocused && mode == PlayerMode.DIRECT) {
                        if (channel.isAudioOnly) {
                            changeVisualizerMode(1)
                        } else if (controlsVisible) {
                            // On a real TV (not in touch mode) this moves focus
                            // from the video surface into the control row.
                            runCatching { channelSelectFocus.requestFocus() }
                        } else {
                            controlsVisible = true
                        }
                        true
                    } else {
                        false
                    }
                }

                AndroidKeyEvent.KEYCODE_DPAD_UP -> {
                    if (down && rootFocused && mode == PlayerMode.DIRECT) {
                        if (channel.isAudioOnly) {
                            changeVisualizerMode(-1)
                            true
                        } else if (!controlsVisible) {
                            controlsVisible = true
                            true
                        } else {
                            false
                        }
                    } else {
                        false
                    }
                }

                AndroidKeyEvent.KEYCODE_DPAD_LEFT,
                AndroidKeyEvent.KEYCODE_DPAD_RIGHT,
                -> {
                    if (down && rootFocused && mode == PlayerMode.DIRECT) {
                        if (channel.isAudioOnly && controlsVisible) {
                            // Radio uses Up/Down for the visualizer, so Left/Right
                            // reveals and focuses the bottom control row.
                            runCatching { channelSelectFocus.requestFocus() }
                            true
                        } else if (!controlsVisible) {
                            controlsVisible = true
                            true
                        } else {
                            false
                        }
                    } else {
                        false
                    }
                }

                else -> false
            }
        }
    }

    val inputAwareKeyHandler: (androidx.compose.ui.input.key.KeyEvent) -> Boolean = { event ->
        if (event.type == KeyEventType.KeyDown &&
            event.nativeKeyEvent.keyCode != AndroidKeyEvent.KEYCODE_BACK &&
            mode != PlayerMode.YOUTUBE
        ) {
            wakeControls()
        }
        rootKeyHandler(event)
    }

    LaunchedEffect(
        controlsVisible,
        focusedControl,
        remoteToolbarIndex,
        isPlaying,
        isBuffering,
        mode,
        errorMessage,
        controlsActivityTick,
        inputActive,
    ) {
        if (!controlsVisible || errorMessage != null || !inputActive) return@LaunchedEffect
        when (mode) {
            PlayerMode.DIRECT -> {
                val delayMs = directAutoHideDelayMs(isPlaying) ?: return@LaunchedEffect
                delay(delayMs)
                if (controlsVisible) hideControls()
            }

            PlayerMode.YOUTUBE -> {
                if (focusedControl != null || remoteToolbarIndex != null) {
                    return@LaunchedEffect
                }
                delay(YOUTUBE_CONTROLS_AUTO_HIDE_MS)
                if (focusedControl == null && remoteToolbarIndex == null) {
                    controlsVisible = false
                }
            }

            PlayerMode.NONE -> Unit
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { event ->
                if (inputActive) inputAwareKeyHandler(event) else false
            },
    ) {
        when (mode) {
            PlayerMode.DIRECT -> {
                if (channel.isAudioOnly) {
                    AudioOnlyVisualizer(
                        channel = channel,
                        mode = visualizerMode,
                        signal = visualizerSignal,
                        hasAudioPermission = hasAudioCapturePermission,
                        isPlaying = isPlaying,
                        isBuffering = isBuffering,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    AndroidView(
                        factory = { viewContext ->
                            PlayerView(viewContext).apply {
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                player = exoPlayer
                                setBackgroundColor(AndroidColor.BLACK)
                                keepScreenOn = true
                                isFocusable = false
                                isFocusableInTouchMode = false
                                isClickable = false
                                descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                            }
                        },
                        update = { view ->
                            view.player = exoPlayer
                            view.keepScreenOn = true
                            val surface = view.videoSurfaceView as? SurfaceView
                            if (playerSurfaceView !== surface) playerSurfaceView = surface
                        },
                        onRelease = { view ->
                            view.player = null
                            view.keepScreenOn = false
                            if (playerSurfaceView === view.videoSurfaceView) playerSurfaceView = null
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            PlayerMode.YOUTUBE -> {
                val resolvedEmbed = youtubeEmbedUrl
                if (resolvedEmbed != null) {
                    key(ytReload) {
                        AndroidView(
                            factory = { viewContext ->
                                createYouTubeWebView(
                                    context = viewContext,
                                    embedUrl = resolvedEmbed,
                                    initialMuted = isMuted,
                                    isMuted = { mutedState.value },
                                    onError = { message ->
                                        errorMessage = message
                                        focusedControl = null
                                    },
                                    onUserActivity = { wakeControls() },
                                ).also { youTubeWebView[0] = it }
                            },
                            update = { web ->
                                youTubeWebView[0] = web
                                // Keep the WebView on its own hardware layer after it
                                // attaches. Without this, Chromium may put the video
                                // surface on the system overlay below the app window,
                                // leaving only audio on some devices (e.g. Honor).
                                if (web.layerType != View.LAYER_TYPE_HARDWARE) {
                                    web.setLayerType(View.LAYER_TYPE_HARDWARE, null)
                                }
                                web.evaluateJavascript(youtubeMuteScript(isMuted), null)
                            },
                            onRelease = { view ->
                                if (youTubeWebView[0] === view) youTubeWebView[0] = null
                                view.keepScreenOn = false
                                view.stopLoading()
                                view.loadUrl("about:blank")
                                view.destroy()
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            PlayerMode.NONE -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                )
            }
        }

        if (mode == PlayerMode.DIRECT) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(
                        mode,
                        errorMessage,
                        channel.isAudioOnly,
                        hasAudioCapturePermission,
                        visualizerMode,
                    ) {
                        detectTapGestures {
                            if (errorMessage != null) return@detectTapGestures
                            if (channel.isAudioOnly && mode == PlayerMode.DIRECT) {
                                val now = SystemClock.elapsedRealtime()
                                if (now < suppressVisualizerTapUntil ||
                                    now - lastVisualizerTapAt < 300L
                                ) {
                                    return@detectTapGestures
                                }
                                lastVisualizerTapAt = now
                                changeVisualizerMode(1)
                            } else if (directTapStartedWithControls[0]) {
                                hideControls()
                            } else {
                                wakeControls()
                            }
                        }
                    }
                    .pointerInput(mode) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.type == PointerEventType.Press) {
                                    directTapStartedWithControls[0] = controlsVisible
                                    wakeControls()
                                } else if (event.type == PointerEventType.Move ||
                                    event.type == PointerEventType.Enter ||
                                    event.type == PointerEventType.Scroll
                                ) {
                                    wakeControls()
                                }
                            }
                        }
                    },
            )
        }

        // Focusable video surface. It is a sibling (not an ancestor) of the
        // overlay controls so D-pad focus search can move down into the
        // Select channel / Favourite / Mute buttons.
        if (mode == PlayerMode.DIRECT) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .focusRequester(rootFocus)
                    .onFocusChanged { rootFocused = it.isFocused }
                    .focusable(enabled = errorMessage == null),
            )
        }

        if (((isBuffering && mode == PlayerMode.DIRECT) ||
                (youtubeResolveBusy && mode == PlayerMode.YOUTUBE)) &&
            errorMessage == null
        ) {
            CircularProgressIndicator(
                color = PowerAccent,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(46.dp),
            )
        }

        if (controlsVisible && errorMessage == null && inputActive) {
            PlayerControlsOverlay(
                channel = channel,
                playerUi = playerUi,
                mode = mode,
                compact = compact,
                channelSelectFocus = channelSelectFocus,
                remoteFocusIndex = remoteToolbarIndex,
                onSelectChannel = viewModel::openChannelGuide,
                onToggleFavorite = { viewModel.toggleFavorite(channel.id) },
                isMuted = isMuted,
                onToggleMute = ::toggleMute,
                onCaptureScreen = ::captureCurrentScreen,
                isRecording = recordingState.isRecording,
                onToggleRecording = ::toggleRecording,
                onFocusedChanged = ::onControlFocus,
            )
        }

        if (errorMessage != null && inputActive) {
            PlayerErrorPanel(
                channel = channel,
                message = errorMessage.orEmpty(),
                canRetry = mode != PlayerMode.NONE,
                retryFocus = retryFocus,
                onRetry = ::retryPlayback,
                onBack = { viewModel.closePlayer() },
                modifier = Modifier.align(Alignment.Center),
            )
        }

        val preview = capturedPreview
        if (preview != null) {
            CapturedImageDialog(
                channelName = channel.name,
                preview = preview,
                onConfirm = {
                    capturedPreview = null
                    controlsVisible = true
                    viewModel.useCapturedChannelImage(channel.id, preview)
                },
                onDismiss = {
                    capturedPreview = null
                    controlsVisible = true
                },
            )
        }
        if (recordingState.isRecording) {
            RecordingIndicator(compact = compact)
        }
    }
}

@Composable
private fun PlayerControlsOverlay(
    channel: Channel,
    playerUi: PlayerUi,
    mode: PlayerMode,
    compact: Boolean,
    channelSelectFocus: FocusRequester,
    remoteFocusIndex: Int?,
    onSelectChannel: () -> Unit,
    onToggleFavorite: () -> Unit,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onCaptureScreen: () -> Unit,
    isRecording: Boolean,
    onToggleRecording: () -> Unit,
    onFocusedChanged: (String, Boolean) -> Unit,
) {
    val horizontal = if (compact) 16.dp else 30.dp
    val context = LocalContext.current
    val logoUrl = rememberChannelImageUrl(channel, context.filesDir)
    val isYouTubeThumbnail = YouTubeThumbnailResolver.isThumbnailUrl(logoUrl)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to Color.Black.copy(alpha = 0.84f),
                        0.28f to Color.Transparent,
                        0.66f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.9f),
                    ),
                ),
            )
            .safeDrawingPadding(),
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(horizontal = horizontal, vertical = if (compact) 12.dp else 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(width = if (compact) 54.dp else 68.dp, height = if (compact) 40.dp else 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xD907121D)),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = logoUrl,
                    contentDescription = null,
                    placeholder = painterResource(id = R.drawable.ic_channel_placeholder),
                    error = painterResource(id = R.drawable.ic_channel_placeholder),
                    fallback = painterResource(id = R.drawable.ic_channel_placeholder),
                    contentScale = if (isYouTubeThumbnail) ContentScale.Crop else ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isYouTubeThumbnail) 0.dp else 4.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    color = Color.White,
                    style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val flag = channel.flag.trim()
                    val meta = buildList {
                        add(channel.catName.ifBlank { channel.countryName })
                        if (channel.countryName.isNotBlank()) add(channel.countryName)
                        if (channel.lang.isNotBlank()) add(channel.lang)
                    }.joinToString("  •  ")
                    if (flag.isNotBlank()) {
                        Text(flag, fontSize = 14.sp)
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        text = meta,
                        color = Color.White.copy(alpha = 0.74f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (channel.hd) {
                        Spacer(Modifier.width(8.dp))
                        LabelBadge(text = "HD")
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(
                    start = horizontal,
                    end = horizontal,
                    bottom = if (compact) 16.dp else 28.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 16.dp),
            ) {
                PlayerControlIconButton(
                    icon = Icons.Rounded.LiveTv,
                    contentDescription = "Select channel",
                    onClick = onSelectChannel,
                    primary = true,
                    size = if (compact) 56.dp else 68.dp,
                    focusRequester = channelSelectFocus,
                    forceFocused = remoteFocusIndex == 0,
                    onFocusedChanged = { onFocusedChanged("channelSelect", it) },
                )
                PlayerControlIconButton(
                    icon = if (channel.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = if (channel.isFavorite) "Remove from favorites" else "Add to favorites",
                    onClick = onToggleFavorite,
                    size = if (compact) 46.dp else 56.dp,
                    iconTint = if (channel.isFavorite) PowerGold else null,
                    forceFocused = remoteFocusIndex == 1,
                    onFocusedChanged = { onFocusedChanged("favoriteQuick", it) },
                )
                PlayerControlIconButton(
                    icon = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = if (isMuted) "Unmute audio" else "Mute audio",
                    onClick = onToggleMute,
                    size = if (compact) 46.dp else 56.dp,
                    iconTint = if (isMuted) PowerAccent else null,
                    forceFocused = remoteFocusIndex == 2,
                    onFocusedChanged = { onFocusedChanged("mute", it) },
                )
                PlayerControlIconButton(
                    icon = Icons.Rounded.PhotoCamera,
                    contentDescription = "Capture TV screen",
                    onClick = onCaptureScreen,
                    size = if (compact) 46.dp else 56.dp,
                    forceFocused = remoteFocusIndex == 3,
                    onFocusedChanged = { onFocusedChanged("capture", it) },
                )
                PlayerControlIconButton(
                    icon = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord,
                    contentDescription = if (isRecording) "Stop recording" else "Record TV screen",
                    onClick = onToggleRecording,
                    size = if (compact) 46.dp else 56.dp,
                    iconTint = if (isRecording) Color(0xFFFF5A5F) else null,
                    forceFocused = remoteFocusIndex == 4,
                    onFocusedChanged = { onFocusedChanged("record", it) },
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = when {
                    mode == PlayerMode.DIRECT && channel.isAudioOnly ->
                        "D-pad ↑/↓: Wave / EQ / Off   •   ◀/▶: controls   •   BACK: guide"
                    mode == PlayerMode.DIRECT ->
                        "D-pad: controls   •   OK: select channel   •   CH+ / CH−: change channel   •   BACK: guide"
                    else -> "YouTube embed  •  D-pad ↑/↓: YouTube / app controls  •  BACK: guide"
                },
                color = Color.White.copy(alpha = 0.72f),
                fontSize = if (compact) 10.sp else 12.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun BoxScope.RecordingIndicator(compact: Boolean) {
    val transition = rememberInfiniteTransition(label = "recordingBlink")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "recordingBlinkAlpha",
    )
    Box(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(
                top = if (compact) 4.dp else 14.dp,
                end = if (compact) 4.dp else 18.dp,
            )
            .size(12.dp)
            .graphicsLayer { this.alpha = alpha }
            .background(Color(0xFFFF3B30), CircleShape)
            .border(1.dp, Color.White.copy(alpha = 0.75f), CircleShape),
    )
}

@Composable
private fun CapturedImageDialog(
    channelName: String,
    preview: Bitmap,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val keepFocus = remember { FocusRequester() }
    val short = LocalConfiguration.current.screenHeightDp < 520
    LaunchedEffect(Unit) {
        delay(140)
        runCatching { keepFocus.requestFocus() }
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF071521),
            border = BorderStroke(1.dp, PowerBorder),
            modifier = Modifier.widthIn(max = 620.dp),
        ) {
            Column(modifier = Modifier.padding(if (short) 16.dp else 22.dp)) {
                Text(
                    text = "Use captured screen as channel image?",
                    color = PowerText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Use this capture for “$channelName”? It replaces the channel image on this device.",
                    color = PowerMuted,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(if (short) 10.dp else 16.dp))
                Image(
                    bitmap = preview.asImageBitmap(),
                    contentDescription = "Captured TV screen preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (short) 132.dp else 260.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black),
                )
                Spacer(Modifier.height(if (short) 12.dp else 18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ActionButton(
                        text = "Keep current",
                        onClick = onDismiss,
                        style = ActionButtonStyle.SECONDARY,
                        compact = true,
                        focusRequester = keepFocus,
                    )
                    Spacer(Modifier.width(8.dp))
                    ActionButton(
                        text = "Use as image",
                        onClick = onConfirm,
                        style = ActionButtonStyle.PRIMARY,
                        compact = true,
                    )
                }
            }
        }
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current != null) {
        if (current is Activity) return current
        current = (current as? ContextWrapper)?.baseContext
    }
    return null
}

private suspend fun capturePlayerWindow(context: Context, videoSurfaceView: SurfaceView?): Bitmap? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
    val surface = videoSurfaceView?.takeIf { view ->
        view.width > 0 && view.height > 0 && view.holder.surface.isValid
    }
    if (surface != null) {
        val bitmap = createCaptureBitmap(surface.width, surface.height) ?: return null
        return copyWithPixelCopy(bitmap) { listener ->
            PixelCopy.request(surface, bitmap, listener, Handler(Looper.getMainLooper()))
        }
    }
    val window = context.findActivity()?.window ?: return null
    val view = window.decorView
    val bitmap = createCaptureBitmap(view.width, view.height) ?: return null
    return copyWithPixelCopy(bitmap) { listener ->
        PixelCopy.request(window, bitmap, listener, Handler(Looper.getMainLooper()))
    }
}

private fun createCaptureBitmap(width: Int, height: Int): Bitmap? {
    if (width <= 0 || height <= 0) return null
    return try {
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    } catch (_: Exception) {
        null
    }
}

private suspend fun copyWithPixelCopy(
    bitmap: Bitmap,
    start: (PixelCopy.OnPixelCopyFinishedListener) -> Unit,
): Bitmap? = suspendCancellableCoroutine { continuation ->
    val listener = PixelCopy.OnPixelCopyFinishedListener { result ->
        if (!continuation.isActive) {
            bitmap.recycle()
        } else if (result == PixelCopy.SUCCESS) {
            continuation.resume(bitmap)
        } else {
            bitmap.recycle()
            continuation.resume(null)
        }
    }
    try {
        start(listener)
    } catch (_: Exception) {
        bitmap.recycle()
        if (continuation.isActive) continuation.resume(null)
    }
}

private fun downscaleCapture(source: Bitmap, maxWidth: Int = 960): Bitmap {
    if (source.width <= maxWidth) return source
    val targetHeight = (source.height.toLong() * maxWidth / source.width)
        .toInt()
        .coerceAtLeast(1)
    val scaled = try {
        Bitmap.createScaledBitmap(source, maxWidth, targetHeight, true)
    } catch (_: Exception) {
        return source
    }
    if (scaled !== source) source.recycle()
    return scaled
}

@Composable
private fun PlayerControlIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    size: Dp,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    iconTint: Color? = null,
    focusRequester: FocusRequester? = null,
    forceFocused: Boolean = false,
    onFocusedChanged: ((Boolean) -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val highlighted = focused || forceFocused
    val background = when {
        primary && highlighted -> Color(0xFF8BF8EE)
        primary -> PowerAccent
        highlighted -> Color(0xFF1D3D52)
        else -> Color(0xB30A1825)
    }
    val tint = iconTint ?: when {
        primary -> PowerOnAccent
        highlighted -> PowerAccent
        else -> Color.White
    }
    val borderColor = when {
        highlighted && primary -> Color.White
        highlighted -> PowerAccent
        primary -> Color.Transparent
        else -> Color.White.copy(alpha = 0.22f)
    }
    Box(
        modifier = modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged {
                focused = it.isFocused
                onFocusedChanged?.invoke(it.isFocused)
            }
            .graphicsLayer {
                val scale = if (highlighted && enabled) 1.07f else 1f
                scaleX = scale
                scaleY = scale
            }
            .alpha(if (enabled) 1f else 0.4f)
            .size(size)
            .clip(CircleShape)
            .background(background)
            .border(if (highlighted) 2.dp else 1.dp, borderColor, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(size * 0.48f),
        )
    }
}

@Composable
private fun PlayerErrorPanel(
    channel: Channel,
    message: String,
    canRetry: Boolean,
    retryFocus: FocusRequester,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .fillMaxWidth(0.9f)
            .widthIn(max = 520.dp)
            .clip(shape)
            .background(PowerSurface.copy(alpha = 0.97f))
            .border(1.dp, PowerBorder, shape)
            .padding(horizontal = 26.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF301A23)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = PowerDanger,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Playback unavailable",
            color = PowerText,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = channel.name,
            color = PowerAccent,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = message,
            color = PowerMuted,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Some channels are offline or geo-restricted. You can also try the next channel with CH+.",
            color = PowerDim,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (canRetry) {
                ActionButton(
                    text = "Try again",
                    icon = Icons.Rounded.Refresh,
                    onClick = onRetry,
                    style = ActionButtonStyle.PRIMARY,
                    compact = true,
                    focusRequester = retryFocus,
                )
                ActionButton(
                    text = "Back to guide",
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    onClick = onBack,
                    style = ActionButtonStyle.SECONDARY,
                    compact = true,
                )
            } else {
                ActionButton(
                    text = "Back to guide",
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    onClick = onBack,
                    style = ActionButtonStyle.PRIMARY,
                    compact = true,
                    focusRequester = retryFocus,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "D-pad: choose  •  OK: select  •  BACK: guide",
            color = PowerDim,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])
private fun createExoPlayer(context: Context, audioSessionId: Int = 0): ExoPlayer {
    val httpFactory = DefaultHttpDataSource.Factory()
        .setUserAgent("PowerTV/3.0 (Android)")
        .setConnectTimeoutMs(15_000)
        .setReadTimeoutMs(15_000)
        .setAllowCrossProtocolRedirects(true)
    val mediaSourceFactory = DefaultMediaSourceFactory(context)
        .setDataSourceFactory(httpFactory)
    return ExoPlayer.Builder(context)
        .setMediaSourceFactory(mediaSourceFactory)
        .build()
        .apply {
            repeatMode = Player.REPEAT_MODE_OFF
            if (audioSessionId != 0) setAudioSessionId(audioSessionId)
        }
}

private fun hasRecordAudioPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED

private fun PlaybackAttempt.toMediaItem(): MediaItem {
    val builder = MediaItem.Builder()
        .setUri(url)
        .setMediaId(url)
    if (forceHls) builder.setMimeType(MimeTypes.APPLICATION_M3U8)
    return builder.build()
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
private fun createYouTubeWebView(
    context: Context,
    embedUrl: String,
    initialMuted: Boolean,
    isMuted: () -> Boolean,
    onError: (String) -> Unit,
    onUserActivity: () -> Unit,
): WebView {
    return WebView(context).apply {
        setBackgroundColor(AndroidColor.BLACK)
        setLayerType(View.LAYER_TYPE_HARDWARE, null)
        keepScreenOn = true
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.loadWithOverviewMode = true
        settings.useWideViewPort = true
        @Suppress("DEPRECATION")
        settings.allowFileAccess = false
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        settings.userAgentString = settings.userAgentString + " PowerTV/3.0"
        // Observe mouse, touch and other pointer activity without consuming it,
        // so the WebView keeps its normal YouTube controls while the PowerTV
        // overlay can come back after auto-hiding.
        setOnTouchListener { _, _ ->
            onUserActivity()
            false
        }
        setOnHoverListener { _, _ ->
            onUserActivity()
            false
        }
        setOnGenericMotionListener { _, _ ->
            onUserActivity()
            false
        }
        webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) {
                val protectedMedia = request.resources.filter {
                    it == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
                }
                Log.i(
                    PLAYBACK_LOG_TAG,
                    "YouTube permission request resources=${request.resources.joinToString()} " +
                        "granted=${protectedMedia.isNotEmpty()}",
                )
                if (protectedMedia.isNotEmpty()) {
                    request.grant(protectedMedia.toTypedArray())
                } else {
                    request.deny()
                }
            }
        }
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val host = request?.url?.host.orEmpty().lowercase()
                val allowed = host == "youtube.com" ||
                    host.endsWith(".youtube.com") ||
                    host == "youtube-nocookie.com" ||
                    host.endsWith(".youtube-nocookie.com") ||
                    host.endsWith(".googlevideo.com") ||
                    host == "google.com" ||
                    host.endsWith(".google.com") ||
                    host.endsWith(".gstatic.com") ||
                    host.endsWith(".ytimg.com")
                return request?.url?.scheme in setOf("http", "https") && !allowed
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                if (request?.isForMainFrame == true) {
                    onError("The YouTube player could not load. Check the connection and try again.")
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                Log.i(
                    PLAYBACK_LOG_TAG,
                    "YouTube page finished layer=${view?.layerType} hardware=${view?.isHardwareAccelerated}",
                )
                view?.evaluateJavascript(youtubeMuteScript(isMuted()), null)
                view?.postDelayed({
                    view.setLayerType(View.LAYER_TYPE_HARDWARE, null)
                    view.evaluateJavascript(youtubeMuteScript(isMuted()), null)
                    Log.i(PLAYBACK_LOG_TAG, "YouTube layer re-applied=${view.layerType}")
                }, 1_200L)
            }
        }
        val embedWithApi = if (embedUrl.contains("enablejsapi=")) {
            embedUrl
        } else {
            "$embedUrl&enablejsapi=1&origin=https://powerplayx.com"
        }
        val safeEmbed = embedWithApi
            .replace("&", "&amp;")
            .replace("\"", "&quot;")
            .replace("<", "&lt;")
        val html = "<!doctype html><html><head>" +
            "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1, maximum-scale=1\">" +
            "<style>html,body{margin:0;width:100%;height:100%;background:#000;overflow:hidden}" +
            "body{position:relative}" +
            "iframe{position:fixed;left:0;top:0;display:block;border:0;background:#000}</style></head><body>" +
            "<iframe id=\"ytplayer\" src=\"$safeEmbed\" title=\"YouTube player\" " +
            "allow=\"autoplay; encrypted-media; picture-in-picture; fullscreen\" allowfullscreen></iframe>" +
            // Some WebView builds report zero CSS height for html/body/vh here,
            // making the iframe 0 px tall (audio only). Size the iframe in
            // device pixels directly: 16:9 centred in portrait, full in landscape.
            "<script>(function(){var f=document.getElementById('ytplayer');" +
            "window.powerTvMuted=$initialMuted;" +
            "function sendMute(){if(f&&f.contentWindow){f.contentWindow.postMessage(JSON.stringify({event:'command',func:window.powerTvMuted?'mute':'unMute',args:[]}),'*');}}" +
            "window.setPowerTvMuted=function(m){window.powerTvMuted=!!m;sendMute();};" +
            "f.addEventListener('load',function(){sendMute();setTimeout(sendMute,700);setTimeout(sendMute,1800);});" +
            "function fit(){var w=window.innerWidth,h=window.innerHeight,fh,top;" +
            "if(w>h){fh=h;top=0;}else{fh=Math.round(w*9/16);top=Math.max(0,Math.round((h-fh)/2));}" +
            "f.style.width=w+'px';f.style.height=fh+'px';f.style.top=top+'px';}" +
            "fit();window.addEventListener('resize',fit);})();</script>" +
            "</body></html>"
        loadDataWithBaseURL(
            "https://powerplayx.com/",
            html,
            "text/html",
            "utf-8",
            null,
        )
        isFocusable = true
        isFocusableInTouchMode = true
        requestFocus()
    }
}

private fun youtubeMuteScript(muted: Boolean): String =
    "(function(){if(window.setPowerTvMuted){window.setPowerTvMuted($muted);}})()"

private fun playbackErrorMessage(code: Int?): String = when (code) {
    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
    -> "The stream server refused the request. The channel may be offline or restricted in your region."

    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
    PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
    -> "This stream could not be reached. Check the connection or try another channel."

    PlaybackException.ERROR_CODE_DECODING_FAILED,
    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
    -> "This device could not decode the stream format."

    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
    PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED,
    PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
    -> "The stream is not a supported video format."

    STREAM_ENDED_CODE -> "This stream has ended."
    else -> "The stream could not be played. The channel may be offline right now."
}
