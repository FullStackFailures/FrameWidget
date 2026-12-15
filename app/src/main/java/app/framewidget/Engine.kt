package app.framewidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.*
import android.graphics.*
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.SizeF
import android.provider.MediaStore
import android.widget.RemoteViews
import java.io.File
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Image rotation and rendering are isolated by appWidgetId. */
object Engine {
    private data class WheelState(
        var pool: List<Uri> = emptyList(),
        var poolAt: Long = 0L,
        var bag: ArrayDeque<Uri> = ArrayDeque(),
        var current: Uri? = null,
        var signature: String = "",
        var restored: Boolean = false
    )

    private val states = HashMap<Int, WheelState>()

    /** Drop only in-memory state. The saved cycle remains available after an app/process restart. */
    @Synchronized fun reset(id: Int) { states.remove(id) }
    @Synchronized fun resetAll() { states.clear() }

    private fun state(id: Int) = states.getOrPut(id) { WheelState() }

    private fun loadPool(ctx: Context, id: Int): List<Uri> {
        val list = ArrayList<Uri>()
        val buckets = Prefs.buckets(ctx, id).toList()
        val external = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        if (buckets.isNotEmpty()) {
            val selection = "${MediaStore.Images.Media.BUCKET_ID} IN (${buckets.joinToString(",") { "?" }})"
            try {
                ctx.contentResolver.query(external, arrayOf(MediaStore.Images.Media._ID), selection, buckets.toTypedArray(), null)?.use { cursor ->
                    while (cursor.moveToNext()) list += ContentUris.withAppendedId(external, cursor.getLong(0))
                }
            } catch (_: Exception) { }
        }
        Prefs.cloudDir(ctx, id).listFiles()?.filter { it.isFile }?.forEach { list += Uri.fromFile(it) }
        return list.distinct()
    }

