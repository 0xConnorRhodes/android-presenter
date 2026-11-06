package com.connor.presenter.data

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.edit
import com.connor.presenter.BuildConfig

/**
 * App settings. The controller token + base URLs default to values baked into
 * BuildConfig (matching the server's config.toml) and are overridable in the
 * in-app Settings screen.
 *
 * The app no longer holds any per-deck key: it authenticates to the /ws hub
 * with the controller token and drives whichever deck /present/active reports
 * as live. (Deck keys still gate viewer access via shared links; the phone
 * doesn't need them.)
 */
class SettingsStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("settings", Context.MODE_PRIVATE)

    val apiBaseState =
        mutableStateOf(prefs.getString(KEY_API_BASE, null) ?: BuildConfig.API_BASE)
    val presentBaseState =
        mutableStateOf(prefs.getString(KEY_PRESENT_BASE, null) ?: BuildConfig.PRESENT_BASE)
    val controllerTokenState =
        mutableStateOf(
            prefs.getString(KEY_CONTROLLER_TOKEN, null)
                ?: BuildConfig.PRESENT_CONTROLLER_TOKEN
        )

    val apiBase: String get() = apiBaseState.value.trimEnd('/')
    val presentBase: String get() = presentBaseState.value.trimEnd('/')
    val controllerToken: String get() = controllerTokenState.value

    fun setApiBase(v: String) {
        prefs.edit { putString(KEY_API_BASE, v) }
        apiBaseState.value = v
    }

    fun setPresentBase(v: String) {
        prefs.edit { putString(KEY_PRESENT_BASE, v) }
        presentBaseState.value = v
    }

    fun setControllerToken(v: String) {
        prefs.edit { putString(KEY_CONTROLLER_TOKEN, v) }
        controllerTokenState.value = v
    }

    companion object {
        private const val KEY_API_BASE = "api_base"
        private const val KEY_PRESENT_BASE = "present_base"
        private const val KEY_CONTROLLER_TOKEN = "controller_token"
    }
}
