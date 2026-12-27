package com.powerplayx.powertv.recording

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.powerplayx.powertv.MainActivity
import com.powerplayx.powertv.R

/**
 * Foreground owner of the MediaProjection screen recording. Keeping the
 * projection and codecs here means recomposition of the player does not
 * interrupt a clip; leaving the player/backgrounding sends ACTION_STOP.
 */
class ScreenRecordingService : Service() {
    private var recorder: ScreenRecorder? = null
    private var foregroundStarted = false
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> handleStart(intent)
            ACTION_STOP -> handleStop()
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun handleStart(intent: Intent) {
        if (recorder != null) return
        val channelName = intent.getStringExtra(EXTRA_CHANNEL_NAME).orEmpty().trim()
        startRecordingForeground(channelName)

        val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
        val resultData = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_RESULT_DATA)
        }
        if (resultCode != Activity.RESULT_OK || resultData == null) {
            finishWithoutRecording()
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            failAndStop("Screen recording requires Android 10 or newer.")
            return
        }
        try {
            val projectionManager = getSystemService(MediaProjectionManager::class.java)
                ?: error("Screen projection is unavailable on this device.")
            val projection = projectionManager.getMediaProjection(resultCode, resultData)
                ?: error("Screen projection permission was not granted.")
            val active = ScreenRecorder(
                context = this,
                projection = projection,
                channelName = channelName,
                onFinished = { result -> mainHandler.post { handleRecorderFinished(result) } },
            )
            recorder = active
            ScreenRecordingController.update {
                ScreenRecordingState(isRecording = true, channelName = channelName)
            }
            active.start()
        } catch (error: Exception) {
            recorder = null
            failAndStop(friendly(error))
        }
    }

    private fun handleStop() {
        val active = recorder
        if (active == null) {
            finishForeground()
            stopSelf()
            return
        }
        ScreenRecordingController.update {
            it.copy(isRecording = false, isStopping = true)
        }
        active.requestStop()
    }

    private fun handleRecorderFinished(result: Result<String>) {
        if (recorder == null) return
        recorder = null
        result.onSuccess { savedName ->
            ScreenRecordingController.update {
                it.copy(
                    isRecording = false,
                    isStopping = false,
                    savedName = savedName,
                    error = null,
                )
            }
            Toast.makeText(
                this,
                "Recording saved to DCIM/PowerTV/$savedName",
                Toast.LENGTH_LONG,
            ).show()
        }.onFailure { error ->
            ScreenRecordingController.update {
                it.copy(
                    isRecording = false,
                    isStopping = false,
                    error = friendly(error),
                )
            }
            Toast.makeText(
                this,
                "Recording failed: ${friendly(error)}",
                Toast.LENGTH_LONG,
            ).show()
        }
        finishForeground()
        stopSelf()
    }

    private fun failAndStop(message: String) {
        ScreenRecordingController.update {
            ScreenRecordingState(error = message)
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        finishForeground()
        stopSelf()
    }

    private fun finishWithoutRecording() {
        ScreenRecordingController.update { ScreenRecordingState() }
        finishForeground()
        stopSelf()
    }

    private fun startRecordingForeground(channelName: String) {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val label = channelName.ifBlank { "TV" }
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_record)
            .setContentTitle("Recording $label")
            .setContentText("Press Back in the player to stop. Saving to DCIM/PowerTV.")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openApp)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        foregroundStarted = true
    }

    private fun finishForeground() {
        if (!foregroundStarted) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        foregroundStarted = false
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Screen recording",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Shown while a TV clip is being recorded"
            },
        )
    }

    private fun friendly(error: Throwable): String =
        error.message?.takeIf { it.isNotBlank() } ?: error.javaClass.simpleName

    override fun onDestroy() {
        recorder?.let { active ->
            ScreenRecordingController.update {
                it.copy(isRecording = false, isStopping = true)
            }
            active.requestStop()
        }
        recorder = null
        finishForeground()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.powerplayx.powertv.action.START_SCREEN_RECORDING"
        const val ACTION_STOP = "com.powerplayx.powertv.action.STOP_SCREEN_RECORDING"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        const val EXTRA_CHANNEL_NAME = "channel_name"
        private const val CHANNEL_ID = "powertv_screen_recording"
        private const val NOTIFICATION_ID = 2601
    }
}
