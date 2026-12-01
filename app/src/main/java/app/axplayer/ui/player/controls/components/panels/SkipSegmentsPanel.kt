package app.axplayer.ui.player.controls.components.panels

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.axplayer.R
import app.axplayer.preferences.SkipSegments
import app.axplayer.preferences.SkipSegmentsPreferences
import app.axplayer.preferences.preference.collectAsState
import app.axplayer.ui.theme.spacing
import `is`.xyz.mpv.MPVLib
import org.koin.compose.koinInject

/**
 * Marks intro and outro segments for the current file and lets playback jump over them.
 *
 * Markers are stored per media title and applied by [app.axplayer.ui.player.PlayerActivity]
 * while the file plays.
 */
@Composable
fun SkipSegmentsPanel(
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val preferences = koinInject<SkipSegmentsPreferences>()
  val mediaKey = remember { MPVLib.getPropertyString("media-title") ?: "" }

  var segments by remember { mutableStateOf(preferences.segmentsFor(mediaKey) ?: SkipSegments()) }
  val position by MPVLib.propInt["time-pos"].collectAsState()
  val autoSkip by preferences.autoSkipEnabled.collectAsState()
  val current = position ?: 0

  fun update(value: SkipSegments) {
    segments = value
    preferences.save(mediaKey, value)
  }

  DraggablePanel(
    modifier = modifier,
    header = {
      Row(
        modifier = Modifier.fillMaxWidth().padding(start = MaterialTheme.spacing.medium, end = MaterialTheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(Icons.Default.SkipNext, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
          text = stringResource(R.string.player_skip_panel_title),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.weight(1f).padding(start = MaterialTheme.spacing.small),
        )
        IconButton(onClick = onDismissRequest) {
          Icon(Icons.Default.Close, contentDescription = null)
        }
      }
    },
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(MaterialTheme.spacing.medium),
      verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
    ) {
      Text(
        text = stringResource(R.string.player_skip_current_position, formatTime(current)),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.outline,
      )

      SegmentRow(
        label = stringResource(R.string.player_skip_intro_title),
        start = segments.introStart,
        end = segments.introEnd,
        onSetStart = {
          val start = current.coerceAtLeast(1)
          update(segments.copy(introStart = start, introEnd = if (segments.introEnd <= start) 0 else segments.introEnd))
        },
        onSetEnd = { update(segments.copy(introEnd = current.coerceAtLeast(1))) },
        onClear = { update(segments.copy(introStart = 0, introEnd = 0)) },
      )

      SegmentRow(
        label = stringResource(R.string.player_skip_outro_title),
        start = segments.outroStart,
        end = segments.outroEnd,
        onSetStart = {
          val start = current.coerceAtLeast(1)
          update(segments.copy(outroStart = start, outroEnd = if (segments.outroEnd <= start) 0 else segments.outroEnd))
        },
        onSetEnd = { update(segments.copy(outroEnd = current.coerceAtLeast(1))) },
        onClear = { update(segments.copy(outroStart = 0, outroEnd = 0)) },
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
      ) {
        Text(
          text = stringResource(R.string.player_skip_auto),
          style = MaterialTheme.typography.bodyLarge,
          modifier = Modifier.weight(1f),
        )
        Switch(
          checked = autoSkip,
          onCheckedChange = { preferences.autoSkipEnabled.set(it) },
        )
      }

      Text(
        text = stringResource(R.string.player_skip_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.outline,
      )

      TextButton(
        onClick = { update(SkipSegments()) },
        enabled = !segments.isEmpty,
        modifier = Modifier.align(Alignment.End),
      ) {
        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
        Text(stringResource(R.string.player_skip_clear_all))
      }
    }
  }
}

@Composable
private fun SegmentRow(
  label: String,
  start: Int,
  end: Int,
  onSetStart: () -> Unit,
  onSetEnd: () -> Unit,
  onClear: () -> Unit,
) {
  val hasRange = start > 0 && end > start
  Column(modifier = Modifier.fillMaxWidth()) {
    Text(text = label, style = MaterialTheme.typography.titleSmall)
    Text(
      text = if (hasRange) formatTime(start) + " - " + formatTime(end) else stringResource(R.string.player_skip_not_set),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.outline,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      TextButton(onClick = onSetStart) {
        Text(stringResource(R.string.player_skip_set_start))
      }
      TextButton(onClick = onSetEnd) {
        Text(stringResource(R.string.player_skip_set_end))
      }
      TextButton(onClick = onClear, enabled = start > 0 || end > 0) {
        Text(stringResource(R.string.player_skip_clear))
      }
    }
  }
}

private fun formatTime(seconds: Int): String {
  val safe = seconds.coerceAtLeast(0)
  val hours = safe / 3600
  val minutes = (safe % 3600) / 60
  val secs = safe % 60
  return if (hours > 0) {
    String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, secs)
  } else {
    String.format(java.util.Locale.US, "%d:%02d", minutes, secs)
  }
}