    private fun poolSignature(pool: List<Uri>): String {
        val stableList = pool.map { it.toString() }.sorted().joinToString("\n")
        val digest = MessageDigest.getInstance("SHA-256").digest(stableList.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }

    /**
     * Restore the persisted no-repeat queue on process start. Re-querying the gallery does not
     * reset the queue unless the actual selected photo set changes.
     */
    private fun prepareWheel(ctx: Context, id: Int, s: WheelState) {
        val now = System.currentTimeMillis()
        if (s.poolAt != 0L && now - s.poolAt <= 600_000L) return

        val freshPool = loadPool(ctx, id)
        val freshSignature = poolSignature(freshPool)
        if (!s.restored) {
            val saved = Prefs.wheelSnapshot(ctx, id)
            s.current = saved.current?.let { Uri.parse(it) }
            if (saved.signature == freshSignature) {
                val allowed = freshPool.map { it.toString() }.toHashSet()
                s.bag = ArrayDeque<Uri>().apply { addAll(saved.remaining.filter { it in allowed }.map { Uri.parse(it) }) }
            } else {
                s.bag.clear()
                if (s.current?.let { it !in freshPool } == true) s.current = null
            }
            s.restored = true
        } else if (s.signature != freshSignature) {
            // The source pool changed (album edited or photos added/removed): start a new cycle.
            s.bag.clear()
            if (s.current?.let { it !in freshPool } == true) s.current = null
        }

        s.pool = freshPool
        s.signature = freshSignature
        s.poolAt = now
    }

    private fun next(ctx: Context, id: Int, s: WheelState): Uri? {
        prepareWheel(ctx, id, s)
        if (s.pool.isEmpty()) return null

        // A complete randomized pass is consumed before another shuffled pass is created.
        if (s.bag.isEmpty()) {
            s.bag.addAll(s.pool.shuffled())
            // Avoid the boundary repeat when a new cycle starts.
            if (s.bag.size > 1 && s.bag.first() == s.current) {
                s.bag.add(s.bag.removeFirst())
            }
        }

        val chosen = s.bag.removeFirstOrNull()
        s.current = chosen
        Prefs.saveWheel(ctx, id, s.signature, s.bag.map { it.toString() }, chosen?.toString())
        return chosen
    }

    fun decode(ctx: Context, uri: Uri, maxSide: Int): Bitmap? = try {
        val resolver = ctx.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        }
        val orientation = try {
            resolver.openInputStream(uri)?.use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }
        } catch (_: Exception) { 1 }
        val degrees = when (orientation) { 6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f }
        if (bitmap != null && degrees != 0f) {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees) }, true)
        } else bitmap
    } catch (_: Exception) { null }

    @Synchronized fun renderAll(c: Context, advance: Boolean) {
        val context = c.applicationContext
        Prefs.migrateLegacy(context)
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, PhotoWidgetProvider::class.java))
        ids.forEach { id ->
            Prefs.ensure(context, id)
            renderOne(context, manager, id, advance)
        }
    }

    @Synchronized fun renderWidget(c: Context, id: Int, advance: Boolean) {
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val context = c.applicationContext
        Prefs.ensure(context, id)
        val manager = AppWidgetManager.getInstance(context)
        renderOne(context, manager, id, advance)
    }

    @Synchronized fun renderDue(c: Context) {
        val context = c.applicationContext
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, PhotoWidgetProvider::class.java))
        val now = System.currentTimeMillis()
        for (id in ids) {
            Prefs.ensure(context, id)
            val intervalMs = Prefs.intervalSec(context, id).coerceAtLeast(3L) * 1000L
            if (now - Prefs.lastRefresh(context, id) >= intervalMs) renderOne(context, manager, id, true)
        }
    }

    @Synchronized fun nextDelayMillis(c: Context): Long {
        val context = c.applicationContext
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, PhotoWidgetProvider::class.java))
        if (ids.isEmpty()) return 30_000L
        val now = System.currentTimeMillis()
        val wait = ids.minOf { id ->
            val remaining = Prefs.intervalSec(context, id).coerceAtLeast(3L) * 1000L - (now - Prefs.lastRefresh(context, id))
            remaining.coerceAtLeast(3_000L)
        }
        return wait.coerceAtLeast(3_000L)
    }

    private fun renderOne(ctx: Context, manager: AppWidgetManager, id: Int, advance: Boolean) {
        val s = state(id)
        prepareWheel(ctx, id, s)
        if (advance || s.current == null) s.current = next(ctx, id, s)
        var bitmap: Bitmap? = null
        var attempts = 0
        val maxAttempts = s.pool.size.coerceAtLeast(1)
        while (bitmap == null && attempts < maxAttempts) {
            val uri = s.current ?: break
            bitmap = decode(ctx, uri, 1100)
            attempts++
            if (bitmap == null && attempts < maxAttempts) s.current = next(ctx, id, s)
        }

        val options = manager.getAppWidgetOptions(id)
        val density = ctx.resources.displayMetrics.density
        val tapIntent = Intent(ctx, PhotoWidgetProvider::class.java)
            .setAction(PhotoWidgetProvider.NEXT)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        val pending = PendingIntent.getBroadcast(ctx, id, tapIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        // Android 12+ can supply the launcher's real widget size alternatives. Build a
        // correctly proportioned bitmap for each one so resize/orientation changes do not
        // leave a small square image stretched inside a wide or tall widget.
        val suppliedSizes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES).orEmpty()
        } else emptyList()

        if (suppliedSizes.isNotEmpty()) {
            val responsiveViews = LinkedHashMap<SizeF, RemoteViews>()
            suppliedSizes.distinctBy { Pair(it.width.roundToInt(), it.height.roundToInt()) }.forEach { size ->
                responsiveViews[size] = buildWidgetViews(
                    ctx, id, bitmap,
                    size.width, size.height, density, pending
                )
            }
            if (responsiveViews.isNotEmpty()) {
                manager.updateAppWidget(id, RemoteViews(responsiveViews))
            }
        } else {
            // Older launchers do not always provide OPTION_APPWIDGET_SIZES.
            val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 110).coerceAtLeast(1).toFloat()
            val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110).coerceAtLeast(1).toFloat()
            manager.updateAppWidget(id, buildWidgetViews(ctx, id, bitmap, widthDp, heightDp, density, pending))
        }
        bitmap?.recycle()
        Prefs.markRefreshed(ctx, id)
    }

    private fun buildWidgetViews(
        context: Context,
        widgetId: Int,
        source: Bitmap?,
        widthDp: Float,
        heightDp: Float,
        density: Float,
        pendingIntent: PendingIntent
    ): RemoteViews {
        val widthPx = (widthDp.coerceAtLeast(1f) * density).roundToInt().coerceAtLeast(1)
        val heightPx = (heightDp.coerceAtLeast(1f) * density).roundToInt().coerceAtLeast(1)
        val scale = min(1f, 720f / max(widthPx, heightPx).toFloat())
        val outputWidth = max(1, (widthPx * scale).roundToInt())
        val outputHeight = max(1, (heightPx * scale).roundToInt())
        val views = RemoteViews(context.packageName, R.layout.widget)
        if (source != null) {
            val rendered = Frames.render(source, outputWidth, outputHeight, Prefs.frame(context, widgetId), density * scale)
            views.setImageViewBitmap(R.id.img, rendered)
        } else {
            views.setImageViewResource(R.id.img, R.drawable.widget_placeholder)
        }
        views.setContentDescription(R.id.img, context.getString(R.string.widget_content_description))
        views.setOnClickPendingIntent(R.id.root, pendingIntent)
        return views
    }
}
