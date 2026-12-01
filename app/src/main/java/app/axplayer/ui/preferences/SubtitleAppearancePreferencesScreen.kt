package app.axplayer.ui.preferences

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.BorderStyle
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatColorText
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.axplayer.R
import app.axplayer.preferences.SubtitleJustification
import app.axplayer.preferences.SubtitlesPreferences
import app.axplayer.preferences.preference.collectAsState
import app.axplayer.presentation.Screen
import app.axplayer.presentation.components.SliderItem
import app.axplayer.ui.player.controls.components.panels.SubtitlesBorderStyle
import app.axplayer.ui.player.controls.components.panels.SubtitlesColorPicker
import app.axplayer.ui.utils.LocalBackStack
import app.axplayer.utils.media.loadCustomFontEntries
import kotlinx.serialization.Serializable
import me.zhanghai.compose.preference.ListPreference
import me.zhanghai.compose.preference.ListPreferenceType
import me.zhanghai.compose.preference.Preference
import me.zhanghai.compose.preference.ProvidePreferenceLocals
import me.zhanghai.compose.preference.SwitchPreference
import org.koin.compose.koinInject

/**
 * Subtitle customization in Settings.
 *
 * Everything here is stored in [SubtitlesPreferences] and applied by the player
 * when a video is opened, so subtitles can be styled without starting playback.
 */
