package app.axplayer.ui.browser.webdownload

import android.content.Intent
import android.os.Environment
import android.provider.Settings
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.axplayer.R
import app.axplayer.presentation.Screen
import app.axplayer.ui.utils.LocalBackStack
import app.axplayer.utils.download.WebAudioFormat
import app.axplayer.utils.download.WebDownloadController
import app.axplayer.utils.download.WebDownloader
import app.axplayer.utils.download.WebQuality
import app.axplayer.utils.media.MediaUtils

object WebDownloadsScreen : Screen {
  @Composable
  override fun Content() {
    val backstack = LocalBackStack.current
    WebDownloadContent(onBack = { backstack.removeLastOrNull() })
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebDownloadContent(onBack: (() -> Unit)? = null) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current

  val state by WebDownloadController.state.collectAsState()
  val engineVersion by WebDownloader.engineVersion.collectAsState()
  val updateNote by WebDownloader.updateNote.collectAsState()

  var url by remember { mutableStateOf("") }
  var quality by remember { mutableStateOf(WebQuality.FullHd) }
  var audioFormat by remember { mutableStateOf(WebAudioFormat.M4a) }
  var playlist by remember { mutableStateOf(false) }
  var allFiles by remember { mutableStateOf(WebDownloader.usesPublicStorage()) }
  var engineReady by remember { mutableStateOf(WebDownloader.isReady()) }
  var hasCookies by remember { mutableStateOf(WebDownloader.hasCookies(context)) }
  var cookiesError by remember { mutableStateOf<String?>(null) }

  val cookiePicker =
    rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
      if (uri != null) {
        WebDownloader.saveCookies(context, uri)
          .onSuccess {
            hasCookies = true
            cookiesError = null
          }
          .onFailure { cookiesError = it.message }
      }
    }

  LaunchedEffect(Unit) {
    if (!engineReady) engineReady = WebDownloader.init(context)
  }

