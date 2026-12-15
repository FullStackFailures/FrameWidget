package app.framewidget

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File

class WidgetConfigActivity : Activity() {
    companion object {
        const val EXTRA_EDIT_MODE = "app.framewidget.EDIT_MODE"
        private const val REQUEST_PICK = 88
        private const val REQUEST_PERMISSION = 41
        private const val VISIBLE_ALBUMS = 6
        private val PRESETS = listOf(
            "10 sec" to 10L, "30 sec" to 30L, "1 min" to 60L, "5 min" to 300L,
            "15 min" to 900L, "1 hr" to 3600L, "6 hr" to 21600L
        )
        private val UNIT_SECONDS = longArrayOf(1L, 60L, 3600L)
        private val UNIT_LABELS = listOf("seconds", "minutes", "hours")
    }

    private data class Album(val id: String, val name: String, val count: Int)

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var editMode = false
    private val chosenBuckets = LinkedHashSet<String>()
    private var albums: List<Album> = emptyList()
    private var showAllAlbums = false
    private var selectedFrame = "Rounded Rectangle"
    private var selectedGroup = Frames.groups.first()
    private var intervalSec = 30L
    private var customMode = false
    private var customUnit = 0
    private var previewBitmap: Bitmap? = null
    private var previewToken = 0

