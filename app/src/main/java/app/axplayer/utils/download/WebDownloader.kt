package app.axplayer.utils.download

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Environment
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class WebQuality {
  FullHd,
  Hd,
  Audio,
}

/**
 * Thin wrapper around the bundled yt-dlp engine.
 *
 * The engine (python + yt-dlp + ffmpeg) is extracted on first use, so every call is
 * guarded and errors are surfaced to the UI instead of crashing.
 */
object WebDownloader {
  private const val TAG = "WebDownloader"

  @Volatile private var ready = false

  fun init(context: Context): Boolean {
    if (ready) return true
    return runCatching {
        YoutubeDL.getInstance().init(context.applicationContext)
        ready = true
        true
      }
      .getOrElse {
        android.util.Log.w(TAG, "yt-dlp init failed", it)
        false
      }
  }

  fun isReady(): Boolean = ready

  fun destinationDir(context: Context): File {
    val dir =
      if (Environment.isExternalStorageManager()) {
        File(
          Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
          "AX Player",
        )
      } else {
        File(context.getExternalFilesDir(null), "downloads")
      }
    dir.mkdirs()
    return dir
  }

  suspend fun download(context: Context, url: String, quality: WebQuality): Result<File> =
    withContext(Dispatchers.IO) {
      runCatching {
        require(url.startsWith("http://") || url.startsWith("https://")) { "Not a link" }
        check(init(context)) { "Downloader engine failed to start" }
        val dir = destinationDir(context)
        val request = YoutubeDLRequest(url.trim())
        request.addOption("--no-playlist")
        request.addOption("--no-mtime")
        request.addOption("-o", dir.absolutePath + "/%(title).100s [%(id)s].%(ext)s")
        when (quality) {
          WebQuality.FullHd -> {
            request.addOption("-f", "bv*[height<=1080]+ba/b[height<=1080]/bv*+ba/b")
            request.addOption("--merge-output-format", "mp4")
          }
          WebQuality.Hd -> {
            request.addOption("-f", "bv*[height<=720]+ba/b[height<=720]/bv*+ba/b")
            request.addOption("--merge-output-format", "mp4")
          }
          WebQuality.Audio -> {
            request.addOption("-f", "ba[ext=m4a]/ba/b")
            request.addOption("-x")
            request.addOption("--audio-format", "m4a")
          }
        }
        val before = dir.listFiles()?.map { it.absolutePath }?.toSet().orEmpty()
        YoutubeDL.getInstance().execute(request)
        val files = dir.listFiles()?.toList().orEmpty()
        val newest =
          files
            .filter { it.isFile && it.absolutePath !in before }
            .maxByOrNull { it.lastModified() }
            ?: files.maxByOrNull { it.lastModified() }
            ?: error("Download finished but no file was found")
        MediaScannerConnection.scanFile(context, arrayOf(newest.absolutePath), null, null)
        newest
      }
    }
}
