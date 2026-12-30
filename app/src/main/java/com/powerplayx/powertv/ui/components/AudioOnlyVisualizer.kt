package com.powerplayx.powertv.ui.components

import android.annotation.SuppressLint
import android.media.audiofx.Visualizer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.powerplayx.powertv.data.Channel
import com.powerplayx.powertv.playback.YouTubeThumbnailResolver
import com.powerplayx.powertv.ui.theme.PowerAccent
import com.powerplayx.powertv.ui.theme.PowerAccentBlue
import com.powerplayx.powertv.ui.theme.PowerGold
import com.powerplayx.powertv.ui.theme.PowerMuted
import com.powerplayx.powertv.ui.theme.PowerText
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sqrt

enum class AudioVisualizerMode(val label: String) {
    WAVE("Wave"),
    EQ("EQ"),
    NONE("None");

    fun next(): AudioVisualizerMode = entries[(ordinal + 1) % entries.size]

    fun previous(): AudioVisualizerMode = entries[(ordinal - 1 + entries.size) % entries.size]
}

/** Radio defaults to no visualization until the listener selects Wave or EQ. */
internal fun resolveInitialAudioVisualizerMode(savedName: String?): AudioVisualizerMode =
    savedName
        ?.let { name -> runCatching { AudioVisualizerMode.valueOf(name) }.getOrNull() }
        ?: AudioVisualizerMode.NONE

/** Latest real waveform samples (-1..1) and normalized FFT bars from [Visualizer]. */
class AudioVisualizerSignal {
    var waveform by mutableStateOf(FloatArray(0))
    var spectrum by mutableStateOf(FloatArray(0))
}

/** Pure conversions used by the real audio capture, unit-testable on the JVM. */
internal object AudioVisualizerMath {
    const val BAR_COUNT = 28

    fun waveform(bytes: ByteArray): FloatArray = FloatArray(bytes.size) { index ->
        ((bytes[index].toInt() and 0xFF) - 128) / 128f
    }

    fun spectrum(fft: ByteArray, barCount: Int = BAR_COUNT): FloatArray {
        if (barCount <= 0) return FloatArray(0)
        val result = FloatArray(barCount)
        if (fft.size < 8) return result
        val bins = fft.size / 2
        val lastBin = bins - 1
        if (lastBin < 1) return result

        val magnitudes = DoubleArray(bins)
        for (bin in 1 until bins) {
            val real = (fft[2 * bin].toInt() and 0xFF).toDouble()
            val imaginary = (fft[2 * bin + 1].toInt() and 0xFF).toDouble()
            magnitudes[bin] = sqrt(real * real + imaginary * imaginary)
        }

        // Logarithmic frequency bands from low to high: the usual shape of a
        // graphic equalizer, rather than 28 big linear bands dominated by bass.
        val logMin = ln(1.0)
        val logMax = ln(lastBin + 1.0)
        val raw = DoubleArray(barCount)
        for (bar in 0 until barCount) {
            val startLog = logMin + (logMax - logMin) * bar / barCount
            val endLog = logMin + (logMax - logMin) * (bar + 1) / barCount
            val start = exp(startLog).toInt().coerceIn(1, lastBin)
            val end = exp(endLog).toInt().coerceIn(start, lastBin)
            var total = 0.0
            var count = 0
            for (bin in start..end) {
                total += magnitudes[bin]
                count += 1
            }
            val average = if (count == 0) 0.0 else total / count
            raw[bar] = ln(1.0 + average) / ln(1.0 + 400.0)
        }
        // Auto-gain each frame: the loudest band reaches ~0.8 and leaves
        // headroom, while quiet bands still show their relative shape.
        val peak = raw.maxOrNull() ?: 0.0
        val gain = if (peak > 0.0001) 1.0 / (maxOf(peak, 0.15) * 1.25) else 0.0
        for (bar in 0 until barCount) {
            val tilt = 1.0 + 0.25 * bar / barCount
            result[bar] = (raw[bar] * gain * tilt).toFloat().coerceIn(0f, 1f)
        }
        return result
    }
}

/**
 * Captures the real output of one ExoPlayer audio session using Android's
 * Visualizer. The caller must only enable this after RECORD_AUDIO is granted.
 * The byte arrays are peak levels/waveform samples only, not stored audio.
 */
