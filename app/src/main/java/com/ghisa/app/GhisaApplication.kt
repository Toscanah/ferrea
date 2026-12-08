package com.ghisa.app

import android.app.Application
import android.content.res.Configuration
import dagger.hilt.android.HiltAndroidApp
import com.ghisa.core.locale.AppLocale

@HiltAndroidApp
class GhisaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLocale.init(this)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        AppLocale.init(this)
    }
}