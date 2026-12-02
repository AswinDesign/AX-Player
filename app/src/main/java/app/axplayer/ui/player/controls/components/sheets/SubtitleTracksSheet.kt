package app.axplayer.ui.player.controls.components.sheets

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
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.remember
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
import app.axplayer.ui.theme.spacing
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

sealed class SubtitleItem {
  data class Track(val node: TrackNode) : SubtitleItem()
  data class Header(val title: String) : SubtitleItem()
  object Divider : SubtitleItem()
}

@Composable
fun SubtitlesSheet(
  tracks: ImmutableList<TrackNode>,
  onToggleSubtitle: (Int) -> Unit,
  isSubtitleSelected: (Int) -> Boolean,
  onAddSubtitle: () -> Unit,
  onSearchOnline: () -> Unit,
  onOpenSubtitleSettings: () -> Unit,
  onOpenSubtitleDelay: () -> Unit,
  onRemoveSubtitle: (Int) -> Unit,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
) {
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

  PlayerSideSheet(onDismissRequest = onDismissRequest) {
    Column(modifier.fillMaxSize()) {
      Row(
        modifier =
        Modifier
          .fillMaxWidth()
          .padding(start = MaterialTheme.spacing.medium, end = MaterialTheme.spacing.extraSmall, top = MaterialTheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.player_sheets_subtitles_title),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onDismissRequest, modifier = Modifier.size(36.dp)) {
          Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(20.dp))
        }
      }

      Row(
        modifier =
        Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = MaterialTheme.spacing.medium, vertical = MaterialTheme.spacing.extraSmall),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
      ) {
        SheetAction(stringResource(R.string.player_sheets_subtitles_add_file), Icons.Default.Add, onAddSubtitle)
        SheetAction(stringResource(R.string.player_sheets_subtitles_search), Icons.Default.Search, onSearchOnline)
        SheetAction(stringResource(R.string.player_sheets_subtitles_sync), Icons.Default.MoreTime, onOpenSubtitleDelay)
        SheetAction(stringResource(R.string.player_sheets_subtitles_style), Icons.Default.Palette, onOpenSubtitleSettings)
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

      if (items.isEmpty()) {
        Text(
          text = stringResource(R.string.player_sheets_subtitles_none),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(MaterialTheme.spacing.medium),
        )
      } else {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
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
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.padding(start = MaterialTheme.spacing.medium, top = MaterialTheme.spacing.small, bottom = 2.dp),
                )
              }
              SubtitleItem.Divider -> {
                HorizontalDivider(
                  modifier = Modifier.padding(horizontal = MaterialTheme.spacing.medium, vertical = MaterialTheme.spacing.small),
                  color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                )
              }
            }
          }
          item { Spacer(Modifier.height(MaterialTheme.spacing.medium)) }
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
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
      Text(text = label, style = MaterialTheme.typography.labelMedium)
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
      .padding(start = MaterialTheme.spacing.small, end = MaterialTheme.spacing.extraSmall),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Checkbox(
      checked = isSelected,
      onCheckedChange = { onToggle() },
      modifier = Modifier.size(36.dp),
    )
    Text(
      text = title,
      style = MaterialTheme.typography.bodySmall,
      fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
      color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f).padding(vertical = 8.dp),
    )
    if (isExternal) {
      IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
      }
    }
  }
}