    private lateinit var nameInput: EditText
    private lateinit var albumList: LinearLayout
    private lateinit var cloudSummary: TextView
    private lateinit var cloudRemove: TextView
    private lateinit var groupRow: LinearLayout
    private lateinit var frameGrid: LinearLayout
    private lateinit var frameLabel: TextView
    private lateinit var presetRow: LinearLayout
    private lateinit var customBox: LinearLayout
    private lateinit var customInput: EditText
    private lateinit var unitRow: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        editMode = intent.getBooleanExtra(EXTRA_EDIT_MODE, false)
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))

        Prefs.migrateLegacy(this)
        Prefs.ensure(this, widgetId)
        chosenBuckets.addAll(Prefs.buckets(this, widgetId))
        selectedFrame = Prefs.frame(this, widgetId)
        selectedGroup = Frames.groups.firstOrNull { selectedFrame in Frames.namesIn(it) } ?: Frames.groups.first()
        intervalSec = Prefs.intervalSec(this, widgetId)
        customMode = PRESETS.none { it.second == intervalSec }

        window.statusBarColor = UiKit.BG
        window.navigationBarColor = Color.WHITE
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        buildScreen()
        fillCustomFromSeconds(intervalSec)
        renderGroupChips()
        renderFrameGrid()
        renderIntervalChips()
        refreshCloudSummary()
        loadAlbums()
        loadPreviewPhoto()
    }

    override fun onDestroy() {
        previewToken++
        previewBitmap?.recycle()
        previewBitmap = null
        super.onDestroy()
    }

    private fun d(v: Int) = UiKit.dp(this, v)
    private fun chipParams() = LinearLayout.LayoutParams(-2, -2).apply { rightMargin = d(8) }
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    // ------------------------------------------------------------------ layout

    private fun buildScreen() {
        val screen = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(UiKit.BG) }
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(d(20), d(18), d(20), d(24)) }
        screen.addView(ScrollView(this).apply { isFillViewport = true; addView(body) }, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(screen)

        // Top bar
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(UiKit.button(this, "‹", false) { finish() }.apply { textSize = 24f; setPadding(0, 0, 0, d(2)) },
            LinearLayout.LayoutParams(d(44), d(44)))
        top.addView(UiKit.text(this, if (editMode) "Edit widget" else "New widget", 20f, UiKit.INK, true),
            LinearLayout.LayoutParams(-2, -2).apply { leftMargin = d(14) })
        body.addView(top)

        // Name
        body.addView(UiKit.sectionTitle(this, "Name"))
        nameInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setSingleLine(true)
            if (editMode) setText(Prefs.widgetName(this@WidgetConfigActivity, widgetId))
            hint = "e.g. Family, Travel, Friends"
            textSize = 15f
            setTextColor(UiKit.INK)
            setHintTextColor(UiKit.MUTED)
            background = UiKit.shape(this@WidgetConfigActivity, Color.WHITE, 14, UiKit.BORDER)
            setPadding(d(14), d(12), d(14), d(12))
        }
        body.addView(nameInput, LinearLayout.LayoutParams(-1, d(52)))

        // Photos
        body.addView(UiKit.sectionTitle(this, "Photos"))
        val albumsCard = UiKit.card(this, 16)
        albumsCard.addView(UiKit.text(this, "Albums on this device", 15f, UiKit.INK, true))
        albumList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        albumsCard.addView(albumList)
        body.addView(albumsCard)
        body.addView(UiKit.space(this, 10))

        val cloudCard = UiKit.card(this, 16)
        cloudCard.addView(UiKit.text(this, "Google Photos", 15f, UiKit.INK, true))
        cloudCard.addView(UiKit.text(this, "Pick photos or whole albums from your cloud library.", 12f, UiKit.MUTED))
        cloudCard.addView(UiKit.space(this, 12))
        cloudCard.addView(UiKit.button(this, "＋  Add from Google Photos", true) { pickPhotos() })
        cloudSummary = UiKit.text(this, "", 13f, UiKit.MUTED).apply { setPadding(0, d(12), 0, 0) }
        cloudCard.addView(cloudSummary)
        cloudRemove = UiKit.text(this, "Remove added photos", 13f, UiKit.BRAND_DARK, true).apply {
            setPadding(0, d(10), 0, d(2))
            setOnClickListener { confirmRemoveCloud() }
        }
        cloudCard.addView(cloudRemove)
        body.addView(cloudCard)

        // Frame
        body.addView(UiKit.sectionTitle(this, "Frame"))
        val frameCard = UiKit.card(this, 14)
        frameLabel = UiKit.text(this, "", 13f, UiKit.BRAND_DARK, true)
        frameCard.addView(frameLabel)
        frameCard.addView(UiKit.space(this, 10))
        val chips = UiKit.chipRow(this)
        groupRow = chips.second
        frameCard.addView(chips.first)
        frameCard.addView(UiKit.space(this, 12))
        frameGrid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        frameCard.addView(frameGrid)
        body.addView(frameCard)

        // Shuffle
        body.addView(UiKit.sectionTitle(this, "Shuffle"))
        val shuffleCard = UiKit.card(this, 16)
        shuffleCard.addView(UiKit.text(this, "Change photo every", 14f, UiKit.INK, true))
        shuffleCard.addView(UiKit.space(this, 10))
        val presets = UiKit.chipRow(this)
        presetRow = presets.second
        shuffleCard.addView(presets.first)
        customBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, d(12), 0, 0) }
        customInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            textSize = 16f
            setTextColor(UiKit.INK)
            background = UiKit.shape(this@WidgetConfigActivity, Color.WHITE, 12, UiKit.BORDER)
            setPadding(d(14), d(10), d(14), d(10))
        }
        customBox.addView(customInput, LinearLayout.LayoutParams(d(120), d(48)))
        val units = UiKit.chipRow(this)
        unitRow = units.second
        customBox.addView(units.first, LinearLayout.LayoutParams(-2, -2).apply { topMargin = d(10) })
        shuffleCard.addView(customBox)
        shuffleCard.addView(UiKit.text(this, "Tap a widget any time to jump to the next photo.", 12f, UiKit.MUTED).apply { setPadding(0, d(12), 0, 0) })
        body.addView(shuffleCard)

        // Footer
        val footer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.WHITE); setPadding(d(20), d(12), d(20), d(14)) }
        footer.addView(UiKit.button(this, if (editMode) "Save changes" else "Add widget", true) { saveWidget() })
        screen.addView(footer, LinearLayout.LayoutParams(-1, -2))
    }

    // ------------------------------------------------------------------ frames

    private fun renderGroupChips() {
        groupRow.removeAllViews()
        Frames.groups.forEach { group ->
            groupRow.addView(UiKit.chip(this, group, group == selectedGroup) {
                selectedGroup = group
                renderGroupChips()
                renderFrameGrid()
            }, chipParams())
        }
    }

    private fun renderFrameGrid() {
        frameLabel.text = "Selected: $selectedFrame"
        frameGrid.removeAllViews()
        val density = resources.displayMetrics.density
        val sample = if (previewBitmap == null) Frames.previewSource() else null
        val source = previewBitmap ?: sample!!
        Frames.namesIn(selectedGroup).chunked(3).forEach { names ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            names.forEach { name ->
                val selected = name == selectedFrame
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(d(6), d(6), d(6), d(8))
                    background = UiKit.shape(this@WidgetConfigActivity, if (selected) UiKit.TINT else Color.WHITE, 14,
                        if (selected) UiKit.BRAND else UiKit.BORDER)
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { selectedFrame = name; renderFrameGrid() }
                }
                val image = ImageView(this).apply {
                    setImageBitmap(Frames.render(source, d(84), d(68), name, density))
                    contentDescription = name
                }
                tile.addView(image, LinearLayout.LayoutParams(-1, d(68)))
                tile.addView(UiKit.text(this, name, 11f, if (selected) UiKit.BRAND_DARK else UiKit.INK, selected).apply {
                    gravity = Gravity.CENTER
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(4) })
                row.addView(tile, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(d(4), d(4), d(4), d(4)) })
            }
            repeat(3 - names.size) {
                row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f).apply { setMargins(d(4), d(4), d(4), d(4)) })
            }
            frameGrid.addView(row)
        }
        sample?.recycle()
    }

    /** Use one of the person's own photos for the frame previews, so they see the real result. */
    private fun loadPreviewPhoto() {
        val token = ++previewToken
        val buckets = chosenBuckets.toList()
        Thread {
            var uri: Uri? = Prefs.cloudDir(this, widgetId).listFiles()?.firstOrNull { it.isFile }?.let { Uri.fromFile(it) }
            if (uri == null && buckets.isNotEmpty() && hasPhotoPermission()) {
                try {
                    val external = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                    val selection = "${MediaStore.Images.Media.BUCKET_ID} IN (${buckets.joinToString(",") { "?" }})"
                    contentResolver.query(external, arrayOf(MediaStore.Images.Media._ID), selection, buckets.toTypedArray(),
                        "${MediaStore.Images.Media.DATE_ADDED} DESC")?.use { cursor ->
                        if (cursor.moveToFirst()) uri = ContentUris.withAppendedId(external, cursor.getLong(0))
                    }
                } catch (_: Exception) { }
            }
            val bitmap = uri?.let { Engine.decode(this, it, 360) }
            runOnUiThread {
                if (token != previewToken || isFinishing) {
                    bitmap?.recycle()
                } else {
                    val old = previewBitmap
                    previewBitmap = bitmap
                    renderFrameGrid()
                    old?.recycle()
                }
            }
        }.start()
    }

    // ------------------------------------------------------------------ shuffle interval

    private fun fillCustomFromSeconds(seconds: Long) {
        customUnit = when {
            seconds % 3600L == 0L -> 2
            seconds % 60L == 0L -> 1
            else -> 0
        }
        customInput.setText((seconds / UNIT_SECONDS[customUnit]).toString())
    }

    private fun renderIntervalChips() {
        presetRow.removeAllViews()
        PRESETS.forEach { (label, seconds) ->
            presetRow.addView(UiKit.chip(this, label, !customMode && intervalSec == seconds) {
                customMode = false
                intervalSec = seconds
                renderIntervalChips()
            }, chipParams())
        }
        presetRow.addView(UiKit.chip(this, "Custom", customMode) {
            customMode = true
            renderIntervalChips()
        }, chipParams())
        customBox.visibility = if (customMode) View.VISIBLE else View.GONE
        unitRow.removeAllViews()
        UNIT_LABELS.forEachIndexed { index, label ->
            unitRow.addView(UiKit.chip(this, label, customUnit == index) {
                customUnit = index
                renderIntervalChips()
            }, chipParams())
        }
    }

    // ------------------------------------------------------------------ device albums

    private fun permissionName(): String =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE

    private fun hasPhotoPermission(): Boolean = checkSelfPermission(permissionName()) == PackageManager.PERMISSION_GRANTED

    private fun loadAlbums() {
        if (!hasPhotoPermission()) {
            albumList.removeAllViews()
            albumList.addView(UiKit.text(this, "Allow photo access to choose albums from this device.", 12f, UiKit.MUTED).apply { setPadding(0, d(4), 0, d(10)) })
            albumList.addView(UiKit.button(this, "Allow photo access", false) { requestPermissions(arrayOf(permissionName()), REQUEST_PERMISSION) })
            return
        }
        Thread {
            val found = LinkedHashMap<String, Album>()
            try {
                contentResolver.query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    arrayOf(MediaStore.Images.Media.BUCKET_ID, MediaStore.Images.Media.BUCKET_DISPLAY_NAME), null, null, null)?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val id = cursor.getString(0) ?: continue
                        val old = found[id]
                        found[id] = Album(id, old?.name ?: (cursor.getString(1) ?: "Untitled"), (old?.count ?: 0) + 1)
                    }
                }
            } catch (_: Exception) { }
            val sorted = found.values.sortedWith(compareByDescending<Album> { it.id in chosenBuckets }.thenByDescending { it.count })
            runOnUiThread { albums = sorted; renderAlbums() }
        }.start()
    }

    private fun renderAlbums() {
        albumList.removeAllViews()
        if (albums.isEmpty()) {
            albumList.addView(UiKit.text(this, "No albums found. If you chose \"Select photos\", allow all photos in Android settings.", 12f, UiKit.MUTED).apply { setPadding(0, d(4), 0, 0) })
            return
        }
        val visible = if (showAllAlbums || albums.size <= VISIBLE_ALBUMS) albums else albums.take(VISIBLE_ALBUMS)
        visible.forEach { album ->
            albumList.addView(CheckBox(this).apply {
                text = "${album.name}  ·  ${album.count}"
                textSize = 14f
                setTextColor(UiKit.INK)
                buttonTintList = ColorStateList.valueOf(UiKit.BRAND)
                isChecked = album.id in chosenBuckets
                setPadding(d(4), d(6), 0, d(6))
                setOnCheckedChangeListener { _, checked ->
                    if (checked) chosenBuckets.add(album.id) else chosenBuckets.remove(album.id)
                    loadPreviewPhoto()
                }
            })
        }
        if (albums.size > VISIBLE_ALBUMS) {
            albumList.addView(UiKit.text(this, if (showAllAlbums) "Show fewer" else "Show all ${albums.size} albums", 13f, UiKit.BRAND_DARK, true).apply {
                setPadding(d(4), d(10), 0, d(2))
                setOnClickListener { showAllAlbums = !showAllAlbums; renderAlbums() }
            })
        }
    }

    // ------------------------------------------------------------------ Google Photos / cloud picks

    private fun pickPhotos() {
        try {
            val picker = if (Build.VERSION.SDK_INT >= 33) {
                Intent(MediaStore.ACTION_PICK_IMAGES).apply {
                    type = "image/*"
                    putExtra(MediaStore.EXTRA_PICK_IMAGES_MAX, MediaStore.getPickImagesMaxLimit())
                    if (Build.VERSION.SDK_INT >= 35) putExtra("android.provider.extra.PICK_IMAGES_LAUNCH_TAB", 0)
                }
            } else {
                Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*")
                    .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                    .addCategory(Intent.CATEGORY_OPENABLE)
            }
            startActivityForResult(picker, REQUEST_PICK)
        } catch (error: Exception) {
            toast("The photo picker could not open.")
        }
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_PICK || resultCode != RESULT_OK || data == null) return
        val uris = ArrayList<Uri>()
        data.clipData?.let { clip -> for (index in 0 until clip.itemCount) uris += clip.getItemAt(index).uri }
        if (uris.isEmpty()) data.data?.let { uris += it }
        importCloudPhotos(uris)
    }

    private fun importCloudPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        cloudSummary.text = "Adding ${uris.size} photos…"
        Thread {
            val directory = Prefs.cloudDir(this, widgetId).apply { mkdirs() }
            var imported = 0
            uris.forEachIndexed { index, uri ->
                try {
                    val bitmap = Engine.decode(this, uri, 1400) ?: return@forEachIndexed
                    val file = File(directory, "photo_${System.nanoTime()}_$index.jpg")
                    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
                    bitmap.recycle()
                    imported++
                } catch (_: Exception) { }
            }
            Engine.reset(widgetId)
            runOnUiThread {
                refreshCloudSummary()
                loadPreviewPhoto()
                toast(if (imported > 0) "Added $imported photos" else "Couldn't add those photos")
            }
        }.start()
    }

    private fun refreshCloudSummary() {
        val count = Prefs.cloudCount(this, widgetId)
        cloudSummary.text = if (count == 0) "No photos added yet" else "$count ${if (count == 1) "photo" else "photos"} added"
        cloudRemove.visibility = if (count == 0) View.GONE else View.VISIBLE
    }

    private fun confirmRemoveCloud() {
        AlertDialog.Builder(this)
            .setMessage("Remove all photos you added from Google Photos to this widget?")
            .setPositiveButton("Remove") { _, _ ->
                Prefs.cloudDir(this, widgetId).deleteRecursively()
                Engine.reset(widgetId)
                refreshCloudSummary()
                loadPreviewPhoto()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_PERMISSION) { loadAlbums(); loadPreviewPhoto() }
    }

    // ------------------------------------------------------------------ save

    private fun saveWidget() {
        val seconds = if (customMode) {
            (customInput.text.toString().toLongOrNull() ?: 30L).coerceIn(1L, 100000L) * UNIT_SECONDS[customUnit]
        } else intervalSec
        val interval = seconds.coerceAtLeast(3L)
        if (chosenBuckets.isEmpty() && Prefs.cloudCount(this, widgetId) == 0) {
            toast("Choose an album or add photos first")
            return
        }
        val widgetName = nameInput.text?.toString()?.trim().orEmpty().ifBlank { "My widget $widgetId" }
        Prefs.save(this, widgetId, chosenBuckets, interval, selectedFrame, widgetName)
        Engine.reset(widgetId)
        Thread { Engine.renderWidget(this, widgetId, true) }.start()
        try { startForegroundService(Intent(this, ShuffleService::class.java)) } catch (_: Exception) { }
        if (!editMode) setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        toast("Saved")
        finish()
    }
}
