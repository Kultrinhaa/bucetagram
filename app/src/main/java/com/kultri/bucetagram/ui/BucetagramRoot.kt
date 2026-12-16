package com.kultri.bucetagram.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.kultri.bucetagram.data.TdlibService
import com.kultri.bucetagram.SharePayload
import com.kultri.bucetagram.model.AuthState
import com.kultri.bucetagram.model.BubbleStyle
import com.kultri.bucetagram.model.ChatDensity
import com.kultri.bucetagram.model.HeaderPosition
import com.kultri.bucetagram.model.HeaderTitleMode
import com.kultri.bucetagram.model.ReplyTextSize
import com.kultri.bucetagram.notifications.NotificationNavigation
import com.kultri.bucetagram.ui.onboarding.OnboardingFlow
import com.kultri.bucetagram.ui.theme.AccentPalette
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
    blurMenuBackground: Boolean = true,
    onBlurMenuBackgroundChange: (Boolean) -> Unit = {},
    replyTextSize: ReplyTextSize = ReplyTextSize.Default,
    onReplyTextSizeChange: (ReplyTextSize) -> Unit = {},
    messageTextSize: ReplyTextSize = ReplyTextSize.Default,
    onMessageTextSizeChange: (ReplyTextSize) -> Unit = {},
    chatDensity: ChatDensity = ChatDensity.Comfortable,
    onChatDensityChange: (ChatDensity) -> Unit = {},
    bubbleStyle: BubbleStyle = BubbleStyle.Rounded,
    onBubbleStyleChange: (BubbleStyle) -> Unit = {},
    accentPalette: AccentPalette = AccentPalette.Default,
    onAccentPaletteChange: (AccentPalette) -> Unit = {},
    hidePhoneNumbers: Boolean = false,
    onHidePhoneNumbersChange: (Boolean) -> Unit = {},
    hideNameInDrawer: Boolean = false,
    onHideNameInDrawerChange: (Boolean) -> Unit = {},
    deleteForEveryoneByDefault: Boolean = false,
    onDeleteForEveryoneByDefaultChange: (Boolean) -> Unit = {},
    rememberChatScrollPosition: Boolean = true,
    onRememberChatScrollPositionChange: (Boolean) -> Unit = {},
    hiddenFolderIds: Set<Int> = emptySet(),
    onHiddenFolderIdsChange: (Set<Int>) -> Unit = {},
    sharePayload: SharePayload? = null,
    onShareConsumed: () -> Unit = {},
    deepLink: String? = null,
    onDeepLinkHandled: () -> Unit = {},
) {
    val context = LocalContext.current
    val service = remember(context) { TdlibService.get(context) }
    val authState by service.authState.collectAsState()
    val authError by service.authError.collectAsState()
    val profile by service.profile.collectAsState()
    val chats by service.chats.collectAsState()
    val archivedChats by service.archivedChats.collectAsState()
    val archivedLoading by service.archivedLoading.collectAsState()
    val chatFolders by service.chatFolders.collectAsState()
    val mainChatListPosition by service.mainChatListPosition.collectAsState()
    val folderChats by service.folderChats.collectAsState()
    val messages by service.messages.collectAsState()
    val historyStates by service.historyStates.collectAsState()
    val connectionStatus by service.connectionStatus.collectAsState()
    val pendingChatId by NotificationNavigation.pendingChatId.collectAsState()
    val destination = when (authState) {
        AuthState.Starting -> AuthDestination.Starting
        AuthState.Ready -> AuthDestination.Ready
        else -> AuthDestination.Onboarding
    }

    AnimatedContent(
        targetState = destination,
        transitionSpec = {
            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
        },
        label = "authTransition",
    ) { target ->
        when (target) {
            AuthDestination.Starting -> StartupScreen()

            AuthDestination.Ready -> BucetagramApp(
                currentUser = profile,
                connectionStatus = connectionStatus,
                chats = chats,
                archivedChats = archivedChats,
                archivedLoading = archivedLoading,
                chatFolders = chatFolders,
                mainChatListPosition = mainChatListPosition,
                folderChats = folderChats,
                messages = messages,
                historyStates = historyStates,
                onLoadMessages = service::loadMessages,
                onLoadOlderMessages = service::loadOlderMessages,
                onSendMessage = { chatId, text, reply, quote, topicId, silent ->
                    service.sendMessage(chatId, text, reply, quote, topicId, silent)
                },
                onSendMedia = { chatId, uris, caption, reply, viewOnce, spoiler, topicId, silent ->
                    service.sendMediaAlbum(
                        chatId,
                        uris,
                        caption,
                        reply,
                        viewOnce,
                        spoiler,
                        topicId,
                        silent,
                    )
                },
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
                blurMenuBackground = blurMenuBackground,
                onBlurMenuBackgroundChange = onBlurMenuBackgroundChange,
                replyTextSize = replyTextSize,
                onReplyTextSizeChange = onReplyTextSizeChange,
                messageTextSize = messageTextSize,
                onMessageTextSizeChange = onMessageTextSizeChange,
                chatDensity = chatDensity,
                onChatDensityChange = onChatDensityChange,
                bubbleStyle = bubbleStyle,
                onBubbleStyleChange = onBubbleStyleChange,
                accentPalette = accentPalette,
                onAccentPaletteChange = onAccentPaletteChange,
                hidePhoneNumbers = hidePhoneNumbers,
                onHidePhoneNumbersChange = onHidePhoneNumbersChange,
                hideNameInDrawer = hideNameInDrawer,
                onHideNameInDrawerChange = onHideNameInDrawerChange,
                deleteForEveryoneByDefault = deleteForEveryoneByDefault,
                onDeleteForEveryoneByDefaultChange = onDeleteForEveryoneByDefaultChange,
                rememberChatScrollPosition = rememberChatScrollPosition,
                onRememberChatScrollPositionChange = onRememberChatScrollPositionChange,
                hiddenFolderIds = hiddenFolderIds,
                onHiddenFolderIdsChange = onHiddenFolderIdsChange,
                sharePayload = sharePayload,
                onShareConsumed = onShareConsumed,
                externalChatId = pendingChatId,
                onExternalChatHandled = { NotificationNavigation.pendingChatId.value = null },
                deepLink = deepLink,
                onDeepLinkHandled = onDeepLinkHandled,
            )

            AuthDestination.Onboarding -> OnboardingFlow(
                authState = authState,
                authError = authError,
                onPhoneSubmit = service::submitPhone,
                onCodeSubmit = service::submitCode,
                onPasswordSubmit = service::submitPassword,
                onResendCode = service::resendCode,
                onRetry = service::restart,
                onQrLogin = service::requestQrLogin,
                onCancelQr = service::cancelQrLogin,
                onClearError = service::clearError,
            )
        }
    }
}

private enum class AuthDestination {
    Starting,
    Onboarding,
    Ready,
}
