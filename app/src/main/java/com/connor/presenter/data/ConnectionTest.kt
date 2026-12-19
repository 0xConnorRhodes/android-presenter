package com.connor.presenter.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Settings "Test connection" probes: read-only authenticated requests
 * against the values as saved or typed, and a plain-text result for
 * the UI — the raw HTTP status and body, or the raw exception.
 */
object ConnectionTest {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    /** GET the deck list on the discovery API with the controller
     *  token — the same read the home screen makes. */
    suspend fun discovery(apiBase: String, token: String): String {
        if (apiBase.isBlank() || token.isBlank()) {
            return "Failed: API base and controller token are both needed."
        }
        return execute("$apiBase/present/decks", token)
    }

    /** Reachability check on the deck + WebSocket base: any HTTP
     *  answer proves the host answers; the raw status is shown. */
    suspend fun deckBase(presentBase: String): String {
        if (presentBase.isBlank()) {
            return "Failed: deck + WebSocket base is blank."
        }
        return execute(presentBase, token = null)
    }

    private suspend fun execute(url: String, token: String?): String =
        withContext(Dispatchers.IO) {
            try {
                val builder = Request.Builder().url(url).get()
                if (!token.isNullOrBlank()) builder.header("x-present-token", token)
                httpClient.newCall(builder.build()).execute().use { resp ->
                    val body = resp.body?.string().orEmpty().take(300)
                    val verdict = if (resp.isSuccessful) "OK" else "Failed"
                    "$verdict: HTTP ${resp.code} ${resp.message}\n$body".trimEnd()
                }
            } catch (e: Exception) {
                "Failed: ${e.javaClass.name}: ${e.message}"
            }
        }
}
