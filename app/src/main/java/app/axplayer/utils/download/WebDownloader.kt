package app.axplayer.utils.download

import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Environment
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext

enum class WebQuality {
  Uhd,
  FullHd,
  Hd,
  Audio,
}

enum class WebAudioFormat {
  M4a,
  Mp3,
}

/**
 * Thin wrapper around the bundled yt-dlp engine.
 *
 * The engine (python + yt-dlp + ffmpeg + quickjs) is extracted on first use, so every
 * call is guarded and errors are surfaced to the UI instead of crashing.
 */
object WebDownloader {
  private const val TAG = "WebDownloader"
  private const val PROCESS_ID = "ax-web-dl"
  private const val PREFS = "ax_webdl"
  private const val KEY_UPDATED = "ytdlp_updated_at"
  private const val UPDATE_INTERVAL_MS = 12 * 60 * 60 * 1000L
  private const val MIN_FREE_BYTES = 120L * 1024 * 1024

  private val initLock = Any()

  @Volatile private var ready = false

  /** Last init failure, shown in the UI so a broken engine is diagnosable. */
  @Volatile
  var lastError: String? = null
    private set

  /** yt-dlp version, observable so the screen updates after a self-update. */
  val engineVersion = MutableStateFlow<String?>(null)

  /** Result of the last automatic extractor refresh, shown under the version. */
  val updateNote = MutableStateFlow<String?>(null)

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
        engineVersion.value = runCatching { YoutubeDL.getInstance().version(ctx) }.getOrNull()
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

  /** yt-dlp's cookie jar, shared by every download. */
  fun cookiesFile(context: Context): File = File(context.filesDir, "cookies.txt")

  fun hasCookies(context: Context): Boolean = cookiesFile(context).length() > 0

  /** Copy a user-picked Netscape cookies.txt into app storage. */
  fun saveCookies(context: Context, uri: Uri): Result<Unit> = runCatching {
    context.contentResolver.openInputStream(uri).use { input ->
      requireNotNull(input) { "Could not read the cookies file" }
      cookiesFile(context).outputStream().use { output -> input.copyTo(output) }
    }
  }

  fun clearCookies(context: Context) {
    cookiesFile(context).delete()
  }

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
        engineVersion.value = runCatching { YoutubeDL.getInstance().version(context) }.getOrNull()
        updateNote.value = null
      }
      .onFailure {
        android.util.Log.w(TAG, "yt-dlp update failed", it)
        updateNote.value = "Engine update failed, using the installed version"
      }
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

  fun usesPublicStorage(): Boolean = Environment.isExternalStorageManager()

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

  suspend fun run(
    context: Context,
    url: String,
    quality: WebQuality,
    audioFormat: WebAudioFormat,
    playlist: Boolean,
    onProgress: (Float, Long, String?) -> Unit,
  ): Result<File> = withContext(Dispatchers.IO) {
    try {
      require(url.startsWith("http://") || url.startsWith("https://")) { "Not a link" }
      check(init(context)) { lastError ?: "Downloader engine failed to start" }
      refreshExtractor(context)
      val dir = destinationDir(context)
      require(dir.usableSpace > MIN_FREE_BYTES) { "Not enough free space in " + dir.absolutePath }
      val before = dir.listFiles()?.map { it.absolutePath }?.toSet().orEmpty()
      var failure: Throwable? = null
      for (extra in fallbackClients) {
        try {
          val request = buildRequest(context, url.trim(), dir, quality, audioFormat, playlist, extra)
          YoutubeDL.getInstance().execute(request, PROCESS_ID) { progress, eta, line ->
            onProgress(progress, eta, line)
          }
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
          .filter { it.isFile }
          .filter { it.absolutePath !in before || playlist }
          .maxByOrNull { it.lastModified() }
          ?: files.maxByOrNull { it.lastModified() }
          ?: error("Download finished but no file was found")
      MediaScannerConnection.scanFile(context, arrayOf(newest.absolutePath), null, null)
      Result.success(newest)
    } catch (t: Throwable) {
      if (t is kotlinx.coroutines.CancellationException) throw t
      Result.failure(t)
    }
  }

  fun cancel() {
    runCatching { YoutubeDL.getInstance().destroyProcessById(PROCESS_ID) }
  }

  private fun buildRequest(
    context: Context,
    url: String,
    dir: File,
    quality: WebQuality,
    audioFormat: WebAudioFormat,
    playlist: Boolean,
    extra: List<String>,
  ): YoutubeDLRequest {
    val request = YoutubeDLRequest(url)
    if (playlist) {
      request.addOption("--yes-playlist")
      request.addOption("-o", dir.absolutePath + "/%(playlist_title,playlist).80s/%(playlist_index)02d - %(title).100s [%(id)s].%(ext)s")
    } else {
      request.addOption("--no-playlist")
      request.addOption("-o", dir.absolutePath + "/%(title).100s [%(id)s].%(ext)s")
    }
    request.addOption("--no-mtime")
    val cookies = cookiesFile(context)
    if (cookies.length() > 0) request.addOption("--cookies", cookies.absolutePath)
    when (quality) {
      WebQuality.Uhd -> {
        request.addOption("-f", "bv*[height<=2160]+ba/b[height<=2160]/bv*+ba/b")
        request.addOption("--merge-output-format", "mp4")
      }
      WebQuality.FullHd -> {
        request.addOption("-f", "bv*[height<=1080]+ba/b[height<=1080]/bv*+ba/b")
        request.addOption("--merge-output-format", "mp4")
      }
      WebQuality.Hd -> {
        request.addOption("-f", "bv*[height<=720]+ba/b[height<=720]/bv*+ba/b")
        request.addOption("--merge-output-format", "mp4")
      }
      WebQuality.Audio -> {
        when (audioFormat) {
          WebAudioFormat.M4a -> {
            request.addOption("-f", "ba[ext=m4a]/ba/b")
            request.addOption("-x")
            request.addOption("--audio-format", "m4a")
          }
          WebAudioFormat.Mp3 -> {
            request.addOption("-f", "ba/b")
            request.addOption("-x")
            request.addOption("--audio-format", "mp3")
            request.addOption("--audio-quality", "0")
          }
        }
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