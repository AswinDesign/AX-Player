package app.axplayer.ui.player.controls.components.panels

import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ConstraintLayout
import app.axplayer.R
import app.axplayer.preferences.SubtitlesPreferences
import app.axplayer.presentation.components.OutlinedNumericChooser
import app.axplayer.presentation.components.RepeatingIconButton
import app.axplayer.ui.player.controls.CARDS_MAX_WIDTH
import app.axplayer.ui.player.controls.panelCardsColors
import app.axplayer.ui.theme.spacing
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.delay
import org.koin.compose.koinInject
import org.koin.compose.koinInject
import kotlin.math.roundToInt

@Composable
fun SubtitleDelayPanel(
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
) {
  DraggablePanel(
    modifier = modifier,
    header = {
      SubtitleDelayTitle(onClose = onDismissRequest)
    }
  ) {
    val delay by MPVLib.propDouble["sub-delay"].collectAsState()
    val delayFloat by remember { derivedStateOf { (delay ?: 0.0).toFloat() } }
    val speed by MPVLib.propDouble["sub-speed"].collectAsState()
    val speedFloat by remember { derivedStateOf { (speed ?: 1.0).toFloat() } }
    
    CompactSubtitleDelayContent(
      delay = delayFloat,
      onDelayChange = {
        MPVLib.setPropertyDouble("sub-delay", it.toDouble())
      },
      speed = speedFloat,
      onSpeedChange = { MPVLib.setPropertyDouble("sub-speed", it.toDouble()) },
      onReset = {
        MPVLib.setPropertyDouble("sub-delay", 0.0)
        MPVLib.setPropertyDouble("sub-speed", 1.0)
      },
    )
  }
}

@Composable
private fun CompactSubtitleDelayContent(
  delay: Float,
  onDelayChange: (Float) -> Unit,
  speed: Float,
  onSpeedChange: (Float) -> Unit,
  onReset: () -> Unit,
) {
  Column(
    modifier = Modifier.padding(horizontal = MaterialTheme.spacing.medium, vertical = MaterialTheme.spacing.extraSmall),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    CompactStepper(
      label = stringResource(R.string.player_sheets_sub_delay_card_delay),
      value = if (delay >= 0f) "+%.1f s".format(delay) else "%.1f s".format(delay),
      onDecrease = { onDelayChange(delay - 0.1f) },
      onIncrease = { onDelayChange(delay + 0.1f) },
    )
    CompactStepper(
      label = stringResource(R.string.player_sheets_sub_delay_card_speed),
      value = "%.2f×".format(speed),
      onDecrease = { onSpeedChange((speed - 0.01f).coerceAtLeast(0.1f)) },
      onIncrease = { onSpeedChange((speed + 0.01f).coerceAtMost(10f)) },
    )
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 2.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      listOf(-1f, -0.5f, -0.1f, 0.1f, 0.5f, 1f).forEach { step ->
        Surface(
          onClick = { onDelayChange(delay + step) },
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
          Text(
            text = if (step > 0) "+%.1fs".format(step) else "%.1fs".format(step),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
          )
        }
      }
    }
    var holding by remember { mutableStateOf(false) }
    LaunchedEffect(holding) {
      while (holding) {
        val current = MPVLib.getPropertyDouble("sub-delay") ?: 0.0
        MPVLib.setPropertyDouble("sub-delay", current + 0.03)
        kotlinx.coroutines.delay(60)
      }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.weight(1f).height(36.dp).pointerInput(Unit) {
          detectTapGestures(
            onPress = {
              holding = true
              tryAwaitRelease()
              holding = false
            },
          )
        },
      ) {
        Row(
          modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(Icons.AutoMirrored.Filled.VolumeUp, null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onPrimary)
          Spacer(Modifier.size(5.dp))
          Text(
            stringResource(R.string.player_sheets_sub_delay_subtitle_voice_heard),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimary,
          )
        }
      }
      IconButton(onClick = onReset, modifier = Modifier.size(36.dp)) {
        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.generic_reset), modifier = Modifier.size(18.dp))
      }
    }
    Text(
      text = stringResource(R.string.player_sheets_sub_sync_hint),
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = stringResource(R.string.player_sheets_sub_sync_hint_drift),
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
    )
  }
}

@Composable
private fun CompactStepper(
  label: String,
  value: String,
  onDecrease: () -> Unit,
  onIncrease: () -> Unit,
) {
  Row(modifier = Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
    Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.size(6.dp))
    RepeatingIconButton(onClick = onDecrease, modifier = Modifier.size(30.dp)) {
      Icon(Icons.Default.Remove, null, modifier = Modifier.size(16.dp))
    }
    Spacer(Modifier.size(4.dp))
    RepeatingIconButton(onClick = onIncrease, modifier = Modifier.size(30.dp)) {
      Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
    }
  }
}

