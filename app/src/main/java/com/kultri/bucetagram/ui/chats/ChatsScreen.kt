package com.kultri.bucetagram.ui.chats

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kultri.bucetagram.R
import com.kultri.bucetagram.model.ChatSummary
import com.kultri.bucetagram.ui.components.EmptyState
import java.io.File

@Composable
fun ArchivedChatsScreen(
    chats: List<ChatSummary>,
    loading: Boolean,
    onLoad: () -> Unit,
    modifier: Modifier = Modifier,
    onChatClick: (ChatSummary) -> Unit = {},
    onChatPinToggle: (ChatSummary, Boolean) -> Unit = { _, _ -> },
    onChatMarkRead: (ChatSummary) -> Unit = {},
    onChatMarkUnread: (ChatSummary) -> Unit = {},
    onChatArchiveToggle: (ChatSummary, Boolean) -> Unit = { _, _ -> },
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
                CircularProgressIndicator()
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
        onChatClick = onChatClick,
        onChatPinToggle = onChatPinToggle,
        onChatMarkRead = onChatMarkRead,
        onChatMarkUnread = onChatMarkUnread,
        onChatArchiveToggle = onChatArchiveToggle,
        onChatLeave = onChatLeave,
        onChatDelete = onChatDelete,
    )
}

@Composable
fun ChatsScreen(
    chats: List<ChatSummary>,
    modifier: Modifier = Modifier,
    onChatClick: (ChatSummary) -> Unit = {},
    onChatPinToggle: (ChatSummary, Boolean) -> Unit = { _, _ -> },
    onChatMarkRead: (ChatSummary) -> Unit = {},
    onChatMarkUnread: (ChatSummary) -> Unit = {},
    onChatArchiveToggle: (ChatSummary, Boolean) -> Unit = { _, _ -> },
    onChatLeave: (ChatSummary) -> Unit = {},
    onChatDelete: (ChatSummary) -> Unit = {},
) {
    if (chats.isEmpty()) {
        EmptyState(
            title = stringResource(R.string.chats_empty_title),
            description = stringResource(R.string.chats_empty_description),
            modifier = modifier,
        )
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp),
    ) {
        items(chats, key = { it.id }) { chat ->
            ChatRow(
                chat = chat,
                modifier = Modifier.animateItem(),
                onClick = { onChatClick(chat) },
                onPinToggle = { onChatPinToggle(chat, it) },
                onMarkRead = { onChatMarkRead(chat) },
                onMarkUnread = { onChatMarkUnread(chat) },
                onArchiveToggle = { onChatArchiveToggle(chat, it) },
                onLeave = { onChatLeave(chat) },
                onDelete = { onChatDelete(chat) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatRow(
    chat: ChatSummary,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onPinToggle: (Boolean) -> Unit,
    onMarkRead: () -> Unit,
    onMarkUnread: () -> Unit,
    onArchiveToggle: (Boolean) -> Unit,
    onLeave: () -> Unit,
    onDelete: () -> Unit,
) {
    var showMenu by remember(chat.id) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showMenu = true
                    },
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                color = if (chat.isGroup) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    val photoPath = chat.photoPath
                    if (photoPath != null) {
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
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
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
                }
                Text(
                    text = chat.lastMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (chat.unreadCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Text(
                            text = chat.unreadCount.toString(),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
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
            shape = RoundedCornerShape(20.dp),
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
