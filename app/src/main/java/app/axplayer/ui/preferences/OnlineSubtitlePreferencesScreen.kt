package app.axplayer.ui.preferences

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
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
import app.axplayer.preferences.SubtitlesPreferences
import app.axplayer.preferences.preference.collectAsState
import app.axplayer.presentation.Screen
import app.axplayer.ui.utils.LocalBackStack
import kotlinx.serialization.Serializable
import me.zhanghai.compose.preference.Preference
import me.zhanghai.compose.preference.ProvidePreferenceLocals
import me.zhanghai.compose.preference.SwitchPreference
import org.koin.compose.koinInject

data class OnlineSubtitleLanguage(
  val code: String,
  val label: String,
)

val onlineSubtitleLanguages =
  listOf(
    OnlineSubtitleLanguage("eng", "English"),
    OnlineSubtitleLanguage("mal", "Malayalam"),
    OnlineSubtitleLanguage("tam", "Tamil"),
    OnlineSubtitleLanguage("tel", "Telugu"),
    OnlineSubtitleLanguage("hin", "Hindi"),
    OnlineSubtitleLanguage("kan", "Kannada"),
    OnlineSubtitleLanguage("ben", "Bengali"),
    OnlineSubtitleLanguage("mar", "Marathi"),
    OnlineSubtitleLanguage("guj", "Gujarati"),
    OnlineSubtitleLanguage("pan", "Punjabi"),
    OnlineSubtitleLanguage("urd", "Urdu"),
    OnlineSubtitleLanguage("ara", "Arabic"),
    OnlineSubtitleLanguage("spa", "Spanish"),
    OnlineSubtitleLanguage("fre", "French"),
    OnlineSubtitleLanguage("ger", "German"),
    OnlineSubtitleLanguage("ita", "Italian"),
    OnlineSubtitleLanguage("por", "Portuguese"),
    OnlineSubtitleLanguage("pob", "Portuguese (Brazil)"),
    OnlineSubtitleLanguage("rus", "Russian"),
    OnlineSubtitleLanguage("dut", "Dutch"),
    OnlineSubtitleLanguage("pol", "Polish"),
    OnlineSubtitleLanguage("tur", "Turkish"),
    OnlineSubtitleLanguage("jpn", "Japanese"),
    OnlineSubtitleLanguage("kor", "Korean"),
    OnlineSubtitleLanguage("chi", "Chinese"),
    OnlineSubtitleLanguage("vie", "Vietnamese"),
    OnlineSubtitleLanguage("tha", "Thai"),
    OnlineSubtitleLanguage("ind", "Indonesian"),
    OnlineSubtitleLanguage("may", "Malay"),
    OnlineSubtitleLanguage("ukr", "Ukrainian"),
    OnlineSubtitleLanguage("gre", "Greek"),
    OnlineSubtitleLanguage("heb", "Hebrew"),
    OnlineSubtitleLanguage("swe", "Swedish"),
    OnlineSubtitleLanguage("nor", "Norwegian"),
    OnlineSubtitleLanguage("dan", "Danish"),
    OnlineSubtitleLanguage("fin", "Finnish"),
    OnlineSubtitleLanguage("cze", "Czech"),
    OnlineSubtitleLanguage("hun", "Hungarian"),
    OnlineSubtitleLanguage("rum", "Romanian"),
    OnlineSubtitleLanguage("cat", "Catalan"),
    OnlineSubtitleLanguage("srp", "Serbian"),
    OnlineSubtitleLanguage("hrv", "Croatian"),
    OnlineSubtitleLanguage("slo", "Slovak"),
    OnlineSubtitleLanguage("slv", "Slovenian"),
    OnlineSubtitleLanguage("bul", "Bulgarian"),
    OnlineSubtitleLanguage("fil", "Filipino"),
    OnlineSubtitleLanguage("swa", "Swahili"),
  )