@Suppress("LambdaParameterInRestartableEffect") 
@Composable
fun DelayCardContent( // Renamed from DelayCard and removed the Card wrapper
  delay: Float,
  onDelayChange: (Float) -> Unit,
  onApply: () -> Unit,
  onReset: () -> Unit,
  delayType: DelayType,
  extraSettings: @Composable ColumnScope.() -> Unit = {},
) {
    // Note: verticalScroll is now handled by DraggablePanel
    Column(
       Modifier.padding(MaterialTheme.spacing.medium),
       verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
    ) {

       // Whole-second jumps first: a subtitle from another release is usually off by
       // seconds, not tenths.
       Row(
         modifier = Modifier.horizontalScroll(rememberScrollState()),
         horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
       ) {
         listOf(-1f, -0.5f, -0.1f, 0.1f, 0.5f, 1f).forEach { step ->
           AssistChip(
             onClick = { onDelayChange(delay + step) },
             label = { Text(text = if (step > 0) "+%.1fs".format(step) else "%.1fs".format(step)) },
           )
         }
       }
       OutlinedNumericChooser(
         label = { Text(stringResource(R.string.player_sheets_sub_delay_card_delay)) },
         value = delay,
         onChange = onDelayChange,
         step = 0.1f,
         min = Float.NEGATIVE_INFINITY,
         max = Float.POSITIVE_INFINITY,
         suffix = { Text("s") },
         increaseIcon = Icons.Filled.Add,
         decreaseIcon = Icons.Filled.Remove,
         valueFormatter = { "%.1f".format(it) }
       )
       Column(
         modifier = Modifier.animateContentSize(),
       ) { extraSettings() }
       // true (heard -> spotted), false (spotted -> heard)
       var isDirectionPositive by remember { mutableStateOf<Boolean?>(null) }
       Row(
         horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
       ) {
         var timerStart by remember { mutableStateOf<Long?>(null) }
         var finalDelay by remember { mutableStateOf(delay) }
         LaunchedEffect(isDirectionPositive) {
           if (isDirectionPositive == null) {
             onDelayChange(finalDelay)
             return@LaunchedEffect
           }
           finalDelay = delay
           val startTime = System.currentTimeMillis()
           timerStart = startTime
           val startingDelay: Float = finalDelay
           while (isDirectionPositive != null && timerStart != null) {
             val elapsed = System.currentTimeMillis() - startTime
             val direction = isDirectionPositive ?: break
             finalDelay = startingDelay + (if (direction) elapsed / 1000f else -elapsed / 1000f)
             // Arbitrary delay of 20ms
             delay(20)
           }
         }
         Button(
           onClick = {
             isDirectionPositive = if (isDirectionPositive == null) delayType == DelayType.Audio else null
           },
           modifier = Modifier.weight(1f),
           enabled = isDirectionPositive != (delayType == DelayType.Audio),
         ) {
           Text(
             stringResource(
               if (delayType == DelayType.Audio) {
                 R.string.player_sheets_sub_delay_audio_sound_heard
               } else {
                 R.string.player_sheets_sub_delay_subtitle_voice_heard
               },
             ),
           )
         }
         Button(
           onClick = {
             isDirectionPositive = if (isDirectionPositive == null) delayType != DelayType.Audio else null
           },
           modifier = Modifier.weight(1f),
           enabled = isDirectionPositive != (delayType == DelayType.Subtitle),
         ) {
           Text(
             stringResource(
               if (delayType == DelayType.Audio) {
                 R.string.player_sheets_sub_delay_sound_sound_spotted
               } else {
                 R.string.player_sheets_sub_delay_subtitle_text_seen
               },
             ),
           )
         }
       }
       Row(
         horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
       ) {
         Button(
           onClick = onApply,
           modifier = Modifier.weight(1f),
           enabled = isDirectionPositive == null,
         ) {
           Text(stringResource(R.string.player_sheets_delay_set_as_default))
         }
         FilledIconButton(
           onClick = onReset,
           enabled = isDirectionPositive == null,
         ) {
           Icon(Icons.Default.Refresh, null)
         }
       }
    }
}

@Composable
fun SubtitleDelayTitle(
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = MaterialTheme.spacing.medium)
      .padding(top = MaterialTheme.spacing.small),
  ) {
    Text(
      stringResource(R.string.player_sheets_sub_delay_card_title),
      style = MaterialTheme.typography.titleLarge,
    )
    Spacer(Modifier.weight(1f))
    IconButton(onClick = onClose) {
      Icon(Icons.Default.Close, null, modifier = Modifier.size(32.dp))
    }
  }
}

enum class DelayType {
  Audio,
  Subtitle,
}
