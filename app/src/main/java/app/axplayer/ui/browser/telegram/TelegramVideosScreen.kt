package app.axplayer.ui.browser.telegram

import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import app.axplayer.R
import app.axplayer.presentation.Screen
import app.axplayer.ui.utils.LocalBackStack
import app.axplayer.utils.media.MediaUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.File

/**
 * Telegram keeps downloads inside its own sandbox folder (Android/data/...), which other
 * players cannot see. With "All files access" this screen lists them directly.
 */
@Serializable
object TelegramVideosScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    var videos by remember { mutableStateOf<List<File>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var hasAccess by remember { mutableStateOf(Environment.isExternalStorageManager()) }
    var refresh by remember { mutableIntStateOf(0) }

    LaunchedEffect(refresh) {
      loading = true
      hasAccess = Environment.isExternalStorageManager()
      videos =
        withContext(Dispatchers.IO) {
          telegramFolders()
            .flatMap { folder -> folder.listFiles()?.toList().orEmpty() }
            .filter { it.isFile && it.extension.lowercase() in VIDEO_EXTENSIONS }
            .sortedByDescending { it.lastModified() }
        }
      loading = false
    }

    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = stringResource(R.string.telegram_title),
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.primary,
            )
          },
          navigationIcon = {
            IconButton(onClick = backstack::removeLastOrNull) {
              Icon(
                Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
              )
            }
          },
          actions = {
            IconButton(onClick = { refresh++ }) {
              Icon(Icons.Outlined.Refresh, contentDescription = null)
            }
          },
        )
      },
    ) { padding ->
      Column(modifier = Modifier.fillMaxSize().padding(padding)) {
        if (!hasAccess) {
          Column(modifier = Modifier.padding(20.dp)) {
            Icon(
              Icons.Outlined.LockOpen,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(10.dp))
            Text(
              text = stringResource(R.string.telegram_permission_title),
              style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(6.dp))
            Text(
              text = stringResource(R.string.telegram_permission_body),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            Button(
              onClick = {
                val intent =
                  Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:" + context.packageName),
                  )
                runCatching { context.startActivity(intent) }.onFailure {
                  runCatching {
                    context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                  }
                }
              },
            ) {
              Text(stringResource(R.string.telegram_open_settings))
            }
            Spacer(Modifier.height(8.dp))
            Text(
              text = stringResource(R.string.telegram_permission_hint),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.outline,
            )
          }
        }

        when {
          loading -> {
            Row(
              modifier = Modifier.fillMaxWidth().padding(32.dp),
              horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
            ) {
              CircularProgressIndicator()
            }
          }

          videos.isEmpty() -> {
            Column(
              modifier = Modifier.fillMaxWidth().padding(32.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                Icons.Outlined.Send,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.outline,
              )
              Spacer(Modifier.height(10.dp))
              Text(
                text = stringResource(R.string.telegram_empty_title),
                style = MaterialTheme.typography.titleMedium,
              )
              Spacer(Modifier.height(6.dp))
              Text(
                text = stringResource(R.string.telegram_empty_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.outline,
              )
            }
          }

          else -> {
            Text(
              text =
                stringResource(
                  R.string.telegram_found,
                  videos.size,
                  telegramFolders().firstOrNull()?.name ?: "Telegram",
                ),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.outline,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            LazyColumn(modifier = Modifier.fillMaxSize()) {
              items(videos, key = { it.absolutePath }) { file ->
                Row(
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .clickable {
                        MediaUtils.playFile(file.absolutePath, context, "telegram_downloads")
                      }
                      .padding(horizontal = 16.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    Icons.Filled.Movie,
                    contentDescription = null,
                    modifier = Modifier.size(34.dp),
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(Modifier.width(14.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = file.name,
                      style = MaterialTheme.typography.titleSmall,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    val whenPlayed =
                      DateUtils.getRelativeTimeSpanString(
                        file.lastModified(),
                        System.currentTimeMillis(),
                        DateUtils.MINUTE_IN_MILLIS,
                      ).toString()
                    Text(
                      text = whenPlayed + "  ·  " + Formatter.formatShortFileSize(context, file.length()),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.outline,
                      maxLines = 1,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

private val VIDEO_EXTENSIONS =
  setOf("mp4", "mkv", "webm", "m4v", "avi", "mov", "3gp", "ts", "flv", "mpeg", "mpg", "wmv")

private fun telegramFolders(): List<File> {
  val root = Environment.getExternalStorageDirectory()
  val candidates =
    listOf(
      "Android/media/org.telegram.messenger/Telegram/Telegram Video",
      "Android/data/org.telegram.messenger/files/Telegram/Telegram Video",
      "Android/media/org.thunderdog.challegram/Telegram/Telegram Video",
      "Android/data/org.thunderdog.challegram/files/Telegram/Telegram Video",
      "Telegram/Telegram Video",
      "Download/Telegram",
      "Movies/Telegram",
    )
  return candidates
    .map { File(root, it) }
    .filter { it.isDirectory && (it.listFiles()?.isNotEmpty() == true) }
}
