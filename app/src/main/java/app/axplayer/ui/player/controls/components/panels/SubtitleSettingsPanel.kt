package app.axplayer.ui.player.controls.components.panels

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.axplayer.R
import app.axplayer.ui.theme.spacing

@Composable
fun SubtitleSettingsPanel(
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
) {
  DraggablePanel(
    modifier = modifier,
    header = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = MaterialTheme.spacing.medium)
          .padding(top = MaterialTheme.spacing.small),
      ) {
        Text(
          stringResource(R.string.player_sheets_subtitles_settings_title),
          style = MaterialTheme.typography.titleSmall,
        )
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onDismissRequest, modifier = Modifier.size(32.dp)) {
          Icon(Icons.Default.Close, null, modifier = Modifier.size(18.dp))
        }
      }
    }
  ) {
    SubtitleSettingsContent()
  }
}

@Composable
fun SubtitleSettingsContent(modifier: Modifier = Modifier) {
  Column(
    modifier.padding(horizontal = 10.dp, vertical = 6.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    SubtitleSettingsTypographyCard()
    SubtitleSettingsColorsCard()
    SubtitlesMiscellaneousCard()
  }
}
