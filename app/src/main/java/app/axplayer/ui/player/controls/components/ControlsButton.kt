package app.axplayer.ui.player.controls.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.axplayer.preferences.AppearancePreferences
import app.axplayer.preferences.PlayerUiStyle
import app.axplayer.ui.player.theme.LocalPlayerUiStyle
import app.axplayer.preferences.preference.collectAsState
import app.axplayer.ui.player.controls.LocalPlayerButtonsClickEvent
import app.axplayer.ui.theme.spacing
import org.koin.compose.koinInject

@Suppress("ModifierClickableOrder")
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ControlsButton(
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  onLongClick: () -> Unit = {},
  title: String? = null,
  color: Color? = null,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val appearancePreferences = koinInject<AppearancePreferences>()
  val hideBackground by appearancePreferences.hidePlayerButtonsBackground.collectAsState()

  val clickEvent = LocalPlayerButtonsClickEvent.current
  val uiStyle = LocalPlayerUiStyle.current
  val asta = uiStyle == PlayerUiStyle.Asta
  val shape = if (asta) RoundedCornerShape(3.dp) else CircleShape
  val transparent = hideBackground
  val background = when (uiStyle) {
    PlayerUiStyle.Asta -> Color(0xFF0C1018).copy(alpha = 0.48f)
    PlayerUiStyle.Glass -> Color.White.copy(alpha = 0.10f)
    PlayerUiStyle.Cinema -> Color.Black.copy(alpha = 0.55f)
    PlayerUiStyle.Classic -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f)
  }
  Surface(
    modifier =
      modifier
        .clip(shape)
        .combinedClickable(
          onClick = {
            clickEvent()
            onClick()
          },
          onLongClick = onLongClick,
          interactionSource = interactionSource,
          indication = ripple(),
        ),
    shape = shape,
    color = if (transparent) Color.Transparent else background,
    contentColor = color ?: MaterialTheme.colorScheme.onSurface,
    tonalElevation = 0.dp,
    shadowElevation = 0.dp,
    border =
      if (transparent) {
        null
      } else {
        BorderStroke(
          1.dp,
          when (uiStyle) {
            PlayerUiStyle.Asta -> Color.White.copy(alpha = 0.16f)
            PlayerUiStyle.Glass -> Color.White.copy(alpha = 0.18f)
            PlayerUiStyle.Cinema -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
          },
        )
      },
  ) {
    Icon(
      imageVector = icon,
      contentDescription = title,
      tint = color ?: MaterialTheme.colorScheme.onSurface,
      modifier =
        Modifier
          .padding(
            horizontal = if (asta) 7.dp else MaterialTheme.spacing.small,
            vertical = if (asta) 7.dp else MaterialTheme.spacing.small,
          )
          .size(if (asta) 18.dp else 20.dp),
    )
  }
}

@Composable
fun ControlsGroup(
  modifier: Modifier = Modifier,
  content: @Composable RowScope.() -> Unit,
) {
  val spacing = MaterialTheme.spacing

  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement =
      androidx.compose.foundation.layout.Arrangement
        .spacedBy(spacing.extraSmall),
    content = content,
  )
}

@Preview
@Composable
private fun PreviewControlsButton() {
  ControlsButton(
    Icons.Default.CatchingPokemon,
    onClick = {},
  )
}
