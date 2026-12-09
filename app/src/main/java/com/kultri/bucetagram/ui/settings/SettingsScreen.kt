package com.kultri.bucetagram.ui.settings

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.kultri.bucetagram.BuildConfig
import com.kultri.bucetagram.CrashLogger
import com.kultri.bucetagram.R
import com.kultri.bucetagram.data.AppPreferences
import com.kultri.bucetagram.data.MessageCopyFormatter
import com.kultri.bucetagram.data.TdlibService
import com.kultri.bucetagram.model.ActiveSession
import com.kultri.bucetagram.model.ChatMedia
import com.kultri.bucetagram.model.ChatMessage
import com.kultri.bucetagram.model.CopyFormat
import com.kultri.bucetagram.model.CopyStyles
import com.kultri.bucetagram.model.HeaderPosition
import com.kultri.bucetagram.model.HeaderTitleMode
import com.kultri.bucetagram.model.StorageInfo
import com.kultri.bucetagram.model.UserProfile
import com.kultri.bucetagram.notifications.NotificationSyncService
import com.kultri.bucetagram.ui.theme.ThemeMode
import java.io.File
import java.util.Locale

private enum class SettingsRoute {
    Root,
    Profile,
    Devices,
    Notifications,
    DataStorage,
    Chats,
    Privacy,
    Customization,
    CopyFormat,
    Themes,
    Language,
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
    SettingsItem(SettingsRoute.Themes, R.string.settings_themes, R.drawable.ic_palette),
    SettingsItem(SettingsRoute.Language, R.string.settings_language, R.drawable.ic_language),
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
    hidePhoneNumbers: Boolean = false,
    onHidePhoneNumbersChange: (Boolean) -> Unit = {},
    rememberChatScrollPosition: Boolean = true,
    onRememberChatScrollPositionChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    onLogout: () -> Unit = {},
) {
    val profile by service.profile.collectAsState()
    val sessions by service.sessions.collectAsState()
    val sessionsLoading by service.sessionsLoading.collectAsState()
    val storage by service.storage.collectAsState()
    val storageLoading by service.storageLoading.collectAsState()
    val tdlibVersion by service.tdlibVersion.collectAsState()
    val twoStepEnabled by service.twoStepEnabled.collectAsState()
    val busy by service.settingsBusy.collectAsState()
    val message by service.settingsMessage.collectAsState()
    val error by service.settingsError.collectAsState()

    var routeName by rememberSaveable { mutableStateOf(SettingsRoute.Root.name) }
    val route = SettingsRoute.valueOf(routeName)
    var showLogoutConfirm by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val feedback = error ?: message

    fun openRoute(target: SettingsRoute) {
        routeName = target.name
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
            SettingsRoute.Privacy -> {
                service.loadPrivacyState()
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
                val slideSpec = tween<IntOffset>(durationMillis = 240)
                val fadeSpec = tween<Float>(durationMillis = 160)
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
                rememberScrollPosition = rememberChatScrollPosition,
                onRememberScrollPositionChange = onRememberChatScrollPositionChange,
                onBack = { openRoute(SettingsRoute.Root) },
            )

            SettingsRoute.Privacy -> PrivacyScreen(
                twoStepEnabled = twoStepEnabled,
                sessionsCount = sessions.size,
                hidePhoneNumbers = hidePhoneNumbers,
                onHidePhoneNumbersChange = onHidePhoneNumbersChange,
                onBack = { openRoute(SettingsRoute.Root) },
                onOpenSessions = { openRoute(SettingsRoute.Devices) },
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

            SettingsRoute.Themes -> ThemeSettingsScreen(
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                headerPosition = headerPosition,
                onHeaderPositionChange = onHeaderPositionChange,
                blurMenuBackground = blurMenuBackground,
                onBlurMenuBackgroundChange = onBlurMenuBackgroundChange,
                onOpenCustomization = { openRoute(SettingsRoute.Customization) },
                onOpenCopyFormat = { openRoute(SettingsRoute.CopyFormat) },
                onBack = { openRoute(SettingsRoute.Root) },
            )

            SettingsRoute.Language -> LanguageSettingsScreen(
                onBack = { openRoute(SettingsRoute.Root) },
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
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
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
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(32.dp),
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
                    style = MaterialTheme.typography.headlineSmall,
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
    ListItem(
        headlineContent = {
            Text(
                text = stringResource(titleRes),
                color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
        },
        leadingContent = {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(14.dp),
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
        modifier = Modifier.clickable(onClick = onClick),
    )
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
) {
    var field by remember { mutableStateOf<ProfileField?>(null) }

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
                    ProfileAvatar(profile = profile, size = 96.dp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = profile?.displayName?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.settings_profile),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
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
            Modifier.clickable(onClick = onClick)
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
                LoadingIndicator(modifier = Modifier.size(40.dp))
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
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.SemiBold,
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
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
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

@Composable
private fun ChatsSettingsScreen(
    rememberScrollPosition: Boolean,
    onRememberScrollPositionChange: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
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
        }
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
                    .clip(CircleShape)
                    .background(
                        if (enabled) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.errorContainer,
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
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.notifications_background_sync),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.notifications_background_sync_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Switch(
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
            }
        }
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
    sessionsCount: Int,
    hidePhoneNumbers: Boolean,
    onHidePhoneNumbersChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onOpenSessions: () -> Unit,
) {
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
                ListItem(
                    headlineContent = {
                        Text(text = stringResource(R.string.privacy_hide_phone_numbers))
                    },
                    supportingContent = {
                        Text(text = stringResource(R.string.privacy_hide_phone_numbers_description))
                    },
                    leadingContent = {
                        Icon(
                            painter = painterResource(R.drawable.ic_lock),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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
                        Icon(
                            painter = painterResource(R.drawable.ic_lock),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }
        }
    }
}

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
                    OutlinedTextField(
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
    val preview = MessageCopyFormatter.format(
        context = context,
        messages = sampleMessages,
        format = format,
        customTemplate = template,
        currentUserName = currentUserName,
        chatTitle = context.getString(R.string.copy_format_preview),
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
                    shape = RoundedCornerShape(16.dp),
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
                    OutlinedTextField(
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.bodyLarge,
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

@Composable
private fun ThemeSettingsScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    headerPosition: HeaderPosition,
    onHeaderPositionChange: (HeaderPosition) -> Unit,
    blurMenuBackground: Boolean,
    onBlurMenuBackgroundChange: (Boolean) -> Unit,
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
            item {
                val options = listOf(
                    ThemeMode.System to R.string.themes_system,
                    ThemeMode.Light to R.string.themes_light,
                    ThemeMode.Dark to R.string.themes_dark,
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                ) {
                    options.forEachIndexed { index, (mode, titleRes) ->
                        SegmentedButton(
                            selected = themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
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
private fun ThemeOption(
    titleRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        RadioButton(selected = selected, onClick = onClick)
    }
}

@Composable
private fun LanguageSettingsScreen(onBack: () -> Unit) {
    val configuration = LocalConfiguration.current
    val locale = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        configuration.locales.get(0)
    } else {
        Locale.getDefault()
    }
    Column(modifier = Modifier.fillMaxSize()) {
        DetailHeader(
            title = stringResource(R.string.language_title),
            onBack = onBack,
        )
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = stringResource(R.string.language_current, locale.getDisplayName(locale)),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.language_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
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
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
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
            .clip(CircleShape)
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
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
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
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = { Text(text = text) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmLabel,
                    color = if (destructive) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    )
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.profile_name)) },
        text = {
            Column {
                OutlinedTextField(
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
                OutlinedTextField(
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
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(first, last) },
                enabled = enabled,
            ) {
                Text(text = stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun UsernameDialog(
    username: String,
    enabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var value by remember(username) { mutableStateOf(username) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.profile_username)) },
        text = {
            OutlinedTextField(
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
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(value) },
                enabled = enabled,
            ) {
                Text(text = stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun BioDialog(
    bio: String,
    enabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var value by remember(bio) { mutableStateOf(bio) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.profile_bio)) },
        text = {
            OutlinedTextField(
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
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(value) },
                enabled = enabled,
            ) {
                Text(text = stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    )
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
