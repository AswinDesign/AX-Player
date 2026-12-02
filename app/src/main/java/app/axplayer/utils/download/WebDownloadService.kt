package app.axplayer.utils.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import app.axplayer.MainActivity
import app.axplayer.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Keeps a web download alive (and visible) while the user is elsewhere in the app. */
class WebDownloadService : Service() {
  companion object {
    const val ACTION_START = "app.axplayer.webdl.START"
    const val ACTION_CANCEL = "app.axplayer.webdl.CANCEL"
    const val EXTRA_URL = "url"
    const val EXTRA_IMAGE = "image"
    const val EXTRA_HEIGHT = "height"
    const val EXTRA_AUDIO = "audio"
    const val EXTRA_PLAYLIST = "playlist"
    const val EXTRA_TRIM_START = "trim_start"
    const val EXTRA_TRIM_END = "trim_end"
    const val EXTRA_TITLE = "title"

    private const val CHANNEL_ID = "web_downloads"
    private const val NOTIFICATION_ID = 41
  }

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var job: Job? = null
  private var lastNotificationAt = 0L

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    createChannel()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_CANCEL -> {
        job?.cancel()
        WebDownloader.cancel()
        WebDownloadController.failed("Cancelled")
        finish()
        return START_NOT_STICKY
      }
      ACTION_START -> {
        val url = intent.getStringExtra(EXTRA_URL)
        if (url.isNullOrBlank()) {
          finish()
          return START_NOT_STICKY
        }
        val image = intent.getBooleanExtra(EXTRA_IMAGE, false)
        val height = intent.getIntExtra(EXTRA_HEIGHT, 0)
        val audio =
          intent.getStringExtra(EXTRA_AUDIO)?.let { name ->
            runCatching { WebAudioFormat.valueOf(name) }.getOrNull()
          }
        val playlist = intent.getBooleanExtra(EXTRA_PLAYLIST, false)
        val trimStart = intent.getLongExtra(EXTRA_TRIM_START, -1L).takeIf { it >= 0 }
        val trimEnd = intent.getLongExtra(EXTRA_TRIM_END, -1L).takeIf { it >= 0 }
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        startForegroundCompat(buildProgressNotification(0f, null))
        job?.cancel()
        job =
          scope.launch {
            val result =
              WebDownloader.run(
                this@WebDownloadService,
                url,
                image,
                height,
                audio,
                playlist,
                trimStart,
                trimEnd,
              ) { percent, eta, line ->
                WebDownloadController.progress(percent, eta, line)
                val now = System.currentTimeMillis()
                if (now - lastNotificationAt > 700L) {
                  lastNotificationAt = now
                  notify(buildProgressNotification(percent, line))
                }
              }
            result
              .onSuccess { file ->
                WebDownloadController.done(file, image)
                WebDownloadHistory.add(
                  this@WebDownloadService,
                  WebDownloadHistory.Entry(
                    title = title.ifBlank { file.name },
                    path = file.absolutePath,
                    size = file.length(),
                    time = System.currentTimeMillis(),
                    image = image,
                    url = url,
                  ),
                )
                notify(buildDoneNotification(file.name))
                finish()
              }
              .onFailure { error ->
                val message = error.message ?: error.javaClass.simpleName
                if (message != "Cancelled") WebDownloadController.failed(message)
                notify(buildFailedNotification(message))
                finish()
              }
          }
        return START_NOT_STICKY
      }
    }
    return START_NOT_STICKY
  }

  private fun finish() {
    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    stopSelf()
  }

  private fun startForegroundCompat(notification: Notification) {
    val type =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
      } else {
        0
      }
    ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
  }

  private fun notify(notification: Notification) {
    ContextCompat.getSystemService(this, NotificationManager::class.java)?.notify(NOTIFICATION_ID, notification)
  }

  private fun buildProgressNotification(percent: Float, line: String?): Notification {
    val progress = percent.toInt().coerceIn(0, 100)
    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(android.R.drawable.stat_sys_download)
      .setContentTitle(getString(R.string.web_dl_busy))
      .setContentText(line?.take(120))
      .setProgress(100, progress, percent <= 0f)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setContentIntent(openApp())
      .addAction(0, getString(R.string.web_dl_cancel), cancelIntent())
      .build()
  }

  private fun buildDoneNotification(name: String): Notification =
    NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(android.R.drawable.stat_sys_download_done)
      .setContentTitle(getString(R.string.web_dl_done))
      .setContentText(name)
      .setAutoCancel(true)
      .setContentIntent(openApp())
      .build()

  private fun buildFailedNotification(message: String): Notification =
    NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(android.R.drawable.stat_sys_warning)
      .setContentTitle(getString(R.string.web_dl_failed))
      .setContentText(message.take(140))
      .setAutoCancel(true)
      .setContentIntent(openApp())
      .build()

  private fun openApp(): PendingIntent {
    val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
    return PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
  }

  private fun cancelIntent(): PendingIntent {
    val intent = Intent(this, WebDownloadService::class.java).setAction(ACTION_CANCEL)
    return PendingIntent.getService(this, 1, intent, PendingIntent.FLAG_IMMUTABLE)
  }

  private fun createChannel() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val channel =
      NotificationChannel(CHANNEL_ID, getString(R.string.web_dl_channel), NotificationManager.IMPORTANCE_LOW)
    channel.description = getString(R.string.web_dl_channel_desc)
    ContextCompat.getSystemService(this, NotificationManager::class.java)?.createNotificationChannel(channel)
  }

  override fun onDestroy() {
    scope.cancel()
    super.onDestroy()
  }
}