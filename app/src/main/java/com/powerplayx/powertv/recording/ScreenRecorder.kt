package com.powerplayx.powertv.recording

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.projection.MediaProjection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/**
 * Mirrors the current display into an H.264 encoder and records the app's
 * audio playback into an AAC track. Video is capped at 1280 px wide. The
 * finished MP4 is written through MediaStore into DCIM/PowerTV on Android 10+.
 */
internal class ScreenRecorder(
    context: Context,
    private val projection: MediaProjection,
    private val channelName: String,
    private val onFinished: (Result<String>) -> Unit,
) {
    private val appContext = context.applicationContext
    private val stopRequested = AtomicBoolean(false)
    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            requestStop()
        }
    }

    fun start() {
        projection.registerCallback(projectionCallback, Handler(Looper.getMainLooper()))
        thread(name = "PowerTV-ScreenRecorder", start = true) {
            val result = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                Result.failure(IllegalStateException("Screen recording requires Android 10 or newer."))
            } else {
                runCatching { recordOnQPlus() }
            }
            runCatching { projection.unregisterCallback(projectionCallback) }
            runCatching { projection.stop() }
            onFinished(result)
        }
    }

    fun requestStop() {
        stopRequested.set(true)
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun recordOnQPlus(): String {
        val metrics = appContext.resources.displayMetrics
        val sourceWidth = metrics.widthPixels.coerceAtLeast(1)
        val sourceHeight = metrics.heightPixels.coerceAtLeast(1)
        val scale = minOf(1f, MAX_CAPTURE_WIDTH.toFloat() / sourceWidth)
        val width = even((sourceWidth * scale).toInt().coerceAtLeast(2))
        val height = even((sourceHeight * scale).toInt().coerceAtLeast(2))
        val density = metrics.densityDpi.coerceAtLeast(1)

        val displayName = buildDisplayName()
        val resolver = appContext.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_DCIM}/PowerTV")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        val uri: Uri = resolver.insert(
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
            values,
        ) ?: error("Could not create the recording file.")

        var pfd: ParcelFileDescriptor? = null
        var muxer: MediaMuxer? = null
        var videoCodec: MediaCodec? = null
        var videoSurface: android.view.Surface? = null
        var audio: AudioCapture? = null
        var virtualDisplay: VirtualDisplay? = null
        var muxerStarted = false
        var muxerStopped = false
        var completed = false
        try {
            pfd = resolver.openFileDescriptor(uri, "w")
                ?: error("Could not open the recording file.")
            muxer = MediaMuxer(
                pfd.fileDescriptor,
                MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4,
            )

            val video = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            videoCodec = video
            val videoEncoderFormat = MediaFormat.createVideoFormat(
                MediaFormat.MIMETYPE_VIDEO_AVC,
                width,
                height,
            ).apply {
                setInteger(
                    MediaFormat.KEY_COLOR_FORMAT,
                    MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface,
                )
                setInteger(MediaFormat.KEY_BIT_RATE, VIDEO_BITRATE)
                setInteger(MediaFormat.KEY_FRAME_RATE, VIDEO_FRAME_RATE)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            video.configure(videoEncoderFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val surface = video.createInputSurface()
            videoSurface = surface
            video.start()

            audio = createAudioCapture(projection)
            try {
                audio?.record?.startRecording()
                if (audio?.record?.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                    throw IllegalStateException("Audio playback capture did not start.")
                }
            } catch (_: Exception) {
                audio?.release()
                audio = null
            }
            if (audio == null) {
                throw IllegalStateException(
                    "Screen recording could not capture audio. " +
                        "Check microphone permission and try again.",
                )
            }

            virtualDisplay = projection.createVirtualDisplay(
                "PowerTVRecording",
                width,
                height,
                density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                surface,
                null,
                null,
            ) ?: error("Could not start screen mirroring.")

            val audioCodec = audio?.codec
            val audioRecord = audio?.record
            val pcm = ByteArray(AUDIO_PCM_BYTES)
            var audioFramesWritten = 0L
            var videoFormat: MediaFormat? = null
            var audioFormat: MediaFormat? = null
            var videoTrack = -1
            var audioTrack = -1
            var samplesWritten = 0
            var firstVideoPtsUs: Long? = null
            val pending = ArrayDeque<EncodedSample>()
            val videoInfo = MediaCodec.BufferInfo()
            val audioInfo = MediaCodec.BufferInfo()

            fun startMuxerIfReady() {
                if (muxerStarted) return
                val vFormat = videoFormat ?: return
                val aFormat = audioFormat
                if (audioCodec != null && aFormat == null) return
                val activeMuxer = muxer ?: return
                videoTrack = activeMuxer.addTrack(vFormat)
                if (audioCodec != null && aFormat != null) {
                    audioTrack = activeMuxer.addTrack(aFormat)
                }
                activeMuxer.start()
                muxerStarted = true
                while (pending.isNotEmpty()) {
                    val sample = pending.removeFirst()
                    val track = if (sample.audio) audioTrack else videoTrack
                    if (track >= 0) {
                        val info = MediaCodec.BufferInfo().apply {
                            set(0, sample.bytes.size, sample.presentationTimeUs, sample.flags)
                        }
                        activeMuxer.writeSampleData(track, ByteBuffer.wrap(sample.bytes), info)
                        samplesWritten += 1
                    }
                }
            }

            fun emitSample(
                bytes: ByteArray,
                info: MediaCodec.BufferInfo,
                isAudio: Boolean,
            ) {
                val normalizedPtsUs = if (isAudio) {
                    info.presentationTimeUs
                } else {
                    val first = firstVideoPtsUs
                    if (first == null) {
                        firstVideoPtsUs = info.presentationTimeUs
                        0L
                    } else {
                        (info.presentationTimeUs - first).coerceAtLeast(0L)
                    }
                }
                val sampleInfo = MediaCodec.BufferInfo().apply {
                    set(0, bytes.size, normalizedPtsUs, info.flags)
                }
                val activeMuxer = muxer
                val track = if (isAudio) audioTrack else videoTrack
                if (muxerStarted && activeMuxer != null && track >= 0) {
                    activeMuxer.writeSampleData(track, ByteBuffer.wrap(bytes), sampleInfo)
                    samplesWritten += 1
                } else {
                    pending.addLast(
                        EncodedSample(
                            bytes = bytes,
                            presentationTimeUs = normalizedPtsUs,
                            flags = info.flags,
                            audio = isAudio,
                        ),
                    )
                }
            }

            while (!stopRequested.get()) {
                var worked = false

                val videoIndex = video.dequeueOutputBuffer(videoInfo, 0)
                when {
                    videoIndex >= 0 -> {
                        worked = true
                        val output = video.getOutputBuffer(videoIndex)
                        if (output != null && videoInfo.size > 0) {
                            val configOnly =
                                (videoInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                            if (!configOnly) {
                                output.position(videoInfo.offset)
                                output.limit(videoInfo.offset + videoInfo.size)
                                val bytes = ByteArray(videoInfo.size)
                                output.get(bytes)
                                emitSample(bytes, videoInfo, isAudio = false)
                            }
                        }
                        video.releaseOutputBuffer(videoIndex, false)
                        startMuxerIfReady()
                    }

                    videoIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        worked = true
                        videoFormat = video.outputFormat
                        startMuxerIfReady()
                    }
                }

                if (audioRecord != null && audioCodec != null) {
                    val read = audioRecord.read(pcm, 0, pcm.size, AudioRecord.READ_NON_BLOCKING)
                    if (read > 0) {
                        worked = true
                        val inputIndex = audioCodec.dequeueInputBuffer(0)
                        if (inputIndex >= 0) {
                            val input = audioCodec.getInputBuffer(inputIndex)
                            if (input != null) {
                                input.clear()
                                input.put(pcm, 0, read)
                                val presentationTimeUs =
                                    audioFramesWritten * 1_000_000L / AUDIO_SAMPLE_RATE
                                audioCodec.queueInputBuffer(
                                    inputIndex,
                                    0,
                                    read,
                                    presentationTimeUs,
                                    0,
                                )
                                audioFramesWritten += read / (AUDIO_CHANNELS * 2)
                            } else {
                                audioCodec.queueInputBuffer(
                                    inputIndex,
                                    0,
                                    0,
                                    0,
                                    0,
                                )
                            }
                        }
                    }

                    val audioIndex = audioCodec.dequeueOutputBuffer(audioInfo, 0)
                    when {
                        audioIndex >= 0 -> {
                            worked = true
                            val output = audioCodec.getOutputBuffer(audioIndex)
                            if (output != null && audioInfo.size > 0) {
                                val configOnly =
                                    (audioInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                                if (!configOnly) {
                                    output.position(audioInfo.offset)
                                    output.limit(audioInfo.offset + audioInfo.size)
                                    val bytes = ByteArray(audioInfo.size)
                                    output.get(bytes)
                                    emitSample(bytes, audioInfo, isAudio = true)
                                }
                            }
                            audioCodec.releaseOutputBuffer(audioIndex, false)
                            startMuxerIfReady()
                        }

                        audioIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            worked = true
                            audioFormat = audioCodec.outputFormat
                            startMuxerIfReady()
                        }
                    }
                }

                if (!worked) {
                    try {
                        Thread.sleep(5)
                    } catch (_: InterruptedException) {
                        break
                    }
                }
            }

            if (!muxerStarted) {
                throw IllegalStateException("The recording was too short.")
            }
            muxer?.stop()
            muxerStopped = true
            val done = ContentValues().apply {
                put(MediaStore.Video.Media.IS_PENDING, 0)
            }
            if (resolver.update(uri, done, null, null) <= 0) {
                error("Could not publish the recording file.")
            }
            completed = true
            return displayName
        } finally {
            runCatching { virtualDisplay?.release() }
            runCatching { audio?.record?.stop() }
            runCatching { audio?.codec?.stop() }
            runCatching { audio?.codec?.release() }
            runCatching { audio?.record?.release() }
            runCatching { videoCodec?.stop() }
            runCatching { videoCodec?.release() }
            runCatching { videoSurface?.release() }
            if (muxer != null) {
                if (muxerStarted && !muxerStopped) runCatching { muxer.stop() }
                runCatching { muxer.release() }
            }
            runCatching { pfd?.close() }
            if (!completed) {
                runCatching { resolver.delete(uri, null, null) }
            }
        }
    }

    private fun even(value: Int): Int = if (value % 2 == 0) value else value - 1

    private fun buildDisplayName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safe = channelName.replace(Regex("[^A-Za-z0-9._-]+"), "_")
            .trim('_')
            .take(40)
            .ifBlank { "TV" }
        return "PowerTV_${safe}_$stamp.mp4"
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun createAudioCapture(mediaProjection: MediaProjection): AudioCapture? {
        val granted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return null
        val record: AudioRecord
        val codec: MediaCodec
        try {
            val captureConfig = AudioPlaybackCaptureConfiguration.Builder(mediaProjection)
                .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                .addMatchingUsage(AudioAttributes.USAGE_GAME)
                .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                .build()
            val minBuffer = AudioRecord.getMinBufferSize(
                AUDIO_SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_STEREO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).let { if (it > 0) it else 16_384 }
            record = AudioRecord.Builder()
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(AUDIO_SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_IN_STEREO)
                        .build(),
                )
                .setBufferSizeInBytes(maxOf(minBuffer * 2, AUDIO_PCM_BYTES * 4))
                .setAudioPlaybackCaptureConfig(captureConfig)
                .build()
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                record.release()
                return null
            }
            try {
                codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
                codec.configure(
                    MediaFormat.createAudioFormat(
                        MediaFormat.MIMETYPE_AUDIO_AAC,
                        AUDIO_SAMPLE_RATE,
                        AUDIO_CHANNELS,
                    ).apply {
                        setInteger(
                            MediaFormat.KEY_AAC_PROFILE,
                            MediaCodecInfo.CodecProfileLevel.AACObjectLC,
                        )
                        setInteger(MediaFormat.KEY_BIT_RATE, AUDIO_BITRATE)
                        setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, AUDIO_PCM_BYTES)
                    },
                    null,
                    null,
                    MediaCodec.CONFIGURE_FLAG_ENCODE,
                )
                codec.start()
            } catch (error: Exception) {
                record.release()
                throw error
            }
            return AudioCapture(record, codec)
        } catch (_: Exception) {
            return null
        }
    }

    private class AudioCapture(
        val record: AudioRecord,
        val codec: MediaCodec,
    ) {
        fun release() {
            runCatching { record.release() }
            runCatching { codec.release() }
        }
    }

    private data class EncodedSample(
        val bytes: ByteArray,
        val presentationTimeUs: Long,
        val flags: Int,
        val audio: Boolean,
    )

    private companion object {
        const val MAX_CAPTURE_WIDTH = 1280
        const val VIDEO_BITRATE = 5_000_000
        const val VIDEO_FRAME_RATE = 30
        const val AUDIO_SAMPLE_RATE = 44_100
        const val AUDIO_CHANNELS = 2
        const val AUDIO_BITRATE = 128_000
        const val AUDIO_PCM_BYTES = 4096
    }
}
