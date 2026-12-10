package com.kultri.bucetagram.ui.chats

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kultri.bucetagram.R
import com.kultri.bucetagram.data.TdlibService
import com.kultri.bucetagram.model.ChatMedia
import com.kultri.bucetagram.model.ChatMessage
import com.kultri.bucetagram.model.ChatProfile
import com.kultri.bucetagram.model.ChatProfileMember
import com.kultri.bucetagram.model.ChatSummary
import com.kultri.bucetagram.ui.components.expressivePressScale
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatInfoScreen(
    chat: ChatSummary,
    service: TdlibService,
    hidePhoneNumbers: Boolean = false,
    mediaMessages: List<ChatMessage> = emptyList(),
    onOpenPhoto: (String) -> Unit = {},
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
                    mediaMessages = mediaMessages,
                    onOpenPhoto = onOpenPhoto,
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
    hidePhoneNumbers: Boolean,
    canBlock: Boolean,
    isBlocked: Boolean,
    onBlockClick: () -> Unit,
    modifier: Modifier = Modifier,
    onMemberClick: (ChatProfileMember) -> Unit,
    mediaMessages: List<ChatMessage> = emptyList(),
    onOpenPhoto: (String) -> Unit = {},
    onShowInviteLink: () -> Unit = {},
    canLeave: Boolean = false,
    onLeaveClick: () -> Unit = {},
    onMessageClick: (() -> Unit)? = null,
    onAddMembersClick: () -> Unit = {},
    onShareContactClick: (() -> Unit)? = null,
    canDelete: Boolean = false,
    onDeleteClick: () -> Unit = {},
) {
    val photoMessages = remember(mediaMessages) {
        mediaMessages
            .filter { (it.media as? ChatMedia.Photo)?.isSecret == false }
            .take(40)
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
        if (photoMessages.isNotEmpty()) {
            item(key = "media_header") {
                Text(
                    text = stringResource(R.string.chat_profile_media),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp),
                )
            }
            item(key = "media_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(photoMessages, key = { it.id }) { message ->
                        val photo = message.media as? ChatMedia.Photo ?: return@items
                        val path = photo.path
                        Surface(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable(enabled = path != null) {
                                    path?.let(onOpenPhoto)
                                },
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            if (path != null) {
                                AsyncImage(
                                    model = File(path),
                                    contentDescription = stringResource(R.string.preview_photo),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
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
