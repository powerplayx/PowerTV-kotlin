package com.powerplayx.powertv.playback

import androidx.media3.common.PlaybackException

/**
 * Bounded silent reconnection policy for direct streams. A live HLS endpoint
 * can rotate segment/playlist URLs or briefly drop the network; re-preparing
 * the same list usually recovers without bothering the viewer.
 */
object PlaybackRetryPolicy {
    const val STREAM_ENDED_CODE = -1000

    /** Total silent wait before a persistent failure is shown (~60 s). */
    val reconnectDelaysMs: LongArray = longArrayOf(1_000L, 2_000L, 4_000L, 8_000L, 15_000L, 30_000L)

    fun isTransientError(errorCode: Int?): Boolean = when (errorCode) {
        PlaybackException.ERROR_CODE_UNSPECIFIED,
        PlaybackException.ERROR_CODE_REMOTE_ERROR,
        PlaybackException.ERROR_CODE_TIMEOUT,
        PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW,
        PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
        PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE,
        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
        PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE,
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
        PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED,
        PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED,
        -> true

        else -> false
    }
}
