package com.kultri.bucetagram.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kultri.bucetagram.R
import com.kultri.bucetagram.model.ConnectionStatus
import com.kultri.bucetagram.model.HeaderTitleMode
import com.kultri.bucetagram.model.UserNameFormat
import com.kultri.bucetagram.model.UserProfile
import com.kultri.bucetagram.ui.chats.ChatScreen
import com.kultri.bucetagram.ui.chats.ChatsScreen
import com.kultri.bucetagram.ui.chats.fakeChats
import com.kultri.bucetagram.ui.connection.rememberConnectionStatus
import com.kultri.bucetagram.ui.components.EmptyState
import com.kultri.bucetagram.ui.contacts.ContactsScreen
import com.kultri.bucetagram.ui.settings.SettingsScreen
import com.kultri.bucetagram.ui.testing.TestSettingsKeys
import com.kultri.bucetagram.ui.testing.TestSettingsScreen
import com.kultri.bucetagram.ui.testing.connectionStatusForKey
import com.kultri.bucetagram.ui.testing.headerModeForKey
import com.kultri.bucetagram.ui.testing.toTestSettingsKey
import kotlinx.coroutines.launch

private enum class AppSection(
    val titleRes: Int,
    val icon: ImageVector,
) {
    Chats(R.string.nav_chats, Icons.Default.Send),
    Search(R.string.nav_search, Icons.Default.Search),
    Archived(R.string.chats_archived, Icons.Default.List),
    Contacts(R.string.nav_contacts, Icons.Default.Person),
    SavedMessages(R.string.menu_saved_messages, Icons.Default.Star),
    Settings(R.string.nav_settings, Icons.Default.Settings),
    TestSettings(R.string.test_settings_title, Icons.Default.Edit),
    Help(R.string.menu_help, Icons.Default.Info),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BucetagramApp(
    currentUser: UserProfile? = null,
    headerMode: HeaderTitleMode = HeaderTitleMode.Brand,
    connectionStatus: ConnectionStatus = rememberConnectionStatus(),
    onLogout: () -> Unit = {},
) {
    var headerModeKey by rememberSaveable {
        mutableStateOf(headerMode.toTestSettingsKey())
    }
    var connectionKey by rememberSaveable {
        mutableStateOf(TestSettingsKeys.ConnectionLive)
    }
    val sampleUser = remember {
        UserProfile(displayName = "Kultri Test", username = "kultri")
    }
    val effectiveUser = currentUser ?: sampleUser
    val effectiveHeaderMode = headerModeForKey(headerModeKey)
    val effectiveConnectionStatus = connectionStatusForKey(connectionKey) ?: connectionStatus

    var openChatId by rememberSaveable { mutableStateOf<String?>(null) }
    val openChat = fakeChats.firstOrNull { it.id == openChatId }

    if (openChat != null) {
        ChatScreen(
            chat = openChat,
            onBack = { openChatId = null },
        )
        return
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var sectionName by rememberSaveable { mutableStateOf(AppSection.Chats.name) }
    val section = AppSection.valueOf(sectionName)

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = true,
        drawerContent = {
            ModalDrawerSheet {
                DrawerHeader(profile = effectiveUser)
                HorizontalDivider()
                AppSection.entries.forEach { item ->
                    NavigationDrawerItem(
                        label = { Text(text = stringResource(item.titleRes)) },
                        selected = section == item,
                        onClick = {
                            sectionName = item.name
                            scope.launch { drawerState.close() }
                        },
                        icon = { Icon(imageVector = item.icon, contentDescription = null) },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                    )
                }
            }
        },
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                BucetagramTopBar(
                    section = section,
                    currentUser = effectiveUser,
                    headerMode = effectiveHeaderMode,
                    connectionStatus = effectiveConnectionStatus,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                )
            },
            floatingActionButton = {
                if (section == AppSection.Chats) {
                    FloatingActionButton(onClick = { }) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.nav_new_message),
                        )
                    }
                }
            },
        ) { innerPadding ->
            when (section) {
                AppSection.Chats -> ChatsScreen(
                    modifier = Modifier.padding(innerPadding),
                    onChatClick = { openChatId = it.id },
                )
                AppSection.Contacts -> ContactsScreen(modifier = Modifier.padding(innerPadding))
                AppSection.Settings -> SettingsScreen(
                    modifier = Modifier.padding(innerPadding),
                    onLogout = onLogout,
                )
                AppSection.TestSettings -> TestSettingsScreen(
                    headerModeKey = headerModeKey,
                    onHeaderModeKeyChange = { headerModeKey = it },
                    connectionKey = connectionKey,
                    onConnectionKeyChange = { connectionKey = it },
                    sampleUser = sampleUser,
                    modifier = Modifier.padding(innerPadding),
                )
                AppSection.Search,
                AppSection.Archived,
                AppSection.SavedMessages,
                AppSection.Help -> EmptyState(
                    title = stringResource(R.string.placeholder_coming_soon_title),
                    description = stringResource(R.string.placeholder_coming_soon_description),
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BucetagramTopBar(
    section: AppSection,
    currentUser: UserProfile?,
    headerMode: HeaderTitleMode,
    connectionStatus: ConnectionStatus,
    onOpenDrawer: () -> Unit,
) {
    val sectionTitle = stringResource(section.titleRes)
    val connectionTitle: String? = when (connectionStatus) {
        ConnectionStatus.Loading -> stringResource(R.string.state_loading)
        ConnectionStatus.Connecting -> stringResource(R.string.state_connecting)
        ConnectionStatus.Ready -> null
    }
    val primaryTitle: String? = connectionTitle ?: when (headerMode) {
        HeaderTitleMode.Brand -> stringResource(R.string.app_name)
        HeaderTitleMode.SectionOnly -> null
        is HeaderTitleMode.UserName -> currentUser?.let { profile ->
            when (headerMode.format) {
                UserNameFormat.FirstName -> profile.displayName.trim().substringBefore(' ')
                UserNameFormat.Username -> profile.username
                    ?.takeIf { it.isNotBlank() }
                    ?.let { "@$it" }
                    ?: profile.displayName

                UserNameFormat.FullName -> profile.displayName
            }
        }
    }

    TopAppBar(
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
            ) {
                if (primaryTitle != null) {
                    Text(
                        text = primaryTitle,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(onClick = onOpenDrawer) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = stringResource(R.string.cd_menu),
                )
            }
        },
    )
}

@Composable
private fun DrawerHeader(profile: UserProfile?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        Surface(
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (profile != null) {
                    Text(
                        text = profile.initial,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
        if (profile != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = profile.displayName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val username = profile.username
            if (username != null && username.isNotBlank()) {
                Text(
                    text = "@$username",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
