package com.kultri.bucetagram.ui.chats

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kultri.bucetagram.R
import com.kultri.bucetagram.data.TdlibService
import com.kultri.bucetagram.model.ChatSummary
import com.kultri.bucetagram.model.GlobalContactResult
import com.kultri.bucetagram.model.InviteLinkPreview
import com.kultri.bucetagram.ui.components.expressivePressScale
import kotlinx.coroutines.launch
import java.io.File
import com.kultri.bucetagram.ui.components.ExpressiveTextField
import com.kultri.bucetagram.ui.components.ExpressiveSearchField
import com.kultri.bucetagram.ui.components.DelayedLoadingIndicator

private enum class NewChatStep {
    Actions,
    Group,
    Channel,
    Join,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewChatFlow(
    service: TdlibService,
    visible: Boolean,
    onDismiss: () -> Unit,
    onOpenContacts: () -> Unit,
    onOpenChat: (ChatSummary) -> Unit,
) {
    if (!visible) {
        return
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf(NewChatStep.Actions) }

    fun close(after: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) {
                after()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        when (step) {
            NewChatStep.Actions -> NewChatActions(
                onNewMessage = { close(onOpenContacts) },
                onNewGroup = { step = NewChatStep.Group },
                onNewChannel = { step = NewChatStep.Channel },
                onJoinLink = { step = NewChatStep.Join },
            )

            NewChatStep.Group -> CreateGroupContent(
                service = service,
                onBack = { step = NewChatStep.Actions },
                onCreated = { chat -> close { onOpenChat(chat) } },
            )

            NewChatStep.Channel -> CreateChannelContent(
                service = service,
                onBack = { step = NewChatStep.Actions },
                onCreated = { chat -> close { onOpenChat(chat) } },
            )

            NewChatStep.Join -> JoinByLinkContent(
                service = service,
                onBack = { step = NewChatStep.Actions },
                onJoined = { chat -> close { onOpenChat(chat) } },
            )
        }
    }
}

@Composable
private fun NewChatActions(
    onNewMessage: () -> Unit,
    onNewGroup: () -> Unit,
    onNewChannel: () -> Unit,
    onJoinLink: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.new_chat_title),
            style = MaterialTheme.typography.headlineSmallEmphasized,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        Text(
            text = stringResource(R.string.new_chat_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        NewChatAction(
            iconRes = R.drawable.ic_add,
            labelRes = R.string.new_chat_message,
            onClick = onNewMessage,
        )
        NewChatAction(
            iconRes = R.drawable.ic_groups,
            labelRes = R.string.new_chat_group,
            onClick = onNewGroup,
        )
        NewChatAction(
            iconRes = R.drawable.ic_campaign,
            labelRes = R.string.new_chat_channel,
            onClick = onNewChannel,
        )
        NewChatAction(
            iconRes = R.drawable.ic_link,
            labelRes = R.string.new_chat_join_link,
            onClick = onJoinLink,
        )
    }
}

@Composable
private fun NewChatAction(
    iconRes: Int,
    labelRes: Int,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    ListItem(
        headlineContent = {
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.titleMediumEmphasized,
            )
        },
        leadingContent = {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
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

@Composable
private fun CreateGroupContent(
    service: TdlibService,
    onBack: () -> Unit,
    onCreated: (ChatSummary) -> Unit,
) {
    val contactsState by service.contacts.collectAsState()
    var name by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        service.loadContacts()
    }

    val filtered = remember(contactsState.contacts, query) {
        val needle = query.trim()
        if (needle.isBlank()) {
            contactsState.contacts
        } else {
            contactsState.contacts.filter { contact ->
                contact.displayName.contains(needle, ignoreCase = true) ||
                    contact.username?.contains(needle, ignoreCase = true) == true
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
    ) {
        SheetHeader(titleRes = R.string.new_group_title, onBack = onBack)
        ExpressiveTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            label = { Text(text = stringResource(R.string.new_group_name_label)) },
            placeholder = { Text(text = stringResource(R.string.new_group_name_hint)) },
            singleLine = true,
        )
        ExpressiveTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            placeholder = { Text(text = stringResource(R.string.new_group_members_search)) },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null,
                )
            },
            singleLine = true,
        )
        Text(
            text = stringResource(R.string.new_group_members, selectedIds.size),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
        )
        if (selectedIds.isEmpty()) {
            Text(
                text = stringResource(R.string.new_group_select_members),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 2.dp),
            )
        }
        when {
            contactsState.isLoading && contactsState.contacts.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    DelayedLoadingIndicator(modifier = Modifier.size(32.dp))
                }
            }

            filtered.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.new_group_no_contacts),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                ) {
                    items(filtered, key = { it.userId }) { contact ->
                        SelectableContactRow(
                            contact = contact,
                            checked = contact.userId in selectedIds,
                            onToggle = {
                                selectedIds = if (contact.userId in selectedIds) {
                                    selectedIds - contact.userId
                                } else {
                                    selectedIds + contact.userId
                                }
                            },
                        )
                    }
                }
            }
        }
        error?.let { ErrorText(it) }
        PrimaryButton(
            labelRes = R.string.new_group_create,
            busy = busy,
            enabled = name.isNotBlank() && selectedIds.isNotEmpty(),
            onClick = {
                busy = true
                error = null
                service.createBasicGroup(
                    title = name.trim(),
                    memberIds = selectedIds.toLongArray(),
                    onSuccess = { chat ->
                        busy = false
                        onCreated(chat)
                    },
                    onError = { message ->
                        busy = false
                        error = message
                    },
                )
            },
        )
    }
}

