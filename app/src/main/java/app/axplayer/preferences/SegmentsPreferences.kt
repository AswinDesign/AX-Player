package app.axplayer.preferences

import app.axplayer.preferences.preference.PreferenceStore
import org.json.JSONObject

/**
 * Intro/outro markers for one media file, in seconds.
 */
data class SkipSegments(
  val introStart: Int = 0,
  val introEnd: Int = 0,
  val outroStart: Int = 0,
  val outroEnd: Int = 0,
) {
  val hasIntro: Boolean
    get() = introStart > 0 && introEnd > introStart

  val hasOutro: Boolean
    get() = outroStart > 0 && outroEnd > outroStart

  val isEmpty: Boolean
    get() = !hasIntro && !hasOutro
}

/**
 * Skip markers keyed by media title, plus the global auto-skip switch.
 */
class SkipSegmentsPreferences(
  private val preferenceStore: PreferenceStore,
) {
  val segments = preferenceStore.getString("player_skip_segments", "{}")
  val autoSkipEnabled = preferenceStore.getBoolean("player_auto_skip_segments", true)

  fun segmentsFor(key: String): SkipSegments? {
    if (key.isBlank()) return null
    return runCatching {
      val entry = JSONObject(segments.get()).optJSONObject(key) ?: return null
      val value =
        SkipSegments(
          introStart = entry.optInt("introStart", 0),
          introEnd = entry.optInt("introEnd", 0),
          outroStart = entry.optInt("outroStart", 0),
          outroEnd = entry.optInt("outroEnd", 0),
        )
      if (value.isEmpty) null else value
    }.getOrNull()
  }

  fun save(
    key: String,
    value: SkipSegments,
  ) {
    if (key.isBlank()) return
    runCatching {
      val root = JSONObject(segments.get())
      if (value.isEmpty) {
        root.remove(key)
      } else {
        root.put(
          key,
          JSONObject()
            .put("introStart", value.introStart)
            .put("introEnd", value.introEnd)
            .put("outroStart", value.outroStart)
            .put("outroEnd", value.outroEnd),
        )
      }
      segments.set(root.toString())
    }
  }

  fun clearAll() {
    segments.set("{}")
  }
}

/**
 * Playback settings remembered per folder: speed and subtitle delay.
 */
data class FolderPlayback(
  val speed: Double = 1.0,
  val subDelayMs: Int = 0,
) {
  val isDefault: Boolean
    get() = kotlin.math.abs(speed - 1.0) < 0.001 && subDelayMs == 0
}

class FolderPlaybackPreferences(
  private val preferenceStore: PreferenceStore,
) {
  val store = preferenceStore.getString("player_folder_playback", "{}")

  fun get(folderKey: String): FolderPlayback? {
    if (folderKey.isBlank()) return null
    return runCatching {
      val entry = JSONObject(store.get()).optJSONObject(folderKey) ?: return null
      FolderPlayback(
        speed = entry.optDouble("speed", 1.0),
        subDelayMs = entry.optInt("subDelayMs", 0),
      )
    }.getOrNull()
  }

  fun save(
    folderKey: String,
    value: FolderPlayback,
  ) {
    if (folderKey.isBlank()) return
    runCatching {
      val root = JSONObject(store.get())
      if (value.isDefault) {
        root.remove(folderKey)
      } else {
        root.put(folderKey, JSONObject().put("speed", value.speed).put("subDelayMs", value.subDelayMs))
      }
      store.set(root.toString())
    }
  }

  fun count(): Int = runCatching { JSONObject(store.get()).length() }.getOrDefault(0)

  fun clearAll() {
    store.set("{}")
  }
}
