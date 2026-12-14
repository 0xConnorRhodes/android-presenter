package com.connor.presenter.data

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.edit

/**
 * App settings: the server base URLs and the controller token, entered
 * once in the Settings screen and persisted in app-private storage so
 * they survive app updates. Nothing is baked into the build; the fields
 * start empty and the home screen explains what to enter until they are
 * set.
 *
 * The app holds no per-deck key: it authenticates to the /ws hub with
 * the controller token and drives whichever deck /present/active reports
 * as live. (Deck keys still gate viewer access via shared links; the
 * phone doesn't need them.)
 */
class SettingsStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("settings", Context.MODE_PRIVATE)

    val apiBaseState = mutableStateOf(prefs.getString(KEY_API_BASE, null) ?: "")
    val presentBaseState =
        mutableStateOf(prefs.getString(KEY_PRESENT_BASE, null) ?: "")
    val controllerTokenState =
        mutableStateOf(prefs.getString(KEY_CONTROLLER_TOKEN, null) ?: "")

    val apiBase: String get() = apiBaseState.value.trimEnd('/')
    val presentBase: String get() = presentBaseState.value.trimEnd('/')
    val controllerToken: String get() = controllerTokenState.value

    /** True when every field needed to find and drive a deck is set. */
    val configured: Boolean
        get() = apiBase.isNotEmpty() && presentBase.isNotEmpty() &&
            controllerToken.isNotEmpty()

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
