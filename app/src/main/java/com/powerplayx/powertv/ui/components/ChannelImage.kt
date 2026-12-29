package com.powerplayx.powertv.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.powerplayx.powertv.data.Channel
import com.powerplayx.powertv.playback.YouTubeThumbnailResolver
import com.powerplayx.powertv.util.LogoUrl
import java.io.File

/**
 * Resolves the channel image: an explicit logo/capture wins; otherwise a
 * YouTube video, Shorts, Clip or playlist stream supplies its YouTube
 * thumbnail. Clip/playlist lookups run asynchronously and keep the normal
 * placeholder visible until ready.
 */
@Composable
fun rememberChannelImageUrl(channel: Channel, localFilesDir: File): String? {
    val explicitLogo = remember(channel.logo, channel.logoRemote, localFilesDir) {
        LogoUrl.resolve(
            channel.logo.ifBlank { channel.logoRemote },
            localFilesDir = localFilesDir,
        )
    }
    val sourceKey = channel.url + "\u0000" +
        channel.streamUrls.joinToString("\u0000") + "\u0000" +
        channel.youtubeUrls.joinToString("\u0000")
    val immediate = remember(explicitLogo, sourceKey) {
        if (explicitLogo == null) YouTubeThumbnailResolver.immediate(channel) else null
    }
    val requestKey = explicitLogo.orEmpty() + "\u0000" + sourceKey
    var fallback by remember(requestKey) { mutableStateOf(immediate) }
    LaunchedEffect(requestKey) {
        fallback = if (explicitLogo == null && immediate == null) {
            YouTubeThumbnailResolver.resolve(channel)
        } else {
            immediate
        }
    }
    return explicitLogo ?: fallback
}
