package app.framewidget

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.text.InputType
import android.view.WindowInsets
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import java.io.File
import kotlin.math.roundToInt

class MainActivity : Activity() {
    companion object {
        const val GOOGLE_AUTH_REQUEST = 77
        private const val PERMISSIONS_REQUEST = 1
        private const val MAX_INTERVAL_SECONDS = WidgetConfig.MAX_INTERVAL_SECONDS
    }

    private lateinit var albumsBox: LinearLayout
    private lateinit var statusView: TextView
    private val chosenBuckets = HashSet<String>()
    private lateinit var googlePhotos: GPhotos

    fun status(message: String) {
        runOnUiThread {
            if (::statusView.isInitialized && !isFinishing && !isDestroyed) {
                statusView.text = message
            }
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).roundToInt()

    private fun sectionLabel(value: String, sizeSp: Float = 15f) =
        TextView(this).apply {
            text = value
            textSize = sizeSp
            setPadding(0, dp(24), 0, dp(8))
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        googlePhotos = GPhotos(this)
        chosenBuckets.addAll(Prefs.buckets(this))

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(28), dp(24), dp(28), dp(24))
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            addView(content)
        }
        setContentView(scroll)

        // Targeting Android 15+ makes edge-to-edge the default. Apply system-bar
        // insets to the scroll content so no controls are hidden behind system UI.
        scroll.setOnApplyWindowInsetsListener { _, insets ->
            var topInset = 0
            var bottomInset = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val systemBars = insets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                topInset = systemBars.top
                bottomInset = systemBars.bottom
            } else {
                @Suppress("DEPRECATION")
                val legacyTop = insets.systemWindowInsetTop
                @Suppress("DEPRECATION")
                val legacyBottom = insets.systemWindowInsetBottom
                topInset = legacyTop
                bottomInset = legacyBottom
            }
            content.setPadding(dp(28), dp(24) + topInset, dp(28), dp(24) + bottomInset)
            insets
        }
        scroll.requestApplyInsets()

        content.addView(sectionLabel(getString(R.string.app_name), 26f))
        content.addView(
            sectionLabel(
                "1) Device albums",
            )
        )
        content.addView(
            sectionLabel(
                "Choose photo folders indexed by Android, including Samsung Gallery albums.",
                13f
            )
        )

        albumsBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        content.addView(albumsBox)

        content.addView(
            sectionLabel("2) Google Photos", 18f)
        )
        content.addView(
            sectionLabel(
                "Import selected cloud photos with Google's secure Picker. Device albums work without Google Photos setup.",
                13f
            )
        )
        content.addView(Button(this).apply {
            text = "Pick from Google Photos"
            setOnClickListener { googlePhotos.start() }
        })
        content.addView(Button(this).apply {
            text = "Remove imported Google Photos pictures"
            setOnClickListener {
                val imported = File(filesDir, "gp")
                if (imported.exists() && !imported.deleteRecursively()) {
                    status("Could not remove the imported photo folder. Try again.")
                    return@setOnClickListener
                }
                Engine.reset()
                Thread(
                    { Engine.render(this@MainActivity, true) },
                    "frames-widget-refresh"
                ).start()
                status("Imported Google Photos pictures removed.")
            }
        })

        statusView = TextView(this)
        content.addView(statusView)

        content.addView(sectionLabel("3) Shuffle interval", 18f))
        val savedSeconds = Prefs.intervalSec(this)
        val (displayedAmount, unitIndex) = when {
            savedSeconds % 3600L == 0L -> Pair(savedSeconds / 3600L, 2)
            savedSeconds % 60L == 0L -> Pair(savedSeconds / 60L, 1)
            else -> Pair(savedSeconds, 0)
        }
        val amountInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(displayedAmount.toString())
            minEms = 4
            contentDescription = "Shuffle interval amount"
        }
        val unitInput = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                listOf("seconds", "minutes", "hours")
            )
            setSelection(unitIndex)
            contentDescription = "Shuffle interval unit"
        }
        content.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(amountInput)
            addView(unitInput)
        })

        content.addView(sectionLabel("4) Photo frame", 18f))
        val frameInput = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                Frames.names
            )
            setSelection(Frames.names.indexOf(Prefs.frame(this@MainActivity)).coerceAtLeast(0))
            contentDescription = "Photo frame style"
        }
        content.addView(frameInput)

        content.addView(Button(this).apply {
            text = "APPLY / START"
            setOnClickListener {
                val requestedAmount = amountInput.text.toString().toLongOrNull() ?: 1L
                val multiplier = longArrayOf(1L, 60L, 3600L)[unitInput.selectedItemPosition]
                val maximumForUnit = MAX_INTERVAL_SECONDS / multiplier
                val seconds = (requestedAmount.coerceIn(1L, maximumForUnit) * multiplier)
                    .coerceIn(3L, MAX_INTERVAL_SECONDS)
                val frame = Frames.names.getOrNull(frameInput.selectedItemPosition) ?: "Rounded"

                Prefs.save(this@MainActivity, chosenBuckets, seconds, frame)
                Engine.reset()
                stopService(Intent(this@MainActivity, ShuffleService::class.java))

                try {
                    startForegroundService(Intent(this@MainActivity, ShuffleService::class.java))
                    Thread(
                        { Engine.render(this@MainActivity, true) },
                        "frames-widget-initial-render"
                    ).start()
                    status("Applied. Photos rotate every $seconds seconds. Tap the widget to skip.")
                } catch (error: Exception) {
                    status(
                        "Could not start photo updates: ${error.message ?: "Check notification and battery settings."}"
                    )
                }
            }
        })

        content.addView(
            sectionLabel(
                "Add Frames Widget to your home screen, select at least one album, and press APPLY. " +
                    "For more reliable background updates, allow unrestricted battery usage if your device offers that option.",
                13f
            )
        )

        requestMissingPermissions()
    }

    private fun hasPhotoPermission(): Boolean {
        return when {
            Build.VERSION.SDK_INT >= 34 ->
                checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) ==
                    PackageManager.PERMISSION_GRANTED ||
                    checkSelfPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) ==
                    PackageManager.PERMISSION_GRANTED
            Build.VERSION.SDK_INT >= 33 ->
                checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) ==
                    PackageManager.PERMISSION_GRANTED
            else ->
                checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) ==
                    PackageManager.PERMISSION_GRANTED
        }
    }

    private fun requestMissingPermissions() {
        val required = buildList {
            when {
                Build.VERSION.SDK_INT >= 34 -> {
                    if (checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) !=
                        PackageManager.PERMISSION_GRANTED
                    ) add(Manifest.permission.READ_MEDIA_IMAGES)
                    if (checkSelfPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) !=
                        PackageManager.PERMISSION_GRANTED
                    ) add(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
                }
                Build.VERSION.SDK_INT >= 33 -> {
                    if (checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) !=
                        PackageManager.PERMISSION_GRANTED
                    ) add(Manifest.permission.READ_MEDIA_IMAGES)
                }
                else -> {
                    if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) !=
                        PackageManager.PERMISSION_GRANTED
                    ) add(Manifest.permission.READ_EXTERNAL_STORAGE)
                }
            }

            if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (required.isEmpty()) {
            loadAlbums()
        } else {
            requestPermissions(required.distinct().toTypedArray(), PERMISSIONS_REQUEST)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSIONS_REQUEST) {
            if (!hasPhotoPermission()) {
                status(
                    "Photo access is not enabled. Grant access to all photos or selected photos to use device albums."
                )
            }
            loadAlbums()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == GOOGLE_AUTH_REQUEST) {
            if (resultCode == RESULT_OK) {
                googlePhotos.onAuthResult(data)
            } else {
                status("Google Photos authorization was cancelled.")
            }
        }
    }

    private fun openAppSettings() {
        startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", packageName, null)
            )
        )
    }

    private fun loadAlbums() {
        if (!hasPhotoPermission()) {
            albumsBox.removeAllViews()
            albumsBox.addView(TextView(this).apply {
                text = "Photo access is not enabled. Grant access to all photos or selected photos to show device albums."
            })
            albumsBox.addView(Button(this).apply {
                text = "Open app permissions"
                setOnClickListener { openAppSettings() }
            })
            return
        }

        Thread({
            val albums = LinkedHashMap<String, Pair<String, Int>>()
            try {
                contentResolver.query(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    arrayOf(
                        MediaStore.Images.Media.BUCKET_ID,
                        MediaStore.Images.Media.BUCKET_DISPLAY_NAME
                    ),
                    null,
                    null,
                    "${MediaStore.Images.Media.DATE_ADDED} DESC"
                )?.use { cursor ->
                    val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_ID)
                    val nameColumn = cursor.getColumnIndexOrThrow(
                        MediaStore.Images.Media.BUCKET_DISPLAY_NAME
                    )
                    while (cursor.moveToNext()) {
                        val bucketId = cursor.getString(idColumn) ?: continue
                        val bucketName = cursor.getString(nameColumn) ?: "Unknown album"
                        val previous = albums[bucketId]
                        albums[bucketId] = Pair(bucketName, (previous?.second ?: 0) + 1)
                    }
                }
            } catch (error: SecurityException) {
                status("Photo access changed. Re-open app permissions and try again.")
            } catch (error: Exception) {
                status("Could not read device albums: ${error.message ?: "Unknown error"}")
            }

            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                albumsBox.removeAllViews()

                if (albums.isEmpty()) {
                    albumsBox.addView(TextView(this).apply {
                        text = "No accessible images or albums were found. Check photo permissions and try again."
                    })
                }

                albums.entries.sortedByDescending { it.value.second }.forEach { (bucketId, album) ->
                    albumsBox.addView(CheckBox(this).apply {
                        text = "${album.first} (${album.second})"
                        isChecked = bucketId in chosenBuckets
                        setOnCheckedChangeListener { _, checked ->
                            if (checked) chosenBuckets += bucketId else chosenBuckets -= bucketId
                        }
                    })
                }
            }
        }, "frames-widget-album-scan").start()
    }
}
