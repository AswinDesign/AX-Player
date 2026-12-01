package app.axplayer.ui.browser.recentlyplayed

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
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Movie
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.axplayer.R
import app.axplayer.database.entities.RecentlyPlayedEntity
import app.axplayer.presentation.Screen
import app.axplayer.ui.utils.LocalBackStack
import app.axplayer.utils.history.RecentlyPlayedOps
import app.axplayer.utils.media.MediaUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

/**
 * Recently watched videos in one place; tapping one resumes from the saved position.
 */
@Serializable
object ContinueWatchingScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    var items by remember { mutableStateOf<List<RecentlyPlayedEntity>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
      items =
        withContext(Dispatchers.IO) {
          runCatching { RecentlyPlayedOps.getRecentlyPlayed(limit = 30) }.getOrDefault(emptyList())
        }
      loaded = true
    }

    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = stringResource(R.string.continue_watching_title),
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
      if (loaded && items.isEmpty()) {
        Column(
          modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Spacer(Modifier.height(64.dp))
          Icon(
            Icons.Filled.History,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.outline,
          )
          Spacer(Modifier.height(12.dp))
          Text(
            text = stringResource(R.string.continue_watching_empty),
            style = MaterialTheme.typography.titleMedium,
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = stringResource(R.string.continue_watching_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.outline,
          )
        }
      } else {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
          items(items, key = { it.id }) { item ->
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clickable {
                    MediaUtils.playFile(item.filePath, context, "continue_watching")
                  }
                  .padding(horizontal = 16.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                Icons.Filled.Movie,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = item.videoTitle?.takeIf { it.isNotBlank() } ?: item.fileName,
                  style = MaterialTheme.typography.titleSmall,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                val played =
                  DateUtils.getRelativeTimeSpanString(
                    item.timestamp,
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS,
                  ).toString()
                val size = if (item.fileSize > 0) Formatter.formatShortFileSize(context, item.fileSize) else ""
                Text(
                  text = listOf(played, size).filter { it.isNotBlank() }.joinToString("  ·  "),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.outline,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }
  }
}
