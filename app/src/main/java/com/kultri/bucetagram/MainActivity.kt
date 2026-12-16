package com.kultri.bucetagram

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.kultri.bucetagram.data.AppPreferences
import com.kultri.bucetagram.data.TdlibService
import com.kultri.bucetagram.model.HeaderPosition
import com.kultri.bucetagram.notifications.AppVisibility
import com.kultri.bucetagram.notifications.NotificationCenter
import com.kultri.bucetagram.notifications.NotificationNavigation
import com.kultri.bucetagram.notifications.NotificationSyncService
import com.kultri.bucetagram.ui.AppLockScreen
import com.kultri.bucetagram.ui.BucetagramRoot
import com.kultri.bucetagram.ui.theme.AccentPalette
import com.kultri.bucetagram.ui.theme.BucetagramTheme
import com.kultri.bucetagram.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {}

    private var pendingShare by mutableStateOf<SharePayload?>(null)
    private var pendingDeepLink by mutableStateOf<String?>(null)
    private var appLocked by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appLocked = AppPreferences(this).appLockEnabled
        NotificationCenter.ensureChannels(this)
        requestNotificationPermission()
        handleNotificationIntent(intent)
        if (savedInstanceState == null) {
            handleShareIntent(intent)
            handleDeepLinkIntent(intent)
        }
        setContent {
            val preferences = remember { AppPreferences(this) }
            var themeMode by remember { mutableStateOf(preferences.themeMode) }
            var headerTitleMode by remember { mutableStateOf(preferences.headerTitleMode) }
            var customHeaderText by remember { mutableStateOf(preferences.customHeaderText) }
            var headerPosition by remember { mutableStateOf(preferences.headerPosition) }
            var blurMenuBackground by remember { mutableStateOf(preferences.blurMenuBackground) }
            var replyTextSize by remember { mutableStateOf(preferences.replyTextSize) }
            var messageTextSize by remember { mutableStateOf(preferences.messageTextSize) }
            var chatDensity by remember { mutableStateOf(preferences.chatDensity) }
            var bubbleStyle by remember { mutableStateOf(preferences.bubbleStyle) }
            var accentPalette by remember { mutableStateOf(preferences.accentPalette) }
            var hidePhoneNumbers by remember { mutableStateOf(preferences.hidePhoneNumbers) }
            var hideNameInDrawer by remember { mutableStateOf(preferences.hideNameInDrawer) }
            var deleteForEveryoneByDefault by remember {
                mutableStateOf(preferences.deleteForEveryoneByDefault)
            }
            var rememberChatScrollPosition by remember {
                mutableStateOf(preferences.rememberChatScrollPosition)
            }
            var hiddenFolderIds by remember {
                mutableStateOf(preferences.hiddenChatFolderIds)
            }
            val darkTheme = when (themeMode) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }
            BucetagramTheme(darkTheme = darkTheme, accentPalette = accentPalette) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        BucetagramRoot(
                            themeMode = themeMode,
                            onThemeModeChange = { mode ->
                                preferences.themeMode = mode
                                themeMode = mode
                            },
                            headerTitleMode = headerTitleMode,
                            customHeaderText = customHeaderText,
                            onHeaderTitleModeChange = { mode ->
                                preferences.headerTitleMode = mode
                                headerTitleMode = mode
                            },
                            onCustomHeaderTextChange = { text ->
                                preferences.customHeaderText = text
                                customHeaderText = text
                            },
                            headerPosition = headerPosition,
                            onHeaderPositionChange = { position ->
                                preferences.headerPosition = position
                                headerPosition = position
                            },
                            blurMenuBackground = blurMenuBackground,
                            onBlurMenuBackgroundChange = { enabled ->
                                preferences.blurMenuBackground = enabled
                                blurMenuBackground = enabled
                            },
                            replyTextSize = replyTextSize,
                            onReplyTextSizeChange = { size ->
                                preferences.replyTextSize = size
                                replyTextSize = size
                            },
                            messageTextSize = messageTextSize,
                            onMessageTextSizeChange = { size ->
                                preferences.messageTextSize = size
                                messageTextSize = size
                            },
                            chatDensity = chatDensity,
                            onChatDensityChange = { density ->
                                preferences.chatDensity = density
                                chatDensity = density
                            },
                            bubbleStyle = bubbleStyle,
                            onBubbleStyleChange = { style ->
                                preferences.bubbleStyle = style
                                bubbleStyle = style
                            },
                            accentPalette = accentPalette,
                            onAccentPaletteChange = { palette ->
                                preferences.accentPalette = palette
                                accentPalette = palette
                            },
                            hidePhoneNumbers = hidePhoneNumbers,
                            onHidePhoneNumbersChange = { enabled ->
                                preferences.hidePhoneNumbers = enabled
                                hidePhoneNumbers = enabled
                            },
                            hideNameInDrawer = hideNameInDrawer,
                            onHideNameInDrawerChange = { enabled ->
                                preferences.hideNameInDrawer = enabled
                                hideNameInDrawer = enabled
                            },
                            deleteForEveryoneByDefault = deleteForEveryoneByDefault,
                            onDeleteForEveryoneByDefaultChange = { enabled ->
                                preferences.deleteForEveryoneByDefault = enabled
                                deleteForEveryoneByDefault = enabled
                            },
                            rememberChatScrollPosition = rememberChatScrollPosition,
                            onRememberChatScrollPositionChange = { enabled ->
                                preferences.rememberChatScrollPosition = enabled
                                rememberChatScrollPosition = enabled
                            },
                            hiddenFolderIds = hiddenFolderIds,
                            onHiddenFolderIdsChange = { ids ->
                                preferences.hiddenChatFolderIds = ids
                                hiddenFolderIds = ids
                            },
                            sharePayload = pendingShare,
                            onShareConsumed = { pendingShare = null },
                            deepLink = pendingDeepLink,
                            onDeepLinkHandled = { pendingDeepLink = null },
                        )
                        if (appLocked) {
                            AppLockScreen(
                                preferences = preferences,
                                onUnlocked = { appLocked = false },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        AppVisibility.isForeground = true
        val preferences = AppPreferences(this)
        if (preferences.loggedIn && preferences.backgroundSyncEnabled) {
            NotificationSyncService.start(this)
        }
        TdlibService.get(this).refreshNetwork()
    }

    override fun onStop() {
        AppVisibility.isForeground = false
        if (AppPreferences(this).appLockEnabled) {
            appLocked = true
        }
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
        handleShareIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return
        }
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            return
        }
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val chatId = intent?.getLongExtra(NotificationCenter.EXTRA_CHAT_ID, 0L) ?: 0L
        if (chatId == 0L) {
            return
        }
        intent?.removeExtra(NotificationCenter.EXTRA_CHAT_ID)
        NotificationNavigation.pendingChatId.value = chatId
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) {
            return
        }
        val data = intent.data ?: return
        val scheme = data.scheme?.lowercase()
        val host = data.host?.lowercase()
        val supported = scheme == "tg" ||
            ((scheme == "http" || scheme == "https") &&
                (host == "t.me" || host == "telegram.me"))
        if (!supported) {
            return
        }
        pendingDeepLink = data.toString()
        intent.data = null
    }

    @Suppress("DEPRECATION")
    private fun handleShareIntent(intent: Intent?) {
        if (intent == null) {
            return
        }
        val action = intent.action
        if (action != Intent.ACTION_SEND && action != Intent.ACTION_SEND_MULTIPLE) {
            return
        }
        val extras = intent.extras
        val rawText = extras?.get(Intent.EXTRA_TEXT)
        val text = when (rawText) {
            is CharSequence -> rawText.toString()
            is Array<*> -> rawText
                .filterIsInstance<CharSequence>()
                .joinToString("\n") { it.toString() }
            else -> null
        }?.trim()?.takeIf { it.isNotEmpty() }
        val rawStream = extras?.get(Intent.EXTRA_STREAM)
        val uris = when (rawStream) {
            is Uri -> listOf(rawStream)
            is String -> listOfNotNull(
                runCatching { Uri.parse(rawStream) }.getOrNull(),
            )
            is Iterable<*> -> rawStream.filterIsInstance<Uri>()
            is Array<*> -> rawStream.filterIsInstance<Uri>()
            else -> emptyList()
        }.distinct()
        if (text == null && uris.isEmpty()) {
            return
        }
        pendingShare = SharePayload(text = text, uris = uris)
    }
}
