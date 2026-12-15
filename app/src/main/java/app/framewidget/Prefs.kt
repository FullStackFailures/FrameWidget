package app.framewidget

import android.content.Context

object Prefs {
    private const val MAX_INTERVAL_SECONDS = 7L * 24L * 60L * 60L

    private fun preferences(context: Context) =
        context.getSharedPreferences("cfg", Context.MODE_PRIVATE)

    fun buckets(context: Context): Set<String> =
        preferences(context).getStringSet("b", emptySet())?.toSet() ?: emptySet()

    fun intervalSec(context: Context): Long =
        preferences(context).getLong("i", 30L).coerceIn(3L, MAX_INTERVAL_SECONDS)

    fun frame(context: Context): String =
        preferences(context).getString("f", "Rounded")
            ?.takeIf { it in Frames.names } ?: "Rounded"

    fun save(context: Context, buckets: Set<String>, intervalSeconds: Long, frame: String) {
        preferences(context).edit()
            .putStringSet("b", HashSet(buckets))
            .putLong("i", intervalSeconds.coerceIn(3L, MAX_INTERVAL_SECONDS))
            .putString("f", frame.takeIf { it in Frames.names } ?: "Rounded")
            .apply()
    }
}
