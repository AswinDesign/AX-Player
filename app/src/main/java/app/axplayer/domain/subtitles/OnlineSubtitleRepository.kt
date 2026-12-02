package app.axplayer.domain.subtitles

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * A title returned by the metadata search, used as the key for a subtitle lookup.
 */
data class MediaSearchResult(
  val imdbId: String,
  val name: String,
  val year: String,
  val type: String,
  val season: Int? = null,
  val episode: Int? = null,
) {
  val isSeries: Boolean get() = type == "series"

  fun displayTitle(): String = if (year.isBlank()) name else name + " (" + year + ")"
}

/**
 * A single downloadable subtitle entry.
 */
data class OnlineSubtitle(
  val id: String,
  val url: String,
  val languageCode: String,
  val languageName: String,
  val fileName: String,
  val releaseName: String,
  val format: String,
  val hearingImpaired: Boolean,
  val releaseGroup: String = "",
  val fps: Double? = null,
)

/**
 * Key-less online subtitle search.
 *
 * Title lookup goes through Stremio's Cinemeta catalog, subtitle listings and downloads
 * through the public OpenSubtitles v3 addon. Both are plain HTTPS + JSON, which keeps the
 * app free of API keys and of a browser round trip.
 */
object OnlineSubtitleRepository {
  private const val TAG = "OnlineSubtitleRepo"
  private const val CINEMETA_BASE = "https://v3-cinemeta.strem.io"
  private const val OPENSUBTITLES_BASE = "https://opensubtitles-v3.strem.io"

  private val client =
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()

  private val twoLetterToThree =
    mapOf(
      "en" to "eng", "es" to "spa", "fr" to "fre", "de" to "ger", "it" to "ita",
      "pt" to "por", "ru" to "rus", "ar" to "ara", "hi" to "hin", "ta" to "tam",
      "te" to "tel", "ml" to "mal", "kn" to "kan", "bn" to "ben", "ur" to "urd",
      "tr" to "tur", "pl" to "pol", "nl" to "dut", "ja" to "jpn", "ko" to "kor",
      "zh" to "chi", "he" to "heb", "sv" to "swe", "no" to "nor", "da" to "dan",
      "fi" to "fin", "cs" to "cze", "hu" to "hun", "el" to "ell", "ro" to "rum",
      "uk" to "ukr", "vi" to "vie", "th" to "tha", "id" to "ind", "ms" to "may",
      "fa" to "per", "sr" to "srp", "hr" to "hrv", "sk" to "slo", "bg" to "bul",
      "ca" to "cat", "tl" to "tgl", "et" to "est", "lv" to "lav", "lt" to "lit",
      "ka" to "geo", "hy" to "arm", "az" to "aze", "kk" to "kaz", "sw" to "swa",
      "af" to "afr", "sq" to "alb", "mk" to "mac", "bs" to "bos", "sl" to "slv",
    )

