package app.axplayer.ui.browser.webdownload

import android.content.Intent
import android.os.Environment
import android.provider.Settings
import android.text.format.Formatter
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
import androidx.compose.material.icons.outlined.Download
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import app.axplayer.utils.download.WebDownloader
import app.axplayer.utils.download.WebQuality
import app.axplayer.utils.media.MediaUtils
import java.io.File
import kotlinx.coroutines.launch

/** Paste a link from YouTube / Instagram / X and keep the video locally. */
object WebDownloadsScreen : Screen {
  @Composable
  override fun Content() {
    val backstack = LocalBackStack.current
    WebDownloadContent(onBack = { backstack.removeLastOrNull() })
  }
}

/** Shared body: standalone screen (with back arrow) and the main-screen tab (no arrow). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebDownloadContent(onBack: (() -> Unit)? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var url by remember { mutableStateOf("") }
    var quality by remember { mutableStateOf(WebQuality.FullHd) }
    var busy by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf<File?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var allFiles by remember { mutableStateOf(Environment.isExternalStorageManager()) }

    val destination = remember { WebDownloader.destinationDir(context) }
    var engineReady by remember { mutableStateOf(WebDownloader.isReady()) }

    LaunchedEffect(Unit) {
      if (!engineReady) engineReady = WebDownloader.init(context)
    }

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
            .padding(horizontal = 16.dp, vertical = 8.dp)
      ) {
        OutlinedTextField(
          value = url,
          onValueChange = {
            url = it
            error = null
            finished = null
          },
          modifier = Modifier.fillMaxWidth(),
          label = { Text(stringResource(R.string.web_dl_url_label)) },
          placeholder = { Text(stringResource(R.string.web_dl_url_hint)) },
          singleLine = false,
          minLines = 1,
          maxLines = 3,
          trailingIcon = {
            TextButton(
              onClick = {
                val text = clipboard.getText()?.text?.trim().orEmpty()
                if (text.isNotEmpty()) {
                  url = text
                  error = null
                  finished = null
                }
              }
            ) {
              Text(stringResource(R.string.web_dl_paste))
            }
          },
        )

        Spacer(Modifier.height(14.dp))
        Text(
          text = stringResource(R.string.web_dl_quality),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

        Spacer(Modifier.height(18.dp))
        Button(
          onClick = {
            scope.launch {
              busy = true
              error = null
              finished = null
              WebDownloader.download(context, url, quality)
                .onSuccess { finished = it }
                .onFailure { error = it.message ?: "Download failed" }
              busy = false
            }
          },
          enabled = url.isNotBlank() && !busy,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.size(8.dp))
          Text(stringResource(R.string.web_dl_start))
        }

        if (busy) {
          Spacer(Modifier.height(18.dp))
          LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(10.dp))
          Text(
            text = stringResource(R.string.web_dl_busy),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        finished?.let { file ->
          Spacer(Modifier.height(18.dp))
          Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text(
                text = stringResource(R.string.web_dl_done),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
              )
              Spacer(Modifier.height(6.dp))
              Text(
                text = file.name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = Formatter.formatFileSize(context, file.length()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(Modifier.height(10.dp))
              Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                  onClick = { MediaUtils.playFile(file.absolutePath, context, "web_download") },
                ) {
                  Icon(
                    Icons.Outlined.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.size(6.dp))
                  Text(stringResource(R.string.web_dl_play))
                }
                Spacer(Modifier.size(10.dp))
                TextButton(
                  onClick = {
                    url = ""
                    finished = null
                  }
                ) {
                  Text(stringResource(R.string.web_dl_another))
                }
              }
            }
          }
        }

        error?.let { message ->
          Spacer(Modifier.height(16.dp))
          Text(
            text = stringResource(R.string.web_dl_failed) + ": " + message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
          )
        }

        Spacer(Modifier.height(20.dp))
        Text(
          text = stringResource(R.string.web_dl_dest) + " " + destination.absolutePath,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val engineVersion = WebDownloader.engineVersion
        if (engineVersion != null) {
          Spacer(Modifier.height(4.dp))
          Text(
            text = stringResource(R.string.web_dl_engine_version) + " " + engineVersion,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(Modifier.height(10.dp))
        Text(
          text = stringResource(R.string.web_dl_note),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (!allFiles) {
          Spacer(Modifier.height(10.dp))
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
            }
          ) {
            Text(stringResource(R.string.web_dl_permission))
          }
        }

        if (!engineReady) {
          Spacer(Modifier.height(10.dp))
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

        Spacer(Modifier.height(32.dp))
      }
    }
  }
