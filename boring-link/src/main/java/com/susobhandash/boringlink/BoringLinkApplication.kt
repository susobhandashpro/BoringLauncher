package com.susobhandash.boringlink

import android.app.Application
import com.susobhandash.boringlink.data.BoringLinkManager

class BoringLinkApplication : Application() {

    lateinit var manager: BoringLinkManager
        private set

    override fun onCreate() {
        super.onCreate()
        manager = BoringLinkManager(applicationContext)
    }
}
