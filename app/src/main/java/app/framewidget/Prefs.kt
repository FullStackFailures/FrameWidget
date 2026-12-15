package app.framewidget

import android.content.Context

object Prefs {
    private fun preferences(context: Context) =
        context.getSharedPreferences("cfg", Context.MODE_PRIVATE)

    fun buckets(context: Context): Set<String> =
        preferences(context).getStringSet("b", emptySet())?.toSet() ?: emptySet()

    fun intervalSec(context: Context): Long =
        WidgetConfig.normalizeIntervalSeconds(preferences(context).getLong("i", WidgetConfig.DEFAULT_INTERVAL_SECONDS))

    fun frame(context: Context): String =
        WidgetConfig.normalizeFrame(preferences(context).getString("f", null))

    fun save(context: Context, buckets: Set<String>, intervalSeconds: Long, frame: String) {
        preferences(context).edit()
            .putStringSet("b", HashSet(buckets))
            .putLong("i", WidgetConfig.normalizeIntervalSeconds(intervalSeconds))
            .putString("f", WidgetConfig.normalizeFrame(frame))
            .apply()
    }
}
