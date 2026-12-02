package app.axplayer.utils.download

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Single source of truth for the web download. The work itself runs in
 * [WebDownloadService], so leaving the Download tab no longer kills a transfer.
 */
object WebDownloadController {
  data class State(
    val running: Boolean = false,
    val percent: Float = 0f,
    val etaSeconds: Long = -1L,
    val line: String? = null,
    val file: File? = null,
    val image: Boolean = false,
    val error: String? = null,
  )

  private val _state = MutableStateFlow(State())
  val state = _state.asStateFlow()

  fun start(
    context: Context,
    url: String,
    image: Boolean,
    height: Int,
    audioFormat: WebAudioFormat?,
    playlist: Boolean,
    trimStart: Long?,
    trimEnd: Long?,
    title: String,
  ) {
    if (_state.value.running) return
    _state.value = State(running = true, image = image)
    val intent =
      Intent(context, WebDownloadService::class.java)
        .setAction(WebDownloadService.ACTION_START)
        .putExtra(WebDownloadService.EXTRA_URL, url)
        .putExtra(WebDownloadService.EXTRA_IMAGE, image)
        .putExtra(WebDownloadService.EXTRA_HEIGHT, height)
        .putExtra(WebDownloadService.EXTRA_AUDIO, audioFormat?.name)
        .putExtra(WebDownloadService.EXTRA_PLAYLIST, playlist)
        .putExtra(WebDownloadService.EXTRA_TRIM_START, trimStart ?: -1L)
        .putExtra(WebDownloadService.EXTRA_TRIM_END, trimEnd ?: -1L)
        .putExtra(WebDownloadService.EXTRA_TITLE, title)
    ContextCompat.startForegroundService(context, intent)
  }

  fun cancel(context: Context) {
    WebDownloader.cancel()
    _state.value = _state.value.copy(running = false, error = "Cancelled")
    val intent = Intent(context, WebDownloadService::class.java)
      .setAction(WebDownloadService.ACTION_CANCEL)
    runCatching { context.startService(intent) }
  }

  fun reset() {
    if (!_state.value.running) _state.value = State()
  }

  internal fun progress(percent: Float, etaSeconds: Long, line: String?) {
    _state.value =
      _state.value.copy(
        running = true,
        percent = percent.coerceIn(0f, 100f),
        etaSeconds = etaSeconds,
        line = line,
      )
  }

  internal fun done(file: File, image: Boolean) {
    _state.value = State(running = false, percent = 100f, file = file, image = image)
  }

  internal fun failed(message: String) {
    _state.value = _state.value.copy(running = false, error = message)
  }
}