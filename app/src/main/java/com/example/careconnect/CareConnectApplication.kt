package com.example.careconnect

import android.app.Application

class CareConnectApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CarePreferences.initialize(this)
    }
}
