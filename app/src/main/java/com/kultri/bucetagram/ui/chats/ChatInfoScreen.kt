package com.kultri.bucetagram.ui.chats

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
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
import com.kultri.bucetagram.model.ChatPermissionsState
import com.kultri.bucetagram.model.ChatProfile
import com.kultri.bucetagram.model.ChatProfileMember
import com.kultri.bucetagram.model.ChatSearchFilter
import com.kultri.bucetagram.model.ChatSummary
import com.kultri.bucetagram.model.ChatTextStyle
import com.kultri.bucetagram.ui.components.DelayedLoadingIndicator
import com.kultri.bucetagram.ui.components.expressivePressScale
import kotlinx.coroutines.delay
import org.drinkless.tdlib.TdApi
import java.io.File
import java.util.Locale
import com.kultri.bucetagram.ui.components.ExpressiveTextField


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatInfoScreen(
    chat: ChatSummary,
    service: TdlibService,
    modifier: Modifier = Modifier,
    hidePhoneNumbers: Boolean = false,
    onOpenPhoto: (String) -> Unit = {},
    onOpenVideo: (String) -> Unit = {},
    initialViewedUserId: Long? = null,
    onBack: () -> Unit,
    onLeaveChat: (() -> Unit)? = null,
    onDeleteChat: (() -> Unit)? = null,
    onShareContact: ((Long) -> Unit)? = null,
    onOpenUserChat: (Long) -> Unit = {},
    onOpenSecretChat: (ChatSummary) -> Unit = {},
) {
    val profiles by service.chatProfiles.collectAsState()
    val context = LocalContext.current
    val exportShareTitle = stringResource(R.string.chat_export_share_title)
    val exportSubject = stringResource(R.string.chat_export_subject, chat.title)
    val blockSuccessMessage = stringResource(R.string.chat_block_success)
    val unblockSuccessMessage = stringResource(R.string.chat_unblock_success)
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
    var showEditInfo by remember(chat.id) { mutableStateOf(false) }
    var showPermissions by remember(chat.id) { mutableStateOf(false) }
    var showAutoDelete by remember(chat.id) { mutableStateOf(false) }
    var joiningChat by remember(chat.id) { mutableStateOf(false) }
    var exportingChat by remember(chat.id) { mutableStateOf(false) }
    var memberRightsTarget by remember(chat.id) {
        mutableStateOf<ChatProfileMember?>(null)
    }
    val contactsState by service.contacts.collectAsState()
    val profileKey = viewedUserId?.let { -it } ?: chat.id
    val isBlocked = blockedOverride ?: chat.isBlocked
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            service.setChatPhoto(
                chatId = chat.id,
                uri = uri,
                onResult = {
                    Toast.makeText(
                        context,
                        R.string.chat_photo_updated,
                        Toast.LENGTH_SHORT,
                    ).show()
                },
                onError = { message ->
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                },
            )
        }
    }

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
    fun requestJoinChat() {
        if (joiningChat) {
            return
        }
        joiningChat = true
        service.joinChat(
            chatId = chat.id,
            onSuccess = { joiningChat = false },
            onError = { message ->
                joiningChat = false
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            },
        )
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
    fun exportChatHistory() {
        if (exportingChat) {
            return
        }
        exportingChat = true
        service.exportChat(
            chat = chat,
            onResult = { file ->
                exportingChat = false
                runCatching {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.files",
                        file,
                    )
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, exportSubject)
                        clipData = ClipData.newRawUri("", uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(
                        Intent.createChooser(sendIntent, exportShareTitle),
                    )
                }.onFailure {
                    Toast.makeText(
                        context,
                        R.string.chat_export_failed,
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            },
            onError = { message ->
                exportingChat = false
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            },
        )
    }
    BackHandler { goBack() }

    val motionScheme = MaterialTheme.motionScheme

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    FilledTonalIconButton(
                        onClick = { goBack() },
                        shapes = IconButtonDefaults.shapes(),
                    ) {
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
                    DelayedLoadingIndicator(modifier = Modifier.size(40.dp))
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
                    onStartSecretChat = viewedUserId?.takeIf { !currentProfile.isDeleted }?.let { userId ->
                        {
                            service.createSecretChat(
                                userId = userId,
                                onSuccess = { secretChat -> onOpenSecretChat(secretChat) },
                                onError = { message ->
                                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                },
                            )
                        }
                    },
                    onAutoDeleteClick = if (
                        profileKey == chat.id &&
                        !currentProfile.isGroup &&
                        !currentProfile.isChannel &&
                        !currentProfile.isDeleted &&
                        !currentProfile.isSavedMessages
                    ) {
                        { showAutoDelete = true }
                    } else {
                        null
                    },
                    autoDeleteSeconds = chat.messageAutoDeleteTime,
                    canExport = viewedUserId == null,
                    exporting = exportingChat,
                    onExportClick = ::exportChatHistory,
                    onShareContactClick = viewedUserId?.let { userId ->
                        { onShareContact?.invoke(userId) }
                    },
                    onAddMembersClick = { showAddMembers = true },
                    onEditInfoClick = { showEditInfo = true },
                    onPermissionsClick = { showPermissions = true },
                    onMemberAdminClick = { member -> memberRightsTarget = member },
                    onJoinChat = ::requestJoinChat,
                    joining = joiningChat,
                    onToggleMute = {
                        val profile = profiles[chat.id]
                        service.setChatMuted(
                            chatId = chat.id,
                            muteForSeconds = if (profile?.isMuted == true) {
                                0
                            } else {
                                Int.MAX_VALUE
                            },
                            onError = { message ->
                                Toast.makeText(
                                    context,
                                    message,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                        )
                    },
                    canDelete = viewedUserId == null && onDeleteChat != null &&
                        !chat.isSavedMessages,
                    onDeleteClick = { showDeleteDialog = true },
                )
            }
        }
    }

    if (showAutoDelete) {
        val options = listOf(
            0 to R.string.chat_auto_delete_off,
            3600 to R.string.chat_auto_delete_hour,
            86400 to R.string.chat_auto_delete_day,
            604800 to R.string.chat_auto_delete_week,
            2592000 to R.string.chat_auto_delete_month,
        )
        AppSheet(onDismissRequest = { showAutoDelete = false }) {
            SheetHeader(
                title = stringResource(R.string.chat_auto_delete_title),
                iconRes = R.drawable.ic_schedule,
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                options.forEach { (seconds, labelRes) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showAutoDelete = false
                                service.setChatMessageAutoDeleteTime(
                                    chatId = chat.id,
                                    seconds = seconds,
                                    onError = { message ->
                                        Toast.makeText(
                                            context,
                                            message,
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    },
                                )
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = chat.messageAutoDeleteTime == seconds,
                            onClick = null,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
    }

    if (showBlockDialog) {
        AppSheet(onDismissRequest = { showBlockDialog = false }) {
            SheetHeader(
                title = stringResource(
                    if (isBlocked) R.string.chat_unblock else R.string.chat_block_confirm_title,
                ),
                iconRes = R.drawable.ic_block,
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
            Text(
                text = stringResource(
                    if (isBlocked) R.string.chat_unblock_confirm_text
                    else R.string.chat_block_confirm_text,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )
            SheetActionItem(
                label = stringResource(
                    if (isBlocked) R.string.chat_unblock else R.string.chat_block_confirm_action,
                ),
                iconRes = R.drawable.ic_block,
                destructive = !isBlocked,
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
                                if (nextBlocked) blockSuccessMessage else unblockSuccessMessage,
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                    )
                },
            )
            SheetActionItem(
                label = stringResource(R.string.action_cancel),
                iconRes = R.drawable.ic_close,
                onClick = { showBlockDialog = false },
            )
        }
    }

    if (showInviteDialog) {
        AppSheet(onDismissRequest = { showInviteDialog = false }) {
            SheetHeader(
                title = stringResource(R.string.chat_invite_link_title),
                iconRes = R.drawable.ic_link,
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
            Box(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            ) {
                when {
                    inviteLoading -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        DelayedLoadingIndicator(modifier = Modifier.size(24.dp))
                    }
                    inviteLink == null -> Text(
                        text = stringResource(R.string.chat_invite_link_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> Text(
                        text = inviteLink.orEmpty(),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
            val link = inviteLink
            if (link != null) {
                SheetActionItem(
                    label = stringResource(R.string.chat_action_copy),
                    iconRes = R.drawable.ic_content_copy,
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
                )
                SheetActionItem(
                    label = stringResource(R.string.chat_action_share),
                    iconRes = R.drawable.ic_share,
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, link)
                        }
                        context.startActivity(Intent.createChooser(intent, null))
                    },
                )
            }
        }
    }

    if (showLeaveDialog) {
        AppSheet(onDismissRequest = { showLeaveDialog = false }) {
            SheetHeader(
                title = stringResource(R.string.chat_leave_confirm_title),
                iconRes = R.drawable.ic_logout,
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
            Text(
                text = stringResource(R.string.chat_leave_confirm_text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )
            SheetActionItem(
                label = stringResource(R.string.chat_leave_action),
                iconRes = R.drawable.ic_logout,
                destructive = true,
                onClick = {
                    showLeaveDialog = false
                    onLeaveChat?.invoke()
                },
            )
            SheetActionItem(
                label = stringResource(R.string.action_cancel),
                iconRes = R.drawable.ic_close,
                onClick = { showLeaveDialog = false },
            )
        }
    }

    if (showAddMembers) {
        val existingIds = profiles[chat.id]?.members.orEmpty().map { it.userId }.toSet()
        val candidates = contactsState.contacts.filter { it.userId !in existingIds }
        AppSheet(
            onDismissRequest = {
                showAddMembers = false
                selectedNewMembers = emptySet()
            },
        ) {
            SheetHeader(
                title = stringResource(R.string.chat_add_members_title),
                iconRes = R.drawable.ic_person_add,
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
            when {
                contactsState.isLoading && candidates.isEmpty() -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    DelayedLoadingIndicator(modifier = Modifier.size(24.dp))
                }
                candidates.isEmpty() -> Text(
                    text = stringResource(R.string.chat_add_members_empty),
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
            SheetActions(
                confirmLabelRes = R.string.action_add,
                confirmEnabled = selectedNewMembers.isNotEmpty(),
                onConfirm = {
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
                cancelLabelRes = R.string.action_cancel,
                onCancel = {
                    showAddMembers = false
                    selectedNewMembers = emptySet()
                },
            )
        }
    }

    if (showDeleteDialog) {
        AppSheet(onDismissRequest = { showDeleteDialog = false }) {
            SheetHeader(
                title = stringResource(R.string.chat_blocked_delete_title),
                iconRes = R.drawable.ic_delete,
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
            Text(
                text = stringResource(R.string.chat_blocked_delete_text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )
            SheetActionItem(
                label = stringResource(R.string.chat_blocked_delete_action),
                iconRes = R.drawable.ic_delete,
                destructive = true,
                onClick = {
                    showDeleteDialog = false
                    onDeleteChat?.invoke()
                },
            )
            SheetActionItem(
                label = stringResource(R.string.action_cancel),
                iconRes = R.drawable.ic_close,
                onClick = { showDeleteDialog = false },
            )
        }
    }

    val currentProfile = profiles[chat.id]
    if (showEditInfo && currentProfile != null) {
        EditChatInfoDialog(
            profile = currentProfile,
            onDismiss = { showEditInfo = false },
            onChangePhoto = { photoPicker.launch("image/*") },
            onSave = { title, description ->
                showEditInfo = false
                service.setChatTitle(
                    chatId = chat.id,
                    title = title,
                    onError = { message ->
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    },
                )
                service.setChatDescription(
                    chatId = chat.id,
                    description = description,
                    onError = { message ->
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    },
                )
            },
        )
    }
    if (showPermissions && currentProfile != null) {
        ChatPermissionsDialog(
            permissions = currentProfile.permissions ?: ChatPermissionsState(),
            isForum = currentProfile.isForum,
            onDismiss = { showPermissions = false },
            onSave = { permissions ->
                showPermissions = false
                service.setChatPermissions(
                    chatId = chat.id,
                    permissions = permissions,
                    onResult = {
                        Toast.makeText(
                            context,
                            R.string.chat_permissions_updated,
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                    onError = { message ->
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    },
                )
            },
        )
    }
    memberRightsTarget?.let { member ->
        MemberRightsDialog(
            member = member,
            isChannel = currentProfile?.isChannel == true,
            isForum = currentProfile?.isForum == true,
            onDismiss = { memberRightsTarget = null },
            onSave = { rights ->
                memberRightsTarget = null
                service.setChatMemberRights(
                    chatId = chat.id,
                    userId = member.userId,
                    rights = rights,
                    onResult = {
                        Toast.makeText(
                            context,
                            R.string.chat_manage_member_updated,
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                    onError = { message ->
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    },
                )
            },
        )
    }
}

@Composable
private fun EditChatInfoDialog(
    profile: ChatProfile,
    onDismiss: () -> Unit,
    onChangePhoto: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var title by remember(profile.key) { mutableStateOf(profile.title) }
    var description by remember(profile.key) {
        mutableStateOf(profile.description.orEmpty())
    }
    AppSheet(onDismissRequest = onDismiss) {
        SheetHeader(
            title = stringResource(
                if (profile.isChannel) {
                    R.string.chat_manage_edit_channel
                } else {
                    R.string.chat_manage_edit_group
                },
            ),
            subtitle = profile.title,
            iconRes = R.drawable.ic_edit,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ExpressiveTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(text = stringResource(R.string.chat_manage_title)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            ExpressiveTextField(
                value = description,
                onValueChange = { description = it },
                label = {
                    Text(text = stringResource(R.string.chat_manage_description))
                },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(onClick = onChangePhoto) {
                Icon(
                    painter = painterResource(R.drawable.ic_photo_camera),
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.chat_manage_change_photo))
            }
        }
        SheetActions(
            confirmLabelRes = R.string.action_save,
            confirmEnabled = title.isNotBlank(),
            onConfirm = { onSave(title.trim(), description.trim()) },
            cancelLabelRes = R.string.action_cancel,
            onCancel = onDismiss,
        )
    }
}

@Composable
private fun ChatPermissionsDialog(
    permissions: ChatPermissionsState,
    isForum: Boolean,
    onDismiss: () -> Unit,
    onSave: (ChatPermissionsState) -> Unit,
) {
    var state by remember(permissions) { mutableStateOf(permissions) }
    AppSheet(onDismissRequest = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.chat_manage_permissions),
            iconRes = R.drawable.ic_lock,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            item {
                PermissionToggleRow(
                    label = stringResource(R.string.chat_permission_send_messages),
                    checked = state.canSendBasicMessages,
                    onCheckedChange = {
                        state = state.copy(canSendBasicMessages = it)
                    },
                )
            }
            item {
                PermissionToggleRow(
                    label = stringResource(R.string.chat_permission_send_media),
                    checked = state.canSendMedia,
                    onCheckedChange = { state = state.copy(canSendMedia = it) },
                )
            }
            item {
                PermissionToggleRow(
                    label = stringResource(R.string.chat_permission_send_polls),
                    checked = state.canSendPolls,
                    onCheckedChange = { state = state.copy(canSendPolls = it) },
                )
            }
            item {
                PermissionToggleRow(
                    label = stringResource(R.string.chat_permission_link_previews),
                    checked = state.canAddLinkPreviews,
                    onCheckedChange = {
                        state = state.copy(canAddLinkPreviews = it)
                    },
                )
            }
            item {
                PermissionToggleRow(
                    label = stringResource(R.string.chat_permission_react),
                    checked = state.canReactToMessages,
                    onCheckedChange = {
                        state = state.copy(canReactToMessages = it)
                    },
                )
            }
            item {
                PermissionToggleRow(
                    label = stringResource(R.string.chat_permission_change_info),
                    checked = state.canChangeInfo,
                    onCheckedChange = { state = state.copy(canChangeInfo = it) },
                )
            }
            item {
                PermissionToggleRow(
                    label = stringResource(R.string.chat_permission_invite),
                    checked = state.canInviteUsers,
                    onCheckedChange = { state = state.copy(canInviteUsers = it) },
                )
            }
            item {
                PermissionToggleRow(
                    label = stringResource(R.string.chat_permission_pin),
                    checked = state.canPinMessages,
                    onCheckedChange = { state = state.copy(canPinMessages = it) },
                )
            }
            if (isForum) {
                item {
                    PermissionToggleRow(
                        label = stringResource(R.string.chat_permission_topics),
                        checked = state.canCreateTopics,
                        onCheckedChange = {
                            state = state.copy(canCreateTopics = it)
                        },
                    )
                }
            }
        }
        SheetActions(
            confirmLabelRes = R.string.action_save,
            onConfirm = { onSave(state) },
            cancelLabelRes = R.string.action_cancel,
            onCancel = onDismiss,
        )
    }
}

@Composable
private fun MemberRightsDialog(
    member: ChatProfileMember,
    isChannel: Boolean,
    isForum: Boolean,
    onDismiss: () -> Unit,
    onSave: (TdApi.ChatAdministratorRights?) -> Unit,
) {
    var changeInfo by remember(member.userId) { mutableStateOf(true) }
    var deleteMessages by remember(member.userId) { mutableStateOf(true) }
    var inviteUsers by remember(member.userId) { mutableStateOf(true) }
    var pinMessages by remember(member.userId) { mutableStateOf(true) }
    var manageTopics by remember(member.userId) { mutableStateOf(isForum) }
    var postMessages by remember(member.userId) { mutableStateOf(isChannel) }
    var promoteMembers by remember(member.userId) { mutableStateOf(false) }
    var anonymous by remember(member.userId) { mutableStateOf(false) }
    val canDismissAdmin = member.isAdministrator && member.canBeEdited
    AppSheet(onDismissRequest = onDismiss) {
        SheetHeader(
            title = member.displayName,
            iconRes = R.drawable.ic_person,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            item {
                PermissionToggleRow(
                    label = stringResource(R.string.chat_right_change_info),
                    checked = changeInfo,
                    onCheckedChange = { changeInfo = it },
                )
            }
            item {
                PermissionToggleRow(
                    label = stringResource(R.string.chat_right_delete_messages),
                    checked = deleteMessages,
                    onCheckedChange = { deleteMessages = it },
                )
            }
            item {
                PermissionToggleRow(
                    label = stringResource(R.string.chat_right_invite_users),
                    checked = inviteUsers,
                    onCheckedChange = { inviteUsers = it },
                )
            }
            item {
                PermissionToggleRow(
                    label = stringResource(R.string.chat_right_pin_messages),
                    checked = pinMessages,
                    onCheckedChange = { pinMessages = it },
                )
            }
            item {
                PermissionToggleRow(
                    label = stringResource(R.string.chat_right_promote_members),
                    checked = promoteMembers,
                    onCheckedChange = { promoteMembers = it },
                )
            }
            if (isForum) {
                item {
                    PermissionToggleRow(
                        label = stringResource(R.string.chat_right_manage_topics),
                        checked = manageTopics,
                        onCheckedChange = { manageTopics = it },
                    )
                }
            }
            if (isChannel) {
                item {
                    PermissionToggleRow(
                        label = stringResource(R.string.chat_right_post_messages),
                        checked = postMessages,
                        onCheckedChange = { postMessages = it },
                    )
                }
            }
            item {
                PermissionToggleRow(
                    label = stringResource(R.string.chat_right_anonymous),
                    checked = anonymous,
                    onCheckedChange = { anonymous = it },
                )
            }
        }
        if (canDismissAdmin) {
            SheetActionItem(
                label = stringResource(R.string.chat_right_dismiss_admin),
                iconRes = R.drawable.ic_delete,
                destructive = true,
                onClick = { onSave(null) },
            )
        }
        SheetActions(
            confirmLabelRes = R.string.action_save,
            onConfirm = {
                onSave(
                    TdApi.ChatAdministratorRights(
                        true,
                        changeInfo,
                        isChannel && postMessages,
                        false,
                        deleteMessages,
                        inviteUsers,
                        false,
                        pinMessages,
                        manageTopics,
                        promoteMembers,
                        false,
                        false,
                        false,
                        false,
                        false,
                        false,
                        false,
                        anonymous,
                    ),
                )
            },
            cancelLabelRes = if (canDismissAdmin) null else R.string.action_cancel,
            onCancel = onDismiss,
        )
    }
}

@Composable
private fun PermissionToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun autoDeleteLabel(seconds: Int): String = when (seconds) {
    0 -> stringResource(R.string.chat_auto_delete_off)
    3600 -> stringResource(R.string.chat_auto_delete_hour)
    86400 -> stringResource(R.string.chat_auto_delete_day)
    604800 -> stringResource(R.string.chat_auto_delete_week)
    2592000 -> stringResource(R.string.chat_auto_delete_month)
    else -> pluralStringResource(R.plurals.chat_auto_delete_custom, seconds, seconds)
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
    onStartSecretChat: (() -> Unit)? = null,
    onAutoDeleteClick: (() -> Unit)? = null,
    autoDeleteSeconds: Int = 0,
    canExport: Boolean = false,
    exporting: Boolean = false,
    onExportClick: (() -> Unit)? = null,
    onAddMembersClick: () -> Unit = {},
    onEditInfoClick: () -> Unit = {},
    onPermissionsClick: () -> Unit = {},
    onMemberAdminClick: (ChatProfileMember) -> Unit = {},
    onJoinChat: () -> Unit = {},
    joining: Boolean = false,
    onToggleMute: () -> Unit = {},
    onShareContactClick: (() -> Unit)? = null,
    canDelete: Boolean = false,
    onDeleteClick: () -> Unit = {},
) {
    val showSharedMedia = profile.key == chat.id && !profile.isDeleted
    val tabs = remember(profile.isGroup) {
        ProfileTab.entries.filter { profile.isGroup || it != ProfileTab.Members }
    }
    var selectedTabName by rememberSaveable(profile.key) {
        mutableStateOf(
            if (profile.isGroup) ProfileTab.Members.name else ProfileTab.Media.name,
        )
    }
    LaunchedEffect(tabs) {
        if (tabs.none { it.name == selectedTabName }) {
            selectedTabName = tabs.first().name
        }
    }
    val selectedTab = tabs.firstOrNull { it.name == selectedTabName } ?: tabs.first()
    var mediaResults by remember(profile.key) {
        mutableStateOf<Map<ProfileTab, List<ChatMessage>>>(emptyMap())
    }
    var mediaLoading by remember(profile.key) { mutableStateOf(false) }
    var memberSearch by rememberSaveable(profile.key) { mutableStateOf("") }
    var memberSearchIds by remember(profile.key) { mutableStateOf<List<Long>>(emptyList()) }
    var memberSearchLoading by remember(profile.key) { mutableStateOf(false) }
    var memberSearchToken by remember(profile.key) { mutableStateOf(0) }

    LaunchedEffect(profile.key, memberSearch) {
        val token = memberSearchToken + 1
        memberSearchToken = token
        val query = memberSearch.trim()
        if (query.isEmpty()) {
            memberSearchIds = emptyList()
            memberSearchLoading = false
            return@LaunchedEffect
        }
        memberSearchLoading = true
        delay(300)
        service.searchChatMembers(chat.id, query) { ids ->
            if (memberSearchToken == token) {
                memberSearchIds = ids
                memberSearchLoading = false
            }
        }
    }
    val memberSearchResults = remember(profile.members, memberSearchIds) {
        val byId = profile.members.associateBy { it.userId }
        memberSearchIds.mapNotNull { byId[it] }
    }

    LaunchedEffect(profile.key, selectedTab, showSharedMedia) {
        if (!showSharedMedia || selectedTab == ProfileTab.Members) {
            mediaLoading = false
            return@LaunchedEffect
        }
        val filter = selectedTab.filter ?: return@LaunchedEffect
        if (mediaResults.containsKey(selectedTab)) {
            return@LaunchedEffect
        }
        mediaLoading = true
        service.searchChatMessages(chat.id, "", filter) { results ->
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
        if (
            (profile.isGroup || profile.isChannel) &&
            !profile.isMember &&
            !profile.isDeleted
        ) {
            item(key = "membership_actions") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when {
                        profile.joinRequestPending -> FilledTonalButton(
                            onClick = {},
                            shapes = ButtonDefaults.shapes(),
                            enabled = false,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    if (profile.isChannel) {
                                        R.string.chat_channel_request_sent
                                    } else {
                                        R.string.chat_group_request_sent
                                    },
                                ),
                            )
                        }
                        !profile.membershipKnown || joining -> FilledTonalButton(
                            onClick = {},
                            shapes = ButtonDefaults.shapes(),
                            enabled = false,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            DelayedLoadingIndicator(modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(
                                    when {
                                        joining && profile.isChannel ->
                                            R.string.chat_channel_joining
                                        joining -> R.string.chat_group_joining
                                        profile.isChannel -> R.string.chat_channel_loading
                                        else -> R.string.chat_group_loading
                                    },
                                ),
                            )
                        }
                        else -> Button(
                            onClick = onJoinChat,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_person_add),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    when {
                                        profile.joinByRequest && profile.isChannel ->
                                            R.string.chat_channel_request_join
                                        profile.joinByRequest ->
                                            R.string.chat_group_request_join
                                        profile.isChannel -> R.string.chat_channel_join
                                        else -> R.string.chat_group_join
                                    },
                                ),
                            )
                        }
                    }
                    if (profile.isChannel || profile.isGroup) {
                        FilledTonalButton(
                            onClick = onToggleMute,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (profile.isMuted) {
                                        R.drawable.ic_volume_up
                                    } else {
                                        R.drawable.ic_volume_off
                                    },
                                ),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    if (profile.isMuted) {
                                        R.string.chat_channel_unmute
                                    } else {
                                        R.string.chat_channel_mute
                                    },
                                ),
                            )
                        }
                    }
                }
            }
        }
        if ((profile.isGroup || profile.isChannel) && profile.isMember) {
            item(key = "management_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(
                            if (profile.isChannel) {
                                R.string.chat_manage_channel
                            } else {
                                R.string.chat_manage_group
                            },
                        ),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                    )
                }
            }
            if (profile.canManage) {
                item(key = "edit_info") {
                    ListItem(
                        headlineContent = {
                            Text(text = stringResource(R.string.chat_manage_edit))
                        },
                        leadingContent = {
                            Icon(
                                painter = painterResource(R.drawable.ic_edit),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                        colors = ListItemDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.background,
                        ),
                        modifier = Modifier.clickable(onClick = onEditInfoClick),
                    )
                }
                item(key = "permissions") {
                    ListItem(
                        headlineContent = {
                            Text(text = stringResource(R.string.chat_manage_permissions))
                        },
                        supportingContent = {
                            Text(
                                text = stringResource(
                                    R.string.chat_manage_permissions_description,
                                ),
                            )
                        },
                        leadingContent = {
                            Icon(
                                painter = painterResource(R.drawable.ic_lock),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                        colors = ListItemDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.background,
                        ),
                        modifier = Modifier.clickable(onClick = onPermissionsClick),
                    )
                }
            }
        }
        if ((profile.isGroup || profile.isChannel) && profile.isMember) {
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
        if (canLeave && profile.isMember && (profile.isGroup || profile.isChannel)) {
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
        val secretAction = onStartSecretChat
        if (secretAction != null && !profile.isGroup && !profile.isChannel && !profile.isDeleted) {
            item(key = "start_secret_chat") {
                ListItem(
                    headlineContent = {
                        Text(text = stringResource(R.string.chat_profile_secret_chat))
                    },
                    leadingContent = {
                        Icon(
                            painter = painterResource(R.drawable.ic_lock),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    colors = ListItemDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    modifier = Modifier.clickable(onClick = secretAction),
                )
            }
        }
        val autoDeleteAction = onAutoDeleteClick
        if (autoDeleteAction != null) {
            item(key = "auto_delete") {
                ListItem(
                    headlineContent = {
                        Text(text = stringResource(R.string.chat_auto_delete_title))
                    },
                    supportingContent = {
                        Text(text = autoDeleteLabel(autoDeleteSeconds))
                    },
                    leadingContent = {
                        Icon(
                            painter = painterResource(R.drawable.ic_schedule),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    colors = ListItemDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    modifier = Modifier.clickable(onClick = autoDeleteAction),
                )
            }
        }
        val exportAction = onExportClick
        if (
            canExport &&
            exportAction != null &&
            profile.key == chat.id &&
            !profile.isDeleted
        ) {
            item(key = "export_chat") {
                ListItem(
                    headlineContent = {
                        Text(
                            text = stringResource(
                                if (exporting) {
                                    R.string.chat_export_exporting
                                } else {
                                    R.string.chat_export_title
                                },
                            ),
                        )
                    },
                    supportingContent = {
                        Text(text = stringResource(R.string.chat_export_supporting))
                    },
                    leadingContent = {
                        if (exporting) {
                            DelayedLoadingIndicator(modifier = Modifier.size(20.dp))
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.ic_download),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    colors = ListItemDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    modifier = Modifier.clickable(
                        enabled = !exporting,
                        onClick = exportAction,
                    ),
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
        if (showSharedMedia) {
            item(key = "profile_tabs_divider") {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
            item(key = "profile_tabs") {
                Column {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(tabs, key = { it.name }) { tab ->
                            FilterChip(
                                selected = selectedTab == tab,
                                onClick = { selectedTabName = tab.name },
                                label = { Text(text = stringResource(tab.titleRes)) },
                                shapes = FilterChipDefaults.shapes(),
                            )
                        }
                    }
                    if (selectedTab != ProfileTab.Members && mediaLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            DelayedLoadingIndicator(modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
            if (selectedTab == ProfileTab.Members) {
                val searching = memberSearch.isNotBlank()
                item(key = "members_search") {
                    MembersSearchField(
                        query = memberSearch,
                        onQueryChange = { memberSearch = it },
                    )
                }
                item(key = "members_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.chat_profile_members),
                            style = MaterialTheme.typography.titleMediumEmphasized,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = profile.memberCount.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        if (profile.canManageMembers) {
                            FilledTonalIconButton(
                                onClick = onAddMembersClick,
                                shapes = IconButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_person_add),
                                    contentDescription = stringResource(
                                        R.string.chat_profile_add_member,
                                    ),
                                )
                            }
                        }
                    }
                }
                when {
                    searching && memberSearchLoading -> item(key = "members_search_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            DelayedLoadingIndicator(
                                modifier = Modifier.size(24.dp),
                                contentDescription = stringResource(
                                    R.string.chat_profile_members_loading,
                                ),
                            )
                        }
                    }
                    searching && memberSearchResults.isEmpty() -> item(
                        key = "members_search_empty",
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.chat_profile_search_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    else -> {
                        val members = if (searching) memberSearchResults else profile.members
                        if (members.isEmpty()) {
                            item(key = "members_empty") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (profile.isLoading) {
                                        DelayedLoadingIndicator(
                                            modifier = Modifier.size(24.dp),
                                            contentDescription = stringResource(
                                                R.string.chat_profile_members_loading,
                                            ),
                                        )
                                    } else {
                                        Text(
                                            text = stringResource(
                                                R.string.chat_profile_members_hidden,
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        } else {
                            items(members, key = { it.userId }) { member ->
                                Column(modifier = Modifier.animateItem()) {
                                    MemberRow(
                                        member = member,
                                        hidePhoneNumbers = hidePhoneNumbers,
                                        onClick = { onMemberClick(member) },
                                        onAdminClick = if (
                                            profile.canPromoteMembers &&
                                            !member.isOwner &&
                                            (!member.isAdministrator || member.canBeEdited)
                                        ) {
                                            { onMemberAdminClick(member) }
                                        } else {
                                            null
                                        },
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(start = 76.dp))
                                }
                            }
                        }
                    }
                }
                if (!searching && profile.membersHasMore) {
                    item(key = "members_more") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            FilledTonalButton(
                                onClick = { service.loadMoreChatMembers(chat.id) },
                                shapes = ButtonDefaults.shapes(),
                                enabled = !profile.membersLoading,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                if (profile.membersLoading) {
                                    DelayedLoadingIndicator(
                                        modifier = Modifier.size(18.dp),
                                        contentDescription = stringResource(
                                            R.string.chat_profile_members_loading,
                                        ),
                                    )
                                } else {
                                    Text(text = stringResource(R.string.chat_profile_load_more))
                                }
                            }
                        }
                    }
                }
            }
            val mediaItems = mediaResults[selectedTab].orEmpty()
            if (selectedTab != ProfileTab.Members && !mediaLoading) {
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
                        ProfileTab.Media -> {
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
                        ProfileTab.Files -> items(mediaItems, key = { it.id }) { message ->
                            SharedFileRow(message = message, service = service)
                        }
                        ProfileTab.Links -> items(mediaItems, key = { it.id }) { message ->
                            SharedLinkRow(message = message)
                        }
                        ProfileTab.Voice -> items(mediaItems, key = { it.id }) { message ->
                            val voice = message.media as? ChatMedia.Voice ?: return@items
                            SharedVoiceRow(
                                message = message,
                                voice = voice,
                                service = service,
                            )
                        }
                        ProfileTab.Members -> Unit
                    }
                }
            }
        }

    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MembersSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        shape = SearchBarDefaults.inputFieldShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        SearchBarDefaults.InputField(
            query = query,
            onQueryChange = onQueryChange,
            onSearch = { keyboard?.hide() },
            expanded = false,
            onExpandedChange = {},
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(text = stringResource(R.string.chat_profile_search_members))
            },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null,
                )
            },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.action_cancel),
                        )
                    }
                }
            } else {
                null
            },
        )
    }
}

private enum class ProfileTab(
    val titleRes: Int,
    val filter: ChatSearchFilter? = null,
) {
    Members(R.string.chat_profile_members),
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
    val videoNote = message.media as? ChatMedia.VideoNote
    if (photo == null && video == null && videoNote == null) {
        return
    }
    if (photo?.isSecret == true || video?.isSecret == true || videoNote?.isSecret == true) {
        return
    }
    val previewPath = photo?.path
        ?: video?.thumbnailPath
        ?: video?.path
        ?: videoNote?.thumbnailPath
        ?: videoNote?.path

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
        } else if (videoNote != null) {
            val path = videoNote.path
            if (path != null) {
                onOpenVideo(path)
            } else {
                service.downloadFile(videoNote.fileId) { downloaded ->
                    if (downloaded != null) {
                        onOpenVideo(downloaded)
                    }
                }
            }
        }
    }
    val isVideo = video != null || videoNote != null
    val duration = video?.duration ?: videoNote?.duration ?: 0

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
                        if (isVideo) R.string.preview_video else R.string.preview_photo,
                    ),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    painter = painterResource(
                        if (isVideo) R.drawable.ic_videocam else R.drawable.ic_image,
                    ),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isVideo) {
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
                if (duration > 0) {
                    Text(
                        text = formatDuration(duration),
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
                DelayedLoadingIndicator(modifier = Modifier.size(20.dp))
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
                DelayedLoadingIndicator(modifier = Modifier.size(20.dp))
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
            DelayedLoadingIndicator(modifier = Modifier.size(20.dp))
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
    onAdminClick: (() -> Unit)? = null,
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
                    member.roleLabel(),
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
        if (onAdminClick != null) {
            IconButton(onClick = onAdminClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_more_vert),
                    contentDescription = stringResource(R.string.chat_manage_member_options),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ChatProfileMember.roleLabel(): String? {
    return when {
        isOwner -> stringResource(R.string.chat_manage_owner)
        isAdministrator -> stringResource(R.string.chat_manage_admin)
        else -> null
    }
}