  val destination = remember { WebDownloader.destinationDir(context) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = stringResource(R.string.web_dl_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
          )
        },
        navigationIcon = {
          if (onBack != null) {
            IconButton(onClick = onBack) {
              Icon(
                Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
              )
            }
          }
        },
      )
    },
  ) { padding ->
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(padding)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      OutlinedTextField(
        value = url,
        onValueChange = { url = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.web_dl_url_label)) },
        placeholder = { Text(stringResource(R.string.web_dl_url_hint)) },
        singleLine = true,
      )

      TextButton(
        onClick = { clipboard.getText()?.let { url = it.text } },
        enabled = !state.running,
      ) {
        Text(stringResource(R.string.web_dl_paste))
      }

      Text(
        text = stringResource(R.string.web_dl_quality),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = quality == WebQuality.Uhd,
          onClick = { quality = WebQuality.Uhd },
          label = { Text(stringResource(R.string.web_dl_q4k)) },
        )
        FilterChip(
          selected = quality == WebQuality.FullHd,
          onClick = { quality = WebQuality.FullHd },
          label = { Text(stringResource(R.string.web_dl_q1080)) },
        )
        FilterChip(
          selected = quality == WebQuality.Hd,
          onClick = { quality = WebQuality.Hd },
          label = { Text(stringResource(R.string.web_dl_q720)) },
        )
        FilterChip(
          selected = quality == WebQuality.Audio,
          onClick = { quality = WebQuality.Audio },
          label = { Text(stringResource(R.string.web_dl_qaudio)) },
        )
      }

      if (quality == WebQuality.Audio) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = audioFormat == WebAudioFormat.M4a,
            onClick = { audioFormat = WebAudioFormat.M4a },
            label = { Text("M4A") },
          )
          FilterChip(
            selected = audioFormat == WebAudioFormat.Mp3,
            onClick = { audioFormat = WebAudioFormat.Mp3 },
            label = { Text("MP3") },
          )
        }
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = stringResource(R.string.web_dl_playlist),
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.weight(1f),
        )
        Switch(
          checked = playlist,
          onCheckedChange = { playlist = it },
          enabled = !state.running,
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.web_dl_cookies),
            style = MaterialTheme.typography.bodyMedium,
          )
          if (hasCookies) {
            Text(
              text = stringResource(R.string.web_dl_cookies_active),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        TextButton(
          onClick = { cookiePicker.launch("text/plain") },
          enabled = !state.running,
        ) {
          Text(stringResource(R.string.web_dl_cookies_pick))
        }
        if (hasCookies) {
          TextButton(
            onClick = {
              WebDownloader.clearCookies(context)
              hasCookies = false
            },
            enabled = !state.running,
          ) {
            Text(stringResource(R.string.web_dl_cookies_clear))
          }
        }
      }
      cookiesError?.let {
        Text(
          text = it,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
      }

      Button(
        onClick = {
          WebDownloadController.start(context, url.trim(), quality, audioFormat, playlist)
        },
        enabled = url.isNotBlank() && !state.running,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(stringResource(if (state.running) R.string.web_dl_busy else R.string.web_dl_start))
      }

      if (state.running) {
        LinearProgressIndicator(
          progress = { state.percent / 100f },
          modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "%.0f%%".format(state.percent),
            style = MaterialTheme.typography.bodySmall,
          )
          Spacer(Modifier.weight(1f))
          if (state.etaSeconds > 0) {
            Text(
              text = stringResource(R.string.web_dl_eta) + " " + formatEta(state.etaSeconds),
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
        state.line?.let {
          Text(
            text = it.take(160),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        TextButton(onClick = { WebDownloadController.cancel(context) }) {
          Text(stringResource(R.string.web_dl_cancel))
        }
      }

      state.file?.let { file ->
        Card(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = stringResource(R.string.web_dl_done),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = file.name,
              style = MaterialTheme.typography.bodyMedium,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = Formatter.formatShortFileSize(context, file.length()),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(
                onClick = { MediaUtils.playFile(file.absolutePath, context, "web_download") },
              ) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                Spacer(Modifier.size(6.dp))
                Text(stringResource(R.string.web_dl_play))
              }
              TextButton(onClick = { WebDownloadController.reset() }) {
                Text(stringResource(R.string.web_dl_another))
              }
            }
          }
        }
      }

      state.error?.let {
        Text(
          text = stringResource(R.string.web_dl_failed) + ": " + friendlyError(it),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.error,
        )
      }

      Spacer(Modifier.height(12.dp))
      Text(
        text = stringResource(R.string.web_dl_dest) + " " + destination.absolutePath,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (!allFiles) {
        Text(
          text = stringResource(R.string.web_dl_storage_private),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      engineVersion?.let {
        Text(
          text = stringResource(R.string.web_dl_engine_version) + " " + it,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      updateNote?.let {
        Text(
          text = it,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Text(
        text = stringResource(R.string.web_dl_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (!allFiles) {
        TextButton(
          onClick = {
            runCatching {
              context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    android.net.Uri.parse("package:" + context.packageName),
                  )
                  .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              )
            }
            allFiles = Environment.isExternalStorageManager()
          },
        ) {
          Text(stringResource(R.string.web_dl_permission))
        }
      }

      if (!engineReady) {
        val reason = WebDownloader.lastError
        if (reason == null) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            Spacer(Modifier.size(8.dp))
            Text(
              text = stringResource(R.string.web_dl_engine),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          Text(
            text = stringResource(R.string.web_dl_failed) + ": " + reason,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
          TextButton(onClick = { engineReady = WebDownloader.init(context) }) {
            Text(stringResource(R.string.web_dl_retry))
          }
        }
      }

      Spacer(Modifier.height(24.dp))
    }
  }
}

private fun friendlyError(raw: String): String {
  val tail =
    raw.lineSequence()
      .map { it.trim() }
      .filter { it.isNotEmpty() && !it.startsWith("WARNING") }
      .toList()
      .takeLast(3)
      .joinToString("  ")
  return tail.ifBlank { raw.take(300) }
}

private fun formatEta(seconds: Long): String {
  val safe = seconds.coerceAtLeast(0)
  return "%d:%02d".format(safe / 60, safe % 60)
}