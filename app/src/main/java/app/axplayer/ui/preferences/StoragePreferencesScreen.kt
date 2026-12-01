package app.axplayer.ui.preferences

import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Cached
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.axplayer.R
import app.axplayer.domain.playbackstate.repository.PlaybackStateRepository
import app.axplayer.domain.recentlyplayed.repository.RecentlyPlayedRepository
import app.axplayer.preferences.FolderPlaybackPreferences
import app.axplayer.preferences.preference.collectAsState
import app.axplayer.presentation.Screen
import app.axplayer.ui.utils.LocalBackStack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import me.zhanghai.compose.preference.Preference
import me.zhanghai.compose.preference.ProvidePreferenceLocals
import org.koin.compose.koinInject
import java.io.File

/**
 * Storage overview: cached downloads, temporary files and history, with one-tap cleanup.
 */
@Serializable
object StoragePreferencesScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    val scope = rememberCoroutineScope()

    val recentlyPlayedRepository = koinInject<RecentlyPlayedRepository>()
    val playbackStateRepository = koinInject<PlaybackStateRepository>()
    val folderPlaybackPreferences = koinInject<FolderPlaybackPreferences>()

    var refresh by remember { mutableIntStateOf(0) }
    var subtitleBytes by remember { mutableLongStateOf(0L) }
    var cacheBytes by remember { mutableLongStateOf(0L) }
    var updateBytes by remember { mutableLongStateOf(0L) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    val folderStore by folderPlaybackPreferences.store.collectAsState()

    LaunchedEffect(refresh) {
      withContext(Dispatchers.IO) {
        subtitleBytes = directorySize(File(context.filesDir, "subtitles"))
        cacheBytes = directorySize(context.cacheDir)
        updateBytes =
          context.externalCacheDir?.listFiles()?.filter { it.isFile && it.name.endsWith(".apk", ignoreCase = true) }
            ?.sumOf { it.length() } ?: 0L
      }
    }

    fun clear(
      action: suspend () -> Unit,
    ) {
      scope.launch {
        withContext(Dispatchers.IO) { runCatching { action() } }
        Toast.makeText(context, context.getString(R.string.storage_cleared), Toast.LENGTH_SHORT).show()
        refresh++
      }
    }

    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = stringResource(R.string.pref_storage_title),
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
        )
      },
    ) { padding ->
      ProvidePreferenceLocals {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
          item {
            PreferenceSectionHeader(title = stringResource(R.string.storage_downloads_title))
          }

          item {
            PreferenceCard {
              Preference(
                title = { Text(stringResource(R.string.storage_subtitles_title)) },
                summary = {
                  Text(
                    text = formatSize(context, subtitleBytes),
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
                icon = { Icon(Icons.Outlined.Subtitles, null) },
                onClick = {
                  clear {
                    File(context.filesDir, "subtitles").listFiles()?.forEach { it.delete() }
                  }
                },
              )

              PreferenceDivider()

              Preference(
                title = { Text(stringResource(R.string.storage_updates_title)) },
                summary = {
                  Text(
                    text = formatSize(context, updateBytes),
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
                icon = { Icon(Icons.Outlined.Download, null) },
                onClick = {
                  clear {
                    context.externalCacheDir?.listFiles()
                      ?.filter { it.isFile && it.name.endsWith(".apk", ignoreCase = true) }
                      ?.forEach { it.delete() }
                  }
                },
              )
            }
          }

          item {
            PreferenceSectionHeader(title = stringResource(R.string.storage_cache_title))
          }

          item {
            PreferenceCard {
              Preference(
                title = { Text(stringResource(R.string.storage_cache_title)) },
                summary = {
                  Text(
                    text = formatSize(context, cacheBytes),
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
                icon = { Icon(Icons.Outlined.Cached, null) },
                onClick = {
                  clear {
                    context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                  }
                },
              )
            }
          }

          item {
            PreferenceSectionHeader(title = stringResource(R.string.storage_memory_title))
          }

          item {
            PreferenceCard {
              Preference(
                title = { Text(stringResource(R.string.storage_folder_memory_title)) },
                summary = {
                  Text(
                    text = stringResource(
                      R.string.storage_folder_memory_summary,
                      remember(folderStore) { folderPlaybackPreferences.count() },
                    ),
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
                icon = { Icon(Icons.Outlined.Folder, null) },
                onClick = {
                  clear { folderPlaybackPreferences.clearAll() }
                },
              )

              PreferenceDivider()

              Preference(
                title = { Text(stringResource(R.string.storage_history_title)) },
                summary = {
                  Text(
                    stringResource(R.string.storage_history_summary),
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
                icon = { Icon(Icons.Outlined.History, null) },
                onClick = { showHistoryDialog = true },
              )
            }
          }

          item {
            Text(
              text = stringResource(R.string.storage_hint),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.outline,
              modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
          }
        }
      }
    }

    if (showHistoryDialog) {
      AlertDialog(
        onDismissRequest = { showHistoryDialog = false },
        title = { Text(stringResource(R.string.storage_clear_history_title)) },
        text = { Text(stringResource(R.string.storage_clear_history_message)) },
        confirmButton = {
          TextButton(
            onClick = {
              showHistoryDialog = false
              clear {
                recentlyPlayedRepository.clearAll()
                playbackStateRepository.clearAllPlaybackStates()
              }
            },
          ) {
            Text(stringResource(R.string.storage_clear))
          }
        },
        dismissButton = {
          TextButton(onClick = { showHistoryDialog = false }) {
            Text(stringResource(R.string.cancel))
          }
        },
      )
    }
  }
}

private fun directorySize(file: File): Long {
  if (!file.exists()) return 0L
  if (file.isFile) return file.length()
  return file.listFiles()?.sumOf { directorySize(it) } ?: 0L
}

private fun formatSize(
  context: android.content.Context,
  bytes: Long,
): String =
  if (bytes <= 0L) {
    context.getString(R.string.storage_empty)
  } else {
    Formatter.formatShortFileSize(context, bytes)
  }
