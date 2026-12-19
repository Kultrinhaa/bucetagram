package com.kultri.bucetagram.ui.settings

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.kultri.bucetagram.BuildConfig
import com.kultri.bucetagram.CrashLogger
import com.kultri.bucetagram.R
import com.kultri.bucetagram.data.AppPreferences
import com.kultri.bucetagram.data.MessageCopyFormatter
import com.kultri.bucetagram.data.TdlibService
import com.kultri.bucetagram.model.ActiveSession
import com.kultri.bucetagram.model.ChatFolderIcons
import com.kultri.bucetagram.model.ChatFolderSummary
import com.kultri.bucetagram.model.ChatMedia
import com.kultri.bucetagram.model.ChatMessage
import com.kultri.bucetagram.model.ChatSummary
import com.kultri.bucetagram.model.BubbleStyle
import com.kultri.bucetagram.model.ChatDensity
import com.kultri.bucetagram.model.CopyFormat
import com.kultri.bucetagram.model.CopyStyles
import com.kultri.bucetagram.model.GlobalContactResult
import com.kultri.bucetagram.model.HeaderPosition
import com.kultri.bucetagram.model.HeaderTitleMode
import com.kultri.bucetagram.model.PrivacyAudience
import com.kultri.bucetagram.model.PrivacySetting
import com.kultri.bucetagram.model.ProxyDraft
import com.kultri.bucetagram.model.ProxyEntry
import com.kultri.bucetagram.model.ProxyKind
import com.kultri.bucetagram.model.ReplyTextSize
import com.kultri.bucetagram.model.StorageInfo
import com.kultri.bucetagram.model.TwoStepState
import com.kultri.bucetagram.model.UserProfile
import com.kultri.bucetagram.notifications.NotificationSyncService
import com.kultri.bucetagram.ui.chats.AppSheet
import com.kultri.bucetagram.ui.chats.SheetActionItem
import com.kultri.bucetagram.ui.chats.SheetActions
import com.kultri.bucetagram.ui.chats.SheetHeader
import com.kultri.bucetagram.ui.components.ChatFolderIcon
import com.kultri.bucetagram.ui.components.expressivePressScale
import com.kultri.bucetagram.ui.theme.AccentPalette
import com.kultri.bucetagram.ui.theme.BucetagramTheme
import com.kultri.bucetagram.ui.theme.ThemeMode
import org.drinkless.tdlib.TdApi
import java.io.File
import java.util.Locale
import com.kultri.bucetagram.ui.components.ExpressiveSearchField
import com.kultri.bucetagram.ui.components.ExpressiveTextField
import com.kultri.bucetagram.ui.components.DelayedLoadingIndicator

private enum class SettingsRoute {
    Root,
    Profile,
    Devices,
    Notifications,
    DataStorage,
    Chats,
    Privacy,
    Customization,
    Proxy,
    CopyFormat,
    ReplyTextSize,
    Themes,
    ThemePreview,
    About,
}

private enum class ProfileField {
    Name,
    Username,
    Bio,
}

private data class SettingsItem(
    val route: SettingsRoute,
    val titleRes: Int,
    val iconRes: Int,
)

private val settingsItems = listOf(
    SettingsItem(SettingsRoute.Devices, R.string.settings_devices, R.drawable.ic_devices),
    SettingsItem(SettingsRoute.Notifications, R.string.settings_notifications, R.drawable.ic_notifications),
    SettingsItem(SettingsRoute.DataStorage, R.string.settings_data_storage, R.drawable.ic_storage),
    SettingsItem(SettingsRoute.Chats, R.string.settings_chats, R.drawable.ic_chat),
    SettingsItem(SettingsRoute.Privacy, R.string.settings_privacy_security, R.drawable.ic_lock),
    SettingsItem(SettingsRoute.Proxy, R.string.settings_proxy, R.drawable.ic_proxy),
    SettingsItem(SettingsRoute.Themes, R.string.settings_themes, R.drawable.ic_palette),
    SettingsItem(SettingsRoute.About, R.string.settings_about, R.drawable.ic_info),
)

@Composable
fun SettingsScreen(
    service: TdlibService,
    currentUser: UserProfile?,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    headerTitleMode: HeaderTitleMode,
    customHeaderText: String,
    onHeaderTitleModeChange: (HeaderTitleMode) -> Unit,
    onCustomHeaderTextChange: (String) -> Unit,
    headerPosition: HeaderPosition,
    onHeaderPositionChange: (HeaderPosition) -> Unit,
    blurMenuBackground: Boolean,
    onBlurMenuBackgroundChange: (Boolean) -> Unit,
    replyTextSize: ReplyTextSize,
    onReplyTextSizeChange: (ReplyTextSize) -> Unit,
    modifier: Modifier = Modifier,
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
    initialFolderId: Int? = null,
    initialFolderAddChats: Boolean = false,
    onInitialFolderHandled: () -> Unit = {},
    onLogout: () -> Unit = {},
) {
    val profile by service.profile.collectAsState()
    val sessions by service.sessions.collectAsState()
    val sessionsLoading by service.sessionsLoading.collectAsState()
    val blockedUsers by service.blockedUsers.collectAsState()
    val blockedUsersLoading by service.blockedUsersLoading.collectAsState()
    val storage by service.storage.collectAsState()
    val storageLoading by service.storageLoading.collectAsState()
    val proxies by service.proxies.collectAsState()
    val proxiesLoading by service.proxiesLoading.collectAsState()
    val tdlibVersion by service.tdlibVersion.collectAsState()
    val twoStepEnabled by service.twoStepEnabled.collectAsState()
    val twoStepState by service.twoStepState.collectAsState()
    val privacyRules by service.privacyRules.collectAsState()
    val privacyLoading by service.privacyLoading.collectAsState()
    val privacyUpdating by service.privacyUpdating.collectAsState()
    val busy by service.settingsBusy.collectAsState()
    val message by service.settingsMessage.collectAsState()
    val error by service.settingsError.collectAsState()

    var routeName by rememberSaveable { mutableStateOf(SettingsRoute.Root.name) }
    val route = SettingsRoute.valueOf(routeName)
    var themePreviewModeName by rememberSaveable { mutableStateOf(ThemeMode.System.name) }
    val themePreviewMode = ThemeMode.valueOf(themePreviewModeName)
    var showLogoutConfirm by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val feedback = error ?: message
    val motionScheme = MaterialTheme.motionScheme

    fun openRoute(target: SettingsRoute) {
        routeName = target.name
    }

    LaunchedEffect(initialFolderId) {
        if (initialFolderId != null) {
            openRoute(SettingsRoute.Chats)
        }
    }

    LaunchedEffect(feedback) {
        if (feedback != null) {
            snackbarHostState.showSnackbar(feedback)
            service.clearSettingsFeedback()
        }
    }

    LaunchedEffect(route) {
        when (route) {
            SettingsRoute.Devices -> service.loadSessions()
            SettingsRoute.DataStorage -> service.loadStorage()
            SettingsRoute.Proxy -> service.loadProxies()
            SettingsRoute.Privacy -> {
                service.loadPrivacyState()
                service.loadPrivacySettings()
                service.loadSessions()
            }
            else -> Unit
        }
    }

    BackHandler(enabled = route != SettingsRoute.Root) {
        openRoute(SettingsRoute.Root)
        service.clearSettingsFeedback()
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = route,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                val forward = targetState != SettingsRoute.Root
                val slideSpec = motionScheme.defaultSpatialSpec<IntOffset>()
                val fadeSpec = motionScheme.fastEffectsSpec<Float>()
                if (forward) {
                    (slideInHorizontally(animationSpec = slideSpec) { it / 3 } +
                        fadeIn(animationSpec = fadeSpec)) togetherWith
                        (slideOutHorizontally(animationSpec = slideSpec) { -it / 4 } +
                            fadeOut(animationSpec = fadeSpec))
                } else {
                    (slideInHorizontally(animationSpec = slideSpec) { -it / 4 } +
                        fadeIn(animationSpec = fadeSpec)) togetherWith
                        (slideOutHorizontally(animationSpec = slideSpec) { it / 3 } +
                            fadeOut(animationSpec = fadeSpec))
                }
            },
            label = "settingsTransition",
        ) { currentRoute ->
            when (currentRoute) {
            SettingsRoute.Root -> SettingsRoot(
                profile = profile ?: currentUser,
                sessionsCount = sessions.size,
                onProfileClick = { openRoute(SettingsRoute.Profile) },
                onItemClick = { item -> openRoute(item.route) },
                onLogoutClick = { showLogoutConfirm = true },
            )

            SettingsRoute.Profile -> ProfileSettingsScreen(
                profile = profile ?: currentUser,
                busy = busy,
                hidePhoneNumbers = hidePhoneNumbers,
                onBack = { openRoute(SettingsRoute.Root) },
                onUpdateName = service::updateName,
                onUpdateUsername = service::updateUsername,
                onUpdateBio = service::updateBio,
                onUpdatePhoto = service::updateProfilePhoto,
            )

            SettingsRoute.Devices -> DevicesScreen(
                sessions = sessions,
                loading = sessionsLoading,
                busy = busy,
                onBack = { openRoute(SettingsRoute.Root) },
                onRefresh = service::loadSessions,
                onTerminate = service::terminateSession,
                onTerminateAll = service::terminateOtherSessions,
            )

            SettingsRoute.Notifications -> NotificationsScreen(
                onBack = { openRoute(SettingsRoute.Root) },
            )

            SettingsRoute.DataStorage -> DataStorageScreen(
                storage = storage,
                loading = storageLoading,
                busy = busy,
                onBack = { openRoute(SettingsRoute.Root) },
                onRefresh = service::loadStorage,
                onClearCache = service::clearCache,
            )

            SettingsRoute.Chats -> ChatsSettingsScreen(
                service = service,
                rememberScrollPosition = rememberChatScrollPosition,
                onRememberScrollPositionChange = onRememberChatScrollPositionChange,
                deleteForEveryoneByDefault = deleteForEveryoneByDefault,
                onDeleteForEveryoneByDefaultChange = onDeleteForEveryoneByDefaultChange,
                hiddenFolderIds = hiddenFolderIds,
                onHiddenFolderIdsChange = onHiddenFolderIdsChange,
                initialFolderId = initialFolderId,
                initialAddChats = initialFolderAddChats,
                onInitialHandled = onInitialFolderHandled,
                onBack = { openRoute(SettingsRoute.Root) },
            )

            SettingsRoute.Privacy -> PrivacyScreen(
                twoStepEnabled = twoStepEnabled,
                twoStepState = twoStepState,
                privacyRules = privacyRules,
                privacyLoading = privacyLoading,
                privacyUpdating = privacyUpdating,
                onPrivacyChange = service::updatePrivacySetting,
                onSavePassword = service::updateTwoStepPassword,
                onRemovePassword = service::removeTwoStepPassword,
                sessionsCount = sessions.size,
                hidePhoneNumbers = hidePhoneNumbers,
                onHidePhoneNumbersChange = onHidePhoneNumbersChange,
                hideNameInDrawer = hideNameInDrawer,
                onHideNameInDrawerChange = onHideNameInDrawerChange,
                onBack = { openRoute(SettingsRoute.Root) },
                onOpenSessions = { openRoute(SettingsRoute.Devices) },
                busy = busy,
                blockedUsers = blockedUsers,
                blockedUsersLoading = blockedUsersLoading,
                onLoadBlockedUsers = { service.loadBlockedUsers(force = true) },
                onUnblockUser = { userId ->
                    service.unblockUser(
                        userId = userId,
                        onSuccess = {},
                        onError = {},
                    )
                },
            )

            SettingsRoute.Proxy -> ProxyScreen(
                proxies = proxies,
                loading = proxiesLoading,
                busy = busy,
                onBack = { openRoute(SettingsRoute.Root) },
                onRefresh = service::loadProxies,
                onAdd = service::addProxy,
                onEnable = service::enableProxy,
                onDisable = service::disableProxy,
                onRemove = service::removeProxy,
            )

            SettingsRoute.Customization -> CustomizationScreen(
                headerTitleMode = headerTitleMode,
                customHeaderText = customHeaderText,
                onHeaderTitleModeChange = onHeaderTitleModeChange,
                onCustomHeaderTextChange = onCustomHeaderTextChange,
                onBack = { openRoute(SettingsRoute.Themes) },
            )

            SettingsRoute.CopyFormat -> CopyFormatScreen(
                currentUserName = currentUser?.displayName.orEmpty(),
                onBack = { openRoute(SettingsRoute.Themes) },
            )

            SettingsRoute.ReplyTextSize -> ReplyTextSizeScreen(
                replyTextSize = replyTextSize,
                onReplyTextSizeChange = onReplyTextSizeChange,
                onBack = { openRoute(SettingsRoute.Themes) },
            )

            SettingsRoute.Themes -> ThemeSettingsScreen(
                themeMode = themeMode,
                headerPosition = headerPosition,
                onHeaderPositionChange = onHeaderPositionChange,
                blurMenuBackground = blurMenuBackground,
                onBlurMenuBackgroundChange = onBlurMenuBackgroundChange,
                replyTextSize = replyTextSize,
                accentPalette = accentPalette,
                onAccentPaletteChange = onAccentPaletteChange,
                messageTextSize = messageTextSize,
                onMessageTextSizeChange = onMessageTextSizeChange,
                chatDensity = chatDensity,
                onChatDensityChange = onChatDensityChange,
                bubbleStyle = bubbleStyle,
                onBubbleStyleChange = onBubbleStyleChange,
                onOpenThemePreview = { mode ->
                    themePreviewModeName = mode.name
                    openRoute(SettingsRoute.ThemePreview)
                },
                onOpenReplyTextSize = { openRoute(SettingsRoute.ReplyTextSize) },
                onOpenCustomization = { openRoute(SettingsRoute.Customization) },
                onOpenCopyFormat = { openRoute(SettingsRoute.CopyFormat) },
                onBack = { openRoute(SettingsRoute.Root) },
            )

            SettingsRoute.ThemePreview -> ThemePreviewScreen(
                mode = themePreviewMode,
                applied = themeMode == themePreviewMode,
                onApply = { onThemeModeChange(themePreviewMode) },
                onBack = { openRoute(SettingsRoute.Themes) },
            )

            SettingsRoute.About -> AboutScreen(
                tdlibVersion = tdlibVersion,
                onBack = { openRoute(SettingsRoute.Root) },
            )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }

    if (showLogoutConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.settings_logout_confirm_title),
            text = stringResource(R.string.settings_logout_confirm_text),
            confirmLabel = stringResource(R.string.settings_logout),
            destructive = true,
            onConfirm = {
                showLogoutConfirm = false
                onLogout()
            },
            onDismiss = { showLogoutConfirm = false },
        )
    }
}

