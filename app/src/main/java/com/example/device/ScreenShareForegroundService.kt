package com.example.device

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
import android.os.HandlerThread
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import java.io.ByteArrayOutputStream

private const val SCREEN_SHARE_TAG = "ScreenShareService"
private const val CHANNEL_ID = "ducky_screen_share_channel"
private const val NOTIF_ID = 8731

object ScreenShareHolder {
    @Volatile
    var pendingResultCode: Int? = null

    @Volatile
    var pendingResultData: Intent? = null

    @Volatile
    var onFrameCaptured: ((ByteArray) -> Unit)? = null

    @Volatile
    var onServiceStopped: (() -> Unit)? = null
}

class ScreenShareForegroundService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var handlerThread: HandlerThread? = null
    private var lastFrameSentMs: Long = 0L

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            Log.d(SCREEN_SHARE_TAG, "MediaProjection stopped by system/user")
            stopProjectionAndSelf()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopProjectionAndSelf()
            return START_NOT_STICKY
        }

        ensureNotificationChannel()
        val notif = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIF_ID,
                notif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIF_ID, notif)
        }

        val resultCode = ScreenShareHolder.pendingResultCode
        val resultData = ScreenShareHolder.pendingResultData
        ScreenShareHolder.pendingResultCode = null
        ScreenShareHolder.pendingResultData = null

        if (resultCode == null || resultData == null) {
            Log.w(SCREEN_SHARE_TAG, "Missing MediaProjection result token")
            stopProjectionAndSelf()
            return START_NOT_STICKY
        }

        try {
            startProjection(resultCode, resultData)
        } catch (e: Exception) {
            Log.e(SCREEN_SHARE_TAG, "Failed to start MediaProjection", e)
            stopProjectionAndSelf()
        }
        return START_NOT_STICKY
    }

    private fun startProjection(resultCode: Int, resultData: Intent) {
        cleanupCapture()
        val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val projection = mgr.getMediaProjection(resultCode, resultData)
        if (projection == null) {
            stopProjectionAndSelf()
            return
        }
        mediaProjection = projection

        val thread = HandlerThread("DuckyScreenCapture").apply { start() }
        handlerThread = thread
        val handler = Handler(thread.looper)

        // Register callback before creating VirtualDisplay (required on Android 14+)
        projection.registerCallback(projectionCallback, handler)

        val metrics = resources.displayMetrics
        val srcWidth = metrics.widthPixels.coerceAtLeast(360)
        val srcHeight = metrics.heightPixels.coerceAtLeast(640)
        val maxSide = 720
        val scale = if (srcWidth > maxSide) maxSide.toFloat() / srcWidth else 1f
        val capWidth = ((srcWidth * scale).toInt() / 2 * 2).coerceAtLeast(360)
        val capHeight = ((srcHeight * scale).toInt() / 2 * 2).coerceAtLeast(480)
        val dpi = metrics.densityDpi.coerceAtLeast(160)

        val reader = ImageReader.newInstance(capWidth, capHeight, PixelFormat.RGBA_8888, 2)
        imageReader = reader

        reader.setOnImageAvailableListener({ ir ->
            val img = try {
                ir.acquireLatestImage()
            } catch (_: Exception) {
                null
            } ?: return@setOnImageAvailableListener

            try {
                val now = System.currentTimeMillis()
                if (now - lastFrameSentMs < 120L) {
                    return@setOnImageAvailableListener
                }
                lastFrameSentMs = now

                val plane = img.planes.firstOrNull() ?: return@setOnImageAvailableListener
                val buffer = plane.buffer
                val pixelStride = plane.pixelStride
                val rowStride = plane.rowStride
                val rowPadding = rowStride - pixelStride * capWidth
                val bmpWidth = capWidth + (if (pixelStride > 0) rowPadding / pixelStride else 0)
                val fullBmp = Bitmap.createBitmap(bmpWidth.coerceAtLeast(capWidth), capHeight, Bitmap.Config.ARGB_8888)
                fullBmp.copyPixelsFromBuffer(buffer)
                val cropped = if (fullBmp.width != capWidth) {
                    Bitmap.createBitmap(fullBmp, 0, 0, capWidth, capHeight).also {
                        fullBmp.recycle()
                    }
                } else {
                    fullBmp
                }
                val baos = ByteArrayOutputStream()
                cropped.compress(Bitmap.CompressFormat.JPEG, 65, baos)
                cropped.recycle()
                ScreenShareHolder.onFrameCaptured?.invoke(baos.toByteArray())
            } catch (e: Exception) {
                Log.w(SCREEN_SHARE_TAG, "Frame capture error", e)
            } finally {
                img.close()
            }
        }, handler)

        virtualDisplay = projection.createVirtualDisplay(
            "DuckyPortalScreenCast",
            capWidth,
            capHeight,
            dpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            handler
        )
    }

    private fun stopProjectionAndSelf() {
        cleanupCapture()
        ScreenShareHolder.onServiceStopped?.invoke()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun cleanupCapture() {
        try { virtualDisplay?.release() } catch (_: Exception) {}
        virtualDisplay = null
        try { imageReader?.close() } catch (_: Exception) {}
        imageReader = null
        try {
            mediaProjection?.unregisterCallback(projectionCallback)
            mediaProjection?.stop()
        } catch (_: Exception) {}
        mediaProjection = null
        try { handlerThread?.quitSafely() } catch (_: Exception) {}
        handlerThread = null
    }

    override fun onDestroy() {
        super.onDestroy()
        cleanupCapture()
        ScreenShareHolder.onServiceStopped?.invoke()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Показ экрана на веб-портал",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Активно только во время демонстрации экрана по вашей инициативе"
            }
            mgr.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, ScreenShareForegroundService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("DuckyScript Studio • Показ экрана")
            .setContentText("Экран передаётся на ваш локальный веб-портал")
            .setSmallIcon(android.R.drawable.ic_menu_share)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Остановить", stopIntent)
            .build()
    }

    companion object {
        const val ACTION_STOP = "com.example.device.STOP_SCREEN_SHARE"

        fun stop(context: Context) {
            context.stopService(Intent(context, ScreenShareForegroundService::class.java))
        }
    }
}