  private val languageNames =
    mapOf(
      "eng" to "English", "spa" to "Spanish", "fre" to "French", "fra" to "French",
      "ger" to "German", "deu" to "German", "ita" to "Italian", "por" to "Portuguese",
      "pob" to "Portuguese (BR)", "rus" to "Russian", "ara" to "Arabic", "hin" to "Hindi",
      "tam" to "Tamil", "tel" to "Telugu", "mal" to "Malayalam", "kan" to "Kannada",
      "ben" to "Bengali", "urd" to "Urdu", "tur" to "Turkish", "pol" to "Polish",
      "dut" to "Dutch", "nld" to "Dutch", "jpn" to "Japanese", "kor" to "Korean",
      "chi" to "Chinese", "zho" to "Chinese", "heb" to "Hebrew", "swe" to "Swedish",
      "nor" to "Norwegian", "dan" to "Danish", "fin" to "Finnish", "cze" to "Czech",
      "ces" to "Czech", "hun" to "Hungarian", "ell" to "Greek", "gre" to "Greek",
      "rum" to "Romanian", "ron" to "Romanian", "ukr" to "Ukrainian", "vie" to "Vietnamese",
      "tha" to "Thai", "ind" to "Indonesian", "may" to "Malay", "msa" to "Malay",
      "per" to "Persian", "fas" to "Persian", "srp" to "Serbian", "hrv" to "Croatian",
      "slo" to "Slovak", "slk" to "Slovak", "bul" to "Bulgarian", "cat" to "Catalan",
      "tgl" to "Tagalog", "fil" to "Filipino", "est" to "Estonian", "lav" to "Latvian",
      "lit" to "Lithuanian", "geo" to "Georgian", "kat" to "Georgian", "arm" to "Armenian",
      "aze" to "Azerbaijani", "kaz" to "Kazakh", "swa" to "Swahili", "afr" to "Afrikaans",
      "alb" to "Albanian", "sqi" to "Albanian", "mac" to "Macedonian", "mkd" to "Macedonian",
      "bos" to "Bosnian", "slv" to "Slovenian", "ice" to "Icelandic", "isl" to "Icelandic",
      "bur" to "Burmese", "mya" to "Burmese", "khm" to "Khmer", "lao" to "Lao",
      "nep" to "Nepali", "sin" to "Sinhala", "tuk" to "Turkmen", "uzb" to "Uzbek",
    )

  private val videoExtensions =
    setOf(
      "mkv", "mp4", "avi", "mov", "webm", "m4v", "ts", "m2ts", "flv", "wmv",
      "mpg", "mpeg", "3gp", "m3u8", "m3u", "ogv", "rmvb",
    )

  private val noisyTokens =
    setOf(
      "1080p", "720p", "2160p", "480p", "4k", "8k", "x264", "x265", "h264", "h265",
      "hevc", "avc", "10bit", "8bit", "bluray", "blu-ray", "brrip", "bdrip", "webrip",
      "web", "webdl", "web-dl", "hdtv", "dvdrip", "dvd", "hdrip", "remux", "aac",
      "ac3", "eac3", "dts", "ddp", "dd", "flac", "mp3", "atmos", "truehd", "hdr",
      "hdr10", "sdr", "dv", "dolby", "vision", "proper", "repack", "extended",
      "uncut", "internal", "limited", "multi", "dual", "audio", "subs", "sub",
      "subbed", "dubbed", "amzn", "nf", "dsnp", "hmax", "atvp", "pcok", "itunes",
      "ma", "hq", "uhd", "hd", "sd", "rarbg", "yts", "yify", "galaxyrg",
    )

