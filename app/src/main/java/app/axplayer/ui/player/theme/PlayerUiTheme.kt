package app.axplayer.ui.player.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.axplayer.preferences.AppearancePreferences
import app.axplayer.preferences.PlayerUiStyle
import app.axplayer.preferences.preference.collectAsState
import org.koin.compose.koinInject

val LocalPlayerUiStyle = staticCompositionLocalOf { PlayerUiStyle.Classic }

/** Four selectable looks for every control, sheet and panel inside the player. */
@Composable
fun PlayerUiTheme(content: @Composable () -> Unit) {
  val preferences = koinInject<AppearancePreferences>()
  val style by preferences.playerUiStyle.collectAsState()

  if (style == PlayerUiStyle.Classic) {
    CompositionLocalProvider(LocalPlayerUiStyle provides style) { content() }
    return
  }

  val scheme = when (style) {
    PlayerUiStyle.Minimal ->
      darkColorScheme(
        primary = Color(0xFFF4F4F6),
        onPrimary = Color(0xFF0A0A0C),
        secondary = Color(0xFFB4B4BE),
        tertiary = Color(0xFF8E8E99),
        background = Color(0xFF000000),
        onBackground = Color(0xFFF4F4F6),
        surface = Color(0xFF0C0C0E),
        onSurface = Color(0xFFF4F4F6),
        surfaceContainer = Color(0xFF141417),
        surfaceContainerHigh = Color(0xFF1B1B1F),
        surfaceContainerHighest = Color(0xFF232328),
        outline = Color(0xFF4A4A52),
        outlineVariant = Color(0xFF2A2A30),
      )
    PlayerUiStyle.Glass ->
      darkColorScheme(
        primary = Color(0xFF67E8F9),
        onPrimary = Color(0xFF04232A),
        secondary = Color(0xFFA78BFA),
        tertiary = Color(0xFFF0ABFC),
        background = Color(0xFF04060C),
        onBackground = Color(0xFFEDF7FF),
        surface = Color(0xFF080D18),
        onSurface = Color(0xFFEDF7FF),
        surfaceContainer = Color(0xFF101A2C),
        surfaceContainerHigh = Color(0xFF16233A),
        surfaceContainerHighest = Color(0xFF1B2A45),
        outline = Color(0xFF47617E),
        outlineVariant = Color(0xFF22334A),
      )
    PlayerUiStyle.Cinema ->
      darkColorScheme(
        primary = Color(0xFFF5C56B),
        onPrimary = Color(0xFF2A1B00),
        secondary = Color(0xFFE8A33D),
        tertiary = Color(0xFFFFD9A0),
        background = Color(0xFF070503),
        onBackground = Color(0xFFFFF4E4),
        surface = Color(0xFF100C07),
        onSurface = Color(0xFFFFF4E4),
        surfaceContainer = Color(0xFF1B140C),
        surfaceContainerHigh = Color(0xFF241B0F),
        surfaceContainerHighest = Color(0xFF2D2214),
        outline = Color(0xFF6B5738),
        outlineVariant = Color(0xFF352A1A),
      )
    PlayerUiStyle.Classic -> MaterialTheme.colorScheme
  }

  val shapes = when (style) {
    PlayerUiStyle.Minimal ->
      Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(10.dp),
        large = RoundedCornerShape(14.dp),
        extraLarge = RoundedCornerShape(20.dp),
      )
    PlayerUiStyle.Glass ->
      Shapes(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(16.dp),
        medium = RoundedCornerShape(22.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(36.dp),
      )
    PlayerUiStyle.Cinema ->
      Shapes(
        extraSmall = RoundedCornerShape(6.dp),
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(14.dp),
        large = RoundedCornerShape(18.dp),
        extraLarge = RoundedCornerShape(24.dp),
      )
    PlayerUiStyle.Classic -> MaterialTheme.shapes
  }

  MaterialTheme(colorScheme = scheme, shapes = shapes) {
    CompositionLocalProvider(LocalPlayerUiStyle provides style) { content() }
  }
}