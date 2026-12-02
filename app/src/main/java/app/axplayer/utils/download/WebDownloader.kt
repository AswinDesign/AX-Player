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
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

enum class WebAudioFormat {
  M4a,
  Mp3,
}

/** What the info probe learned about a pasted link. */
data class WebInfo(
  val title: String,
  val uploader: String?,
  val durationSeconds: Long,
  val heights: List<Int>,
  val image: Boolean,
)

/**
 * Thin wrapper around the bundled yt-dlp engine.
 *
 * The engine (python + yt-dlp + ffmpeg + quickjs) is extracted on first use, so every
 * call is guarded and errors are surfaced to the UI instead of crashing.
 */
object WebDownloader {
  private const val TAG = "WebDownloader"
  private const val PROCESS_ID = "ax-web-dl"
  private const val INFO_ID = "ax-web-info"
  private const val PREFS = "ax_webdl"
  private const val KEY_UPDATED = "ytdlp_updated_at"
  private const val UPDATE_INTERVAL_MS = 12 * 60 * 60 * 1000L
  private const val MIN_FREE_BYTES = 120L * 1024 * 1024
  private const val UA =
    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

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

  /** yt-dlp cookie jar, shared by every download. */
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

  /** Direct image links skips yt-dlp entirely. */
  fun looksLikeImage(url: String): Boolean {
    val clean = url.substringBefore("?").lowercase()
    return clean.endsWith(".jpg") ||
      clean.endsWith(".jpeg") ||
      clean.endsWith(".png") ||
      clean.endsWith(".webp") ||
      clean.endsWith(".gif") ||
      clean.endsWith(".bmp")
  }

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

  /** Read title / duration / available heights before downloading. */
  suspend fun fetchInfo(context: Context, url: String): Result<WebInfo> =
    withContext(Dispatchers.IO) {
      try {
        require(url.startsWith("http://") || url.startsWith("https://")) { "Not a link" }
        if (looksLikeImage(url)) {
          return@withContext Result.success(
            WebInfo(title = url.substringAfterLast("/").substringBefore("?"), uploader = null,
              durationSeconds = 0, heights = emptyList(), image = true)
          )
        }
        check(init(context)) { lastError ?: "Downloader engine failed to start" }
        val request = YoutubeDLRequest(url)
        request.addOption("--dump-single-json")
        request.addOption("--no-playlist")
        request.addOption("--no-warnings")
        request.addOption("--socket-timeout", "20")
        val cookies = cookiesFile(context)
        if (cookies.length() > 0) request.addOption("--cookies", cookies.absolutePath)
        val response = YoutubeDL.getInstance().execute(request, INFO_ID)
        val json = response.out.trim()
        val start = json.indexOf('{')
        require(start >= 0 && json.length > start) { "The site returned no media info" }
        val obj = JSONObject(json.substring(start))
        val formats = obj.optJSONArray("formats")
        val heights = sortedSetOf<Int>()
        if (formats != null) {
          for (i in 0 until formats.length()) {
            val h = formats.optJSONObject(i)?.optInt("height", 0) ?: 0
            if (h > 0) heights.add(h)
          }
        }
        val ext = obj.optString("ext", "")
        val image = heights.isEmpty() &&
          (ext in setOf("jpg", "jpeg", "png", "webp", "gif") || obj.optString("vcodec", "x") == "none")
        Result.success(
          WebInfo(
            title = obj.optString("title", "Media"),
            uploader = obj.optString("uploader", obj.optString("channel", "")).ifBlank { null },
            durationSeconds = obj.optLong("duration", 0L),
            heights = heights.sortedDescending(),
            image = image,
          )
        )
      } catch (t: Throwable) {
        if (t is kotlinx.coroutines.CancellationException) throw t
        Result.failure(t)
      }
    }
  private fun appendOptions(request: YoutubeDLRequest, options: List<String>) {
    var index = 0
    while (index + 1 < options.size) {
      request.addOption(options[index], options[index + 1])
      index += 2
    }
  }

