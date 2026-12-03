package com.kultri.bucetagram.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.kultri.bucetagram.data.TdlibService
import com.kultri.bucetagram.model.AuthState
import com.kultri.bucetagram.model.HeaderPosition
import com.kultri.bucetagram.model.HeaderTitleMode
import com.kultri.bucetagram.ui.onboarding.OnboardingFlow
import com.kultri.bucetagram.ui.theme.ThemeMode

@Composable
fun BucetagramRoot(
    themeMode: ThemeMode = ThemeMode.System,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    headerTitleMode: HeaderTitleMode = HeaderTitleMode.Brand,
    customHeaderText: String = "",
    onHeaderTitleModeChange: (HeaderTitleMode) -> Unit = {},
    onCustomHeaderTextChange: (String) -> Unit = {},
    headerPosition: HeaderPosition = HeaderPosition.Top,
    onHeaderPositionChange: (HeaderPosition) -> Unit = {},
) {
    val context = LocalContext.current
    val service = remember(context) { TdlibService.get(context) }
    val authState by service.authState.collectAsState()
    val authError by service.authError.collectAsState()
    val profile by service.profile.collectAsState()
    val chats by service.chats.collectAsState()
    val messages by service.messages.collectAsState()
    val historyStates by service.historyStates.collectAsState()
    val connectionStatus by service.connectionStatus.collectAsState()

    if (authState is AuthState.Ready) {
        BucetagramApp(
            currentUser = profile,
            connectionStatus = connectionStatus,
            chats = chats,
            messages = messages,
            historyStates = historyStates,
            onLoadMessages = service::loadMessages,
            onLoadOlderMessages = service::loadOlderMessages,
            onSendMessage = service::sendMessage,
            onSendMedia = service::sendMedia,
            onDeleteMessage = service::deleteMessage,
            onLogout = service::logout,
            service = service,
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
            headerTitleMode = headerTitleMode,
            customHeaderText = customHeaderText,
            onHeaderTitleModeChange = onHeaderTitleModeChange,
            onCustomHeaderTextChange = onCustomHeaderTextChange,
            headerPosition = headerPosition,
            onHeaderPositionChange = onHeaderPositionChange,
        )
    } else {
        OnboardingFlow(
            authState = authState,
            authError = authError,
            onPhoneSubmit = service::submitPhone,
            onCodeSubmit = service::submitCode,
            onPasswordSubmit = service::submitPassword,
            onResendCode = service::resendCode,
            onRetry = service::restart,
        )
    }
}
