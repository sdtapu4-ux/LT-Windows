package com.example.screenrecorder

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.core.MediaUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Policy-compliant foreground service for user-consented MediaProjection screen recording.
 * Always displays a persistent recording notification and releases all resources cleanly on stop.
 */
class ScreenRecordService : Service() {
    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopCapture()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val data: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION") intent.getParcelableExtra(EXTRA_DATA)
                }
                val width = intent.getIntExtra(EXTRA_WIDTH, 720)
                val height = intent.getIntExtra(EXTRA_HEIGHT, 1280)
                val fps = intent.getIntExtra(EXTRA_FPS, 30)
                val recordMic = intent.getBooleanExtra(EXTRA_MIC, false)

                val notif = buildNotification()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
                } else {
                    startForeground(NOTIF_ID, notif)
                }

                if (resultCode == Activity.RESULT_OK && data != null) {
                    startCapture(resultCode, data, width, height, fps, recordMic)
                } else {
                    stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startCapture(resultCode: Int, data: Intent, width: Int, height: Int, fps: Int, recordMic: Boolean) {
        runCatching {
            val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = mpm.getMediaProjection(resultCode, data)?.also { mp ->
                mp.registerCallback(object : MediaProjection.Callback() {
                    override fun onStop() {
                        stopCapture()
                        stopSelf()
                    }
                }, null)
            }
            val file = File(MediaUtils.ltRootDir(this, "ScreenRecords"), "LT_Screen_${System.currentTimeMillis()}.mp4")
            outputFile = file
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(this) else @Suppress("DEPRECATION") MediaRecorder()
            if (recordMic) mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            if (recordMic) mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setVideoEncodingBitRate(4_000_000)
            mr.setVideoFrameRate(fps.coerceIn(15, 60))
            mr.setVideoSize(width, height)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            val dpi = resources.displayMetrics.densityDpi
            virtualDisplay = projection?.createVirtualDisplay(
                "LT_ScreenRecord",
                width,
                height,
                dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                mr.surface,
                null,
                null,
            )
            mr.start()
            recorder = mr
            _state.value = ScreenRecordState(isRecording = true, startedAtMillis = System.currentTimeMillis(), statusText = "Recording active")
        }.onFailure { err ->
            _state.value = ScreenRecordState(isRecording = false, statusText = "Error: ${err.localizedMessage ?: "Failed to start"}")
            stopCapture()
            stopSelf()
        }
    }

    private fun stopCapture() {
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { projection?.stop() }
        projection = null
        val saved = outputFile?.takeIf { it.exists() && it.length() > 0 }
        _state.value = ScreenRecordState(
            isRecording = false,
            lastOutputPath = saved?.absolutePath ?: _state.value.lastOutputPath,
            statusText = if (saved != null) "Saved ${saved.name}" else "Idle",
        )
        outputFile = null
    }

    override fun onDestroy() {
        stopCapture()
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "LT Screen Recorder", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val stopIntent = Intent(this, ScreenRecordService::class.java).apply { action = ACTION_STOP }
        val stopPending = PendingIntent.getService(
            this,
            0,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.presence_video_online)
            .setContentTitle("LT Screen Recorder")
            .setContentText("Recording your screen — tap Stop when finished")
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stopPending)
            .build()
    }

    companion object {
        const val ACTION_START = "com.example.screenrecorder.START"
        const val ACTION_STOP = "com.example.screenrecorder.STOP"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "data"
        const val EXTRA_WIDTH = "width"
        const val EXTRA_HEIGHT = "height"
        const val EXTRA_FPS = "fps"
        const val EXTRA_MIC = "mic"
        private const val CHANNEL_ID = "lt_screen_record_channel"
        private const val NOTIF_ID = 4209

        data class ScreenRecordState(
            val isRecording: Boolean = false,
            val startedAtMillis: Long = 0L,
            val lastOutputPath: String? = null,
            val statusText: String = "Ready",
        )

        private val _state = MutableStateFlow(ScreenRecordState())
        val state: StateFlow<ScreenRecordState> = _state.asStateFlow()
    }
}