@Composable
private fun CreateChannelContent(
    service: TdlibService,
    onBack: () -> Unit,
    onCreated: (ChatSummary) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
    ) {
        SheetHeader(titleRes = R.string.new_channel_title, onBack = onBack)
        ExpressiveTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            label = { Text(text = stringResource(R.string.new_channel_name_label)) },
            placeholder = { Text(text = stringResource(R.string.new_channel_name_hint)) },
            singleLine = true,
        )
        ExpressiveTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text(text = stringResource(R.string.new_channel_description_label)) },
            placeholder = { Text(text = stringResource(R.string.new_channel_description_hint)) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 96.dp)
                .padding(horizontal = 20.dp, vertical = 6.dp),
        )
        error?.let { ErrorText(it) }
        PrimaryButton(
            labelRes = R.string.new_channel_create,
            busy = busy,
            enabled = name.isNotBlank(),
            onClick = {
                busy = true
                error = null
                service.createChannel(
                    title = name.trim(),
                    description = description.trim(),
                    onSuccess = { chat ->
                        busy = false
                        onCreated(chat)
                    },
                    onError = { message ->
                        busy = false
                        error = message
                    },
                )
            },
        )
    }
}

@Composable
private fun JoinByLinkContent(
    service: TdlibService,
    onBack: () -> Unit,
    onJoined: (ChatSummary) -> Unit,
) {
    var link by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<InviteLinkPreview?>(null) }
    var checkedLink by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var requestSent by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
    ) {
        SheetHeader(titleRes = R.string.join_link_title, onBack = onBack)
        ExpressiveTextField(
            value = link,
            onValueChange = {
                link = it
                preview = null
                checkedLink = null
                error = null
                requestSent = false
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            label = { Text(text = stringResource(R.string.join_link_label)) },
            placeholder = { Text(text = stringResource(R.string.join_link_hint)) },
            singleLine = true,
        )
        if (preview == null) {
            PrimaryButton(
                labelRes = R.string.join_link_check,
                busy = busy,
                enabled = link.isNotBlank(),
                onClick = {
                    busy = true
                    error = null
                    service.checkInviteLink(
                        inviteLink = link,
                        onResult = { result ->
                            busy = false
                            preview = result
                            checkedLink = link
                        },
                        onError = { message ->
                            busy = false
                            error = message
                        },
                    )
                },
            )
        } else {
            val current = preview
            if (current != null) {
                InvitePreviewCard(preview = current)
            }
            if (requestSent) {
                Text(
                    text = stringResource(R.string.join_link_request_sent),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
            } else {
                PrimaryButton(
                    labelRes = R.string.join_link_join,
                    busy = busy,
                    enabled = checkedLink == link,
                    onClick = {
                        busy = true
                        error = null
                        service.joinChatByInviteLink(
                            inviteLink = link,
                            onSuccess = { chat ->
                                busy = false
                                onJoined(chat)
                            },
                            onRequestSent = {
                                busy = false
                                requestSent = true
                            },
                            onError = { message ->
                                busy = false
                                error = message
                            },
                        )
                    },
                )
            }
        }
        error?.let { ErrorText(it) }
    }
}

@Composable
private fun InvitePreviewCard(preview: InviteLinkPreview) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = preview.title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            val typeLabel = stringResource(
                if (preview.isChannel) {
                    R.string.search_channel_label
                } else {
                    R.string.search_group_label
                },
            )
            val membersLabel = if (preview.memberCount > 0) {
                pluralStringResource(
                    R.plurals.join_link_members,
                    preview.memberCount,
                    preview.memberCount,
                )
            } else {
                null
            }
            val visibilityLabel = stringResource(
                if (preview.isPublic) {
                    R.string.join_link_public
                } else {
                    R.string.join_link_private
                },
            )
            val details = listOfNotNull(typeLabel, membersLabel, visibilityLabel)
                .joinToString(" · ")
            Text(
                text = details,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            preview.description?.let { description ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (preview.requiresApproval) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.join_link_approval),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun SelectableContactRow(
    contact: GlobalContactResult,
    checked: Boolean,
    onToggle: () -> Unit,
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
                onClick = onToggle,
            )
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ContactAvatar(contact = contact)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.displayName,
                style = MaterialTheme.typography.titleSmallEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            contact.username?.takeIf { it.isNotBlank() }?.let { username ->
                Text(
                    text = "@$username",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Checkbox(checked = checked, onCheckedChange = { onToggle() })
    }
}

@Composable
private fun ContactAvatar(contact: GlobalContactResult) {
    Surface(
        modifier = Modifier.size(40.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            val photoPath = contact.photoPath
            if (photoPath != null) {
                AsyncImage(
                    model = File(photoPath),
                    contentDescription = stringResource(R.string.cd_avatar),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Text(
                    text = contact.initial,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun SheetHeader(
    titleRes: Int,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FilledTonalIconButton(onClick = onBack) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.cd_back),
            )
        }
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.titleLargeEmphasized,
        )
    }
}

@Composable
private fun ErrorText(message: String) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
    )
}

@Composable
private fun PrimaryButton(
    labelRes: Int,
    busy: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !busy,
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
        Text(text = stringResource(labelRes))
    }
}
