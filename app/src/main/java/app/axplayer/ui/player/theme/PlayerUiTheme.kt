package app.axplayer.ui.player.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.axplayer.preferences.AppearancePreferences
import app.axplayer.preferences.PlayerUiStyle
import app.axplayer.preferences.preference.collectAsState
import org.koin.compose.koinInject

val LocalPlayerUiStyle = staticCompositionLocalOf { PlayerUiStyle.Classic }

/** Selectable looks for every control, sheet and panel inside the player. */
@Composable
fun PlayerUiTheme(content: @Composable () -> Unit) {
  val preferences = koinInject<AppearancePreferences>()
  val style by preferences.playerUiStyle.collectAsState()

  if (style == PlayerUiStyle.Classic) {
    CompositionLocalProvider(LocalPlayerUiStyle provides style) { content() }
    return
  }

  val scheme = when (style) {
    PlayerUiStyle.Asta ->
      darkColorScheme(
        primary = Color(0xFF3D7ED8),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFF0D56C5),
        onPrimaryContainer = Color(0xFFE9F1FF),
        secondary = Color(0xFF9DB4D7),
        onSecondary = Color(0xFF060A12),
        tertiary = Color(0xFF7EB0FF),
        onTertiary = Color(0xFF071120),
        background = Color(0xFF02050B),
        onBackground = Color(0xFFF4F7FD),
        surface = Color(0xFF050A14),
        onSurface = Color(0xFFF4F7FD),
        surfaceVariant = Color(0xFF0C1018),
        onSurfaceVariant = Color(0xFFB9C5D9),
        surfaceContainer = Color(0xFF0C1018),
        surfaceContainerHigh = Color(0xFF111827),
        surfaceContainerHighest = Color(0xFF182130),
        outline = Color(0xFF445066),
        outlineVariant = Color(0xFF232D3D),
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
    PlayerUiStyle.Asta ->
      Shapes(
        extraSmall = RoundedCornerShape(2.dp),
        small = RoundedCornerShape(3.dp),
        medium = RoundedCornerShape(6.dp),
        large = RoundedCornerShape(10.dp),
        extraLarge = RoundedCornerShape(14.dp),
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

  val base = MaterialTheme.typography
  val typography = if (style == PlayerUiStyle.Asta) {
    Typography(
      titleLarge = base.titleLarge.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.4).sp,
      ),
      titleMedium = base.titleMedium.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.2).sp,
      ),
      titleSmall = base.titleSmall.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        letterSpacing = (-0.1).sp,
      ),
      bodyMedium = base.bodyMedium.copy(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
      ),
      bodySmall = base.bodySmall.copy(
        fontFamily = FontFamily.SansSerif,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.1.sp,
      ),
      labelSmall = base.labelSmall.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 9.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.7.sp,
      ),
    )
  } else {
    base
  }

  MaterialTheme(colorScheme = scheme, shapes = shapes, typography = typography) {
    CompositionLocalProvider(LocalPlayerUiStyle provides style) { content() }
  }
}