  private fun get(url: String): String {
    val request = Request.Builder().url(url).header("User-Agent", "AX Player").build()
    client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) throw IllegalStateException("HTTP " + response.code)
      return response.body.string()
    }
  }

  fun normalizeLanguageCode(code: String): String {
    val lower = code.trim().lowercase()
    if (lower.length == 2) return twoLetterToThree[lower] ?: lower
    return lower
  }

  fun languageName(code: String): String = languageNames[code.trim().lowercase()] ?: code.trim().uppercase()

  /**
   * Turns a media title (usually a file name) into a search query. Quality tags, release
   * groups and packed audio tags are stripped so the metadata search can match the real title.
   */
  fun buildQuery(mediaTitle: String): String {
    if (mediaTitle.isBlank()) return ""
    val base = mediaTitle.substringAfterLast("/")
    val ext = base.substringAfterLast(".", "").lowercase()
    val withoutExt = if (ext in videoExtensions) base.substringBeforeLast(".") else base
    val unwrapped = withoutExt.map { ch -> if (ch in "[](){}+") ' ' else ch }.joinToString("")
    val tokens = unwrapped.split(" ", ".", "_", "-", "  ").filter { it.isNotBlank() }
    val meaningful = tokens.filterNot { token ->
      val lower = token.lowercase()
      noisyTokens.contains(lower) ||
        (token.length >= 3 && token.all { it.isDigit() }) ||
        (token.length == 3 && lower.all { it.isDigit() })
    }
    val query = meaningful.joinToString(" ").trim()
    return query.ifBlank { withoutExt.replace("_", " ").replace(".", " ").trim() }
  }

  /**
   * Detects SxxExx or 1x02 style season/episode markers in a file name.
   */
  fun detectEpisode(mediaTitle: String): Pair<Int, Int>? {
    val standard = Regex("(?i)s([0-9]{1,2})[ ._-]?e([0-9]{1,3})").find(mediaTitle)
    if (standard != null) {
      val season = standard.groupValues[1].toIntOrNull()
      val episode = standard.groupValues[2].toIntOrNull()
      if (season != null && episode != null) return season to episode
    }
    val alternate = Regex("(?i)([0-9]{1,2})x([0-9]{2})").find(mediaTitle)
    if (alternate != null) {
      val season = alternate.groupValues[1].toIntOrNull()
      val episode = alternate.groupValues[2].toIntOrNull()
      if (season != null && episode != null) return season to episode
    }
    return null
  }

  /**
   * Searches movies and shows for the given query. Series entries carry the detected
   * season/episode so the subtitle request can be narrowed down to that episode.
   */
  suspend fun searchTitles(
    query: String,
    season: Int?,
    episode: Int?,
  ): List<MediaSearchResult> = withContext(Dispatchers.IO) {
    if (query.isBlank()) return@withContext emptyList()
    val encoded = URLEncoder.encode(query, "UTF-8")
    val hasEpisode = season != null && episode != null
    val types = if (hasEpisode) listOf("series", "movie") else listOf("movie", "series")
    val results = mutableListOf<MediaSearchResult>()
    types.forEach { type ->
      runCatching {
        val url = CINEMETA_BASE + "/catalog/" + type + "/top/search=" + encoded + ".json"
        val json = JSONObject(get(url))
        val metas = json.optJSONArray("metas") ?: JSONArray()
        for (index in 0 until metas.length()) {
          val meta = metas.optJSONObject(index) ?: continue
          val imdbId = meta.optString("id")
          if (!imdbId.startsWith("tt")) continue
          results.add(
            MediaSearchResult(
              imdbId = imdbId,
              name = meta.optString("name"),
              year = meta.optString("releaseInfo"),
              type = type,
              season = if (type == "series") season else null,
              episode = if (type == "series") episode else null,
            ),
          )
        }
      }.onFailure { Log.w(TAG, "Title search failed for type " + type, it) }
    }
    results.distinctBy { it.imdbId }.take(40)
  }

  /**
   * Lists every subtitle the provider knows for the selected title.
   */
  suspend fun listSubtitles(media: MediaSearchResult): List<OnlineSubtitle> = withContext(Dispatchers.IO) {
    val path =
      if (media.isSeries && media.season != null && media.episode != null) {
        "/subtitles/series/" + media.imdbId + ":" + media.season + ":" + media.episode + ".json"
      } else {
        "/subtitles/movie/" + media.imdbId + ".json"
      }
    val json = JSONObject(get(OPENSUBTITLES_BASE + path))
    val entries = json.optJSONArray("subtitles") ?: JSONArray()
    val subtitles = mutableListOf<OnlineSubtitle>()
    for (index in 0 until entries.length()) {
      val entry = entries.optJSONObject(index) ?: continue
      val url = entry.optString("url")
      if (url.isBlank()) continue
      val code = entry.optString("lang").trim().lowercase()
      val fileName = entry.optString("subtitleFileName")
      val releaseName = entry.optString("movieReleaseName")
      val format = entry.optString("releaseFormat")
      val fpsMilli = entry.optDouble("fpsMilli", 0.0)
      subtitles.add(
        OnlineSubtitle(
          id = entry.optString("id").ifBlank { url },
          url = url,
          languageCode = code,
          languageName = languageName(code),
          fileName = fileName.ifBlank { releaseName }.ifBlank { "subtitle.srt" },
          releaseName = releaseName,
          format = format,
          hearingImpaired = looksHearingImpaired(fileName + " " + releaseName),
          releaseGroup = entry.optString("releaseGroup"),
          fps = if (fpsMilli > 1000.0) fpsMilli / 1000.0 else null,
        ),
      )
    }
    subtitles.sortedWith(
      compareBy({ it.languageName }, { -formatRank(it.format) }, { it.fileName.lowercase() }),
    )
  }

  /**
   * How closely a subtitle's file name/release group matches the video being played.
   * Shared release tags (resolution, codec, group, episode) are the best predictor that
   * the subtitle's timing came from the same cut of the film.
   */
  fun matchScore(
    videoName: String,
    subtitle: OnlineSubtitle,
  ): Int {
    val video = tokens(videoName)
    val candidate = tokens(subtitle.fileName + " " + subtitle.releaseGroup)
    var score = video.intersect(candidate).size
    val videoEpisode = detectEpisode(videoName)
    val subtitleEpisode = detectEpisode(subtitle.fileName)
    if (videoEpisode != null && videoEpisode == subtitleEpisode) score += 5
    if (subtitle.releaseGroup.isNotBlank() && videoName.lowercase().contains(subtitle.releaseGroup.lowercase())) {
      score += 3
    }
    return score
  }

  private val noiseTokens =
    setOf(
      "the", "and", "for", "with", "from", "this", "that", "srt", "sub", "subs",
      "eng", "english", "multi", "web", "webrip", "webdl", "dl", "bluray", "brrip",
      "hdtv", "hdrip", "dvdrip", "remux", "proper", "repack", "extended", "uncut",
      "x264", "x265", "h264", "h265", "hevc", "avc", "aac", "ac3", "dts", "truehd",
      "atmos", "hdr", "hdr10", "dv", "10bit", "8bit", "1080p", "720p", "2160p",
      "480p", "4k", "uhd", "pal", "ntsc", "sdr",
    )

  private val episodeToken = Regex("^s[0-9]{1,2}e[0-9]{1,3}$")

  private fun tokens(text: String): Set<String> =
    Regex("[a-z0-9]+")
      .findAll(text.substringAfterLast('/').lowercase())
      .map { it.value }
      .filter { it.length >= 3 && it !in noiseTokens && !episodeToken.matches(it) }
      .toSet()

  suspend fun download(url: String): ByteArray = withContext(Dispatchers.IO) {
    val request = Request.Builder().url(url).header("User-Agent", "AX Player").build()
    client.newCall(request).execute().use { response ->
      if (!response.isSuccessful) throw IllegalStateException("HTTP " + response.code)
      response.body.bytes()
    }
  }

  fun sanitizeFileName(fileName: String): String {
    val cleaned = fileName.trim().replace(Regex("[^A-Za-z0-9._ -]"), "_")
    val trimmed = cleaned.take(80).ifBlank { "subtitle" }
    val withoutPadding = trimmed.trim('_', ' ', '.')
    val safe = withoutPadding.ifBlank { "subtitle" }
    val extension = safe.substringAfterLast(".", "").lowercase()
    return if (extension in setOf("srt", "vtt", "ass", "ssa", "sub", "txt")) safe else safe + ".srt"
  }

  private fun looksHearingImpaired(text: String): Boolean {
    val lower = text.lowercase()
    return lower.contains("[hi]") || lower.contains(".hi.") || lower.contains("sdh") || lower.contains("h.i.")
  }

  private fun formatRank(format: String): Int =
    when (format.trim().lowercase()) {
      "bluray", "blu-ray", "dvd" -> 3
      "web", "webdl", "web-dl", "hdtv" -> 2
      "cam", "telesync", "ts", "hdts", "tc" -> 0
      else -> 1
    }
}
