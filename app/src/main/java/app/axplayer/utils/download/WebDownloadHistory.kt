package app.axplayer.utils.download

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Small local log of finished downloads, newest first. */
object WebDownloadHistory {
  data class Entry(
    val title: String,
    val path: String,
    val size: Long,
    val time: Long,
    val image: Boolean,
    val url: String,
  )

  private const val PREFS = "ax_webdl_history"
  private const val KEY = "entries"
  private const val LIMIT = 150

  fun load(context: Context): List<Entry> {
    val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return emptyList()
    return runCatching {
      val array = JSONArray(raw)
      (0 until array.length()).mapNotNull { index ->
        val obj = array.optJSONObject(index) ?: return@mapNotNull null
        Entry(
          title = obj.optString("title"),
          path = obj.optString("path"),
          size = obj.optLong("size"),
          time = obj.optLong("time"),
          image = obj.optBoolean("image"),
          url = obj.optString("url"),
        )
      }
    }.getOrDefault(emptyList())
  }

  fun add(context: Context, entry: Entry) {
    val entries = (listOf(entry) + load(context)).take(LIMIT)
    save(context, entries)
  }

  fun remove(context: Context, path: String) {
    save(context, load(context).filterNot { it.path == path })
  }

  fun clear(context: Context) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
  }

  private fun save(context: Context, entries: List<Entry>) {
    val array = JSONArray()
    entries.forEach { entry ->
      array.put(
        JSONObject()
          .put("title", entry.title)
          .put("path", entry.path)
          .put("size", entry.size)
          .put("time", entry.time)
          .put("image", entry.image)
          .put("url", entry.url)
      )
    }
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
  }
}