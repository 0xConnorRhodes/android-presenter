package com.connor.presenter.net

import com.connor.presenter.data.ActiveDeck
import com.connor.presenter.data.DeckInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Reads the presentation discovery endpoints on the API base
 * (GET /present/active, GET /present/decks). Authenticated with the
 * low-privilege controller token (x-present-token); no deck keys are ever
 * returned by these endpoints. Used to identify which deck is live so the
 * app can offer to control it.
 */
class DiscoveryApi(
    private val apiBase: String,
    private val controllerToken: String,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    suspend fun active(): ActiveDeck? = withContext(Dispatchers.IO) {
        runCatching {
            if (apiBase.isEmpty()) return@withContext null
            val req = Request.Builder()
                .url("$apiBase/present/active")
                .header("x-present-token", controllerToken)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val o = JSONObject(resp.body?.string().orEmpty())
                ActiveDeck(
                    slug = o.optString("slug").takeIf { it.isNotEmpty() && it != "null" },
                    title = o.optString("title").takeIf { it.isNotEmpty() && it != "null" },
                    hasDisplay = o.optBoolean("hasDisplay", false),
                )
            }
        }.getOrNull()
    }

    suspend fun decks(): List<DeckInfo> = withContext(Dispatchers.IO) {
        runCatching {
            if (apiBase.isEmpty()) return@runCatching emptyList<DeckInfo>()
            val req = Request.Builder()
                .url("$apiBase/present/decks")
                .header("x-present-token", controllerToken)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val raw = resp.body?.string().orEmpty()
                // The endpoint returns a bare JSON array of deck objects.
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(
                            DeckInfo(
                                slug = o.optString("slug"),
                                title = o.optString("title"),
                                active = o.optBoolean("active", false),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}
