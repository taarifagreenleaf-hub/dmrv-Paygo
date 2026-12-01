package com.greenleaf.paygo.net

import com.greenleaf.paygo.data.prefs.PaygoSettings
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Sends detected payments to the Paygo backend (the token service) over HTTPS.
 *
 * This is the primary, reliable "forward to Paygo" channel — far more robust
 * than forwarding by SMS/WhatsApp to a second handset. Every payment the app
 * recognises is POSTed as JSON (see [PaygoPayload]). The endpoint URL and an
 * optional bearer token are configured in Settings; the body is posted as
 * application/json and, when a token is set, sent as `Authorization: Bearer`.
 */
class PaygoBackendClient(
    private val client: OkHttpClient = defaultClient()
) {

    /** Result of a backend call, carrying enough detail for the event log / UI. */
    data class Response(val success: Boolean, val code: Int, val body: String)

    /**
     * POST [jsonBody] to the configured backend. Returns a [Response] on any
     * completed HTTP exchange (success flag reflects a 2xx code), or a failed
     * [Result] when the request could not be made at all (no URL, network error).
     */
    fun post(settings: PaygoSettings, jsonBody: String): Result<Response> = runCatching {
        val url = settings.backendUrl.trim()
        require(url.startsWith("http://") || url.startsWith("https://")) {
            "Backend URL not configured"
        }
        val builder = Request.Builder()
            .url(url)
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "application/json")
            .post(jsonBody.toRequestBody(JSON))
        val key = settings.backendApiKey.trim()
        if (key.isNotEmpty()) builder.addHeader("Authorization", "Bearer $key")

        client.newCall(builder.build()).execute().use { response ->
            val bodyText = response.body?.string().orEmpty()
            Response(response.isSuccessful, response.code, bodyText.take(2000))
        }
    }

    private companion object {
        val JSON = "application/json; charset=utf-8".toMediaType()
        fun defaultClient() = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }
}
