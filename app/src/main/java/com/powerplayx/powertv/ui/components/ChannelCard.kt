package com.powerplayx.powertv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.powerplayx.powertv.R
import com.powerplayx.powertv.data.Channel
import com.powerplayx.powertv.playback.YouTubeThumbnailResolver
import com.powerplayx.powertv.ui.theme.PowerAccent
import com.powerplayx.powertv.ui.theme.PowerBorder
import com.powerplayx.powertv.ui.theme.PowerGold
import com.powerplayx.powertv.ui.theme.PowerMuted
import com.powerplayx.powertv.ui.theme.PowerSurface
import com.powerplayx.powertv.ui.theme.PowerText
import kotlinx.coroutines.delay

// Select-channel overlay styling, mirrored from powerplayx.com/PowerTV:
// the card body is nearly transparent over the playing video and only the
// image tile is opaque (light) once the channel logo has loaded.
private val OverlayCardBackground = Color(0x0994A3B8)
private val OverlayCardBorder = Color(0x2494A3B8)
private val OverlayTileBackground = Color(0x1294A3B8)
private val OverlayTileLoaded = Color(0xFFF4F7FA)
private val OverlayTileLoadedFocused = Color(0xFFFFFFFF)
private val OverlayFocusedCardBrush = Brush.linearGradient(
    colors = listOf(
        Color(0x335EEAD4),
        Color(0x0E5EEAD4),
        Color(0x1338BDF8),
    ),
)

@Composable
fun ChannelCard(
    channel: Channel,
    onOpen: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
    requestFocusOnAttach: Boolean = false,
    onFocusedChanged: ((Boolean) -> Unit)? = null,
    overlay: Boolean = false,
) {
    var cardFocused by remember { mutableStateOf(false) }
    var menuFocused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val highlighted = cardFocused || menuFocused
    val shape = RoundedCornerShape(17.dp)
    val menuShape = RoundedCornerShape(9.dp)
    val context = LocalContext.current
    val logoUrl = rememberChannelImageUrl(channel, context.filesDir)
    var imageLoaded by remember(logoUrl) { mutableStateOf(false) }
    val isYouTubeThumbnail = YouTubeThumbnailResolver.isThumbnailUrl(logoUrl)
    val placeholder = painterResource(
        id = if (overlay) {
            R.drawable.ic_channel_placeholder_glyph
        } else {
            R.drawable.ic_channel_placeholder
        },
    )
    val tileShape = RoundedCornerShape(12.dp)
    val tileBackground = when {
        overlay && imageLoaded ->
            if (highlighted) OverlayTileLoadedFocused else OverlayTileLoaded
        overlay -> OverlayTileBackground
        else -> Color(0xFF07121D)
    }
    val meta = buildList {
        val flag = channel.flag.trim()
        if (flag.isNotEmpty()) add(flag)
        add(channel.catName.ifBlank { channel.countryName }.ifBlank { "Channel" })
    }.joinToString(" ")

    LaunchedEffect(requestFocusOnAttach) {
        if (requestFocusOnAttach) {
            repeat(8) {
                runCatching { focusRequester.requestFocus() }
                delay(100)
                if (cardFocused) return@LaunchedEffect
            }
        }
    }

    Column(
        modifier = modifier
            .focusRequester(focusRequester)
            .height(182.dp)
            .onFocusChanged {
                cardFocused = it.isFocused
                onFocusedChanged?.invoke(it.isFocused)
            }
            .graphicsLayer {
                val scale = if (highlighted) 1.028f else 1f
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .then(
                when {
                    !overlay -> Modifier.background(
                        if (highlighted) Color(0xFF102538) else PowerSurface,
                    )
                    highlighted -> Modifier.background(brush = OverlayFocusedCardBrush)
                    else -> Modifier.background(OverlayCardBackground)
                },
            )
            .border(
                width = if (highlighted) 2.dp else 1.dp,
                color = when {
                    highlighted -> PowerAccent
                    overlay -> OverlayCardBorder
                    else -> PowerBorder
                },
                shape = shape,
            )
            .clickable(
                role = Role.Button,
                onClickLabel = "Play ${channel.name}",
                onClick = onOpen,
            )
            .padding(12.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(tileShape)
                .background(tileBackground),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = logoUrl,
                contentDescription = null,
                placeholder = placeholder,
                error = placeholder,
                fallback = placeholder,
                onSuccess = { imageLoaded = true },
                onError = { imageLoaded = false },
                contentScale = if (isYouTubeThumbnail) ContentScale.Crop else ContentScale.Fit,
                filterQuality = FilterQuality.Medium,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (isYouTubeThumbnail) 0.dp else 7.dp),
            )
            if (channel.isFavorite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .size(23.dp)
                        .clip(CircleShape)
                        .background(Color(0xD90A1925)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "Favorite",
                        tint = PowerGold,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            if (channel.hd) {
                LabelBadge(
                    text = "HD",
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                )
            }
        }

        Spacer(Modifier.height(7.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = channel.name,
                color = if (overlay && highlighted) Color.White else PowerText,
                fontSize = 15.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = meta,
                color = if (overlay && highlighted) Color(0xFFC9F4ED) else PowerMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .onFocusChanged { menuFocused = it.isFocused }
                    .clip(menuShape)
                    .background(if (menuFocused) Color(0xFF1B4052) else Color.Transparent)
                    .then(
                        if (menuFocused) {
                            Modifier.border(1.dp, PowerAccent, menuShape)
                        } else {
                            Modifier
                        },
                    )
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Channel options",
                        onClick = onMenu,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Options for ${channel.name}",
                    tint = if (menuFocused) PowerAccent else PowerMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
