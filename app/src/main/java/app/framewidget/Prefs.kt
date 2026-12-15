package app.framewidget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import org.json.JSONArray
import java.io.File

/** Per-widget settings and persisted shuffle-cycle state. */
object Prefs {
    private fun p(c: Context) = c.getSharedPreferences("cfg", Context.MODE_PRIVATE)
    private fun key(id: Int, field: String) = "widget_${id}_$field"

    data class WheelSnapshot(
        val signature: String?,
        val remaining: List<String>,
        val current: String?
    )

    fun buckets(c: Context, id: Int): Set<String> =
        p(c).getStringSet(key(id, "buckets"), emptySet())?.toSet() ?: emptySet()

    fun intervalSec(c: Context, id: Int): Long = p(c).getLong(key(id, "interval"), 30L)
    fun frame(c: Context, id: Int): String {
        val stored = p(c).getString(key(id, "frame"), "Rounded Rectangle") ?: "Rounded Rectangle"
        // Map older frame names to the closest current frame.
        val migrated = when (stored) {
            "Rounded", "Rounded Square", "Super Rounded", "Soft Rectangle", "Rounded Top Corners", "Rounded Bottom Corners", "Inset Card", "Border" -> "Rounded Rectangle"
            "Scallop", "Scalloped Rectangle", "Soft Scallop" -> "Scalloped Landscape"
            "Wavy", "Ripple", "Wavy Rectangle", "Wave Top", "Wave Bottom", "Wave Sides", "Wave Top & Bottom" -> "Wavy Landscape"
            "Flower", "Petal Oval", "Soft Clover" -> "Lotus Medallion"
            "Clover" -> "Clover Medallion"
            "Soft Blob", "Pebble" -> "Blob"
            "Octagon", "Rounded Octagon", "Hexagon", "Soft Hexagon", "Beveled Card" -> "Royal Octagon"
            "Diamond", "Rounded Diamond", "Pentagon", "Rounded Pentagon", "Trapezoid", "Rounded Trapezoid" -> "Rounded Diamond Tile"
            "Pointed Arch", "Cathedral Arch", "Bell Arch", "Arch", "Soft Arch" -> "Cathedral Label"
            "Concave Rectangle", "Pinched Rectangle", "Concave Sides" -> "Ogee Portrait"
            "Mini Polaroid" -> "Polaroid"
            "Double Mat" -> "Gallery Mat"
            "Ticket" -> "Ticket Stub"
            else -> stored
        }
        return if (migrated in Frames.names) migrated else "Rounded Rectangle"
    }
    fun widgetName(c: Context, id: Int): String =
        p(c).getString(key(id, "name"), "My widget $id")?.takeIf { it.isNotBlank() } ?: "My widget $id"
    fun configured(c: Context, id: Int): Boolean = p(c).getBoolean(key(id, "configured"), false)
    fun lastRefresh(c: Context, id: Int): Long = p(c).getLong(key(id, "last_refresh"), 0L)

    fun save(c: Context, id: Int, buckets: Set<String>, interval: Long, frame: String, name: String) {
        p(c).edit()
            .putStringSet(key(id, "buckets"), HashSet(buckets))
            .putLong(key(id, "interval"), interval.coerceAtLeast(3L))
            .putString(key(id, "frame"), frame)
            .putString(key(id, "name"), name.trim().ifBlank { "My widget $id" })
            .putBoolean(key(id, "configured"), true)
            .putLong(key(id, "last_refresh"), System.currentTimeMillis())
            .apply()
    }

    fun wheelSnapshot(c: Context, id: Int): WheelSnapshot {
        val prefs = p(c)
        val raw = prefs.getString(key(id, "shuffle_remaining"), "[]") ?: "[]"
        val remaining = ArrayList<String>()
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val value = array.optString(i)
                if (value.isNotBlank()) remaining.add(value)
            }
        } catch (_: Exception) { }
        return WheelSnapshot(
            prefs.getString(key(id, "shuffle_signature"), null),
            remaining,
            prefs.getString(key(id, "shuffle_current"), null)
        )
    }

    /** Commit synchronously so a process kill cannot silently lose the consumed photo. */
    fun saveWheel(c: Context, id: Int, signature: String, remaining: List<String>, current: String?) {
        val json = JSONArray()
        remaining.forEach { json.put(it) }
        p(c).edit()
            .putString(key(id, "shuffle_signature"), signature)
            .putString(key(id, "shuffle_remaining"), json.toString())
            .putString(key(id, "shuffle_current"), current)
            .commit()
    }

    fun markRefreshed(c: Context, id: Int) {
        p(c).edit().putLong(key(id, "last_refresh"), System.currentTimeMillis()).apply()
    }

    fun cloudDir(c: Context, id: Int): File = File(File(c.filesDir, "widgets/$id"), "cloud")
    fun cloudCount(c: Context, id: Int): Int = cloudDir(c, id).listFiles()?.count { it.isFile } ?: 0

    fun ensure(c: Context, id: Int) {
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID || configured(c, id)) return
        save(c, id, emptySet(), 30L, "Rounded Rectangle", "My widget $id")
    }

    /** One-time migration of v3's shared settings into widgets that already exist after updating. */
    fun migrateLegacy(c: Context) {
        val prefs = p(c)
        if (prefs.getBoolean("v4_legacy_migrated", false)) return
        val ids = AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c, PhotoWidgetProvider::class.java))
        val hasLegacy = prefs.contains("b") || prefs.contains("i") || prefs.contains("f")
        if (hasLegacy && ids.isNotEmpty()) {
            val oldBuckets = prefs.getStringSet("b", emptySet())?.toSet() ?: emptySet()
            val oldInterval = prefs.getLong("i", 30L)
            val oldFrame = prefs.getString("f", "Rounded") ?: "Rounded"
            val legacyCloud = File(c.filesDir, "gp")
            for (id in ids) {
                if (!configured(c, id)) {
                    save(c, id, oldBuckets, oldInterval, oldFrame, "My widget $id")
                    val target = cloudDir(c, id)
                    legacyCloud.listFiles()?.filter { it.isFile }?.forEach { source ->
                        try {
                            target.mkdirs()
                            source.copyTo(File(target, source.name), overwrite = true)
                        } catch (_: Exception) { }
                    }
                }
            }
        }
        prefs.edit().putBoolean("v4_legacy_migrated", true).apply()
    }

    fun tipDismissed(c: Context): Boolean = p(c).getBoolean("tip_battery_dismissed", false)
    fun dismissTip(c: Context) { p(c).edit().putBoolean("tip_battery_dismissed", true).apply() }

    fun delete(c: Context, id: Int) {
        val editor = p(c).edit()
        p(c).all.keys.filter { it.startsWith("widget_${id}_") }.forEach { editor.remove(it) }
        editor.apply()
        File(c.filesDir, "widgets/$id").deleteRecursively()
    }
}