@SuppressLint("MissingPermission")
@Composable
fun rememberAudioVisualizerSignal(
    enabled: Boolean,
    audioSessionId: Int,
): AudioVisualizerSignal {
    val signal = remember { AudioVisualizerSignal() }
    DisposableEffect(enabled, audioSessionId) {
        if (!enabled || audioSessionId == 0) {
            signal.waveform = FloatArray(0)
            signal.spectrum = FloatArray(0)
            return@DisposableEffect onDispose {}
        }
        val visualizer = runCatching { Visualizer(audioSessionId) }.getOrNull()
            ?: return@DisposableEffect onDispose {}
        var previousBars = FloatArray(AudioVisualizerMath.BAR_COUNT)
        val listener = object : Visualizer.OnDataCaptureListener {
            override fun onWaveFormDataCapture(
                visualizer: Visualizer?,
                waveform: ByteArray?,
                samplingRate: Int,
            ) {
                if (waveform != null) signal.waveform = AudioVisualizerMath.waveform(waveform)
            }

            override fun onFftDataCapture(
                visualizer: Visualizer?,
                fft: ByteArray?,
                samplingRate: Int,
            ) {
                if (fft == null) return
                val fresh = AudioVisualizerMath.spectrum(fft, AudioVisualizerMath.BAR_COUNT)
                val smoothed = FloatArray(fresh.size) { index ->
                    maxOf(fresh[index], previousBars.getOrElse(index) { 0f } * 0.80f)
                }
                previousBars = smoothed
                signal.spectrum = smoothed
            }
        }
        val configured = runCatching {
            val range = Visualizer.getCaptureSizeRange()
            val requestedSize = range.getOrNull(1)?.coerceAtMost(512) ?: 512
            visualizer.captureSize = requestedSize
            visualizer.setDataCaptureListener(listener, Visualizer.getMaxCaptureRate(), true, true)
            visualizer.enabled = true
        }.isSuccess
        if (!configured) {
            runCatching { visualizer.enabled = false }
            runCatching { visualizer.release() }
            return@DisposableEffect onDispose {}
        }
        onDispose {
            runCatching { visualizer.enabled = false }
            runCatching { visualizer.release() }
            signal.waveform = FloatArray(0)
            signal.spectrum = FloatArray(0)
        }
    }
    return signal
}

/**
 * Stage shown instead of an empty video surface for audio-only / radio rows.
 * The waveform and equalizer are drawn from real Visualizer samples; the
 * Wave / EQ / None mode is cycled by tapping the stage.
 */
