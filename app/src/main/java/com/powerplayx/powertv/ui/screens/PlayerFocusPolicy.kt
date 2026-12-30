package com.powerplayx.powertv.ui.screens

internal const val DIRECT_CONTROLS_AUTO_HIDE_MS = 5_500L
internal const val YOUTUBE_CONTROLS_AUTO_HIDE_MS = 6_500L

/**
 * Direct video channels open with the bottom toolbar's Select channel button
 * focused. Radio keeps focus on its stage so D-pad Up/Down can change the
 * visualizer, and reconnect/retry passes return focus to the playback surface.
 */
internal fun shouldFocusChannelSelectInitially(
    isAudioOnly: Boolean,
    retryTick: Int,
): Boolean = !isAudioOnly && retryTick == 0

/**
 * Direct-playback controls hide after the idle timeout while video is playing.
 * A focused toolbar button (including the default Select channel button) does
 * not suspend this timer; moving focus restarts it through the effect keys.
 */
internal fun directAutoHideDelayMs(isPlaying: Boolean): Long? =
    if (isPlaying) DIRECT_CONTROLS_AUTO_HIDE_MS else null
