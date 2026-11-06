package com.connor.presenter.net

import com.connor.presenter.data.ConnState
import com.connor.presenter.data.DeckState
import com.connor.presenter.telemetry.Telemetry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Drives the active presentation over the realtime WebSocket hub on
 * present.example.com (/ws).
 *
 * The phone is a *controller*: it authenticates with the controller token
 * (no per-deck key), receives `{type:"state", h,v,f,total,notes,...}` for
 * every slide change so it can show the speaker notes, and sends
 * `{type:"command", cmd:"next"|...}` to advance the deck rendered in the
 * browser (the display). The server relays between the two roles per slug
 * (see the server hub module `_Hub`).
 *
 * Reconnects automatically with a small backoff. Emits telemetry events
 * (ws_connect/open/state/fail/close, command) for remote debugging.
 */
class PresenterClient {
    private val client = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS) // long-lived
        .build()

    private val _conn = MutableStateFlow(ConnState.DISCONNECTED)
    val conn: StateFlow<ConnState> = _conn.asStateFlow()

    private val _state = MutableStateFlow<DeckState?>(null)
    val state: StateFlow<DeckState?> = _state.asStateFlow()

    private var socket: WebSocket? = null
    private var wsUrl: String? = null
    private val shouldRun = AtomicBoolean(false)

    /** Slug currently connected (or connecting) to, if any. */
    private var currentSlug: String? = null

    val connectedSlug: String? get() = currentSlug

    fun connect(presentWsBase: String, slug: String, token: String) {
        // Normalize https:// -> wss:// (and ws:// for local dev).
        val base = presentWsBase.trimEnd('/')
        val wsBase = when {
            base.startsWith("https://") -> "wss://" + base.removePrefix("https://")
            base.startsWith("http://") -> "ws://" + base.removePrefix("http://")
            base.startsWith("wss://") || base.startsWith("ws://") -> base
            else -> "wss://$base"
        }
        // The app authenticates with the controller token (not a per-deck
        // key) so it can drive whatever deck is active with no link pasting.
        wsUrl = "$wsBase/ws?slug=${enc(slug)}&token=${enc(token)}&role=controller"
        currentSlug = slug
        shouldRun.set(true)
        _state.value = null
        Telemetry.event("ws_connect", mapOf("slug" to slug))
        open()
    }

    private fun open() {
        val url = wsUrl ?: return
        cancelQuiet()
        _conn.value = ConnState.CONNECTING
        val req = Request.Builder().url(url).build()
        socket = client.newWebSocket(req, Listener())
    }

    fun disconnect() {
        shouldRun.set(false)
        cancelQuiet()
        _conn.value = ConnState.DISCONNECTED
        _state.value = null
        currentSlug = null
        Telemetry.event("ws_disconnect")
    }

    private fun cancelQuiet() {
        runCatching { socket?.cancel() }
        socket = null
    }

    fun sendCommand(cmd: String, h: Int = 0, v: Int = 0, f: Int = 0) {
        val o = JSONObject()
            .put("type", "command")
            .put("cmd", cmd)
        if (cmd == "goto") {
            o.put("h", h).put("v", v).put("f", f)
        }
        val sent = socket?.send(o.toString()) == true
        Telemetry.event(
            "command",
            mapOf("cmd" to cmd, "sent" to sent, "slug" to (currentSlug ?: "")),
        )
    }

    private fun enc(s: String): String =
        java.net.URLEncoder.encode(s, "UTF-8")

    private inner class Listener : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            _conn.value = ConnState.CONNECTED
            Telemetry.event("ws_open", mapOf("slug" to (currentSlug ?: "")))
            // Ask for the current state immediately (server also seeds it).
            webSocket.send(JSONObject().put("type", "request-state").toString())
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            val o = runCatching { JSONObject(text) }.getOrNull() ?: return
            if (o.optString("type") == "state") {
                _state.value = DeckState(
                    h = o.optInt("h", 0),
                    v = o.optInt("v", 0),
                    f = o.optInt("f", 0),
                    total = o.optInt("total", 0),
                    notes = stripHtml(o.optString("notes", "")),
                    paused = o.optBoolean("paused", false),
                    overview = o.optBoolean("overview", false),
                )
                Telemetry.event(
                    "ws_state",
                    mapOf(
                        "slug" to (currentSlug ?: ""),
                        "h" to o.optInt("h", 0),
                        "v" to o.optInt("v", 0),
                        "total" to o.optInt("total", 0),
                        "notesLen" to o.optString("notes", "").length,
                    ),
                )
            }
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            _conn.value = ConnState.FAILED
            Telemetry.event(
                "ws_fail",
                mapOf(
                    "slug" to (currentSlug ?: ""),
                    "error" to (t.message ?: t.javaClass.simpleName),
                ),
            )
            if (shouldRun.get()) {
                // Backoff reconnect.
                Thread {
                    try {
                        Thread.sleep(RECONNECT_MS)
                    } catch (_: InterruptedException) {
                        return@Thread
                    }
                    if (shouldRun.get()) open()
                }.apply { isDaemon = true; name = "presenter-reconnect" }.start()
            }
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            _conn.value = ConnState.DISCONNECTED
            Telemetry.event("ws_close", mapOf("slug" to (currentSlug ?: ""), "code" to code))
            if (shouldRun.get()) open()
        }
    }

    companion object {
        private const val RECONNECT_MS = 2500L

        /** Reduce notes HTML (Reveal.getSlideNotes returns markup) to plain
         *  text for display. */
        fun stripHtml(html: String): String {
            if (html.isEmpty()) return ""
            // Block tags -> newlines, then drop the rest of the tags.
            val withBreaks = BR_TAG.replace(html, "\n")
                .let { BLOCK_CLOSE.replace(it, "\n") }
            return ANY_TAG.replace(withBreaks, "")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .let { MANY_NL.replace(it, "\n\n") }
                .trim()
        }

        private val BR_TAG = Regex("(?i)<br\\s*/?>")
        private val BLOCK_CLOSE = Regex("(?i)</(p|div|li)>")
        private val ANY_TAG = Regex("<[^>]+>")
        private val MANY_NL = Regex("\n{3,}")
    }
}
