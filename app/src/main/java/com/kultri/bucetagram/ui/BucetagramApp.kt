package com.kultri.bucetagram.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kultri.bucetagram.R
import com.kultri.bucetagram.SharePayload
import com.kultri.bucetagram.data.TdlibService
import com.kultri.bucetagram.model.ChatMessage
import com.kultri.bucetagram.model.ChatFolderSummary
import com.kultri.bucetagram.model.ChatSummary
import com.kultri.bucetagram.model.ConnectionStatus
import com.kultri.bucetagram.model.DeepLinkResult
import com.kultri.bucetagram.model.InviteLinkPreview
import com.kultri.bucetagram.model.BubbleStyle
import com.kultri.bucetagram.model.ChatDensity
import com.kultri.bucetagram.model.HeaderPosition
import com.kultri.bucetagram.model.HeaderTitleMode
import com.kultri.bucetagram.model.MessageHistoryState
import com.kultri.bucetagram.model.ReplyTextSize
import com.kultri.bucetagram.model.ReplyTarget
import com.kultri.bucetagram.model.UserProfile
import com.kultri.bucetagram.ui.chats.ArchivedChatsScreen
import com.kultri.bucetagram.ui.chats.ChatScreen
import com.kultri.bucetagram.ui.chats.ChatsScreen
import com.kultri.bucetagram.ui.chats.NewChatFlow
import com.kultri.bucetagram.ui.chats.ShareTargetDialog
import com.kultri.bucetagram.ui.contacts.ContactsScreen
import com.kultri.bucetagram.ui.help.HelpScreen
import com.kultri.bucetagram.ui.search.GlobalSearchScreen
import com.kultri.bucetagram.ui.settings.SettingsScreen
import com.kultri.bucetagram.ui.theme.AccentPalette
import com.kultri.bucetagram.ui.theme.ThemeMode
import org.drinkless.tdlib.TdApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private val ExpandedContentMaxWidth = 840.dp

