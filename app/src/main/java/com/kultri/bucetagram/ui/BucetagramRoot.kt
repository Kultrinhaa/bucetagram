package com.kultri.bucetagram.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.kultri.bucetagram.ui.onboarding.OnboardingFlow

@Composable
fun BucetagramRoot() {
    var signedIn by rememberSaveable { mutableStateOf(false) }

    if (signedIn) {
        BucetagramApp()
    } else {
        OnboardingFlow(
            onFinished = { signedIn = true },
        )
    }
}
