package app.framewidget
import android.content.Intent
import android.net.Uri
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class GPhotos(private val act: MainActivity) {
    private val B = "https://photospicker.googleapis.com/v1"
    private val scope = "https://www.googleapis.com/auth/photospicker.mediaitems.readonly"

    fun start() {
        val req = AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(scope))).build()
        Identity.getAuthorizationClient(act).authorize(req).addOnSuccessListener { r ->
            if (r.hasResolution()) act.startIntentSenderForResult(r.pendingIntent!!.intentSender, 77, null, 0, 0, 0)
            else run(r.accessToken!!)
        }.addOnFailureListener { act.status("Google sign-in failed: ${it.message}") }
    }

    fun onAuthResult(data: Intent?) = try {
        run(Identity.getAuthorizationClient(act).getAuthorizationResultFromIntent(data).accessToken!!)
    } catch (e: Exception) { act.status("Sign-in cancelled/failed: ${e.message}") }

    private fun http(method: String, url: String, token: String, body: String? = null): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.requestMethod = method; c.setRequestProperty("Authorization", "Bearer $token")
        if (body != null) { c.doOutput = true; c.setRequestProperty("Content-Type", "application/json"); c.outputStream.use { it.write(body.toByteArray()) } }
        val ok = c.responseCode in 200..299
        val txt = (if (ok) c.inputStream else c.errorStream)?.bufferedReader()?.readText() ?: ""
        if (!ok) throw RuntimeException("HTTP ${c.responseCode}: $txt")
        return txt
    }

    private fun download(u: String, token: String, f: File) {
        val c = URL(u).openConnection() as HttpURLConnection
        c.setRequestProperty("Authorization", "Bearer $token")
        c.inputStream.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
    }

    private fun run(token: String) = Thread {
        try {
            act.status("Opening Google Photos picker…")
            val s = JSONObject(http("POST", "$B/sessions", token, """{"pickingConfig":{"maxItemCount":"300"}}"""))
            val id = s.getString("id"); val uri = s.getString("pickerUri")
            act.runOnUiThread { act.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("$uri/autoclose"))) }
            val t0 = System.currentTimeMillis(); var ready = false
            while (System.currentTimeMillis() - t0 < 600_000) {
                Thread.sleep(3000)
                if (JSONObject(http("GET", "$B/sessions/$id", token)).optBoolean("mediaItemsSet")) { ready = true; break }
            }
            if (!ready) { act.status("Timed out waiting for your selection."); return@Thread }
            val dir = File(act.filesDir, "gp"); dir.deleteRecursively(); dir.mkdirs()
            var n = 0; var page: String? = null
            do {
                val j = JSONObject(http("GET", "$B/mediaItems?sessionId=$id&pageSize=100" + (page?.let { "&pageToken=$it" } ?: ""), token))
                val arr = j.optJSONArray("mediaItems")
                if (arr != null) for (k in 0 until arr.length()) {
                    val m = arr.getJSONObject(k)
                    if (m.optString("type") != "PHOTO") continue
                    download(m.getJSONObject("mediaFile").getString("baseUrl") + "=w1200-h1200", token, File(dir, "${m.getString("id").hashCode()}.jpg"))
                    n++; act.status("Downloaded $n photos…")
                }
                page = j.optString("nextPageToken").ifEmpty { null }
            } while (page != null)
            try { http("DELETE", "$B/sessions/$id", token) } catch (_: Exception) {}
            Engine.reset(); Engine.render(act, true)
            act.status("Done: $n Google Photos pictures saved for the widget.")
        } catch (e: Exception) { act.status("Error: ${e.message}") }
    }.start()
}
