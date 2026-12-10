package com.kultri.bucetagram.ui.chats

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.kultri.bucetagram.R
import com.kultri.bucetagram.data.TdlibService
import com.kultri.bucetagram.model.ChatMedia
import com.kultri.bucetagram.model.ChatMessage
import com.kultri.bucetagram.model.ChatProfile
import com.kultri.bucetagram.model.ChatProfileMember
import com.kultri.bucetagram.model.ChatSearchFilter
import com.kultri.bucetagram.model.ChatSummary
import com.kultri.bucetagram.model.ChatTextStyle
import com.kultri.bucetagram.ui.components.expressivePressScale
import java.io.File
import java.util.Locale


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatInfoScreen(
    chat: ChatSummary,
    service: TdlibService,
    hidePhoneNumbers: Boolean = false,
    onOpenPhoto: (String) -> Unit = {},
    onOpenVideo: (String) -> Unit = {},
    initialViewedUserId: Long? = null,
    onBack: () -> Unit,
    onLeaveChat: (() -> Unit)? = null,
    onDeleteChat: (() -> Unit)? = null,
    onShareContact: ((Long) -> Unit)? = null,
    onOpenUserChat: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val profiles by service.chatProfiles.collectAsState()
    val context = LocalContext.current
    var viewedUserId by remember(chat.id) { mutableStateOf(initialViewedUserId) }
    var showBlockDialog by remember(chat.id) { mutableStateOf(false) }
    var blockedOverride by remember(chat.id) { mutableStateOf<Boolean?>(null) }
    var showInviteDialog by remember(chat.id) { mutableStateOf(false) }
    var inviteLink by remember(chat.id) { mutableStateOf<String?>(null) }
    var inviteLoading by remember(chat.id) { mutableStateOf(false) }
    var showLeaveDialog by remember(chat.id) { mutableStateOf(false) }
    var showAddMembers by remember(chat.id) { mutableStateOf(false) }
    var selectedNewMembers by remember(chat.id) { mutableStateOf<Set<Long>>(emptySet()) }
    var showDeleteDialog by remember(chat.id) { mutableStateOf(false) }
    val contactsState by service.contacts.collectAsState()
    val profileKey = viewedUserId?.let { -it } ?: chat.id
    val isBlocked = blockedOverride ?: chat.isBlocked

    LaunchedEffect(chat.isBlocked) {
        blockedOverride = null
    }

    LaunchedEffect(chat.id) {
        service.loadChatProfile(chat.id)
    }
    LaunchedEffect(viewedUserId) {
        viewedUserId?.let { userId -> service.loadUserProfile(userId) }
    }
    LaunchedEffect(showAddMembers) {
        if (showAddMembers) {
            service.loadContacts()
        }
    }

    fun goBack() {
        if (viewedUserId != null) {
            viewedUserId = null
        } else {
            onBack()
        }
    }
    fun openInviteLink() {
        showInviteDialog = true
        if (inviteLink == null && !inviteLoading) {
            inviteLoading = true
            service.loadInviteLink(chat.id) { link ->
                inviteLink = link
                inviteLoading = false
                if (link == null) {
                    Toast.makeText(
                        context,
                        R.string.chat_invite_link_unavailable,
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }
    BackHandler { goBack() }

    val motionScheme = MaterialTheme.motionScheme

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    FilledTonalIconButton(onClick = { goBack() }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                title = {
                    Text(
                        text = stringResource(
                            if (viewedUserId != null) R.string.chat_profile_user_title
                            else R.string.chat_profile_title,
                        ),
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        },
    ) { innerPadding ->
        AnimatedContent(
            targetState = profileKey,
            transitionSpec = {
                val forward = targetState < initialState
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
            label = "chatProfileTransition",
        ) { key ->
            val currentProfile = profiles[key]
            if (currentProfile == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingIndicator(modifier = Modifier.size(40.dp))
                }
            } else {
                ProfileContent(
                    profile = currentProfile,
                    chat = chat,
                    service = service,
                    hidePhoneNumbers = hidePhoneNumbers,
                    canBlock = viewedUserId == null && !chat.isSavedMessages,
                    isBlocked = isBlocked,
                    onBlockClick = { showBlockDialog = true },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    onMemberClick = { member ->
                        viewedUserId = member.userId
                    },
                    onOpenPhoto = onOpenPhoto,
                    onOpenVideo = onOpenVideo,
                    onShowInviteLink = ::openInviteLink,
                    canLeave = viewedUserId == null && onLeaveChat != null,
                    onLeaveClick = { showLeaveDialog = true },
                    onMessageClick = viewedUserId?.let { userId ->
                        { onOpenUserChat(userId) }
                    },
                    onShareContactClick = viewedUserId?.let { userId ->
                        { onShareContact?.invoke(userId) }
                    },
                    onAddMembersClick = { showAddMembers = true },
                    canDelete = viewedUserId == null && onDeleteChat != null &&
                        !chat.isSavedMessages,
                    onDeleteClick = { showDeleteDialog = true },
                )
            }
        }
    }

    if (showBlockDialog) {
        AlertDialog(
            onDismissRequest = { showBlockDialog = false },
            title = {
                Text(
                    text = stringResource(
                        if (isBlocked) R.string.chat_unblock else R.string.chat_block_confirm_title,
                    ),
                )
            },
            text = {
                Text(
                    text = stringResource(
                        if (isBlocked) R.string.chat_unblock_confirm_text
                        else R.string.chat_block_confirm_text,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBlockDialog = false
                        val nextBlocked = !isBlocked
                        blockedOverride = nextBlocked
                        service.setChatBlocked(
                            chatId = chat.id,
                            blocked = nextBlocked,
                            onError = { message ->
                                blockedOverride = null
                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                            },
                            onSuccess = {
                                Toast.makeText(
                                    context,
                                    context.getString(
                                        if (nextBlocked) {
                                            R.string.chat_block_success
                                        } else {
                                            R.string.chat_unblock_success
                                        },
                                    ),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                        )
                    },
                ) {
                    Text(
                        text = stringResource(
                            if (isBlocked) R.string.chat_unblock else R.string.chat_block_confirm_action,
                        ),
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockDialog = false }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showInviteDialog) {
        AlertDialog(
            onDismissRequest = { showInviteDialog = false },
            title = { Text(text = stringResource(R.string.chat_invite_link_title)) },
            text = {
                when {
                    inviteLoading -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        LoadingIndicator(modifier = Modifier.size(24.dp))
                    }
                    inviteLink == null -> Text(
                        text = stringResource(R.string.chat_invite_link_unavailable),
                    )
                    else -> Text(
                        text = inviteLink.orEmpty(),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            },
            confirmButton = {
                val link = inviteLink
                if (link != null) {
                    TextButton(
                        onClick = {
                            val clipboard = context.getSystemService(
                                Context.CLIPBOARD_SERVICE,
                            ) as? ClipboardManager
                            clipboard?.setPrimaryClip(
                                ClipData.newPlainText(link, link),
                            )
                            Toast.makeText(
                                context,
                                R.string.chat_invite_link_copied,
                                Toast.LENGTH_SHORT,
                            ).show()
                            showInviteDialog = false
                        },
                    ) {
                        Text(text = stringResource(R.string.chat_action_copy))
                    }
                }
            },
            dismissButton = {
                if (inviteLink != null) {
                    TextButton(
                        onClick = {
                            val link = inviteLink.orEmpty()
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, link)
                            }
                            context.startActivity(Intent.createChooser(intent, null))
                        },
                    ) {
                        Text(text = stringResource(R.string.chat_action_share))
                    }
                }
            },
        )
    }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text(text = stringResource(R.string.chat_leave_confirm_title)) },
            text = { Text(text = stringResource(R.string.chat_leave_confirm_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLeaveDialog = false
                        onLeaveChat?.invoke()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.chat_leave_action),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showAddMembers) {
        val existingIds = profiles[chat.id]?.members.orEmpty().map { it.userId }.toSet()
        val candidates = contactsState.contacts.filter { it.userId !in existingIds }
        AlertDialog(
            onDismissRequest = {
                showAddMembers = false
                selectedNewMembers = emptySet()
            },
            title = { Text(text = stringResource(R.string.chat_add_members_title)) },
            text = {
                when {
                    contactsState.isLoading && candidates.isEmpty() -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        LoadingIndicator(modifier = Modifier.size(24.dp))
                    }
                    candidates.isEmpty() -> Text(
                        text = stringResource(R.string.chat_add_members_empty),
                    )
                    else -> LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(candidates, key = { it.userId }) { contact ->
                            val checked = contact.userId in selectedNewMembers
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedNewMembers = if (checked) {
                                            selectedNewMembers - contact.userId
                                        } else {
                                            selectedNewMembers + contact.userId
                                        }
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = null,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = contact.displayName,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = selectedNewMembers.isNotEmpty(),
                    onClick = {
                        val ids = selectedNewMembers.toList()
                        showAddMembers = false
                        selectedNewMembers = emptySet()
                        service.addChatMembers(
                            chatId = chat.id,
                            userIds = ids,
                            onError = { message ->
                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                            },
                        )
                        Toast.makeText(
                            context,
                            R.string.chat_add_members_success,
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Text(text = stringResource(R.string.action_add))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddMembers = false
                        selectedNewMembers = emptySet()
                    },
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(text = stringResource(R.string.chat_blocked_delete_title)) },
            text = { Text(text = stringResource(R.string.chat_blocked_delete_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteChat?.invoke()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.chat_blocked_delete_action),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun ProfileContent(
    profile: ChatProfile,
    chat: ChatSummary,
    service: TdlibService,
    hidePhoneNumbers: Boolean,
    canBlock: Boolean,
    isBlocked: Boolean,
    onBlockClick: () -> Unit,
    modifier: Modifier = Modifier,
    onMemberClick: (ChatProfileMember) -> Unit,
    onOpenPhoto: (String) -> Unit = {},
    onOpenVideo: (String) -> Unit = {},
    onShowInviteLink: () -> Unit = {},
    canLeave: Boolean = false,
    onLeaveClick: () -> Unit = {},
    onMessageClick: (() -> Unit)? = null,
    onAddMembersClick: () -> Unit = {},
    onShareContactClick: (() -> Unit)? = null,
    canDelete: Boolean = false,
    onDeleteClick: () -> Unit = {},
) {
    val showSharedMedia = profile.key == chat.id && !profile.isDeleted
    var selectedTabName by rememberSaveable(profile.key) {
        mutableStateOf(SharedMediaTab.Media.name)
    }
    val selectedTab = SharedMediaTab.valueOf(selectedTabName)
    var mediaResults by remember(profile.key) {
        mutableStateOf<Map<SharedMediaTab, List<ChatMessage>>>(emptyMap())
    }
    var mediaLoading by remember(profile.key) { mutableStateOf(false) }

    LaunchedEffect(profile.key, selectedTab, showSharedMedia) {
        if (!showSharedMedia) {
            mediaLoading = false
            return@LaunchedEffect
        }
        if (mediaResults.containsKey(selectedTab)) {
            return@LaunchedEffect
        }
        mediaLoading = true
        service.searchChatMessages(chat.id, "", selectedTab.filter) { results ->
            mediaResults = mediaResults + (selectedTab to results)
            mediaLoading = false
        }
    }

    val messageAction = onMessageClick
    LazyColumn(modifier = modifier) {
        item(key = "header") {
            ProfileHeader(profile = profile, onPhotoClick = onOpenPhoto)
        }
        item(key = "info") {
            Column {
                if (!profile.bio.isNullOrBlank()) {
                    ProfileDetail(
                        label = stringResource(R.string.chat_profile_bio),
                        value = profile.bio,
                    )
                }
                if (!profile.description.isNullOrBlank()) {
                    ProfileDetail(
                        label = stringResource(R.string.chat_profile_description),
                        value = profile.description,
                    )
                }
                if (!profile.username.isNullOrBlank()) {
                    ProfileDetail(
                        label = stringResource(R.string.chat_profile_username),
                        value = "@${profile.username}",
                    )
                }
                if (!hidePhoneNumbers && !profile.phoneNumber.isNullOrBlank()) {
                    ProfileDetail(
                        label = stringResource(R.string.chat_profile_phone),
                        value = profile.phoneNumber,
                    )
                }
                if (!profile.identifier.isNullOrBlank()) {
                    ProfileDetail(
                        label = stringResource(R.string.chat_profile_id),
                        value = profile.identifier,
                    )
                }
                if (!profile.music.isNullOrBlank()) {
                    ProfileDetail(
                        label = stringResource(R.string.chat_profile_music),
                        value = profile.music,
                        iconRes = R.drawable.ic_volume_up,
                    )
                }
                if (!profile.pinnedChannel.isNullOrBlank()) {
                    ProfileDetail(
                        label = stringResource(R.string.chat_profile_pinned_channel),
                        value = profile.pinnedChannel,
                        iconRes = R.drawable.ic_chat,
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            }
        }
        if (showSharedMedia) {
            item(key = "media_tabs") {
                Column {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(SharedMediaTab.entries, key = { it.name }) { tab ->
                            FilterChip(
                                selected = selectedTab == tab,
                                onClick = { selectedTabName = tab.name },
                                label = { Text(text = stringResource(tab.titleRes)) },
                            )
                        }
                    }
                    if (mediaLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            LoadingIndicator(modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
            val mediaItems = mediaResults[selectedTab].orEmpty()
            if (!mediaLoading) {
                if (mediaItems.isEmpty()) {
                    item(key = "media_empty") {
                        Text(
                            text = stringResource(R.string.chat_profile_shared_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                        )
                    }
                } else {
                    when (selectedTab) {
                        SharedMediaTab.Media -> {
                            val rows = mediaItems.chunked(3)
                            items(rows, key = { row -> "media_${row.first().id}" }) { row ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    row.forEach { message ->
                                        SharedMediaTile(
                                            message = message,
                                            service = service,
                                            onOpenPhoto = onOpenPhoto,
                                            onOpenVideo = onOpenVideo,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    repeat(3 - row.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        SharedMediaTab.Files -> items(mediaItems, key = { it.id }) { message ->
                            SharedFileRow(message = message, service = service)
                        }
                        SharedMediaTab.Links -> items(mediaItems, key = { it.id }) { message ->
                            SharedLinkRow(message = message)
                        }
                        SharedMediaTab.Voice -> items(mediaItems, key = { it.id }) { message ->
                            val voice = message.media as? ChatMedia.Voice ?: return@items
                            SharedVoiceRow(
                                message = message,
                                voice = voice,
                                service = service,
                            )
                        }
                    }
                }
            }
        }
        if (
            messageAction != null &&
            !profile.isGroup &&
            !profile.isChannel &&
            !profile.isDeleted
        ) {
            item(key = "message") {
                ListItem(
                    headlineContent = {
                        Text(text = stringResource(R.string.chat_profile_send_message))
                    },
                    leadingContent = {
                        Icon(
                            painter = painterResource(R.drawable.ic_send),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    colors = ListItemDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    modifier = Modifier.clickable(onClick = messageAction),
                )
            }
        }
        val shareAction = onShareContactClick
        if (shareAction != null && !profile.isGroup && !profile.isChannel && !profile.isDeleted) {
            item(key = "share_contact") {
                ListItem(
                    headlineContent = {
                        Text(text = stringResource(R.string.chat_profile_share_contact))
                    },
                    leadingContent = {
                        Icon(
                            painter = painterResource(R.drawable.ic_share),
                            contentDescription = null,
                        )
                    },
                    colors = ListItemDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    modifier = Modifier.clickable(onClick = shareAction),
                )
            }
        }
        if (canBlock && !profile.isGroup && !profile.isChannel && !profile.isDeleted) {
            item(key = "block") {
                ListItem(
                    headlineContent = {
                        Text(
                            text = stringResource(
                                if (isBlocked) R.string.chat_unblock else R.string.chat_block,
                            ),
                        )
                    },
                    leadingContent = {
                        Icon(
                            painter = painterResource(R.drawable.ic_block),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                    },
                    colors = ListItemDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    modifier = Modifier.clickable(onClick = onBlockClick),
                )
            }
        }
        if (canDelete && !profile.isGroup && !profile.isChannel && !profile.isDeleted) {
            item(key = "delete_chat") {
                ListItem(
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.chat_list_delete),
                            color = MaterialTheme.colorScheme.error,
                        )
                    },
                    leadingContent = {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                    },
                    colors = ListItemDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    modifier = Modifier.clickable(onClick = onDeleteClick),
                )
            }
        }
        if (profile.isGroup || profile.isChannel) {
            item(key = "invite_link") {
                ListItem(
                    headlineContent = {
                        Text(text = stringResource(R.string.chat_profile_invite_link))
                    },
                    supportingContent = {
                        Text(text = stringResource(R.string.chat_invite_link_share))
                    },
                    leadingContent = {
                        Icon(
                            painter = painterResource(R.drawable.ic_link),
                            contentDescription = null,
                        )
                    },
                    colors = ListItemDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    modifier = Modifier.clickable(onClick = onShowInviteLink),
                )
            }
        }
        if (canLeave && (profile.isGroup || profile.isChannel)) {
            item(key = "leave") {
                ListItem(
                    headlineContent = {
                        Text(
                            text = stringResource(
                                if (profile.isChannel) {
                                    R.string.chat_leave_channel
                                } else {
                                    R.string.chat_leave_group
                                },
                            ),
                            color = MaterialTheme.colorScheme.error,
                        )
                    },
                    leadingContent = {
                        Icon(
                            painter = painterResource(R.drawable.ic_logout),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                    },
                    colors = ListItemDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    modifier = Modifier.clickable(onClick = onLeaveClick),
                )
            }
        }
        if (profile.isGroup) {
            item(key = "members_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.chat_profile_members),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                    )
                    Text(
                        text = profile.memberCount.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FilledTonalIconButton(onClick = onAddMembersClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_person_add),
                            contentDescription = stringResource(R.string.chat_profile_add_member),
                        )
                    }
                }
            }
            if (profile.members.isEmpty()) {
                item(key = "members_empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (profile.isLoading) {
                            LoadingIndicator(modifier = Modifier.size(24.dp))
                        } else {
                            Text(
                                text = stringResource(R.string.chat_profile_members_hidden),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(profile.members, key = { it.userId }) { member ->
                    MemberRow(
                        member = member,
                        hidePhoneNumbers = hidePhoneNumbers,
                        onClick = { onMemberClick(member) },
                    )
                    HorizontalDivider(modifier = Modifier.padding(start = 76.dp))
                }
            }
        }
    }
}

private enum class SharedMediaTab(
    val titleRes: Int,
    val filter: ChatSearchFilter,
) {
    Media(R.string.chat_profile_media, ChatSearchFilter.Media),
    Files(R.string.chat_profile_files, ChatSearchFilter.Files),
    Links(R.string.chat_profile_links, ChatSearchFilter.Links),
    Voice(R.string.chat_profile_voice, ChatSearchFilter.Voice),
}

@Composable
private fun SharedMediaTile(
    message: ChatMessage,
    service: TdlibService,
    onOpenPhoto: (String) -> Unit,
    onOpenVideo: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val photo = message.media as? ChatMedia.Photo
    val video = message.media as? ChatMedia.Video
    if (photo == null && video == null) {
        return
    }
    if (photo?.isSecret == true || video?.isSecret == true) {
        return
    }
    val previewPath = photo?.path ?: video?.thumbnailPath ?: video?.path

    fun open() {
        if (photo != null) {
            val path = photo.path
            if (path != null) {
                onOpenPhoto(path)
            } else {
                service.downloadFile(photo.fileId) { downloaded ->
                    if (downloaded != null) {
                        onOpenPhoto(downloaded)
                    }
                }
            }
        } else if (video != null) {
            val path = video.path
            if (path != null) {
                onOpenVideo(path)
            } else {
                service.downloadFile(video.fileId) { downloaded ->
                    if (downloaded != null) {
                        onOpenVideo(downloaded)
                    }
                }
            }
        }
    }

    Surface(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .clickable { open() },
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (previewPath != null) {
                AsyncImage(
                    model = File(previewPath),
                    contentDescription = stringResource(
                        if (video != null) R.string.preview_video else R.string.preview_photo,
                    ),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    painter = painterResource(
                        if (video != null) R.drawable.ic_videocam else R.drawable.ic_image,
                    ),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (video != null) {
                Surface(
                    modifier = Modifier.size(34.dp),
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_play),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.padding(8.dp),
                    )
                }
                if (video.duration > 0) {
                    Text(
                        text = formatDuration(video.duration),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .background(
                                Color.Black.copy(alpha = 0.55f),
                                RoundedCornerShape(6.dp),
                            )
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SharedMediaLeadingIcon(iconRes: Int) {
    Surface(
        modifier = Modifier.size(40.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun SharedFileRow(
    message: ChatMessage,
    service: TdlibService,
) {
    val context = LocalContext.current
    val media = message.media ?: return
    val document = media as? ChatMedia.Document
    val audio = media as? ChatMedia.Audio
    if (document == null && audio == null) {
        return
    }
    val fileName = document?.fileName
        ?: audio?.fileName
        ?: message.text.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.chat_profile_file)
    val mimeType = document?.mimeType
    val size = document?.size ?: 0L
    var loading by remember(message.id) { mutableStateOf(false) }

    fun open(path: String) {
        openDownloadedFile(context, path, mimeType)
    }

    fun openFile() {
        val path = media.path
        if (path != null) {
            open(path)
            return
        }
        loading = true
        service.downloadFile(media.fileId) { downloaded ->
            loading = false
            if (downloaded != null) {
                open(downloaded)
            } else {
                Toast.makeText(
                    context,
                    R.string.chat_profile_file_open_failed,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    ListItem(
        headlineContent = {
            Text(
                text = fileName,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Text(
                text = listOfNotNull(
                    formatFileSize(size).takeIf { it.isNotBlank() },
                    message.time.takeIf { it.isNotBlank() },
                ).joinToString(" · "),
            )
        },
        leadingContent = {
            SharedMediaLeadingIcon(R.drawable.ic_insert_drive_file)
        },
        trailingContent = {
            if (loading) {
                LoadingIndicator(modifier = Modifier.size(20.dp))
            } else {
                Icon(
                    painter = painterResource(
                        if (media.path != null) {
                            R.drawable.ic_chevron_right
                        } else {
                            R.drawable.ic_download
                        },
                    ),
                    contentDescription = null,
                )
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(enabled = !loading) { openFile() },
    )
    HorizontalDivider(modifier = Modifier.padding(start = 72.dp))
}

@Composable
private fun SharedLinkRow(message: ChatMessage) {
    val context = LocalContext.current
    val link = remember(message) { message.firstLink() } ?: return
    ListItem(
        headlineContent = {
            Text(
                text = link,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Text(text = message.time)
        },
        leadingContent = {
            SharedMediaLeadingIcon(R.drawable.ic_link)
        },
        trailingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
            }.onFailure {
                Toast.makeText(
                    context,
                    R.string.chat_profile_link_open_failed,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        },
    )
    HorizontalDivider(modifier = Modifier.padding(start = 72.dp))
}

@Composable
private fun SharedVoiceRow(
    message: ChatMessage,
    voice: ChatMedia.Voice,
    service: TdlibService,
) {
    val context = LocalContext.current
    var player by remember(voice.fileId) { mutableStateOf<MediaPlayer?>(null) }
    var playing by remember(voice.fileId) { mutableStateOf(false) }
    var loading by remember(voice.fileId) { mutableStateOf(false) }
    val currentPlayer by rememberUpdatedState(player)

    DisposableEffect(voice.fileId) {
        onDispose {
            currentPlayer?.release()
        }
    }

    fun start(path: String) {
        val created = MediaPlayer()
        runCatching {
            created.setDataSource(path)
            created.prepare()
            created.start()
        }.onSuccess {
            created.setOnCompletionListener { completed ->
                playing = false
                player = null
                completed.release()
            }
            player?.release()
            player = created
            playing = true
        }.onFailure {
            created.release()
            loading = false
            Toast.makeText(
                context,
                R.string.chat_profile_media_open_failed,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun toggle() {
        val active = player
        if (active != null) {
            if (playing) {
                active.pause()
                playing = false
            } else {
                active.start()
                playing = true
            }
            return
        }
        val path = voice.path
        if (path != null) {
            start(path)
            return
        }
        loading = true
        service.downloadFile(voice.fileId) { downloaded ->
            loading = false
            if (downloaded != null) {
                start(downloaded)
            } else {
                Toast.makeText(
                    context,
                    R.string.chat_profile_media_open_failed,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    ListItem(
        headlineContent = {
            Text(text = stringResource(R.string.chat_profile_voice_message))
        },
        supportingContent = {
            Text(
                text = listOf(formatDuration(voice.duration), message.time)
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
            )
        },
        leadingContent = {
            SharedMediaLeadingIcon(R.drawable.ic_mic)
        },
        trailingContent = {
            if (loading) {
                LoadingIndicator(modifier = Modifier.size(20.dp))
            } else {
                IconButton(onClick = { toggle() }) {
                    Icon(
                        painter = painterResource(
                            if (playing) R.drawable.ic_pause else R.drawable.ic_play,
                        ),
                        contentDescription = stringResource(
                            if (playing) {
                                R.string.chat_profile_pause_voice
                            } else {
                                R.string.chat_profile_play_voice
                            },
                        ),
                    )
                }
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable { toggle() },
    )
    HorizontalDivider(modifier = Modifier.padding(start = 72.dp))
}

private fun ChatMessage.firstLink(): String? {
    val entity = textEntities.firstOrNull {
        it.style == ChatTextStyle.Url || it.style == ChatTextStyle.TextUrl
    }
    if (entity != null) {
        val directUrl = entity.url?.takeIf { it.isNotBlank() }
        if (directUrl != null) {
            return directUrl
        }
        val start = entity.offset.coerceIn(0, text.length)
        val end = (entity.offset + entity.length).coerceIn(start, text.length)
        val entityText = text.substring(start, end).takeIf { it.isNotBlank() }
        if (entityText != null) {
            return entityText
        }
    }
    return Regex("https?://[^\\s]+").find(text)?.value
}

private fun openDownloadedFile(context: Context, path: String, mimeType: String?) {
    runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.files",
            File(path),
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(
            context,
            R.string.chat_profile_file_open_failed,
            Toast.LENGTH_SHORT,
        ).show()
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) {
        return ""
    }
    val units = arrayOf("B", "KB", "MB", "GB")
    var value = bytes.toDouble()
    var unitIndex = 0
    while (value >= 1024 && unitIndex < units.lastIndex) {
        value /= 1024
        unitIndex++
    }
    return if (unitIndex == 0) {
        "$bytes B"
    } else {
        String.format(Locale.getDefault(), "%.1f %s", value, units[unitIndex])
    }
}

private fun formatDuration(seconds: Int): String {
    val safeSeconds = seconds.coerceAtLeast(0)
    return "%d:%02d".format(safeSeconds / 60, safeSeconds % 60)
}

@Composable
private fun ProfileHeader(profile: ChatProfile, onPhotoClick: (String) -> Unit = {}) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val headerPhotoPath = profile.photoPath
        Surface(
            modifier = Modifier
                .size(104.dp)
                .then(
                    if (headerPhotoPath != null) {
                        Modifier.clickable { onPhotoClick(headerPhotoPath) }
                    } else {
                        Modifier
                    },
                ),
            shape = MaterialTheme.shapes.extraLarge,
            color = if (profile.isGroup) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.primaryContainer
            },
        ) {
            Box(contentAlignment = Alignment.Center) {
                val photoPath = profile.photoPath
                if (profile.isSavedMessages) {
                    Icon(
                        painter = painterResource(R.drawable.ic_bookmark),
                        contentDescription = null,
                        modifier = Modifier.size(52.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                } else if (profile.isDeleted) {
                    Icon(
                        painter = painterResource(R.drawable.ic_person),
                        contentDescription = null,
                        modifier = Modifier.size(52.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                } else if (photoPath != null) {
                    AsyncImage(
                        model = File(photoPath),
                        contentDescription = stringResource(R.string.cd_avatar),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                } else if (profile.isGroup) {
                    Icon(
                        painter = painterResource(R.drawable.ic_group),
                        contentDescription = null,
                        modifier = Modifier.size(52.dp),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                } else {
                    Text(
                        text = profile.initial,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.size(14.dp))
        Text(
            text = profile.title,
            style = MaterialTheme.typography.headlineSmallEmphasized,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val typeLabel = when {
            profile.isDeleted -> stringResource(R.string.chat_profile_deleted_user)
            profile.isChannel -> stringResource(R.string.search_channel_label)
            profile.isGroup -> stringResource(R.string.search_group_label)
            else -> stringResource(R.string.chat_profile_user_type)
        }
        if (!profile.isSavedMessages) {
            Text(
                text = typeLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (profile.username.isNullOrBlank() && profile.phoneNumber.isNullOrBlank() &&
            profile.identifier.isNullOrBlank() && profile.isLoading
        ) {
            Spacer(modifier = Modifier.size(12.dp))
            LoadingIndicator(modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun ProfileDetail(
    label: String,
    value: String,
    iconRes: Int? = null,
) {
    val leading: (@Composable () -> Unit)? = if (iconRes != null) {
        {
            Icon(
                painter = painterResource(iconRes),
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
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingContent = leading,
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
    )
}

@Composable
private fun MemberRow(
    member: ChatProfileMember,
    hidePhoneNumbers: Boolean,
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
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier.size(44.dp),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                val photoPath = member.photoPath
                if (member.isDeleted) {
                    Icon(
                        painter = painterResource(R.drawable.ic_person),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                } else if (photoPath != null) {
                    AsyncImage(
                        model = File(photoPath),
                        contentDescription = stringResource(R.string.cd_avatar),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Text(
                        text = member.displayName.trim().take(1).uppercase().ifBlank { "?" },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = member.displayName,
                style = MaterialTheme.typography.titleMediumEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val supporting = if (member.isDeleted) {
                stringResource(R.string.chat_profile_deleted_user)
            } else {
                listOfNotNull(
                    member.username?.takeIf { it.isNotBlank() }?.let { "@$it" },
                    member.phoneNumber?.takeIf { !hidePhoneNumbers && it.isNotBlank() },
                ).joinToString(" · ")
            }
            if (supporting.isNotBlank()) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
