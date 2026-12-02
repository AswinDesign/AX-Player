package app.axplayer.ui.player.controls

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.axplayer.preferences.PlayerButton
import app.axplayer.preferences.PlayerUiStyle
import app.axplayer.ui.player.theme.LocalPlayerUiStyle
import app.axplayer.ui.player.Panels
import app.axplayer.ui.player.PlayerActivity
import app.axplayer.ui.player.PlayerViewModel
import app.axplayer.ui.player.Sheets
import app.axplayer.ui.player.VideoAspect
import app.axplayer.ui.player.controls.components.ControlsButton
import app.axplayer.ui.player.controls.components.ControlsGroup
import app.axplayer.ui.theme.controlColor
import app.axplayer.ui.theme.spacing
import dev.vivvvek.seeker.Segment

@Composable
fun TopPlayerControlsPortrait(
  mediaTitle: String?,
  hideBackground: Boolean,
  onBackPress: () -> Unit,
  onOpenSheet: (Sheets) -> Unit,
  viewModel: PlayerViewModel,
) {
  val playlistModeEnabled = viewModel.hasPlaylistSupport()
  val clickEvent = LocalPlayerButtonsClickEvent.current
  val uiStyle = LocalPlayerUiStyle.current
  val transparent = hideBackground || uiStyle == PlayerUiStyle.Minimal

  Column {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ControlsGroup {
        ControlsButton(
          icon = Icons.AutoMirrored.Default.ArrowBack,
          onClick = onBackPress,
          color = if (hideBackground) controlColor else MaterialTheme.colorScheme.onSurface,
        )

        val titleInteractionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }

        androidx.compose.foundation.layout.Box(
          modifier =
            Modifier
              .clip(RoundedCornerShape(50))
              .clickable(
                enabled = playlistModeEnabled,
                onClick = {
                  clickEvent()
                  onOpenSheet(Sheets.Playlist)
                },
              ),
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color =
              when {
                transparent -> Color.Transparent
                uiStyle == PlayerUiStyle.Glass -> Color.White.copy(alpha = 0.10f)
                uiStyle == PlayerUiStyle.Cinema -> Color.Black.copy(alpha = 0.55f)
                else ->
                  MaterialTheme.colorScheme.surfaceContainer.copy(
                    alpha = 0.55f,
                  )
              },
            contentColor = if (hideBackground) controlColor else MaterialTheme.colorScheme.onSurface,
            // Border follows the active player style.
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border =
              if (transparent) {
                null
              } else {
                BorderStroke(
                  1.dp,
                  when (uiStyle) {
                    PlayerUiStyle.Glass -> Color.White.copy(alpha = 0.18f)
                    PlayerUiStyle.Cinema -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                  },
                )
              },
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
              modifier =
                Modifier.padding(
                  horizontal = MaterialTheme.spacing.medium,
                  vertical = MaterialTheme.spacing.small,
                ),
            ) {
              viewModel.getPlaylistInfo()?.let { playlistInfo ->
                Text(
                  text = playlistInfo,
                  textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                  style = MaterialTheme.typography.bodyMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Visible,
                  fontFamily = FontFamily.Monospace,
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = Typography.bullet.toString(),
                  textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                  style = MaterialTheme.typography.bodyMedium,
                  maxLines = 1,
                  color = if (hideBackground) controlColor else MaterialTheme.colorScheme.onSurface,
                  overflow = TextOverflow.Clip,
                )
              }
              Text(
                text = mediaTitle ?: "",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
                color = if (hideBackground) controlColor else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f, fill = false),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun BottomPlayerControlsPortrait(
  buttons: List<PlayerButton>,
  chapters: List<Segment>,
  currentChapter: Int?,
  isSpeedNonOne: Boolean,
  currentZoom: Float,
  aspect: VideoAspect,
  mediaTitle: String?,
  hideBackground: Boolean,
  decoder: app.axplayer.ui.player.Decoder,
  playbackSpeed: Float,
  onBackPress: () -> Unit,
  onOpenSheet: (Sheets) -> Unit,
  onOpenPanel: (Panels) -> Unit,
  viewModel: PlayerViewModel,
  activity: PlayerActivity,
) {
  val uiStyle = LocalPlayerUiStyle.current
  val groupChrome =
    when (uiStyle) {
      PlayerUiStyle.Glass ->
        Modifier
          .clip(RoundedCornerShape(50))
          .background(Color.White.copy(alpha = 0.08f))
          .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
          .padding(horizontal = 5.dp)
      PlayerUiStyle.Cinema ->
        Modifier
          .clip(RoundedCornerShape(14.dp))
          .background(Color.Black.copy(alpha = 0.55f))
          .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
          .padding(horizontal = 7.dp)
      else -> Modifier
    }
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(bottom = MaterialTheme.spacing.extraSmall)
      .horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    ControlsGroup(modifier = groupChrome) {
      buttons.forEach { button ->
        RenderPlayerButton(
          button = button,
          chapters = chapters,
          currentChapter = currentChapter,
          isPortrait = true,
          isSpeedNonOne = isSpeedNonOne,
          currentZoom = currentZoom,
          aspect = aspect,
          mediaTitle = mediaTitle,
          hideBackground = hideBackground,
          onBackPress = onBackPress,
          onOpenSheet = onOpenSheet,
          onOpenPanel = onOpenPanel,
          viewModel = viewModel,
          activity = activity,
          decoder = decoder,
          playbackSpeed = playbackSpeed,
          buttonSize =
            when (uiStyle) {
              PlayerUiStyle.Minimal -> 34.dp
              PlayerUiStyle.Glass -> 42.dp
              PlayerUiStyle.Cinema -> 46.dp
              PlayerUiStyle.Classic -> 40.dp
            },
        )
      }
    }
  }
}

