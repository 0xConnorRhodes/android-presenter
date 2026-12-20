package com.connor.presenter

import android.app.Application
import android.util.Log
import com.connor.presenter.data.SettingsStore
import com.connor.presenter.net.DiscoveryApi
import com.connor.presenter.net.PresenterClient
import com.connor.presenter.telemetry.Telemetry

class App : Application() {

    /** A settings bundle opened from outside (the synced settings
     *  folder): MainActivity captures the VIEW intent here, the root
     *  lands on Settings, and the import section takes the file with
     *  one approval tap, then this clears. */
    val pendingImportUri = androidx.compose.runtime.mutableStateOf<android.net.Uri?>(null)
    lateinit var settings: SettingsStore
        private set
    lateinit var discovery: DiscoveryApi
        private set
    val presenter: PresenterClient = PresenterClient()

    override fun onCreate() {
        super.onCreate()
        instance = this
        // Local diagnostics (off by default) + crash capture first, so even
        // an early crash leaves a local record when diagnostics are on.
        Telemetry.init(this)
        Telemetry.event("app_open")
        installCrashHandler()

        settings = SettingsStore(this)
        discovery = DiscoveryApi(settings.apiBase, settings.controllerToken)
            AdbInitLatch.countDown()
    }

    /** Rebuild the discovery client after the user edits base/token in settings. */
    fun refreshDiscovery() {
        discovery = DiscoveryApi(settings.apiBase, settings.controllerToken)
    }

    /** Capture every uncaught exception to the local crash record (when
     *  diagnostics are on), then defer to the platform's default handler
     *  (terminates the process). */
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

/** ADB import init gate (see data/AdbImport.kt): the provider binds
 *  during app start, so its calls can outrun onCreate. */
object AdbInitLatch {
    private val done = java.util.concurrent.CountDownLatch(1)

    fun countDown() = done.countDown()

    /** Blocks until onCreate finished (true), or times out (false)
     *  — the caller refuses the import either way. */
    fun await(timeoutSeconds: Long = 15): Boolean =
        done.await(timeoutSeconds, java.util.concurrent.TimeUnit.SECONDS)
}
