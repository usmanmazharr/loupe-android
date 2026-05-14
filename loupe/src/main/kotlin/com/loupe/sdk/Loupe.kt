package com.loupe.sdk

import android.app.Application
import android.content.Context
import android.content.Intent
import android.util.Log
import com.loupe.sdk.core.LoupeConfiguration
import com.loupe.sdk.managers.AnalyticsEventStore
import com.loupe.sdk.managers.LogManager
import com.loupe.sdk.managers.LogMessageStore
import com.loupe.sdk.managers.ScreenTracker
import com.loupe.sdk.models.LogMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object Loupe {

    private const val TAG = "Loupe"

    var configuration = LoupeConfiguration()
        private set

    var isRunning = false
        private set

    private var application: Application? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun start(app: Application, config: LoupeConfiguration = LoupeConfiguration()) {
        if (!config.isEnabled) return
        application = app
        configuration = config
        LogManager.configure(config)

        if (config.autoScreenTracking) {
            ScreenTracker.enable(app)
        }

        isRunning = true
        Log.d(TAG, "Started — capturing network traffic.")
    }

    fun stop() {
        application?.let { ScreenTracker.disable(it) }
        isRunning = false
    }

    // Log management

    fun clearLogs() {
        scope.launch { LogManager.clearAll() }
    }

    // Console

    fun log(
        message: String,
        level: LogMessage.Level = LogMessage.Level.INFO,
        subsystem: String = "",
        category: String = ""
    ) {
        scope.launch { LogMessageStore.log(message, level, subsystem, category) }
    }

    // Analytics events

    fun trackEvent(
        name: String,
        provider: String = "Custom",
        properties: Map<String, String> = emptyMap(),
        screen: String? = null
    ) {
        scope.launch { AnalyticsEventStore.track(name, provider, properties, screen) }
    }

    fun setCurrentScreen(name: String?) {
        AnalyticsEventStore.setCurrentScreen(name)
    }

    // UI

    fun show(context: Context) {
        val intent = Intent(context, com.loupe.sdk.ui.LoupeActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    // Security

    fun addCustomHeaderMasking(headerName: String) {
        configuration.sensitiveHeaders.add(headerName)
        LogManager.configure(configuration)
    }

    fun addSensitiveKey(key: String) {
        configuration.sensitiveBodyKeys.add(key)
        LogManager.configure(configuration)
    }
}
