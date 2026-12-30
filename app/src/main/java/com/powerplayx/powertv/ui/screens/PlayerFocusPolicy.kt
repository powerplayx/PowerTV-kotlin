package com.powerplayx.powertv.ui.screens

/**
 * Direct video channels open with the bottom toolbar's Select channel button
 * focused. Radio keeps focus on its stage so D-pad Up/Down can change the
 * visualizer, and reconnect/retry passes return focus to the playback surface.
 */
internal fun shouldFocusChannelSelectInitially(
    isAudioOnly: Boolean,
    retryTick: Int,
): Boolean = !isAudioOnly && retryTick == 0
