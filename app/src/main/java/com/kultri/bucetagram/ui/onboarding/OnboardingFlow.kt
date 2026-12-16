package com.kultri.bucetagram.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.kultri.bucetagram.R
import com.kultri.bucetagram.model.AuthState
import com.kultri.bucetagram.ui.components.DelayedLoadingIndicator

@Composable
fun OnboardingFlow(
    authState: AuthState,
    authError: String?,
    onPhoneSubmit: (String, String) -> Unit,
    onCodeSubmit: (String) -> Unit,
    onPasswordSubmit: (String) -> Unit,
    onResendCode: () -> Unit,
    onRetry: () -> Unit,
    onQrLogin: () -> Unit = {},
    onCancelQr: () -> Unit = {},
    onClearError: () -> Unit = {},
) {
    var showStart by rememberSaveable { mutableStateOf(true) }
    var dialCode by rememberSaveable { mutableStateOf("+55") }
    var phone by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var editingPhone by rememberSaveable { mutableStateOf(false) }
    val motionScheme = MaterialTheme.motionScheme

    LaunchedEffect(authState) {
        if (authState !is AuthState.WaitCode) {
            editingPhone = false
        }
    }

    BackHandler(
        enabled = authState is AuthState.WaitCode ||
            (!showStart && authState is AuthState.WaitPhone),
    ) {
        when {
            authState is AuthState.WaitCode && editingPhone -> editingPhone = false
            authState is AuthState.WaitCode -> {
                onClearError()
                editingPhone = true
            }
            else -> showStart = true
        }
    }

    AnimatedContent(
        targetState = authState to showStart,
        transitionSpec = {
            val forward = !targetState.second
            val slideSpec = motionScheme.defaultSpatialSpec<IntOffset>()
            val fadeSpec = motionScheme.fastEffectsSpec<Float>()
            if (forward) {
                (slideInHorizontally(animationSpec = slideSpec) { it / 3 } +
                    fadeIn(animationSpec = fadeSpec)) togetherWith
                    (slideOutHorizontally(animationSpec = slideSpec) { -it / 3 } +
                        fadeOut(animationSpec = fadeSpec))
            } else {
                (slideInHorizontally(animationSpec = slideSpec) { -it / 3 } +
                    fadeIn(animationSpec = fadeSpec)) togetherWith
                    (slideOutHorizontally(animationSpec = slideSpec) { it / 3 } +
                        fadeOut(animationSpec = fadeSpec))
            }
        },
        label = "onboardingTransition",
    ) { (state, start) ->
        when (state) {
            AuthState.Starting -> {
                if (start) {
                    StartScreen(onContinue = { showStart = false })
                } else {
                    LoginLoadingScreen()
                }
            }

            AuthState.WaitPhone -> {
                if (start) {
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
                        onQrLogin = onQrLogin,
                        onBack = { showStart = true },
                    )
                }
            }

            is AuthState.WaitOtherDeviceConfirmation -> {
                QrLoginScreen(
                    link = state.link,
                    error = authError,
                    onBack = onCancelQr,
                )
            }

            is AuthState.WaitCode -> {
                if (editingPhone) {
                    PhoneLoginScreen(
                        dialCode = dialCode,
                        phone = phone,
                        onDialCodeChange = { dialCode = it },
                        onPhoneChange = { phone = it.filter(Char::isDigit).take(15) },
                        error = authError,
                        onContinue = {
                            code = ""
                            password = ""
                            editingPhone = false
                            onPhoneSubmit(dialCode, phone)
                        },
                        onQrLogin = {
                            editingPhone = false
                            onQrLogin()
                        },
                        onBack = { editingPhone = false },
                    )
                } else {
                    CodeLoginScreen(
                        dialCode = dialCode,
                        phone = phone,
                        code = code,
                        onCodeChange = { code = it.filter(Char::isDigit).take(state.codeLength) },
                        codeLength = state.codeLength,
                        resendTimeout = state.resendTimeout,
                        sentPhone = state.phoneNumber.ifBlank { dialCode + phone },
                        error = authError,
                        onContinue = { onCodeSubmit(code) },
                        onResend = onResendCode,
                        onBack = {
                            onClearError()
                            editingPhone = true
                        },
                        onChangeNumber = {
                            onClearError()
                            editingPhone = true
                        },
                    )
                }
            }

            is AuthState.WaitPassword -> {
                TwoFactorScreen(
                    password = password,
                    onPasswordChange = { password = it },
                    hint = state.hint,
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
        DelayedLoadingIndicator(modifier = Modifier.size(48.dp))
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.state_connecting),
            style = MaterialTheme.typography.bodyLargeEmphasized,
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
        FilledTonalButton(
            onClick = onRetry,
            shape = MaterialTheme.shapes.large,
        ) {
            Text(text = stringResource(R.string.action_retry))
        }
    }
}