@Composable
private fun SettingsRoot(
    profile: UserProfile?,
    sessionsCount: Int,
    onProfileClick: () -> Unit,
    onItemClick: (SettingsItem) -> Unit,
    onLogoutClick: () -> Unit,
) {
    val groups = listOf(
        R.string.settings_group_account to settingsItems.take(4),
        R.string.settings_group_appearance to settingsItems.drop(4),
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            ProfileHeader(profile = profile, onClick = onProfileClick)
        }
        items(groups) { (titleRes, groupItems) ->
            SettingsGroup(titleRes = titleRes) {
                groupItems.forEachIndexed { index, item ->
                    SettingsRow(
                        titleRes = item.titleRes,
                        iconRes = item.iconRes,
                        trailingText = if (item.route == SettingsRoute.Devices && sessionsCount > 0) {
                            sessionsCount.toString()
                        } else {
                            null
                        },
                        onClick = { onItemClick(item) },
                    )
                    if (index != groupItems.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 68.dp, end = 20.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        )
                    }
                }
            }
        }
        item {
            SettingsGroup {
                SettingsRow(
                    titleRes = R.string.settings_logout,
                    iconRes = R.drawable.ic_logout,
                    destructive = true,
                    onClick = onLogoutClick,
                )
            }
        }
    }
}

@Composable
private fun SettingsGroup(
    titleRes: Int? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (titleRes != null) {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun ProfileHeader(
    profile: UserProfile?,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .expressivePressScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            ),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfileAvatar(profile = profile, size = 76.dp)
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile?.displayName?.takeIf { it.isNotBlank() }
                        ?: stringResource(R.string.settings_profile),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = profile?.username?.takeIf { it.isNotBlank() }?.let { "@$it" }
                        ?: stringResource(R.string.profile_add_username),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun SettingsRow(
    titleRes: Int,
    iconRes: Int,
    onClick: () -> Unit,
    trailingText: String? = null,
    destructive: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    ListItem(
        headlineContent = {
            Text(
                text = stringResource(titleRes),
                color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
        },
        leadingContent = {
            SettingsIconBadge(iconRes = iconRes, destructive = destructive)
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (trailingText != null) {
                    Text(
                        text = trailingText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                if (!destructive) {
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_right),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier
            .expressivePressScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            ),
    )
}

@Composable
private fun SettingsIconBadge(
    iconRes: Int,
    destructive: Boolean = false,
) {
    Surface(
        modifier = Modifier.size(40.dp),
        shape = MaterialTheme.shapes.medium,
        color = if (destructive) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = if (destructive) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                },
            )
        }
    }
}

@Composable
private fun ProfileSettingsScreen(
    profile: UserProfile?,
    busy: Boolean,
    hidePhoneNumbers: Boolean,
    onBack: () -> Unit,
    onUpdateName: (String, String) -> Unit,
    onUpdateUsername: (String) -> Unit,
    onUpdateBio: (String) -> Unit,
    onUpdatePhoto: (Uri) -> Unit,
) {
    var field by remember { mutableStateOf<ProfileField?>(null) }
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onUpdatePhoto(uri)
        }
    }
    val pickPhoto = {
        photoPicker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        DetailHeader(title = stringResource(R.string.profile_title), onBack = onBack)
        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box {
                        Box(
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.extraLarge)
                                .clickable(enabled = !busy, onClick = pickPhoto),
                        ) {
                            ProfileAvatar(profile = profile, size = 96.dp)
                        }
                        Surface(
                            onClick = pickPhoto,
                            enabled = !busy,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(32.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_photo_camera),
                                    contentDescription = stringResource(
                                        R.string.profile_photo_change,
                                    ),
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = profile?.displayName?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.settings_profile),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                    profile?.username?.takeIf { it.isNotBlank() }?.let { username ->
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "@$username",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item {
                ProfileValueRow(
                    label = stringResource(R.string.profile_name),
                    value = listOf(profile?.firstName, profile?.lastName)
                        .filterNotNull()
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                        .ifBlank { stringResource(R.string.profile_add_name) },
                    onClick = { field = ProfileField.Name },
                )
                HorizontalDivider(modifier = Modifier.padding(start = 20.dp))
            }
            item {
                ProfileValueRow(
                    label = stringResource(R.string.profile_username),
                    value = profile?.username?.takeIf { it.isNotBlank() }?.let { "@$it" }
                        ?: stringResource(R.string.profile_add_username),
                    onClick = { field = ProfileField.Username },
                )
                HorizontalDivider(modifier = Modifier.padding(start = 20.dp))
            }
            item {
                ProfileValueRow(
                    label = stringResource(R.string.profile_bio),
                    value = profile?.bio?.takeIf { it.isNotBlank() }
                        ?: stringResource(R.string.profile_add_bio),
                    onClick = { field = ProfileField.Bio },
                )
                HorizontalDivider(modifier = Modifier.padding(start = 20.dp))
            }
            item {
                ProfileValueRow(
                    label = stringResource(R.string.profile_phone),
                    value = when {
                        hidePhoneNumbers -> stringResource(R.string.profile_phone_hidden)
                        else -> profile?.phoneNumber?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.profile_phone_empty)
                    },
                    onClick = null,
                )
            }
        }
    }

    when (field) {
        ProfileField.Name -> NameDialog(
            firstName = profile?.firstName.orEmpty(),
            lastName = profile?.lastName.orEmpty(),
            enabled = !busy,
            onDismiss = { field = null },
            onSave = { first, last ->
                onUpdateName(first, last)
                field = null
            },
        )
        ProfileField.Username -> UsernameDialog(
            username = profile?.username.orEmpty(),
            enabled = !busy,
            onDismiss = { field = null },
            onSave = { username ->
                onUpdateUsername(username)
                field = null
            },
        )
        ProfileField.Bio -> BioDialog(
            bio = profile?.bio.orEmpty(),
            enabled = !busy,
            onDismiss = { field = null },
            onSave = { bio ->
                onUpdateBio(bio)
                field = null
            },
        )
        null -> Unit
    }
}

