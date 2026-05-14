package com.loupe.sample

import android.app.Application
import com.loupe.sdk.Loupe
import com.loupe.sdk.core.LoupeConfiguration

class SampleApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Loupe.start(this, LoupeConfiguration.debug)
    }
}
