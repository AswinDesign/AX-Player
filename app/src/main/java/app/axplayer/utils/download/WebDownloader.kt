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

  private val initLock = Any()

  @Volatile private var ready = false

  /** Last init failure, shown in the UI so a broken engine is diagnosable. */
  @Volatile
  var lastError: String? = null
    private set

  private const val PREFS = "ax_webdl"
  private const val KEY_UPDATED = "ytdlp_updated_at"
  private const val UPDATE_INTERVAL_MS = 12 * 60 * 60 * 1000L

  /** yt-dlp version string, shown so a stale extractor is visible. */
  @Volatile
  var engineVersion: String? = null
    private set

  fun init(context: Context): Boolean {
    if (ready) return true
    synchronized(initLock) {
      if (ready) return true
      val ctx = context.applicationContext
      return try {
        // Reflection keeps this working across youtubedl-android versions, whose
        // init() is either static (0.17.x) or instance based (0.18.x).
        callInit("com.yausername.youtubedl_android.YoutubeDL", ctx)
        runCatching { callInit("com.yausername.ffmpeg.FFmpeg", ctx) }
        lastError = null
        engineVersion = runCatching { YoutubeDL.getInstance().version(ctx) }.getOrNull()
        ready = true
        true
      } catch (t: Throwable) {
        lastError = describe(t)
        android.util.Log.e(TAG, "yt-dlp init failed", t)
        false
      }
    }
  }

  private fun callInit(className: String, context: Context) {
    val cls = Class.forName(className)
    val arg = Context::class.java
    runCatching { cls.getMethod("init", arg).invoke(null, context) }
      .getOrElse {
        val instance = cls.getMethod("getInstance").invoke(null)
        cls.getMethod("init", arg).invoke(instance, context)
      }
  }

  private fun describe(t: Throwable): String {
    val message = StringBuilder(t.javaClass.simpleName)
    t.message?.let { message.append(": ").append(it) }
    var cause = t.cause
    var depth = 0
    while (cause != null && depth < 2) {
      message.append(" / ").append(cause.javaClass.simpleName).append(": ").append(cause.message)
      cause = cause.cause
      depth++
    }
    return message.toString()
  }

  fun isReady(): Boolean = ready

  /**
   * YouTube changes constantly; the bundled yt-dlp goes stale and then answers
   * "Precondition check failed". Pull the newest extractor at most twice a day so
   * sites keep working without shipping a new APK.
   */
  private fun refreshExtractor(context: Context) {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val last = prefs.getLong(KEY_UPDATED, 0L)
    if (System.currentTimeMillis() - last < UPDATE_INTERVAL_MS) return
    runCatching { YoutubeDL.getInstance().updateYoutubeDL(context.applicationContext) }
      .onSuccess {
        prefs.edit().putLong(KEY_UPDATED, System.currentTimeMillis()).apply()
        engineVersion = runCatching { YoutubeDL.getInstance().version(context) }.getOrNull()
      }
      .onFailure { android.util.Log.w(TAG, "yt-dlp update failed", it) }
  }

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
      try {
        require(url.startsWith("http://") || url.startsWith("https://")) { "Not a link" }
        check(init(context)) { lastError ?: "Downloader engine failed to start" }
        refreshExtractor(context)
        val dir = destinationDir(context)
        val before = dir.listFiles()?.map { it.absolutePath }?.toSet().orEmpty()
        var failure: Throwable? = null
        for (extra in fallbackClients) {
          try {
            YoutubeDL.getInstance().execute(buildRequest(url.trim(), dir, quality, extra))
            failure = null
            break
          } catch (t: Throwable) {
            failure = t
            android.util.Log.w(TAG, "download attempt failed", t)
            if (!isSignInBlock(t)) break
          }
        }
        failure?.let { throw it }
        val files = dir.listFiles()?.toList().orEmpty()
        val newest =
          files
            .filter { it.isFile && it.absolutePath !in before }
            .maxByOrNull { it.lastModified() }
            ?: files.maxByOrNull { it.lastModified() }
            ?: error("Download finished but no file was found")
        MediaScannerConnection.scanFile(context, arrayOf(newest.absolutePath), null, null)
        Result.success(newest)
      } catch (t: Throwable) {
        Result.failure(t)
      }
    }

  /** Default first, then YouTube clients that often dodge the bot check. */
  private val fallbackClients =
    listOf(
      emptyList<String>(),
      listOf("--extractor-args", "youtube:player_client=tv"),
      listOf("--extractor-args", "youtube:player_client=web_safari"),
    )

  private fun isSignInBlock(t: Throwable): Boolean {
    val text = (t.message ?: "") + " " + (t.cause?.message ?: "")
    return text.contains("Precondition check failed", true) ||
      text.contains("Please sign in", true) ||
      text.contains("HTTP Error 400", true)
  }

  private fun buildRequest(
    url: String,
    dir: File,
    quality: WebQuality,
    extra: List<String>,
  ): YoutubeDLRequest {
    val request = YoutubeDLRequest(url)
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
    var index = 0
    while (index + 1 < extra.size) {
      request.addOption(extra[index], extra[index + 1])
      index += 2
    }
    return request
  }
}