@Composable
fun AudioOnlyVisualizer(
    channel: Channel,
    mode: AudioVisualizerMode,
    signal: AudioVisualizerSignal,
    hasAudioPermission: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val logoUrl = rememberChannelImageUrl(channel, context.filesDir)
    val isYouTubeThumbnail = YouTubeThumbnailResolver.isThumbnailUrl(logoUrl)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF020811)),
    ) {
        val compact = maxWidth < 640.dp
        val short = maxHeight < 480.dp
        val logoSize = when {
            short -> 72.dp
            compact -> 98.dp
            else -> 132.dp
        }
        val eqHeight = when {
            short -> 74.dp
            compact -> 108.dp
            else -> 140.dp
        }
        val eqBottomPadding = when {
            short -> 98.dp
            compact -> 112.dp
            else -> 132.dp
        }
        val needsAudioAccess = !hasAudioPermission && mode != AudioVisualizerMode.NONE
        val status = when {
            needsAudioAccess -> "AUDIO ACCESS NEEDED"
            isBuffering -> "TUNING IN…"
            isPlaying -> "AUDIO ONLY  •  LIVE RADIO"
            else -> "AUDIO ONLY"
        }
        val modeHint = when {
            mode == AudioVisualizerMode.NONE -> "Visualization off  •  Tap / ↑↓ to switch"
            !hasAudioPermission -> "Tap or D-pad ↑↓ to allow live Wave / EQ"
            else -> "${mode.label.uppercase()}  •  Tap / ↑↓ to switch"
        }
        val visualAccent = if (mode == AudioVisualizerMode.EQ) PowerGold else PowerAccent
        val primaryGlow = if (mode == AudioVisualizerMode.EQ) Color(0xFFFB923C) else PowerAccent
        val secondaryGlow = if (mode == AudioVisualizerMode.EQ) PowerGold else PowerAccentBlue

        Canvas(modifier = Modifier.matchParentSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF071A2D), Color(0xFF030A13), Color(0xFF010306)),
                ),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryGlow.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.34f),
                    radius = size.width * 0.62f,
                ),
                radius = size.width * 0.62f,
                center = Offset(size.width * 0.5f, size.height * 0.34f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondaryGlow.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(size.width * 0.78f, size.height * 0.68f),
                    radius = size.width * 0.42f,
                ),
                radius = size.width * 0.42f,
                center = Offset(size.width * 0.78f, size.height * 0.68f),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = -(maxHeight * 0.06f))
                .padding(horizontal = 24.dp)
                .widthIn(max = 560.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(logoSize)
                    .clip(CircleShape)
                    .background(Color(0xFF0C2032))
                    .border(2.dp, visualAccent.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Radio,
                    contentDescription = null,
                    tint = visualAccent.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxSize(0.45f),
                )
                if (!logoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = logoUrl,
                        contentDescription = "Channel logo",
                        contentScale = if (isYouTubeThumbnail) ContentScale.Crop else ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (isYouTubeThumbnail) 0.dp else if (short) 10.dp else 16.dp)
                            .clip(CircleShape),
                    )
                }
            }
            Spacer(Modifier.height(if (short) 8.dp else 16.dp))
            Text(
                text = channel.name,
                style = if (short) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium,
                color = PowerText,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(if (short) 4.dp else 8.dp))
            Text(
                text = status,
                color = visualAccent,
                fontSize = if (short) 9.sp else 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
            )
            Spacer(Modifier.height(if (short) 4.dp else 8.dp))
            Text(
                text = modeHint,
                color = when {
                    mode == AudioVisualizerMode.NONE -> PowerMuted
                    !hasAudioPermission -> PowerGold
                    mode == AudioVisualizerMode.EQ -> PowerGold
                    mode == AudioVisualizerMode.WAVE -> PowerAccent
                    else -> PowerMuted
                },
                fontSize = if (short) 10.sp else 12.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }

        if (hasAudioPermission && mode != AudioVisualizerMode.NONE) {
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(
                        start = if (compact) 20.dp else 64.dp,
                        end = if (compact) 20.dp else 64.dp,
                        bottom = eqBottomPadding,
                    )
                    .height(eqHeight),
            ) {
                when (mode) {
                    AudioVisualizerMode.WAVE -> drawRealWaveform(signal.waveform)
                    AudioVisualizerMode.EQ -> drawRealEqualizer(signal.spectrum)
                    AudioVisualizerMode.NONE -> Unit
                }
            }
        }
    }
}

private fun DrawScope.drawRealWaveform(samples: FloatArray) {
    val width = size.width
    val height = size.height
    drawLine(
        color = Color.White.copy(alpha = 0.14f),
        start = Offset(0f, height * 0.52f),
        end = Offset(width, height * 0.52f),
        strokeWidth = 1.dp.toPx(),
    )
    if (samples.size < 2) return

    val path = Path()
    val centerY = height * 0.52f
    val amplitude = height * 0.36f
    val lastIndex = samples.size - 1
    for (index in samples.indices) {
        val x = width * index / lastIndex
        val y = centerY - samples[index].coerceIn(-1f, 1f) * amplitude
        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(
        path = path,
        color = Color(0xFF8BF8EE).copy(alpha = 0.2f),
        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawPath(
        path = path,
        color = Color(0xFF8BF8EE),
        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private fun DrawScope.drawRealEqualizer(bars: FloatArray) {
    if (bars.isEmpty()) return
    val width = size.width
    val height = size.height
    val barCount = AudioVisualizerMath.BAR_COUNT
    val gap = width * 0.009f
    val barWidth = ((width - gap * (barCount - 1)) / barCount).coerceAtLeast(1f)
    val baselineY = height * 0.97f
    val maxBarHeight = height * 0.88f
    val minBarHeight = 2.5.dp.toPx()
    val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
    for (index in 0 until barCount) {
        val level = bars.getOrElse(index) { 0f }.coerceIn(0f, 1f)
        val barHeight = (maxBarHeight * level).coerceAtLeast(minBarHeight)
        val left = index * (barWidth + gap)
        val top = baselineY - barHeight
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFF1C2), PowerGold, Color(0xFFF08A24)),
                startY = top,
                endY = baselineY,
            ),
            topLeft = Offset(left, top),
            size = Size(barWidth, barHeight),
            cornerRadius = corner,
        )
        drawRoundRect(
            color = Color(0xFFFFB347).copy(alpha = 0.13f),
            topLeft = Offset(left, baselineY + 2.dp.toPx()),
            size = Size(barWidth, barHeight * 0.24f),
            cornerRadius = corner,
        )
    }
}
