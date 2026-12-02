package app.axplayer.ui.browser.webdownload

import android.content.Intent
import android.text.format.Formatter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.axplayer.BuildConfig
import app.axplayer.R
import app.axplayer.presentation.Screen
import app.axplayer.ui.utils.LocalBackStack
import app.axplayer.utils.download.WebDownloadHistory
import app.axplayer.utils.media.MediaUtils
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Finished downloads and images, newest first. */
object WebDownloadHistoryScreen : Screen {
  @Composable
  override fun Content() {
    val backstack = LocalBackStack.current
    val context = LocalContext.current
    var entries by remember { mutableStateOf(WebDownloadHistory.load(context)) }

    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = stringResource(R.string.web_dl_history),
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.primary,
            )
          },
          navigationIcon = {
            IconButton(onClick = { backstack.removeLastOrNull() }) {
              Icon(
                Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
              )
            }
          },
          actions = {
            if (entries.isNotEmpty()) {
              TextButton(
                onClick = {
                  WebDownloadHistory.clear(context)
                  entries = emptyList()
                },
              ) {
                Text(stringResource(R.string.web_dl_history_clear))
              }
            }
          },
        )
      },
    ) { padding ->
      if (entries.isEmpty()) {
        Column(
          modifier = Modifier.fillMaxSize().padding(padding),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Icon(
            Icons.Filled.History,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = stringResource(R.string.web_dl_history_empty),
            modifier = Modifier.padding(16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
          items(entries, key = { it.path }) { entry ->
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable { open(context, entry.path, entry.image) }
                  .padding(horizontal = 16.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = entry.title,
                  style = MaterialTheme.typography.bodyLarge,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                val date = SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(Date(entry.time))
                val meta =
                  date + "  ·  " +
                    Formatter.formatShortFileSize(context, entry.size) +
                    (if (entry.image) "  ·  Image" else "")
                Text(
                  text = meta,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(
                onClick = {
                  runCatching { File(entry.path).delete() }
                  WebDownloadHistory.remove(context, entry.path)
                  entries = WebDownloadHistory.load(context)
                },
              ) {
                Icon(Icons.Filled.Delete, contentDescription = null)
              }
            }
          }
        }
      }
    }
  }
}

private fun open(context: android.content.Context, path: String, image: Boolean) {
  val file = File(path)
  if (!file.exists()) {
    android.widget.Toast.makeText(context, "File is gone", android.widget.Toast.LENGTH_SHORT).show()
    return
  }
  if (!image) {
    MediaUtils.playFile(path, context, "web_download_history")
    return
  }
  runCatching {
    val uri = FileProvider.getUriForFile(context, BuildConfig.APPLICATION_ID + ".provider", file)
    context.startActivity(
      Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, "image/*")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
  }.onFailure {
    android.widget.Toast.makeText(context, "No gallery app found", android.widget.Toast.LENGTH_SHORT).show()
  }
}