@Composable
private fun ProfileValueRow(
    label: String,
    value: String,
    onClick: (() -> Unit)?,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val trailing: (@Composable () -> Unit)? = if (onClick != null) {
        {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        null
    }
    ListItem(
        headlineContent = { Text(text = label) },
        supportingContent = {
            Text(
                text = value,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = trailing,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = if (onClick != null) {
            Modifier
                .expressivePressScale(interactionSource)
                .clip(MaterialTheme.shapes.medium)
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = onClick,
                )
        } else {
            Modifier
        },
    )
}

@Composable
private fun DevicesScreen(
    sessions: List<ActiveSession>,
    loading: Boolean,
    busy: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onTerminate: (Long) -> Unit,
    onTerminateAll: () -> Unit,
) {
    var pendingSession by remember { mutableStateOf<ActiveSession?>(null) }
    var showTerminateAll by remember { mutableStateOf(false) }
    val otherSessions = sessions.filterNot { it.isCurrent }

    Column(modifier = Modifier.fillMaxSize()) {
        DetailHeader(
            title = stringResource(R.string.devices_title),
            onBack = onBack,
            onRefresh = onRefresh,
        )
        if (loading && sessions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                DelayedLoadingIndicator(modifier = Modifier.size(40.dp))
            }
        } else if (sessions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.devices_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(sessions, key = { it.id }) { session ->
                    SessionRow(
                        session = session,
                        busy = busy,
                        onTerminate = { pendingSession = session },
                    )
                    HorizontalDivider(modifier = Modifier.padding(start = 20.dp))
                }
                if (otherSessions.isNotEmpty()) {
                    item {
                        TextButton(
                            onClick = { showTerminateAll = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            enabled = !busy,
                        ) {
                            Text(
                                text = stringResource(R.string.devices_terminate_all),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }

    val sessionToTerminate = pendingSession
    if (sessionToTerminate != null) {
        ConfirmDialog(
            title = stringResource(R.string.devices_terminate_confirm_title),
            text = stringResource(R.string.devices_terminate_confirm_text),
            confirmLabel = stringResource(R.string.devices_terminate),
            destructive = true,
            onConfirm = {
                onTerminate(sessionToTerminate.id)
                pendingSession = null
            },
            onDismiss = { pendingSession = null },
        )
    }

    if (showTerminateAll) {
        ConfirmDialog(
            title = stringResource(R.string.devices_terminate_all),
            text = stringResource(R.string.devices_terminate_confirm_text),
            confirmLabel = stringResource(R.string.devices_terminate_all),
            destructive = true,
            onConfirm = {
                onTerminateAll()
                showTerminateAll = false
            },
            onDismiss = { showTerminateAll = false },
        )
    }
}

@Composable
private fun SessionRow(
    session: ActiveSession,
    busy: Boolean,
    onTerminate: () -> Unit,
) {
    val lastActive = if (!session.isCurrent && session.lastActive.isNotBlank()) {
        stringResource(R.string.devices_last_active, session.lastActive)
    } else {
        ""
    }
    val supporting = listOf(session.subtitle, session.location, lastActive)
        .filter { it.isNotBlank() }
        .joinToString(" · ")
    val trailing: (@Composable () -> Unit)? = if (!session.isCurrent) {
        {
            TextButton(
                onClick = onTerminate,
                enabled = !busy,
            ) {
                Text(
                    text = stringResource(R.string.devices_terminate),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    } else {
        {
            Text(
                text = stringResource(R.string.devices_current),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }

    ListItem(
        headlineContent = {
            Text(
                text = session.title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Column {
                if (session.isCurrent) {
                    Text(
                        text = stringResource(R.string.devices_current),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                if (supporting.isNotBlank()) {
                    Text(
                        text = supporting,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        trailingContent = trailing,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}

@Composable
private fun DataStorageScreen(
    storage: StorageInfo?,
    loading: Boolean,
    busy: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onClearCache: () -> Unit,
) {
    val context = LocalContext.current
    val crashLog = remember(context) { CrashLogger.logFile(context) }
    var showClearConfirm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        DetailHeader(
            title = stringResource(R.string.data_title),
            onBack = onBack,
            onRefresh = onRefresh,
        )
        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = when {
                            loading && storage == null -> stringResource(R.string.data_calculating)
                            storage == null -> stringResource(R.string.data_storage_empty)
                            else -> formatBytes(storage?.sizeBytes ?: 0L)
                        },
                        style = MaterialTheme.typography.displaySmallEmphasized,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.data_storage_usage),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val count = storage?.fileCount ?: 0
                    if (count > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.data_files_count, count.toString()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
                ListItem(
                    headlineContent = { Text(text = stringResource(R.string.data_crash_log)) },
                    supportingContent = {
                        Text(
                            text = if (crashLog.exists() && crashLog.length() > 0L) {
                                stringResource(R.string.data_crash_log_description)
                            } else {
                                stringResource(R.string.data_crash_log_empty)
                            },
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
                Button(
                    onClick = { shareCrashLog(context, crashLog) },
                    enabled = crashLog.exists() && crashLog.length() > 0L,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Text(text = stringResource(R.string.data_crash_log_share))
                }
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
                ListItem(
                    headlineContent = { Text(text = stringResource(R.string.data_clear_cache)) },
                    supportingContent = { Text(text = stringResource(R.string.data_clear_cache_confirm)) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
                Button(
                    onClick = { showClearConfirm = true },
                    enabled = !busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    if (busy) {
                        DelayedLoadingIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(text = stringResource(R.string.data_clear_cache))
                }
            }
        }
    }

    if (showClearConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.data_clear_cache),
            text = stringResource(R.string.data_clear_cache_confirm),
            confirmLabel = stringResource(R.string.data_clear_cache),
            destructive = true,
            onConfirm = {
                onClearCache()
                showClearConfirm = false
            },
            onDismiss = { showClearConfirm = false },
        )
    }
}

private data class FolderDraft(
    val id: Int? = null,
    val name: String = "",
    val icon: String = "",
    val colorId: Int = 0,
    val isShareable: Boolean = false,
    val pinnedChatIds: Set<Long> = emptySet(),
    val includedChatIds: Set<Long> = emptySet(),
    val excludedChatIds: Set<Long> = emptySet(),
    val excludeMuted: Boolean = false,
    val excludeRead: Boolean = false,
    val excludeArchived: Boolean = false,
    val includeContacts: Boolean = false,
    val includeNonContacts: Boolean = false,
    val includeBots: Boolean = false,
    val includeGroups: Boolean = false,
    val includeChannels: Boolean = false,
) {
    fun toTdFolder(): TdApi.ChatFolder {
        return TdApi.ChatFolder(
            TdApi.ChatFolderName(
                TdApi.FormattedText(name.trim(), emptyArray<TdApi.TextEntity>()),
                false,
            ),
            TdApi.ChatFolderIcon(ChatFolderIcons.nameFor(icon) ?: ""),
            colorId,
            isShareable,
            pinnedChatIds.toLongArray(),
            includedChatIds.toLongArray(),
            excludedChatIds.toLongArray(),
            excludeMuted,
            excludeRead,
            excludeArchived,
            includeContacts,
            includeNonContacts,
            includeBots,
            includeGroups,
            includeChannels,
        )
    }
}

private fun TdApi.ChatFolder.toDraft(id: Int?): FolderDraft {
    return FolderDraft(
        id = id,
        name = name?.text?.text.orEmpty(),
        icon = icon?.name.orEmpty(),
        colorId = colorId,
        isShareable = isShareable,
        pinnedChatIds = pinnedChatIds?.toSet().orEmpty(),
        includedChatIds = includedChatIds?.toSet().orEmpty(),
        excludedChatIds = excludedChatIds?.toSet().orEmpty(),
        excludeMuted = excludeMuted,
        excludeRead = excludeRead,
        excludeArchived = excludeArchived,
        includeContacts = includeContacts,
        includeNonContacts = includeNonContacts,
        includeBots = includeBots,
        includeGroups = includeGroups,
        includeChannels = includeChannels,
    )
}

private enum class FolderPicker(val titleRes: Int) {
    Included(R.string.chats_folder_included_chats),
    Excluded(R.string.chats_folder_excluded_chats),
    Pinned(R.string.chats_folder_pinned_chats),
}

@Composable
private fun ChatsSettingsScreen(
    service: TdlibService,
    rememberScrollPosition: Boolean,
    onRememberScrollPositionChange: (Boolean) -> Unit,
    deleteForEveryoneByDefault: Boolean = false,
    onDeleteForEveryoneByDefaultChange: (Boolean) -> Unit = {},
    hiddenFolderIds: Set<Int> = emptySet(),
    onHiddenFolderIdsChange: (Set<Int>) -> Unit = {},
    initialFolderId: Int? = null,
    initialAddChats: Boolean = false,
    onInitialHandled: () -> Unit = {},
    onBack: () -> Unit,
) {
    val folders by service.chatFolders.collectAsState()
    val mainChatListPosition by service.mainChatListPosition.collectAsState()
    val chats by service.chats.collectAsState()
    val archivedChats by service.archivedChats.collectAsState()
    val busy by service.settingsBusy.collectAsState()
    val pickerChats = remember(chats, archivedChats) {
        (chats + archivedChats).distinctBy { it.id }
    }
    var draft by remember { mutableStateOf<FolderDraft?>(null) }
    var loadingFolder by remember { mutableStateOf(false) }
    var openIncludedPicker by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<ChatFolderSummary?>(null) }

    LaunchedEffect(Unit) {
        service.loadArchivedChats()
    }

    fun closeEditor() {
        draft = null
        loadingFolder = false
        openIncludedPicker = false
    }

    fun openEditor(folder: ChatFolderSummary, addChats: Boolean = false) {
        draft = FolderDraft(
            id = folder.id,
            name = folder.title,
            icon = folder.icon,
        )
        openIncludedPicker = addChats
        loadingFolder = true
        service.loadChatFolder(folder.id) { full ->
            if (draft?.id == folder.id) {
                loadingFolder = false
                draft = full?.toDraft(folder.id)
            }
        }
    }

    LaunchedEffect(initialFolderId, folders) {
        val target = initialFolderId ?: return@LaunchedEffect
        if (folders.isEmpty()) {
            return@LaunchedEffect
        }
        val folder = folders.firstOrNull { it.id == target }
        if (folder != null) {
            openEditor(folder, addChats = initialAddChats)
        }
        onInitialHandled()
    }

    BackHandler(enabled = draft != null) {
        closeEditor()
    }

    val currentDraft = draft
    if (currentDraft != null) {
        if (loadingFolder) {
            Column(modifier = Modifier.fillMaxSize()) {
                DetailHeader(
                    title = stringResource(R.string.chats_folder_edit),
                    onBack = ::closeEditor,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    DelayedLoadingIndicator(modifier = Modifier.size(36.dp))
                }
            }
        } else {
            FolderEditorScreen(
                draft = currentDraft,
                chats = pickerChats,
                busy = busy,
                onDraftChange = { draft = it },
                onBack = ::closeEditor,
                onSave = { edited ->
                    service.saveChatFolder(edited.id, edited.toTdFolder()) {
                        closeEditor()
                    }
                },
                onDelete = if (currentDraft.id != null) {
                    { deleteTarget = folders.firstOrNull { it.id == currentDraft.id } }
                } else {
                    null
                },
                openIncludedPicker = openIncludedPicker,
                onIncludedPickerOpened = { openIncludedPicker = false },
            )
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        DetailHeader(
            title = stringResource(R.string.chats_settings_title),
            onBack = onBack,
        )
        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                Text(
                    text = stringResource(R.string.chats_settings_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                )
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
            }
            item {
                ListItem(
                    headlineContent = {
                        Text(text = stringResource(R.string.chats_remember_position))
                    },
                    supportingContent = {
                        Text(text = stringResource(R.string.chats_remember_position_description))
                    },
                    trailingContent = {
                        Switch(
                            checked = rememberScrollPosition,
                            onCheckedChange = onRememberScrollPositionChange,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        onRememberScrollPositionChange(!rememberScrollPosition)
                    },
                )
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
            }
            item {
                ListItem(
                    headlineContent = {
                        Text(text = stringResource(R.string.chats_delete_everyone_default))
                    },
                    supportingContent = {
                        Text(
                            text = stringResource(
                                R.string.chats_delete_everyone_default_description,
                            ),
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = deleteForEveryoneByDefault,
                            onCheckedChange = onDeleteForEveryoneByDefaultChange,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        onDeleteForEveryoneByDefaultChange(!deleteForEveryoneByDefault)
                    },
                )
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
            }
            item {
                FolderSectionTitle(stringResource(R.string.chats_folder_section))
            }
            items(folders, key = { it.id }) { folder ->
                val index = folders.indexOf(folder)
                FolderRow(
                    folder = folder,
                    canMoveUp = index > 0,
                    canMoveDown = index in 0 until folders.lastIndex,
                    onClick = { openEditor(folder) },
                    onMove = { delta ->
                        val target = (index + delta).coerceIn(0, folders.lastIndex)
                        if (target != index) {
                            val ids = folders.map { it.id }.toMutableList()
                            ids.removeAt(index)
                            ids.add(target, folder.id)
                            service.reorderChatFolders(ids, mainChatListPosition)
                        }
                    },
                )
            }
            item {
                ListItem(
                    headlineContent = {
                        Text(text = stringResource(R.string.chats_folder_add))
                    },
                    leadingContent = {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        draft = FolderDraft()
                    },
                )
            }
            val hiddenFolders = folders.filter { it.id in hiddenFolderIds }
            if (hiddenFolders.isNotEmpty()) {
                item {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
                }
                item {
                    FolderSectionTitle(stringResource(R.string.chats_folder_hidden))
                }
                items(hiddenFolders, key = { "hidden-${it.id}" }) { folder ->
                    ListItem(
                        headlineContent = {
                            Text(
                                text = folder.title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        supportingContent = {
                            Text(text = stringResource(R.string.chats_folder_hidden))
                        },
                        leadingContent = {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                ChatFolderIcon(
                                    name = folder.icon,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        },
                        trailingContent = {
                            TextButton(
                                onClick = {
                                    onHiddenFolderIdsChange(hiddenFolderIds - folder.id)
                                },
                            ) {
                                Text(text = stringResource(R.string.chats_folder_show_in_list))
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                }
            }
        }
    }

    deleteTarget?.let { target ->
        ConfirmDialog(
            title = stringResource(R.string.chats_folder_delete),
            text = stringResource(R.string.chats_folder_delete_confirm, target.title),
            confirmLabel = stringResource(R.string.chats_folder_delete),
            destructive = true,
            onConfirm = {
                service.deleteChatFolder(target.id)
                deleteTarget = null
                closeEditor()
            },
            onDismiss = { deleteTarget = null },
        )
    }
}

@Composable
private fun FolderRow(
    folder: ChatFolderSummary,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onMove: (Int) -> Unit,
) {
    ListItem(
        headlineContent = {
            Text(text = folder.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        supportingContent = {
            if (folder.isShareable) {
                Text(text = stringResource(R.string.chats_folder_shareable))
            }
        },
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                ChatFolderIcon(name = folder.icon, modifier = Modifier.size(22.dp))
            }
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(enabled = canMoveUp, onClick = { onMove(-1) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.chats_folder_move_up),
                        modifier = Modifier.rotate(90f),
                    )
                }
                IconButton(enabled = canMoveDown, onClick = { onMove(1) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.chats_folder_move_down),
                        modifier = Modifier.rotate(-90f),
                    )
                }
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                )
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
private fun FolderEditorScreen(
    draft: FolderDraft,
    chats: List<ChatSummary>,
    busy: Boolean,
    onDraftChange: (FolderDraft) -> Unit,
    onBack: () -> Unit,
    onSave: (FolderDraft) -> Unit,
    onDelete: (() -> Unit)?,
    openIncludedPicker: Boolean = false,
    onIncludedPickerOpened: () -> Unit = {},
) {
    var picker by remember { mutableStateOf<FolderPicker?>(null) }
    var iconPicker by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf(false) }
    var iconError by remember { mutableStateOf(false) }

    LaunchedEffect(openIncludedPicker) {
        if (openIncludedPicker) {
            picker = FolderPicker.Included
            onIncludedPickerOpened()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        DetailHeader(
            title = stringResource(
                if (draft.id == null) R.string.chats_folder_new else R.string.chats_folder_edit,
            ),
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item {
                ExpressiveTextField(
                    value = draft.name,
                    onValueChange = {
                        nameError = false
                        onDraftChange(draft.copy(name = it))
                    },
                    label = { Text(text = stringResource(R.string.chats_folder_name)) },
                    singleLine = true,
                    isError = nameError,
                    supportingText = {
                        if (nameError) {
                            Text(text = stringResource(R.string.chats_folder_name_required))
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
            item {
                ListItem(
                    headlineContent = {
                        Text(text = stringResource(R.string.chats_folder_icon))
                    },
                    supportingContent = {
                        Text(
                            text = if (draft.icon.isBlank()) {
                                stringResource(R.string.chats_folder_default_icon)
                            } else {
                                ChatFolderIcons.emojiFor(draft.icon).ifBlank { draft.icon }
                            },
                        )
                    },
                    leadingContent = {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            ChatFolderIcon(name = draft.icon, modifier = Modifier.size(22.dp))
                        }
                    },
                    trailingContent = {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_right),
                            contentDescription = null,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        iconError = false
                        iconPicker = true
                    },
                )
            }
            item {
                FolderSectionTitle(stringResource(R.string.chats_folder_include))
            }
            item {
                FolderToggleRow(
                    titleRes = R.string.chats_folder_contacts,
                    checked = draft.includeContacts,
                    onCheckedChange = { onDraftChange(draft.copy(includeContacts = it)) },
                )
            }
            item {
                FolderToggleRow(
                    titleRes = R.string.chats_folder_non_contacts,
                    checked = draft.includeNonContacts,
                    onCheckedChange = { onDraftChange(draft.copy(includeNonContacts = it)) },
                )
            }
            item {
                FolderToggleRow(
                    titleRes = R.string.chats_folder_groups,
                    checked = draft.includeGroups,
                    onCheckedChange = { onDraftChange(draft.copy(includeGroups = it)) },
                )
            }
            item {
                FolderToggleRow(
                    titleRes = R.string.chats_folder_channels,
                    checked = draft.includeChannels,
                    onCheckedChange = { onDraftChange(draft.copy(includeChannels = it)) },
                )
            }
            item {
                FolderToggleRow(
                    titleRes = R.string.chats_folder_bots,
                    checked = draft.includeBots,
                    onCheckedChange = { onDraftChange(draft.copy(includeBots = it)) },
                )
            }
            item {
                FolderPickerRow(
                    titleRes = R.string.chats_folder_included_chats,
                    count = draft.includedChatIds.size,
                    onClick = { picker = FolderPicker.Included },
                )
            }
            item {
                FolderSectionTitle(stringResource(R.string.chats_folder_exclude))
            }
            item {
                FolderToggleRow(
                    titleRes = R.string.chats_folder_exclude_muted,
                    checked = draft.excludeMuted,
                    onCheckedChange = { onDraftChange(draft.copy(excludeMuted = it)) },
                )
            }
            item {
                FolderToggleRow(
                    titleRes = R.string.chats_folder_exclude_read,
                    checked = draft.excludeRead,
                    onCheckedChange = { onDraftChange(draft.copy(excludeRead = it)) },
                )
            }
            item {
                FolderToggleRow(
                    titleRes = R.string.chats_folder_exclude_archived,
                    checked = draft.excludeArchived,
                    onCheckedChange = { onDraftChange(draft.copy(excludeArchived = it)) },
                )
            }
            item {
                FolderPickerRow(
                    titleRes = R.string.chats_folder_excluded_chats,
                    count = draft.excludedChatIds.size,
                    onClick = { picker = FolderPicker.Excluded },
                )
            }
            item {
                FolderSectionTitle(stringResource(R.string.chats_folder_pinned))
            }
            item {
                FolderPickerRow(
                    titleRes = R.string.chats_folder_pinned_chats,
                    count = draft.pinnedChatIds.size,
                    onClick = { picker = FolderPicker.Pinned },
                )
            }
            item {
                Button(
                    onClick = {
                        val iconValid = ChatFolderIcons.nameFor(draft.icon) != null
                        nameError = draft.name.isBlank()
                        iconError = !iconValid
                        if (!nameError && iconValid) {
                            onSave(draft)
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                ) {
                    Text(text = stringResource(R.string.action_save))
                }
            }
            if (onDelete != null) {
                item {
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.chats_folder_delete),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }

    val currentPicker = picker
    if (currentPicker != null) {
        val selected = when (currentPicker) {
            FolderPicker.Included -> draft.includedChatIds
            FolderPicker.Excluded -> draft.excludedChatIds
            FolderPicker.Pinned -> draft.pinnedChatIds
        }
        ChatPickerDialog(
            title = stringResource(currentPicker.titleRes),
            chats = chats,
            selected = selected,
            onDismiss = { picker = null },
            onConfirm = { ids ->
                val updated = when (currentPicker) {
                    FolderPicker.Included -> draft.copy(includedChatIds = ids)
                    FolderPicker.Excluded -> draft.copy(excludedChatIds = ids)
                    FolderPicker.Pinned -> draft.copy(pinnedChatIds = ids)
                }
                onDraftChange(updated)
                picker = null
            },
        )
    }

    if (iconPicker) {
        AppSheet(onDismissRequest = { iconPicker = false }) {
            SheetHeader(
                title = stringResource(R.string.chats_folder_choose_icon),
                iconRes = R.drawable.ic_folder_all,
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
            Box(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(48.dp),
                    modifier = Modifier.height(300.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    item(key = "default") {
                        FolderIconOption(
                            name = "",
                            selected = draft.icon.isBlank(),
                            onClick = {
                                onDraftChange(draft.copy(icon = ""))
                                iconPicker = false
                            },
                        )
                    }
                    ChatFolderIcons.entries.forEach { (name, _) ->
                        item(key = name) {
                            FolderIconOption(
                                name = name,
                                selected = draft.icon == name,
                                onClick = {
                                    onDraftChange(draft.copy(icon = name))
                                    iconPicker = false
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderIconOption(
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    Color.Transparent
                },
            )
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (name.isBlank()) {
            Text(
                text = "📁",
                style = MaterialTheme.typography.titleMediumEmphasized,
            )
        } else {
            ChatFolderIcon(name = name, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun FolderSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmallEmphasized,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp),
    )
}

@Composable
private fun FolderToggleRow(
    titleRes: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    ListItem(
        headlineContent = { Text(text = stringResource(titleRes)) },
        trailingContent = {
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable { onCheckedChange(!checked) },
    )
}

@Composable
private fun FolderPickerRow(
    titleRes: Int,
    count: Int,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(text = stringResource(titleRes)) },
        supportingContent = {
            Text(
                text = if (count == 0) {
                    stringResource(R.string.chats_folder_none)
                } else {
                    pluralStringResource(R.plurals.chats_folder_selected_count, count, count)
                },
            )
        },
        trailingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
private fun ChatPickerDialog(
    title: String,
    chats: List<ChatSummary>,
    selected: Set<Long>,
    onDismiss: () -> Unit,
    onConfirm: (Set<Long>) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selection by remember(selected) { mutableStateOf(selected) }
    val filtered = remember(chats, query) {
        if (query.isBlank()) {
            chats
        } else {
            chats.filter { it.title.contains(query, ignoreCase = true) }
        }
    }
    AppSheet(onDismissRequest = onDismiss) {
        SheetHeader(
            title = title,
            iconRes = R.drawable.ic_folder_all,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            ExpressiveSearchField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(text = stringResource(R.string.chats_folder_search)) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                    )
                },
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                if (filtered.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.chats_folder_no_results),
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(filtered, key = { it.id }) { chat ->
                    val checked = chat.id in selection
                    ListItem(
                        headlineContent = {
                            Text(
                                text = chat.title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        trailingContent = {
                            Checkbox(checked = checked, onCheckedChange = null)
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable {
                            selection = if (checked) {
                                selection - chat.id
                            } else {
                                selection + chat.id
                            }
                        },
                    )
                }
            }
        }
        SheetActions(
            confirmLabelRes = R.string.action_save,
            onConfirm = { onConfirm(selection) },
            cancelLabelRes = R.string.action_cancel,
            onCancel = onDismiss,
        )
    }
}

private fun shareCrashLog(context: Context, file: File) {
    if (!file.exists() || file.length() == 0L) {
        return
    }
    val uri = runCatching {
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.files",
            file,
        )
    }.getOrNull() ?: return
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, runCatching { file.readText() }.getOrDefault(""))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
        Intent.createChooser(intent, context.getString(R.string.data_crash_log_share)),
    )
}

@Composable
private fun NotificationsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val enabled = manager.areNotificationsEnabled()
    val preferences = remember(context) { AppPreferences(context) }
    var backgroundSyncEnabled by remember {
        mutableStateOf(preferences.backgroundSyncEnabled)
    }
    var notificationsEnabled by remember {
        mutableStateOf(preferences.notificationsEnabled)
    }
    var notificationPreviews by remember {
        mutableStateOf(preferences.notificationPreviews)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        DetailHeader(
            title = stringResource(R.string.notifications_title),
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(
                        color = if (enabled) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialShapes.Cookie9Sided.toShape(),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_notifications),
                    contentDescription = null,
                    tint = if (enabled) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(34.dp),
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(
                    if (enabled) R.string.notifications_enabled else R.string.notifications_disabled,
                ),
                style = MaterialTheme.typography.titleMediumEmphasized,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.notifications_system_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(onClick = { openNotificationSettings(context) }) {
                Text(text = stringResource(R.string.settings_open_system_settings))
            }
            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            NotificationOptionRow(
                title = stringResource(R.string.notifications_master),
                description = stringResource(R.string.notifications_master_description),
                checked = notificationsEnabled,
                onCheckedChange = { checked ->
                    preferences.notificationsEnabled = checked
                    notificationsEnabled = checked
                },
            )
            Spacer(modifier = Modifier.height(8.dp))
            NotificationOptionRow(
                title = stringResource(R.string.notifications_preview),
                description = stringResource(R.string.notifications_preview_description),
                checked = notificationPreviews,
                onCheckedChange = { checked ->
                    preferences.notificationPreviews = checked
                    notificationPreviews = checked
                },
            )
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            NotificationOptionRow(
                title = stringResource(R.string.notifications_background_sync),
                description = stringResource(R.string.notifications_background_sync_description),
                checked = backgroundSyncEnabled,
                onCheckedChange = { checked ->
                    preferences.backgroundSyncEnabled = checked
                    backgroundSyncEnabled = checked
                    if (checked) {
                        NotificationSyncService.start(context)
                    } else {
                        NotificationSyncService.stop(context)
                    }
                },
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.notifications_per_chat_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun NotificationOptionRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMediumEmphasized,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun openNotificationSettings(context: Context) {
    runCatching {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        context.startActivity(intent)
    }
}

@Composable
private fun PrivacyScreen(
    twoStepEnabled: Boolean?,
    twoStepState: TwoStepState?,
    privacyRules: Map<PrivacySetting, PrivacyAudience>,
    privacyLoading: Boolean,
    privacyUpdating: PrivacySetting?,
    onPrivacyChange: (PrivacySetting, PrivacyAudience) -> Unit,
    onSavePassword: (String, String, String, () -> Unit, (String) -> Unit) -> Unit,
    onRemovePassword: (String, () -> Unit, (String) -> Unit) -> Unit,
    sessionsCount: Int,
    hidePhoneNumbers: Boolean,
    onHidePhoneNumbersChange: (Boolean) -> Unit,
    hideNameInDrawer: Boolean,
    onHideNameInDrawerChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onOpenSessions: () -> Unit,
    busy: Boolean = false,
    blockedUsers: List<GlobalContactResult> = emptyList(),
    blockedUsersLoading: Boolean = false,
    onLoadBlockedUsers: () -> Unit = {},
    onUnblockUser: (Long) -> Unit = {},
) {
    var showBlockedUsers by remember { mutableStateOf(false) }
    var audienceSetting by remember { mutableStateOf<PrivacySetting?>(null) }
    var showTwoStep by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val preferences = remember(context) { AppPreferences(context) }
    var appLockEnabled by remember { mutableStateOf(preferences.appLockEnabled) }
    var showAppLockSetup by remember { mutableStateOf(false) }
    var showAppLockDisable by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize()) {
        DetailHeader(
            title = stringResource(R.string.privacy_title),
            onBack = onBack,
        )
        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                Text(
                    text = stringResource(R.string.privacy_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.privacy_settings_title),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        modifier = Modifier.weight(1f),
                    )
                    if (privacyLoading) {
                        DelayedLoadingIndicator(modifier = Modifier.size(18.dp))
                    }
                }
            }
            items(PrivacySetting.entries, key = { it.name }) { setting ->
                val audience = privacyRules[setting]
                SettingsRow(
                    titleRes = setting.titleRes(),
                    iconRes = setting.iconRes(),
                    trailingText = if (audience != null) {
                        privacyAudienceLabel(audience)
                    } else {
                        null
                    },
                    onClick = { audienceSetting = setting },
                )
                HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
            }
            item {
                ListItem(
                    headlineContent = {
                        Text(text = stringResource(R.string.privacy_hide_phone_numbers))
                    },
                    supportingContent = {
                        Text(text = stringResource(R.string.privacy_hide_phone_numbers_description))
                    },
                    leadingContent = {
                        SettingsIconBadge(iconRes = R.drawable.ic_visibility_off)
                    },
                    trailingContent = {
                        Switch(
                            checked = hidePhoneNumbers,
                            onCheckedChange = onHidePhoneNumbersChange,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
                HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
            }
            item {
                ListItem(
                    headlineContent = {
                        Text(text = stringResource(R.string.privacy_hide_name_in_drawer))
                    },
                    supportingContent = {
                        Text(text = stringResource(R.string.privacy_hide_name_in_drawer_description))
                    },
                    leadingContent = {
                        SettingsIconBadge(iconRes = R.drawable.ic_person)
                    },
                    trailingContent = {
                        Switch(
                            checked = hideNameInDrawer,
                            onCheckedChange = onHideNameInDrawerChange,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
                HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
            }
            item {
                ListItem(
                    headlineContent = {
                        Text(text = stringResource(R.string.app_lock_title))
                    },
                    supportingContent = {
                        Text(text = stringResource(R.string.app_lock_description))
                    },
                    leadingContent = {
                        SettingsIconBadge(iconRes = R.drawable.ic_lock)
                    },
                    trailingContent = {
                        Switch(
                            checked = appLockEnabled,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    showAppLockSetup = true
                                } else {
                                    showAppLockDisable = true
                                }
                            },
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        if (appLockEnabled) {
                            showAppLockDisable = true
                        } else {
                            showAppLockSetup = true
                        }
                    },
                )
                HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
            }
            item {
                SettingsRow(
                    titleRes = R.string.privacy_active_sessions,
                    iconRes = R.drawable.ic_devices,
                    trailingText = sessionsCount.takeIf { it > 0 }?.toString(),
                    onClick = onOpenSessions,
                )
                HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
            }
            item {
                ListItem(
                    headlineContent = {
                        Text(text = stringResource(R.string.privacy_blocked_users))
                    },
                    supportingContent = if (blockedUsers.isNotEmpty()) {
                        { Text(text = blockedUsers.size.toString()) }
                    } else {
                        null
                    },
                    leadingContent = {
                        SettingsIconBadge(iconRes = R.drawable.ic_block)
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        showBlockedUsers = true
                        onLoadBlockedUsers()
                    },
                )
                HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
            }
            item {
                ListItem(
                    headlineContent = { Text(text = stringResource(R.string.privacy_two_step)) },
                    supportingContent = {
                        Text(
                            text = stringResource(
                                when (twoStepEnabled) {
                                    true -> R.string.privacy_two_step_on
                                    false -> R.string.privacy_two_step_off
                                    null -> R.string.privacy_two_step_unknown
                                },
                            ),
                        )
                    },
                    leadingContent = {
                        SettingsIconBadge(iconRes = R.drawable.ic_lock)
                    },
                    trailingContent = {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_right),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { showTwoStep = true },
                )
            }
        }
    }

    if (showBlockedUsers) {
        AppSheet(onDismissRequest = { showBlockedUsers = false }) {
            SheetHeader(
                title = stringResource(R.string.privacy_blocked_title),
                iconRes = R.drawable.ic_block,
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
            when {
                blockedUsersLoading -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    DelayedLoadingIndicator(modifier = Modifier.size(24.dp))
                }
                blockedUsers.isEmpty() -> Text(
                    text = stringResource(R.string.privacy_blocked_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp),
                )
                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                        items(blockedUsers, key = { it.userId }) { user ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = user.displayName,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                TextButton(
                                    onClick = {
                                        onUnblockUser(user.userId)
                                        Toast.makeText(
                                            context,
                                            R.string.privacy_blocked_unblocked,
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    },
                                ) {
                                    Text(text = stringResource(R.string.chat_unblock))
                                }
                            }
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    audienceSetting?.let { setting ->
        PrivacyAudienceDialog(
            setting = setting,
            current = privacyRules[setting],
            updating = privacyUpdating == setting,
            onDismiss = { audienceSetting = null },
            onSelect = { audience ->
                onPrivacyChange(setting, audience)
                audienceSetting = null
            },
        )
    }

    if (showTwoStep) {
        TwoStepDialog(
            state = twoStepState,
            busy = busy,
            onDismiss = { showTwoStep = false },
            onSave = onSavePassword,
            onRemove = onRemovePassword,
        )
    }

    if (showAppLockSetup) {
        SetAppLockPinDialog(
            onDismiss = { showAppLockSetup = false },
            onSave = { pin ->
                preferences.setAppLockPin(pin)
                appLockEnabled = true
                showAppLockSetup = false
            },
        )
    }

    if (showAppLockDisable) {
        VerifyAppLockPinDialog(
            preferences = preferences,
            onDismiss = { showAppLockDisable = false },
            onVerified = {
                preferences.appLockEnabled = false
                appLockEnabled = false
                showAppLockDisable = false
            },
        )
    }
}

@Composable
private fun SetAppLockPinDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    val mismatch = stringResource(R.string.app_lock_pin_mismatch)
    val minLength = stringResource(R.string.app_lock_pin_min_length)
    val error = when {
        pin.isNotEmpty() && pin.length < 4 -> minLength
        confirm.isNotEmpty() && pin != confirm -> mismatch
        else -> null
    }
    val canSave = pin.length >= 4 && pin == confirm
    AppSheet(onDismissRequest = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.app_lock_set_title),
            iconRes = R.drawable.ic_lock,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            ExpressiveTextField(
                value = pin,
                onValueChange = { pin = it.filter(Char::isDigit).take(12) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(R.string.app_lock_new_pin)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            )
            Spacer(modifier = Modifier.height(8.dp))
            ExpressiveTextField(
                value = confirm,
                onValueChange = { confirm = it.filter(Char::isDigit).take(12) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(R.string.app_lock_confirm_pin)) },
                singleLine = true,
                isError = error != null,
                supportingText = error?.let { message -> { Text(text = message) } },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            )
        }
        SheetActions(
            confirmLabelRes = R.string.app_lock_save,
            confirmEnabled = canSave,
            onConfirm = { onSave(pin) },
            cancelLabelRes = R.string.action_cancel,
            onCancel = onDismiss,
        )
    }
}

@Composable
private fun VerifyAppLockPinDialog(
    preferences: AppPreferences,
    onDismiss: () -> Unit,
    onVerified: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val wrongPin = stringResource(R.string.app_lock_wrong_pin)
    AppSheet(onDismissRequest = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.app_lock_disable_title),
            iconRes = R.drawable.ic_lock,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        Box(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            ExpressiveTextField(
                value = pin,
                onValueChange = {
                    pin = it.filter(Char::isDigit).take(12)
                    error = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(R.string.app_lock_current_pin)) },
                singleLine = true,
                isError = error,
                supportingText = if (error) {
                    { Text(text = wrongPin) }
                } else {
                    null
                },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            )
        }
        SheetActions(
            confirmLabelRes = R.string.app_lock_disable,
            confirmEnabled = pin.length >= 4,
            confirmDestructive = true,
            onConfirm = {
                if (preferences.verifyAppLockPin(pin)) {
                    onVerified()
                } else {
                    error = true
                }
            },
            cancelLabelRes = R.string.action_cancel,
            onCancel = onDismiss,
        )
    }
}

@Composable
private fun PrivacyAudienceDialog(
    setting: PrivacySetting,
    current: PrivacyAudience?,
    updating: Boolean,
    onDismiss: () -> Unit,
    onSelect: (PrivacyAudience) -> Unit,
) {
    AppSheet(onDismissRequest = { if (!updating) onDismiss() }) {
        SheetHeader(
            title = stringResource(setting.titleRes()),
            iconRes = setting.iconRes(),
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            listOf(
                PrivacyAudience.Everybody,
                PrivacyAudience.Contacts,
                PrivacyAudience.Nobody,
            ).forEach { audience ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable(enabled = !updating) { onSelect(audience) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = current == audience,
                        onClick = { if (!updating) onSelect(audience) },
                        enabled = !updating,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = privacyAudienceLabel(audience))
                }
            }
            if (current == PrivacyAudience.Custom) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.privacy_audience_custom),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
            if (updating) {
                Spacer(modifier = Modifier.height(8.dp))
                DelayedLoadingIndicator(modifier = Modifier.size(20.dp))
            }
        }
        SheetActionItem(
            label = stringResource(R.string.action_cancel),
            iconRes = R.drawable.ic_close,
            enabled = !updating,
            onClick = onDismiss,
        )
    }
}

@Composable
private fun TwoStepDialog(
    state: TwoStepState?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, () -> Unit, (String) -> Unit) -> Unit,
    onRemove: (String, () -> Unit, (String) -> Unit) -> Unit,
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val hasPassword = state?.hasPassword == true
    val currentRequired = stringResource(R.string.privacy_two_step_current_required)
    val newRequired = stringResource(R.string.privacy_two_step_new_required)

    fun save() {
        error = null
        if (hasPassword && currentPassword.isBlank()) {
            error = currentRequired
            return
        }
        if (newPassword.length < 4) {
            error = newRequired
            return
        }
        onSave(
            currentPassword,
            newPassword,
            hint.ifBlank { state?.hint.orEmpty() },
            { onDismiss() },
            { message -> error = message },
        )
    }

    fun remove() {
        error = null
        if (currentPassword.isBlank()) {
            error = currentRequired
            return
        }
        onRemove(
            currentPassword,
            { onDismiss() },
            { message -> error = message },
        )
    }

    AppSheet(onDismissRequest = { if (!busy) onDismiss() }) {
        SheetHeader(
            title = stringResource(R.string.privacy_two_step),
            iconRes = R.drawable.ic_lock,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.privacy_two_step_dialog_text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state?.hint?.takeIf { it.isNotBlank() }?.let { existingHint ->
                Text(
                    text = stringResource(
                        R.string.privacy_two_step_existing_hint,
                        existingHint,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (hasPassword) {
                ExpressiveTextField(
                    value = currentPassword,
                    onValueChange = {
                        currentPassword = it
                        error = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text(text = stringResource(R.string.privacy_two_step_current))
                    },
                    singleLine = true,
                    enabled = !busy,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
            }
            ExpressiveTextField(
                value = newPassword,
                onValueChange = {
                    newPassword = it
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(R.string.privacy_two_step_new)) },
                singleLine = true,
                enabled = !busy,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            )
            ExpressiveTextField(
                value = hint,
                onValueChange = {
                    hint = it
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(R.string.privacy_two_step_new_hint)) },
                singleLine = true,
                enabled = !busy,
            )
            error?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (hasPassword) {
                TextButton(
                    onClick = { remove() },
                    enabled = !busy,
                ) {
                    Text(
                        text = stringResource(R.string.privacy_two_step_turn_off),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            TextButton(onClick = onDismiss, enabled = !busy) {
                Text(text = stringResource(R.string.action_cancel))
            }
            TextButton(
                onClick = { save() },
                enabled = !busy,
            ) {
                if (busy) {
                    DelayedLoadingIndicator(modifier = Modifier.size(18.dp))
                } else {
                    Text(text = stringResource(R.string.privacy_two_step_save))
                }
            }
        }
    }
}

private fun PrivacySetting.titleRes(): Int = when (this) {
    PrivacySetting.LastSeen -> R.string.privacy_last_seen
    PrivacySetting.ProfilePhoto -> R.string.privacy_profile_photo
    PrivacySetting.PhoneNumber -> R.string.privacy_phone_number
    PrivacySetting.Invites -> R.string.privacy_invites
    PrivacySetting.FindingByPhoneNumber -> R.string.privacy_finding
}

private fun PrivacySetting.iconRes(): Int = when (this) {
    PrivacySetting.LastSeen -> R.drawable.ic_visibility
    PrivacySetting.ProfilePhoto -> R.drawable.ic_person
    PrivacySetting.PhoneNumber -> R.drawable.ic_call
    PrivacySetting.Invites -> R.drawable.ic_person_add
    PrivacySetting.FindingByPhoneNumber -> R.drawable.ic_search
}

@Composable
private fun privacyAudienceLabel(audience: PrivacyAudience): String = stringResource(
    when (audience) {
        PrivacyAudience.Everybody -> R.string.privacy_audience_everybody
        PrivacyAudience.Contacts -> R.string.privacy_audience_contacts
        PrivacyAudience.Nobody -> R.string.privacy_audience_nobody
        PrivacyAudience.Custom -> R.string.privacy_audience_custom
    },
)

@Composable
private fun CustomizationScreen(
    headerTitleMode: HeaderTitleMode,
    customHeaderText: String,
    onHeaderTitleModeChange: (HeaderTitleMode) -> Unit,
    onCustomHeaderTextChange: (String) -> Unit,
    onBack: () -> Unit,
) {
    var customText by remember(customHeaderText) { mutableStateOf(customHeaderText) }
    Column(modifier = Modifier.fillMaxSize()) {
        DetailHeader(
            title = stringResource(R.string.customization_title),
            onBack = onBack,
        )
        Text(
            text = stringResource(R.string.customization_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        )
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(HeaderTitleMode.entries) { mode ->
                ThemeOption(
                    titleRes = when (mode) {
                        HeaderTitleMode.Brand -> R.string.customization_header_brand
                        HeaderTitleMode.FirstName -> R.string.customization_header_first_name
                        HeaderTitleMode.Username -> R.string.customization_header_username
                        HeaderTitleMode.FullName -> R.string.customization_header_full_name
                        HeaderTitleMode.SectionOnly -> R.string.customization_header_section_only
                        HeaderTitleMode.Custom -> R.string.customization_header_custom
                    },
                    selected = headerTitleMode == mode,
                    onClick = { onHeaderTitleModeChange(mode) },
                )
            }
            if (headerTitleMode == HeaderTitleMode.Custom) {
                item {
                    ExpressiveTextField(
                        value = customText,
                        onValueChange = {
                            customText = it
                            onCustomHeaderTextChange(it)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        label = { Text(text = stringResource(R.string.customization_header_text_label)) },
                        placeholder = { Text(text = stringResource(R.string.customization_header_text_hint)) },
                        singleLine = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun CopyFormatScreen(
    currentUserName: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val preferences = remember(context) { AppPreferences(context) }
    var format by remember { mutableStateOf(preferences.copyFormat) }
    var template by remember { mutableStateOf(preferences.copyTemplate) }
    val timestamp = remember { (System.currentTimeMillis() / 1000L).toInt() }
    val sampleMessages = remember(timestamp, currentUserName, context) {
        copyFormatSampleMessages(
            context = context,
            currentUserName = currentUserName,
            timestamp = timestamp,
        )
    }
    val previewChatTitle = stringResource(R.string.copy_format_preview)
    val preview = MessageCopyFormatter.format(
        context = context,
        messages = sampleMessages,
        format = format,
        customTemplate = template,
        currentUserName = currentUserName,
        chatTitle = previewChatTitle,
    )
    Column(modifier = Modifier.fillMaxSize()) {
        DetailHeader(
            title = stringResource(R.string.copy_format_title),
            onBack = onBack,
        )
        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                Text(
                    text = stringResource(R.string.copy_format_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                )
            }
            items(CopyFormat.entries) { option ->
                CopyFormatOption(
                    titleRes = copyFormatTitleRes(option),
                    descriptionRes = copyFormatDescriptionRes(option),
                    selected = format == option,
                    onClick = {
                        format = option
                        preferences.copyFormat = option
                    },
                )
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            }
            item {
                Text(
                    text = stringResource(R.string.copy_format_preview),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = preview.ifBlank { "—" },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
            if (format == CopyFormat.Custom) {
                item {
                    ExpressiveTextField(
                        value = template,
                        onValueChange = {
                            template = it
                            preferences.copyTemplate = it
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        label = {
                            Text(text = stringResource(R.string.copy_format_template_label))
                        },
                        placeholder = {
                            Text(text = stringResource(R.string.copy_format_template_hint))
                        },
                        supportingText = {
                            Text(text = stringResource(R.string.copy_format_placeholders))
                        },
                        minLines = 4,
                    )
                }
                item {
                    TextButton(
                        onClick = {
                            template = CopyStyles.CUSTOM_DEFAULT
                            preferences.copyTemplate = template
                        },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    ) {
                        Text(text = stringResource(R.string.copy_format_reset))
                    }
                }
            }
        }
    }
}

@Composable
private fun CopyFormatOption(
    titleRes: Int,
    descriptionRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .expressivePressScale(interactionSource)
            .clip(MaterialTheme.shapes.medium)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.bodyLargeEmphasized,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(descriptionRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        RadioButton(selected = selected, onClick = onClick)
    }
}

private fun copyFormatTitleRes(format: CopyFormat): Int = when (format) {
    CopyFormat.Plain -> R.string.copy_format_plain
    CopyFormat.Timeline -> R.string.copy_format_timeline
    CopyFormat.Brackets -> R.string.copy_format_brackets
    CopyFormat.Custom -> R.string.copy_format_custom
}

private fun copyFormatDescriptionRes(format: CopyFormat): Int = when (format) {
    CopyFormat.Plain -> R.string.copy_format_plain_description
    CopyFormat.Timeline -> R.string.copy_format_timeline_description
    CopyFormat.Brackets -> R.string.copy_format_brackets_description
    CopyFormat.Custom -> R.string.copy_format_custom_description
}

private fun copyFormatSampleMessages(
    context: Context,
    currentUserName: String,
    timestamp: Int,
): List<ChatMessage> {
    val you = currentUserName.ifBlank { context.getString(R.string.chats_you) }
    return listOf(
        ChatMessage(
            id = 1,
            chatId = 0,
            senderId = null,
            senderName = null,
            text = "This is a message.",
            time = "",
            dateSeconds = timestamp,
            outgoing = true,
            read = true,
        ),
        ChatMessage(
            id = 2,
            chatId = 0,
            senderId = 2,
            senderName = "Alice",
            text = "Serious?",
            time = "",
            dateSeconds = timestamp + 60,
            outgoing = false,
            read = true,
            replyToSender = you,
            replyToText = "This is a message.",
        ),
        ChatMessage(
            id = 3,
            chatId = 0,
            senderId = 3,
            senderName = "Bob",
            text = "",
            time = "",
            dateSeconds = timestamp + 120,
            outgoing = false,
            read = true,
            media = ChatMedia.Photo(
                fileId = 0,
                path = null,
                width = 0,
                height = 0,
            ),
        ),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeSettingsScreen(
    themeMode: ThemeMode,
    headerPosition: HeaderPosition,
    onHeaderPositionChange: (HeaderPosition) -> Unit,
    blurMenuBackground: Boolean,
    onBlurMenuBackgroundChange: (Boolean) -> Unit,
    replyTextSize: ReplyTextSize,
    accentPalette: AccentPalette = AccentPalette.Default,
    onAccentPaletteChange: (AccentPalette) -> Unit = {},
    messageTextSize: ReplyTextSize = ReplyTextSize.Default,
    onMessageTextSizeChange: (ReplyTextSize) -> Unit = {},
    chatDensity: ChatDensity = ChatDensity.Comfortable,
    onChatDensityChange: (ChatDensity) -> Unit = {},
    bubbleStyle: BubbleStyle = BubbleStyle.Rounded,
    onBubbleStyleChange: (BubbleStyle) -> Unit = {},
    onOpenThemePreview: (ThemeMode) -> Unit,
    onOpenReplyTextSize: () -> Unit,
    onOpenCustomization: () -> Unit,
    onOpenCopyFormat: () -> Unit,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        DetailHeader(
            title = stringResource(R.string.themes_title),
            onBack = onBack,
        )
        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                Text(
                    text = stringResource(R.string.themes_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                )
            }
            items(ThemeMode.entries) { mode ->
                ThemeModeCard(
                    mode = mode,
                    selected = themeMode == mode,
                    onClick = { onOpenThemePreview(mode) },
                )
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            }
            item {
                ListItem(
                    headlineContent = { Text(text = stringResource(R.string.themes_style)) },
                    supportingContent = { Text(text = stringResource(R.string.themes_style_m3_expressive)) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            }
            item {
                Text(
                    text = stringResource(R.string.themes_accent_palette),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AccentPalette.entries.forEach { palette ->
                        val swatch = accentSwatchColor(palette)
                        val selected = palette == accentPalette
                        val label = stringResource(accentPaletteLabelRes(palette))
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = { onAccentPaletteChange(palette) },
                                )
                                .semantics { this.contentDescription = label },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                        shape = CircleShape,
                                    ),
                            )
                        }
                    }
                }
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            }
            item {
                Text(
                    text = stringResource(R.string.themes_header_position),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
            item {
                val options = listOf(
                    HeaderPosition.Top to R.string.themes_header_position_top,
                    HeaderPosition.Bottom to R.string.themes_header_position_bottom,
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                ) {
                    options.forEachIndexed { index, (position, titleRes) ->
                        SegmentedButton(
                            selected = headerPosition == position,
                            onClick = { onHeaderPositionChange(position) },
                            shape = SegmentedButtonDefaults.itemShape(index, options.size),
                            label = {
                                Text(
                                    text = stringResource(titleRes),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            }
            item {
                ListItem(
                    headlineContent = { Text(text = stringResource(R.string.themes_blur_menu)) },
                    supportingContent = {
                        Text(text = stringResource(R.string.themes_blur_menu_description))
                    },
                    trailingContent = {
                        Switch(
                            checked = blurMenuBackground,
                            onCheckedChange = onBlurMenuBackgroundChange,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        onBlurMenuBackgroundChange(!blurMenuBackground)
                    },
                )
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            }
            item {
                SettingsRow(
                    titleRes = R.string.themes_reply_text_size,
                    iconRes = R.drawable.ic_reply,
                    trailingText = stringResource(replyTextSizeLabelRes(replyTextSize)),
                    onClick = onOpenReplyTextSize,
                )
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            }
            item {
                Text(
                    text = stringResource(R.string.themes_message_text_size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    val options = ReplyTextSize.entries
                    options.forEachIndexed { index, size ->
                        SegmentedButton(
                            selected = messageTextSize == size,
                            onClick = { onMessageTextSizeChange(size) },
                            shape = SegmentedButtonDefaults.itemShape(index, options.size),
                            label = { Text(text = stringResource(replyTextSizeLabelRes(size))) },
                        )
                    }
                }
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            }
            item {
                Text(
                    text = stringResource(R.string.themes_chat_density),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    val options = ChatDensity.entries
                    options.forEachIndexed { index, density ->
                        SegmentedButton(
                            selected = chatDensity == density,
                            onClick = { onChatDensityChange(density) },
                            shape = SegmentedButtonDefaults.itemShape(index, options.size),
                            label = { Text(text = stringResource(densityLabelRes(density))) },
                        )
                    }
                }
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            }
            item {
                Text(
                    text = stringResource(R.string.themes_bubble_style),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    val options = BubbleStyle.entries
                    options.forEachIndexed { index, style ->
                        SegmentedButton(
                            selected = bubbleStyle == style,
                            onClick = { onBubbleStyleChange(style) },
                            shape = SegmentedButtonDefaults.itemShape(index, options.size),
                            label = { Text(text = stringResource(bubbleStyleLabelRes(style))) },
                        )
                    }
                }
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            }
            item {
                SettingsRow(
                    titleRes = R.string.themes_custom_header,
                    iconRes = R.drawable.ic_edit,
                    onClick = onOpenCustomization,
                )
            }
            item {
                SettingsRow(
                    titleRes = R.string.copy_format_title,
                    iconRes = R.drawable.ic_content_copy,
                    onClick = onOpenCopyFormat,
                )
            }
        }
    }
}

@Composable
private fun ThemeModeCard(
    mode: ThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .expressivePressScale(interactionSource)
            .clip(MaterialTheme.shapes.large)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            ),
        shape = MaterialTheme.shapes.large,
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ThemeMiniPreview(
                mode = mode,
                modifier = Modifier.size(width = 96.dp, height = 64.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(themeModeTitleRes(mode)),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(themeModeDescriptionRes(mode)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                painter = painterResource(
                    if (selected) R.drawable.ic_check else R.drawable.ic_chevron_right,
                ),
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun ThemeMiniPreview(
    mode: ThemeMode,
    modifier: Modifier = Modifier,
) {
    BucetagramTheme(darkTheme = mode.previewDarkTheme()) {
        Surface(
            modifier = modifier,
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .width(32.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f)),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Box(
                        modifier = Modifier
                            .width(54.dp)
                            .height(9.dp),
                    )
                }
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(42.dp)
                                .height(9.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewScreen(
    mode: ThemeMode,
    applied: Boolean,
    onApply: () -> Unit,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        DetailHeader(
            title = stringResource(themeModeTitleRes(mode)),
            onBack = onBack,
        )
        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                Text(
                    text = stringResource(themeModeDescriptionRes(mode)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                )
            }
            item {
                Text(
                    text = stringResource(R.string.themes_preview_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
            item {
                ThemeMockChat(
                    mode = mode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                )
            }
            item {
                Text(
                    text = stringResource(R.string.themes_preview_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        }
        Button(
            onClick = onApply,
            enabled = !applied,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(
                text = stringResource(
                    if (applied) R.string.themes_applied else R.string.themes_apply,
                ),
            )
        }
    }
}

@Composable
private fun ThemeMockChat(
    mode: ThemeMode,
    modifier: Modifier = Modifier,
) {
    BucetagramTheme(darkTheme = mode.previewDarkTheme()) {
        Surface(
            modifier = modifier,
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "B",
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleSmallEmphasized,
                        )
                        Text(
                            text = stringResource(R.string.themes_preview_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Text(
                            text = stringResource(R.string.themes_preview_incoming),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Text(
                            text = stringResource(R.string.themes_preview_outgoing),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = stringResource(R.string.chat_input_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_send),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeMode.previewDarkTheme(): Boolean = when (this) {
    ThemeMode.System -> isSystemInDarkTheme()
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}

private fun themeModeTitleRes(mode: ThemeMode): Int = when (mode) {
    ThemeMode.System -> R.string.themes_system
    ThemeMode.Light -> R.string.themes_light
    ThemeMode.Dark -> R.string.themes_dark
}

private fun themeModeDescriptionRes(mode: ThemeMode): Int = when (mode) {
    ThemeMode.System -> R.string.themes_system_description
    ThemeMode.Light -> R.string.themes_light_description
    ThemeMode.Dark -> R.string.themes_dark_description
}

@Composable
private fun ReplyTextSizeScreen(
    replyTextSize: ReplyTextSize,
    onReplyTextSizeChange: (ReplyTextSize) -> Unit,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        DetailHeader(
            title = stringResource(R.string.themes_reply_text_size),
            onBack = onBack,
        )
        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                Text(
                    text = stringResource(R.string.themes_reply_text_size_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                )
            }
            items(ReplyTextSize.entries) { size ->
                ReplyTextSizeOption(
                    size = size,
                    selected = replyTextSize == size,
                    onClick = { onReplyTextSizeChange(size) },
                )
            }
        }
    }
}

@Composable
private fun ReplyTextSizeOption(
    size: ReplyTextSize,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scale = size.scale
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .expressivePressScale(interactionSource)
            .clip(MaterialTheme.shapes.large)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            ),
        shape = MaterialTheme.shapes.large,
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(replyTextSizeLabelRes(size)),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.weight(1f),
                )
                RadioButton(selected = selected, onClick = onClick)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Text(
                        text = "Alice",
                        style = MaterialTheme.typography.labelMedium.withFontScale(scale),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.reply_text_size_preview_text),
                        style = MaterialTheme.typography.bodyMedium.withFontScale(scale),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun replyTextSizeLabelRes(size: ReplyTextSize): Int = when (size) {
    ReplyTextSize.Small -> R.string.reply_text_size_small
    ReplyTextSize.Default -> R.string.reply_text_size_default
    ReplyTextSize.Large -> R.string.reply_text_size_large
}

private fun densityLabelRes(density: ChatDensity): Int = when (density) {
    ChatDensity.Comfortable -> R.string.chat_density_comfortable
    ChatDensity.Compact -> R.string.chat_density_compact
}

private fun bubbleStyleLabelRes(style: BubbleStyle): Int = when (style) {
    BubbleStyle.Rounded -> R.string.bubble_style_rounded
    BubbleStyle.Soft -> R.string.bubble_style_soft
    BubbleStyle.Square -> R.string.bubble_style_square
}

private fun accentPaletteLabelRes(palette: AccentPalette): Int = when (palette) {
    AccentPalette.Default -> R.string.themes_accent_default
    AccentPalette.Blue -> R.string.themes_accent_blue
    AccentPalette.Teal -> R.string.themes_accent_teal
    AccentPalette.Purple -> R.string.themes_accent_purple
    AccentPalette.Orange -> R.string.themes_accent_orange
    AccentPalette.Pink -> R.string.themes_accent_pink
    AccentPalette.Green -> R.string.themes_accent_green
    AccentPalette.Red -> R.string.themes_accent_red
}

private fun accentSwatchColor(palette: AccentPalette): Color = when (palette) {
    AccentPalette.Default -> Color(0xFF6750A4)
    AccentPalette.Blue -> Color(0xFF0061A4)
    AccentPalette.Teal -> Color(0xFF006A60)
    AccentPalette.Purple -> Color(0xFF6442A5)
    AccentPalette.Orange -> Color(0xFF8B5000)
    AccentPalette.Pink -> Color(0xFF9C4059)
    AccentPalette.Green -> Color(0xFF3F6B00)
    AccentPalette.Red -> Color(0xFFBA1A1A)
}

private fun TextStyle.withFontScale(scale: Float): TextStyle = copy(
    fontSize = if (fontSize.isSpecified) fontSize * scale else fontSize,
    lineHeight = if (lineHeight.isSpecified) lineHeight * scale else lineHeight,
)

@Composable
private fun ThemeOption(
    titleRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .expressivePressScale(interactionSource)
            .clip(MaterialTheme.shapes.medium)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.bodyLargeEmphasized,
            modifier = Modifier.weight(1f),
        )
        RadioButton(selected = selected, onClick = onClick)
    }
}

@Composable
private fun AboutScreen(
    tdlibVersion: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxSize()) {
        DetailHeader(
            title = stringResource(R.string.settings_about),
            onBack = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .background(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialShapes.Cookie9Sided.toShape(),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_android_logo),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(52.dp),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.about_app_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.titleMediumEmphasized,
            )
            if (tdlibVersion.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.about_tdlib_version, tdlibVersion),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.about_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        ListItem(
            headlineContent = { Text(text = stringResource(R.string.about_source_code)) },
            trailingContent = {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_forward),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            modifier = Modifier.clickable {
                runCatching {
                    context.startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://github.com/Kultrinhaa/bucetagram"),
                        ),
                    )
                }
            },
        )
    }
}

@Composable
private fun ProfileAvatar(
    profile: UserProfile?,
    size: Dp,
) {
    val photoPath = profile?.photoPath
    Box(
        modifier = Modifier
            .size(size)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (photoPath != null) {
            AsyncImage(
                model = File(photoPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = profile?.initial ?: "?",
                style = MaterialTheme.typography.headlineMediumEmphasized,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun ProxyScreen(
    proxies: List<ProxyEntry>,
    loading: Boolean,
    busy: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onAdd: (ProxyDraft) -> Unit,
    onEnable: (Int) -> Unit,
    onDisable: () -> Unit,
    onRemove: (Int) -> Unit,
) {
    var showAdd by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize()) {
        DetailHeader(
            title = stringResource(R.string.proxy_title),
            onBack = onBack,
            onRefresh = onRefresh,
        )
        Text(
            text = stringResource(R.string.proxy_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
        when {
            loading && proxies.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                DelayedLoadingIndicator(modifier = Modifier.size(40.dp))
            }
            proxies.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.proxy_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> LazyColumn(modifier = Modifier.weight(1f)) {
                items(proxies, key = { it.id }) { proxy ->
                    ProxyRow(
                        proxy = proxy,
                        busy = busy,
                        onEnable = { onEnable(proxy.id) },
                        onDisable = onDisable,
                        onRemove = { onRemove(proxy.id) },
                    )
                    HorizontalDivider(modifier = Modifier.padding(start = 20.dp))
                }
            }
        }
        Button(
            onClick = { showAdd = true },
            enabled = !busy,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.proxy_add))
        }
    }

    if (showAdd) {
        AddProxyDialog(
            onDismiss = { showAdd = false },
            onSave = { draft ->
                showAdd = false
                onAdd(draft)
            },
        )
    }
}

@Composable
private fun ProxyRow(
    proxy: ProxyEntry,
    busy: Boolean,
    onEnable: () -> Unit,
    onDisable: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${proxyKindLabel(proxy.kind)} · ${proxy.server}:${proxy.port}",
                style = MaterialTheme.typography.titleMediumEmphasized,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(
                    if (proxy.isEnabled) R.string.proxy_status_enabled
                    else R.string.proxy_status_disabled,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = if (proxy.isEnabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        Switch(
            checked = proxy.isEnabled,
            onCheckedChange = { checked ->
                if (checked) onEnable() else onDisable()
            },
            enabled = !busy,
        )
        IconButton(onClick = onRemove, enabled = !busy) {
            Icon(
                painter = painterResource(R.drawable.ic_delete),
                contentDescription = stringResource(R.string.proxy_remove),
                tint = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun AddProxyDialog(
    onDismiss: () -> Unit,
    onSave: (ProxyDraft) -> Unit,
) {
    var kindName by remember { mutableStateOf(ProxyKind.Socks5.name) }
    val kind = ProxyKind.valueOf(kindName)
    var server by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    val canSave = server.isNotBlank() && port.isNotBlank() &&
        (kind != ProxyKind.Mtproto || secret.isNotBlank())

    AppSheet(onDismissRequest = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.proxy_add),
            iconRes = R.drawable.ic_proxy,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ProxyKind.entries.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = kind == option,
                        onClick = { kindName = option.name },
                        shape = SegmentedButtonDefaults.itemShape(index, ProxyKind.entries.size),
                        label = {
                            Text(
                                text = proxyKindLabel(option),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            ExpressiveTextField(
                value = server,
                onValueChange = { server = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(R.string.proxy_server)) },
                placeholder = { Text(text = stringResource(R.string.proxy_server_hint)) },
                singleLine = true,
            )
            Spacer(modifier = Modifier.height(8.dp))
            ExpressiveTextField(
                value = port,
                onValueChange = { port = it.filter(Char::isDigit).take(5) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(R.string.proxy_port)) },
                placeholder = { Text(text = stringResource(R.string.proxy_port_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (kind == ProxyKind.Mtproto) {
                ExpressiveTextField(
                    value = secret,
                    onValueChange = { secret = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(text = stringResource(R.string.proxy_secret)) },
                    placeholder = { Text(text = stringResource(R.string.proxy_secret_hint)) },
                    singleLine = true,
                )
            } else {
                ExpressiveTextField(
                    value = username,
                    onValueChange = { username = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(text = stringResource(R.string.proxy_username)) },
                    singleLine = true,
                )
                Spacer(modifier = Modifier.height(8.dp))
                ExpressiveTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(text = stringResource(R.string.proxy_password)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                )
            }
        }
        SheetActions(
            confirmLabelRes = R.string.proxy_save,
            confirmEnabled = canSave,
            onConfirm = {
                onSave(
                    ProxyDraft(
                        kind = kind,
                        server = server,
                        port = port,
                        username = username,
                        password = password,
                        secret = secret,
                    ),
                )
            },
            cancelLabelRes = R.string.action_cancel,
            onCancel = onDismiss,
        )
    }
}

private fun proxyKindLabel(kind: ProxyKind): String = when (kind) {
    ProxyKind.Socks5 -> "SOCKS5"
    ProxyKind.Http -> "HTTP"
    ProxyKind.Mtproto -> "MTProto"
}

@Composable
private fun DetailHeader(
    title: String,
    onBack: () -> Unit,
    onRefresh: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.action_back),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLargeEmphasized,
            modifier = Modifier.weight(1f),
        )
        if (onRefresh != null) {
            IconButton(onClick = onRefresh) {
                Icon(
                    painter = painterResource(R.drawable.ic_sync),
                    contentDescription = stringResource(R.string.action_refresh),
                )
            }
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    destructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppSheet(onDismissRequest = onDismiss) {
        SheetHeader(
            title = title,
            iconRes = if (destructive) R.drawable.ic_delete else R.drawable.ic_info,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        )
        SheetActionItem(
            label = confirmLabel,
            iconRes = if (destructive) R.drawable.ic_delete else R.drawable.ic_check,
            destructive = destructive,
            onClick = onConfirm,
        )
        SheetActionItem(
            label = stringResource(R.string.action_cancel),
            iconRes = R.drawable.ic_close,
            onClick = onDismiss,
        )
    }
}

@Composable
private fun NameDialog(
    firstName: String,
    lastName: String,
    enabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var first by remember(firstName) { mutableStateOf(firstName) }
    var last by remember(lastName) { mutableStateOf(lastName) }

    AppSheet(onDismissRequest = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.profile_name),
            iconRes = R.drawable.ic_person,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            ExpressiveTextField(
                value = first,
                onValueChange = { first = it },
                label = { Text(text = stringResource(R.string.profile_first_name)) },
                singleLine = true,
                enabled = enabled,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    keyboardType = KeyboardType.Text,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(12.dp))
            ExpressiveTextField(
                value = last,
                onValueChange = { last = it },
                label = { Text(text = stringResource(R.string.profile_last_name)) },
                singleLine = true,
                enabled = enabled,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    keyboardType = KeyboardType.Text,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        SheetActions(
            confirmLabelRes = R.string.action_save,
            confirmEnabled = enabled,
            onConfirm = { onSave(first, last) },
            cancelLabelRes = R.string.action_cancel,
            onCancel = onDismiss,
        )
    }
}

@Composable
private fun UsernameDialog(
    username: String,
    enabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var value by remember(username) { mutableStateOf(username) }

    AppSheet(onDismissRequest = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.profile_username),
            iconRes = R.drawable.ic_person,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        Box(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            ExpressiveTextField(
                value = value,
                onValueChange = { value = it.filter { char -> char in 'a'..'z' || char in 'A'..'Z' || char in '0'..'9' || char == '_' } },
                label = { Text(text = stringResource(R.string.profile_username)) },
                singleLine = true,
                enabled = enabled,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    keyboardType = KeyboardType.Ascii,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        SheetActions(
            confirmLabelRes = R.string.action_save,
            confirmEnabled = enabled,
            onConfirm = { onSave(value) },
            cancelLabelRes = R.string.action_cancel,
            onCancel = onDismiss,
        )
    }
}

@Composable
private fun BioDialog(
    bio: String,
    enabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var value by remember(bio) { mutableStateOf(bio) }

    AppSheet(onDismissRequest = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.profile_bio),
            iconRes = R.drawable.ic_edit,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        Box(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            ExpressiveTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(text = stringResource(R.string.profile_bio)) },
                minLines = 3,
                maxLines = 5,
                enabled = enabled,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    keyboardType = KeyboardType.Text,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        SheetActions(
            confirmLabelRes = R.string.action_save,
            confirmEnabled = enabled,
            onConfirm = { onSave(value) },
            cancelLabelRes = R.string.action_cancel,
            onCancel = onDismiss,
        )
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) {
        return "$bytes B"
    }
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes / 1024.0
    var unitIndex = 0
    while (value >= 1024 && unitIndex < units.lastIndex) {
        value /= 1024
        unitIndex++
    }
    return String.format(Locale.getDefault(), "%.1f %s", value, units[unitIndex])
}
