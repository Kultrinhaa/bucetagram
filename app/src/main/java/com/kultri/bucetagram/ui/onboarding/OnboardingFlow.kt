package com.kultri.bucetagram.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

private enum class OnboardingStep {
    Start,
    Phone,
    Code,
    TwoFactor,
}

@Composable
fun OnboardingFlow(onFinished: () -> Unit) {
    var stepName by rememberSaveable { mutableStateOf(OnboardingStep.Start.name) }
    val step = OnboardingStep.valueOf(stepName)

    var dialCode by rememberSaveable { mutableStateOf("+55") }
    var phone by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    BackHandler(enabled = step != OnboardingStep.Start) {
        stepName = when (step) {
            OnboardingStep.Start -> OnboardingStep.Start.name
            OnboardingStep.Phone -> OnboardingStep.Start.name
            OnboardingStep.Code -> OnboardingStep.Phone.name
            OnboardingStep.TwoFactor -> OnboardingStep.Code.name
        }
    }

    when (step) {
        OnboardingStep.Start -> StartScreen(
            onContinue = { stepName = OnboardingStep.Phone.name },
        )

        OnboardingStep.Phone -> PhoneLoginScreen(
            dialCode = dialCode,
            phone = phone,
            onDialCodeChange = { dialCode = it },
            onPhoneChange = { phone = it.filter(Char::isDigit).take(15) },
            onContinue = { stepName = OnboardingStep.Code.name },
            onBack = { stepName = OnboardingStep.Start.name },
        )

        OnboardingStep.Code -> CodeLoginScreen(
            dialCode = dialCode,
            phone = phone,
            code = code,
            onDialCodeChange = { dialCode = it },
            onPhoneChange = { phone = it.filter(Char::isDigit).take(15) },
            onCodeChange = { code = it.filter(Char::isDigit).take(5) },
            onContinue = { stepName = OnboardingStep.TwoFactor.name },
            onBack = { stepName = OnboardingStep.Phone.name },
        )

        OnboardingStep.TwoFactor -> TwoFactorScreen(
            password = password,
            onPasswordChange = { password = it },
            onContinue = onFinished,
            onBack = { stepName = OnboardingStep.Code.name },
        )
    }
}
