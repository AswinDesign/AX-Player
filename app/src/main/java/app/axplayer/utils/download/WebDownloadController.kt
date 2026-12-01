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
    val error: String? = null,
  )

  private val _state = MutableStateFlow(State())
  val state = _state.asStateFlow()

  fun start(
    context: Context,
    url: String,
    quality: WebQuality,
    audioFormat: WebAudioFormat,
    playlist: Boolean,
  ) {
    if (_state.value.running) return
    _state.value = State(running = true)
    val intent =
      Intent(context, WebDownloadService::class.java)
        .setAction(WebDownloadService.ACTION_START)
        .putExtra(WebDownloadService.EXTRA_URL, url)
        .putExtra(WebDownloadService.EXTRA_QUALITY, quality.name)
        .putExtra(WebDownloadService.EXTRA_AUDIO, audioFormat.name)
        .putExtra(WebDownloadService.EXTRA_PLAYLIST, playlist)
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

  internal fun done(file: File) {
    _state.value = State(running = false, percent = 100f, file = file)
  }

  internal fun failed(message: String) {
    _state.value = _state.value.copy(running = false, error = message)
  }
}