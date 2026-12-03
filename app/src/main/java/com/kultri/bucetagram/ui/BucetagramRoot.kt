package com.kultri.bucetagram.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.kultri.bucetagram.data.SessionStore
import com.kultri.bucetagram.ui.onboarding.OnboardingFlow

@Composable
fun BucetagramRoot() {
    val context = LocalContext.current
    val sessionStore = remember(context) { SessionStore(context) }
    var signedIn by remember { mutableStateOf(sessionStore.isOnboardingComplete) }

    if (signedIn) {
        BucetagramApp(
            onLogout = {
                sessionStore.clear()
                signedIn = false
            },
        )
    } else {
        OnboardingFlow(
            onFinished = {
                sessionStore.isOnboardingComplete = true
                signedIn = true
            },
        )
    }
}
