package app.framewidget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var content: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Prefs.migrateLegacy(this)
        window.statusBarColor = UiKit.BG
        window.navigationBarColor = UiKit.BG
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiKit.dp(this@MainActivity, 20), UiKit.dp(this@MainActivity, 24), UiKit.dp(this@MainActivity, 20), UiKit.dp(this@MainActivity, 28))
        }
        setContentView(ScrollView(this).apply { setBackgroundColor(UiKit.BG); isFillViewport = true; addView(body) })

        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        header.addView(ImageView(this).apply { setImageResource(R.mipmap.ic_launcher) }, LinearLayout.LayoutParams(UiKit.dp(this, 52), UiKit.dp(this, 52)))
        header.addView(UiKit.text(this, "Frame Widget", 22f, UiKit.INK, true),
            LinearLayout.LayoutParams(-2, -2).apply { leftMargin = UiKit.dp(this@MainActivity, 12) })
        body.addView(header)
        body.addView(UiKit.space(this, 22))

        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        body.addView(content)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        content.removeAllViews()
        val ids = AppWidgetManager.getInstance(this)
            .getAppWidgetIds(ComponentName(this, PhotoWidgetProvider::class.java)).sorted()
        if (ids.isEmpty()) showEmptyState() else showWidgets(ids)
        showFooter()
    }

    private fun showEmptyState() {
        val card = UiKit.card(this, 20)
        card.addView(UiKit.text(this, "Add your first widget", 18f, UiKit.INK, true))
        card.addView(UiKit.space(this, 14))
        listOf(
            "Long-press an empty spot on your home screen.",
            "Tap Widgets, then find Frame Widget.",
            "Drag it onto the screen and choose your photos."
        ).forEachIndexed { index, step ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(UiKit.text(this, "${index + 1}", 14f, UiKit.BRAND_DARK, true).apply {
                gravity = Gravity.CENTER
                background = UiKit.shape(this@MainActivity, UiKit.TINT, 50)
            }, LinearLayout.LayoutParams(UiKit.dp(this, 26), UiKit.dp(this, 26)))
            row.addView(UiKit.text(this, step, 14f, UiKit.INK),
                LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = UiKit.dp(this@MainActivity, 12); topMargin = UiKit.dp(this@MainActivity, 2) })
            card.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = UiKit.dp(this@MainActivity, 12) })
        }
        content.addView(card)
    }

    private fun showWidgets(ids: List<Int>) {
        content.addView(UiKit.text(this, "Your widgets", 17f, UiKit.INK, true))
        content.addView(UiKit.space(this, 10))
        val density = resources.displayMetrics.density
        val sample = Frames.previewSource()
        ids.forEach { id ->
            Prefs.ensure(this, id)
            val row = UiKit.card(this, 12)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL

            val thumb = Frames.render(sample, UiKit.dp(this, 64), UiKit.dp(this, 64), Prefs.frame(this, id), density)
            row.addView(ImageView(this).apply { setImageBitmap(thumb) }, LinearLayout.LayoutParams(UiKit.dp(this, 64), UiKit.dp(this, 64)))

            val details = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            details.addView(UiKit.text(this, Prefs.widgetName(this, id), 16f, UiKit.INK, true))
            details.addView(UiKit.text(this, summary(id), 12f, UiKit.MUTED))
            row.addView(details, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = UiKit.dp(this@MainActivity, 14) })
            row.addView(UiKit.text(this, "›", 26f, UiKit.MUTED))

            row.setOnClickListener {
                startActivity(Intent(this, WidgetConfigActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    .putExtra(WidgetConfigActivity.EXTRA_EDIT_MODE, true))
            }
            content.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = UiKit.dp(this@MainActivity, 10) })
        }
        sample.recycle()

        content.addView(UiKit.text(this, "To add another, long-press your home screen and choose Widgets.", 12f, UiKit.MUTED)
            .apply { setPadding(UiKit.dp(this@MainActivity, 4), UiKit.dp(this@MainActivity, 4), 0, 0) })
        if (!batteryTipDismissed()) showBatteryTip()
    }

    private fun summary(id: Int): String {
        val parts = ArrayList<String>()
        val albums = Prefs.buckets(this, id).size
        val added = Prefs.cloudCount(this, id)
        if (albums > 0) parts += "$albums ${if (albums == 1) "album" else "albums"}"
        if (added > 0) parts += "$added added ${if (added == 1) "photo" else "photos"}"
        if (parts.isEmpty()) parts += "No photos yet"
        parts += "every ${UiKit.formatInterval(Prefs.intervalSec(this, id))}"
        return parts.joinToString(" · ")
    }

    private fun batteryTipDismissed(): Boolean {
        if (Prefs.tipDismissed(this)) return true
        val power = getSystemService(POWER_SERVICE) as PowerManager
        return power.isIgnoringBatteryOptimizations(packageName)
    }

    private fun showBatteryTip() {
        content.addView(UiKit.space(this, 18))
        val card = UiKit.card(this, 16)
        card.addView(UiKit.text(this, "Keep your widgets shuffling", 15f, UiKit.INK, true))
        card.addView(UiKit.space(this, 4))
        card.addView(UiKit.text(this, "Set this app's battery usage to Unrestricted so Android doesn't pause updates.", 13f, UiKit.MUTED))
        card.addView(UiKit.space(this, 12))
        val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        buttons.addView(UiKit.button(this, "Open settings", true) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }, LinearLayout.LayoutParams(0, -2, 1f))
        buttons.addView(UiKit.button(this, "Not now", false) {
            Prefs.dismissTip(this)
            refresh()
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = UiKit.dp(this@MainActivity, 10) })
        card.addView(buttons)
        content.addView(card)
    }

    private fun showFooter() {
        val version = try { packageManager.getPackageInfo(packageName, 0).versionName } catch (_: Exception) { "" }
        content.addView(UiKit.text(this, "Frame Widget $version", 11f, UiKit.MUTED).apply {
            gravity = Gravity.CENTER
            setPadding(0, UiKit.dp(this@MainActivity, 28), 0, 0)
        }, LinearLayout.LayoutParams(-1, -2))
    }
}
