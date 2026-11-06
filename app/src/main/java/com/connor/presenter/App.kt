package com.connor.presenter

import android.app.Application
import android.util.Log
import com.connor.presenter.data.SettingsStore
import com.connor.presenter.net.DiscoveryApi
import com.connor.presenter.net.PresenterClient
import com.connor.presenter.telemetry.Telemetry

class App : Application() {
    lateinit var settings: SettingsStore
        private set
    lateinit var discovery: DiscoveryApi
        private set
    val presenter: PresenterClient = PresenterClient()

    override fun onCreate() {
        super.onCreate()
        instance = this
        // Telemetry + crash capture first, so even an early crash is logged.
        Telemetry.init(this)
        Telemetry.flushPendingCrash()
        Telemetry.event("app_open")
        installCrashHandler()

        settings = SettingsStore(this)
        discovery = DiscoveryApi(settings.apiBase, settings.controllerToken)
    }

    /** Rebuild the discovery client after the user edits base/token in settings. */
    fun refreshDiscovery() {
        discovery = DiscoveryApi(settings.apiBase, settings.controllerToken)
    }

    /** Capture every uncaught exception, ship the stack trace to the telemetry
     *  DB, then defer to the platform's default handler (terminates process).
     *  The report is persisted locally first so it survives even if the network
     *  call fails mid-crash. */
    private fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { Telemetry.reportCrash(thread, throwable) }
            previous?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        private const val TAG = "App"
        private lateinit var instance: App
        fun get(): App = instance
    }
}
