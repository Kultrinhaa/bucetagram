package com.kultri.bucetagram

import android.app.Application
import androidx.compose.foundation.ComposeFoundationFlags
import androidx.compose.foundation.ExperimentalFoundationApi

class BucetagramApplication : Application() {
    @OptIn(ExperimentalFoundationApi::class)
    override fun onCreate() {
        // The composer draws its own selection toolbar so the formatting actions can live
        // behind the overflow button. Compose 1.11's new context menu bypasses LocalTextToolbar,
        // so opt back into the legacy toolbar path.
        ComposeFoundationFlags.isNewContextMenuEnabled = false
        super.onCreate()
        CrashLogger.install(this)
    }
}