@Serializable
object SubtitleAppearancePreferencesScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val preferences = koinInject<SubtitlesPreferences>()
    val backstack = LocalBackStack.current
    val context = LocalContext.current

    var fonts by remember { mutableStateOf(listOf<String>()) }
    LaunchedEffect(Unit) {
      fonts = loadCustomFontEntries(context).map { it.familyName }.distinct()
    }

    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = stringResource(R.string.pref_sub_customize_title),
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.primary,
            )
          },
          navigationIcon = {
            IconButton(onClick = backstack::removeLastOrNull) {
              Icon(
                Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
              )
            }
          },
        )
      },
    ) { padding ->
      ProvidePreferenceLocals {
        LazyColumn(
          modifier =
            Modifier
              .fillMaxSize()
              .padding(padding),
        ) {
          item {
            SubtitlePreview(preferences)
          }

          item {
            PreferenceSectionHeader(title = stringResource(R.string.player_sheets_sub_typography_card_title))
          }

          item {
            PreferenceCard {
              val fontOptions = remember(fonts) { listOf("") + fonts }
              val currentFont by preferences.font.collectAsState()
              ListPreference(
                currentFont,
                onValueChange = preferences.font::set,
                title = { Text(stringResource(R.string.player_sheets_sub_typography_font)) },
                summary = {
                  Text(
                    if (currentFont.isBlank()) {
                      stringResource(R.string.pref_sub_font_default)
                    } else {
                      currentFont
                    },
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
                values = fontOptions,
                valueToText = { AnnotatedString(it.ifBlank { "Default" }) },
                type = ListPreferenceType.DROPDOWN_MENU,
                icon = { Icon(Icons.Default.FormatColorText, null) },
              )

              PreferenceDivider()

              val fontSize by preferences.fontSize.collectAsState()
              SliderItem(
                label = stringResource(R.string.player_sheets_sub_typography_font_size),
                value = fontSize,
                valueText = fontSize.toString(),
                onChange = { preferences.fontSize.set(it) },
                max = 100,
                min = 1,
                icon = { Icon(Icons.Default.FormatSize, null) },
              )

              PreferenceDivider()

              val subScale by preferences.subScale.collectAsState()
              SliderItem(
                label = stringResource(R.string.player_sheets_sub_scale),
                value = subScale,
                valueText = String.format(java.util.Locale.US, "%.2f", subScale),
                onChange = { preferences.subScale.set(it) },
                max = 5f,
                min = 0.5f,
                steps = 8,
                icon = { Icon(Icons.Default.FormatSize, null) },
              )

              PreferenceDivider()

              val bold by preferences.bold.collectAsState()
              SwitchPreference(
                value = bold,
                onValueChange = { preferences.bold.set(it) },
                title = { Text(stringResource(R.string.pref_sub_bold)) },
                icon = { Icon(Icons.Default.FormatBold, null) },
              )

              PreferenceDivider()

              val italic by preferences.italic.collectAsState()
              SwitchPreference(
                value = italic,
                onValueChange = { preferences.italic.set(it) },
                title = { Text(stringResource(R.string.pref_sub_italic)) },
                icon = { Icon(Icons.Default.FormatItalic, null) },
              )

              PreferenceDivider()

              val justification by preferences.justification.collectAsState()
              Box(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
              ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text(
                    stringResource(R.string.pref_sub_alignment),
                    style = MaterialTheme.typography.titleMedium,
                  )
                  androidx.compose.foundation.layout.Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    SubtitleJustification.entries.forEach { option ->
                      FilterChip(
                        selected = justification == option,
                        onClick = { preferences.justification.set(option) },
                        label = { Icon(option.icon, contentDescription = option.value) },
                      )
                    }
                  }
                }
              }

              PreferenceDivider()

              val borderStyle by preferences.borderStyle.collectAsState()
              ListPreference(
                borderStyle,
                onValueChange = preferences.borderStyle::set,
                title = { Text(stringResource(R.string.player_sheets_subtitles_border_style)) },
                summary = { Text(stringResource(borderStyle.titleRes)) },
                values = SubtitlesBorderStyle.entries,
                valueToText = { AnnotatedString(context.getString(it.titleRes)) },
                type = ListPreferenceType.DROPDOWN_MENU,
                icon = { Icon(Icons.Default.BorderStyle, null) },
              )

              PreferenceDivider()

              val borderSize by preferences.borderSize.collectAsState()
              SliderItem(
                label = stringResource(R.string.player_sheets_sub_typography_border_size),
                value = borderSize,
                valueText = borderSize.toString(),
                onChange = { preferences.borderSize.set(it) },
                max = 20,
                icon = { Icon(Icons.Default.BorderColor, null) },
              )

              PreferenceDivider()

              val shadowOffset by preferences.shadowOffset.collectAsState()
              SliderItem(
                label = stringResource(R.string.player_sheets_subtitles_shadow_offset),
                value = shadowOffset,
                valueText = shadowOffset.toString(),
                onChange = { preferences.shadowOffset.set(it) },
                max = 100,
                icon = { Icon(Icons.Default.BorderColor, null) },
              )
            }
          }

          item {
            PreferenceSectionHeader(title = stringResource(R.string.player_sheets_sub_colors_card_title))
          }

          item {
            SubtitleColorSettings(preferences)
          }

          item {
            PreferenceSectionHeader(title = stringResource(R.string.pref_sub_layout_title))
          }

          item {
            PreferenceCard {
              val subPos by preferences.subPos.collectAsState()
              SliderItem(
                label = stringResource(R.string.player_sheets_sub_position),
                value = subPos,
                valueText = subPos.toString(),
                onChange = { preferences.subPos.set(it) },
                max = 150,
                icon = { Icon(Icons.Default.Tune, null) },
              )

              PreferenceDivider()

              val scaleByWindow by preferences.scaleByWindow.collectAsState()
              SwitchPreference(
                value = scaleByWindow,
                onValueChange = { preferences.scaleByWindow.set(it) },
                title = { Text(stringResource(R.string.player_sheets_sub_scale_by_window)) },
                summary = {
                  Text(
                    stringResource(R.string.player_sheets_sub_scale_by_window_summary),
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
              )

              PreferenceDivider()

              val overrideAss by preferences.overrideAssSubs.collectAsState()
              SwitchPreference(
                value = overrideAss,
                onValueChange = { preferences.overrideAssSubs.set(it) },
                title = { Text(stringResource(R.string.player_sheets_sub_override_ass)) },
                summary = {
                  Text(
                    stringResource(R.string.player_sheets_sub_override_ass_subtitle),
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
              )

              PreferenceDivider()

              Preference(
                title = { Text(stringResource(R.string.pref_sub_reset_title)) },
                summary = {
                  Text(
                    stringResource(R.string.pref_sub_reset_summary),
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
                onClick = { resetSubtitleStyle(preferences) },
                icon = { Icon(Icons.Default.Restore, null) },
              )
            }
          }

          item {
            Text(
              text = stringResource(R.string.pref_sub_applied_on_playback),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.outline,
              modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SubtitleColorSettings(preferences: SubtitlesPreferences) {
  var selected by remember { mutableStateOf(0) }
  val colors =
    listOf(
      stringResource(R.string.player_sheets_subtitles_color_text) to preferences.textColor,
      stringResource(R.string.player_sheets_subtitles_color_border) to preferences.borderColor,
      stringResource(R.string.player_sheets_subtitles_color_background) to preferences.backgroundColor,
    )
  val current by colors[selected].second.collectAsState()

  PreferenceCard {
    androidx.compose.foundation.layout.Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      colors.forEachIndexed { index, entry ->
        FilterChip(
          selected = selected == index,
          onClick = { selected = index },
          label = { Text(entry.first) },
        )
      }
    }
    SubtitlesColorPicker(
      color = current,
      onColorChange = { colors[selected].second.set(it) },
    )
  }
}

@Composable
private fun SubtitlePreview(preferences: SubtitlesPreferences) {
  val fontSize by preferences.fontSize.collectAsState()
  val subScale by preferences.subScale.collectAsState()
  val bold by preferences.bold.collectAsState()
  val italic by preferences.italic.collectAsState()
  val justification by preferences.justification.collectAsState()
  val textColor by preferences.textColor.collectAsState()
  val borderColor by preferences.borderColor.collectAsState()
  val backgroundColor by preferences.backgroundColor.collectAsState()
  val borderStyle by preferences.borderStyle.collectAsState()
  val subPos by preferences.subPos.collectAsState()

  val previewSize = (18f * (fontSize / 55f) * subScale).coerceIn(9f, 34f)

  Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
    Text(
      stringResource(R.string.pref_sub_preview),
      style = MaterialTheme.typography.titleMedium,
      modifier = Modifier.padding(bottom = 8.dp),
    )
    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .heightIn(min = 150.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(
            Brush.verticalGradient(
              listOf(Color(0xFF2A3342), Color(0xFF11161D)),
            ),
          ),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = stringResource(R.string.pref_sub_preview_text),
        color = Color(textColor),
        fontSize = previewSize.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        fontStyle = if (italic) androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal,
        textAlign =
          when (justification) {
            SubtitleJustification.Left -> TextAlign.Left
            SubtitleJustification.Right -> TextAlign.Right
            SubtitleJustification.Center -> TextAlign.Center
            SubtitleJustification.Auto -> TextAlign.Center
          },
        modifier =
          Modifier
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .padding(bottom = ((150 - subPos).coerceIn(0, 150) * 0.5f).dp)
            .background(
              Color(backgroundColor),
              if (borderStyle == SubtitlesBorderStyle.OpaqueBox) RoundedCornerShape(4.dp) else RoundedCornerShape(0.dp),
            )
            .padding(horizontal = 6.dp, vertical = 2.dp),
        style =
          androidx.compose.ui.text.TextStyle(
            shadow =
              androidx.compose.ui.graphics.Shadow(
                color = Color(borderColor),
                offset = androidx.compose.ui.geometry.Offset(2f, 2f),
                blurRadius = 2f,
              ),
          ),
      )
    }
  }
}

private fun resetSubtitleStyle(preferences: SubtitlesPreferences) {
  preferences.font.set("")
  preferences.fontSize.set(55)
  preferences.subScale.set(1f)
  preferences.bold.set(false)
  preferences.italic.set(false)
  preferences.justification.set(SubtitleJustification.Auto)
  preferences.borderStyle.set(SubtitlesBorderStyle.OutlineAndShadow)
  preferences.borderSize.set(3)
  preferences.shadowOffset.set(0)
  preferences.textColor.set(Color.White.toArgb())
  preferences.borderColor.set(Color.Black.toArgb())
  preferences.backgroundColor.set(Color.Transparent.toArgb())
  preferences.subPos.set(100)
  preferences.overrideAssSubs.set(false)
  preferences.scaleByWindow.set(true)
}
