package io.github.revocx35.rubikon.core

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Text formatting the web UI does with `toLocaleString`, its badges and its relative stamps. */
object Format {

    private val time24 = DateTimeFormatter.ofPattern("MMM dd, HH:mm", Locale.US)
    private val time12 = DateTimeFormatter.ofPattern("MMM dd, hh:mm a", Locale.US)

    /** A unix timestamp (seconds, fractional) as `Mon 12, 14:30`; `—` for null/0. */
    fun time(ts: Double?, locale: Locale = Locale.getDefault(), zone: ZoneId = ZoneId.systemDefault(), is24h: Boolean = true): String {
        if (ts == null || ts <= 0) return "—"
        val fmt = (if (is24h) time24 else time12).withLocale(locale).withZone(zone)
        return fmt.format(Instant.ofEpochMilli((ts * 1000).toLong()))
    }

    /** `just now`, `4 min ago`, `2 h ago`, else a date. */
    fun ago(ts: Double?, now: Long = System.currentTimeMillis() / 1000): String {
        if (ts == null || ts <= 0) return "—"
        val delta = now - ts
        return when {
            delta < 45 -> "just now"
            delta < 3600 -> "${(delta / 60).toInt()} min ago"
            delta < 86_400 -> "${(delta / 3600).toInt()} h ago"
            else -> time(ts)
        }
    }

    /** The job state as a badge tone: done → ok, running → run, the rest → off. */
    fun badgeTone(state: String): String = when (state) {
        "succeeded" -> "ok"
        "running", "starting", "queued" -> "run"
        "failed", "cancelled" -> "off"
        else -> "gray"
    }

    /** A homework state in the words the web UI uses. */
    fun stateLabel(state: String): String = when (state) {
        "discovered" -> "found"
        "queued" -> "queued"
        "submitted" -> "submitted"
        "reviewing" -> "reviewing"
        "revise" -> "needs changes"
        "ready" -> "review passed"
        "uploaded" -> "file uploaded"
        "revision_requested" -> "changes requested"
        "finished" -> "finished"
        "cancelled" -> "cancelled"
        else -> state
    }

    fun hwTone(state: String): String = when (state) {
        "ready", "uploaded", "finished" -> "ok"
        "submitted", "reviewing", "queued" -> "run"
        "revise", "revision_requested" -> "warn"
        "cancelled" -> "off"
        else -> "gray"
    }

    /** `12 345` style grouping for counters. */
    fun number(n: Long, locale: Locale = Locale.getDefault()): String = java.text.NumberFormat.getIntegerInstance(locale).format(n)

    /** The path of a job URL, for a one-line display (`/assignments/abc/watch`). */
    fun urlPath(url: String): String = url.substringAfter("://", url).substringAfter('/', "").let { "/$it" }

    /** A human duration: `45 s`, `12 min`, `1 h 05`. */
    fun duration(seconds: Long): String = when {
        seconds < 60 -> "$seconds s"
        seconds < 3600 -> "${seconds / 60} min"
        else -> "${seconds / 3600} h ${"%02d".format((seconds % 3600) / 60)}"
    }
}
