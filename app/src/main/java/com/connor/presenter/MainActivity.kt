package com.connor.presenter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.connor.presenter.ui.HomeScreen
import com.connor.presenter.ui.Screen
import com.connor.presenter.ui.SettingsScreen
import com.connor.presenter.ui.theme.PresenterTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // A settings bundle opened from the synced settings folder (a
        // VIEW intent for a JSON file): park it for the root, which
        // lands on Settings for the one approval tap.
        val app = applicationContext as App
        if (intent?.action == android.content.Intent.ACTION_VIEW &&
            intent.type == "application/json"
        ) {
            intent.data?.let { app.pendingImportUri.value = it }
        }
        setContent {
            PresenterTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppRoot()
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun AppRoot() {
    val app = App.get()
    val backStack = remember { mutableStateListOf<Screen>(Screen.Home) }
    val current = backStack.last()

    // A settings bundle opened from outside lands on Settings for the
    // one approval tap; the import section takes the file and clears
    // the hand-off.
    val pendingImport = app.pendingImportUri.value?.toString()
    LaunchedEffect(pendingImport) {
        if (pendingImport != null) {
            backStack.add(Screen.Settings)
            app.pendingImportUri.value = null
        }
    }

    BackHandler(enabled = backStack.size > 1) {
        backStack.removeAt(backStack.lastIndex)
    }

    when (current) {
        is Screen.Home -> HomeScreen(
            onOpenSettings = { backStack.add(Screen.Settings) },
        )
        is Screen.Settings -> SettingsScreen(
            pendingImportUri = pendingImport,
            onBack = {
                app.refreshDiscovery()
                backStack.removeAt(backStack.lastIndex)
            },
        )
    }
}