private enum class AppSection(
    val titleRes: Int,
    val iconRes: Int,
) {
    Chats(R.string.nav_chats, R.drawable.ic_chat),
    Search(R.string.nav_search, R.drawable.ic_search),
    Archived(R.string.chats_archived, R.drawable.ic_archive),
    Contacts(R.string.nav_contacts, R.drawable.ic_contacts),
    SavedMessages(R.string.menu_saved_messages, R.drawable.ic_bookmark),
    Settings(R.string.nav_settings, R.drawable.ic_settings),
    Help(R.string.menu_help, R.drawable.ic_help),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BucetagramApp(
    currentUser: UserProfile?,
    connectionStatus: ConnectionStatus,
    chats: List<ChatSummary>,
    archivedChats: List<ChatSummary>,
    archivedLoading: Boolean,
    chatFolders: List<ChatFolderSummary> = emptyList(),
    mainChatListPosition: Int = 0,
    folderChats: Map<Int, List<ChatSummary>> = emptyMap(),
    messages: Map<Long, List<ChatMessage>>,
    historyStates: Map<Long, MessageHistoryState>,
    onLoadMessages: (Long) -> Unit,
    onLoadOlderMessages: (Long) -> Unit,
    onSendMessage: (Long, String, ReplyTarget?, TdApi.InputTextQuote?, Int?, Boolean) -> Unit,
    onSendMedia: (Long, List<Uri>, String?, ReplyTarget?, Boolean, Boolean, Int?, Boolean) -> Unit,
    onDeleteMessage: (ChatMessage) -> Unit,
    onLogout: () -> Unit,
    service: TdlibService,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    headerTitleMode: HeaderTitleMode,
    customHeaderText: String,
    onHeaderTitleModeChange: (HeaderTitleMode) -> Unit,
    onCustomHeaderTextChange: (String) -> Unit,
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
    externalChatId: Long? = null,
    onExternalChatHandled: () -> Unit = {},
    deepLink: String? = null,
    onDeepLinkHandled: () -> Unit = {},
) {
    var openChatId by rememberSaveable { mutableStateOf<Long?>(null) }
    var openedChat by remember { mutableStateOf<ChatSummary?>(null) }
    var pendingExternalReply by remember { mutableStateOf<Pair<Long, ReplyTarget>?>(null) }
    var pendingExternalJump by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var commentOriginChat by remember { mutableStateOf<ChatSummary?>(null) }
    var commentOriginMessageId by remember { mutableStateOf(0L) }
    var commentThreadChatId by remember { mutableStateOf<Long?>(null) }
    var deepLinkInvite by remember { mutableStateOf<Pair<String, InviteLinkPreview>?>(null) }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val windowInfo = LocalWindowInfo.current
    val expandedLayout by remember(windowInfo) {
        derivedStateOf { windowInfo.containerDpSize.width >= 840.dp }
    }
    LaunchedEffect(expandedLayout) {
        if (expandedLayout) drawerState.close()
    }
    val folderShareTitle = stringResource(R.string.chats_folder_share_title)
    val typingStates by service.typingStates.collectAsState()
    var sectionName by rememberSaveable { mutableStateOf(AppSection.Chats.name) }
    val section = AppSection.valueOf(sectionName)
    var exitArmed by remember { mutableStateOf(false) }
    var selectedFolderId by remember { mutableStateOf<Int?>(null) }
    var showNewChat by rememberSaveable { mutableStateOf(false) }
    var settingsFolderId by rememberSaveable { mutableStateOf<Int?>(null) }
    var settingsFolderAddChats by rememberSaveable { mutableStateOf(false) }
    val visibleFolders = remember(chatFolders, hiddenFolderIds) {
        chatFolders.filter { it.id !in hiddenFolderIds }
    }
    val visibleChats = selectedFolderId?.let { folderChats[it].orEmpty() } ?: chats

    fun openFolderInSettings(folder: ChatFolderSummary, addChats: Boolean) {
        settingsFolderId = folder.id
        settingsFolderAddChats = addChats
        sectionName = AppSection.Settings.name
    }

    val onDrawerItemClick: (AppSection) -> Unit = { item ->
        if (item == AppSection.SavedMessages) {
            val saved = chats.firstOrNull { it.isSavedMessages }
                ?: archivedChats.firstOrNull { it.isSavedMessages }
            if (saved != null) {
                sectionName = AppSection.Chats.name
                openedChat = saved
                openChatId = saved.id
            } else {
                service.findSavedMessages { resolved ->
                    if (resolved != null) {
                        sectionName = AppSection.Chats.name
                        openedChat = resolved
                        openChatId = resolved.id
                    } else {
                        Toast.makeText(
                            context,
                            R.string.saved_messages_unavailable,
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
        } else {
            sectionName = item.name
        }
        scope.launch { drawerState.close() }
    }

    LaunchedEffect(visibleFolders) {
        val selected = selectedFolderId ?: return@LaunchedEffect
        if (visibleFolders.none { it.id == selected }) {
            selectedFolderId = null
        }
    }
    LaunchedEffect(selectedFolderId) {
        selectedFolderId?.let { service.loadFolderChats(it) }
    }

    LaunchedEffect(exitArmed) {
        if (exitArmed) {
            delay(2_000)
            exitArmed = false
        }
    }
    LaunchedEffect(section) {
        exitArmed = false
    }
    LaunchedEffect(externalChatId) {
        val chatId = externalChatId ?: return@LaunchedEffect
        val chat = chats.firstOrNull { it.id == chatId }
            ?: archivedChats.firstOrNull { it.id == chatId }
        if (chat != null) {
            sectionName = AppSection.Chats.name
            openedChat = chat
            openChatId = chat.id
            onExternalChatHandled()
        } else {
            service.openChatById(
                chatId = chatId,
                onResult = { resolved ->
                    sectionName = AppSection.Chats.name
                    openedChat = resolved
                    openChatId = resolved.id
                    onExternalChatHandled()
                },
                onError = onExternalChatHandled,
            )
        }
    }

    LaunchedEffect(openChatId) {
        val opened = openChatId ?: return@LaunchedEffect
        if (opened != commentThreadChatId && opened != commentOriginChat?.id) {
            commentOriginChat = null
            commentThreadChatId = null
            commentOriginMessageId = 0L
        }
    }

    fun showExitHint() {
        Toast.makeText(context, R.string.back_press_to_exit, Toast.LENGTH_SHORT).show()
        exitArmed = true
    }

    fun openExternalMessage(chatId: Long, messageId: Long) {
        pendingExternalJump = chatId to messageId
        val chat = chats.firstOrNull { it.id == chatId }
            ?: archivedChats.firstOrNull { it.id == chatId }
            ?: openedChat?.takeIf { it.id == chatId }
        if (chat != null) {
            sectionName = AppSection.Chats.name
            openedChat = chat
            openChatId = chat.id
        } else {
            service.openChatById(
                chatId = chatId,
                onResult = { resolved ->
                    sectionName = AppSection.Chats.name
                    openedChat = resolved
                    openChatId = resolved.id
                },
                onError = { pendingExternalJump = null },
            )
        }
    }

    LaunchedEffect(deepLink) {
        val link = deepLink ?: return@LaunchedEffect
        service.resolveDeepLink(
            url = link,
            onResult = { result ->
                onDeepLinkHandled()
                when (result) {
                    is DeepLinkResult.Chat -> {
                        val messageId = result.messageId
                        if (messageId != null) {
                            openExternalMessage(result.chat.id, messageId)
                        } else {
                            sectionName = AppSection.Chats.name
                            openedChat = result.chat
                            openChatId = result.chat.id
                        }
                    }
                    is DeepLinkResult.Invite -> deepLinkInvite = result.link to result.preview
                }
            },
            onError = { message ->
                onDeepLinkHandled()
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            },
        )
    }

    BackHandler(enabled = openChatId == null && !expandedLayout && drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    BackHandler(enabled = openChatId == null && (expandedLayout || !drawerState.isOpen)) {
        when {
            section != AppSection.Chats -> sectionName = AppSection.Chats.name
            exitArmed -> (context as? Activity)?.finish()
            else -> showExitHint()
        }
    }

    AnimatedContent(
        targetState = openChatId,
        transitionSpec = {
            val opening = targetState != null
            val slideSpec = spring<IntOffset>(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMediumLow,
            )
            val fadeSpec = tween<Float>(durationMillis = 140)
            if (opening) {
                (slideInHorizontally(animationSpec = slideSpec) { it } +
                    fadeIn(animationSpec = fadeSpec)) togetherWith
                    (slideOutHorizontally(animationSpec = slideSpec) { -it / 3 } +
                        fadeOut(animationSpec = fadeSpec))
            } else {
                (slideInHorizontally(animationSpec = slideSpec) { -it / 3 } +
                    fadeIn(animationSpec = fadeSpec)) togetherWith
                    (slideOutHorizontally(animationSpec = slideSpec) { it } +
                        fadeOut(animationSpec = fadeSpec))
            }
        },
        label = "chatTransition",
    ) { chatId ->
        val chat = chatId?.let { id ->
            chats.firstOrNull { it.id == id }
                ?: archivedChats.firstOrNull { it.id == id }
                ?: openedChat?.takeIf { it.id == id }
        }
        if (chat != null) {
            val liveChat by remember(chat.id) {
                service.chatSummaryUpdates(chat.id)
            }.collectAsState(initial = chat)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.TopCenter,
            ) {
                ChatScreen(
                    chat = liveChat,
                    service = service,
                    messages = messages[chat.id].orEmpty(),
                    historyState = historyStates[chat.id] ?: MessageHistoryState(),
                    onLoad = { onLoadMessages(chat.id) },
                    onLoadOlder = { onLoadOlderMessages(chat.id) },
                    onSend = { text, reply, quote, topicId, silent ->
                        onSendMessage(chat.id, text, reply, quote, topicId, silent)
                    },
                    onAttach = { uris, caption, reply, viewOnce, spoiler, topicId, silent ->
                        onSendMedia(
                            chat.id,
                            uris,
                            caption,
                            reply,
                            viewOnce,
                            spoiler,
                            topicId,
                            silent,
                        )
                    },
                    onEdit = { message, text ->
                        service.editMessage(message.chatId, message.id, text)
                    },
                    onPinToggle = service::setMessagePinned,
                    onDelete = onDeleteMessage,
                    onRetryMessage = service::retryMessage,
                    blurMenuBackground = blurMenuBackground,
                    modifier = Modifier.widthIn(max = ExpandedContentMaxWidth),
                    replyTextSize = replyTextSize,
                    messageTextScale = messageTextSize.scale,
                    chatDensity = chatDensity,
                    bubbleStyle = bubbleStyle,
                    hidePhoneNumbers = hidePhoneNumbers,
                    currentUserName = currentUser?.displayName.orEmpty(),
                    rememberScrollPosition = rememberChatScrollPosition,
                    externalReply = pendingExternalReply?.takeIf { it.first == chat.id }?.second,
                    onExternalReplyConsumed = { pendingExternalReply = null },
                    externalJumpMessageId = pendingExternalJump?.takeIf { it.first == chat.id }?.second,
                    onExternalJumpConsumed = { pendingExternalJump = null },
                    onOpenExternalMessage = { targetChatId, targetMessageId ->
                        openExternalMessage(targetChatId, targetMessageId)
                    },
                    onOpenCommentThread = { sourceMessageId, threadChatId, threadMessageId ->
                        commentOriginChat = chat
                        commentOriginMessageId = sourceMessageId
                        commentThreadChatId = threadChatId
                        openExternalMessage(threadChatId, threadMessageId)
                    },
                    isCommentThread = commentThreadChatId == chat.id,
                    onReplyInAnotherChat = { destination, target ->
                        pendingExternalReply = destination.id to target
                        openChatId = destination.id
                        openedChat = destination
                    },
                    onDeleteChat = {
                        service.deleteChat(chat)
                        openChatId = null
                        openedChat = null
                    },
                    onOpenUserChat = { userId ->
                        service.openPrivateChat(userId) { opened ->
                            openedChat = opened
                            openChatId = opened.id
                        }
                    },
                    onOpenSecretChat = { secretChat ->
                        openedChat = secretChat
                        openChatId = secretChat.id
                    },
                    onBack = {
                        val origin = commentOriginChat
                        if (origin != null && commentThreadChatId == chat.id) {
                            commentOriginChat = null
                            commentThreadChatId = null
                            pendingExternalJump = origin.id to commentOriginMessageId
                            commentOriginMessageId = 0L
                            openedChat = origin
                            openChatId = origin.id
                        } else {
                            openChatId = null
                            openedChat = null
                        }
                    },
                )
            }
        } else {
            val mainContent: @Composable () -> Unit = {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.surface,
                    topBar = {
                        if (headerPosition == HeaderPosition.Top) {
                            BucetagramTopBar(
                                section = section,
                                currentUser = currentUser,
                                connectionStatus = connectionStatus,
                                headerTitleMode = headerTitleMode,
                                customHeaderText = customHeaderText,
                                onOpenDrawer = if (expandedLayout) {
                                    null
                                } else {
                                    { scope.launch { drawerState.open() } }
                                },
                                windowInsets = TopAppBarDefaults.windowInsets,
                            )
                        }
                    },
                    bottomBar = {
                        if (headerPosition == HeaderPosition.Bottom) {
                            BucetagramTopBar(
                                section = section,
                                currentUser = currentUser,
                                connectionStatus = connectionStatus,
                                headerTitleMode = headerTitleMode,
                                customHeaderText = customHeaderText,
                                onOpenDrawer = if (expandedLayout) {
                                    null
                                } else {
                                    { scope.launch { drawerState.open() } }
                                },
                                windowInsets = WindowInsets.navigationBars,
                            )
                        }
                    },
                    floatingActionButton = {
                        if (section == AppSection.Chats) {
                            ExtendedFloatingActionButton(
                                onClick = { showNewChat = true },
                                shape = MaterialTheme.shapes.extraLarge,
                                icon = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_add),
                                        contentDescription = null,
                                    )
                                },
                                text = {
                                    Text(text = stringResource(R.string.new_chat_fab))
                                },
                            )
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .padding(innerPadding)
                            .fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        AnimatedContent(
                            targetState = section,
                            modifier = Modifier
                                .widthIn(max = ExpandedContentMaxWidth)
                                .fillMaxSize(),
                            transitionSpec = {
                                val forward = targetState.ordinal > initialState.ordinal
                                val slideSpec = spring<IntOffset>(
                                    dampingRatio = 0.78f,
                                    stiffness = Spring.StiffnessMediumLow,
                                )
                                val fadeSpec = tween<Float>(durationMillis = 140)
                                if (forward) {
                                    (slideInHorizontally(animationSpec = slideSpec) { it / 4 } +
                                        fadeIn(animationSpec = fadeSpec)) togetherWith
                                        (slideOutHorizontally(animationSpec = slideSpec) { -it / 4 } +
                                            fadeOut(animationSpec = fadeSpec))
                                } else {
                                    (slideInHorizontally(animationSpec = slideSpec) { -it / 4 } +
                                        fadeIn(animationSpec = fadeSpec)) togetherWith
                                        (slideOutHorizontally(animationSpec = slideSpec) { it / 4 } +
                                            fadeOut(animationSpec = fadeSpec))
                                }
                            },
                            label = "sectionTransition",
                        ) { currentSection ->
                            when (currentSection) {
                                AppSection.Chats, AppSection.SavedMessages -> ChatsScreen(
                                    chats = visibleChats,
                                    modifier = Modifier.fillMaxSize(),
                                    folders = visibleFolders,
                                    mainChatListPosition = mainChatListPosition,
                                    selectedFolderId = selectedFolderId,
                                    typingStates = typingStates,
                                    onFolderSelected = { selectedFolderId = it },
                                    onFolderMarkRead = { folder ->
                                        service.markFolderAsRead(folder.id)
                                    },
                                    onFolderEdit = { folder ->
                                        openFolderInSettings(folder, addChats = false)
                                    },
                                    onFolderAddChats = { folder ->
                                        openFolderInSettings(folder, addChats = true)
                                    },
                                    onFolderShare = { folder ->
                                        service.shareChatFolder(
                                            folderId = folder.id,
                                            onError = { message ->
                                                Toast.makeText(
                                                    context,
                                                    message,
                                                    Toast.LENGTH_LONG,
                                                ).show()
                                            },
                                        ) { link ->
                                            val send = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, link)
                                            }
                                            context.startActivity(
                                                Intent.createChooser(send, folderShareTitle),
                                            )
                                        }
                                    },
                                    onFolderHide = { folder ->
                                        onHiddenFolderIdsChange(hiddenFolderIds + folder.id)
                                        if (selectedFolderId == folder.id) {
                                            selectedFolderId = null
                                        }
                                    },
                                    onFolderRemove = { folder ->
                                        if (folder.id in hiddenFolderIds) {
                                            onHiddenFolderIdsChange(hiddenFolderIds - folder.id)
                                        }
                                        service.deleteChatFolder(folder.id)
                                    },
                                    onChatClick = { chat ->
                                        openedChat = null
                                        openChatId = chat.id
                                    },
                                    onChatPinToggle = { chat, pinned ->
                                        service.setChatPinned(chat, pinned, selectedFolderId)
                                    },
                                    onChatMarkRead = service::markChatRead,
                                    onChatMarkUnread = service::markChatUnread,
                                    onChatArchiveToggle = service::setChatArchived,
                                    onChatMute = { chat, seconds ->
                                        service.setChatMuted(chat.id, seconds) { message ->
                                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onChatPreviewChange = { chat, showPreview ->
                                        service.setChatNotificationPreview(
                                            chat.id,
                                            showPreview,
                                        ) { message ->
                                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onChatLeave = service::leaveChat,
                                    onChatDelete = service::deleteChat,
                                )
                                AppSection.Search -> GlobalSearchScreen(
                                    service = service,
                                    onOpenChat = { chat ->
                                        openedChat = chat
                                        openChatId = chat.id
                                    },
                                    onOpenContact = { userId ->
                                        service.openPrivateChat(userId) { chat ->
                                            openedChat = chat
                                            openChatId = chat.id
                                        }
                                    },
                                    onOpenSettings = {
                                        sectionName = AppSection.Settings.name
                                    },
                                    hidePhoneNumbers = hidePhoneNumbers,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                AppSection.Archived -> ArchivedChatsScreen(
                                    chats = archivedChats,
                                    loading = archivedLoading,
                                    onLoad = service::loadArchivedChats,
                                    modifier = Modifier.fillMaxSize(),
                                    typingStates = typingStates,
                                    onChatClick = { chat ->
                                        openedChat = null
                                        openChatId = chat.id
                                    },
                                    onChatPinToggle = { chat, pinned ->
                                        service.setChatPinned(chat, pinned)
                                    },
                                    onChatMarkRead = service::markChatRead,
                                    onChatMarkUnread = service::markChatUnread,
                                    onChatArchiveToggle = service::setChatArchived,
                                    onChatMute = { chat, seconds ->
                                        service.setChatMuted(chat.id, seconds) { message ->
                                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onChatPreviewChange = { chat, showPreview ->
                                        service.setChatNotificationPreview(
                                            chat.id,
                                            showPreview,
                                        ) { message ->
                                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onChatLeave = service::leaveChat,
                                    onChatDelete = service::deleteChat,
                                )
                                AppSection.Contacts -> ContactsScreen(
                                    service = service,
                                    hidePhoneNumbers = hidePhoneNumbers,
                                    onOpenContact = { userId ->
                                        service.openPrivateChat(
                                            userId = userId,
                                            onResult = { chat ->
                                                openedChat = chat
                                                openChatId = chat.id
                                            },
                                            onError = {
                                                Toast.makeText(
                                                    context,
                                                    R.string.contacts_open_failed,
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            },
                                        )
                                    },
                                    onOpenSearch = {
                                        sectionName = AppSection.Search.name
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                                AppSection.Settings -> SettingsScreen(
                                    service = service,
                                    currentUser = currentUser,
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
                                    onDeleteForEveryoneByDefaultChange =
                                        onDeleteForEveryoneByDefaultChange,
                                    rememberChatScrollPosition = rememberChatScrollPosition,
                                    onRememberChatScrollPositionChange =
                                        onRememberChatScrollPositionChange,
                                    hiddenFolderIds = hiddenFolderIds,
                                    onHiddenFolderIdsChange = onHiddenFolderIdsChange,
                                    initialFolderId = settingsFolderId,
                                    initialFolderAddChats = settingsFolderAddChats,
                                    onInitialFolderHandled = {
                                        settingsFolderId = null
                                        settingsFolderAddChats = false
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                    onLogout = onLogout,
                                )
                                AppSection.Help -> HelpScreen(
                                    service = service,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
            if (expandedLayout) {
                PermanentNavigationDrawer(
                    drawerContent = {
                        PermanentDrawerSheet(
                            drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            AppDrawerContent(
                                profile = currentUser,
                                hideName = hideNameInDrawer,
                                section = section,
                                onItemClick = onDrawerItemClick,
                            )
                        }
                    },
                ) { mainContent() }
            } else {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    gesturesEnabled = true,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerShape = RoundedCornerShape(topEnd = 38.dp, bottomEnd = 38.dp),
                            drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            AppDrawerContent(
                                profile = currentUser,
                                hideName = hideNameInDrawer,
                                section = section,
                                onItemClick = onDrawerItemClick,
                            )
                        }
                    },
                ) { mainContent() }
            }
        }
    }

    NewChatFlow(
        service = service,
        visible = showNewChat,
        onDismiss = { showNewChat = false },
        onOpenContacts = {
            showNewChat = false
            sectionName = AppSection.Contacts.name
        },
        onOpenChat = { chat ->
            showNewChat = false
            openedChat = chat
            openChatId = chat.id
        },
    )

    deepLinkInvite?.let { (link, preview) ->
        AlertDialog(
            onDismissRequest = { deepLinkInvite = null },
            title = {
                Text(
                    text = preview.title.ifBlank {
                        stringResource(R.string.join_link_title)
                    },
                )
            },
            text = {
                Column {
                    preview.description?.let { description ->
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Text(
                        text = pluralStringResource(
                            R.plurals.join_link_members,
                            preview.memberCount,
                            preview.memberCount,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (preview.requiresApproval) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.join_link_approval),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deepLinkInvite = null
                        service.joinChatByInviteLink(
                            inviteLink = link,
                            onSuccess = { chat ->
                                sectionName = AppSection.Chats.name
                                openedChat = chat
                                openChatId = chat.id
                            },
                            onRequestSent = {
                                Toast.makeText(
                                    context,
                                    R.string.join_link_request_sent,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                            onError = { message ->
                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                            },
                        )
                    },
                ) {
                    Text(text = stringResource(R.string.join_link_join))
                }
            },
            dismissButton = {
                TextButton(onClick = { deepLinkInvite = null }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }

    sharePayload?.takeIf { !it.isEmpty }?.let { payload ->
        ShareTargetDialog(
            destinations = (chats + archivedChats).distinctBy { it.id },
            payload = payload,
            onDismiss = onShareConsumed,
            onSelect = { destination ->
                val text = payload.text?.trim()?.takeIf { it.isNotEmpty() }
                if (payload.uris.isEmpty()) {
                    if (text != null) {
                        onSendMessage(destination.id, text, null, null, null, false)
                    }
                } else {
                    onSendMedia(
                        destination.id,
                        payload.uris,
                        text,
                        null,
                        false,
                        false,
                        null,
                        false,
                    )
                }
                Toast.makeText(context, R.string.share_target_sent, Toast.LENGTH_SHORT).show()
                openedChat = destination
                openChatId = destination.id
                onShareConsumed()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BucetagramTopBar(
    section: AppSection,
    currentUser: UserProfile?,
    connectionStatus: ConnectionStatus,
    headerTitleMode: HeaderTitleMode,
    customHeaderText: String,
    onOpenDrawer: (() -> Unit)?,
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
) {
    val sectionTitle = stringResource(section.titleRes)
    val brandName = stringResource(R.string.app_name)
    val connectionTitle: String? = when (connectionStatus) {
        ConnectionStatus.Loading -> stringResource(R.string.state_loading)
        ConnectionStatus.Connecting -> stringResource(R.string.state_connecting)
        ConnectionStatus.Ready -> null
    }
    val headerTitle: String? = when (headerTitleMode) {
        HeaderTitleMode.Brand -> brandName
        HeaderTitleMode.FirstName -> currentUser?.displayName
            ?.trim()
            ?.substringBefore(' ')
            ?.takeIf { it.isNotBlank() }
            ?: brandName

        HeaderTitleMode.Username -> currentUser?.username
            ?.takeIf { it.isNotBlank() }
            ?.let { "@$it" }
            ?: currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: brandName

        HeaderTitleMode.FullName -> currentUser?.displayName?.takeIf { it.isNotBlank() } ?: brandName
        HeaderTitleMode.SectionOnly -> null
        HeaderTitleMode.Custom -> customHeaderText.trim().takeIf { it.isNotBlank() } ?: brandName
    }
    val primaryTitle = connectionTitle ?: headerTitle

    TopAppBar(
        windowInsets = windowInsets,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        title = {
            Text(
                text = primaryTitle ?: sectionTitle,
                style = MaterialTheme.typography.titleLargeEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        subtitle = {
            if (primaryTitle != null) {
                Text(
                    text = sectionTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        navigationIcon = {
            if (onOpenDrawer != null) {
                FilledTonalIconButton(onClick = onOpenDrawer) {
                    Icon(
                        painter = painterResource(R.drawable.ic_menu),
                        contentDescription = stringResource(R.string.cd_menu),
                    )
                }
            }
        },
    )
}

@Composable
private fun AppDrawerContent(
    profile: UserProfile?,
    hideName: Boolean,
    section: AppSection,
    onItemClick: (AppSection) -> Unit,
) {
    Column {
        DrawerHeader(
            profile = profile,
            hideName = hideName,
        )
        HorizontalDivider()
        Spacer(modifier = Modifier.height(10.dp))
        AppSection.entries.forEach { item ->
            NavigationDrawerItem(
                label = { Text(text = stringResource(item.titleRes)) },
                selected = section == item,
                onClick = { onItemClick(item) },
                icon = {
                    Icon(
                        painter = painterResource(item.iconRes),
                        contentDescription = null,
                    )
                },
                shape = MaterialTheme.shapes.large,
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
            )
        }
    }
}

@Composable
private fun DrawerHeader(
    profile: UserProfile?,
    hideName: Boolean = false,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(64.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primary,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    val photoPath = profile?.photoPath
                    if (photoPath != null) {
                        AsyncImage(
                            model = File(photoPath),
                            contentDescription = stringResource(R.string.cd_avatar),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } else if (profile != null) {
                        Text(
                            text = profile.initial,
                            style = MaterialTheme.typography.headlineMediumEmphasized,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_person),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (hideName) {
                        stringResource(R.string.app_name)
                    } else {
                        profile?.displayName?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.app_name)
                    },
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!hideName) {
                    val username = profile?.username?.takeIf { it.isNotBlank() }
                    Text(
                        text = username?.let { "@$it" }.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
