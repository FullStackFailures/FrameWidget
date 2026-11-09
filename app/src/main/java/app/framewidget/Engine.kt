package app.framewidget
import android.appwidget.AppWidgetManager
import android.content.*
import android.graphics.*
import android.media.ExifInterface
import android.net.Uri
import android.provider.MediaStore
import android.app.PendingIntent
import android.widget.RemoteViews
import java.io.File
import kotlin.math.max
import kotlin.math.min

object Engine {
    private var pool: List<Uri> = emptyList()
    private var poolAt = 0L
    private val bag = ArrayDeque<Uri>()
    private var current: Uri? = null

    @Synchronized fun reset() { pool = emptyList(); bag.clear(); current = null }

    private fun loadPool(ctx: Context): List<Uri> {
        val list = ArrayList<Uri>()
        val ids = Prefs.buckets(ctx).toList()
        val ext = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        if (ids.isNotEmpty()) {
            val sel = "${MediaStore.Images.Media.BUCKET_ID} IN (${ids.joinToString(",") { "?" }})"
            try { ctx.contentResolver.query(ext, arrayOf(MediaStore.Images.Media._ID), sel, ids.toTypedArray(), null)?.use { c ->
                while (c.moveToNext()) list += ContentUris.withAppendedId(ext, c.getLong(0)) } } catch (_: Exception) {}
        }
        File(ctx.filesDir, "gp").listFiles()?.forEach { list += Uri.fromFile(it) }
        return list
    }

    private fun next(ctx: Context): Uri? {
        if (pool.isEmpty() || System.currentTimeMillis() - poolAt > 600_000) { pool = loadPool(ctx); poolAt = System.currentTimeMillis(); bag.clear() }
        if (bag.isEmpty()) {
            bag.addAll(pool.shuffled())
            if (bag.size > 1 && bag.first() == current) bag.addLast(bag.removeFirst())
        }
        return bag.removeFirstOrNull()
    }

    private fun decode(ctx: Context, uri: Uri, maxSide: Int): Bitmap? = try {
        val cr = ctx.contentResolver
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
        var s = 1
        while (o.outWidth / (s * 2) >= maxSide && o.outHeight / (s * 2) >= maxSide) s *= 2
        val bmp = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s }) }
        val ori = try { cr.openInputStream(uri)?.use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) } } catch (_: Exception) { 1 }
        val deg = when (ori) { 6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f }
        if (bmp != null && deg != 0f) Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(deg) }, true) else bmp
    } catch (_: Exception) { null }

    @Synchronized fun render(c: Context, advance: Boolean) {
        val ctx = c.applicationContext
        val mgr = AppWidgetManager.getInstance(ctx)
        val ids = mgr.getAppWidgetIds(ComponentName(ctx, PhotoWidgetProvider::class.java))
        if (ids.isEmpty()) return
        if (advance || current == null) current = next(ctx)
        var src: Bitmap? = null
        // try a few times in case a file was deleted
        var tries = 0
        while (src == null && tries < 5) { val u = current ?: break; src = decode(ctx, u, 1000); if (src == null) { current = next(ctx); tries++ } }
        val frame = Prefs.frame(ctx)
        val d = ctx.resources.displayMetrics.density
        val pi = PendingIntent.getBroadcast(ctx, 0, Intent(ctx, PhotoWidgetProvider::class.java).setAction(PhotoWidgetProvider.NEXT),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        for (id in ids) {
            val o = mgr.getAppWidgetOptions(id)
            val w0 = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 110) * d
            val h0 = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110) * d
            val sc = min(1f, 900f / max(w0, h0))
            val rv = RemoteViews(ctx.packageName, R.layout.widget)
            if (src != null) rv.setImageViewBitmap(R.id.img,
                Frames.render(src, max(64, (w0 * sc).toInt()), max(64, (h0 * sc).toInt()), frame, d * sc))
            rv.setOnClickPendingIntent(R.id.root, pi)
            mgr.updateAppWidget(id, rv)
        }
    }
}
