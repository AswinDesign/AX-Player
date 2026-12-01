package app.axplayer.domain.subtitles

/**
 * Subtitle timing helpers.
 *
 * Subtitle rendering in mpv follows the media clock, so playback speed never
 * desynchronises a correctly timed file. What does cause the classic "the
 * subtitles do not keep up" symptom is a file timed for a different frame rate
 * than the video: the error grows linearly with playback position, and it grows
 * twice as fast at 2x speed.
 *
 * These helpers detect that mismatch from the file itself: for a complete
 * subtitle the last timestamp is roughly the video duration, so a ratio that
 * lands on a well known frame rate conversion (25/23.976, 25/24, 30/25, ...)
 * means the file was timed for another frame rate.
 */
object SubtitleTiming {

  private val timestamp = Regex("(\\d{1,3}):([0-5]\\d):([0-5]\\d)[.,](\\d{1,3})")

  /** Frame rate conversions that show up in real subtitle releases. */
  private val fpsRatios =
    doubleArrayOf(
      25.0 / 23.976,
      23.976 / 25.0,
      25.0 / 24.0,
      24.0 / 25.0,
      30.0 / 25.0,
      25.0 / 30.0,
      30.0 / 23.976,
      23.976 / 30.0,
      24.0 / 23.976,
    )

  /** Highest timestamp (in seconds) found in an SRT, VTT, ASS or SSA file. */
  fun lastTimestampSeconds(text: String): Double? {
    var last = -1.0
    for (match in timestamp.findAll(text)) {
      val hours = match.groupValues[1].toIntOrNull() ?: continue
      val minutes = match.groupValues[2].toIntOrNull() ?: continue
      val seconds = match.groupValues[3].toIntOrNull() ?: continue
      val fractionRaw = match.groupValues[4]
      val fraction =
        when (fractionRaw.length) {
          1 -> fractionRaw.toInt() / 10.0
          2 -> fractionRaw.toInt() / 100.0
          else -> fractionRaw.toInt() / 1000.0
        }
      val value = hours * 3600.0 + minutes * 60.0 + seconds + fraction
      if (value > last) last = value
    }
    return if (last > 0.0) last else null
  }

  /**
   * Returns the factor mpv's sub-speed property needs so the subtitle lines up
   * with the video, or null when the file looks correctly timed.
   *
   * A subtitle file that ends early (missing credits) produces a ratio very
   * close to 1.0, while a longer re-cut produces an arbitrary ratio; only
   * values within 0.5% of a known frame rate conversion are treated as a real
   * mismatch.
   */
  fun fitRatio(subtitleText: String, videoDurationSeconds: Double): Double? {
    if (videoDurationSeconds < 30.0) return null
    val last = lastTimestampSeconds(subtitleText) ?: return null
    if (last < 30.0) return null

    val ratio = videoDurationSeconds / last
    if (ratio < 0.7 || ratio > 1.4) return null
    if (kotlin.math.abs(ratio - 1.0) < 0.015) return null

    val known = fpsRatios.any { kotlin.math.abs(it - ratio) <= it * 0.005 }
    return if (known) ratio else null
  }
}
