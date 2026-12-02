package com.finanza

import android.app.Application
import com.finanza.core.notifications.FinanzaNotificationHelper
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class FinanzaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FinanzaNotificationHelper.ensureChannels(this)
    }
}
