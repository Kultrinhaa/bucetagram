package com.kultri.bucetagram

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.kultri.bucetagram.data.AppPreferences
import com.kultri.bucetagram.data.TdlibService
import com.kultri.bucetagram.model.AppLanguage
import com.kultri.bucetagram.model.HeaderPosition
import com.kultri.bucetagram.notifications.AppVisibility
import com.kultri.bucetagram.notifications.NotificationCenter
import com.kultri.bucetagram.notifications.NotificationNavigation
import com.kultri.bucetagram.notifications.NotificationSyncService
import com.kultri.bucetagram.ui.BucetagramRoot
import com.kultri.bucetagram.ui.theme.AccentPalette
import com.kultri.bucetagram.ui.theme.BucetagramTheme
import com.kultri.bucetagram.ui.theme.ThemeMode
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {}

    private var pendingShare by mutableStateOf<SharePayload?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationCenter.ensureChannels(this)
        requestNotificationPermission()
        handleNotificationIntent(intent)
        if (savedInstanceState == null) {
            handleShareIntent(intent)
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
            var appLanguage by remember { mutableStateOf(preferences.appLanguage) }
            var hidePhoneNumbers by remember { mutableStateOf(preferences.hidePhoneNumbers) }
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
            val localizedContext = remember(appLanguage) {
                if (appLanguage.tag.isBlank()) {
                    this
                } else {
                    val configuration = Configuration(resources.configuration)
                    configuration.setLocale(Locale.forLanguageTag(appLanguage.tag))
                    createConfigurationContext(configuration)
                }
            }
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedContext.resources.configuration,
            ) {
            BucetagramTheme(darkTheme = darkTheme, accentPalette = accentPalette) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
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
                        appLanguage = appLanguage,
                        onAppLanguageChange = { language ->
                            preferences.appLanguage = language
                            appLanguage = language
                        },
                        hidePhoneNumbers = hidePhoneNumbers,
                        onHidePhoneNumbersChange = { enabled ->
                            preferences.hidePhoneNumbers = enabled
                            hidePhoneNumbers = enabled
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
                    )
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
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
        handleShareIntent(intent)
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
