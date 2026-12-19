package com.connor.presenter.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.connor.presenter.App
import com.connor.presenter.data.ConnectionTest
import com.connor.presenter.telemetry.Telemetry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, pendingImportUri: String? = null) {
    val app = App.get()
    var apiBase by remember { mutableStateOf(app.settings.apiBaseState.value) }
    var presentBase by remember { mutableStateOf(app.settings.presentBaseState.value) }
    var token by remember { mutableStateOf(app.settings.controllerTokenState.value) }
    var logging by remember {
        mutableStateOf(Telemetry.isLoggingEnabled())
    }

    fun commit() {
        app.settings.setApiBase(apiBase.trim())
        app.settings.setPresentBase(presentBase.trim())
        app.settings.setControllerToken(token.trim())
        app.refreshDiscovery()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = {
                        commit()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            ImportSection(pendingUri = pendingImportUri)

            Spacer(Modifier.height(16.dp))
            Text("Servers", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = apiBase,
                onValueChange = { apiBase = it },
                label = { Text("API base (discovery)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = presentBase,
                onValueChange = { presentBase = it },
                label = { Text("Deck + WebSocket base") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = token,
                onValueChange = { token = it },
                label = { Text("Controller token (x-present-token)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "Point both bases at a server running the presentation hub " +
                    "(the deck host serves the browser display and relays " +
                    "the /ws control channel; the API host answers " +
                    "GET /present/active). The controller token authorises " +
                    "discovery and control of the active deck; each deck's " +
                    "viewer links are gated separately by their own keys, " +
                    "which the phone never needs.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            )
            Spacer(Modifier.height(24.dp))
            // Test connection: the values as typed (a just-typed token
            // that has not saved yet still counts), raw result shown.
            var testResult by remember { mutableStateOf<String?>(null) }
            var testing by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()
            TextButton(onClick = {
                if (testing) return@TextButton
                testing = true
                testResult = null
                scope.launch {
                    testResult = ConnectionTest.discovery(
                        apiBase.trimEnd('/'),
                        token.ifEmpty { app.settings.controllerToken },
                    )
                    testing = false
                }
            }) { Text(if (testing) "Testing..." else "Test connection") }
            testResult?.let {
                Text(
                    it.replace("\n", " | "),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = if (it.startsWith("OK")) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error,
                )
            }

            Text("Diagnostics", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Local diagnostics log")
                    Text(
                        "Off by default. When on, events and crash records are " +
                            "written to files in the app's private storage. " +
                            "Nothing ever leaves the device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    )
                }
                Switch(
                    checked = logging,
                    onCheckedChange = { on ->
                        logging = on
                        Telemetry.setLoggingEnabled(on)
                        app.getSharedPreferences(Telemetry.PREFS_NAME, android.content.Context.MODE_PRIVATE)
                            .edit { putBoolean(Telemetry.KEY_LOGGING_ENABLED, on) }
                    },
                )
            }
        }
    }
}
