package app.axplayer.ui.player.controls.components.sheets

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.axplayer.R
import app.axplayer.domain.subtitles.MediaSearchResult
import app.axplayer.domain.subtitles.OnlineSubtitle
import app.axplayer.domain.subtitles.OnlineSubtitleRepository
import app.axplayer.preferences.SubtitlesPreferences
import app.axplayer.preferences.preference.collectAsState
import app.axplayer.presentation.components.PlayerSideSheet
import app.axplayer.ui.theme.spacing
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import java.io.File

/**
 * In-player online subtitle search: type (or keep) a title, pick the matching movie or
 * episode, then download a subtitle straight into the player without leaving the app.
 */
@Composable
fun OnlineSubtitleSheet(
  mediaTitle: String,
  onDismissRequest: () -> Unit,
  onSubtitleSelected: (Uri) -> Unit,
) {
  PlayerSideSheet(onDismissRequest = onDismissRequest) {
    OnlineSubtitleSearchContent(
      mediaTitle = mediaTitle,
      onDismissRequest = onDismissRequest,
      onSubtitleSelected = onSubtitleSelected,
    )
  }
}

@Composable
fun OnlineSubtitleSearchContent(
  mediaTitle: String,
  onDismissRequest: () -> Unit,
  onSubtitleSelected: (Uri) -> Unit,
  modifier: Modifier = Modifier,
  embedded: Boolean = false,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val focusManager = LocalFocusManager.current
  val subtitlesPreferences = koinInject<SubtitlesPreferences>()
  val onlineSearchEnabled by subtitlesPreferences.onlineSearchEnabled.collectAsState()
  val onlineLanguages by subtitlesPreferences.onlineSearchLanguages.collectAsState()
  val includeHearingImpaired by subtitlesPreferences.onlineSearchIncludeHi.collectAsState()

  val detectedEpisode = remember(mediaTitle) { OnlineSubtitleRepository.detectEpisode(mediaTitle) }
  var query by remember(mediaTitle) { mutableStateOf(OnlineSubtitleRepository.buildQuery(mediaTitle)) }
  var titles by remember { mutableStateOf(listOf<MediaSearchResult>()) }
  var selectedTitle by remember { mutableStateOf<MediaSearchResult?>(null) }
  var subtitles by remember { mutableStateOf(listOf<OnlineSubtitle>()) }
  var languageFilter by remember { mutableStateOf<String?>(null) }
  var searchingTitles by remember { mutableStateOf(false) }
  var loadingSubtitles by remember { mutableStateOf(false) }
  var downloadingId by remember { mutableStateOf<String?>(null) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  fun loadSubtitles(media: MediaSearchResult) {
    selectedTitle = media
    subtitles = emptyList()
    languageFilter = null
    errorMessage = null
    scope.launch {
      loadingSubtitles = true
      runCatching { OnlineSubtitleRepository.listSubtitles(media) }
        .onSuccess { result ->
          val visible = if (includeHearingImpaired) result else result.filterNot { it.hearingImpaired }
          subtitles = visible
          val onlineCodes =
            onlineLanguages
              .split(",")
              .map { it.trim().lowercase() }
              .filter { it.isNotEmpty() }
              .map { OnlineSubtitleRepository.normalizeLanguageCode(it) }
          val preferenceCodes =
            subtitlesPreferences.preferredLanguages.get()
              .split(",")
              .map { it.trim().lowercase() }
              .filter { it.isNotEmpty() }
              .map { OnlineSubtitleRepository.normalizeLanguageCode(it) }
          languageFilter = (onlineCodes.ifEmpty { preferenceCodes }).firstOrNull { code -> visible.any { it.languageCode == code } }
        }
        .onFailure {
          errorMessage = it.message
        }
      loadingSubtitles = false
    }
  }

  fun searchTitles() {
    val trimmed = query.trim()
    if (trimmed.isBlank()) return
    focusManager.clearFocus()
    scope.launch {
      searchingTitles = true
      errorMessage = null
      selectedTitle = null
      subtitles = emptyList()
      runCatching {
        OnlineSubtitleRepository.searchTitles(trimmed, detectedEpisode?.first, detectedEpisode?.second)
      }.onSuccess { result ->
        titles = result
        if (result.size == 1) loadSubtitles(result.first())
      }.onFailure {
        titles = emptyList()
        errorMessage = it.message
      }
      searchingTitles = false
    }
  }

  fun downloadSubtitle(subtitle: OnlineSubtitle) {
    downloadingId = subtitle.id
    errorMessage = null
    scope.launch {
      runCatching {
        val bytes = OnlineSubtitleRepository.download(subtitle.url)
        val directory = File(context.filesDir, "subtitles")
        directory.mkdirs()
        val fileName = OnlineSubtitleRepository.sanitizeFileName(subtitle.fileName)
        val file = File(directory, fileName)
        file.writeBytes(bytes)
        file
      }.onSuccess { file ->
        onSubtitleSelected(Uri.fromFile(file))
      }.onFailure {
        errorMessage = it.message
      }
      downloadingId = null
    }
  }

  LaunchedEffect(mediaTitle, onlineSearchEnabled) {
    if (onlineSearchEnabled && query.isNotBlank()) searchTitles()
  }

  Column(modifier = modifier.fillMaxSize().padding(horizontal = MaterialTheme.spacing.medium)) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = MaterialTheme.spacing.small, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (selectedTitle != null) {
          IconButton(onClick = { selectedTitle = null }, modifier = Modifier.size(36.dp)) {
            Icon(
              Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(R.string.online_sub_back),
              modifier = Modifier.size(20.dp),
            )
          }
        } else {
          Icon(Icons.Default.Subtitles, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
        }
        Text(
          text = selectedTitle?.displayTitle() ?: stringResource(R.string.online_sub_sheet_title),
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
      if (!embedded) {
        IconButton(onClick = onDismissRequest, modifier = Modifier.size(32.dp)) {
          Icon(
            Icons.Default.Close,
            contentDescription = stringResource(R.string.online_sub_close),
            modifier = Modifier.size(18.dp),
          )
        }
      }
      }

      if (selectedTitle == null) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(bottom = MaterialTheme.spacing.extraSmall),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodySmall,
            label = { Text(stringResource(R.string.online_sub_search_hint), style = MaterialTheme.typography.bodySmall) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
              if (query.isNotEmpty()) {
                IconButton(onClick = { query = "" }, modifier = Modifier.size(32.dp)) {
                  Icon(
                    Icons.Default.Close,
                    contentDescription = stringResource(R.string.online_sub_clear),
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { searchTitles() }),
          )
          FilledTonalIconButton(
            onClick = { searchTitles() },
            enabled = !searchingTitles,
            modifier = Modifier.size(40.dp),
          ) {
            Icon(Icons.Default.Search, contentDescription = stringResource(R.string.online_sub_search_action), modifier = Modifier.size(18.dp))
          }
        }
      }

      when {
        !onlineSearchEnabled -> {
          val message = stringResource(R.string.online_sub_disabled)
          EmptyState(message)
        }

        searchingTitles || loadingSubtitles -> {
          Row(
            modifier = Modifier.fillMaxWidth().padding(MaterialTheme.spacing.large),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(MaterialTheme.spacing.small))
            Text(stringResource(if (searchingTitles) R.string.online_sub_searching else R.string.online_sub_loading), style = MaterialTheme.typography.bodyMedium)
          }
        }

        selectedTitle != null -> {
          LanguageFilterRow(
            subtitles = subtitles,
            selected = languageFilter,
            onSelect = { languageFilter = it },
          )
          val visible = if (languageFilter == null) subtitles else subtitles.filter { it.languageCode == languageFilter }
          // Rank by how closely the release name matches the file being played, so a
          // subtitle from the same cut (and therefore the same timing) surfaces first.
          val ranked = remember(visible, mediaTitle) {
            visible.sortedByDescending { OnlineSubtitleRepository.matchScore(mediaTitle, it) }
          }
          val bestMatch =
            ranked
              .firstOrNull()
              ?.takeIf { OnlineSubtitleRepository.matchScore(mediaTitle, it) >= 3 }
          if (bestMatch != null) {
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
              modifier = Modifier.fillMaxWidth().padding(bottom = MaterialTheme.spacing.extraSmall),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = MaterialTheme.spacing.small, vertical = MaterialTheme.spacing.extraSmall),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = stringResource(R.string.online_sub_best_match),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Text(
                    text = bestMatch.fileName,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                TextButton(onClick = { downloadSubtitle(bestMatch) }, enabled = downloadingId == null) {
                  Text(stringResource(R.string.online_sub_use))
                }
              }
            }
          }
          if (visible.isEmpty()) {
            val message = stringResource(R.string.online_sub_no_subtitles)
            EmptyState(message)
          } else {
            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
              items(ranked, key = { it.id + it.url }) { subtitle ->
                SubtitleRow(
                  subtitle = subtitle,
                  isDownloading = downloadingId == subtitle.id,
                  enabled = downloadingId == null,
                  isFileMatch = OnlineSubtitleRepository.matchScore(mediaTitle, subtitle) >= 3,
                  onClick = { downloadSubtitle(subtitle) },
                )
              }
            }
          }
        }

        titles.isEmpty() -> {
          val message = errorMessage ?: stringResource(R.string.online_sub_no_results)
          EmptyState(message)
        }

        else -> {
          Column {
            Text(
              text = stringResource(R.string.online_sub_pick_title),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(vertical = MaterialTheme.spacing.extraSmall),
            )
            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
              items(titles, key = { it.imdbId + it.type }) { title ->
                TitleRow(title = title, onClick = { loadSubtitles(title) })
              }
            }
          }
        }
      }

      if (errorMessage != null && titles.isNotEmpty() && selectedTitle == null) {
        Text(
          text = errorMessage.orEmpty(),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
          modifier = Modifier.padding(vertical = MaterialTheme.spacing.extraSmall),
        )
      }

      Spacer(Modifier.height(MaterialTheme.spacing.medium))
    }
}

