package com.ferrea.app

import android.app.Application
import android.content.res.Configuration
import dagger.hilt.android.HiltAndroidApp
import com.ferrea.core.locale.AppLocale

@HiltAndroidApp
class FerreaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLocale.init(this)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        AppLocale.init(this)
    }
}