package com.example.service

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer

private const val TAG = "MayaScreenShare"
private const val CHANNEL_ID = "maya_screen_share_channel"
private const val NOTIFICATION_ID = 4102

data class ScreenShareUiState(
    val active: Boolean = false,
    val width: Int = 0,
    val height: Int = 0,
    val latestFrame: Bitmap? = null,
    val statusText: String = "Touchless Screen Mirror Standby"
)

object ScreenShareBus {
    private val _state = MutableStateFlow(ScreenShareUiState())
    val state: StateFlow<ScreenShareUiState> = _state.asStateFlow()

    fun update(transform: (ScreenShareUiState) -> ScreenShareUiState) {
        _state.value = transform(_state.value)
    }
}

class MayaScreenShareService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastFrameCaptureMs = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopProjection()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                createNotificationChannel()
                val notif = buildNotification()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notif,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notif)
                }

                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val data: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_DATA)
                }

                if (resultCode == Activity.RESULT_OK && data != null) {
                    startProjection(resultCode, data)
                } else {
                    ScreenShareBus.update {
                        it.copy(active = false, statusText = "Screen share permission was not granted.")
                    }
                    stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startProjection(resultCode: Int, data: Intent) {
        try {
            val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val projection = mgr.getMediaProjection(resultCode, data)
            if (projection == null) {
                ScreenShareBus.update {
                    it.copy(active = false, statusText = "Unable to initialize MediaProjection.")
                }
                stopSelf()
                return
            }

            projection.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    stopProjection()
                    stopSelf()
                }
            }, mainHandler)

            val metrics = resources.displayMetrics
            val targetWidth = (metrics.widthPixels / 2).coerceIn(360, 720)
            val targetHeight = (metrics.heightPixels / 2).coerceIn(640, 1440)
            val density = metrics.densityDpi

            val reader = ImageReader.newInstance(targetWidth, targetHeight, PixelFormat.RGBA_8888, 2)
            reader.setOnImageAvailableListener({ r ->
                val now = System.currentTimeMillis()
                val img = r.acquireLatestImage() ?: return@setOnImageAvailableListener
                try {
                    if (now - lastFrameCaptureMs >= 450L) {
                        lastFrameCaptureMs = now
                        val plane = img.planes[0]
                        val buffer: ByteBuffer = plane.buffer
                        val pixelStride = plane.pixelStride
                        val rowStride = plane.rowStride
                        val rowPadding = rowStride - pixelStride * targetWidth
                        val bmp = Bitmap.createBitmap(
                            targetWidth + rowPadding / pixelStride,
                            targetHeight,
                            Bitmap.Config.ARGB_8888
                        )
                        bmp.copyPixelsFromBuffer(buffer)
                        val cropped = Bitmap.createBitmap(bmp, 0, 0, targetWidth, targetHeight)
                        if (cropped != bmp) bmp.recycle()
                        ScreenShareBus.update {
                            it.copy(
                                active = true,
                                width = targetWidth,
                                height = targetHeight,
                                latestFrame = cropped,
                                statusText = "Live Screen Feed Active (${targetWidth}x$targetHeight)"
                            )
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Frame capture skipped", e)
                } finally {
                    img.close()
                }
            }, mainHandler)

            val display = projection.createVirtualDisplay(
                "MayaTouchlessMirror",
                targetWidth,
                targetHeight,
                density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                mainHandler
            )

            mediaProjection = projection
            imageReader = reader
            virtualDisplay = display

            ScreenShareBus.update {
                it.copy(
                    active = true,
                    width = targetWidth,
                    height = targetHeight,
                    statusText = "Live Screen Feed Active (${targetWidth}x$targetHeight)"
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed starting screen projection", e)
            ScreenShareBus.update {
                it.copy(active = false, statusText = e.localizedMessage ?: "Screen share failed")
            }
            stopSelf()
        }
    }

    private fun stopProjection() {
        try {
            virtualDisplay?.release()
            imageReader?.close()
            mediaProjection?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping projection", e)
        } finally {
            virtualDisplay = null
            imageReader = null
            mediaProjection = null
            ScreenShareBus.update {
                ScreenShareUiState(active = false, statusText = "Touchless Screen Mirror Stopped")
            }
        }
    }

    override fun onDestroy() {
        stopProjection()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.screen_share_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.screen_share_notif_title))
            .setContentText(getString(R.string.screen_share_notif_body))
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_START = "com.example.action.SCREEN_SHARE_START"
        const val ACTION_STOP = "com.example.action.SCREEN_SHARE_STOP"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "projection_data"
    }
}
