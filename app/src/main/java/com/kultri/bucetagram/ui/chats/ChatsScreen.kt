package com.kultri.bucetagram.ui.chats

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kultri.bucetagram.R
import com.kultri.bucetagram.model.ChatFolderSummary
import com.kultri.bucetagram.model.ChatSummary
import com.kultri.bucetagram.ui.components.EmptyState
import com.kultri.bucetagram.ui.components.chatFolderIconRes
import com.kultri.bucetagram.ui.components.expressivePressScale
import com.kultri.bucetagram.ui.components.rememberLongPressHaptic
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ArchivedChatsScreen(
    chats: List<ChatSummary>,
    loading: Boolean,
    onLoad: () -> Unit,
    modifier: Modifier = Modifier,
    typingStates: Map<Long, String> = emptyMap(),
    onChatClick: (ChatSummary) -> Unit = {},
    onChatPinToggle: (ChatSummary, Boolean) -> Unit = { _, _ -> },
    onChatMarkRead: (ChatSummary) -> Unit = {},
    onChatMarkUnread: (ChatSummary) -> Unit = {},
    onChatArchiveToggle: (ChatSummary, Boolean) -> Unit = { _, _ -> },
    onChatMute: (ChatSummary, Int) -> Unit = { _, _ -> },
    onChatPreviewChange: (ChatSummary, Boolean) -> Unit = { _, _ -> },
    onChatLeave: (ChatSummary) -> Unit = {},
    onChatDelete: (ChatSummary) -> Unit = {},
) {
    LaunchedEffect(Unit) {
        onLoad()
    }
    if (chats.isEmpty()) {
        if (loading) {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                LoadingIndicator(modifier = Modifier.size(36.dp))
            }
        } else {
            EmptyState(
                title = stringResource(R.string.chats_archived_empty_title),
                description = stringResource(R.string.chats_archived_empty_description),
                modifier = modifier,
            )
        }
        return
    }
    ChatsScreen(
        chats = chats,
        modifier = modifier,
        typingStates = typingStates,
        onChatClick = onChatClick,
        onChatPinToggle = onChatPinToggle,
        onChatMarkRead = onChatMarkRead,
        onChatMarkUnread = onChatMarkUnread,
        onChatArchiveToggle = onChatArchiveToggle,
        onChatMute = onChatMute,
        onChatPreviewChange = onChatPreviewChange,
        onChatLeave = onChatLeave,
        onChatDelete = onChatDelete,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsScreen(
    chats: List<ChatSummary>,
    modifier: Modifier = Modifier,
    folders: List<ChatFolderSummary> = emptyList(),
    mainChatListPosition: Int = 0,
    selectedFolderId: Int? = null,
    typingStates: Map<Long, String> = emptyMap(),
    onFolderSelected: (Int?) -> Unit = {},
    onFolderMarkRead: (ChatFolderSummary) -> Unit = {},
    onFolderEdit: (ChatFolderSummary) -> Unit = {},
    onFolderAddChats: (ChatFolderSummary) -> Unit = {},
    onFolderShare: (ChatFolderSummary) -> Unit = {},
    onFolderHide: (ChatFolderSummary) -> Unit = {},
    onFolderRemove: (ChatFolderSummary) -> Unit = {},
    onChatClick: (ChatSummary) -> Unit = {},
    onChatPinToggle: (ChatSummary, Boolean) -> Unit = { _, _ -> },
    onChatMarkRead: (ChatSummary) -> Unit = {},
    onChatMarkUnread: (ChatSummary) -> Unit = {},
    onChatArchiveToggle: (ChatSummary, Boolean) -> Unit = { _, _ -> },
    onChatMute: (ChatSummary, Int) -> Unit = { _, _ -> },
    onChatPreviewChange: (ChatSummary, Boolean) -> Unit = { _, _ -> },
    onChatLeave: (ChatSummary) -> Unit = {},
    onChatDelete: (ChatSummary) -> Unit = {},
) {
    var menuFolderId by remember { mutableStateOf<Int?>(null) }
    var notificationTarget by remember { mutableStateOf<ChatSummary?>(null) }
    var removeTarget by remember { mutableStateOf<ChatFolderSummary?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    fun dismissSheet(then: () -> Unit = {}) {
        scope.launch {
            sheetState.hide()
            menuFolderId = null
            then()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (folders.isNotEmpty()) {
            FolderChipRow(
                folders = folders,
                mainChatListPosition = mainChatListPosition,
                selectedFolderId = selectedFolderId,
                onSelected = onFolderSelected,
                onFolderLongPress = { menuFolderId = it.id },
            )
        }
        if (chats.isEmpty()) {
            EmptyState(
                title = stringResource(
                    if (selectedFolderId != null) {
                        R.string.chats_folder_empty_title
                    } else {
                        R.string.chats_empty_title
                    },
                ),
                description = stringResource(
                    if (selectedFolderId != null) {
                        R.string.chats_folder_empty_description
                    } else {
                        R.string.chats_empty_description
                    },
                ),
                modifier = Modifier.weight(1f),
            )
            return@Column
        }
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 8.dp,
                top = 8.dp,
                end = 8.dp,
                bottom = 104.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(chats, key = { it.id }) { chat ->
                ChatRow(
                    chat = chat,
                    typingText = typingStates[chat.id],
                    modifier = Modifier.animateItem(),
                    onClick = { onChatClick(chat) },
                    onPinToggle = { onChatPinToggle(chat, it) },
                    onMarkRead = { onChatMarkRead(chat) },
                    onMarkUnread = { onChatMarkUnread(chat) },
                    onArchiveToggle = { onChatArchiveToggle(chat, it) },
                    onNotifications = { notificationTarget = chat },
                    onLeave = { onChatLeave(chat) },
                    onDelete = { onChatDelete(chat) },
                )
            }
        }
    }

    val menuFolder = folders.firstOrNull { it.id == menuFolderId }
    if (menuFolder != null) {
        ModalBottomSheet(
            onDismissRequest = { menuFolderId = null },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            FolderActionSheet(
                folder = menuFolder,
                onMarkRead = {
                    dismissSheet()
                    onFolderMarkRead(menuFolder)
                },
                onEdit = {
                    dismissSheet()
                    onFolderEdit(menuFolder)
                },
                onAddChats = {
                    dismissSheet()
                    onFolderAddChats(menuFolder)
                },
                onShare = {
                    dismissSheet()
                    onFolderShare(menuFolder)
                },
                onHide = {
                    dismissSheet()
                    onFolderHide(menuFolder)
                },
                onRemove = {
                    dismissSheet { removeTarget = menuFolder }
                },
            )
        }
    }

    notificationTarget?.let { chat ->
        ChatNotificationSheet(
            chatTitle = chat.title,
            isMuted = chat.isMuted,
            muteForSeconds = chat.muteForSeconds,
            showPreview = chat.showPreview,
            onDismiss = { notificationTarget = null },
            onSelectMute = { seconds -> onChatMute(chat, seconds) },
            onTogglePreview = { showPreview -> onChatPreviewChange(chat, showPreview) },
        )
    }

    removeTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { removeTarget = null },
            title = { Text(text = stringResource(R.string.chats_folder_remove)) },
            text = { Text(text = stringResource(R.string.chats_folder_remove_confirm, target.title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        removeTarget = null
                        onFolderRemove(target)
                    },
                ) {
                    Text(
                        text = stringResource(R.string.chats_folder_remove),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { removeTarget = null }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

private data class FolderChip(
    val id: Int?,
    val folder: ChatFolderSummary?,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderChipRow(
    folders: List<ChatFolderSummary>,
    mainChatListPosition: Int,
    selectedFolderId: Int?,
    onSelected: (Int?) -> Unit,
    onFolderLongPress: (ChatFolderSummary) -> Unit,
) {
    val haptic = rememberLongPressHaptic()
    val chips = remember(folders, mainChatListPosition) {
        val mainPosition = mainChatListPosition.coerceIn(0, folders.size)
        val result = mutableListOf<FolderChip>()
        var folderIndex = 0
        for (position in 0..folders.size) {
            if (position == mainPosition) {
                result.add(FolderChip(id = null, folder = null))
            } else if (folderIndex < folders.size) {
                val folder = folders[folderIndex]
                result.add(FolderChip(id = folder.id, folder = folder))
                folderIndex += 1
            }
        }
        result
    }
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(chips, key = { it.id ?: -1 }) { chip ->
            val folder = chip.folder
            val selected = chip.id == selectedFolderId
            val interactionSource = remember { MutableInteractionSource() }
            val containerColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "folderChipContainer",
            )
            val contentColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "folderChipContent",
            )
            Surface(
                modifier = Modifier
                    .expressivePressScale(interactionSource)
                    .clip(RoundedCornerShape(50))
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        onClick = { onSelected(chip.id) },
                        onLongClick = {
                            folder?.let {
                                haptic()
                                onFolderLongPress(it)
                            }
                        },
                    ),
                shape = RoundedCornerShape(50),
                color = containerColor,
                contentColor = contentColor,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (folder != null) {
                        val iconRes = chatFolderIconRes(folder.icon)
                        if (iconRes != null) {
                            Icon(
                                painter = painterResource(iconRes),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        } else if (folder.emoji.isNotBlank()) {
                            Text(
                                text = folder.emoji,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                    Text(
                        text = folder?.title ?: stringResource(R.string.chats_folder_all),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (folder != null && folder.unreadCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                        ) {
                            Text(
                                text = folder.unreadCount.toString(),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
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
private fun FolderActionSheet(
    folder: ChatFolderSummary,
    onMarkRead: () -> Unit,
    onEdit: () -> Unit,
    onAddChats: () -> Unit,
    onShare: () -> Unit,
    onHide: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialShapes.Cookie4Sided.toShape(),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                val iconRes = chatFolderIconRes(folder.icon)
                if (iconRes != null) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp),
                    )
                } else {
                    Text(
                        text = folder.emoji.ifBlank { "📁" },
                        style = MaterialTheme.typography.titleLargeEmphasized,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folder.title,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (folder.unreadCount > 0) {
                        stringResource(R.string.chats_folder_unread_count, folder.unreadCount)
                    } else {
                        stringResource(R.string.chats_folder_no_unread)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        if (folder.unreadCount > 0) {
            FolderActionItem(
                iconRes = R.drawable.ic_done_all,
                labelRes = R.string.chats_folder_mark_read,
                onClick = onMarkRead,
            )
        }
        FolderActionItem(
            iconRes = R.drawable.ic_edit,
            labelRes = R.string.chats_folder_edit,
            onClick = onEdit,
        )
        FolderActionItem(
            iconRes = R.drawable.ic_add,
            labelRes = R.string.chats_folder_add_chats,
            onClick = onAddChats,
        )
        FolderActionItem(
            iconRes = R.drawable.ic_share,
            labelRes = R.string.chats_folder_share,
            onClick = onShare,
        )
        FolderActionItem(
            iconRes = R.drawable.ic_visibility_off,
            labelRes = R.string.chats_folder_hide,
            onClick = onHide,
        )
        FolderActionItem(
            iconRes = R.drawable.ic_delete,
            labelRes = R.string.chats_folder_remove,
            onClick = onRemove,
            destructive = true,
        )
    }
}

@Composable
private fun FolderActionItem(
    iconRes: Int,
    labelRes: Int,
    onClick: () -> Unit,
    destructive: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    ListItem(
        headlineContent = {
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.bodyLargeEmphasized,
                color = if (destructive) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
        },
        leadingContent = {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (destructive) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier
            .expressivePressScale(interactionSource)
            .clip(MaterialTheme.shapes.medium)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            ),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatRow(
    chat: ChatSummary,
    modifier: Modifier = Modifier,
    typingText: String? = null,
    onClick: () -> Unit,
    onPinToggle: (Boolean) -> Unit,
    onMarkRead: () -> Unit,
    onMarkUnread: () -> Unit,
    onArchiveToggle: (Boolean) -> Unit,
    onNotifications: () -> Unit,
    onLeave: () -> Unit,
    onDelete: () -> Unit,
) {
    var showMenu by remember(chat.id) { mutableStateOf(false) }
    val haptic = rememberLongPressHaptic()
    val interactionSource = remember { MutableInteractionSource() }
    val highlighted = chat.unreadCount > 0 || chat.isPinned
    val rowColor = if (highlighted) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        Color.Transparent
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .expressivePressScale(interactionSource)
                .clip(MaterialTheme.shapes.large)
                .background(rowColor)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = onClick,
                    onLongClick = {
                        haptic()
                        showMenu = true
                    },
                )
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(52.dp),
                shape = MaterialTheme.shapes.medium,
                color = if (chat.isGroup) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    val photoPath = chat.photoPath
                    if (chat.isSavedMessages) {
                        Icon(
                            painter = painterResource(R.drawable.ic_bookmark),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    } else if (photoPath != null) {
                        AsyncImage(
                            model = File(photoPath),
                            contentDescription = stringResource(R.string.cd_avatar),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } else if (chat.isGroup) {
                        Icon(
                            painter = painterResource(R.drawable.ic_group),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    } else {
                        Text(
                            text = chat.initial,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = chat.title,
                        style = if (highlighted) {
                            MaterialTheme.typography.titleMediumEmphasized
                        } else {
                            MaterialTheme.typography.titleMedium
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (chat.isPinned) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            painter = painterResource(R.drawable.ic_push_pin),
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (chat.isMuted) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            painter = painterResource(R.drawable.ic_volume_off),
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = typingText ?: chat.lastMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (typingText != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (chat.lastMessageOutgoing) {
                        Icon(
                            painter = painterResource(
                                if (chat.lastMessageRead) R.drawable.ic_done_all else R.drawable.ic_done,
                            ),
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = if (chat.lastMessageRead) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                    }
                    Text(
                        text = chat.time,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (highlighted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                if (chat.unreadCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Text(
                            text = chat.unreadCount.toString(),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                } else if (chat.isMarkedAsUnread) {
                    Surface(
                        modifier = Modifier.size(10.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                    ) {}
                }
            }
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            modifier = Modifier.widthIn(min = 240.dp),
            shape = MaterialTheme.shapes.medium,
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(
                            if (chat.isPinned) R.string.chat_action_unpin else R.string.chat_action_pin,
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_push_pin),
                        contentDescription = null,
                    )
                },
                onClick = {
                    showMenu = false
                    onPinToggle(!chat.isPinned)
                },
            )
            if (chat.unreadCount > 0) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.chat_list_mark_read),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_done_all),
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        showMenu = false
                        onMarkRead()
                    },
                )
            } else {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.chat_list_mark_unread),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_chat),
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        showMenu = false
                        onMarkUnread()
                    },
                )
            }
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(
                            if (chat.isArchived) R.string.chat_list_unarchive
                            else R.string.chat_list_archive,
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_archive),
                        contentDescription = null,
                    )
                },
                onClick = {
                    showMenu = false
                    onArchiveToggle(!chat.isArchived)
                },
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.chat_notifications),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(
                            if (chat.isMuted) R.drawable.ic_volume_off else R.drawable.ic_notifications,
                        ),
                        contentDescription = null,
                    )
                },
                onClick = {
                    showMenu = false
                    onNotifications()
                },
            )
            if (chat.isGroup && !chat.isArchived) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.chat_list_leave),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_logout),
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        showMenu = false
                        onLeave()
                    },
                )
            }
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.chat_list_delete),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
                onClick = {
                    showMenu = false
                    onDelete()
                },
            )
        }
    }
}
