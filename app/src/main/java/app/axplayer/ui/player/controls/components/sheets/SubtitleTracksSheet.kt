package app.axplayer.ui.player.controls.components.sheets

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.axplayer.R
import app.axplayer.presentation.components.PlayerSideSheet
import app.axplayer.ui.player.TrackNode
import app.axplayer.ui.player.controls.components.panels.CompactSubtitleDelayContent
import app.axplayer.ui.player.controls.components.panels.SubtitleSettingsContent
import app.axplayer.ui.theme.spacing
import `is`.xyz.mpv.MPVLib
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

sealed class SubtitleItem {
  data class Track(val node: TrackNode) : SubtitleItem()
  data class Header(val title: String) : SubtitleItem()
  object Divider : SubtitleItem()
}

private enum class SubtitleSection { Tracks, Search, Sync, Style }

@Composable
fun SubtitlesSheet(
  tracks: ImmutableList<TrackNode>,
  onToggleSubtitle: (Int) -> Unit,
  isSubtitleSelected: (Int) -> Boolean,
  onAddSubtitle: () -> Unit,
  onSubtitleFile: (Uri) -> Unit,
  onRemoveSubtitle: (Int) -> Unit,
  mediaTitle: String,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var section by remember { mutableStateOf(SubtitleSection.Tracks) }

  val items = remember(tracks) {
    val list = mutableListOf<SubtitleItem>()
    val internal = tracks.filter { it.external != true }
    val external = tracks.filter { it.external == true }

    if (internal.isNotEmpty() || external.isNotEmpty()) {
      list.add(SubtitleItem.Header(if (internal.isNotEmpty()) "Embedded Subtitles" else "Local Subtitles"))
      list.addAll(internal.map { SubtitleItem.Track(it) })
      if (internal.isNotEmpty() && external.isNotEmpty()) {
        list.add(SubtitleItem.Header("External Subtitles"))
      }
      list.addAll(external.map { SubtitleItem.Track(it) })
    }
    list.toImmutableList()
  }

  PlayerSideSheet(onDismissRequest = onDismissRequest, modifier = modifier) {
    Column(Modifier.fillMaxSize()) {
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (section != SubtitleSection.Tracks) {
          IconButton(onClick = { section = SubtitleSection.Tracks }, modifier = Modifier.size(30.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(17.dp))
          }
        }
        Text(
          text = when (section) {
            SubtitleSection.Sync -> stringResource(R.string.player_sheets_subtitles_sync)
            SubtitleSection.Style -> stringResource(R.string.player_sheets_subtitles_style)
            else -> stringResource(R.string.player_sheets_subtitles_title)
          },
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onDismissRequest, modifier = Modifier.size(30.dp)) {
          Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(17.dp))
        }
      }

      when (section) {
        SubtitleSection.Tracks -> {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            SheetAction(stringResource(R.string.player_sheets_subtitles_add_file), Icons.Default.Add, onAddSubtitle)
            SheetAction(stringResource(R.string.player_sheets_subtitles_search), Icons.Default.Search) {
              section = SubtitleSection.Search
            }
            SheetAction(stringResource(R.string.player_sheets_subtitles_sync), Icons.Default.MoreTime) {
              section = SubtitleSection.Sync
            }
            SheetAction(stringResource(R.string.player_sheets_subtitles_style), Icons.Default.Palette) {
              section = SubtitleSection.Style
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))

          if (items.isEmpty()) {
            Text(
              text = stringResource(R.string.player_sheets_subtitles_none),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            )
          } else {
            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
              items(items) { item ->
                when (item) {
                  is SubtitleItem.Track -> {
                    val track = item.node
                    SubtitleTrackRow(
                      title = getTrackTitle(track),
                      isSelected = isSubtitleSelected(track.id),
                      isExternal = track.external == true,
                      onToggle = { onToggleSubtitle(track.id) },
                      onRemove = { onRemoveSubtitle(track.id) },
                    )
                  }
                  is SubtitleItem.Header -> {
                    Text(
                      text = item.title,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.SemiBold,
                      modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 1.dp),
                    )
                  }
                  SubtitleItem.Divider -> {
                    HorizontalDivider(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                      color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    )
                  }
                }
              }
              item { Spacer(Modifier.height(10.dp)) }
            }
          }
        }

        SubtitleSection.Search -> {
          OnlineSubtitleSearchContent(
            mediaTitle = mediaTitle,
            onDismissRequest = onDismissRequest,
            onSubtitleSelected = { uri ->
              onSubtitleFile(uri)
              section = SubtitleSection.Tracks
            },
            modifier = Modifier.weight(1f),
            embedded = true,
          )
        }

        SubtitleSection.Sync -> {
          val delay by MPVLib.propDouble["sub-delay"].collectAsState()
          val delayFloat by remember { derivedStateOf { (delay ?: 0.0).toFloat() } }
          val speed by MPVLib.propDouble["sub-speed"].collectAsState()
          val speedFloat by remember { derivedStateOf { (speed ?: 1.0).toFloat() } }

          Column(
            Modifier
              .weight(1f)
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 10.dp, vertical = 4.dp),
          ) {
            CompactSubtitleDelayContent(
              delay = delayFloat,
              onDelayChange = { MPVLib.setPropertyDouble("sub-delay", it.toDouble()) },
              speed = speedFloat,
              onSpeedChange = { MPVLib.setPropertyDouble("sub-speed", it.toDouble()) },
              onReset = {
                MPVLib.setPropertyDouble("sub-delay", 0.0)
                MPVLib.setPropertyDouble("sub-speed", 1.0)
              },
            )
          }
        }

        SubtitleSection.Style -> {
          Column(
            Modifier
              .weight(1f)
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 8.dp, vertical = 4.dp),
          ) {
            SubtitleSettingsContent()
          }
        }
      }
    }
  }
}

@Composable
private fun SheetAction(label: String, icon: ImageVector, onClick: () -> Unit) {
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(icon, contentDescription = null, modifier = Modifier.size(13.dp))
      Text(text = label, style = MaterialTheme.typography.labelSmall)
    }
  }
}

@Composable
fun SubtitleTrackRow(
  title: String,
  isSelected: Boolean,
  isExternal: Boolean,
  onToggle: () -> Unit,
  onRemove: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .clickable(onClick = onToggle)
        .padding(start = 4.dp, end = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Checkbox(
      checked = isSelected,
      onCheckedChange = { onToggle() },
      modifier = Modifier.size(30.dp),
    )
    Text(
      text = title,
      style = MaterialTheme.typography.bodySmall,
      fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
      color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f).padding(vertical = 6.dp),
    )
    if (isExternal) {
      IconButton(onClick = onRemove, modifier = Modifier.size(30.dp)) {
        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
      }
    }
  }
}