@Composable
private fun LanguageFilterRow(
  subtitles: List<OnlineSubtitle>,
  selected: String?,
  onSelect: (String?) -> Unit,
) {
  if (subtitles.isEmpty()) return
  val languages = remember(subtitles) {
    subtitles.map { it.languageCode to it.languageName }.distinct().sortedBy { it.second }
  }
  LazyRow(
    modifier = Modifier.fillMaxWidth().padding(vertical = MaterialTheme.spacing.extraSmall),
    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
  ) {
    item {
      FilterChip(
        selected = selected == null,
        onClick = { onSelect(null) },
        label = { Text(stringResource(R.string.online_sub_all_languages), style = MaterialTheme.typography.labelSmall) },
      )
    }
    items(languages, key = { it.first }) { language ->
      FilterChip(
        selected = selected == language.first,
        onClick = { onSelect(language.first) },
        label = { Text(language.second, style = MaterialTheme.typography.labelSmall) },
      )
    }
  }
}

@Composable
private fun TitleRow(
  title: MediaSearchResult,
  onClick: () -> Unit,
) {
  Column {
    Row(
      modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = MaterialTheme.spacing.small),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title.displayTitle(),
          style = MaterialTheme.typography.bodyMedium,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = if (title.isSeries) {
            stringResource(R.string.online_sub_series) + " " + stringResource(R.string.online_sub_episode_marker, title.season ?: 0, title.episode ?: 0)
          } else {
            stringResource(R.string.online_sub_movie)
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
  }
}

@Composable
private fun SubtitleRow(
  subtitle: OnlineSubtitle,
  isDownloading: Boolean,
  enabled: Boolean,
  isFileMatch: Boolean,
  onClick: () -> Unit,
) {
  Column {
    Row(
      modifier = Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(vertical = MaterialTheme.spacing.small),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = subtitle.fileName,
          style = MaterialTheme.typography.bodySmall,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = buildString {
            append(subtitle.languageName)
            if (subtitle.format.isNotBlank()) {
              append(" - ")
              append(subtitle.format)
            }
            if (subtitle.hearingImpaired) {
              append(" - HI")
            }
          },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (isFileMatch) {
          Text(
            text = stringResource(R.string.online_sub_file_match),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
      if (isDownloading) {
        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
      } else {
        IconButton(onClick = onClick, enabled = enabled) {
          Icon(Icons.Default.Download, contentDescription = stringResource(R.string.online_sub_download))
        }
      }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
  }
}

@Composable
private fun EmptyState(message: String) {
  Text(
    text = message,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.fillMaxWidth().padding(vertical = MaterialTheme.spacing.medium),
  )
}