  /**
   * Download one link. [height] picks the video ceiling (0 = best), [audioFormat] switches to
   * audio-only extraction, [trimStart]/[trimEnd] are seconds for a partial clip.
   */
  suspend fun run(
    context: Context,
    url: String,
    image: Boolean,
    height: Int,
    audioFormat: WebAudioFormat?,
    playlist: Boolean,
    trimStart: Long?,
    trimEnd: Long?,
    onProgress: (Float, Long, String?) -> Unit,
  ): Result<File> = withContext(Dispatchers.IO) {
    try {
      require(url.startsWith("http://") || url.startsWith("https://")) { "Not a link" }
      if (image || looksLikeImage(url)) {
        return@withContext downloadImage(context, url, onProgress)
      }
      check(init(context)) { lastError ?: "Downloader engine failed to start" }
      refreshExtractor(context)
      val dir = destinationDir(context)
      require(dir.usableSpace > MIN_FREE_BYTES) { "Not enough free space in " + dir.absolutePath }
      val before = dir.listFiles()?.map { it.absolutePath }?.toSet().orEmpty()
      var failure: Throwable? = null
      for (extra in fallbackClients) {
        try {
          val request =
            buildRequest(context, url.trim(), dir, height, audioFormat, playlist, trimStart, trimEnd, extra)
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
      failure?.let {
        if (looksLikeImage(url)) return@withContext downloadImage(context, url, onProgress)
        throw it
      }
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

  /** Plain HTTP image download, used for image links and image posts. */
  fun downloadImage(
    context: Context,
    url: String,
    onProgress: (Float, Long, String?) -> Unit,
  ): Result<File> {
    return try {
      val dir = destinationDir(context)
      val client = OkHttpClient()
      val request =
        Request.Builder()
          .url(url)
          .header("User-Agent", UA)
          .header("Referer", url)
          .build()
      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) error("HTTP " + response.code)
        val type = response.header("Content-Type").orEmpty()
        require(type.startsWith("image")) { "That link is not an image (" + type + ")" }
        val total = response.body.contentLength()
        val name = imageName(url, type)
        val target = uniqueFile(File(dir, name))
        response.body.byteStream().use { input ->
          target.outputStream().use { output ->
            val buffer = ByteArray(64 * 1024)
            var copied = 0L
            while (true) {
              val read = input.read(buffer)
              if (read < 0) break
              output.write(buffer, 0, read)
              copied += read
              val percent = if (total > 0) (copied * 100.0 / total).toFloat() else 0f
              onProgress(percent, -1, "Image  " + humanSize(copied))
            }
          }
        }
        MediaScannerConnection.scanFile(context, arrayOf(target.absolutePath), null, null)
        Result.success(target)
      }
    } catch (t: Throwable) {
      if (t is kotlinx.coroutines.CancellationException) throw t
      Result.failure(t)
    }
  }

  private fun imageName(url: String, type: String): String {
    val base = url.substringBefore("?").substringAfterLast("/").ifBlank { "image" }
    if (base.contains(".")) return base.take(80)
    val ext = when {
      type.contains("png") -> "png"
      type.contains("webp") -> "webp"
      type.contains("gif") -> "gif"
      else -> "jpg"
    }
    return base.take(70) + "." + ext
  }

  private fun uniqueFile(file: File): File {
    if (!file.exists()) return file
    val dot = file.name.lastIndexOf(".")
    val stem = if (dot > 0) file.name.substring(0, dot) else file.name
    val ext = if (dot > 0) file.name.substring(dot) else ""
    var index = 2
    while (true) {
      val candidate = File(file.parentFile, stem + " (" + index + ")" + ext)
      if (!candidate.exists()) return candidate
      index++
    }
  }

  private fun humanSize(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
    bytes >= 1024 -> "%.0f KB".format(bytes / 1024.0)
    else -> bytes.toString() + " B"
  }

  fun cancel() {
    runCatching { YoutubeDL.getInstance().destroyProcessById(PROCESS_ID) }
    runCatching { YoutubeDL.getInstance().destroyProcessById(INFO_ID) }
  }
  private fun buildRequest(
    context: Context,
    url: String,
    dir: File,
    height: Int,
    audioFormat: WebAudioFormat?,
    playlist: Boolean,
    trimStart: Long?,
    trimEnd: Long?,
    extra: List<String>,
  ): YoutubeDLRequest {
    val request = YoutubeDLRequest(url)
    if (playlist) {
      request.addOption("--yes-playlist")
      request.addOption(
        "-o",
        dir.absolutePath +
          "/%(playlist_title,playlist).80s/%(playlist_index)02d - %(title).100s [%(id)s].%(ext)s",
      )
    } else {
      request.addOption("--no-playlist")
      request.addOption("-o", dir.absolutePath + "/%(title).100s [%(id)s].%(ext)s")
    }
    request.addOption("--no-mtime")
    val cookies = cookiesFile(context)
    if (cookies.length() > 0) request.addOption("--cookies", cookies.absolutePath)
    if (audioFormat != null) {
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
    } else {
      val ceiling = if (height > 0) "height<=" + height else ""
      val format =
        if (ceiling.isEmpty()) {
          "bv*+ba/b"
        } else {
          "bv*[" + ceiling + "]+ba/b[" + ceiling + "]/bv*+ba/b"
        }
      request.addOption("-f", format)
      request.addOption("--merge-output-format", "mp4")
    }
    val section = trimSection(trimStart, trimEnd)
    if (section != null) {
      request.addOption("--download-sections", section)
      request.addOption("--force-keyframes-at-cuts")
    }
    appendOptions(request, extra)
    return request
  }

  /** yt-dlp section syntax: *start-end, where either side may be "inf". */
  private fun trimSection(start: Long?, end: Long?): String? {
    if (start == null && end == null) return null
    val from = clock(start ?: 0L)
    val to = if (end != null) clock(end) else "inf"
    return "*" + from + "-" + to
  }

  private fun clock(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0)
    return "%02d:%02d:%02d".format(safe / 3600, (safe % 3600) / 60, safe % 60)
  }
}