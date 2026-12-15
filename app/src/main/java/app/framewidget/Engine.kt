package app.framewidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.provider.MediaStore
import android.widget.RemoteViews
import java.io.File
import kotlin.math.max
import kotlin.math.min

object Engine {
    private var pool: List<Uri> = emptyList()
    private var poolAt = 0L
    private val bag = ArrayDeque<Uri>()
    private var current: Uri? = null

    @Synchronized
    fun reset() {
        pool = emptyList()
        poolAt = 0L
        bag.clear()
        current = null
    }

    private fun loadPool(context: Context): List<Uri> {
        val result = ArrayList<Uri>()
        val selectedBuckets = Prefs.buckets(context).toList()
        val imagesUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI

        if (selectedBuckets.isNotEmpty()) {
            val placeholders = selectedBuckets.joinToString(",") { "?" }
            val selection = "${MediaStore.Images.Media.BUCKET_ID} IN ($placeholders)"
            try {
                context.contentResolver.query(
                    imagesUri,
                    arrayOf(MediaStore.Images.Media._ID),
                    selection,
                    selectedBuckets.toTypedArray(),
                    "${MediaStore.Images.Media.DATE_ADDED} DESC"
                )?.use { cursor ->
                    val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                    while (cursor.moveToNext()) {
                        result += ContentUris.withAppendedId(imagesUri, cursor.getLong(idColumn))
                    }
                }
            } catch (_: SecurityException) {
                // Photo access can be revoked or narrowed while the widget is active.
            } catch (_: Exception) {
                // An unavailable album should not crash the widget service.
            }
        }

        File(context.filesDir, "gp").listFiles()
            ?.filter { it.isFile && it.length() > 0L }
            ?.forEach { result += Uri.fromFile(it) }

        return result
    }

    private fun next(context: Context): Uri? {
        if (pool.isEmpty() || System.currentTimeMillis() - poolAt > 600_000L) {
            pool = loadPool(context)
            poolAt = System.currentTimeMillis()
            bag.clear()
        }

        if (pool.isEmpty()) return null

        if (bag.isEmpty()) {
            bag.addAll(pool.shuffled())
            if (bag.size > 1 && bag.first() == current) {
                bag.addLast(bag.removeFirst())
            }
        }

        return bag.removeFirstOrNull()
    }

    private fun decode(context: Context, uri: Uri, maxSide: Int): Bitmap? {
        return try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }

            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                null
            } else {
                // Downsample against the longest edge. Portrait images used to bypass
                // sampling when only one dimension exceeded maxSide.
                val longestSide = max(bounds.outWidth, bounds.outHeight).toLong()
                var sampleSize = 1
                while (longestSide / (sampleSize.toLong() * 2L) >= maxSide.toLong()) {
                    sampleSize *= 2
                }

                val bitmap = resolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(
                        stream,
                        null,
                        BitmapFactory.Options().apply {
                            inSampleSize = sampleSize
                            inPreferredConfig = Bitmap.Config.ARGB_8888
                        }
                    )
                }

                if (bitmap == null) {
                    null
                } else {
                    val orientation = try {
                        resolver.openInputStream(uri)?.use { stream ->
                            ExifInterface(stream).getAttributeInt(
                                ExifInterface.TAG_ORIENTATION,
                                ExifInterface.ORIENTATION_NORMAL
                            )
                        } ?: ExifInterface.ORIENTATION_NORMAL
                    } catch (_: Exception) {
                        ExifInterface.ORIENTATION_NORMAL
                    }

                    val matrix = Matrix()
                    when (orientation) {
                        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
                        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
                        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
                        ExifInterface.ORIENTATION_TRANSPOSE -> {
                            matrix.setRotate(90f)
                            matrix.postScale(-1f, 1f)
                        }
                        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
                        ExifInterface.ORIENTATION_TRANSVERSE -> {
                            matrix.setRotate(270f)
                            matrix.postScale(-1f, 1f)
                        }
                        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(270f)
                    }

                    if (matrix.isIdentity()) {
                        bitmap
                    } else {
                        Bitmap.createBitmap(
                            bitmap,
                            0,
                            0,
                            bitmap.width,
                            bitmap.height,
                            matrix,
                            true
                        ).also { transformed ->
                            if (transformed !== bitmap) bitmap.recycle()
                        }
                    }
                }
            }
        } catch (_: SecurityException) {
            null
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }

    @Synchronized
    fun render(context: Context, advance: Boolean) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val widgetIds = manager.getAppWidgetIds(
            ComponentName(appContext, PhotoWidgetProvider::class.java)
        )
        if (widgetIds.isEmpty()) return

        if (advance || current == null) current = next(appContext)

        var source: Bitmap? = null
        var attempts = 0
        while (source == null && attempts < 5) {
            val uri = current ?: break
            source = decode(appContext, uri, 1000)
            if (source == null) {
                current = next(appContext)
                attempts++
            }
        }
        if (source == null) current = null

        val frame = Prefs.frame(appContext)
        val density = appContext.resources.displayMetrics.density
        val clickIntent = PendingIntent.getBroadcast(
            appContext,
            0,
            Intent(appContext, PhotoWidgetProvider::class.java)
                .setAction(PhotoWidgetProvider.NEXT),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        for (widgetId in widgetIds) {
            val options = manager.getAppWidgetOptions(widgetId)
            val widthPx = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 110) * density
            val heightPx = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110) * density
            val scale = min(1f, 900f / max(widthPx, heightPx))
            val views = RemoteViews(appContext.packageName, R.layout.widget)

            if (source != null) {
                views.setImageViewBitmap(
                    R.id.img,
                    Frames.render(
                        source,
                        max(64, (widthPx * scale).toInt()),
                        max(64, (heightPx * scale).toInt()),
                        frame,
                        density * scale
                    )
                )
            } else {
                views.setImageViewResource(R.id.img, R.drawable.widget_empty)
            }

            views.setOnClickPendingIntent(R.id.root, clickIntent)
            manager.updateAppWidget(widgetId, views)
        }

        // Frames.render copies the source into each widget-sized output bitmap.
        // The decoded source is no longer needed after all widgets are updated.
        source?.recycle()
    }
}
