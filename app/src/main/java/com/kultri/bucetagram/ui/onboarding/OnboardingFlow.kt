package com.kultri.bucetagram.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kultri.bucetagram.R
import com.kultri.bucetagram.model.AuthState

@Composable
fun OnboardingFlow(
    authState: AuthState,
    authError: String?,
    onPhoneSubmit: (String, String) -> Unit,
    onCodeSubmit: (String) -> Unit,
    onPasswordSubmit: (String) -> Unit,
    onResendCode: () -> Unit,
    onRetry: () -> Unit,
) {
    var showStart by rememberSaveable { mutableStateOf(true) }
    var dialCode by rememberSaveable { mutableStateOf("+55") }
    var phone by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    BackHandler(
        enabled = !showStart && authState is AuthState.WaitPhone,
    ) {
        showStart = true
    }

    when (authState) {
        AuthState.Starting -> {
            if (showStart) {
                StartScreen(onContinue = { showStart = false })
            } else {
                LoginLoadingScreen()
            }
        }

        AuthState.WaitPhone -> {
            if (showStart) {
                StartScreen(onContinue = { showStart = false })
            } else {
                PhoneLoginScreen(
                    dialCode = dialCode,
                    phone = phone,
                    onDialCodeChange = { dialCode = it },
                    onPhoneChange = { phone = it.filter(Char::isDigit).take(15) },
                    error = authError,
                    onContinue = {
                        code = ""
                        password = ""
                        onPhoneSubmit(dialCode, phone)
                    },
                    onBack = { showStart = true },
                )
            }
        }

        is AuthState.WaitCode -> {
            CodeLoginScreen(
                dialCode = dialCode,
                phone = phone,
                code = code,
                onCodeChange = { code = it.filter(Char::isDigit).take(authState.codeLength) },
                codeLength = authState.codeLength,
                resendTimeout = authState.resendTimeout,
                sentPhone = authState.phoneNumber.ifBlank { dialCode + phone },
                error = authError,
                onContinue = { onCodeSubmit(code) },
                onResend = onResendCode,
                onBack = {},
            )
        }

        is AuthState.WaitPassword -> {
            TwoFactorScreen(
                password = password,
                onPasswordChange = { password = it },
                hint = authState.hint,
                error = authError,
                onContinue = { onPasswordSubmit(password) },
                onBack = {},
            )
        }

        AuthState.Ready -> LoginLoadingScreen()

        is AuthState.Unsupported -> {
            LoginMessageScreen(
                message = authError ?: stringResource(R.string.login_unsupported),
                onRetry = onRetry,
            )
        }

        AuthState.Closed -> {
            LoginMessageScreen(
                message = authError ?: stringResource(R.string.login_unsupported),
                onRetry = onRetry,
            )
        }
    }
}

@Composable
private fun LoginLoadingScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator()
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.state_connecting),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LoginMessageScreen(
    message: String,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        FilledTonalButton(onClick = onRetry) {
            Text(text = stringResource(R.string.action_retry))
        }
    }
}
