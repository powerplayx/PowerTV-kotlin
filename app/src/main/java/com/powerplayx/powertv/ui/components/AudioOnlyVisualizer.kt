package com.powerplayx.powertv.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.powerplayx.powertv.data.Channel
import com.powerplayx.powertv.ui.theme.PowerAccent
import com.powerplayx.powertv.ui.theme.PowerGold
import com.powerplayx.powertv.ui.theme.PowerText
import com.powerplayx.powertv.util.LogoUrl
import kotlin.math.PI
import kotlin.math.sin

/**
 * Decorative audio visualisation for the radio / audio-only rows: animated
 * graphic-EQ bars and two soft waveform ribbons, shown instead of an empty
 * video surface while ExoPlayer plays the stream.
 */
@Composable
fun AudioOnlyVisualizer(
    channel: Channel,
    isPlaying: Boolean,
    isBuffering: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "audioVisualizer")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "wavePhase",
    )
    val logoUrl = remember(channel.logo, channel.logoRemote) {
        LogoUrl.resolve(channel.logo.ifBlank { channel.logoRemote })
    }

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
        val active = isPlaying && !isBuffering
        val amplitude = if (active) 1f else 0.22f
        val animatedPhase = if (active) phase else 0.35f
        val status = when {
            isBuffering -> "TUNING IN…"
            isPlaying -> "AUDIO ONLY  •  LIVE RADIO"
            else -> "AUDIO ONLY"
        }

        Canvas(modifier = Modifier.matchParentSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF071A2D), Color(0xFF030A13), Color(0xFF010306)),
                ),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(PowerAccent.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.34f),
                    radius = size.width * 0.62f,
                ),
                radius = size.width * 0.62f,
                center = Offset(size.width * 0.5f, size.height * 0.34f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(PowerGold.copy(alpha = 0.12f), Color.Transparent),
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
                .widthIn(max = 540.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(logoSize)
                    .clip(CircleShape)
                    .background(Color(0xFF0C2032))
                    .border(2.dp, PowerAccent.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Radio,
                    contentDescription = null,
                    tint = PowerAccent.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxSize(0.45f),
                )
                if (!logoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = logoUrl,
                        contentDescription = "Channel logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (short) 10.dp else 16.dp)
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
                color = PowerAccent,
                fontSize = if (short) 9.sp else 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
            )
        }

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
            drawAudioShow(phase = animatedPhase, amplitude = amplitude)
        }
    }
}

private fun DrawScope.drawAudioShow(phase: Float, amplitude: Float) {
    val width = size.width
    val height = size.height

    // Two soft oscilloscope ribbons in the upper part of the stage.
    val waveCenterY = height * 0.19f
    val waveAmplitude = height * 0.17f * amplitude
    val segments = 72
    repeat(2) { layer ->
        val path = Path()
        for (i in 0..segments) {
            val xNorm = i.toFloat() / segments
            val x = xNorm * width
            val envelope = sin((PI * xNorm).toFloat())
            val cycles = if (layer == 0) 5f else 7f
            val layerPhase = if (layer == 0) phase * 1.35f else -phase * 1.05f + 1.3f
            val y = waveCenterY + sin(xNorm * cycles * (2f * PI).toFloat() + layerPhase) * waveAmplitude * envelope
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = if (layer == 0) Color(0xFF8BF8EE).copy(alpha = 0.7f) else PowerGold.copy(alpha = 0.4f),
            style = Stroke(
                width = (if (layer == 0) 2.2.dp else 1.6.dp).toPx(),
                cap = StrokeCap.Round,
            ),
        )
    }

    // Graphic equalizer: 28 rounded bars with a gentle centre-weighted shape.
    val bars = 28
    val gap = width * 0.009f
    val barWidth = ((width - gap * (bars - 1)) / bars).coerceAtLeast(1f)
    val baselineY = height * 0.96f
    val maxBarHeight = height * 0.6f
    val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
    for (i in 0 until bars) {
        val xNorm = i.toFloat() / (bars - 1)
        val envelope = 0.55f + 0.45f * sin((PI * xNorm).toFloat())
        val wobble = 0.50f +
            0.26f * sin(i * 1.31f + phase) +
            0.17f * sin(i * 0.57f - phase * 1.55f + 0.9f) +
            0.11f * sin(i * 2.71f + phase * 2.3f)
        val level = (wobble.coerceIn(0.08f, 1f) * envelope * amplitude).coerceIn(0.06f, 1f)
        val barHeight = maxBarHeight * level
        val left = i * (barWidth + gap)
        val top = baselineY - barHeight
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF8BF8EE), PowerAccent, Color(0xFF1A7B9A)),
                startY = top,
                endY = baselineY,
            ),
            topLeft = Offset(left, top),
            size = Size(barWidth, barHeight),
            cornerRadius = corner,
        )
        drawRoundRect(
            color = PowerAccent.copy(alpha = 0.11f),
            topLeft = Offset(left, baselineY + 2.dp.toPx()),
            size = Size(barWidth, barHeight * 0.24f),
            cornerRadius = corner,
        )
    }
}
