package com.kvrae.faraj.capture

import android.app.Activity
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
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.kvrae.faraj.MainActivity
import com.kvrae.faraj.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Screen capture for Android 7-10, where accessibility services can't take screenshots. */
class ScreenCaptureService : Service() {
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var thread: HandlerThread? = null

    private val lock = Any()
    private var latest: Image? = null // guarded by lock

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        showNotification()
        val data = intent?.let { IntentCompat.getParcelableExtra(it, EXTRA_DATA, Intent::class.java) }
        if (data == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (projection == null) start(data)
        return START_NOT_STICKY // the permission can't be reused after a restart
    }

    private fun start(data: Intent) {
        val mediaProjection = getSystemService(MediaProjectionManager::class.java)
            .getMediaProjection(Activity.RESULT_OK, data)
        if (mediaProjection == null) {
            stopSelf()
            return
        }
        val worker = HandlerThread("faraj-capture").apply { start() }
        val handler = Handler(worker.looper)
        thread = worker
        projection = mediaProjection
        mediaProjection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() = stopSelf()
        }, handler)

        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        getSystemService(WindowManager::class.java).defaultDisplay.getRealMetrics(metrics)
        val scale = minOf(1f, TARGET_SHORT_SIDE / minOf(metrics.widthPixels, metrics.heightPixels))
        val width = (metrics.widthPixels * scale).toInt()
        val height = (metrics.heightPixels * scale).toInt()

        val imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 3)
        reader = imageReader
        // Drain continuously: a full queue would leave us scanning outdated frames.
        imageReader.setOnImageAvailableListener({ source ->
            synchronized(lock) {
                if (reader == null) return@synchronized
                source.acquireLatestImage()?.let { image ->
                    latest?.close()
                    latest = image
                }
            }
        }, handler)
        display = mediaProjection.createVirtualDisplay(
            "faraj", width, height, metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, imageReader.surface, null, handler
        )
        _running.value = this
    }

    /** The newest frame, or null if the screen hasn't changed since the last call. */
    fun takeFrame(): Bitmap? = synchronized(lock) {
        val image = latest ?: return null
        latest = null
        image.use {
            val plane = it.planes[0]
            // Rows may be padded; the extra columns are cropped away.
            val padded = Bitmap.createBitmap(
                plane.rowStride / plane.pixelStride, it.height, Bitmap.Config.ARGB_8888
            )
            padded.copyPixelsFromBuffer(plane.buffer)
            if (padded.width == it.width) padded
            else Bitmap.createBitmap(padded, 0, 0, it.width, it.height)
        }
    }

    override fun onDestroy() {
        _running.value = null
        display?.release()
        synchronized(lock) {
            latest?.close()
            latest = null
            reader?.close()
            reader = null
        }
        projection?.stop()
        thread?.quitSafely()
        super.onDestroy()
    }

    private fun showNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(
                    CHANNEL, applicationContext.getString(R.string.protection_channel), NotificationManager.IMPORTANCE_LOW
                )
            )
        }
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_shield)
            .setContentTitle(applicationContext.getString(R.string.capture_notification))
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
        } else 0
        ServiceCompat.startForeground(this, 1, notification, type)
    }

    companion object {
        private const val EXTRA_DATA = "data"
        private const val CHANNEL = "protection"
        private const val TARGET_SHORT_SIDE = 540f

        private val _running = MutableStateFlow<ScreenCaptureService?>(null)
        val running: StateFlow<ScreenCaptureService?> = _running.asStateFlow()

        val isNeeded get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.R

        fun start(context: Context, permission: Intent) = ContextCompat.startForegroundService(
            context,
            Intent(context, ScreenCaptureService::class.java).putExtra(EXTRA_DATA, permission)
        )

        fun stop(context: Context) {
            context.stopService(Intent(context, ScreenCaptureService::class.java))
        }
    }
}
