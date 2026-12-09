package com.kultri.bucetagram

import android.app.Application

class BucetagramApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLogger.install(this)
    }
}
