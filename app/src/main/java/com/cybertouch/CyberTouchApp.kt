package com.cybertouch

import android.app.Application
import com.cybertouch.core.NotificationHelper
import com.cybertouch.data.SettingsRepository

class CyberTouchApp : Application() {

    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }

    override fun onCreate() {
        super.onCreate()
        instance = this
        NotificationHelper.createChannels(this)
    }

    companion object {
        lateinit var instance: CyberTouchApp
            private set
    }
}
