package com.connor.presenter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.connor.presenter.App
import com.connor.presenter.data.ActiveDeck
import com.connor.presenter.telemetry.Telemetry
import kotlinx.coroutines.delay

/**
 * The single home screen: it polls GET /present/active and, whenever a deck is
 * live, connects the /ws hub with the controller token (no per-deck key) and
 * drives it inline - prev/next + speaker notes. No link to paste, no key to
 * enter: the phone controls whatever presentation is open in the browser.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(onOpenSettings: () -> Unit) {
    val app = App.get()
    val conn by app.presenter.conn.collectAsStateWithLifecycle()
    val state by app.presenter.state.collectAsStateWithLifecycle()

    var active by remember { mutableStateOf<ActiveDeck?>(null) }
    var checking by remember { mutableStateOf(true) }

    // Poll which deck has a live display.
    LaunchedEffect(app.settings.apiBase, app.settings.controllerToken) {
        while (true) {
            active = runCatching { app.discovery.active() }.getOrNull()
            checking = false
            delay(4000)
        }
    }

    // Connect/disconnect the control socket as the live deck changes.
    val liveSlug = active?.takeIf { it.hasDisplay }?.slug
    LaunchedEffect(liveSlug) {
        val p = app.presenter
        p.disconnect()
        if (liveSlug != null) {
            Telemetry.event(
                "active",
                mapOf(
                    "slug" to liveSlug,
                    "title" to (active?.title ?: ""),
                    "apiBase" to app.settings.apiBase,
                    "presentBase" to app.settings.presentBase,
                ),
            )
            p.connect(app.settings.presentBase, liveSlug, app.settings.controllerToken)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        active?.takeIf { it.hasDisplay }?.title ?: "Presenter",
                        maxLines = 1,
                    )
                },
                actions = {
                    Text(connLabel(conn), style = MaterialTheme.typography.labelSmall)
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
            )
        }
    ) { padding ->
        val live = active?.takeIf { it.hasDisplay && !it.slug.isNullOrEmpty() }
        if (live != null) {
            Controls(
                state = state,
                conn = conn,
                onCmd = { cmd -> app.presenter.sendCommand(cmd) },
                modifier = Modifier.padding(padding),
            )
        } else {
            EmptyState(
                checking = checking,
                configured = app.settings.configured,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun EmptyState(
    checking: Boolean,
    configured: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.CastConnected, contentDescription = null)
            Text(
                when {
                    !configured -> "Server not configured."
                    checking -> "Looking for an active presentation…"
                    else -> "No presentation is open."
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(
                if (configured) "Open a deck on your presentation server and " +
                    "it'll appear here."
                else "Enter the server bases and the controller token in " +
                    "Settings; open a deck on the server and it'll appear here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            )
        }
    }
}

private fun connLabel(conn: com.connor.presenter.data.ConnState): String = when (conn) {
    com.connor.presenter.data.ConnState.CONNECTED -> "● connected"
    com.connor.presenter.data.ConnState.CONNECTING -> "… connecting"
    com.connor.presenter.data.ConnState.FAILED -> "✕ reconnecting"
    com.connor.presenter.data.ConnState.DISCONNECTED -> "○ offline"
}