@Serializable
object OnlineSubtitlePreferencesScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val backstack = LocalBackStack.current
    val preferences = koinInject<SubtitlesPreferences>()

    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = stringResource(R.string.pref_online_subtitles),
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
        val enabled by preferences.onlineSearchEnabled.collectAsState()
        val includeHi by preferences.onlineSearchIncludeHi.collectAsState()
        val selectedLanguages by preferences.onlineSearchLanguages.collectAsState()
        var showLanguageDialog by remember { mutableStateOf(false) }

        val codes =
          remember(selectedLanguages) {
            selectedLanguages.split(",").map { it.trim() }.filter { it.isNotEmpty() }
          }
        val languageSummary =
          if (codes.isEmpty()) {
            stringResource(R.string.pref_online_subtitles_languages_all)
          } else {
            codes
              .map { code -> onlineSubtitleLanguages.firstOrNull { it.code == code }?.label ?: code }
              .joinToString(", ")
          }

        LazyColumn(
          modifier = Modifier.fillMaxSize().padding(padding),
        ) {
          item {
            PreferenceSectionHeader(title = stringResource(R.string.pref_online_subtitles_search_section))
          }

          item {
            PreferenceCard {
              SwitchPreference(
                value = enabled,
                onValueChange = { preferences.onlineSearchEnabled.set(it) },
                title = { Text(stringResource(R.string.pref_online_subtitles_enabled_title)) },
                summary = {
                  Text(
                    stringResource(R.string.pref_online_subtitles_enabled_summary),
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
              )

              PreferenceDivider()

              SwitchPreference(
                value = includeHi,
                onValueChange = { preferences.onlineSearchIncludeHi.set(it) },
                title = { Text(stringResource(R.string.pref_online_subtitles_hi_title)) },
                summary = {
                  Text(
                    stringResource(R.string.pref_online_subtitles_hi_summary),
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
              )
            }
          }

          item {
            PreferenceSectionHeader(title = stringResource(R.string.pref_online_subtitles_languages_section))
          }

          item {
            PreferenceCard {
              Preference(
                title = { Text(stringResource(R.string.pref_online_subtitles_languages_title)) },
                summary = {
                  Text(
                    languageSummary,
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
                onClick = { showLanguageDialog = true },
              )
            }
          }

          item {
            PreferenceSectionHeader(title = stringResource(R.string.pref_online_subtitles_provider_section))
          }

          item {
            PreferenceCard {
              Preference(
                title = { Text(stringResource(R.string.pref_online_subtitles_provider_title)) },
                summary = {
                  Text(
                    stringResource(R.string.pref_online_subtitles_provider_summary),
                    color = MaterialTheme.colorScheme.outline,
                  )
                },
              )
            }
          }
        }

        if (showLanguageDialog) {
          AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(stringResource(R.string.pref_online_subtitles_languages_title)) },
            text = {
              LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                items(onlineSubtitleLanguages, key = { it.code }) { language ->
                  Row(
                    modifier =
                      Modifier
                        .fillMaxWidth()
                        .clickable {
                          val next =
                            if (codes.contains(language.code)) {
                              codes.filterNot { it == language.code }
                            } else {
                              codes + language.code
                            }
                          preferences.onlineSearchLanguages.set(next.joinToString(","))
                        }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Checkbox(
                      checked = codes.contains(language.code),
                      onCheckedChange = {
                        val next =
                          if (codes.contains(language.code)) {
                            codes.filterNot { it == language.code }
                          } else {
                            codes + language.code
                          }
                        preferences.onlineSearchLanguages.set(next.joinToString(","))
                      },
                    )
                    Text(language.label, style = MaterialTheme.typography.bodyLarge)
                  }
                }
              }
            },
            confirmButton = {
              TextButton(onClick = { showLanguageDialog = false }) {
                Text(stringResource(R.string.done))
              }
            },
            dismissButton = {
              TextButton(
                onClick = {
                  preferences.onlineSearchLanguages.set("")
                  showLanguageDialog = false
                },
              ) {
                Text(stringResource(R.string.pref_online_subtitles_languages_clear))
              }
            },
          )
        }
      }
    }
  }
}
