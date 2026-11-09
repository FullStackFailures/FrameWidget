package app.framewidget
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.text.InputType
import android.view.View
import android.widget.*
import java.io.File

class MainActivity : Activity() {
    private lateinit var albumsBox: LinearLayout
    private lateinit var statusTv: TextView
    private val chosen = HashSet<String>()
    private lateinit var gp: GPhotos

    fun status(t: String) = runOnUiThread { statusTv.text = t }
    private fun label(t: String, sz: Float = 15f) = TextView(this).apply { text = t; textSize = sz; setPadding(0, 36, 0, 8) }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        gp = GPhotos(this); chosen.addAll(Prefs.buckets(this))
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 90, 40, 60) }
        setContentView(ScrollView(this).apply { addView(box) })
        box.addView(label("Frame Widget", 24f))
        box.addView(label("1) Device albums (Samsung Gallery folders + Google Photos 'On device' folders)"))
        albumsBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; box.addView(albumsBox)
        box.addView(label("2) Google Photos cloud albums (pick photos / whole albums in Google's picker)"))
        box.addView(Button(this).apply { text = "Pick from Google Photos"; setOnClickListener { gp.start() } })
        box.addView(Button(this).apply { text = "Remove Google Photos pictures"; setOnClickListener {
            File(filesDir, "gp").deleteRecursively(); Engine.reset(); status("Google Photos pictures removed.") } })
        statusTv = TextView(this); box.addView(statusTv)

        box.addView(label("3) Shuffle every"))
        val sec = Prefs.intervalSec(this)
        val (shown, unitIdx) = when { sec % 3600 == 0L -> Pair(sec / 3600, 2); sec % 60 == 0L -> Pair(sec / 60, 1); else -> Pair(sec, 0) }
        val num = EditText(this).apply { inputType = InputType.TYPE_CLASS_NUMBER; setText(shown.toString()); minEms = 4 }
        val unit = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listOf("seconds", "minutes", "hours")); setSelection(unitIdx) }
        box.addView(LinearLayout(this).apply { addView(num); addView(unit) })

        box.addView(label("4) Frame style"))
        val fr = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, Frames.names)
            setSelection(Frames.names.indexOf(Prefs.frame(this@MainActivity)).coerceAtLeast(0)) }
        box.addView(fr)

        box.addView(Button(this).apply { text = "APPLY / START"; setOnClickListener {
            val n = num.text.toString().toLongOrNull() ?: 30L
            val s = (n * longArrayOf(1, 60, 3600)[unit.selectedItemPosition]).coerceAtLeast(3)
            Prefs.save(this@MainActivity, chosen, s, Frames.names[fr.selectedItemPosition])
            Engine.reset()
            stopService(Intent(this@MainActivity, ShuffleService::class.java))
            try { startForegroundService(Intent(this@MainActivity, ShuffleService::class.java)) } catch (_: Exception) {}
            Thread { Engine.render(this@MainActivity, true) }.start()
            status("Applied. Shuffling every $s s. Tap the widget to skip to the next photo.")
        } })
        box.addView(label("Tip: add the 'Frame Widget' from the home-screen widget list first, then press APPLY. Set this app's battery to Unrestricted so shuffling is not killed.", 13f))

        val perms = ArrayList<String>()
        if (Build.VERSION.SDK_INT >= 33) { perms += Manifest.permission.READ_MEDIA_IMAGES; perms += Manifest.permission.POST_NOTIFICATIONS }
        else perms += Manifest.permission.READ_EXTERNAL_STORAGE
        requestPermissions(perms.toTypedArray(), 1)
    }

    override fun onRequestPermissionsResult(r: Int, p: Array<out String>, g: IntArray) { super.onRequestPermissionsResult(r, p, g); loadAlbums() }
    override fun onActivityResult(r: Int, c: Int, d: Intent?) { super.onActivityResult(r, c, d); if (r == 77) gp.onAuthResult(d) }

    private fun loadAlbums() = Thread {
        val map = LinkedHashMap<String, Pair<String, Int>>()
        try { contentResolver.query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Images.Media.BUCKET_ID, MediaStore.Images.Media.BUCKET_DISPLAY_NAME), null, null, null)?.use { c ->
            while (c.moveToNext()) { val id = c.getString(0) ?: continue; val old = map[id]; map[id] = Pair(c.getString(1) ?: "?", (old?.second ?: 0) + 1) } } } catch (_: Exception) {}
        runOnUiThread {
            albumsBox.removeAllViews()
            if (map.isEmpty()) albumsBox.addView(TextView(this).apply { text = "No albums found. Allow 'All photos' access in App info > Permissions." })
            map.entries.sortedByDescending { it.value.second }.forEach { (id, v) ->
                albumsBox.addView(CheckBox(this).apply { text = "${v.first} (${v.second})"; isChecked = id in chosen
                    setOnCheckedChangeListener { _, on -> if (on) chosen += id else chosen -= id } })
            }
        }
    }.start()
}
