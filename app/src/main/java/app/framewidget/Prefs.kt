package app.framewidget
import android.content.Context
object Prefs {
    private fun p(c: Context) = c.getSharedPreferences("cfg", Context.MODE_PRIVATE)
    fun buckets(c: Context): Set<String> = p(c).getStringSet("b", emptySet()) ?: emptySet()
    fun intervalSec(c: Context): Long = p(c).getLong("i", 30L)
    fun frame(c: Context): String = p(c).getString("f", "Rounded") ?: "Rounded"
    fun save(c: Context, b: Set<String>, i: Long, f: String) =
        p(c).edit().putStringSet("b", HashSet(b)).putLong("i", i).putString("f", f).apply()
}
