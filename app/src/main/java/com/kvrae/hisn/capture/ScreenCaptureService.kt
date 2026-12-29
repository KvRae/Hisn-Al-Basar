package com.kvrae.hisn.capture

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
import com.kvrae.hisn.MainActivity
import com.kvrae.hisn.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Screen capture for Android 7-10, where accessibility services can't take screenshots. Android only delivers
 * pictures between [resume] and [pause], so nothing is captured of apps that aren't checked.
 */
class ScreenCaptureService : Service() {
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var thread: HandlerThread? = null

    private val gate = FrameGate<Image>(::connect, ::disconnect)
    private var newReader: (() -> ImageReader)? = null
    private var reader: ImageReader? = null // guarded by the gate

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
        val worker = HandlerThread("hisn-capture").apply { start() }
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

        newReader = {
            ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 3).apply {
                // Drain continuously: a full queue would leave us scanning outdated frames.
                setOnImageAvailableListener({ source ->
                    gate.offer { if (source === reader) source.acquireLatestImage() else null }
                }, handler)
            }
        }
        // Without a surface, nothing is drawn yet.
        display = mediaProjection.createVirtualDisplay(
            "hisn", width, height, metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, null, null, handler
        )
        _running.value = this
    }

    /** Call while an app may be checked. Android then draws the whole screen anew, also if nothing on it moves. */
    fun resume() = gate.open()

    /** Call while nothing may be checked. The last frame is dropped, with the memory it was in. */
    fun pause() = gate.close()

    private fun connect() {
        val new = newReader?.invoke() ?: return
        reader = new
        display?.surface = new.surface
    }

    private fun disconnect() {
        display?.surface = null
        reader?.close()
        reader = null
    }

    /** The newest frame, or null if the screen hasn't changed since the last call. */
    suspend fun takeFrame(): Bitmap? = gate.take(FIRST_FRAME_MS) {
        val plane = it.planes[0]
        // Rows may be padded; the extra columns are cropped away.
        val padded = Bitmap.createBitmap(plane.rowStride / plane.pixelStride, it.height, Bitmap.Config.ARGB_8888)
        padded.copyPixelsFromBuffer(plane.buffer)
        if (padded.width == it.width) padded
        else Bitmap.createBitmap(padded, 0, 0, it.width, it.height).also { padded.recycle() }
    }

    override fun onDestroy() {
        _running.value = null
        gate.end()
        display?.release()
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
            .setSmallIcon(R.drawable.ic_hisn)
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

        /** Far longer than Android needs to draw the screen once. */
        private const val FIRST_FRAME_MS = 500L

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
