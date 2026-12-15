package app.framewidget

import android.content.Intent
import android.net.Uri
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

class GPhotos(private val activity: MainActivity) {
    private val endpoint = "https://photospicker.googleapis.com/v1"
    private val scope = "https://www.googleapis.com/auth/photospicker.mediaitems.readonly"
    private val importRunning = AtomicBoolean(false)

    fun start() {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(scope)))
            .build()

        Identity.getAuthorizationClient(activity).authorize(request)
            .addOnSuccessListener { result ->
                if (result.hasResolution()) {
                    val pendingIntent = result.pendingIntent
                    if (pendingIntent == null) {
                        activity.status("Google authorization could not be completed. Please try again.")
                        return@addOnSuccessListener
                    }
                    try {
                        activity.startIntentSenderForResult(
                            pendingIntent.intentSender,
                            MainActivity.GOOGLE_AUTH_REQUEST,
                            null,
                            0,
                            0,
                            0
                        )
                    } catch (error: Exception) {
                        activity.status("Could not open Google authorization: ${error.message}")
                    }
                } else {
                    val token = result.accessToken
                    if (token.isNullOrBlank()) {
                        activity.status("Google did not return an access token. Please try again.")
                    } else {
                        runImport(token)
                    }
                }
            }
            .addOnFailureListener { error ->
                activity.status("Google Photos authorization failed: ${error.message ?: "Unknown error"}")
            }
    }

    fun onAuthResult(data: Intent?) {
        try {
            val token = Identity.getAuthorizationClient(activity)
                .getAuthorizationResultFromIntent(data)
                .accessToken
            if (token.isNullOrBlank()) {
                activity.status("Google authorization was cancelled or returned no access token.")
            } else {
                runImport(token)
            }
        } catch (error: Exception) {
            activity.status("Google authorization failed: ${error.message ?: "Unknown error"}")
        }
    }

    private fun runImport(token: String) {
        if (!importRunning.compareAndSet(false, true)) {
            activity.status("A Google Photos import is already running.")
            return
        }

        Thread({
            var sessionId: String? = null
            var committed = false
            val stagingDirectory = File(activity.filesDir, "gp-import-${UUID.randomUUID()}")

            try {
                activity.status("Creating a Google Photos selection session…")
                val session = JSONObject(
                    request(
                        "POST",
                        "$endpoint/sessions",
                        token,
                        """{"pickingConfig":{"maxItemCount":"300"}}"""
                    )
                )
                sessionId = session.getString("id")
                val pickerUri = session.getString("pickerUri")
                val polling = session.optJSONObject("pollingConfig")

                activity.runOnUiThread {
                    activity.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("$pickerUri/autoclose"))
                    )
                }

                val pollIntervalMs = parseDurationMillis(
                    polling?.optString("pollInterval"),
                    3_000L
                ).coerceIn(1_000L, 30_000L)
                val timeoutMs = parseDurationMillis(
                    polling?.optString("timeoutIn"),
                    600_000L
                ).coerceIn(0L, 600_000L)

                val startedAt = System.currentTimeMillis()
                var selectionReady = false
                do {
                    val sessionStatus = JSONObject(
                        request("GET", "$endpoint/sessions/$sessionId", token)
                    )
                    if (sessionStatus.optBoolean("mediaItemsSet", false)) {
                        selectionReady = true
                        break
                    }
                    if (timeoutMs == 0L ||
                        System.currentTimeMillis() - startedAt >= timeoutMs
                    ) {
                        break
                    }
                    Thread.sleep(pollIntervalMs)
                } while (true)

                if (!selectionReady) {
                    throw IOException("Timed out waiting for your Google Photos selection.")
                }

                if (!stagingDirectory.mkdirs()) {
                    throw IOException("Could not create the temporary photo folder.")
                }

                var downloaded = 0
                var pageToken: String? = null
                do {
                    val pageUrl = buildString {
                        append("$endpoint/mediaItems?sessionId=")
                        append(URLEncoder.encode(sessionId, StandardCharsets.UTF_8.name()))
                        append("&pageSize=100")
                        pageToken?.let {
                            append("&pageToken=")
                            append(URLEncoder.encode(it, StandardCharsets.UTF_8.name()))
                        }
                    }
                    val page = JSONObject(request("GET", pageUrl, token))
                    val items = page.optJSONArray("mediaItems")

                    if (items != null) {
                        for (index in 0 until items.length()) {
                            val item = items.getJSONObject(index)
                            if (item.optString("type") != "PHOTO") continue

                            val mediaFile = item.optJSONObject("mediaFile") ?: continue
                            val baseUrl = mediaFile.optString("baseUrl")
                            val itemId = item.optString("id")
                            if (baseUrl.isBlank() || itemId.isBlank()) continue

                            val filename = UUID.nameUUIDFromBytes(
                                itemId.toByteArray(StandardCharsets.UTF_8)
                            ).toString() + ".jpg"

                            download(
                                "$baseUrl=w1200-h1200",
                                token,
                                File(stagingDirectory, filename)
                            )
                            downloaded++
                            activity.status("Downloaded $downloaded Google Photos images…")
                        }
                    }

                    pageToken = page.optString("nextPageToken").takeIf { it.isNotBlank() }
                } while (pageToken != null)

                if (downloaded == 0) {
                    throw IOException("No photos were selected. Videos are not imported into the widget.")
                }

                // Keep the current photo set until every new selected image is downloaded.
                val destination = File(activity.filesDir, "gp")
                val backup = File(activity.filesDir, "gp-previous")
                backup.deleteRecursively()

                val hadPreviousSet = destination.exists()
                if (hadPreviousSet && !destination.renameTo(backup)) {
                    throw IOException("Could not stage the previous Google Photos set.")
                }

                if (!stagingDirectory.renameTo(destination)) {
                    if (hadPreviousSet) backup.renameTo(destination)
                    throw IOException("Could not activate the newly imported photos.")
                }

                backup.deleteRecursively()
                committed = true
                Engine.reset()
                Engine.render(activity, true)
                activity.status("Imported $downloaded Google Photos images for Frames Widget.")
            } catch (error: Exception) {
                activity.status("Google Photos import failed: ${error.message ?: "Unknown error"}")
            } finally {
                sessionId?.let { id ->
                    try {
                        request("DELETE", "$endpoint/sessions/$id", token)
                    } catch (_: Exception) {
                        // Picker sessions expire; cleanup is best-effort on error.
                    }
                }
                if (!committed) stagingDirectory.deleteRecursively()
                importRunning.set(false)
            }
        }, "frames-widget-google-photos-import").start()
    }

    private fun request(
        method: String,
        url: String,
        token: String,
        body: String? = null
    ): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("Accept", "application/json")

            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.outputStream.use { output ->
                    output.write(body.toByteArray(StandardCharsets.UTF_8))
                }
            }

            val statusCode = connection.responseCode
            val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
            val responseBody = stream?.bufferedReader(StandardCharsets.UTF_8)
                ?.use { it.readText() }.orEmpty()

            if (statusCode !in 200..299) {
                throw IOException("Google Photos returned HTTP $statusCode: $responseBody")
            }
            return responseBody
        } finally {
            connection.disconnect()
        }
    }

    private fun download(url: String, token: String, destination: File) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 60_000
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("Accept", "image/*")

            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                val message = connection.errorStream
                    ?.bufferedReader(StandardCharsets.UTF_8)
                    ?.use { it.readText() }
                    .orEmpty()
                throw IOException("Photo download returned HTTP $statusCode: $message")
            }

            connection.inputStream.use { input ->
                destination.outputStream().use { output -> input.copyTo(output) }
            }
            if (destination.length() == 0L) {
                destination.delete()
                throw IOException("Google Photos returned an empty image.")
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun parseDurationMillis(value: String?, defaultValue: Long): Long {
        if (value.isNullOrBlank()) return defaultValue
        val match = Regex("""^([0-9]+(?:\.[0-9]+)?)(ns|us|ms|s|m|h)$""")
            .matchEntire(value.trim()) ?: return defaultValue
        val amount = match.groupValues[1].toDoubleOrNull() ?: return defaultValue
        val multiplier = when (match.groupValues[2]) {
            "ns" -> 0.000001
            "us" -> 0.001
            "ms" -> 1.0
            "s" -> 1_000.0
            "m" -> 60_000.0
            "h" -> 3_600_000.0
            else -> return defaultValue
        }
        return (amount * multiplier).toLong().coerceAtLeast(0L)
    }
}
