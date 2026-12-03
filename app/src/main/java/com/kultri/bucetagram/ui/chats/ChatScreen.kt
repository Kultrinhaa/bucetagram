package com.kultri.bucetagram.ui.chats

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.kultri.bucetagram.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val attachmentOptions = listOf(
    R.string.attach_photo,
    R.string.attach_camera,
    R.string.attach_video,
    R.string.attach_file,
    R.string.attach_audio,
    R.string.attach_location,
    R.string.attach_contact,
    R.string.attach_poll,
)

@Composable
fun ChatScreen(
    chat: FakeChat,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val messages = remember(chat.id) {
        mutableStateListOf<FakeMessage>().apply { addAll(chat.messages) }
    }
    var draft by rememberSaveable(chat.id) { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<FakeMessage?>(null) }
    var actionMessage by remember { mutableStateOf<FakeMessage?>(null) }
    var showAttachments by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val clipboard = LocalClipboardManager.current
    val youLabel = stringResource(R.string.chats_you)

    fun senderLabel(message: FakeMessage): String =
        if (message.outgoing) youLabel else message.senderName ?: chat.name

    fun appendOutgoing(text: String) {
        val reply = replyingTo
        messages += FakeMessage(
            id = System.currentTimeMillis(),
            text = text,
            time = timeFormatter.format(Date()),
            outgoing = true,
            replyToSender = reply?.let { senderLabel(it) },
            replyToText = reply?.text,
        )
        replyingTo = null
    }

    val sendMessage: () -> Unit = {
        val text = draft.trim()
        if (text.isNotEmpty()) {
            appendOutgoing(text)
            draft = ""
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = { ChatTopBar(chat = chat, onBack = onBack) },
            bottomBar = {
                MessageComposer(
                    draft = draft,
                    replyingTo = replyingTo,
                    replySender = replyingTo?.let { senderLabel(it) }.orEmpty(),
                    onDraftChange = { draft = it },
                    onSend = sendMessage,
                    onAttach = { showAttachments = true },
                    onCancelReply = { replyingTo = null },
                )
            },
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                state = listState,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item(key = "date") { DateChip() }
                items(messages, key = { it.id }) { message ->
                    MessageBubble(
                        message = message,
                        onLongPress = { actionMessage = message },
                        onReplySwipe = { replyingTo = it },
                    )
                }
            }
        }

        BackEdgeGesture(
            onBack = onBack,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(12.dp),
        )
    }

    if (showAttachments) {
        AttachmentSheet(
            onDismiss = { showAttachments = false },
            onSelect = { label ->
                showAttachments = false
                appendOutgoing(label)
            },
        )
    }

    actionMessage?.let { message ->
        MessageActionsSheet(
            message = message,
            onDismiss = { actionMessage = null },
            onReply = {
                replyingTo = message
                actionMessage = null
            },
            onCopy = {
                clipboard.setText(AnnotatedString(message.text))
                actionMessage = null
            },
            onDelete = {
                messages.remove(message)
                actionMessage = null
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatTopBar(
    chat: FakeChat,
    onBack: () -> Unit,
) {
    TopAppBar(
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                )
            }
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ChatAvatar(chat = chat)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = chat.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (chat.isGroup) {
                            stringResource(R.string.chat_members_count, chat.memberCount)
                        } else {
                            stringResource(
                                if (chat.online) R.string.chats_online
                                else R.string.chats_last_seen_recently,
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
    )
}

@Composable
private fun ChatAvatar(chat: FakeChat) {
    Surface(
        modifier = Modifier.size(36.dp),
        shape = CircleShape,
        color = if (chat.isGroup) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (chat.isGroup) {
                Icon(
                    painter = painterResource(R.drawable.ic_group),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            } else {
                Text(
                    text = chat.name.take(1),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun DateChip() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Text(
                text = stringResource(R.string.time_today),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MessageBubble(
    message: FakeMessage,
    onLongPress: (FakeMessage) -> Unit,
    onReplySwipe: (FakeMessage) -> Unit,
) {
    val outgoing = message.outgoing
    val containerColor = if (outgoing) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (outgoing) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val thresholdPx = with(density) { 56.dp.toPx() }
    val maxDragPx = with(density) { 96.dp.toPx() }
    var dragOffset by remember(message.id) { mutableFloatStateOf(0f) }
    var dragging by remember(message.id) { mutableStateOf(false) }
    var thresholdCrossed by remember(message.id) { mutableStateOf(false) }
    val animatedOffset by animateFloatAsState(
        targetValue = if (dragging) dragOffset else 0f,
        animationSpec = if (dragging) {
            tween(durationMillis = 0)
        } else {
            tween(durationMillis = 180)
        },
        label = "messageSwipeOffset",
    )
    val currentOnReplySwipe by rememberUpdatedState(onReplySwipe)
    val replyProgress = (-animatedOffset / thresholdPx).coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxWidth()) {
        Icon(
            painter = painterResource(R.drawable.ic_reply),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 20.dp)
                .size(24.dp)
                .alpha(replyProgress),
            tint = MaterialTheme.colorScheme.primary,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (outgoing) Arrangement.End else Arrangement.Start,
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                    .pointerInput(message.id) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                dragging = true
                                thresholdCrossed = false
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                dragOffset = (dragOffset + dragAmount).coerceIn(-maxDragPx, 0f)
                                val crossed = dragOffset <= -thresholdPx
                                if (crossed && !thresholdCrossed) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                thresholdCrossed = crossed
                            },
                            onDragEnd = {
                                val shouldReply = dragOffset <= -thresholdPx
                                dragging = false
                                dragOffset = 0f
                                thresholdCrossed = false
                                if (shouldReply) {
                                    currentOnReplySwipe(message)
                                }
                            },
                            onDragCancel = {
                                dragging = false
                                dragOffset = 0f
                                thresholdCrossed = false
                            },
                        )
                    }
                    .pointerInput(message.id) {
                        detectTapGestures(onLongPress = { onLongPress(message) })
                    },
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (outgoing) 18.dp else 4.dp,
                bottomEnd = if (outgoing) 4.dp else 18.dp,
            ),
            color = containerColor,
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                if (message.replyToText != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = contentColor.copy(alpha = 0.10f),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                            if (message.replyToSender != null) {
                                Text(
                                    text = message.replyToSender,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = message.replyToText,
                                style = MaterialTheme.typography.bodySmall,
                                color = contentColor.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.size(4.dp))
                }

                if (message.senderName != null) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = contentColor,
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = message.time,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.7f),
                    )
                    if (outgoing) {
                        Spacer(modifier = Modifier.width(4.dp))
                        if (message.read) {
                            Icon(
                                painter = painterResource(R.drawable.ic_done_all),
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = contentColor.copy(alpha = 0.9f),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Done,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = contentColor.copy(alpha = 0.7f),
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun BackEdgeGesture(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val thresholdPx = with(density) { 72.dp.toPx() }
    val maxDragPx = with(density) { 128.dp.toPx() }
    var dragX by remember { mutableFloatStateOf(0f) }
    var crossed by remember { mutableStateOf(false) }
    val currentOnBack by rememberUpdatedState(onBack)

    Spacer(
        modifier = modifier.pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragStart = {
                    crossed = false
                },
                onHorizontalDrag = { change, dragAmount ->
                    change.consume()
                    dragX = (dragX + dragAmount).coerceIn(0f, maxDragPx)
                    val isCrossed = dragX >= thresholdPx
                    if (isCrossed && !crossed) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    crossed = isCrossed
                },
                onDragEnd = {
                    val goBack = dragX >= thresholdPx
                    dragX = 0f
                    crossed = false
                    if (goBack) {
                        currentOnBack()
                    }
                },
                onDragCancel = {
                    dragX = 0f
                    crossed = false
                },
            )
        },
    )
}

@Composable
private fun MessageComposer(
    draft: String,
    replyingTo: FakeMessage?,
    replySender: String,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onAttach: () -> Unit,
    onCancelReply: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars)),
        ) {
            if (replyingTo != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 4.dp, top = 8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.chat_reply_to, replySender),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = replyingTo.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onCancelReply) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cd_close),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                IconButton(onClick = onAttach) {
                    Icon(
                        painter = painterResource(R.drawable.ic_attach_file),
                        contentDescription = stringResource(R.string.cd_attach),
                    )
                }
                TextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text(text = stringResource(R.string.chat_input_hint)) },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 4,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSend() }),
                )
                Spacer(modifier = Modifier.width(8.dp))
                FilledIconButton(
                    onClick = onSend,
                    enabled = draft.isNotBlank(),
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = stringResource(R.string.cd_send),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AttachmentSheet(
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(modifier = Modifier.heightIn(max = 480.dp)) {
            items(attachmentOptions) { labelRes ->
                val label = stringResource(labelRes)
                ListItem(
                    headlineContent = { Text(text = label) },
                    modifier = Modifier.clickable { onSelect(label) },
                )
            }
        }
        Spacer(modifier = Modifier.size(8.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MessageActionsSheet(
    message: FakeMessage,
    onDismiss: () -> Unit,
    onReply: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            text = message.text,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        HorizontalDivider()
        ActionRow(
            label = stringResource(R.string.chat_action_reply),
            onClick = onReply,
        )
        ActionRow(
            label = stringResource(R.string.chat_action_copy),
            onClick = onCopy,
        )
        ActionRow(
            label = stringResource(R.string.chat_action_delete),
            onClick = onDelete,
            destructive = true,
        )
        Spacer(modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun ActionRow(
    label: String,
    onClick: () -> Unit,
    destructive: Boolean = false,
) {
    ListItem(
        headlineContent = {
            Text(
                text = label,
                color = if (destructive) {
                    MaterialTheme.colorScheme.error
                } else {
                    Color.Unspecified
                },
            )
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
}
