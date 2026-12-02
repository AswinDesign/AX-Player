package app.axplayer.presentation.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * A player sheet that slides in from the right edge, matching the look of the
 * in-player side panels instead of covering the video from the bottom.
 * Dismisses on scrim tap or back, after a short slide-out.
 */
@Composable
fun PlayerSideSheet(
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val scope = rememberCoroutineScope()
  var visible by remember { mutableStateOf(false) }

  fun dismiss() {
    if (!visible) return
    scope.launch {
      visible = false
      delay(240)
      onDismissRequest()
    }
  }

  LaunchedEffect(Unit) { visible = true }
  BackHandler(enabled = visible) { dismiss() }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.22f))
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = { dismiss() },
      ),
  ) {
    val portrait = maxHeight > maxWidth
    val sheetWidth =
      if (portrait) {
        minOf(maxWidth * 0.9f, 380.dp)
      } else {
        minOf(maxWidth * 0.52f, 380.dp)
      }
    AnimatedVisibility(
      visible = visible,
      enter = slideInHorizontally(animationSpec = tween(260)) { it } + fadeIn(tween(180)),
      exit = slideOutHorizontally(animationSpec = tween(220)) { it } + fadeOut(tween(160)),
      modifier = Modifier.align(Alignment.CenterEnd),
    ) {
      Surface(
        modifier = modifier
          .fillMaxHeight()
          .width(sheetWidth)
          .windowInsetsPadding(WindowInsets.systemBars)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          ),
        shape = RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          content()
        }
      }
    }
  }
}
