package com.powerplayx.powertv.recording

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ScreenRecordingState(
    val isRecording: Boolean = false,
    val isStopping: Boolean = false,
    val channelName: String = "",
    val savedName: String? = null,
    val error: String? = null,
)

/**
 * Small bridge between the player UI and [ScreenRecordingService]. The
 * foreground service owns the MediaProjection/codecs; the UI only observes
 * this state for the record button and the blinking red indicator.
 */
object ScreenRecordingController {
    private val _state = MutableStateFlow(ScreenRecordingState())
    val state: StateFlow<ScreenRecordingState> = _state.asStateFlow()

    fun start(context: Context, resultCode: Int, resultData: Intent, channelName: String) {
        if (_state.value.isRecording || _state.value.isStopping) return
        val appContext = context.applicationContext
        val intent = Intent(appContext, ScreenRecordingService::class.java)
            .setAction(ScreenRecordingService.ACTION_START)
            .putExtra(ScreenRecordingService.EXTRA_RESULT_CODE, resultCode)
            .putExtra(ScreenRecordingService.EXTRA_RESULT_DATA, resultData)
            .putExtra(ScreenRecordingService.EXTRA_CHANNEL_NAME, channelName)
        ContextCompat.startForegroundService(appContext, intent)
    }

    fun stop(context: Context) {
        if (!_state.value.isRecording) return
        val appContext = context.applicationContext
        appContext.startService(
            Intent(appContext, ScreenRecordingService::class.java)
                .setAction(ScreenRecordingService.ACTION_STOP),
        )
    }

    internal fun update(transform: (ScreenRecordingState) -> ScreenRecordingState) {
        _state.update(transform)
    }
}
