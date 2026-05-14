package com.loupe.sdk.managers

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.loupe.sdk.Loupe

object ScreenTracker : Application.ActivityLifecycleCallbacks {

    private var registered = false

    fun enable(app: Application) {
        if (registered) return
        app.registerActivityLifecycleCallbacks(this)
        registered = true
    }

    fun disable(app: Application) {
        app.unregisterActivityLifecycleCallbacks(this)
        registered = false
    }

    fun screenName(activity: Activity): String? {
        val className = activity.javaClass.simpleName

        val skipPrefixes = listOf(
            "Launcher", "Splash", "Navigation",
            "Internal", "Compose"
        )
        for (prefix in skipPrefixes) {
            if (className.startsWith(prefix)) return null
        }

        var name = className
        for (suffix in listOf("Activity", "Fragment", "Screen")) {
            if (name.endsWith(suffix) && name.length > suffix.length) {
                name = name.removeSuffix(suffix)
                break
            }
        }

        return name.ifEmpty { null }
    }

    // ActivityLifecycleCallbacks

    override fun onActivityResumed(activity: Activity) {
        val name = screenName(activity) ?: return
        Loupe.setCurrentScreen(name)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
    override fun onActivityStarted(activity: Activity) {}
    override fun onActivityPaused(activity: Activity) {}
    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {}
}
