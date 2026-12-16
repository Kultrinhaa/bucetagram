package com.kultri.bucetagram.ui.chats

import android.Manifest
import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.provider.MediaStore
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.toShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.kultri.bucetagram.R
import com.kultri.bucetagram.data.AppPreferences
import com.kultri.bucetagram.data.LocationProvider
import com.kultri.bucetagram.data.MediaSaver
import com.kultri.bucetagram.data.MessageCopyFormatter
import com.kultri.bucetagram.data.TdlibService
import com.kultri.bucetagram.data.VideoNoteRecorder
import com.kultri.bucetagram.data.VoiceNoteRecorder
import com.kultri.bucetagram.model.BotButton
import com.kultri.bucetagram.model.BotButtonKind
import com.kultri.bucetagram.model.BubbleStyle
import com.kultri.bucetagram.model.ChatDensity
import com.kultri.bucetagram.model.ChatLinkPreview
import com.kultri.bucetagram.model.ChatMedia
import com.kultri.bucetagram.model.ChatMessage
import com.kultri.bucetagram.model.ChatWallpaper
import com.kultri.bucetagram.model.ForumTopicSummary
import com.kultri.bucetagram.model.captionText
import com.kultri.bucetagram.model.ChatPoll
import com.kultri.bucetagram.model.ChatPollOption
import com.kultri.bucetagram.model.ChatSearchFilter
import com.kultri.bucetagram.model.ChatSummary
import com.kultri.bucetagram.model.ChatTextEntity
import com.kultri.bucetagram.model.ChatTextStyle
import com.kultri.bucetagram.model.GlobalContactResult
import com.kultri.bucetagram.model.MessageHistoryState
import com.kultri.bucetagram.model.MessageReaction
import com.kultri.bucetagram.model.MessageSendState
import com.kultri.bucetagram.model.MessageUpload
import com.kultri.bucetagram.model.ReplyTextSize
import com.kultri.bucetagram.model.ReplyTarget
import com.kultri.bucetagram.model.SavedAnimationItem
import com.kultri.bucetagram.model.StickerPackDetails
import com.kultri.bucetagram.model.StickerPickerItem
import com.kultri.bucetagram.notifications.AppVisibility
import com.kultri.bucetagram.notifications.NotificationCenter
import com.kultri.bucetagram.playback.AudioPlaybackController
import com.kultri.bucetagram.ui.components.EmptyState
import com.kultri.bucetagram.ui.components.expressivePressScale
import com.kultri.bucetagram.ui.components.rememberLongPressHaptic
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import org.drinkless.tdlib.TdApi
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import com.kultri.bucetagram.ui.components.ExpressiveTextField
import com.kultri.bucetagram.ui.components.DelayedLoadingIndicator
import com.kultri.bucetagram.ui.components.ExpressiveSearchField

private val quickReactions = listOf("👍", "❤️", "😂", "🔥", "😮", "😢")

private const val CHAT_GROUP_WINDOW_SECONDS = 300

private sealed interface ChatTimelineItem {
    val key: Any

    data class Message(
        val message: ChatMessage,
        val groupedWithOlder: Boolean,
        val groupedWithNewer: Boolean,
    ) : ChatTimelineItem {
        override val key: Any = message.id
    }

    data class DateSeparator(
        val epochDay: Long,
        val dateSeconds: Int,
    ) : ChatTimelineItem {
        override val key: Any = "date-$epochDay"
    }

    data object UnreadDivider : ChatTimelineItem {
        override val key: Any = "unread-divider"
    }
}

private fun epochDay(seconds: Int): Long? {
    if (seconds <= 0) {
        return null
    }
    return Instant.ofEpochSecond(seconds.toLong())
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .toEpochDay()
}

private fun messagesCanGroup(older: ChatMessage?, newer: ChatMessage): Boolean {
    if (older == null) {
        return false
    }
    if (older.outgoing != newer.outgoing) {
        return false
    }
    if (older.dateSeconds <= 0 || newer.dateSeconds <= 0) {
        return false
    }
    if (newer.dateSeconds - older.dateSeconds !in 0..CHAT_GROUP_WINDOW_SECONDS) {
        return false
    }
    if (epochDay(older.dateSeconds) != epochDay(newer.dateSeconds)) {
        return false
    }
    if (!newer.outgoing) {
        if (older.senderId != newer.senderId) {
            return false
        }
        if (older.senderName != newer.senderName) {
            return false
        }
    }
    return true
}

private fun oldestUnreadMessageId(
    messages: List<ChatMessage>,
    unreadCount: Int,
): Long? {
    if (unreadCount <= 0) {
        return null
    }
    var remaining = unreadCount
    for (index in messages.indices.reversed()) {
        if (messages[index].outgoing) {
            continue
        }
        remaining -= 1
        if (remaining == 0) {
            return messages[index].id
        }
    }
    return null
}

private fun buildChatTimeline(
    messages: List<ChatMessage>,
    unreadCount: Int,
): List<ChatTimelineItem> {
    if (messages.isEmpty()) {
        return emptyList()
    }
    val unreadDividerId = oldestUnreadMessageId(messages, unreadCount)
    val ascending = ArrayList<ChatTimelineItem>(messages.size + 8)
    var lastMessageIndex = -1
    var lastDay: Long? = null
    messages.forEachIndexed { index, message ->
        val day = epochDay(message.dateSeconds)
        if (day != null && day != lastDay) {
            ascending += ChatTimelineItem.DateSeparator(day, message.dateSeconds)
        }
        if (day != null) {
            lastDay = day
        }

        val dividerBefore = message.id == unreadDividerId
        if (dividerBefore) {
            ascending += ChatTimelineItem.UnreadDivider
            val previousMessage = ascending.getOrNull(lastMessageIndex)
                as? ChatTimelineItem.Message
            if (previousMessage != null) {
                ascending[lastMessageIndex] = previousMessage.copy(groupedWithNewer = false)
            }
        }

        val older = messages.getOrNull(index - 1)
        val newer = messages.getOrNull(index + 1)
        val dividerBeforeNewer = newer != null && newer.id == unreadDividerId
        val item = ChatTimelineItem.Message(
            message = message,
            groupedWithOlder = !dividerBefore && messagesCanGroup(older, message),
            groupedWithNewer = !dividerBeforeNewer && newer != null &&
                messagesCanGroup(message, newer),
        )
        lastMessageIndex = ascending.size
        ascending += item
    }
    return ascending.asReversed()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatScreen(
    chat: ChatSummary,
    service: TdlibService,
    messages: List<ChatMessage>,
    historyState: MessageHistoryState,
    onLoad: () -> Unit,
    onLoadOlder: () -> Unit,
    onSend: (String, ReplyTarget?, TdApi.InputTextQuote?, Int?, Boolean) -> Unit,
    onAttach: (List<Uri>, String?, ReplyTarget?, Boolean, Boolean, Int?, Boolean) -> Unit,
    onEdit: (ChatMessage, String) -> Unit,
    onPinToggle: (ChatMessage, Boolean) -> Unit,
    onDelete: (ChatMessage) -> Unit,
    onRetryMessage: (ChatMessage) -> Unit,
    blurMenuBackground: Boolean,
    modifier: Modifier = Modifier,
    replyTextSize: ReplyTextSize = ReplyTextSize.Default,
    messageTextScale: Float = 1f,
    chatDensity: ChatDensity = ChatDensity.Comfortable,
    bubbleStyle: BubbleStyle = BubbleStyle.Rounded,
    hidePhoneNumbers: Boolean = false,
    currentUserName: String = "",
    rememberScrollPosition: Boolean = true,
    externalReply: ReplyTarget? = null,
    onExternalReplyConsumed: () -> Unit = {},
    externalJumpMessageId: Long? = null,
    onExternalJumpConsumed: () -> Unit = {},
    onOpenExternalMessage: (Long, Long) -> Unit = { _, _ -> },
    onOpenCommentThread: ((Long, Long, Long) -> Unit)? = null,
    isCommentThread: Boolean = false,
    onReplyInAnotherChat: (ChatSummary, ReplyTarget) -> Unit = { _, _ -> },
    onDeleteChat: () -> Unit = {},
    onOpenUserChat: (Long) -> Unit = {},
    onOpenSecretChat: (ChatSummary) -> Unit = {},
    onBack: () -> Unit,
) {
    val replyTextScale = replyTextSize.scale
    val forumTopics by service.forumTopics.collectAsState()
    val chatProfiles by service.chatProfiles.collectAsState()
    var selectedTopicId by rememberSaveable(chat.id) { mutableStateOf<Int?>(null) }
    var showCreateTopicDialog by rememberSaveable(chat.id) { mutableStateOf(false) }
    var showManageTopicsDialog by rememberSaveable(chat.id) { mutableStateOf(false) }
    LaunchedEffect(chat.id, chat.isForum) {
        if (chat.isForum) {
            service.loadChatProfile(chat.id)
            service.loadForumTopics(chat.id)
        }
    }
    LaunchedEffect(chat.id, selectedTopicId) {
        selectedTopicId?.let { topicId ->
            service.loadForumTopicHistory(chat.id, topicId)
        }
    }
    LaunchedEffect(chat.isForum, forumTopics[chat.id], selectedTopicId) {
        if (!chat.isForum) {
            selectedTopicId = null
            return@LaunchedEffect
        }
        val selected = selectedTopicId ?: return@LaunchedEffect
        if (forumTopics[chat.id].orEmpty().none { it.id == selected }) {
            selectedTopicId = null
        }
    }
    var selectedMessageIds by remember(chat.id) { mutableStateOf<Set<Long>>(emptySet()) }
    val messagesById = remember(messages) { messages.associateBy { it.id } }
    val albumMessages = remember(messages) {
        messages
            .filter { it.albumId != 0L }
            .groupBy { it.albumId }
            .filterValues { album ->
                album.all { (it.media as? ChatMedia.Photo)?.isSecret == false }
            }
            .filterValues { it.size > 1 }
    }
    val visibleMessages = remember(messages, albumMessages) {
        val seenAlbums = mutableSetOf<Long>()
        messages.filter { message ->
            message.albumId == 0L ||
                message.albumId !in albumMessages ||
                seenAlbums.add(message.albumId)
        }
    }
    val initialUnreadCount = remember(chat.id) { chat.unreadCount }
    val topicMessages = remember(visibleMessages, selectedTopicId) {
        val topicId = selectedTopicId
        if (topicId == null) {
            visibleMessages
        } else {
            visibleMessages.filter { it.forumTopicId == topicId }
        }
    }
    val timeline = remember(topicMessages, initialUnreadCount, selectedTopicId) {
        buildChatTimeline(
            topicMessages,
            if (selectedTopicId == null) initialUnreadCount else 0,
        )
    }
    fun timelineIndexFor(messageId: Long): Int {
        val direct = timeline.indexOfFirst {
            it is ChatTimelineItem.Message && it.message.id == messageId
        }
        if (direct >= 0) {
            return direct
        }
        val albumId = messagesById[messageId]?.albumId ?: 0L
        if (albumId == 0L) {
            return -1
        }
        return timeline.indexOfFirst {
            it is ChatTimelineItem.Message && it.message.albumId == albumId
        }
    }
    var forwardMessageIds by remember(chat.id) { mutableStateOf<LongArray?>(null) }
    var showForwardPicker by remember(chat.id) { mutableStateOf(false) }
    var searchOpen by rememberSaveable(chat.id) { mutableStateOf(false) }
    var searchQuery by rememberSaveable(chat.id) { mutableStateOf("") }
    var searchFilterName by rememberSaveable(chat.id) {
        mutableStateOf(ChatSearchFilter.All.name)
    }
    val searchFilter = ChatSearchFilter.valueOf(searchFilterName)
    var searchResults by remember(chat.id) { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var searchLoading by remember(chat.id) { mutableStateOf(false) }
    var searchCompleted by remember(chat.id) { mutableStateOf(false) }
    var pendingJumpMessageId by remember(chat.id) { mutableStateOf<Long?>(null) }
    var highlightedMessageId by remember(chat.id) { mutableStateOf<Long?>(null) }
    fun closeSearch() {
        searchOpen = false
        searchQuery = ""
        searchFilterName = ChatSearchFilter.All.name
        searchResults = emptyList()
        searchLoading = false
        searchCompleted = false
    }
    val context = LocalContext.current
    val preferences = remember(context) { AppPreferences(context) }
    var sendSilently by remember(chat.id) {
        mutableStateOf(preferences.chatSendSilently(chat.id))
    }
    val youLabel = stringResource(R.string.chats_you)
    val cameraFailedMessage = stringResource(R.string.chat_camera_failed)
    val voiceRecordFailedMessage = stringResource(R.string.chat_voice_record_failed)
    val voicePermissionDeniedMessage = stringResource(R.string.chat_voice_permission_denied)
    val videoNoteRecordFailedMessage = stringResource(R.string.chat_video_record_failed)
    val videoNotePermissionDeniedMessage = stringResource(R.string.chat_video_permission_denied)
    val locationPermissionDeniedMessage = stringResource(R.string.chat_location_permission_denied)
    val unblockSuccessMessage = stringResource(R.string.chat_unblock_success)
    val forwardFailedMessage = stringResource(R.string.chat_forward_failed)
    val forwardedMessage = stringResource(R.string.chat_forwarded)
    fun senderLabel(message: ChatMessage): String =
        if (message.outgoing) youLabel else message.senderName ?: chat.title
    val typingStates by service.typingStates.collectAsState()
    val chats by service.chats.collectAsState()
    val archivedChats by service.archivedChats.collectAsState()
    val contactsState by service.contacts.collectAsState()
    var showProfile by remember(chat.id) { mutableStateOf(false) }
    var profileInitialUserId by remember(chat.id) { mutableStateOf<Long?>(null) }
    var showDeleteChatDialog by remember(chat.id) { mutableStateOf(false) }
    var deleteTarget by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var deleteSelection by remember(chat.id) { mutableStateOf<LongArray?>(null) }
    var reschedulingMessage by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var showContactPicker by remember(chat.id) { mutableStateOf(false) }
    var showPollDialog by remember(chat.id) { mutableStateOf(false) }
    var showScheduleDialog by remember(chat.id) { mutableStateOf(false) }
    var showScheduledMessages by remember(chat.id) { mutableStateOf(false) }
    var scheduledMessages by remember(chat.id) { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var scheduledLoading by remember(chat.id) { mutableStateOf(false) }
    var voiceRecorder by remember(chat.id) { mutableStateOf<VoiceNoteRecorder?>(null) }
    var videoNoteRecorder by remember(chat.id) { mutableStateOf<VideoNoteRecorder?>(null) }
    var recordingSeconds by remember(chat.id) { mutableIntStateOf(0) }
    val backSwipeModifier = Modifier.backSwipeToBack(
        onBack = {
            if (selectedMessageIds.isNotEmpty()) {
                selectedMessageIds = emptySet()
            } else {
                onBack()
            }
        },
    )
    val windowWidth = LocalWindowInfo.current.containerDpSize.width
    val bubbleMaxWidth = remember(windowWidth) {
        (windowWidth * 0.8f).coerceIn(260.dp, 560.dp)
    }
    LaunchedEffect(chat.id) {
        NotificationCenter.clearChat(context, chat.id)
    }
    DisposableEffect(chat.id) {
        AppVisibility.activeChatId = chat.id
        onDispose {
            voiceRecorder?.cancel()
            videoNoteRecorder?.cancel()
            service.cancelTyping(chat.id)
            if (AppVisibility.activeChatId == chat.id) {
                AppVisibility.activeChatId = null
            }
        }
    }
    var draft by rememberSaveable(chat.id) { mutableStateOf("") }
    var draftLoaded by remember(chat.id) { mutableStateOf(false) }
    var editingMessage by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var draftBeforeEdit by remember(chat.id) { mutableStateOf("") }
    var replyBeforeEdit by remember(chat.id) { mutableStateOf<ReplyTarget?>(null) }
    var mediaSpoiler by remember(chat.id) { mutableStateOf(false) }
    var mediaViewOnce by remember(chat.id) { mutableStateOf(false) }
    var replyTarget by remember(chat.id) { mutableStateOf<ReplyTarget?>(null) }
    val externalReplyPreviews = remember(chat.id) {
        mutableStateMapOf<Pair<Long, Long>, ReplyTarget>()
    }
    var quotingMessage by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var reactionPickerMessage by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var availableReactionEmojis by remember(chat.id) {
        mutableStateOf<List<String>>(quickReactions)
    }
    var reactionsLoading by remember(chat.id) { mutableStateOf(false) }
    var pinnedMessage by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var messageInfo by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var photoViewerPaths by remember(chat.id) { mutableStateOf<List<String>>(emptyList()) }
    var photoViewerIndex by remember(chat.id) { mutableIntStateOf(0) }
    var photoViewerCaptions by remember(chat.id) { mutableStateOf<Map<String, String>>(emptyMap()) }
    var videoViewerPaths by remember(chat.id) { mutableStateOf<List<String>>(emptyList()) }
    var videoViewerIndex by remember(chat.id) { mutableIntStateOf(0) }
    var videoNoteViewerPath by remember(chat.id) { mutableStateOf<String?>(null) }
    var animationViewerPath by remember(chat.id) { mutableStateOf<String?>(null) }
    var stickerPackSetId by remember(chat.id) { mutableStateOf<Long?>(null) }
    var viewOncePhotoPath by remember(chat.id) { mutableStateOf<String?>(null) }
    var viewOnceVideoPath by remember(chat.id) { mutableStateOf<String?>(null) }
    var replyInAnotherChatSource by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    fun startReply(message: ChatMessage) {
        replyTarget = ReplyTarget(
            chatId = null,
            messageId = message.id,
            senderName = senderLabel(message),
            text = message.text,
        )
    }
    fun openComments(message: ChatMessage) {
        service.openMessageThread(
            chatId = chat.id,
            messageId = message.id,
            onResult = { threadChatId, threadMessageId ->
                val onOpenThread = onOpenCommentThread
                if (onOpenThread != null) {
                    onOpenThread(message.id, threadChatId, threadMessageId)
                } else {
                    onOpenExternalMessage(threadChatId, threadMessageId)
                }
            },
            onError = {
                Toast.makeText(
                    context,
                    R.string.chat_comments_open_failed,
                    Toast.LENGTH_SHORT,
                ).show()
            },
        )
    }
    fun clearReply() {
        replyTarget = null
    }
    LaunchedEffect(externalReply) {
        val target = externalReply ?: return@LaunchedEffect
        target.chatId?.let { externalReplyPreviews[it to target.messageId] = target }
        replyTarget = target
        onExternalReplyConsumed()
    }
    fun requestReplyInAnotherChat(message: ChatMessage) {
        service.canReplyInAnotherChat(chat.id, message.id) { allowed ->
            if (allowed) {
                replyInAnotherChatSource = message
            } else {
                Toast.makeText(
                    context,
                    R.string.chat_reply_another_chat_unavailable,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }
    val attachLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAttach(
                uris,
                draft.trim().takeIf { it.isNotBlank() },
                replyTarget,
                mediaViewOnce,
                mediaSpoiler,
                selectedTopicId,
                sendSilently,
            )
            draft = ""
            clearReply()
            mediaViewOnce = false
            mediaSpoiler = false
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10),
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAttach(
                uris,
                draft.trim().takeIf { it.isNotBlank() },
                replyTarget,
                mediaViewOnce,
                mediaSpoiler,
                selectedTopicId,
                sendSilently,
            )
            draft = ""
            clearReply()
            mediaViewOnce = false
            mediaSpoiler = false
        }
    }
    var cameraCapturePath by rememberSaveable(chat.id) { mutableStateOf<String?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val path = cameraCapturePath
        cameraCapturePath = null
        if (result.resultCode == Activity.RESULT_OK && !path.isNullOrBlank()) {
            val file = File(path)
            if (file.exists() && file.length() > 0L) {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.files",
                    file,
                )
                onAttach(
                    listOf(uri),
                    draft.trim().takeIf { it.isNotBlank() },
                    replyTarget,
                    mediaViewOnce,
                    mediaSpoiler,
                    selectedTopicId,
                    sendSilently,
                )
                draft = ""
                clearReply()
                mediaViewOnce = false
                mediaSpoiler = false
            } else {
                Toast.makeText(
                    context,
                    cameraFailedMessage,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    fun launchCameraIntent() {
        runCatching {
            val dir = File(context.cacheDir, "camera").apply {
                mkdirs()
                listFiles()?.forEach { old ->
                    if (System.currentTimeMillis() - old.lastModified() > 24 * 60 * 60 * 1000L) {
                        old.delete()
                    }
                }
            }
            val file = File(dir, "photo_${System.currentTimeMillis()}.jpg").apply {
                createNewFile()
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                .putExtra(MediaStore.EXTRA_OUTPUT, uri)
                .addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            intent.clipData = ClipData.newRawUri("", uri)
            cameraCapturePath = file.absolutePath
            cameraLauncher.launch(intent)
        }.onFailure {
            cameraCapturePath = null
            Toast.makeText(
                context,
                cameraFailedMessage,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            launchCameraIntent()
        } else {
            Toast.makeText(
                context,
                cameraFailedMessage,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun requestCamera() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchCameraIntent()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun startVoiceRecording() {
        if (voiceRecorder != null || videoNoteRecorder != null) {
            return
        }
        val recorder = VoiceNoteRecorder(context)
        if (!recorder.start()) {
            Toast.makeText(
                context,
                voiceRecordFailedMessage,
                Toast.LENGTH_SHORT,
            ).show()
            return
        }
        voiceRecorder = recorder
        recordingSeconds = 0
    }

    val voicePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            startVoiceRecording()
        } else {
            Toast.makeText(
                context,
                voicePermissionDeniedMessage,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun requestVoiceRecording() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startVoiceRecording()
        } else {
            voicePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun cancelVoiceRecording() {
        voiceRecorder?.cancel()
        voiceRecorder = null
    }

    fun sendVoiceRecording() {
        val recorder = voiceRecorder ?: return
        voiceRecorder = null
        val note = recorder.stop()
        if (note == null) {
            Toast.makeText(
                context,
                voiceRecordFailedMessage,
                Toast.LENGTH_SHORT,
            ).show()
            return
        }
        service.sendVoiceNote(
            chatId = chat.id,
            file = note.file,
            durationSeconds = note.durationSeconds,
            reply = replyTarget,
            topicId = selectedTopicId,
            silent = sendSilently,
        ) { error ->
            Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
        }
        clearReply()
    }

    fun startVideoNoteRecording() {
        if (videoNoteRecorder != null || voiceRecorder != null) {
            return
        }
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
            Toast.makeText(
                context,
                videoNoteRecordFailedMessage,
                Toast.LENGTH_SHORT,
            ).show()
            return
        }
        val recorder = VideoNoteRecorder(context)
        if (!recorder.start()) {
            Toast.makeText(
                context,
                videoNoteRecordFailedMessage,
                Toast.LENGTH_SHORT,
            ).show()
            return
        }
        videoNoteRecorder = recorder
        recordingSeconds = 0
    }

    fun hasCameraPermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CAMERA,
    ) == PackageManager.PERMISSION_GRANTED

    fun hasMicrophonePermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO,
    ) == PackageManager.PERMISSION_GRANTED

    val videoNotePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        if (hasCameraPermission() && hasMicrophonePermission()) {
            startVideoNoteRecording()
        } else {
            Toast.makeText(
                context,
                videoNotePermissionDeniedMessage,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun requestVideoNoteRecording() {
        if (hasCameraPermission() && hasMicrophonePermission()) {
            startVideoNoteRecording()
        } else {
            videoNotePermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.CAMERA,
                    Manifest.permission.RECORD_AUDIO,
                ),
            )
        }
    }

    fun cancelVideoNoteRecording() {
        videoNoteRecorder?.cancel()
        videoNoteRecorder = null
    }

    fun sendVideoNoteRecording() {
        val recorder = videoNoteRecorder ?: return
        videoNoteRecorder = null
        val note = recorder.stop()
        if (note == null) {
            Toast.makeText(
                context,
                videoNoteRecordFailedMessage,
                Toast.LENGTH_SHORT,
            ).show()
            return
        }
        service.sendVideoNote(
            chatId = chat.id,
            file = note.file,
            durationSeconds = note.durationSeconds,
            length = note.length,
            thumbnailFile = note.thumbnailFile,
            thumbnailWidth = note.thumbnailWidth,
            thumbnailHeight = note.thumbnailHeight,
            reply = replyTarget,
            topicId = selectedTopicId,
            silent = sendSilently,
        ) { error ->
            Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
        }
        clearReply()
    }

    fun sendCurrentLocation() {
        LocationProvider.requestCurrentLocation(
            context = context,
            onResult = { location ->
                service.sendLocation(
                    chatId = chat.id,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    horizontalAccuracy = location.accuracyMeters,
                    reply = replyTarget,
                    topicId = selectedTopicId,
                    silent = sendSilently,
                ) { error ->
                    Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                }
                clearReply()
            },
            onError = { message ->
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            },
        )
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { permissions ->
        val granted = permissions.values.any { it } || LocationProvider.hasPermission(context)
        if (granted) {
            sendCurrentLocation()
        } else {
            Toast.makeText(
                context,
                locationPermissionDeniedMessage,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun requestLocation() {
        if (LocationProvider.hasPermission(context)) {
            sendCurrentLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    val recordingActive = voiceRecorder != null || videoNoteRecorder != null
    LaunchedEffect(recordingActive) {
        if (!recordingActive) {
            recordingSeconds = 0
            return@LaunchedEffect
        }
        while (true) {
            delay(1_000)
            recordingSeconds += 1
        }
    }
    LaunchedEffect(videoNoteRecorder, recordingSeconds) {
        if (videoNoteRecorder != null && recordingSeconds >= MAX_VIDEO_NOTE_SECONDS) {
            sendVideoNoteRecording()
        }
    }
    var menuMessageId by remember(chat.id) { mutableStateOf<Long?>(null) }
    var translationMessage by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    val chatBlurred = blurMenuBackground && menuMessageId != null
    val darkBackground = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val menuScrim = Color.Black.copy(alpha = if (darkBackground) 0.28f else 0.16f)
    val focusLayer = rememberGraphicsLayer()
    var focusBounds by remember(chat.id) { mutableStateOf<Rect?>(null) }
    var focusOrigin by remember { mutableStateOf(Offset.Zero) }
    var chatListBounds by remember { mutableStateOf<Rect?>(null) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var chatWallpaper by remember(chat.id) {
        mutableStateOf(preferences.chatWallpaper(chat.id))
    }
    var showWallpaperDialog by remember(chat.id) { mutableStateOf(false) }
    var showNotificationDialog by remember(chat.id) { mutableStateOf(false) }
    var joiningChat by remember(chat.id) { mutableStateOf(false) }

    LaunchedEffect(chat.id) {
        onLoad()
    }
    LaunchedEffect(chat.id) {
        service.loadDraft(chat.id) { serverDraft ->
            if (editingMessage != null) {
                if (draftBeforeEdit.isBlank() && serverDraft.isNotBlank()) {
                    draftBeforeEdit = serverDraft
                }
            } else if (draft.isBlank() && serverDraft.isNotBlank()) {
                draft = serverDraft
            }
            draftLoaded = true
        }
    }
    LaunchedEffect(chat.id, draft, draftLoaded, editingMessage) {
        if (!draftLoaded || editingMessage != null) {
            return@LaunchedEffect
        }
        delay(700)
        service.saveDraft(chat.id, draft)
    }
    LaunchedEffect(chat.id, messages.firstOrNull { it.isPinned }?.id) {
        service.loadPinnedMessage(chat.id) { pinned -> pinnedMessage = pinned }
    }
    LaunchedEffect(showContactPicker) {
        if (showContactPicker) {
            service.loadContacts()
        }
    }

    fun inputQuote(target: ReplyTarget?): TdApi.InputTextQuote? {
        return target?.quoteText?.takeIf { it.isNotBlank() }?.let { quoteText ->
            TdApi.InputTextQuote(
                TdApi.FormattedText(
                    quoteText,
                    target.quoteEntities.mapNotNull { it.toTdApi() }.toTypedArray(),
                ),
                emptyArray(),
                target.quotePosition,
            )
        }
    }

    fun scheduleDraft(sendAt: Int) {
        val text = draft.trim()
        if (text.isEmpty()) {
            return
        }
        showScheduleDialog = false
        service.scheduleMessage(
            chatId = chat.id,
            text = text,
            reply = replyTarget,
            quote = inputQuote(replyTarget),
            sendAt = sendAt,
            topicId = selectedTopicId,
            onResult = {
                draft = ""
                clearReply()
                Toast.makeText(context, R.string.chat_scheduled, Toast.LENGTH_SHORT).show()
            },
            onError = {
                Toast.makeText(
                    context,
                    R.string.chat_schedule_failed,
                    Toast.LENGTH_SHORT,
                ).show()
            },
        )
    }

    fun restoreEditStash() {
        editingMessage = null
        draft = draftBeforeEdit
        replyTarget = replyBeforeEdit
        draftBeforeEdit = ""
        replyBeforeEdit = null
    }

    val saveEditedMessage: (String) -> Unit = { newText ->
        val message = editingMessage
        if (message != null) {
            val media = message.media
            val trimmedText = newText.trim()
            val originalText = (media?.captionText ?: message.text).trim()
            val captionEditable = media == null ||
                media is ChatMedia.Photo ||
                media is ChatMedia.Video ||
                media is ChatMedia.Animation ||
                media is ChatMedia.Audio ||
                media is ChatMedia.Document ||
                media is ChatMedia.Voice
            if (!captionEditable || trimmedText == originalText) {
                restoreEditStash()
            } else if (media == null && trimmedText.isEmpty()) {
                // A text message cannot become empty: stay in the edit, like Telegram.
            } else {
                if (media != null) {
                    service.editMessageCaption(message, trimmedText)
                } else {
                    onEdit(message, trimmedText)
                }
                restoreEditStash()
            }
        }
    }

    fun startEditing(message: ChatMessage) {
        if (editingMessage == null) {
            draftBeforeEdit = draft
            replyBeforeEdit = replyTarget
        }
        editingMessage = message
        draft = message.media?.captionText ?: message.text
        clearReply()
    }

    fun cancelEditing() {
        restoreEditStash()
    }

    BackHandler {
        when {
            searchOpen -> closeSearch()
            editingMessage != null -> cancelEditing()
            selectedMessageIds.isNotEmpty() -> selectedMessageIds = emptySet()
            else -> onBack()
        }
    }

    val sendMessage: () -> Unit = {
        if (editingMessage != null) {
            saveEditedMessage(draft)
        } else {
            val text = draft.trim()
            if (text.isNotEmpty()) {
                val target = replyTarget
                onSend(text, target, inputQuote(target), selectedTopicId, sendSilently)
                draft = ""
                clearReply()
            }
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

    fun reloadScheduledMessages() {
        scheduledLoading = true
        service.loadScheduledMessages(chat.id) { scheduled ->
            scheduledMessages = scheduled
            scheduledLoading = false
        }
    }

    fun withMediaPath(message: ChatMessage, action: (String) -> Unit) {
        val media = message.media ?: return
        service.downloadFile(media.fileId) { path ->
            if (path.isNullOrBlank()) {
                Toast.makeText(
                    context,
                    R.string.chat_media_save_failed,
                    Toast.LENGTH_SHORT,
                ).show()
            } else {
                action(path)
            }
        }
    }

    fun saveMedia(message: ChatMessage) {
        val media = message.media ?: return
        withMediaPath(message) { path ->
            val saved = MediaSaver.save(context, path, media)
            Toast.makeText(
                context,
                if (saved) R.string.chat_media_saved else R.string.chat_media_save_failed,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun shareMedia(message: ChatMessage) {
        val media = message.media ?: return
        withMediaPath(message) { path ->
            runCatching {
                val file = File(path)
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.files",
                    file,
                )
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = MediaSaver.mimeType(media, file)
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, null))
            }.onFailure {
                Toast.makeText(context, R.string.chat_share_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun openPhotoViewer(path: String) {
        val paths = messages.mapNotNull { message ->
            (message.media as? ChatMedia.Photo)
                ?.takeIf { !it.isSecret }
                ?.path
        }.distinct()
        photoViewerPaths = paths.ifEmpty { listOf(path) }
        photoViewerIndex = photoViewerPaths.indexOf(path).coerceAtLeast(0)
        photoViewerCaptions = messages.mapNotNull { message ->
            val photo = message.media as? ChatMedia.Photo ?: return@mapNotNull null
            val photoPath = photo.path ?: return@mapNotNull null
            val caption = photo.caption?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            photoPath to caption
        }.toMap()
    }

    fun openVideoViewer(path: String) {
        val paths = messages.mapNotNull { message ->
            (message.media as? ChatMedia.Video)
                ?.takeIf { !it.isSecret }
                ?.path
        }.distinct()
        videoViewerPaths = paths.ifEmpty { listOf(path) }
        videoViewerIndex = videoViewerPaths.indexOf(path).coerceAtLeast(0)
    }

    fun openVideoNoteViewer(path: String) {
        videoNoteViewerPath = path
    }

    fun openAnimationViewer(path: String) {
        animationViewerPath = path
    }

    fun openStickerPack(setId: Long) {
        if (setId != 0L) {
            stickerPackSetId = setId
        }
    }

    fun sendStickerItem(sticker: StickerPickerItem) {
        service.sendSticker(
            chat.id,
            sticker,
            replyTarget,
            topicId = selectedTopicId,
            silent = sendSilently,
        ) { error ->
            Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
        }
        clearReply()
    }

    fun openViewOnceMedia(message: ChatMessage, media: ChatMedia) {
        val fileId = when (media) {
            is ChatMedia.Photo -> media.fileId
            is ChatMedia.Video -> media.fileId
            is ChatMedia.VideoNote -> media.fileId
            else -> return
        }
        val isVideo = media is ChatMedia.Video || media is ChatMedia.VideoNote
        service.downloadFile(fileId) { path ->
            if (path == null) {
                Toast.makeText(context, R.string.chat_media_view_once_failed, Toast.LENGTH_SHORT)
                    .show()
                return@downloadFile
            }
            service.cacheViewOnceFile(message.id, path) { cached ->
                val playable = cached ?: path
                service.openMessageContent(message.chatId, message.id)
                if (isVideo) {
                    viewOnceVideoPath = playable
                } else {
                    viewOncePhotoPath = playable
                }
            }
        }
    }

    fun pressBotButton(message: ChatMessage, button: BotButton) {
        when (button.kind) {
            BotButtonKind.Callback -> {
                val data = button.callbackData ?: return
                service.pressBotCallback(
                    message = message,
                    callbackData = data,
                    onAnswer = { text, _ ->
                        if (!text.isNullOrBlank()) {
                            Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
                        }
                    },
                    onError = { error ->
                        Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                    },
                )
            }
            BotButtonKind.Url -> {
                val url = button.url ?: return
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }.onFailure {
                    Toast.makeText(
                        context,
                        R.string.chat_bot_button_failed,
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
            BotButtonKind.CopyText -> {
                val text = button.copyText ?: return
                clipboard.setText(AnnotatedString(text))
                Toast.makeText(context, R.string.chat_bot_button_copied, Toast.LENGTH_SHORT)
                    .show()
            }
            BotButtonKind.User -> {
                val userId = button.userId
                if (userId != null) {
                    onOpenUserChat(userId)
                } else {
                    Toast.makeText(
                        context,
                        R.string.chat_bot_button_unavailable,
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
            BotButtonKind.Unsupported -> {
                Toast.makeText(
                    context,
                    R.string.chat_bot_button_unavailable,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    fun copyMessageLink(message: ChatMessage) {
        service.getMessageLink(message) { link ->
            if (link.isNullOrBlank()) {
                Toast.makeText(context, R.string.chat_link_failed, Toast.LENGTH_SHORT).show()
            } else {
                clipboard.setText(AnnotatedString(link))
                Toast.makeText(context, R.string.chat_link_copied, Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun toggleSelection(messageId: Long) {
        selectedMessageIds = if (messageId in selectedMessageIds) {
            selectedMessageIds - messageId
        } else {
            selectedMessageIds + messageId
        }
    }

    fun copyMessages(messagesToCopy: List<ChatMessage>) {
        val text = MessageCopyFormatter.format(
            context = context,
            messages = messagesToCopy,
            format = preferences.copyFormat,
            customTemplate = preferences.copyTemplate,
            currentUserName = currentUserName,
            chatTitle = chat.title,
            allChatMessages = messages,
        )
        if (text.isNotBlank()) {
            clipboard.setText(AnnotatedString(text))
        }
    }

    fun copySelectedMessages() {
        copyMessages(messages.filter { it.id in selectedMessageIds })
        selectedMessageIds = emptySet()
    }

    fun deleteSelectedMessages() {
        val ids = selectedMessageIds.toLongArray()
        if (ids.isNotEmpty()) {
            deleteSelection = ids
        }
    }

    var savedMediaResult by remember(chat.id) { mutableStateOf<Pair<Int, Int>?>(null) }

    fun saveSelectedMedia() {
        val targets = messages.mapNotNull { message ->
            if (message.id in selectedMessageIds &&
                message.sendState == MessageSendState.Sent &&
                message.canBeForwarded()
            ) {
                message.media?.let { message to it }
            } else {
                null
            }
        }
        if (targets.isEmpty()) {
            return
        }
        selectedMessageIds = emptySet()
        var remaining = targets.size
        var savedCount = 0
        targets.forEach { (_, media) ->
            service.downloadFile(media.fileId) { path ->
                if (!path.isNullOrBlank() && MediaSaver.save(context, path, media)) {
                    savedCount += 1
                }
                remaining -= 1
                if (remaining == 0) {
                    savedMediaResult = savedCount to targets.size
                }
            }
        }
    }

    savedMediaResult?.let { (saved, total) ->
        val message = when {
            saved == 0 -> stringResource(R.string.chat_media_save_failed)
            saved == total -> pluralStringResource(
                R.plurals.chat_media_saved_count,
                saved,
                saved,
            )
            else -> stringResource(R.string.chat_media_saved_partial, saved, total)
        }
        LaunchedEffect(saved, total) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            savedMediaResult = null
        }
    }

    fun openForwardPicker(ids: Collection<Long>) {
        if (ids.isEmpty()) {
            return
        }
        forwardMessageIds = ids.toLongArray()
        showForwardPicker = true
    }

    val forwardDestinations = remember(chats, archivedChats) {
        (chats + archivedChats).distinctBy { it.id }
    }

    var lastNewestId by remember(chat.id) { mutableStateOf<Long?>(null) }
    val restoredIndex = remember(chat.id) { listState.firstVisibleItemIndex }
    var initialPositionHandled by remember(chat.id) { mutableStateOf(false) }
    LaunchedEffect(chat.id, messages.isEmpty(), rememberScrollPosition) {
        if (messages.isEmpty() || initialPositionHandled) {
            return@LaunchedEffect
        }
        if (!rememberScrollPosition || restoredIndex == 0) {
            // The list is reversed, so index 0 is the newest message.
            listState.scrollToItem(0)
        }
        initialPositionHandled = true
    }
    val isAtBottom by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val firstVisible = layoutInfo.visibleItemsInfo.firstOrNull()?.index ?: 0
            layoutInfo.totalItemsCount == 0 || firstVisible <= 3
        }
    }
    LaunchedEffect(messages) {
        val newest = messages.lastOrNull()?.id ?: return@LaunchedEffect
        val previousNewest = lastNewestId
        if (previousNewest != null && newest > previousNewest && isAtBottom) {
            // The list is reversed, so the newest message lives at index 0.
            listState.animateScrollToItem(0)
        }
        lastNewestId = newest
    }
    LaunchedEffect(searchOpen, searchQuery, searchFilter) {
        val trimmedQuery = searchQuery.trim()
        if (!searchOpen || (trimmedQuery.isEmpty() && searchFilter == ChatSearchFilter.All)) {
            // Invalidate any in-flight search so stale results are ignored.
            service.searchChatMessages(chat.id, "") {}
            searchResults = emptyList()
            searchLoading = false
            searchCompleted = false
            return@LaunchedEffect
        }
        searchLoading = true
        searchCompleted = false
        if (trimmedQuery.isNotEmpty()) {
            delay(250)
        }
        service.searchChatMessages(chat.id, trimmedQuery, searchFilter) { results ->
            if (searchQuery.trim() == trimmedQuery && searchFilterName == searchFilter.name) {
                searchResults = results
                searchLoading = false
                searchCompleted = true
            }
        }
    }
    LaunchedEffect(pendingJumpMessageId, timeline) {
        val target = pendingJumpMessageId ?: return@LaunchedEffect
        val index = timelineIndexFor(target)
        if (index >= 0) {
            listState.scrollToItem(index)
            pendingJumpMessageId = null
            highlightedMessageId = target
        }
    }
    LaunchedEffect(highlightedMessageId) {
        val target = highlightedMessageId ?: return@LaunchedEffect
        delay(1500)
        if (highlightedMessageId == target) {
            highlightedMessageId = null
        }
    }
    fun jumpToMessage(messageId: Long) {
        pendingJumpMessageId = messageId
        if (messages.none { it.id == messageId }) {
            service.loadMessagesAround(chat.id, messageId) { loaded ->
                if (!loaded && pendingJumpMessageId == messageId) {
                    pendingJumpMessageId = null
                }
            }
        }
    }

    LaunchedEffect(externalJumpMessageId) {
        val target = externalJumpMessageId ?: return@LaunchedEffect
        onExternalJumpConsumed()
        jumpToMessage(target)
    }

    fun openSearchResult(message: ChatMessage) {
        closeSearch()
        jumpToMessage(message.id)
    }

    val shouldLoadOlder by remember(messages) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            messages.isNotEmpty() &&
                layoutInfo.totalItemsCount > 0 &&
                lastVisible >= layoutInfo.totalItemsCount - 3
        }
    }
    var autoLoadAllowed by remember(chat.id) { mutableStateOf(true) }
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }.collect { index ->
            if (index > 3) {
                autoLoadAllowed = true
            }
        }
    }
    LaunchedEffect(shouldLoadOlder, historyState.isLoading, historyState.hasMore) {
        if (shouldLoadOlder && autoLoadAllowed && !historyState.isLoading && historyState.hasMore) {
            autoLoadAllowed = false
            onLoadOlder()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates ->
                val origin = coordinates.boundsInRoot().topLeft
                if (focusOrigin != origin) {
                    focusOrigin = origin
                }
            },
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .then(if (chatBlurred) Modifier.blur(12.dp) else Modifier)
                .windowInsetsPadding(
                    WindowInsets.ime.union(WindowInsets.navigationBars),
                ),
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
                if (searchOpen) {
                    ChatSearchTopBar(
                        query = searchQuery,
                        filter = searchFilter,
                        onFilterChange = { searchFilterName = it.name },
                        onQueryChange = { searchQuery = it },
                        onClose = { closeSearch() },
                        modifier = Modifier,
                    )
                } else if (selectedMessageIds.isNotEmpty()) {
                    SelectionTopBar(
                        count = selectedMessageIds.size,
                        canForward = messages.any {
                            it.id in selectedMessageIds &&
                                it.sendState == MessageSendState.Sent &&
                                it.canBeForwarded()
                        },
                        canSave = messages.any {
                            it.id in selectedMessageIds &&
                                it.sendState == MessageSendState.Sent &&
                                it.media != null &&
                                it.canBeForwarded()
                        },
                        canCopy = messages.any { it.id in selectedMessageIds },
                        onClose = { selectedMessageIds = emptySet() },
                        onForward = {
                            openForwardPicker(
                                messages
                                    .filter {
                                        it.id in selectedMessageIds &&
                                            it.sendState == MessageSendState.Sent &&
                                            it.canBeForwarded()
                                    }
                                    .map { it.id },
                            )
                        },
                        onSave = ::saveSelectedMedia,
                        onCopy = ::copySelectedMessages,
                        onDelete = ::deleteSelectedMessages,
                        modifier = Modifier,
                    )
                } else {
                    ChatTopBar(
                        chat = chat,
                        typingText = typingStates[chat.id],
                        onBack = onBack,
                        onOpenProfile = {
                            profileInitialUserId = null
                            showProfile = true
                        },
                        onSearch = { searchOpen = true },
                        onClearHistory = { service.clearChatHistory(chat.id) },
                        onDeleteChat = { showDeleteChatDialog = true },
                        onWallpaper = { showWallpaperDialog = true },
                        onOpenNotifications = { showNotificationDialog = true },
                        sendSilently = sendSilently,
                        onToggleSendSilently = {
                            sendSilently = !sendSilently
                            preferences.setChatSendSilently(chat.id, sendSilently)
                        },
                        onOpenScheduled = if (chat.hasScheduledMessages) {
                            {
                                showScheduledMessages = true
                                reloadScheduledMessages()
                            }
                        } else {
                            null
                        },
                        modifier = Modifier,
                    )
                }
            },
            bottomBar = {
                if (selectedMessageIds.isEmpty() && !searchOpen) {
                    when {
                        chat.isChannel && (!chat.isMember || !chat.canSendMessages) -> {
                            ChannelActionBar(
                                isMember = chat.isMember,
                                membershipKnown = chat.membershipKnown,
                                joinByRequest = chat.joinByRequest,
                                joinRequestPending = chat.joinRequestPending,
                                isMuted = chat.isMuted,
                                joining = joiningChat,
                                onJoin = ::requestJoinChat,
                                onToggleMute = {
                                    service.setChatMuted(
                                        chatId = chat.id,
                                        muteForSeconds = if (chat.isMuted) 0 else Int.MAX_VALUE,
                                        onError = { message ->
                                            Toast.makeText(
                                                context,
                                                message,
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        },
                                    )
                                },
                                modifier = Modifier,
                            )
                        }
                        chat.isSupergroup && !chat.canSendMessages -> {
                            GroupActionBar(
                                isMember = chat.isMember,
                                membershipKnown = chat.membershipKnown,
                                joinByRequest = chat.joinByRequest,
                                joinRequestPending = chat.joinRequestPending,
                                joining = joiningChat,
                                forComments = isCommentThread,
                                onJoin = ::requestJoinChat,
                                modifier = Modifier,
                            )
                        }
                        chat.isBlocked && !chat.isGroup -> {
                            BlockedChatBar(
                                modifier = Modifier,
                                onUnblock = {
                                    service.setChatBlocked(
                                        chatId = chat.id,
                                        blocked = false,
                                        onError = { message ->
                                            Toast.makeText(context, message, Toast.LENGTH_SHORT)
                                                .show()
                                        },
                                        onSuccess = {
                                            Toast.makeText(
                                                context,
                                                unblockSuccessMessage,
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        },
                                    )
                                },
                                onDeleteChat = { showDeleteChatDialog = true },
                            )
                        }
                        else -> {
                            MessageComposer(
                                modifier = Modifier,
                                service = service,
                                draft = draft,
                                editingMessage = editingMessage,
                                replyTarget = replyTarget,
                                replyTextScale = replyTextScale,
                                onDraftChange = { newDraft ->
                                    if (editingMessage == null) {
                                        if (newDraft.isNotBlank()) {
                                            service.sendTyping(chat.id)
                                        } else if (draft.isNotBlank()) {
                                            service.cancelTyping(chat.id)
                                        }
                                    }
                                    draft = newDraft
                                },
                                onSend = sendMessage,
                                onSchedule = { showScheduleDialog = true },
                                onEditSave = saveEditedMessage,
                                onCancelEdit = { cancelEditing() },
                                onAttachFile = { attachLauncher.launch(arrayOf("*/*")) },
                                onAttachGallery = {
                                    runCatching {
                                        galleryLauncher.launch(
                                            PickVisualMediaRequest(
                                                ActivityResultContracts.PickVisualMedia.ImageAndVideo,
                                            ),
                                        )
                                    }.onFailure {
                                        attachLauncher.launch(arrayOf("image/*", "video/*"))
                                    }
                                },
                                onOpenCamera = { requestCamera() },
                                onShareContact = { showContactPicker = true },
                                onCreatePoll = { showPollDialog = true },
                                onShareLocation = { requestLocation() },
                                sendSpoiler = mediaSpoiler,
                                sendViewOnce = mediaViewOnce,
                                canSendViewOnce = !chat.isGroup,
                                onToggleSpoiler = { mediaSpoiler = !mediaSpoiler },
                                onToggleViewOnce = { mediaViewOnce = !mediaViewOnce },
                                isRecording = voiceRecorder != null || videoNoteRecorder != null,
                                isVideoNoteRecording = videoNoteRecorder != null,
                                recordingDurationSeconds = recordingSeconds,
                                onStartRecording = { requestVoiceRecording() },
                                onStartVideoNoteRecording = { requestVideoNoteRecording() },
                                onCancelRecording = {
                                    if (videoNoteRecorder != null) {
                                        cancelVideoNoteRecording()
                                    } else {
                                        cancelVoiceRecording()
                                    }
                                },
                                onSendRecording = {
                                    if (videoNoteRecorder != null) {
                                        sendVideoNoteRecording()
                                    } else {
                                        sendVoiceRecording()
                                    }
                                },
                                onSendSticker = { sticker -> sendStickerItem(sticker) },
                                onSendAnimation = { animation ->
                                    service.sendSavedAnimation(
                                        chatId = chat.id,
                                        animation = animation,
                                        reply = replyTarget,
                                        topicId = selectedTopicId,
                                        silent = sendSilently,
                                        onError = { error ->
                                            Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                                        },
                                    )
                                    clearReply()
                                },
                                onCancelReply = { clearReply() },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .then(backSwipeModifier),
            ) {
                if (
                    searchOpen &&
                    (searchQuery.isNotBlank() || searchFilter != ChatSearchFilter.All)
                ) {
                    ChatSearchResults(
                        chat = chat,
                        query = searchQuery,
                        results = searchResults,
                        loading = searchLoading,
                        completed = searchCompleted,
                        youLabel = youLabel,
                        onResultClick = ::openSearchResult,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(chatWallpaperColor(chatWallpaper)),
                    ) {
                    pinnedMessage?.let { pinned ->
                        PinnedMessageBar(
                            message = pinned,
                            onJump = { jumpToMessage(pinned.id) },
                            onClose = {
                                service.setMessagePinned(pinned, false)
                                pinnedMessage = null
                            },
                        )
                    }
                    if (chat.isForum) {
                        ForumTopicBar(
                            topics = forumTopics[chat.id].orEmpty(),
                            selectedTopicId = selectedTopicId,
                            canManage = chatProfiles[chat.id]?.canManage == true,
                            onSelect = { selectedTopicId = it },
                            onCreate = { showCreateTopicDialog = true },
                            onManage = { showManageTopicsDialog = true },
                        )
                    }
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { coordinates ->
                                val bounds = coordinates.boundsInRoot()
                                if (chatListBounds != bounds) {
                                    chatListBounds = bounds
                                }
                            },
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(
                            if (chatDensity == ChatDensity.Compact) 2.dp else 4.dp,
                        ),
                        reverseLayout = true,
                    ) {
                        items(
                            items = timeline,
                            key = { it.key },
                        ) { item ->
                            when (item) {
                                is ChatTimelineItem.Message -> {
                                    val message = item.message
                                    MessageBubble(
                                chat = chat,
                                message = message,
                                maxBubbleWidth = bubbleMaxWidth,
                                albumMessages = albumMessages[message.albumId].orEmpty(),
                                replyTarget = message.replyToMessageId
                                    ?.takeIf {
                                        message.replyToChatId == null ||
                                            message.replyToChatId == chat.id
                                    }
                                    ?.let { messagesById[it] },
                                externalReplyPreview = message.replyToChatId
                                    ?.takeIf { it != chat.id }
                                    ?.let {
                                        externalReplyPreviews[it to (message.replyToMessageId ?: 0L)]
                                    },
                                replyTextScale = replyTextScale,
                                textScale = messageTextScale,
                                compact = chatDensity == ChatDensity.Compact,
                                bubbleStyle = bubbleStyle,
                                groupedWithOlder = item.groupedWithOlder,
                                groupedWithNewer = item.groupedWithNewer,
                                modifier = Modifier.animateItem(),
                                selectionMode = selectedMessageIds.isNotEmpty(),
                                selected = message.id in selectedMessageIds,
                                highlighted = message.id == highlightedMessageId,
                                onToggleSelection = { toggleSelection(message.id) },
                                onJumpToMessage = { target -> jumpToMessage(target) },
                                onOpenExternalMessage = onOpenExternalMessage,
                                onReplySwipe = { startReply(it) },
                                onReply = { startReply(it) },
                                onQuote = { quotingMessage = it },
                                onReplyInAnotherChat = { requestReplyInAnotherChat(it) },
                                onCopy = { copyMessages(listOf(it)) },
                                onTranslate = { translationMessage = it },
                                onCopyLink = { copyMessageLink(it) },
                                onShowInfo = { messageInfo = it },
                                onOpenComments = { target -> openComments(target) },
                                onSaveMedia = { saveMedia(it) },
                                onShareMedia = { shareMedia(it) },
                                onSaveAnimation = { target ->
                                    (target.media as? ChatMedia.Animation)?.let { media ->
                                        service.addSavedAnimation(
                                            fileId = media.fileId,
                                            onResult = {
                                                Toast.makeText(
                                                    context,
                                                    R.string.chat_picker_gif_saved,
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            },
                                            onError = {
                                                Toast.makeText(
                                                    context,
                                                    R.string.chat_picker_gif_save_failed,
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            },
                                        )
                                    }
                                },
                                onForward = { openForwardPicker(listOf(message.id)) },
                                onSelect = { selectedMessageIds = selectedMessageIds + message.id },
                                onEdit = { startEditing(it) },
                                onPinToggle = onPinToggle,
                                onDelete = { deleteTarget = it },
                                onRetry = onRetryMessage,
                                onCancelUpload = { target ->
                                    service.deleteMessage(target, revoke = true)
                                },
                                onToggleReaction = { target, reaction ->
                                    service.toggleMessageReaction(target, reaction)
                                },
                                onMoreReactions = { target ->
                                    reactionPickerMessage = target
                                    availableReactionEmojis = quickReactions
                                    reactionsLoading = true
                                    service.loadAvailableReactions(target) { emojis ->
                                        availableReactionEmojis = emojis.ifEmpty {
                                            quickReactions
                                        }
                                        reactionsLoading = false
                                    }
                                },
                                onVotePoll = { target, optionIndices ->
                                    service.votePoll(target, optionIndices) {
                                        Toast.makeText(
                                            context,
                                            R.string.chat_poll_vote_failed,
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                },
                                onBotButton = { target, button ->
                                    pressBotButton(target, button)
                                },
                                onOpenPhoto = ::openPhotoViewer,
                                onOpenVideo = ::openVideoViewer,
                                onOpenVideoNote = ::openVideoNoteViewer,
                                onOpenAnimation = ::openAnimationViewer,
                                onOpenStickerPack = ::openStickerPack,
                                onOpenViewOnce = ::openViewOnceMedia,
                                onOpenSender = { userId ->
                                    profileInitialUserId = userId
                                    showProfile = true
                                },
                                menuExpanded = menuMessageId == message.id,
                                onMenuExpandedChange = { expanded ->
                                    if (expanded) {
                                        focusBounds = null
                                        menuMessageId = message.id
                                    } else {
                                        menuMessageId = null
                                        focusBounds = null
                                    }
                                },
                                focusLayer = focusLayer.takeIf {
                                    menuMessageId == message.id
                                },
                                onFocusBoundsChange = if (menuMessageId == message.id) {
                                    { bounds ->
                                        if (focusBounds != bounds) {
                                            focusBounds = bounds
                                        }
                                    }
                                } else {
                                    null
                                },
                            )
                                }
                                is ChatTimelineItem.DateSeparator -> DateSeparatorRow(
                                    dateSeconds = item.dateSeconds,
                                    modifier = Modifier.animateItem(),
                                )
                                ChatTimelineItem.UnreadDivider -> UnreadDividerRow(
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                        item(key = "history_header") {
                            HistoryHeader(
                                hasMessages = messages.isNotEmpty(),
                                historyState = historyState,
                                onLoadOlder = onLoadOlder,
                                modifier = Modifier,
                            )
                        }
                    }
                    }
                    AnimatedVisibility(
                        visible = !isAtBottom && messages.isNotEmpty() && menuMessageId == null,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp),
                        enter = fadeIn(animationSpec = tween(120)),
                        exit = fadeOut(animationSpec = tween(120)),
                    ) {
                        FilledIconButton(
                            onClick = {
                                coroutineScope.launch {
                                    listState.animateScrollToItem(0)
                                }
                            },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_arrow_forward),
                                contentDescription = stringResource(R.string.chat_scroll_to_bottom),
                                modifier = Modifier.rotate(90f),
                            )
                        }
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = chatBlurred,
            enter = fadeIn(animationSpec = tween(140)),
            exit = fadeOut(animationSpec = tween(140)),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(menuScrim),
                )
                val bounds = focusBounds
                val listBounds = chatListBounds
                if (bounds != null && listBounds != null) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val focusLeft = bounds.left - focusOrigin.x
                        val focusTop = bounds.top - focusOrigin.y
                        val clipLeft = (listBounds.left - focusOrigin.x)
                            .coerceAtLeast(0f)
                        val clipTop = (listBounds.top - focusOrigin.y)
                            .coerceAtLeast(0f)
                        val clipRight = (listBounds.right - focusOrigin.x)
                            .coerceAtMost(size.width)
                        val clipBottom = (listBounds.bottom - focusOrigin.y)
                            .coerceAtMost(size.height)
                        if (clipRight > clipLeft && clipBottom > clipTop) {
                            clipRect(
                                left = clipLeft,
                                top = clipTop,
                                right = clipRight,
                                bottom = clipBottom,
                            ) {
                                translate(left = focusLeft, top = focusTop) {
                                    drawLayer(focusLayer)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForwardPicker) {
        val ids = forwardMessageIds
        ForwardPickerDialog(
            destinations = forwardDestinations,
            title = stringResource(R.string.chat_forward_title),
            onDismiss = {
                showForwardPicker = false
                forwardMessageIds = null
            },
            onSelectMany = { targets ->
                showForwardPicker = false
                forwardMessageIds = null
                val idsToForward = ids
                if (idsToForward != null && idsToForward.isNotEmpty() && targets.isNotEmpty()) {
                    targets.forEach { destination ->
                        service.forwardMessages(
                            fromChatId = chat.id,
                            messageIds = idsToForward,
                            toChatId = destination.id,
                            onResult = {
                                selectedMessageIds = selectedMessageIds - idsToForward.toSet()
                            },
                            onError = {
                                Toast.makeText(
                                    context,
                                    forwardFailedMessage,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                        )
                    }
                    Toast.makeText(
                        context,
                        forwardedMessage,
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            },
        )
    }

    replyInAnotherChatSource?.let { source ->
        ForwardPickerDialog(
            destinations = forwardDestinations.filter { it.id != chat.id },
            title = stringResource(R.string.chat_reply_another_chat_title),
            onDismiss = { replyInAnotherChatSource = null },
            multiSelect = false,
            onSelectMany = { targets ->
                val destination = targets.firstOrNull() ?: return@ForwardPickerDialog
                replyInAnotherChatSource = null
                onReplyInAnotherChat(
                    destination,
                    ReplyTarget(
                        chatId = chat.id,
                        messageId = source.id,
                        senderName = senderLabel(source),
                        text = source.text,
                    ),
                )
            },
        )
    }

    if (showDeleteChatDialog) {
        AppSheet(onDismissRequest = { showDeleteChatDialog = false }) {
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
                    showDeleteChatDialog = false
                    onDeleteChat()
                },
            )
            SheetActionItem(
                label = stringResource(R.string.action_cancel),
                iconRes = R.drawable.ic_close,
                onClick = { showDeleteChatDialog = false },
            )
        }
    }

    if (showWallpaperDialog) {
        ChatWallpaperDialog(
            selected = chatWallpaper,
            onDismiss = { showWallpaperDialog = false },
            onSelect = { wallpaper ->
                preferences.setChatWallpaper(chat.id, wallpaper)
                chatWallpaper = wallpaper
                showWallpaperDialog = false
            },
        )
    }

    if (showNotificationDialog) {
        ChatNotificationSheet(
            chatTitle = chat.title,
            isMuted = chat.isMuted,
            muteForSeconds = chat.muteForSeconds,
            showPreview = chat.showPreview,
            onDismiss = { showNotificationDialog = false },
            onSelectMute = { seconds ->
                service.setChatMuted(chat.id, seconds) { message ->
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                }
            },
            onTogglePreview = { showPreview ->
                service.setChatNotificationPreview(
                    chatId = chat.id,
                    showPreview = showPreview,
                    onError = { message ->
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    },
                )
            },
        )
    }

    if (showCreateTopicDialog) {
        CreateForumTopicDialog(
            onDismiss = { showCreateTopicDialog = false },
            onCreate = { name ->
                showCreateTopicDialog = false
                service.createForumTopic(
                    chatId = chat.id,
                    name = name,
                    onResult = {
                        Toast.makeText(
                            context,
                            R.string.forum_topic_created,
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
    if (showManageTopicsDialog) {
        ManageForumTopicsDialog(
            topics = forumTopics[chat.id].orEmpty(),
            onDismiss = { showManageTopicsDialog = false },
            onRename = { topic, name ->
                service.editForumTopic(
                    chatId = chat.id,
                    topicId = topic.id,
                    name = name,
                    onResult = {
                        Toast.makeText(
                            context,
                            R.string.forum_topic_renamed,
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                    onError = { message ->
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    },
                )
            },
            onDelete = { topic ->
                service.deleteForumTopic(
                    chatId = chat.id,
                    topicId = topic.id,
                    onResult = {
                        if (selectedTopicId == topic.id) {
                            selectedTopicId = null
                        }
                        showManageTopicsDialog = false
                        Toast.makeText(
                            context,
                            R.string.forum_topic_deleted,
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

    if (showContactPicker) {
        ShareContactDialog(
            contacts = contactsState.contacts,
            isLoading = contactsState.isLoading,
            onDismiss = { showContactPicker = false },
            onSelect = { contact ->
                showContactPicker = false
                service.sendContact(
                    chat.id,
                    contact.userId,
                    replyTarget,
                    topicId = selectedTopicId,
                    silent = sendSilently,
                ) { error ->
                    Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                }
                clearReply()
            },
        )
    }

    if (showPollDialog) {
        CreatePollDialog(
            onDismiss = { showPollDialog = false },
            onCreate = { question, options, allowsMultiple ->
                showPollDialog = false
                service.sendPoll(
                    chatId = chat.id,
                    question = question,
                    options = options,
                    allowsMultipleAnswers = allowsMultiple,
                    reply = replyTarget,
                    topicId = selectedTopicId,
                    silent = sendSilently,
                ) { error ->
                    Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                }
                clearReply()
            },
        )
    }

    if (showScheduleDialog) {
        ScheduleMessageDialog(
            onDismiss = { showScheduleDialog = false },
            onSchedule = { sendAt -> scheduleDraft(sendAt) },
        )
    }

    if (showScheduledMessages) {
        ScheduledMessagesDialog(
            messages = scheduledMessages,
            loading = scheduledLoading,
            onDismiss = {
                showScheduledMessages = false
                scheduledMessages = emptyList()
                scheduledLoading = false
            },
            onSendNow = { target ->
                service.sendScheduledMessageNow(target) {
                    reloadScheduledMessages()
                }
            },
            onDelete = { target ->
                service.deleteScheduledMessage(target) {
                    reloadScheduledMessages()
                }
            },
            onReschedule = { target -> reschedulingMessage = target },
        )
    }

    reschedulingMessage?.let { target ->
        ScheduleMessageDialog(
            onDismiss = { reschedulingMessage = null },
            onSchedule = { sendAt ->
                service.rescheduleScheduledMessage(target, sendAt) {
                    reloadScheduledMessages()
                }
                reschedulingMessage = null
            },
        )
    }

    val pendingDeleteIds = deleteSelection ?: deleteTarget?.let { longArrayOf(it.id) }
    if (pendingDeleteIds != null) {
        val targets = messages.filter { it.id in pendingDeleteIds.toSet() }
        val canDeleteForEveryone = targets.isNotEmpty() &&
            targets.all { it.outgoing && it.sendState == MessageSendState.Sent }
        if (canDeleteForEveryone && preferences.deleteForEveryoneByDefault) {
            LaunchedEffect(pendingDeleteIds.contentHashCode()) {
                service.deleteMessages(chat.id, pendingDeleteIds, true)
                deleteTarget = null
                deleteSelection = null
                selectedMessageIds = emptySet()
            }
        } else {
            DeleteMessagesDialog(
                count = pendingDeleteIds.size,
                canDeleteForEveryone = canDeleteForEveryone,
                onDismiss = {
                    deleteTarget = null
                    deleteSelection = null
                },
                onDeleteForMe = {
                    service.deleteMessages(chat.id, pendingDeleteIds, false)
                    deleteTarget = null
                    deleteSelection = null
                    selectedMessageIds = emptySet()
                },
                onDeleteForEveryone = {
                    service.deleteMessages(chat.id, pendingDeleteIds, true)
                    deleteTarget = null
                    deleteSelection = null
                    selectedMessageIds = emptySet()
                },
            )
        }
    }

    reactionPickerMessage?.let { target ->
        ReactionPickerDialog(
            emojis = availableReactionEmojis,
            loading = reactionsLoading,
            onDismiss = {
                reactionPickerMessage = null
                reactionsLoading = false
            },
            onPick = { emoji ->
                val chosen = target.reactions.any {
                    it.customEmojiId == null && it.emoji == emoji && it.isChosen
                }
                service.toggleMessageReaction(
                    target,
                    MessageReaction(emoji, 0, chosen),
                )
                reactionPickerMessage = null
                reactionsLoading = false
            },
        )
    }

    translationMessage?.let { message ->
        TranslationDialog(
            message = message,
            service = service,
            onDismiss = { translationMessage = null },
        )
    }

    messageInfo?.let { info ->
        MessageInfoDialog(
            message = info,
            onDismiss = { messageInfo = null },
        )
    }

    quotingMessage?.let { message ->
        QuoteSelectionDialog(
            message = message,
            onDismiss = { quotingMessage = null },
            onQuote = { text, position, entities ->
                replyTarget = ReplyTarget(
                    chatId = null,
                    messageId = message.id,
                    senderName = senderLabel(message),
                    text = message.text,
                    quoteText = text,
                    quotePosition = position,
                    quoteEntities = entities,
                )
                quotingMessage = null
            },
        )
    }

    AnimatedVisibility(
        visible = showProfile,
        modifier = Modifier.fillMaxSize(),
        enter = slideInHorizontally(animationSpec = tween(260)) { it } +
            fadeIn(animationSpec = tween(180)),
        exit = slideOutHorizontally(animationSpec = tween(240)) { it } +
            fadeOut(animationSpec = tween(160)),
    ) {
        ChatInfoScreen(
            chat = chat,
            service = service,
            hidePhoneNumbers = hidePhoneNumbers,
            onOpenPhoto = ::openPhotoViewer,
            onOpenVideo = ::openVideoViewer,
            initialViewedUserId = profileInitialUserId,
            onBack = {
                showProfile = false
                profileInitialUserId = null
            },
            onLeaveChat = {
                showProfile = false
                service.leaveChat(chat)
                onBack()
            },
            onDeleteChat = {
                showProfile = false
                onDeleteChat()
            },
            onOpenUserChat = { userId ->
                showProfile = false
                onOpenUserChat(userId)
            },
            onOpenSecretChat = { secretChat ->
                showProfile = false
                onOpenSecretChat(secretChat)
            },
            onShareContact = { userId ->
                service.sendContact(
                    chatId = chat.id,
                    userId = userId,
                    reply = null,
                    silent = sendSilently,
                    onError = { message ->
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    },
                )
                Toast.makeText(
                    context,
                    R.string.chat_contact_shared,
                    Toast.LENGTH_SHORT,
                ).show()
            },
            modifier = Modifier.fillMaxSize(),
        )
    }

    if (photoViewerPaths.isNotEmpty()) {
        FullScreenImageViewer(
            paths = photoViewerPaths,
            initialIndex = photoViewerIndex,
            captions = photoViewerCaptions,
            onDismiss = {
                photoViewerPaths = emptyList()
                photoViewerCaptions = emptyMap()
            },
        )
    }

    if (videoViewerPaths.isNotEmpty()) {
        FullScreenVideoViewer(
            paths = videoViewerPaths,
            initialIndex = videoViewerIndex,
            onDismiss = { videoViewerPaths = emptyList() },
        )
    }

    videoNoteViewerPath?.let { path ->
        FullScreenVideoViewer(
            paths = listOf(path),
            initialIndex = 0,
            allowNavigation = false,
            circular = true,
            onDismiss = { videoNoteViewerPath = null },
        )
    }

    animationViewerPath?.let { path ->
        FullScreenVideoViewer(
            paths = listOf(path),
            initialIndex = 0,
            allowNavigation = false,
            loop = true,
            startMuted = true,
            showMute = false,
            onDismiss = { animationViewerPath = null },
        )
    }

    stickerPackSetId?.let { setId ->
        StickerPackDialog(
            setId = setId,
            service = service,
            onDismiss = { stickerPackSetId = null },
            onSendSticker = { sticker ->
                sendStickerItem(sticker)
                stickerPackSetId = null
            },
        )
    }

    viewOncePhotoPath?.let { path ->
        FullScreenImageViewer(
            paths = listOf(path),
            initialIndex = 0,
            allowActions = false,
            onDismiss = {
                viewOncePhotoPath = null
                File(path).delete()
            },
        )
    }

    viewOnceVideoPath?.let { path ->
        FullScreenVideoViewer(
            paths = listOf(path),
            initialIndex = 0,
            allowNavigation = false,
            onDismiss = {
                viewOnceVideoPath = null
                File(path).delete()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PinnedMessageBar(
    message: ChatMessage,
    onJump: () -> Unit,
    onClose: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .expressivePressScale(interactionSource),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = onJump,
                )
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(30.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.chat_pinned_message),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formattedAnnotatedString(message.text, message.textEntities),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onClose,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.chat_action_unpin),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun ChatTopBar(
    chat: ChatSummary,
    typingText: String?,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    onClearHistory: () -> Unit = {},
    onDeleteChat: (() -> Unit)? = null,
    onOpenScheduled: (() -> Unit)? = null,
    onWallpaper: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    sendSilently: Boolean = false,
    onToggleSendSilently: () -> Unit = {},
) {
    var showMenu by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    TopAppBar(
        modifier = modifier,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        navigationIcon = {
            FilledTonalIconButton(onClick = onBack) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.cd_back),
                )
            }
        },
        title = {
            Row(
                modifier = Modifier
                    .expressivePressScale(interactionSource)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        onClick = onOpenProfile,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChatAvatar(chat = chat)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = chat.title,
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            typingText != null -> typingText
                            chat.isSavedMessages ->
                                stringResource(R.string.saved_messages_subtitle)
                            chat.isSecret ->
                                stringResource(R.string.chat_secret_subtitle)
                            chat.isGroup -> if (chat.memberCount > 0) {
                                pluralStringResource(
                                    R.plurals.chat_members_count,
                                    chat.memberCount,
                                    chat.memberCount,
                                )
                            } else {
                                stringResource(R.string.chat_group)
                            }
                            else -> chat.presenceText ?: stringResource(
                                if (chat.online) R.string.chats_online
                                else R.string.chats_last_seen_recently,
                            )
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        actions = {
            if (onOpenScheduled != null) {
                IconButton(onClick = onOpenScheduled) {
                    Icon(
                        painter = painterResource(R.drawable.ic_schedule),
                        contentDescription = stringResource(R.string.chat_action_scheduled),
                    )
                }
            }
            IconButton(onClick = onSearch) {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = stringResource(R.string.chat_search_action),
                )
            }
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_more_vert),
                        contentDescription = stringResource(R.string.cd_more),
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    shape = MaterialTheme.shapes.medium,
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.chat_wallpaper),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_palette),
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            showMenu = false
                            onWallpaper()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.chat_send_silently),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_notifications_off),
                                contentDescription = null,
                            )
                        },
                        trailingIcon = {
                            Switch(
                                checked = sendSilently,
                                onCheckedChange = null,
                            )
                        },
                        onClick = {
                            onToggleSendSilently()
                            showMenu = false
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (chat.isMuted) {
                                    stringResource(R.string.chat_notifications_muted_label)
                                } else {
                                    stringResource(R.string.chat_notifications)
                                },
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(
                                    if (chat.isMuted) {
                                        R.drawable.ic_notifications_off
                                    } else {
                                        R.drawable.ic_notifications
                                    },
                                ),
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            showMenu = false
                            onOpenNotifications()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.chat_clear_history),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_delete),
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            showMenu = false
                            onClearHistory()
                        },
                    )
                    if (onDeleteChat != null) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.chat_delete_chat),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.error,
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
                                onDeleteChat()
                            },
                        )
                    }
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatSearchTopBar(
    query: String,
    filter: ChatSearchFilter,
    onFilterChange: (ChatSearchFilter) -> Unit,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }
    Column(modifier = modifier) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
            navigationIcon = {
                FilledTonalIconButton(onClick = onClose) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.cd_back),
                    )
                }
            },
            title = {
                ExpressiveSearchField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(text = stringResource(R.string.chat_search_hint)) },
                    focusRequester = focusRequester,
                    onSearch = { keyboardController?.hide() },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_close),
                                    contentDescription = stringResource(R.string.cd_close),
                                )
                            }
                        }
                    } else {
                        null
                    },
                )
            },
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(chatSearchFilterChips, key = { it.name }) { option ->
                FilterChip(
                    selected = filter == option,
                    onClick = { onFilterChange(option) },
                    label = { Text(text = stringResource(option.titleRes())) },
                )
            }
        }
    }
}

private val chatSearchFilterChips = listOf(
    ChatSearchFilter.All,
    ChatSearchFilter.Media,
    ChatSearchFilter.Files,
    ChatSearchFilter.Links,
    ChatSearchFilter.Voice,
)

private fun ChatSearchFilter.titleRes(): Int = when (this) {
    ChatSearchFilter.All -> R.string.chat_search_filter_all
    ChatSearchFilter.Media -> R.string.chat_search_filter_media
    ChatSearchFilter.Files -> R.string.chat_search_filter_files
    ChatSearchFilter.Links -> R.string.chat_search_filter_links
    ChatSearchFilter.Voice -> R.string.chat_search_filter_voice
    ChatSearchFilter.Music -> R.string.chat_search_filter_audio
}

@Composable
private fun ChatSearchResults(
    chat: ChatSummary,
    query: String,
    results: List<ChatMessage>,
    loading: Boolean,
    completed: Boolean,
    youLabel: String,
    onResultClick: (ChatMessage) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        loading && results.isEmpty() -> Box(
            modifier = modifier,
            contentAlignment = Alignment.Center,
        ) {
            DelayedLoadingIndicator(modifier = Modifier.size(40.dp))
        }
        completed && results.isEmpty() -> EmptyState(
            title = stringResource(R.string.chat_search_no_results),
            description = stringResource(
                if (query.isBlank()) {
                    R.string.chat_search_no_filter_results_description
                } else {
                    R.string.chat_search_no_results_description
                },
            ),
            modifier = modifier,
            iconRes = R.drawable.ic_search,
        )
        else -> LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (results.isNotEmpty()) {
                item(key = "search_count") {
                    Text(
                        text = pluralStringResource(
                            R.plurals.chat_search_results_count,
                            results.size,
                            results.size,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
            }
            items(results, key = { it.id }) { message ->
                ChatSearchResultRow(
                    chat = chat,
                    message = message,
                    query = query,
                    youLabel = youLabel,
                    onClick = { onResultClick(message) },
                )
            }
        }
    }
}

@Composable
private fun ChatSearchResultRow(
    chat: ChatSummary,
    message: ChatMessage,
    query: String,
    youLabel: String,
    onClick: () -> Unit,
) {
    val sender = if (message.outgoing) youLabel else message.senderName ?: chat.title
    val highlightColor = MaterialTheme.colorScheme.primary
    val interactionSource = remember { MutableInteractionSource() }
    val snippet = remember(message.text, query, highlightColor, message.textEntities) {
        highlightSearchQuery(message.text, query, highlightColor, message.textEntities)
    }
    val mediaLabel = when (message.media) {
        is ChatMedia.Photo -> stringResource(R.string.chat_search_media_photo)
        is ChatMedia.Video, is ChatMedia.Animation ->
            stringResource(R.string.chat_search_media_video)
        is ChatMedia.VideoNote -> stringResource(R.string.preview_video_message)
        is ChatMedia.Voice -> stringResource(R.string.chat_search_media_voice)
        is ChatMedia.Audio -> stringResource(R.string.chat_search_media_audio)
        is ChatMedia.Document -> stringResource(R.string.chat_search_media_file)
        else -> null
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .expressivePressScale(interactionSource)
            .clip(MaterialTheme.shapes.medium)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            ),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = sender,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = message.time,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            if (!message.replyToQuoteText.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 2.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_format_quote),
                        contentDescription = stringResource(R.string.chat_quoted_marker),
                        modifier = Modifier.size(13.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = formattedAnnotatedString(
                            message.replyToQuoteText.orEmpty(),
                            message.replyToQuoteEntities,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (message.text.isBlank() && mediaLabel != null) {
                Text(
                    text = mediaLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    text = snippet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun highlightSearchQuery(
    text: String,
    query: String,
    highlightColor: Color,
    entities: List<ChatTextEntity> = emptyList(),
): AnnotatedString {
    val base = formattedAnnotatedString(text, entities)
    if (query.isBlank() || text.isBlank()) {
        return base
    }
    val lowerText = text.lowercase(Locale.getDefault())
    val lowerQuery = query.lowercase(Locale.getDefault())
    return buildAnnotatedString {
        append(base)
        var cursor = 0
        while (cursor < text.length) {
            val matchIndex = lowerText.indexOf(lowerQuery, cursor)
            if (matchIndex < 0) {
                break
            }
            val matchEnd = (matchIndex + query.length).coerceAtMost(text.length)
            addStyle(
                SpanStyle(color = highlightColor, fontWeight = FontWeight.SemiBold),
                matchIndex,
                matchEnd,
            )
            cursor = matchEnd
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionTopBar(
    count: Int,
    canForward: Boolean,
    canSave: Boolean,
    canCopy: Boolean,
    onClose: () -> Unit,
    onForward: () -> Unit,
    onSave: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        HorizontalFloatingToolbar(
            expanded = true,
            colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
            leadingContent = {
                IconButton(onClick = onClose) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.cd_close),
                    )
                }
            },
            trailingContent = {
                IconButton(onClick = onForward, enabled = canForward) {
                    Icon(
                        painter = painterResource(R.drawable.ic_forward),
                        contentDescription = stringResource(R.string.chat_action_forward),
                    )
                }
                if (canSave) {
                    IconButton(onClick = onSave) {
                        Icon(
                            painter = painterResource(R.drawable.ic_download),
                            contentDescription = stringResource(R.string.chat_action_save_media),
                        )
                    }
                }
                if (canCopy) {
                    IconButton(onClick = onCopy) {
                        Icon(
                            painter = painterResource(R.drawable.ic_content_copy),
                            contentDescription = stringResource(R.string.chat_action_copy),
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete),
                        contentDescription = stringResource(R.string.chat_action_delete),
                    )
                }
            },
        ) {
            Text(
                text = pluralStringResource(R.plurals.chat_selected_count, count, count),
                style = MaterialTheme.typography.titleMediumEmphasized,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SelectionCheck(selected: Boolean) {
    Surface(
        modifier = Modifier.size(24.dp),
        shape = CircleShape,
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 1.5.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline
            },
        ),
    ) {
        if (selected) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}

@Composable
private fun ForwardPickerDialog(
    destinations: List<ChatSummary>,
    title: String,
    onDismiss: () -> Unit,
    multiSelect: Boolean = true,
    onSelectMany: (List<ChatSummary>) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val filtered = remember(query, destinations) {
        val value = query.trim()
        if (value.isEmpty()) {
            destinations
        } else {
            destinations.filter { it.title.contains(value, ignoreCase = true) }
        }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.statusBars.union(WindowInsets.navigationBars),
                    ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.cd_close),
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        modifier = Modifier.weight(1f),
                    )
                    if (multiSelect) {
                        TextButton(
                            enabled = selectedIds.isNotEmpty(),
                            onClick = {
                                val chosen = destinations.filter { it.id in selectedIds }
                                if (chosen.isNotEmpty()) {
                                    onSelectMany(chosen)
                                }
                            },
                        ) {
                            Text(text = stringResource(R.string.action_send))
                        }
                    }
                }
                ExpressiveTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    singleLine = true,
                    placeholder = {
                        Text(text = stringResource(R.string.chat_forward_search_hint))
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_search),
                            contentDescription = null,
                        )
                    },
                )
                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.chat_forward_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        items(filtered, key = { it.id }) { destination ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (multiSelect) {
                                            selectedIds = if (destination.id in selectedIds) {
                                                selectedIds - destination.id
                                            } else {
                                                selectedIds + destination.id
                                            }
                                        } else {
                                            onSelectMany(listOf(destination))
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ChatAvatar(chat = destination)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = destination.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val subtitle = when {
                                        destination.isGroup && destination.memberCount > 0 ->
                                            pluralStringResource(
                                                R.plurals.chat_members_count,
                                                destination.memberCount,
                                                destination.memberCount,
                                            )
                                        destination.presenceText != null -> destination.presenceText
                                        destination.isGroup -> stringResource(R.string.chat_group)
                                        else -> ""
                                    }
                                    if (subtitle.isNotEmpty()) {
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (multiSelect) {
                                    Checkbox(
                                        checked = destination.id in selectedIds,
                                        onCheckedChange = null,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatAvatar(chat: ChatSummary) {
    Surface(
        modifier = Modifier.size(40.dp),
        shape = MaterialTheme.shapes.small,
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
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun HistoryHeader(
    hasMessages: Boolean,
    historyState: MessageHistoryState,
    onLoadOlder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            historyState.isLoading -> DelayedLoadingIndicator(modifier = Modifier.size(30.dp))
            !hasMessages -> Text(
                text = stringResource(R.string.chat_no_messages),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            historyState.hasMore -> TextButton(onClick = onLoadOlder) {
                Text(text = stringResource(R.string.chat_load_older))
            }
            else -> Text(
                text = stringResource(R.string.chat_history_start),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Modifier.backSwipeToBack(
    onBack: () -> Unit,
    startFraction: Float = 0.8f,
): Modifier {
    val density = LocalDensity.current
    val haptic = rememberLongPressHaptic()
    val thresholdPx = with(density) { 64.dp.toPx() }
    val currentOnBack by rememberUpdatedState(onBack)

    return this.pointerInput(startFraction, thresholdPx) {
        val startLimit = size.width * startFraction
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (down.position.x > startLimit) {
                return@awaitEachGesture
            }
            val startX = down.position.x
            val startY = down.position.y
            var tracking = false
            var crossed = false

            while (true) {
                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                    if (tracking && crossed) {
                        currentOnBack()
                    }
                    break
                }

                val dx = change.position.x - startX
                val dy = change.position.y - startY
                if (!tracking) {
                    if (abs(dx) > viewConfiguration.touchSlop ||
                        abs(dy) > viewConfiguration.touchSlop
                    ) {
                        if (dx > 0f && abs(dx) > abs(dy)) {
                            tracking = true
                        } else {
                            break
                        }
                    }
                }

                if (tracking) {
                    if (dx >= thresholdPx && !crossed) {
                        crossed = true
                        haptic()
                    }
                    change.consume()
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LinkPreviewCard(
    preview: ChatLinkPreview,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val openLabel = stringResource(R.string.chat_link_preview_open)
    val imagePath = preview.imagePath
    val hasCaption = preview.siteName.isNotBlank() ||
        preview.title.isNotBlank() ||
        preview.description.isNotBlank()
    val largeImagePath = imagePath?.takeIf { preview.hasLargeMedia || !hasCaption }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClickLabel = openLabel) {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(preview.url)))
                }
            },
        shape = RoundedCornerShape(14.dp),
        color = contentColor.copy(alpha = 0.08f),
    ) {
        Column {
            if (largeImagePath != null) {
                AsyncImage(
                    model = File(largeImagePath),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 180.dp),
                    contentScale = ContentScale.Crop,
                )
            }
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (imagePath != null && largeImagePath == null) {
                    AsyncImage(
                        model = File(imagePath),
                        contentDescription = null,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    if (preview.siteName.isNotBlank()) {
                        Text(
                            text = preview.siteName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (preview.title.isNotBlank()) {
                        Text(
                            text = preview.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (preview.description.isNotBlank()) {
                        Text(
                            text = preview.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor.copy(alpha = 0.75f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else if (preview.title.isBlank() && preview.displayUrl.isNotBlank()) {
                        Text(
                            text = preview.displayUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DateSeparatorRow(
    dateSeconds: Int,
    modifier: Modifier = Modifier,
) {
    val zone = remember { ZoneId.systemDefault() }
    val date = remember(dateSeconds, zone) {
        Instant.ofEpochSecond(dateSeconds.toLong()).atZone(zone).toLocalDate()
    }
    val today = remember(zone) { LocalDate.now(zone) }
    val locale = LocalConfiguration.current.locales[0]
    val label = when (date) {
        today -> stringResource(R.string.time_today)
        today.minusDays(1) -> stringResource(R.string.time_yesterday)
        else -> remember(date, locale) {
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                .withLocale(locale)
                .format(date)
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Text(
                text = label,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun UnreadDividerRow(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
        )
        Text(
            text = stringResource(R.string.chat_unread_divider),
            modifier = Modifier.padding(horizontal = 10.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
        )
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun MessageBubble(
    chat: ChatSummary,
    message: ChatMessage,
    modifier: Modifier = Modifier,
    maxBubbleWidth: Dp = 300.dp,
    albumMessages: List<ChatMessage> = emptyList(),
    replyTarget: ChatMessage? = null,
    externalReplyPreview: ReplyTarget? = null,
    replyTextScale: Float = 1f,
    textScale: Float = 1f,
    compact: Boolean = false,
    bubbleStyle: BubbleStyle = BubbleStyle.Rounded,
    groupedWithOlder: Boolean = false,
    groupedWithNewer: Boolean = false,
    selectionMode: Boolean,
    selected: Boolean,
    highlighted: Boolean = false,
    onToggleSelection: () -> Unit,
    onJumpToMessage: (Long) -> Unit,
    onOpenExternalMessage: (Long, Long) -> Unit,
    onReplySwipe: (ChatMessage) -> Unit,
    onReply: (ChatMessage) -> Unit,
    onQuote: (ChatMessage) -> Unit,
    onReplyInAnotherChat: (ChatMessage) -> Unit,
    onCopy: (ChatMessage) -> Unit,
    onTranslate: (ChatMessage) -> Unit,
    onCopyLink: (ChatMessage) -> Unit,
    onShowInfo: (ChatMessage) -> Unit,
    onOpenComments: (ChatMessage) -> Unit,
    onSaveMedia: (ChatMessage) -> Unit,
    onShareMedia: (ChatMessage) -> Unit,
    onSaveAnimation: (ChatMessage) -> Unit,
    onForward: () -> Unit,
    onSelect: () -> Unit,
    onEdit: (ChatMessage) -> Unit,
    onPinToggle: (ChatMessage, Boolean) -> Unit,
    onDelete: (ChatMessage) -> Unit,
    onRetry: (ChatMessage) -> Unit,
    onCancelUpload: (ChatMessage) -> Unit,
    onToggleReaction: (ChatMessage, MessageReaction) -> Unit,
    onMoreReactions: (ChatMessage) -> Unit,
    onVotePoll: (ChatMessage, List<Int>) -> Unit,
    onBotButton: (ChatMessage, BotButton) -> Unit,
    onOpenPhoto: (String) -> Unit,
    onOpenVideo: (String) -> Unit,
    onOpenVideoNote: (String) -> Unit,
    onOpenAnimation: (String) -> Unit,
    onOpenStickerPack: (Long) -> Unit,
    onOpenViewOnce: (ChatMessage, ChatMedia) -> Unit,
    onOpenSender: (Long) -> Unit,
    menuExpanded: Boolean,
    onMenuExpandedChange: (Boolean) -> Unit,
    focusLayer: GraphicsLayer? = null,
    onFocusBoundsChange: ((Rect) -> Unit)? = null,
) {
    var menuShowMore by remember(message.id) { mutableStateOf(false) }
    LaunchedEffect(menuExpanded) {
        if (!menuExpanded) {
            menuShowMore = false
        }
    }
    val outgoing = message.outgoing
    val containerColor = if (outgoing) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (outgoing) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val bigEmojiScale = remember(message.text) { bigEmojiScale(message.text) }
    val retryLabel = stringResource(R.string.action_retry)

    val density = LocalDensity.current
    val haptic = rememberLongPressHaptic()
    val thresholdPx = with(density) { 56.dp.toPx() }
    val maxDragPx = with(density) { 96.dp.toPx() }
    var dragOffset by remember(message.id) { mutableFloatStateOf(0f) }
    var dragging by remember(message.id) { mutableStateOf(false) }
    var thresholdCrossed by remember(message.id) { mutableStateOf(false) }
    val animatedOffset by animateFloatAsState(
        targetValue = if (dragging) dragOffset else 0f,
        animationSpec = if (dragging) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
        },
        label = "messageSwipeOffset",
    )
    val currentOnReplySwipe by rememberUpdatedState(onReplySwipe)
    val replyProgress = (-animatedOffset / thresholdPx).coerceIn(0f, 1f)
    val replyIconScale by animateFloatAsState(
        targetValue = if (replyProgress > 0f) 0.6f + 0.4f * replyProgress else 0.6f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "replyIconScale",
    )
    val hasHiddenSpoilers = message.textEntities.any { it.style == ChatTextStyle.Spoiler }
    var spoilersRevealed by remember(message.id) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth(),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_reply),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 20.dp)
                .size(24.dp)
                .scale(replyIconScale)
                .alpha(replyProgress),
            tint = MaterialTheme.colorScheme.primary,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(message.id, selectionMode) {
                    if (!selectionMode) {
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
                                    haptic()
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
                }
                .then(
                    if (selectionMode) {
                        Modifier.pointerInput(message.id) {
                            detectTapGestures(
                                onTap = { onToggleSelection() },
                                onLongPress = {
                                    haptic()
                                    onToggleSelection()
                                },
                            )
                        }
                    } else {
                        Modifier.pointerInput(message.id) {
                            detectTapGestures(
                                onTap = { onMenuExpandedChange(true) },
                                onLongPress = {
                                    haptic()
                                    onMenuExpandedChange(true)
                                },
                            )
                        }
                    },
                )
                .padding(
                    top = if (groupedWithOlder) 0.dp else 4.dp,
                    bottom = if (groupedWithNewer) 0.dp else 4.dp,
                ),
            horizontalArrangement = if (outgoing) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Bottom,
        ) {
            if (!outgoing && chat.isGroup) {
                if (groupedWithNewer) {
                    Spacer(modifier = Modifier.size(48.dp))
                } else {
                    SenderAvatar(
                        message = message,
                        onClick = message.senderId?.let { senderId ->
                            { onOpenSender(senderId) }
                        },
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
            }
            if (selectionMode && outgoing) {
                SelectionCheck(selected = selected)
                Spacer(modifier = Modifier.width(8.dp))
            }
            Box(
                modifier = Modifier
                    .widthIn(
                        max = if (selectionMode) {
                            (maxBubbleWidth - 32.dp).coerceAtLeast(228.dp)
                        } else {
                            maxBubbleWidth
                        },
                    )
                    .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                    .then(
                        if (selectionMode) {
                            Modifier
                        } else {
                            Modifier.pointerInput(
                                message.id,
                                hasHiddenSpoilers,
                                spoilersRevealed,
                            ) {
                                detectTapGestures(
                                    onTap = {
                                        if (hasHiddenSpoilers && !spoilersRevealed) {
                                            spoilersRevealed = true
                                        } else {
                                            onMenuExpandedChange(true)
                                        }
                                    },
                                    onLongPress = {
                                        haptic()
                                        onMenuExpandedChange(true)
                                    },
                                    onDoubleTap = {
                                        if (!(hasHiddenSpoilers && !spoilersRevealed)) {
                                            haptic()
                                            val emoji = quickReactions.first()
                                            val chosen = message.reactions.any {
                                                it.customEmojiId == null &&
                                                    it.emoji == emoji &&
                                                    it.isChosen
                                            }
                                            onToggleReaction(
                                                message,
                                                MessageReaction(emoji, 0, chosen),
                                            )
                                        }
                                    },
                                )
                            }
                        },
                    )
                    .then(
                        if (focusLayer != null) {
                            // Record the bubble before the parent's blur is applied so it can
                            // be drawn sharp on top of the blurred chat.
                            Modifier
                                .onGloballyPositioned { coordinates ->
                                    onFocusBoundsChange?.invoke(coordinates.boundsInRoot())
                                }
                                .drawWithContent {
                                    focusLayer.record {
                                        this@drawWithContent.drawContent()
                                    }
                                    drawContent()
                                }
                        } else {
                            Modifier
                        },
                    ),
            ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = when {
                        outgoing -> bubbleOuterCorner(bubbleStyle)
                        groupedWithOlder -> bubbleInnerCorner(bubbleStyle)
                        else -> bubbleOuterCorner(bubbleStyle)
                    },
                    topEnd = if (outgoing) {
                        if (groupedWithOlder) {
                            bubbleInnerCorner(bubbleStyle)
                        } else {
                            bubbleOuterCorner(bubbleStyle)
                        }
                    } else {
                        bubbleOuterCorner(bubbleStyle)
                    },
                    bottomStart = if (outgoing) {
                        bubbleOuterCorner(bubbleStyle)
                    } else {
                        bubbleInnerCorner(bubbleStyle)
                    },
                    bottomEnd = if (outgoing) {
                        bubbleInnerCorner(bubbleStyle)
                    } else {
                        bubbleOuterCorner(bubbleStyle)
                    },
                ),
                color = containerColor,
                border = when {
                    selected -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                    highlighted -> BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary)
                    else -> null
                },
            ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = 12.dp,
                    vertical = if (compact) 5.dp else 8.dp,
                ),
            ) {
                val jumpMessageId = message.replyToMessageId?.takeIf {
                    message.replyToChatId == null || message.replyToChatId == message.chatId
                }
                val externalReplyChatId = message.replyToChatId?.takeIf { it != message.chatId }
                val externalReplyMessageId = message.replyToMessageId
                    ?.takeIf { externalReplyChatId != null && it != 0L }
                val replyQuoteSender = message.replyToSender
                    ?: externalReplyPreview?.senderName
                    ?: replyTarget?.let { target ->
                        if (target.outgoing) {
                            stringResource(R.string.chats_you)
                        } else {
                            target.senderName
                        }
                    }
                val messageQuoteText = message.replyToQuoteText?.takeIf { it.isNotBlank() }
                val externalQuoteText = externalReplyPreview?.quoteText?.takeIf { it.isNotBlank() }
                val replyPreviewText = messageQuoteText
                    ?: message.replyToText
                    ?: externalQuoteText
                    ?: externalReplyPreview?.text?.takeIf { it.isNotBlank() }
                    ?: replyTarget?.text?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.chat_reply_message)
                val replyPreview = when {
                    messageQuoteText != null -> formattedAnnotatedString(
                        messageQuoteText,
                        message.replyToQuoteEntities,
                    )
                    externalQuoteText != null -> formattedAnnotatedString(
                        externalQuoteText,
                        externalReplyPreview.quoteEntities,
                    )
                    else -> AnnotatedString(replyPreviewText)
                }
                val hasReplyBlock = jumpMessageId != null ||
                    message.replyToText != null ||
                    message.replyToQuoteText != null ||
                    replyQuoteSender != null ||
                    externalReplyPreview != null ||
                    message.replyToMediaKind != null
                if (hasReplyBlock) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                enabled = jumpMessageId != null ||
                                    (externalReplyChatId != null && externalReplyMessageId != null),
                                onClickLabel = stringResource(R.string.chat_jump_to_message),
                            ) {
                                if (jumpMessageId != null) {
                                    onJumpToMessage(jumpMessageId)
                                } else if (
                                    externalReplyChatId != null &&
                                    externalReplyMessageId != null
                                ) {
                                    onOpenExternalMessage(
                                        externalReplyChatId,
                                        externalReplyMessageId,
                                    )
                                }
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = contentColor.copy(alpha = 0.10f),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (replyQuoteSender != null) {
                                        Text(
                                            text = replyQuoteSender,
                                            style = MaterialTheme.typography.labelMedium
                                                .withFontScale(replyTextScale),
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                    if (message.replyToQuoteText != null) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            painter = painterResource(R.drawable.ic_format_quote),
                                            contentDescription = stringResource(R.string.chat_quoted_marker),
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                Text(
                                    text = replyPreview,
                                    style = MaterialTheme.typography.bodyMedium
                                        .withFontScale(replyTextScale),
                                    color = contentColor.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.size(4.dp))
                }

                if (chat.isGroup && !outgoing && !groupedWithOlder && message.senderName != null) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable(
                            enabled = message.senderId != null,
                        ) {
                            message.senderId?.let(onOpenSender)
                        },
                    )
                }

                if (message.isForwarded) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 2.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_forward),
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = message.forwardedFrom?.let {
                                stringResource(R.string.chat_forwarded_from, it)
                            } ?: stringResource(R.string.chat_forwarded),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                val linkPreview = message.linkPreview
                if (linkPreview != null && linkPreview.showAboveText) {
                    LinkPreviewCard(
                        preview = linkPreview,
                        contentColor = contentColor,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                val poll = message.poll
                if (poll != null) {
                    PollMessage(
                        poll = poll,
                        contentColor = contentColor,
                        onVote = { optionIndices -> onVotePoll(message, optionIndices) },
                    )
                } else {
                    when (val media = message.media) {
                        is ChatMedia.Photo -> PhotoMessage(
                            media = media,
                            albumMessages = albumMessages,
                            contentColor = contentColor,
                            upload = message.upload,
                            onCancelUpload = { onCancelUpload(message) },
                            onCancelAlbumUpload = onCancelUpload,
                            onOpenPhoto = onOpenPhoto,
                            onOpenViewOnce = { onOpenViewOnce(message, media) },
                        )
                        is ChatMedia.Sticker -> StickerMessage(
                            media = media,
                            contentColor = contentColor,
                            onOpenStickerPack = if (selectionMode) {
                                null
                            } else {
                                onOpenStickerPack
                            },
                        )
                        is ChatMedia.Voice -> VoiceMessage(
                            playbackKey = "${chat.id}:${message.id}",
                            media = media,
                            upload = message.upload,
                            contentColor = contentColor,
                            onCancelUpload = { onCancelUpload(message) },
                        )
                        is ChatMedia.Video -> VideoMessage(
                            media = media,
                            upload = message.upload,
                            contentColor = contentColor,
                            onCancelUpload = { onCancelUpload(message) },
                            onOpenVideo = onOpenVideo,
                            onOpenViewOnce = { onOpenViewOnce(message, media) },
                        )
                        is ChatMedia.VideoNote -> VideoNoteMessage(
                            media = media,
                            upload = message.upload,
                            contentColor = contentColor,
                            onCancelUpload = { onCancelUpload(message) },
                            onOpenViewOnce = { onOpenViewOnce(message, media) },
                            onOpenVideoNote = onOpenVideoNote,
                        )
                        is ChatMedia.Animation -> AnimationMessage(
                            media = media,
                            upload = message.upload,
                            contentColor = contentColor,
                            onCancelUpload = { onCancelUpload(message) },
                            onOpenAnimation = onOpenAnimation,
                        )
                        is ChatMedia.Audio -> AudioMessage(
                            playbackKey = "${chat.id}:${message.id}",
                            media = media,
                            upload = message.upload,
                            contentColor = contentColor,
                            onCancelUpload = { onCancelUpload(message) },
                        )
                        is ChatMedia.Document -> DocumentMessage(
                            media = media,
                            upload = message.upload,
                            contentColor = contentColor,
                            onCancelUpload = { onCancelUpload(message) },
                        )
                        is ChatMedia.Expired -> ExpiredMediaMessage(
                            media = media,
                            contentColor = contentColor,
                        )
                        null -> {
                            val emojiOnly = bigEmojiScale > 0f &&
                                message.textEntities.isEmpty() &&
                                message.linkPreview == null
                            val textStyle = when {
                                emojiOnly && bigEmojiScale >= 2f ->
                                    MaterialTheme.typography.displaySmall
                                emojiOnly -> MaterialTheme.typography.headlineLarge
                                else -> MaterialTheme.typography.bodyLarge
                            }
                            Text(
                                text = formattedAnnotatedString(
                                    message.text,
                                    message.textEntities,
                                    revealSpoilers = spoilersRevealed,
                                    spoilerColor = contentColor.copy(alpha = 0.92f),
                                ),
                                style = textStyle.withFontScale(textScale),
                                color = contentColor,
                            )
                        }
                    }
                }

                if (linkPreview != null && !linkPreview.showAboveText) {
                    Spacer(modifier = Modifier.height(6.dp))
                    LinkPreviewCard(
                        preview = linkPreview,
                        contentColor = contentColor,
                    )
                }

                if (message.botKeyboard.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    BotKeyboard(
                        rows = message.botKeyboard,
                        onClick = { button -> onBotButton(message, button) },
                    )
                }

                if (message.reactions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        message.reactions.forEach { reaction ->
                            ReactionChip(
                                reaction = reaction,
                                onClick = { onToggleReaction(message, reaction) },
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (message.hasComments) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onOpenComments(message) }
                                .padding(horizontal = 3.dp, vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_chat),
                                contentDescription = if (message.commentCount > 0) {
                                    stringResource(
                                        R.string.chat_message_comments,
                                        formatCompactCount(message.commentCount),
                                    )
                                } else {
                                    stringResource(R.string.chat_message_comment)
                                },
                                modifier = Modifier.size(13.dp),
                                tint = contentColor.copy(alpha = 0.72f),
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = if (message.commentCount > 0) {
                                    formatCompactCount(message.commentCount)
                                } else {
                                    stringResource(R.string.chat_message_comment)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = contentColor.copy(alpha = 0.72f),
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    if (message.viewCount > 0) {
                        Icon(
                            painter = painterResource(R.drawable.ic_visibility),
                            contentDescription = stringResource(
                                R.string.chat_message_views,
                                formatCompactCount(message.viewCount),
                            ),
                            modifier = Modifier.size(13.dp),
                            tint = contentColor.copy(alpha = 0.72f),
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = formatCompactCount(message.viewCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor.copy(alpha = 0.72f),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    if (message.forwardCount > 0) {
                        Icon(
                            painter = painterResource(R.drawable.ic_forward),
                            contentDescription = stringResource(
                                R.string.chat_message_forwards,
                                formatCompactCount(message.forwardCount),
                            ),
                            modifier = Modifier.size(13.dp),
                            tint = contentColor.copy(alpha = 0.72f),
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = formatCompactCount(message.forwardCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor.copy(alpha = 0.72f),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = message.time,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.7f),
                    )
                    if (outgoing) {
                        Spacer(modifier = Modifier.width(4.dp))
                        when (message.sendState) {
                            MessageSendState.Sending -> Icon(
                                painter = painterResource(R.drawable.ic_schedule),
                                contentDescription = stringResource(R.string.chat_message_sending),
                                modifier = Modifier.size(14.dp),
                                tint = contentColor.copy(alpha = 0.7f),
                            )
                            MessageSendState.Failed -> Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .then(
                                        if (message.canRetry) {
                                            Modifier.clickable(
                                                onClickLabel = retryLabel,
                                                role = Role.Button,
                                            ) { onRetry(message) }
                                        } else {
                                            Modifier
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_error),
                                    contentDescription = stringResource(
                                        if (message.canRetry) {
                                            R.string.chat_message_failed
                                        } else {
                                            R.string.chat_message_not_sent
                                        },
                                    ),
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                            MessageSendState.Sent -> if (message.read) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_done_all),
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = contentColor.copy(alpha = 0.9f),
                                )
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.ic_done),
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
            if (selectionMode && !outgoing) {
                Spacer(modifier = Modifier.width(8.dp))
                SelectionCheck(selected = selected)
            }
            MessageContextMenuPopup(
                expanded = menuExpanded,
                onDismissRequest = { onMenuExpandedChange(false) },
                modifier = Modifier.widthIn(min = 280.dp),
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    quickReactions.forEach { emoji ->
                        val chosen = message.reactions.any {
                            it.customEmojiId == null && it.emoji == emoji && it.isChosen
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onMenuExpandedChange(false)
                                    onToggleReaction(
                                        message,
                                        MessageReaction(emoji, 0, chosen),
                                    )
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = emoji,
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                onMenuExpandedChange(false)
                                onMoreReactions(message)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = stringResource(R.string.chat_reaction_more),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                if (message.outgoing && message.sendState == MessageSendState.Failed && message.canRetry) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.action_retry),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_sync),
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            onMenuExpandedChange(false)
                            onRetry(message)
                        },
                    )
                }
                if (message.sendState == MessageSendState.Sent && message.canBeForwarded()) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.chat_action_forward),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_forward),
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            onMenuExpandedChange(false)
                            onForward()
                        },
                    )
                }
                if (message.sendState == MessageSendState.Sent &&
                    message.media != null &&
                    message.canBeForwarded()
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.chat_action_save_media),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_download),
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            onMenuExpandedChange(false)
                            onSaveMedia(message)
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.chat_action_share),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_share),
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            onMenuExpandedChange(false)
                            onShareMedia(message)
                        },
                    )
                    if (message.media is ChatMedia.Animation) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.chat_action_save_gif),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_gif_box),
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                onMenuExpandedChange(false)
                                onSaveAnimation(message)
                            },
                        )
                    }
                }
                if (message.hasComments) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (message.commentCount > 0) {
                                    stringResource(
                                        R.string.chat_message_comments,
                                        message.commentCount.toString(),
                                    )
                                } else {
                                    stringResource(R.string.chat_message_comment)
                                },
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
                            onMenuExpandedChange(false)
                            onOpenComments(message)
                        },
                    )
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.chat_action_select),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        onMenuExpandedChange(false)
                        onSelect()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.chat_action_reply),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_reply),
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        onMenuExpandedChange(false)
                        onReply(message)
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.chat_action_copy),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_content_copy),
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        onMenuExpandedChange(false)
                        onCopy(message)
                    },
                )
                if (message.text.isNotBlank() && message.sendState == MessageSendState.Sent) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.chat_action_translate),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_translate),
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            onMenuExpandedChange(false)
                            onTranslate(message)
                        },
                    )
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(
                                if (menuShowMore) {
                                    R.string.chat_action_show_less
                                } else {
                                    R.string.chat_action_see_more
                                },
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(
                                if (menuShowMore) {
                                    R.drawable.ic_close
                                } else {
                                    R.drawable.ic_more_vert
                                },
                            ),
                            contentDescription = null,
                        )
                    },
                    onClick = { menuShowMore = !menuShowMore },
                )
                if (menuShowMore) {
                    if (message.canBeQuoted) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.chat_action_quote),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_format_quote),
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                onMenuExpandedChange(false)
                                onQuote(message)
                            },
                        )
                    }
                    if (message.sendState == MessageSendState.Sent) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.chat_action_reply_another_chat),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_reply),
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                onMenuExpandedChange(false)
                                onReplyInAnotherChat(message)
                            },
                        )
                    }
                    if (message.sendState == MessageSendState.Sent) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.chat_action_copy_link),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_link),
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                onMenuExpandedChange(false)
                                onCopyLink(message)
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.chat_action_info),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_info),
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            onMenuExpandedChange(false)
                            onShowInfo(message)
                        },
                    )
                    if (
                        message.outgoing &&
                        message.sendState == MessageSendState.Sent &&
                        (
                            (message.media == null && message.text.isNotBlank()) ||
                                message.media is ChatMedia.Photo ||
                                message.media is ChatMedia.Video ||
                                message.media is ChatMedia.Animation ||
                                message.media is ChatMedia.Audio ||
                                message.media is ChatMedia.Document ||
                                message.media is ChatMedia.Voice
                            )
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.chat_action_edit),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_edit),
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                onMenuExpandedChange(false)
                                onEdit(message)
                            },
                        )
                    }
                    if (message.sendState == MessageSendState.Sent) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(
                                        if (message.isPinned) R.string.chat_action_unpin
                                        else R.string.chat_action_pin,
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
                                onMenuExpandedChange(false)
                                onPinToggle(message, !message.isPinned)
                            },
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(R.string.chat_action_delete),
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
                        onMenuExpandedChange(false)
                        onDelete(message)
                    },
                )
            }
        }
    }
    }
}

@Composable
private fun TranslationDialog(
    message: ChatMessage,
    service: TdlibService,
    onDismiss: () -> Unit,
) {
    var translated by remember(message.id) { mutableStateOf<String?>(null) }
    var loading by remember(message.id) { mutableStateOf(true) }
    var error by remember(message.id) { mutableStateOf<String?>(null) }
    var attempt by remember(message.id) { mutableIntStateOf(0) }

    LaunchedEffect(message.id, attempt) {
        loading = true
        error = null
        service.translateMessage(
            message = message,
            onResult = { text ->
                translated = text
                loading = false
            },
            onError = { messageText ->
                error = messageText
                loading = false
            },
        )
    }

    AppSheet(onDismissRequest = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.chat_translation_title),
            iconRes = R.drawable.ic_translate,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            when {
                loading -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DelayedLoadingIndicator(modifier = Modifier.size(22.dp))
                    Text(
                        text = stringResource(R.string.chat_translation_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                error != null -> Text(
                    text = error ?: stringResource(R.string.chat_translation_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                else -> Text(
                    text = translated.orEmpty(),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        if (error != null) {
            SheetActions(
                confirmLabelRes = R.string.action_retry,
                onConfirm = { attempt += 1 },
                cancelLabelRes = R.string.action_close,
                onCancel = onDismiss,
            )
        } else {
            SheetActions(
                confirmLabelRes = R.string.action_close,
                onConfirm = onDismiss,
            )
        }
    }
}

@Composable
private fun MessageContextMenuPopup(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val expandedState = remember { MutableTransitionState(false) }
    expandedState.targetState = expanded
    if (expandedState.currentState || expandedState.targetState) {
        val density = LocalDensity.current
        val transformOriginState = remember { mutableStateOf(TransformOrigin.Center) }
        val gapPx = remember(density) { with(density) { 14.dp.roundToPx() } }
        val marginPx = remember(density) { with(density) { 12.dp.roundToPx() } }
        val positionProvider = remember(gapPx, marginPx) {
            MessageContextMenuPositionProvider(
                gapPx = gapPx,
                marginPx = marginPx,
                transformOriginState = transformOriginState,
            )
        }
        Popup(
            onDismissRequest = onDismissRequest,
            popupPositionProvider = positionProvider,
            properties = PopupProperties(focusable = true),
        ) {
            MessageContextMenuContent(
                expandedState = expandedState,
                transformOriginState = transformOriginState,
                modifier = modifier,
                content = content,
            )
        }
    }
}

@Composable
private fun MessageContextMenuContent(
    expandedState: MutableTransitionState<Boolean>,
    transformOriginState: MutableState<TransformOrigin>,
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val transition = updateTransition(expandedState, label = "messageContextMenu")
    val scale by transition.animateFloat(
        transitionSpec = {
            if (targetState) {
                spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                )
            } else {
                tween(90)
            }
        },
        label = "messageContextMenuScale",
    ) { visible -> if (visible) 1f else 0.92f }
    val alpha by transition.animateFloat(
        transitionSpec = { tween(120) },
        label = "messageContextMenuAlpha",
    ) { visible -> if (visible) 1f else 0f }
    val scrollState = rememberScrollState()
    val maxHeight = (LocalWindowInfo.current.containerDpSize.height * 0.68f)
        .coerceAtLeast(260.dp)
    Surface(
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
            transformOrigin = transformOriginState.value
        },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 3.dp,
        shadowElevation = 8.dp,
    ) {
        Column(
            modifier = modifier
                .padding(vertical = 8.dp)
                .width(IntrinsicSize.Max)
                .heightIn(max = maxHeight)
                .verticalScroll(scrollState),
            content = content,
        )
    }
}

private class MessageContextMenuPositionProvider(
    private val gapPx: Int,
    private val marginPx: Int,
    private val transformOriginState: MutableState<TransformOrigin>,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val maxX = (windowSize.width - popupContentSize.width - marginPx)
            .coerceAtLeast(marginPx)
        val preferredX = if (anchorBounds.center.x <= windowSize.width / 2) {
            anchorBounds.left
        } else {
            anchorBounds.right - popupContentSize.width
        }
        val x = preferredX.coerceIn(marginPx, maxX)

        val below = anchorBounds.bottom + gapPx
        val above = anchorBounds.top - gapPx - popupContentSize.height
        val fitsBelow = below + popupContentSize.height + marginPx <= windowSize.height
        val fitsAbove = above >= marginPx
        val placeBelow = when {
            fitsBelow -> true
            fitsAbove -> false
            else -> anchorBounds.center.y <= windowSize.height / 2
        }
        val maxY = (windowSize.height - popupContentSize.height - marginPx)
            .coerceAtLeast(marginPx)
        val y = (if (placeBelow) below else above).coerceIn(marginPx, maxY)

        val menuCenterX = x + popupContentSize.width / 2f
        transformOriginState.value = TransformOrigin(
            pivotFractionX = if (menuCenterX < anchorBounds.center.x) 1f else 0f,
            pivotFractionY = if (placeBelow) 0f else 1f,
        )
        return IntOffset(x, y)
    }
}

@Composable
private fun ReactionChip(
    reaction: MessageReaction,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(50)
    val selected = reaction.isChosen
    Surface(
        modifier = Modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = reaction.emoji,
                style = MaterialTheme.typography.labelLarge,
            )
            if (reaction.count > 1) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = reaction.count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
private fun SenderAvatar(message: ChatMessage, onClick: (() -> Unit)? = null) {
    val openProfileLabel = stringResource(R.string.cd_open_profile)
    Box(
        modifier = Modifier
            .size(48.dp)
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(CircleShape)
                        .clickable(
                            onClickLabel = openProfileLabel,
                            role = Role.Button,
                            onClick = onClick,
                        )
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(28.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                val photoPath = message.senderPhotoPath
                if (photoPath != null) {
                    AsyncImage(
                        model = File(photoPath),
                        contentDescription = stringResource(R.string.cd_avatar),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Text(
                        text = message.senderName?.trim()?.take(1)?.uppercase() ?: "?",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun BotKeyboard(
    rows: List<List<BotButton>>,
    onClick: (BotButton) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                row.forEach { button ->
                    OutlinedButton(
                        onClick = { onClick(button) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = button.text,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PollMessage(
    poll: ChatPoll,
    contentColor: Color,
    onVote: (List<Int>) -> Unit,
) {
    var selected by remember(poll.id) {
        mutableStateOf(
            poll.options.mapIndexedNotNull { index, option ->
                index.takeIf { option.isChosen }
            }.toSet(),
        )
    }
    LaunchedEffect(poll.options) {
        selected = poll.options.mapIndexedNotNull { index, option ->
            index.takeIf { option.isChosen }
        }.toSet()
    }
    val showResults = poll.isClosed || poll.canSeeResults
    val canVote = poll.canVote && !poll.isClosed

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = poll.question,
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = contentColor,
        )
        poll.description?.let { description ->
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.75f),
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        poll.options.forEachIndexed { index, option ->
            PollOptionRow(
                option = option,
                chosen = index in selected || option.isChosen,
                showResults = showResults,
                contentColor = contentColor,
                enabled = canVote,
                onClick = {
                    if (canVote) {
                        if (poll.allowsMultipleAnswers) {
                            selected = if (index in selected) {
                                selected - index
                            } else {
                                selected + index
                            }
                        } else {
                            selected = setOf(index)
                            onVote(listOf(index))
                        }
                    }
                },
            )
        }
        if (poll.allowsMultipleAnswers && canVote) {
            FilledTonalButton(
                onClick = { onVote(selected.sorted()) },
                enabled = selected.isNotEmpty(),
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(text = stringResource(R.string.chat_poll_vote))
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = if (poll.totalVoters > 0) {
                    pluralStringResource(
                        R.plurals.chat_poll_votes,
                        poll.totalVoters,
                        poll.totalVoters,
                    )
                } else {
                    stringResource(R.string.chat_poll_no_votes)
                },
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.7f),
            )
            if (poll.isClosed) {
                PollBadge(
                    text = stringResource(R.string.chat_poll_closed),
                    contentColor = contentColor,
                )
            }
            if (poll.isQuiz) {
                PollBadge(
                    text = stringResource(R.string.chat_poll_quiz),
                    contentColor = contentColor,
                )
            }
            if (poll.allowsMultipleAnswers) {
                PollBadge(
                    text = stringResource(R.string.chat_poll_multiple_answers),
                    contentColor = contentColor,
                )
            }
            PollBadge(
                text = stringResource(
                    if (poll.isAnonymous) R.string.chat_poll_anonymous
                    else R.string.chat_poll_public,
                ),
                contentColor = contentColor,
            )
        }
    }
}

@Composable
private fun PollOptionRow(
    option: ChatPollOption,
    chosen: Boolean,
    showResults: Boolean,
    contentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val fraction = (option.percentage.coerceIn(0, 100)) / 100f
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .then(
                if (enabled) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                },
            ),
        shape = MaterialTheme.shapes.medium,
        color = if (chosen) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
        } else {
            contentColor.copy(alpha = 0.08f)
        },
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (chosen) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = option.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor,
                    modifier = Modifier.weight(1f),
                )
                if (showResults) {
                    Text(
                        text = "${option.percentage}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor.copy(alpha = 0.8f),
                    )
                }
            }
            if (showResults) {
                Spacer(modifier = Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(contentColor.copy(alpha = 0.12f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
            }
        }
    }
}

@Composable
private fun PollBadge(text: String, contentColor: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = contentColor.copy(alpha = 0.10f),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor.copy(alpha = 0.8f),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun AlbumPhotoGrid(
    messages: List<ChatMessage>,
    contentColor: Color,
    onCancelUpload: (ChatMessage) -> Unit,
    onOpenPhoto: (String) -> Unit,
) {
    val uploadDescription = stringResource(R.string.chat_upload_photo)
    Column(
        modifier = Modifier.width(260.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        messages.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                row.forEach photo@{ albumMessage ->
                    val photo = albumMessage.media as? ChatMedia.Photo
                        ?: return@photo
                    val path = photo.path
                    val upload = albumMessage.upload
                    var revealed by remember(photo.fileId) {
                        mutableStateOf(!photo.hasSpoiler)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(contentColor.copy(alpha = 0.08f))
                            .then(
                                if (path != null && upload == null) {
                                    Modifier.clickable {
                                        if (revealed) onOpenPhoto(path) else revealed = true
                                    }
                                } else {
                                    Modifier
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            path != null -> {
                                AsyncImage(
                                    model = File(path),
                                    contentDescription = stringResource(R.string.preview_photo),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .blur(if (revealed) 0.dp else 24.dp),
                                    contentScale = ContentScale.Crop,
                                )
                                if (!revealed) {
                                    SpoilerOverlay(onReveal = { revealed = true })
                                }
                            }
                            upload == null -> MediaLoading(contentColor)
                        }
                        upload?.let {
                            MediaUploadProgress(
                                upload = it,
                                contentDescription = uploadDescription,
                                onCancel = { onCancelUpload(albumMessage) },
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }
                    }
                }
                if (row.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SpoilerOverlay(onReveal: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onReveal),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painter = painterResource(R.drawable.ic_visibility),
                contentDescription = null,
                modifier = Modifier.size(26.dp),
                tint = Color.White,
            )
            Spacer(modifier = Modifier.size(4.dp))
            Text(
                text = stringResource(R.string.chat_media_spoiler_hint),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun ViewOncePlaceholder(
    isVideo: Boolean,
    contentColor: Color,
    onOpen: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .width(220.dp)
            .clickable(onClick = onOpen),
        shape = MaterialTheme.shapes.medium,
        color = contentColor.copy(alpha = 0.10f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_visibility),
                contentDescription = null,
                modifier = Modifier.size(30.dp),
                tint = contentColor,
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = stringResource(
                    if (isVideo) R.string.preview_video else R.string.preview_photo,
                ),
                style = MaterialTheme.typography.titleSmall,
                color = contentColor,
            )
            Text(
                text = stringResource(R.string.chat_media_view_once_hint),
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
private fun ExpiredMediaMessage(
    media: ChatMedia.Expired,
    contentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = contentColor.copy(alpha = 0.10f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_visibility_off),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = contentColor.copy(alpha = 0.8f),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Column {
                Text(
                    text = stringResource(
                        if (media.isVideo) R.string.preview_video else R.string.preview_photo,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor,
                )
                Text(
                    text = stringResource(R.string.chat_media_expired),
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.7f),
                )
            }
        }
    }
}

@Composable
private fun PhotoMessage(
    media: ChatMedia.Photo,
    albumMessages: List<ChatMessage>,
    contentColor: Color,
    upload: MessageUpload?,
    onCancelUpload: () -> Unit,
    onCancelAlbumUpload: (ChatMessage) -> Unit,
    onOpenPhoto: (String) -> Unit,
    onOpenViewOnce: () -> Unit,
) {
    val uploadDescription = stringResource(R.string.chat_upload_photo)
    if (media.isSecret) {
        Column {
            Box(contentAlignment = Alignment.Center) {
                ViewOncePlaceholder(
                    isVideo = false,
                    contentColor = contentColor,
                    onOpen = onOpenViewOnce,
                )
                upload?.let {
                    MediaUploadProgress(
                        upload = it,
                        contentDescription = uploadDescription,
                        onCancel = onCancelUpload,
                    )
                }
            }
            MediaCaption(
                caption = media.caption,
                contentColor = contentColor,
                entities = media.captionEntities,
            )
        }
        return
    }
    val ratio = if (media.width > 0 && media.height > 0) {
        media.width.toFloat() / media.height.toFloat()
    } else {
        4f / 3f
    }
    val maxWidth = 260.dp
    val maxHeight = 320.dp
    var width = maxWidth
    var height = width / ratio.coerceAtLeast(0.1f)
    if (height > maxHeight) {
        height = maxHeight
        width = height * ratio
    }
    height = height.coerceAtLeast(120.dp)

    if (albumMessages.size > 1) {
        AlbumPhotoGrid(
            messages = albumMessages,
            contentColor = contentColor,
            onCancelUpload = onCancelAlbumUpload,
            onOpenPhoto = onOpenPhoto,
        )
    } else {
        val photoPath = media.path
        var revealed by remember(media.fileId) { mutableStateOf(!media.hasSpoiler) }
        if (photoPath != null) {
            Box(
                modifier = Modifier
                    .width(width)
                    .height(height)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(enabled = upload == null) {
                        if (revealed) onOpenPhoto(photoPath) else revealed = true
                    },
            ) {
                AsyncImage(
                    model = File(photoPath),
                    contentDescription = stringResource(R.string.preview_photo),
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(if (revealed) 0.dp else 24.dp),
                    contentScale = ContentScale.Crop,
                )
                if (!revealed) {
                    SpoilerOverlay(onReveal = { revealed = true })
                }
                upload?.let {
                    MediaUploadProgress(
                        upload = it,
                        contentDescription = uploadDescription,
                        onCancel = onCancelUpload,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .width(width)
                    .height(height)
                    .clip(RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = contentColor.copy(alpha = 0.10f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (upload == null) {
                            DelayedLoadingIndicator(
                                modifier = Modifier.size(28.dp),
                                color = contentColor.copy(alpha = 0.7f),
                            )
                        }
                    }
                }
                upload?.let {
                    MediaUploadProgress(
                        upload = it,
                        contentDescription = uploadDescription,
                        onCancel = onCancelUpload,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }
    }
    val caption = media.caption
    if (!caption.isNullOrBlank()) {
        Spacer(modifier = Modifier.size(4.dp))
        Text(
            text = formattedAnnotatedString(caption, media.captionEntities),
            style = MaterialTheme.typography.bodyLarge,
            color = contentColor,
        )
    }
}

private fun saveViewerMedia(context: Context, path: String, media: ChatMedia) {
    val saved = MediaSaver.save(context, path, media)
    Toast.makeText(
        context,
        if (saved) R.string.chat_media_saved else R.string.chat_media_save_failed,
        Toast.LENGTH_SHORT,
    ).show()
}

private fun shareViewerMedia(context: Context, path: String, media: ChatMedia) {
    runCatching {
        val file = File(path)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.files",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = MediaSaver.mimeType(media, file)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, null))
    }.onFailure {
        Toast.makeText(context, R.string.chat_share_failed, Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun FullScreenImageViewer(
    paths: List<String>,
    initialIndex: Int,
    allowActions: Boolean = true,
    captions: Map<String, String> = emptyMap(),
    onDismiss: () -> Unit,
) {
    if (paths.isEmpty()) {
        return
    }
    var index by remember(paths) {
        mutableIntStateOf(initialIndex.coerceIn(0, paths.lastIndex))
    }
    val path = paths[index]
    var scale by remember(path) { mutableFloatStateOf(1f) }
    var offset by remember(path) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var zoomJob by remember(path) { mutableStateOf<Job?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val photo = remember(path) {
        ChatMedia.Photo(
            fileId = 0,
            path = path,
            width = 0,
            height = 0,
        )
    }

    fun clampOffset(value: Offset, targetScale: Float): Offset {
        val maxX = containerSize.width * (targetScale - 1f) / 2f
        val maxY = containerSize.height * (targetScale - 1f) / 2f
        return Offset(
            value.x.coerceIn(-maxX, maxX),
            value.y.coerceIn(-maxY, maxY),
        )
    }

    fun animateTransform(targetScale: Float, targetOffset: Offset) {
        zoomJob?.cancel()
        val startScale = scale
        val startOffset = offset
        zoomJob = scope.launch {
            animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) { fraction, _ ->
                scale = startScale + (targetScale - startScale) * fraction
                offset = Offset(
                    startOffset.x + (targetOffset.x - startOffset.x) * fraction,
                    startOffset.y + (targetOffset.y - startOffset.y) * fraction,
                )
            }
        }
    }

    DisposableEffect(path) {
        onDispose { zoomJob?.cancel() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = File(path),
                contentDescription = stringResource(R.string.preview_photo),
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { containerSize = it }
                    .pointerInput(path, containerSize) {
                        detectTapGestures(
                            onDoubleTap = { tap ->
                                if (scale > 1.01f) {
                                    animateTransform(1f, Offset.Zero)
                                } else {
                                    val targetScale = 2.5f
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val targetOffset = clampOffset(
                                        (tap - center) * (1f - targetScale),
                                        targetScale,
                                    )
                                    animateTransform(targetScale, targetOffset)
                                }
                            },
                        )
                    }
                    .pointerInput(path) {
                        detectTransformGestures { centroid, pan, zoom, _ ->
                            zoomJob?.cancel()
                            val previousScale = scale
                            val newScale = (previousScale * zoom).coerceIn(1f, 5f)
                            if (newScale <= 1.001f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                val zoomFactor = newScale / previousScale
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val centroidFromCenter = centroid - center
                                val zoomedOffset = offset * zoomFactor +
                                    centroidFromCenter * (1f - zoomFactor)
                                scale = newScale
                                offset = clampOffset(zoomedOffset + pan, newScale)
                            }
                        }
                    }
                    .pointerInput(paths.size, index, scale) {
                        if (paths.size < 2 || scale > 1.01f) {
                            return@pointerInput
                        }
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var totalX = 0f
                            var totalY = 0f
                            var maxPointers = 1
                            var pressed = true
                            while (pressed) {
                                val event = awaitPointerEvent()
                                maxPointers = maxOf(
                                    maxPointers,
                                    event.changes.count { it.pressed },
                                )
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change != null) {
                                    totalX += change.position.x - change.previousPosition.x
                                    totalY += change.position.y - change.previousPosition.y
                                }
                                pressed = event.changes.any { it.pressed }
                            }
                            val threshold = size.width * 0.18f
                            if (maxPointers == 1 && abs(totalX) > threshold &&
                                abs(totalX) > abs(totalY) * 1.2f
                            ) {
                                if (totalX < 0 && index < paths.lastIndex) {
                                    index++
                                } else if (totalX > 0 && index > 0) {
                                    index--
                                }
                            }
                        }
                    }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
                contentScale = ContentScale.Fit,
            )
            if (paths.size > 1) {
                IconButton(
                    onClick = {
                        index = (index - 1).coerceAtLeast(0)
                    },
                    enabled = index > 0,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(8.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.chat_media_previous),
                        tint = if (index > 0) Color.White else Color.White.copy(alpha = 0.3f),
                    )
                }
                IconButton(
                    onClick = {
                        index = (index + 1).coerceAtMost(paths.lastIndex)
                    },
                    enabled = index < paths.lastIndex,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(8.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_forward),
                        contentDescription = stringResource(R.string.chat_media_next),
                        tint = if (index < paths.lastIndex) {
                            Color.White
                        } else {
                            Color.White.copy(alpha = 0.3f)
                        },
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
            ) {
                if (paths.size > 1) {
                    Text(
                        text = "${index + 1} / ${paths.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (allowActions) {
                        IconButton(
                            onClick = { saveViewerMedia(context, path, photo) },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_download),
                                contentDescription = stringResource(R.string.chat_action_save_media),
                                tint = Color.White,
                            )
                        }
                        IconButton(
                            onClick = { shareViewerMedia(context, path, photo) },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_share),
                                contentDescription = stringResource(R.string.chat_action_share),
                                tint = Color.White,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.cd_close),
                            tint = Color.White,
                        )
                    }
                }
            }
            val caption = captions[path]
            if (!caption.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.75f),
                                ),
                            ),
                        )
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                ) {
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun FullScreenVideoViewer(
    paths: List<String>,
    initialIndex: Int,
    allowNavigation: Boolean = true,
    circular: Boolean = false,
    loop: Boolean = false,
    startMuted: Boolean = false,
    showMute: Boolean = true,
    onDismiss: () -> Unit,
) {
    if (paths.isEmpty()) {
        return
    }
    var index by remember(paths) {
        mutableIntStateOf(initialIndex.coerceIn(0, paths.lastIndex))
    }
    val path = paths[index]
    var videoView by remember(path) { mutableStateOf<VideoView?>(null) }
    var playing by remember(path) { mutableStateOf(true) }
    var durationMs by remember(path) { mutableIntStateOf(0) }
    var positionMs by remember(path) { mutableIntStateOf(0) }
    var scrubPositionMs by remember(path) { mutableStateOf<Int?>(null) }
    var controlsVisible by remember(path) { mutableStateOf(true) }
    var mediaPlayer by remember(path) { mutableStateOf<MediaPlayer?>(null) }
    var muted by remember(path) { mutableStateOf(startMuted) }

    fun setMuted(value: Boolean) {
        muted = value
        val volume = if (value) 0f else 1f
        runCatching { mediaPlayer?.setVolume(volume, volume) }
    }

    fun seekBy(deltaMs: Int) {
        val view = videoView ?: return
        val total = durationMs
        if (total <= 0) {
            return
        }
        val target = (view.currentPosition + deltaMs).coerceIn(0, total)
        view.seekTo(target)
        positionMs = target
        scrubPositionMs = null
        controlsVisible = true
    }

    fun togglePlayback() {
        val view = videoView ?: return
        if (durationMs <= 0) {
            return
        }
        runCatching {
            if (view.isPlaying) {
                view.pause()
                playing = false
            } else {
                if (durationMs > 0 && view.currentPosition >= durationMs - 200) {
                    view.seekTo(0)
                    positionMs = 0
                }
                view.start()
                playing = true
            }
            controlsVisible = true
        }
    }

    DisposableEffect(path) {
        onDispose {
            mediaPlayer = null
            videoView?.stopPlayback()
            videoView = null
        }
    }

    LaunchedEffect(path, playing) {
        while (playing) {
            videoView?.let { view ->
                positionMs = view.currentPosition
                if (view.duration > 0) {
                    durationMs = view.duration
                }
            }
            delay(250)
        }
    }

    LaunchedEffect(controlsVisible, playing, scrubPositionMs) {
        if (controlsVisible && playing && scrubPositionMs == null) {
            delay(3000)
            controlsVisible = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = if (circular) {
                    Modifier
                        .fillMaxWidth(0.82f)
                        .aspectRatio(1f)
                        .clip(CircleShape)
                } else {
                    Modifier.fillMaxSize()
                },
            ) {
                AndroidView(
                    factory = { context ->
                        VideoView(context).apply {
                            tag = path
                            setVideoPath(path)
                            setOnPreparedListener { player ->
                                mediaPlayer = player
                                durationMs = player.duration.coerceAtLeast(0)
                                val volume = if (muted) 0f else 1f
                                runCatching { player.setVolume(volume, volume) }
                                player.start()
                                playing = true
                            }
                            setOnCompletionListener { player ->
                                if (loop) {
                                    runCatching {
                                        player.seekTo(0)
                                        player.start()
                                    }
                                    positionMs = 0
                                    playing = true
                                } else {
                                    playing = false
                                    positionMs = durationMs
                                    controlsVisible = true
                                }
                            }
                            videoView = this
                        }
                    },
                    update = { view ->
                        if (view.tag != path) {
                            view.tag = path
                            view.setVideoPath(path)
                            view.start()
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        controlsVisible = !controlsVisible
                    },
            )
            if (controlsVisible) {
                Surface(
                    onClick = ::togglePlayback,
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f),
                ) {
                    Icon(
                        painter = painterResource(
                            if (playing) R.drawable.ic_pause else R.drawable.ic_play,
                        ),
                        contentDescription = stringResource(
                            if (playing) R.string.audio_pause else R.string.audio_play,
                        ),
                        modifier = Modifier
                            .padding(16.dp)
                            .size(40.dp),
                        tint = Color.White,
                    )
                }
            }
            if (allowNavigation && paths.size > 1) {
                IconButton(
                    onClick = { index = (index - 1).coerceAtLeast(0) },
                    enabled = index > 0,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.35f), CircleShape),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.chat_media_previous),
                        tint = if (index > 0) Color.White else Color.White.copy(alpha = 0.3f),
                    )
                }
                IconButton(
                    onClick = { index = (index + 1).coerceAtMost(paths.lastIndex) },
                    enabled = index < paths.lastIndex,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.35f), CircleShape),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_forward),
                        contentDescription = stringResource(R.string.chat_media_next),
                        tint = if (index < paths.lastIndex) {
                            Color.White
                        } else {
                            Color.White.copy(alpha = 0.3f)
                        },
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
            ) {
                if (paths.size > 1) {
                    Text(
                        text = "${index + 1} / ${paths.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.cd_close),
                        tint = Color.White,
                    )
                }
            }
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.8f),
                                ),
                            ),
                        )
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    val shownPositionMs = scrubPositionMs ?: positionMs
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = formatDuration((shownPositionMs / 1000).coerceAtLeast(0)),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
                        Slider(
                            value = shownPositionMs.toFloat()
                                .coerceIn(0f, durationMs.toFloat().coerceAtLeast(1f)),
                            onValueChange = { value ->
                                if (durationMs > 0) {
                                    scrubPositionMs = value.toInt()
                                    controlsVisible = true
                                }
                            },
                            onValueChangeFinished = {
                                val target = scrubPositionMs
                                scrubPositionMs = null
                                if (target != null) {
                                    videoView?.seekTo(target)
                                    positionMs = target
                                }
                            },
                            valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                            enabled = durationMs > 0,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color.White.copy(alpha = 0.35f),
                            ),
                        )
                        Text(
                            text = formatDuration((durationMs / 1000).coerceAtLeast(0)),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (showMute) {
                            IconButton(onClick = { setMuted(!muted) }) {
                                Icon(
                                    painter = painterResource(
                                        if (muted) {
                                            R.drawable.ic_volume_off
                                        } else {
                                            R.drawable.ic_volume_up
                                        },
                                    ),
                                    contentDescription = stringResource(
                                        if (muted) {
                                            R.string.chat_media_unmute
                                        } else {
                                            R.string.chat_media_mute
                                        },
                                    ),
                                    tint = Color.White,
                                )
                            }
                        }
                        IconButton(onClick = { seekBy(-10_000) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_replay_10),
                                contentDescription = stringResource(R.string.chat_media_back_10),
                                tint = Color.White,
                            )
                        }
                        IconButton(onClick = ::togglePlayback) {
                            Icon(
                                painter = painterResource(
                                    if (playing) R.drawable.ic_pause else R.drawable.ic_play,
                                ),
                                contentDescription = stringResource(
                                    if (playing) R.string.audio_pause else R.string.audio_play,
                                ),
                                tint = Color.White,
                            )
                        }
                        IconButton(onClick = { seekBy(10_000) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_forward_10),
                                contentDescription = stringResource(R.string.chat_media_forward_10),
                                tint = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StickerMessage(
    media: ChatMedia.Sticker,
    contentColor: Color,
    onOpenStickerPack: ((Long) -> Unit)? = null,
) {
    val stickerPath = media.path
    val thumbnailPath = media.thumbnailPath
    val animatedWebm = media.isAnimated &&
        stickerPath?.endsWith(".webm", ignoreCase = true) == true
    val openPackLabel = stringResource(R.string.chat_open_sticker_pack)
    if (animatedWebm) {
        var videoView by remember(stickerPath) { mutableStateOf<VideoView?>(null) }
        DisposableEffect(stickerPath) {
            onDispose {
                videoView?.stopPlayback()
                videoView = null
            }
        }
        Box(
            modifier = Modifier
                .size(160.dp)
                .clip(RoundedCornerShape(12.dp)),
        ) {
            AndroidView(
                factory = { context ->
                    VideoView(context).apply {
                        setAudioFocusRequest(AudioManager.AUDIOFOCUS_NONE)
                        setVideoPath(stickerPath)
                        setOnPreparedListener { player ->
                            player.isLooping = true
                            player.setVolume(0f, 0f)
                            start()
                        }
                        videoView = this
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
            if (onOpenStickerPack != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(onClickLabel = openPackLabel) {
                            onOpenStickerPack.invoke(media.setId)
                        },
                )
            }
        }
        return
    }
    val imagePath = thumbnailPath ?: stickerPath
    val openPackModifier = if (onOpenStickerPack != null) {
        Modifier.clickable(onClickLabel = openPackLabel) {
            onOpenStickerPack.invoke(media.setId)
        }
    } else {
        Modifier
    }
    if (imagePath != null) {
        AsyncImage(
            model = File(imagePath),
            contentDescription = stringResource(R.string.preview_sticker),
            modifier = Modifier
                .size(160.dp)
                .clip(RoundedCornerShape(12.dp))
                .then(openPackModifier),
            contentScale = ContentScale.Fit,
        )
    } else {
        Text(
            text = media.emoji.ifBlank { stringResource(R.string.preview_sticker) },
            style = MaterialTheme.typography.displayMedium,
            color = contentColor,
            modifier = openPackModifier,
        )
    }
}

@Composable
private fun VoiceMessage(
    playbackKey: String,
    media: ChatMedia.Voice,
    contentColor: Color,
    upload: MessageUpload?,
    onCancelUpload: () -> Unit,
) {
    val context = LocalContext.current
    val voiceTitle = stringResource(R.string.preview_voice)
    val uploadDescription = stringResource(R.string.chat_upload_voice)
    val playback by AudioPlaybackController.state.collectAsState()
    val isCurrent = playback.key == playbackKey
    val playing = isCurrent && playback.isPlaying
    val positionMs = if (isCurrent) playback.positionMs else 0
    val fallbackDurationMs = (media.duration * 1000).coerceAtLeast(0)
    val durationMs = if (isCurrent && playback.durationMs > 0) {
        playback.durationMs
    } else {
        fallbackDurationMs
    }
    var localSpeed by remember(media.path) { mutableFloatStateOf(1f) }
    val speed = if (isCurrent) playback.speed else localSpeed
    var dragPositionMs by remember(playbackKey) { mutableStateOf<Int?>(null) }
    val shownPositionMs = dragPositionMs ?: positionMs

    fun startAt(targetMs: Int?) {
        val path = media.path ?: return
        if (isCurrent) {
            if (targetMs != null) {
                AudioPlaybackController.seek(context, targetMs)
            }
        } else {
            AudioPlaybackController.play(
                context = context,
                key = playbackKey,
                path = path,
                title = voiceTitle,
                durationMs = fallbackDurationMs,
                speed = localSpeed,
            )
            if (targetMs != null && targetMs > 0) {
                AudioPlaybackController.seek(context, targetMs)
            }
        }
    }

    fun seekBy(deltaMs: Int) {
        if (!isCurrent || durationMs <= 0) {
            return
        }
        AudioPlaybackController.seek(
            context,
            (positionMs + deltaMs).coerceIn(0, durationMs),
        )
    }

    Column {
        Box(contentAlignment = Alignment.Center) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(
                        onClick = {
                            val path = media.path
                            if (path != null) {
                                AudioPlaybackController.toggle(
                                    context = context,
                                    key = playbackKey,
                                    path = path,
                                    title = voiceTitle,
                                    durationMs = fallbackDurationMs,
                                    speed = localSpeed,
                                )
                            }
                        },
                        enabled = media.path != null && upload == null,
                    ) {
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
                            tint = contentColor,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${formatDuration((shownPositionMs / 1000).toInt())} / " +
                                formatDuration((durationMs / 1000).toInt()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = contentColor,
                        )
                        Text(
                            text = voiceTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor.copy(alpha = 0.7f),
                        )
                    }
                    TextButton(
                        onClick = {
                            val next = nextPlaybackSpeed(speed)
                            localSpeed = next
                            if (isCurrent) {
                                AudioPlaybackController.setSpeed(context, next)
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier.height(32.dp),
                    ) {
                        Text(
                            text = formatPlaybackSpeed(speed),
                            style = MaterialTheme.typography.labelMedium,
                            color = contentColor,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(
                        onClick = { seekBy(-10_000) },
                        enabled = isCurrent && durationMs > 0 && upload == null,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_replay_10),
                            contentDescription = stringResource(R.string.chat_media_back_10),
                            tint = contentColor,
                        )
                    }
                    Slider(
                        value = shownPositionMs.toFloat()
                            .coerceIn(0f, durationMs.toFloat().coerceAtLeast(1f)),
                        onValueChange = { value ->
                            dragPositionMs = value.toInt()
                        },
                        onValueChangeFinished = {
                            val target = dragPositionMs
                            dragPositionMs = null
                            if (target != null) {
                                startAt(target)
                            }
                        },
                        valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                        enabled = media.path != null && durationMs > 0 && upload == null,
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp),
                    )
                    IconButton(
                        onClick = { seekBy(10_000) },
                        enabled = isCurrent && durationMs > 0 && upload == null,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_forward_10),
                            contentDescription = stringResource(R.string.chat_media_forward_10),
                            tint = contentColor,
                        )
                    }
                }
            }
            upload?.let {
                MediaUploadProgress(
                    upload = it,
                    contentDescription = uploadDescription,
                    onCancel = onCancelUpload,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
        val caption = media.caption
        if (!caption.isNullOrBlank()) {
            Spacer(modifier = Modifier.size(4.dp))
            Text(
                text = formattedAnnotatedString(caption, media.captionEntities),
                style = MaterialTheme.typography.bodyLarge,
                color = contentColor,
            )
        }
    }
}

@Composable
private fun VideoMessage(
    media: ChatMedia.Video,
    contentColor: Color,
    upload: MessageUpload?,
    onCancelUpload: () -> Unit,
    onOpenVideo: (String) -> Unit,
    onOpenViewOnce: () -> Unit,
) {
    val uploadDescription = stringResource(R.string.chat_upload_video)
    if (media.isSecret) {
        Column {
            Box(contentAlignment = Alignment.Center) {
                ViewOncePlaceholder(
                    isVideo = true,
                    contentColor = contentColor,
                    onOpen = onOpenViewOnce,
                )
                upload?.let {
                    MediaUploadProgress(
                        upload = it,
                        contentDescription = uploadDescription,
                        onCancel = onCancelUpload,
                    )
                }
            }
            MediaCaption(
                caption = media.caption,
                contentColor = contentColor,
                entities = media.captionEntities,
            )
        }
        return
    }
    val videoPath = media.path
    var videoView by remember(videoPath) { mutableStateOf<VideoView?>(null) }
    var playerActive by remember(videoPath) { mutableStateOf(false) }
    var playing by remember(videoPath) { mutableStateOf(false) }
    var durationMs by remember(videoPath) { mutableIntStateOf(0) }
    var positionMs by remember(videoPath) { mutableIntStateOf(0) }
    var muted by remember(videoPath) { mutableStateOf(false) }
    var mediaPlayer by remember(videoPath) { mutableStateOf<MediaPlayer?>(null) }
    var revealed by remember(media.fileId) { mutableStateOf(!media.hasSpoiler) }

    DisposableEffect(videoPath) {
        onDispose {
            mediaPlayer = null
            videoView?.stopPlayback()
            videoView = null
        }
    }

    LaunchedEffect(videoPath, playerActive, playing) {
        while (playerActive && playing) {
            videoView?.let { view ->
                positionMs = view.currentPosition
                if (view.duration > 0) {
                    durationMs = view.duration
                }
            }
            delay(250)
        }
    }

    Column {
        Box(
            modifier = Modifier
                .width(260.dp)
                .height(180.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            val thumbnailPath = media.thumbnailPath
            if (!revealed) {
                if (thumbnailPath != null) {
                    AsyncImage(
                        model = File(thumbnailPath),
                        contentDescription = stringResource(R.string.preview_video),
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(24.dp),
                        contentScale = ContentScale.Crop,
                    )
                }
                SpoilerOverlay(onReveal = { revealed = true })
            } else {
                if (videoPath != null && playerActive) {
                    AndroidView(
                        factory = { context ->
                            VideoView(context).apply {
                                tag = videoPath
                                setVideoPath(videoPath)
                                setOnPreparedListener { player ->
                                    mediaPlayer = player
                                    durationMs = player.duration.coerceAtLeast(0)
                                    val volume = if (muted) 0f else 1f
                                    runCatching { player.setVolume(volume, volume) }
                                    start()
                                    playing = true
                                }
                                setOnCompletionListener {
                                    playing = false
                                    positionMs = durationMs
                                }
                                videoView = this
                            }
                        },
                        update = { view ->
                            if (view.tag != videoPath) {
                                view.tag = videoPath
                                view.setVideoPath(videoPath)
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (thumbnailPath != null) {
                    AsyncImage(
                        model = File(thumbnailPath),
                        contentDescription = stringResource(R.string.preview_video),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    MediaLoading(contentColor)
                }
                if (videoPath != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable {
                                if (!playerActive) {
                                    playerActive = true
                                    return@clickable
                                }
                                val view = videoView ?: return@clickable
                                runCatching {
                                    if (view.isPlaying) {
                                        view.pause()
                                        playing = false
                                    } else {
                                        view.start()
                                        playing = true
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!playing && upload == null) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.45f),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_play),
                                    contentDescription = stringResource(R.string.preview_video),
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .size(32.dp),
                                    tint = Color.White,
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            runCatching {
                                videoView?.pause()
                            }
                            playing = false
                            onOpenVideo(videoPath)
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(Color.Black.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_fullscreen),
                                contentDescription = stringResource(
                                    R.string.chat_media_fullscreen,
                                ),
                                modifier = Modifier.size(20.dp),
                                tint = Color.White,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(40.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.55f),
                                    ),
                                ),
                            ),
                    )
                    if (playerActive) {
                        IconButton(
                            onClick = {
                                val nextMuted = !muted
                                muted = nextMuted
                                val volume = if (nextMuted) 0f else 1f
                                runCatching { mediaPlayer?.setVolume(volume, volume) }
                            },
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(2.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(Color.Black.copy(alpha = 0.45f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (muted) {
                                            R.drawable.ic_volume_off
                                        } else {
                                            R.drawable.ic_volume_up
                                        },
                                    ),
                                    contentDescription = stringResource(
                                        if (muted) {
                                            R.string.chat_media_unmute
                                        } else {
                                            R.string.chat_media_mute
                                        },
                                    ),
                                    modifier = Modifier.size(18.dp),
                                    tint = Color.White,
                                )
                            }
                        }
                    }
                    Text(
                        text = formatDuration(
                            if (durationMs > 0) durationMs / 1000 else media.duration,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(Color.White.copy(alpha = 0.3f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(
                                    if (durationMs > 0) {
                                        (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
                                    } else {
                                        0f
                                    },
                                )
                                .fillMaxHeight()
                                .background(Color.White),
                        )
                    }
                }
            }
            upload?.let {
                MediaUploadProgress(
                    upload = it,
                    contentDescription = uploadDescription,
                    onCancel = onCancelUpload,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
        MediaCaption(
            caption = media.caption,
            contentColor = contentColor,
            entities = media.captionEntities,
        )
    }
}

@Composable
private fun VideoNoteMessage(
    media: ChatMedia.VideoNote,
    contentColor: Color,
    upload: MessageUpload?,
    onCancelUpload: () -> Unit,
    onOpenViewOnce: () -> Unit,
    onOpenVideoNote: (String) -> Unit,
) {
    val uploadDescription = stringResource(R.string.chat_upload_video_message)
    if (media.isSecret) {
        Box(contentAlignment = Alignment.Center) {
            ViewOncePlaceholder(
                isVideo = true,
                contentColor = contentColor,
                onOpen = onOpenViewOnce,
            )
            upload?.let {
                MediaUploadProgress(
                    upload = it,
                    contentDescription = uploadDescription,
                    onCancel = onCancelUpload,
                )
            }
        }
        return
    }
    val videoPath = media.path
    var videoView by remember(videoPath) { mutableStateOf<VideoView?>(null) }
    var playerActive by remember(videoPath) { mutableStateOf(false) }
    var playing by remember(videoPath) { mutableStateOf(false) }
    var durationMs by remember(videoPath) { mutableIntStateOf(0) }
    var positionMs by remember(videoPath) { mutableIntStateOf(0) }
    var muted by remember(videoPath) { mutableStateOf(false) }
    var mediaPlayer by remember(videoPath) { mutableStateOf<MediaPlayer?>(null) }
    DisposableEffect(videoPath) {
        onDispose {
            mediaPlayer = null
            videoView?.stopPlayback()
            videoView = null
        }
    }
    LaunchedEffect(videoPath, playerActive, playing) {
        while (playerActive && playing) {
            videoView?.let { view ->
                positionMs = view.currentPosition
                if (view.duration > 0) {
                    durationMs = view.duration
                }
            }
            delay(250)
        }
    }
    val description = stringResource(R.string.preview_video_message)
    val totalDurationMs = if (durationMs > 0) durationMs else media.duration * 1000
    val progress = if (totalDurationMs > 0) {
        (positionMs.toFloat() / totalDurationMs).coerceIn(0f, 1f)
    } else {
        0f
    }
    Box(
        modifier = Modifier.size(204.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(200.dp)
                .clip(CircleShape)
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            if (videoPath != null && playerActive) {
                AndroidView(
                    factory = { context ->
                        FrameLayout(context).apply {
                            val view = VideoView(context).apply {
                                tag = videoPath
                                setVideoPath(videoPath)
                                setOnPreparedListener { player ->
                                    mediaPlayer = player
                                    durationMs = player.duration.coerceAtLeast(0)
                                    val volume = if (muted) 0f else 1f
                                    runCatching { player.setVolume(volume, volume) }
                                    start()
                                    playing = true
                                }
                                setOnCompletionListener { player ->
                                    playing = false
                                    positionMs = 0
                                    runCatching { player.seekTo(0) }
                                }
                                setOnErrorListener { _, _, _ ->
                                    playing = false
                                    true
                                }
                            }
                            addView(
                                view,
                                FrameLayout.LayoutParams(
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                    Gravity.CENTER,
                                ),
                            )
                            videoView = view
                        }
                    },
                    update = { container ->
                        val view = container.getChildAt(0) as? VideoView ?: return@AndroidView
                        if (view.tag != videoPath) {
                            view.tag = videoPath
                            view.setVideoPath(videoPath)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                val thumbnailPath = media.thumbnailPath
                if (thumbnailPath != null) {
                    AsyncImage(
                        model = File(thumbnailPath),
                        contentDescription = description,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    MediaLoading(contentColor)
                }
            }
            if (videoPath != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(onClickLabel = description) {
                            if (!playerActive) {
                                playerActive = true
                                return@clickable
                            }
                            val view = videoView ?: return@clickable
                            runCatching {
                                if (view.isPlaying) {
                                    view.pause()
                                    playing = false
                                } else {
                                    view.start()
                                    playing = true
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (!playing && upload == null) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.45f),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_play),
                                contentDescription = description,
                                modifier = Modifier
                                    .padding(12.dp)
                                    .size(32.dp),
                                tint = Color.White,
                            )
                        }
                    }
                }
            }
            upload?.let {
                MediaUploadProgress(
                    upload = it,
                    contentDescription = uploadDescription,
                    onCancel = onCancelUpload,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
        Canvas(modifier = Modifier.matchParentSize()) {
            val stroke = 2.5.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = Color.White.copy(alpha = 0.25f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke),
            )
            if (progress > 0f) {
                drawArc(
                    color = Color.White,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        if (playerActive) {
            IconButton(
                onClick = {
                    val nextMuted = !muted
                    muted = nextMuted
                    val volume = if (nextMuted) 0f else 1f
                    runCatching { mediaPlayer?.setVolume(volume, volume) }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(
                            if (muted) R.drawable.ic_volume_off else R.drawable.ic_volume_up,
                        ),
                        contentDescription = stringResource(
                            if (muted) R.string.chat_media_unmute else R.string.chat_media_mute,
                        ),
                        modifier = Modifier.size(18.dp),
                        tint = Color.White,
                    )
                }
            }
        }
        if (videoPath != null && upload == null) {
            IconButton(
                onClick = {
                    runCatching { videoView?.pause() }
                    playing = false
                    onOpenVideoNote(videoPath)
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_fullscreen),
                        contentDescription = stringResource(R.string.chat_media_fullscreen),
                        modifier = Modifier.size(18.dp),
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimationMessage(
    media: ChatMedia.Animation,
    contentColor: Color,
    upload: MessageUpload?,
    onCancelUpload: () -> Unit,
    onOpenAnimation: (String) -> Unit,
) {
    val uploadDescription = stringResource(R.string.chat_upload_animation)
    val videoPath = media.path
    var videoView by remember(videoPath) { mutableStateOf<VideoView?>(null) }
    var revealed by remember(media.fileId) { mutableStateOf(!media.hasSpoiler) }
    DisposableEffect(videoPath) {
        onDispose {
            videoView?.stopPlayback()
            videoView = null
        }
    }
    Box(contentAlignment = Alignment.Center) {
        when {
            !revealed -> {
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    val thumbnailPath = media.thumbnailPath
                    if (thumbnailPath != null) {
                        AsyncImage(
                            model = File(thumbnailPath),
                            contentDescription = stringResource(R.string.preview_animation),
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(24.dp),
                            contentScale = ContentScale.Crop,
                        )
                    }
                    SpoilerOverlay(onReveal = { revealed = true })
                }
            }
            videoPath != null && upload == null -> {
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    AndroidView(
                        factory = { context ->
                            VideoView(context).apply {
                                setAudioFocusRequest(AudioManager.AUDIOFOCUS_NONE)
                                setVideoPath(videoPath)
                                setOnPreparedListener { player ->
                                    player.isLooping = true
                                    player.setVolume(0f, 0f)
                                    start()
                                }
                                videoView = this
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                onClickLabel = stringResource(R.string.preview_gif),
                            ) {
                                onOpenAnimation(videoPath)
                            },
                    )
                    Text(
                        text = stringResource(R.string.preview_gif),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .background(
                                color = Color.Black.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(4.dp),
                            )
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
            }
            media.thumbnailPath != null -> {
                AsyncImage(
                    model = File(media.thumbnailPath),
                    contentDescription = stringResource(R.string.preview_animation),
                    modifier = Modifier
                        .size(220.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Fit,
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .width(220.dp)
                        .height(160.dp)
                        .clip(RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    MediaLoading(contentColor)
                }
            }
        }
        upload?.let {
            MediaUploadProgress(
                upload = it,
                contentDescription = uploadDescription,
                onCancel = onCancelUpload,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
    MediaCaption(
        caption = media.caption,
        contentColor = contentColor,
        entities = media.captionEntities,
    )
}

@Composable
private fun AudioMessage(
    playbackKey: String,
    media: ChatMedia.Audio,
    contentColor: Color,
    upload: MessageUpload?,
    onCancelUpload: () -> Unit,
) {
    val context = LocalContext.current
    val uploadDescription = stringResource(R.string.chat_upload_audio)
    val playback by AudioPlaybackController.state.collectAsState()
    val isCurrent = playback.key == playbackKey
    val playing = isCurrent && playback.isPlaying
    val positionMs = if (isCurrent) playback.positionMs else 0
    val fallbackDurationMs = (media.duration * 1000).coerceAtLeast(0)
    val durationMs = if (isCurrent && playback.durationMs > 0) {
        playback.durationMs
    } else {
        fallbackDurationMs
    }
    var localSpeed by remember(media.path) { mutableFloatStateOf(1f) }
    val speed = if (isCurrent) playback.speed else localSpeed
    val title = media.title?.takeIf { it.isNotBlank() }
        ?: media.fileName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.preview_audio)
    var dragPositionMs by remember(playbackKey) { mutableStateOf<Int?>(null) }
    val shownPositionMs = dragPositionMs ?: positionMs

    fun startAt(targetMs: Int?) {
        val path = media.path ?: return
        if (isCurrent) {
            if (targetMs != null) {
                AudioPlaybackController.seek(context, targetMs)
            }
        } else {
            AudioPlaybackController.play(
                context = context,
                key = playbackKey,
                path = path,
                title = title,
                durationMs = fallbackDurationMs,
                speed = localSpeed,
            )
            if (targetMs != null && targetMs > 0) {
                AudioPlaybackController.seek(context, targetMs)
            }
        }
    }

    fun seekBy(deltaMs: Int) {
        if (!isCurrent || durationMs <= 0) {
            return
        }
        AudioPlaybackController.seek(
            context,
            (positionMs + deltaMs).coerceIn(0, durationMs),
        )
    }

    Box(
        modifier = Modifier.widthIn(max = 260.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(
                    onClick = {
                        val path = media.path
                        if (path != null) {
                            AudioPlaybackController.toggle(
                                context = context,
                                key = playbackKey,
                                path = path,
                                title = title,
                                durationMs = fallbackDurationMs,
                                speed = localSpeed,
                            )
                        }
                    },
                    enabled = media.path != null && upload == null,
                ) {
                    Icon(
                        painter = painterResource(
                            if (playing) R.drawable.ic_pause else R.drawable.ic_play,
                        ),
                        contentDescription = stringResource(
                            if (playing) R.string.audio_pause else R.string.audio_play,
                        ),
                        tint = contentColor,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOfNotNull(
                            media.performer?.takeIf { it.isNotBlank() },
                            "${formatDuration((shownPositionMs / 1000).toInt())} / " +
                                formatDuration((durationMs / 1000).toInt()),
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.7f),
                    )
                }
                TextButton(
                    onClick = {
                        val next = nextPlaybackSpeed(speed)
                        localSpeed = next
                        if (isCurrent) {
                            AudioPlaybackController.setSpeed(context, next)
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.height(32.dp),
                ) {
                    Text(
                        text = formatPlaybackSpeed(speed),
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                IconButton(
                    onClick = { seekBy(-10_000) },
                    enabled = isCurrent && durationMs > 0 && upload == null,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_replay_10),
                        contentDescription = stringResource(R.string.chat_media_back_10),
                        tint = contentColor,
                    )
                }
                Slider(
                    value = shownPositionMs.toFloat()
                        .coerceIn(0f, durationMs.toFloat().coerceAtLeast(1f)),
                    onValueChange = { value ->
                        dragPositionMs = value.toInt()
                    },
                    onValueChangeFinished = {
                        val target = dragPositionMs
                        dragPositionMs = null
                        if (target != null) {
                            startAt(target)
                        }
                    },
                    valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                    enabled = media.path != null && durationMs > 0 && upload == null,
                    modifier = Modifier
                        .weight(1f)
                        .height(24.dp),
                )
                IconButton(
                    onClick = { seekBy(10_000) },
                    enabled = isCurrent && durationMs > 0 && upload == null,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_forward_10),
                        contentDescription = stringResource(R.string.chat_media_forward_10),
                        tint = contentColor,
                    )
                }
            }
        }
        upload?.let {
            MediaUploadProgress(
                upload = it,
                contentDescription = uploadDescription,
                onCancel = onCancelUpload,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
    MediaCaption(
        caption = media.caption,
        contentColor = contentColor,
        entities = media.captionEntities,
    )
}

@Composable
private fun DocumentMessage(
    media: ChatMedia.Document,
    contentColor: Color,
    upload: MessageUpload?,
    onCancelUpload: () -> Unit,
) {
    val context = LocalContext.current
    val uploadDescription = stringResource(R.string.chat_upload_document)
    val path = media.path
    val fileName = media.fileName
        ?: path?.let { File(it).name }
        ?: stringResource(R.string.preview_file)
    val details = listOfNotNull(
        formatFileSize(media.size).takeIf { it.isNotBlank() },
        media.mimeType?.takeIf { it.isNotBlank() },
    ).joinToString(" · ")

    fun openDocument() {
        val currentPath = path ?: return
        val file = File(currentPath)
        runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.files",
                file,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, media.mimeType ?: "*/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        }
    }

    Box(contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier
                .widthIn(max = 260.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(contentColor.copy(alpha = 0.08f))
                .clickable(enabled = path != null && upload == null) { openDocument() }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_insert_drive_file),
                contentDescription = null,
                tint = contentColor,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = fileName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (details.isNotBlank()) {
                    Text(
                        text = details,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (path == null && upload == null) {
                DelayedLoadingIndicator(
                    modifier = Modifier.size(18.dp),
                    color = contentColor.copy(alpha = 0.7f),
                )
            }
        }
        upload?.let {
            MediaUploadProgress(
                upload = it,
                contentDescription = uploadDescription,
                onCancel = onCancelUpload,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
    MediaCaption(
        caption = media.caption,
        contentColor = contentColor,
        entities = media.captionEntities,
    )
}

@Composable
private fun MediaLoading(contentColor: Color) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = contentColor.copy(alpha = 0.10f),
    ) {
        Box(contentAlignment = Alignment.Center) {
            DelayedLoadingIndicator(
                modifier = Modifier.size(28.dp),
                color = contentColor.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
private fun MediaCaption(
    caption: String?,
    contentColor: Color,
    entities: List<ChatTextEntity> = emptyList(),
) {
    if (!caption.isNullOrBlank()) {
        Spacer(modifier = Modifier.size(4.dp))
        Text(
            text = formattedAnnotatedString(caption, entities),
            style = MaterialTheme.typography.bodyLarge,
            color = contentColor,
        )
    }
}

private fun ChatMessage.canBeForwarded(): Boolean = when (val current = media) {
    null -> true
    is ChatMedia.Photo -> !current.isSecret
    is ChatMedia.Video -> !current.isSecret
    is ChatMedia.VideoNote -> !current.isSecret
    is ChatMedia.Expired -> false
    else -> true
}

private fun bigEmojiScale(text: String): Float {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) {
        return 0f
    }
    val codePoints = trimmed.codePoints().toArray()
    if (codePoints.size > 16) {
        return 0f
    }
    var count = 0
    var joined = false
    var previousRegional = false
    for (cp in codePoints) {
        when {
            cp == 0x200D -> joined = true
            cp == 0xFE0F || cp == 0xFE0E || cp == 0x20E3 -> Unit
            cp in 0x1F3FB..0x1F3FF -> Unit
            Character.isWhitespace(cp) -> {
                if (cp == '\n'.code) {
                    return 0f
                }
                joined = false
                previousRegional = false
            }
            cp in 0x1F1E6..0x1F1FF -> {
                if (!joined && !previousRegional) {
                    count += 1
                }
                joined = false
                previousRegional = true
            }
            isEmojiCodePoint(cp) -> {
                if (!joined) {
                    count += 1
                }
                joined = false
                previousRegional = false
            }
            else -> return 0f
        }
    }
    return when {
        count == 1 -> 2.4f
        count <= 3 -> 1.8f
        else -> 0f
    }
}

private fun isEmojiCodePoint(cp: Int): Boolean {
    return cp in 0x1F000..0x1FAFF ||
        cp in 0x2600..0x27BF ||
        cp in 0x2190..0x21FF ||
        cp in 0x2300..0x23FF ||
        cp in 0x2B00..0x2BFF ||
        cp in 0x1F1E6..0x1F1FF ||
        cp == 0x00A9 ||
        cp == 0x00AE ||
        cp == 0x203C ||
        cp == 0x2049 ||
        cp == 0x2122 ||
        cp == 0x2139 ||
        cp == 0x3030 ||
        cp == 0x303D ||
        cp == 0x3297 ||
        cp == 0x3299
}

private fun TextStyle.withFontScale(scale: Float): TextStyle = copy(
    fontSize = if (fontSize.isSpecified) fontSize * scale else fontSize,
    lineHeight = if (lineHeight.isSpecified) lineHeight * scale else lineHeight,
)

private fun formatCompactCount(value: Int): String {
    if (value < 1_000) {
        return value.toString()
    }
    val divisor = if (value >= 1_000_000) 1_000_000f else 1_000f
    val suffix = if (value >= 1_000_000) "M" else "K"
    return String.format(Locale.getDefault(), "%.1f", value / divisor)
        .removeSuffix(".0") + suffix
}

private fun bubbleOuterCorner(style: BubbleStyle): Dp = when (style) {
    BubbleStyle.Rounded -> 26.dp
    BubbleStyle.Soft -> 20.dp
    BubbleStyle.Square -> 8.dp
}

private fun bubbleInnerCorner(style: BubbleStyle): Dp = when (style) {
    BubbleStyle.Rounded -> 8.dp
    BubbleStyle.Soft -> 6.dp
    BubbleStyle.Square -> 3.dp
}

@Composable
private fun chatWallpaperColor(wallpaper: ChatWallpaper): Color {
    val base = MaterialTheme.colorScheme.surface
    val tint = when (wallpaper) {
        ChatWallpaper.Default -> return base
        ChatWallpaper.Meadow -> Color(0xFF4CAF50)
        ChatWallpaper.Sunset -> Color(0xFFFF7043)
        ChatWallpaper.Lavender -> Color(0xFF9C27B0)
        ChatWallpaper.Graphite -> Color(0xFF263238)
        ChatWallpaper.Ocean -> Color(0xFF2196F3)
    }
    val alpha = if (wallpaper == ChatWallpaper.Graphite) 0.16f else 0.10f
    return tint.copy(alpha = alpha).compositeOver(base)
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

private fun applyPlaybackSpeed(player: MediaPlayer, speed: Float) {
    runCatching {
        player.playbackParams = player.playbackParams.setSpeed(speed)
    }
}

private fun nextPlaybackSpeed(current: Float): Float = when (current) {
    1f -> 1.5f
    1.5f -> 2f
    else -> 1f
}

private fun formatPlaybackSpeed(speed: Float): String = when (speed) {
    1.5f -> "1.5x"
    2f -> "2x"
    else -> "1x"
}

@Composable
private fun GroupActionBar(
    isMember: Boolean,
    membershipKnown: Boolean,
    joinByRequest: Boolean,
    joinRequestPending: Boolean,
    joining: Boolean,
    onJoin: () -> Unit,
    modifier: Modifier = Modifier,
    forComments: Boolean = false,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            when {
                joinRequestPending -> Button(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.chat_group_request_sent))
                }
                !membershipKnown || joining -> FilledTonalButton(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    DelayedLoadingIndicator(modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (joining) {
                            stringResource(R.string.chat_group_joining)
                        } else {
                            stringResource(R.string.chat_group_loading)
                        },
                    )
                }
                !isMember -> Button(
                    onClick = onJoin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_person_add),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            joinByRequest -> stringResource(R.string.chat_group_request_join)
                            forComments -> stringResource(R.string.chat_group_join_to_comment)
                            else -> stringResource(R.string.chat_group_join)
                        },
                    )
                }
                else -> FilledTonalButton(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_lock),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.chat_group_read_only))
                }
            }
        }
    }
}

@Composable
private fun ChannelActionBar(
    isMember: Boolean,
    membershipKnown: Boolean,
    joinByRequest: Boolean,
    joinRequestPending: Boolean,
    isMuted: Boolean,
    joining: Boolean,
    onJoin: () -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            when {
                joinRequestPending -> Button(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.chat_channel_request_sent))
                }
                !membershipKnown || joining -> FilledTonalButton(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    DelayedLoadingIndicator(modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (joining) {
                            stringResource(R.string.chat_channel_joining)
                        } else {
                            stringResource(R.string.chat_channel_loading)
                        },
                    )
                }
                !isMember -> Button(
                    onClick = onJoin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_person_add),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (joinByRequest) {
                            stringResource(R.string.chat_channel_request_join)
                        } else {
                            stringResource(R.string.chat_channel_join)
                        },
                    )
                }
                else -> FilledTonalButton(
                    onClick = onToggleMute,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Icon(
                        painter = painterResource(
                            if (isMuted) R.drawable.ic_volume_up else R.drawable.ic_volume_off,
                        ),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isMuted) {
                            stringResource(R.string.chat_channel_unmute)
                        } else {
                            stringResource(R.string.chat_channel_mute)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun BlockedChatBar(
    onUnblock: () -> Unit,
    onDeleteChat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(
                onClick = onUnblock,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_lock),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.chat_blocked_bar_unblock))
            }
            OutlinedButton(
                onClick = onDeleteChat,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.error,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.chat_blocked_bar_delete),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageComposer(
    modifier: Modifier = Modifier,
    service: TdlibService,
    draft: String,
    editingMessage: ChatMessage? = null,
    replyTarget: ReplyTarget?,
    replyTextScale: Float = 1f,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onSchedule: () -> Unit,
    onEditSave: (String) -> Unit = {},
    onCancelEdit: () -> Unit = {},
    onAttachFile: () -> Unit,
    onAttachGallery: () -> Unit,
    onOpenCamera: () -> Unit,
    onShareContact: () -> Unit,
    onCreatePoll: () -> Unit,
    onShareLocation: () -> Unit,
    sendSpoiler: Boolean,
    sendViewOnce: Boolean,
    canSendViewOnce: Boolean,
    onToggleSpoiler: () -> Unit,
    onToggleViewOnce: () -> Unit,
    isRecording: Boolean,
    isVideoNoteRecording: Boolean,
    recordingDurationSeconds: Int,
    onStartRecording: () -> Unit,
    onStartVideoNoteRecording: () -> Unit,
    onCancelRecording: () -> Unit,
    onSendRecording: () -> Unit,
    onSendSticker: (StickerPickerItem) -> Unit,
    onSendAnimation: (SavedAnimationItem) -> Unit,
    onCancelReply: () -> Unit,
) {
    var attachMenuExpanded by remember { mutableStateOf(false) }
    var pickerVisible by remember { mutableStateOf(false) }
    var fieldValue by remember { mutableStateOf(TextFieldValue(draft)) }
    val textToolbar = remember { ComposerTextToolbar() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    LaunchedEffect(fieldValue.selection) {
        if (fieldValue.selection.collapsed) {
            textToolbar.hide()
        }
    }
    LaunchedEffect(draft) {
        if (fieldValue.text != draft) {
            fieldValue = TextFieldValue(draft, selection = TextRange(draft.length))
        }
    }
    fun insertEmoji(emoji: String) {
        val text = fieldValue.text
        val selection = fieldValue.selection
        val start = selection.min.coerceIn(0, text.length)
        val end = selection.max.coerceIn(start, text.length)
        val newText = text.substring(0, start) + emoji + text.substring(end)
        val cursor = start + emoji.length
        fieldValue = TextFieldValue(newText, selection = TextRange(cursor))
        onDraftChange(newText)
    }
    fun togglePicker() {
        if (pickerVisible) {
            pickerVisible = false
        } else {
            pickerVisible = true
            keyboardController?.hide()
            focusManager.clearFocus()
        }
    }
    BackHandler(enabled = pickerVisible) {
        pickerVisible = false
    }
    fun applyMarkup(marker: String) {
        val text = fieldValue.text
        val selection = fieldValue.selection
        val start = selection.min.coerceIn(0, text.length)
        val end = selection.max.coerceIn(start, text.length)
        val newText = buildString {
            append(text, 0, start)
            append(marker)
            append(text, start, end)
            append(marker)
            append(text, end, text.length)
        }
        val newSelection = if (start == end) {
            TextRange(start + marker.length)
        } else {
            TextRange(start + marker.length, end + marker.length)
        }
        fieldValue = TextFieldValue(newText, selection = newSelection)
        onDraftChange(newText)
    }
    fun applyQuoteMarkup() {
        val text = fieldValue.text
        if (text.isBlank()) {
            return
        }
        val selection = fieldValue.selection
        val start = selection.min.coerceIn(0, text.length)
        val end = selection.max.coerceIn(start, text.length)
        val lineStart = if (start == 0) {
            0
        } else {
            text.lastIndexOf('\n', start - 1) + 1
        }
        val lineEnd = text.indexOf('\n', end).let { if (it < 0) text.length else it }
        val block = text.substring(lineStart, lineEnd)
        val quoted = block.split('\n').joinToString("\n") { line ->
            if (line.trimStart().startsWith(">")) line else "> $line"
        }
        val newText = text.substring(0, lineStart) + quoted + text.substring(lineEnd)
        fieldValue = TextFieldValue(newText, selection = TextRange(newText.length))
        onDraftChange(newText)
    }
    var lastReplyTarget by remember { mutableStateOf(replyTarget) }
    LaunchedEffect(replyTarget) {
        if (replyTarget != null) {
            lastReplyTarget = replyTarget
        }
    }
    val visibleReply = replyTarget ?: lastReplyTarget
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (editingMessage != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 10.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit),
                            contentDescription = null,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(20.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(
                                    if (editingMessage.media != null) {
                                        R.string.chat_editing_caption
                                    } else {
                                        R.string.chat_editing_message
                                    },
                                ),
                                style = MaterialTheme.typography.labelMedium
                                    .withFontScale(replyTextScale),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = editingMessage.media?.captionText
                                    ?: editingMessage.text,
                                style = MaterialTheme.typography.bodyMedium
                                    .withFontScale(replyTextScale),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = onCancelEdit) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = stringResource(R.string.action_cancel),
                            )
                        }
                    }
                }
            }
            AnimatedVisibility(
                visible = replyTarget != null,
                enter = expandVertically(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                ) + fadeIn(animationSpec = tween(durationMillis = 120)),
                exit = shrinkVertically(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                ) + fadeOut(animationSpec = tween(durationMillis = 120)),
            ) {
                if (visibleReply != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, top = 10.dp),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(
                                        R.string.chat_reply_to,
                                        visibleReply.senderName,
                                    ),
                                    style = MaterialTheme.typography.labelMedium
                                        .withFontScale(replyTextScale),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val previewQuote = visibleReply.quoteText
                                    ?.takeIf { it.isNotBlank() }
                                Text(
                                    text = previewQuote
                                        ?.let {
                                            formattedAnnotatedString(
                                                it,
                                                visibleReply.quoteEntities,
                                            )
                                        }
                                        ?: AnnotatedString(visibleReply.text),
                                    style = MaterialTheme.typography.bodyMedium
                                        .withFontScale(replyTextScale),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = onCancelReply) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_close),
                                    contentDescription = stringResource(R.string.cd_close),
                                )
                            }
                        }
                    }
                }
            }

            if (isRecording) {
                RecordingBar(
                    durationSeconds = recordingDurationSeconds,
                    isVideoNote = isVideoNoteRecording,
                    onCancel = onCancelRecording,
                    onSend = onSendRecording,
                )
            } else {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (editingMessage == null) {
                        FilledTonalIconButton(
                            onClick = { attachMenuExpanded = true },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_attach_file),
                                contentDescription = stringResource(R.string.chat_action_attach),
                            )
                        }
                        DropdownMenu(
                            expanded = attachMenuExpanded,
                            onDismissRequest = { attachMenuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.chat_attach_gallery)) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_image),
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    attachMenuExpanded = false
                                    onAttachGallery()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.chat_attach_camera)) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_photo_camera),
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    attachMenuExpanded = false
                                    onOpenCamera()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.chat_send_spoiler)) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_format_spoiler),
                                        contentDescription = null,
                                    )
                                },
                                trailingIcon = {
                                    if (sendSpoiler) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_check),
                                            contentDescription = null,
                                        )
                                    }
                                },
                                onClick = onToggleSpoiler,
                            )
                            if (canSendViewOnce) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.chat_send_view_once)) },
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_visibility),
                                            contentDescription = null,
                                        )
                                    },
                                    trailingIcon = {
                                        if (sendViewOnce) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_check),
                                                contentDescription = null,
                                            )
                                        }
                                    },
                                    onClick = onToggleViewOnce,
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.chat_attach_file)) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_insert_drive_file),
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    attachMenuExpanded = false
                                    onAttachFile()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.chat_attach_contact)) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_person),
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    attachMenuExpanded = false
                                    onShareContact()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.chat_attach_poll)) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_poll),
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    attachMenuExpanded = false
                                    onCreatePoll()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.chat_attach_location)) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_location_on),
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    attachMenuExpanded = false
                                    onShareLocation()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.chat_attach_voice)) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_mic),
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    attachMenuExpanded = false
                                    onStartRecording()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.chat_attach_video_note)) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_videocam),
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    attachMenuExpanded = false
                                    onStartVideoNoteRecording()
                                },
                            )
                        }
                        }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        CompositionLocalProvider(LocalTextToolbar provides textToolbar) {
                        TextField(
                            value = fieldValue,
                            onValueChange = { newValue ->
                                fieldValue = newValue
                                onDraftChange(newValue.text)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { focusState ->
                                    if (focusState.isFocused) {
                                        pickerVisible = false
                                    } else {
                                        textToolbar.hide()
                                    }
                                },
                            placeholder = {
                                Text(text = stringResource(R.string.chat_input_hint))
                            },
                            shape = MaterialTheme.shapes.extraLarge,
                            maxLines = 4,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor =
                                    MaterialTheme.colorScheme.surfaceContainerHighest,
                                unfocusedContainerColor =
                                    MaterialTheme.colorScheme.surfaceContainerHighest,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                disabledIndicatorColor = Color.Transparent,
                            ),
                            trailingIcon = {
                                Spacer(modifier = Modifier.size(44.dp))
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { onSend() }),
                        )
                        }
                        IconButton(
                            onClick = { togglePicker() },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 4.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_emoji_emotions),
                                contentDescription = stringResource(
                                    R.string.chat_picker_tab_emoji,
                                ),
                                tint = if (pickerVisible) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (editingMessage != null) {
                        ComposerPrimaryAction(
                            iconRes = R.drawable.ic_check,
                            contentDescription = stringResource(R.string.action_save),
                            onClick = { onEditSave(fieldValue.text) },
                        )
                    } else if (draft.isBlank()) {
                        ComposerPrimaryAction(
                            iconRes = R.drawable.ic_mic,
                            contentDescription = stringResource(R.string.chat_attach_voice),
                            onClick = onStartRecording,
                        )
                    } else {
                        ComposerPrimaryAction(
                            iconRes = R.drawable.ic_send,
                            contentDescription = stringResource(R.string.cd_send),
                            onClick = onSend,
                            onLongClick = onSchedule,
                        )
                    }
                    }
                    AnimatedVisibility(
                        visible = pickerVisible,
                        enter = expandVertically(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        ) + fadeIn(animationSpec = tween(durationMillis = 120)),
                        exit = shrinkVertically(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        ) + fadeOut(animationSpec = tween(durationMillis = 120)),
                    ) {
                        ChatPickerPanel(
                            service = service,
                            onEmoji = { emoji -> insertEmoji(emoji) },
                            onSendSticker = onSendSticker,
                            onSendAnimation = onSendAnimation,
                        )
                    }
                }
            }
            ComposerSelectionToolbar(
                toolbar = textToolbar,
                selection = fieldValue.selection,
                onFormat = { marker -> applyMarkup(marker) },
                onQuote = { applyQuoteMarkup() },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ComposerPrimaryAction(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier
            .size(48.dp)
            .expressivePressScale(interactionSource)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Composable
private fun RecordingBar(
    durationSeconds: Int,
    isVideoNote: Boolean,
    onCancel: () -> Unit,
    onSend: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onCancel) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = stringResource(R.string.action_cancel),
            )
        }
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.error),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = formatDuration(durationSeconds),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = stringResource(
                if (isVideoNote) R.string.chat_recording_video else R.string.chat_recording,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(8.dp))
        FilledIconButton(
            onClick = onSend,
            enabled = durationSeconds > 0,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_send),
                contentDescription = stringResource(R.string.cd_send),
            )
        }
    }
}

private fun ChatTextEntity.toTdApi(): TdApi.TextEntity? {
    val type = when (style) {
        ChatTextStyle.Bold -> TdApi.TextEntityTypeBold()
        ChatTextStyle.Italic -> TdApi.TextEntityTypeItalic()
        ChatTextStyle.Underline -> TdApi.TextEntityTypeUnderline()
        ChatTextStyle.Strikethrough -> TdApi.TextEntityTypeStrikethrough()
        ChatTextStyle.Spoiler -> TdApi.TextEntityTypeSpoiler()
        else -> return null
    }
    return TdApi.TextEntity(offset, length, type)
}

private const val MAX_VIDEO_NOTE_SECONDS = 60

private const val LINK_COLOR = 0xFF4C9AFF
private const val CODE_BACKGROUND = 0x22888888
private const val QUOTE_BACKGROUND = 0x14888888
private const val HIDDEN_SPOILER = 0xFF1B1B1B

private fun formattedAnnotatedString(
    text: String,
    entities: List<ChatTextEntity>,
    revealSpoilers: Boolean = true,
    spoilerColor: Color = Color(HIDDEN_SPOILER),
    linkColor: Color = Color(LINK_COLOR),
): AnnotatedString {
    if (entities.isEmpty()) {
        return AnnotatedString(text)
    }
    return buildAnnotatedString {
        append(text)
        entities.forEach { entity ->
            val start = entity.offset.coerceIn(0, text.length)
            val end = (entity.offset + entity.length).coerceIn(start, text.length)
            if (end <= start) {
                return@forEach
            }
            when (entity.style) {
                ChatTextStyle.Bold -> addStyle(
                    SpanStyle(fontWeight = FontWeight.Bold),
                    start,
                    end,
                )
                ChatTextStyle.Italic -> addStyle(
                    SpanStyle(fontStyle = FontStyle.Italic),
                    start,
                    end,
                )
                ChatTextStyle.Underline -> addStyle(
                    SpanStyle(textDecoration = TextDecoration.Underline),
                    start,
                    end,
                )
                ChatTextStyle.Strikethrough -> addStyle(
                    SpanStyle(textDecoration = TextDecoration.LineThrough),
                    start,
                    end,
                )
                ChatTextStyle.Spoiler -> if (!revealSpoilers) {
                    addStyle(
                        SpanStyle(background = spoilerColor, color = Color.Transparent),
                        start,
                        end,
                    )
                }
                ChatTextStyle.Code,
                ChatTextStyle.Pre,
                ChatTextStyle.PreCode,
                -> addStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = Color(CODE_BACKGROUND),
                    ),
                    start,
                    end,
                )
                ChatTextStyle.BlockQuote,
                ChatTextStyle.ExpandableBlockQuote,
                -> addStyle(
                    SpanStyle(
                        fontStyle = FontStyle.Italic,
                        background = Color(QUOTE_BACKGROUND),
                    ),
                    start,
                    end,
                )
                ChatTextStyle.Url -> {
                    addLink(LinkAnnotation.Url(text.substring(start, end)), start, end)
                    addStyle(
                        SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline),
                        start,
                        end,
                    )
                }
                ChatTextStyle.TextUrl -> {
                    val url = entity.url
                    if (!url.isNullOrBlank()) {
                        addLink(LinkAnnotation.Url(url), start, end)
                        addStyle(
                            SpanStyle(
                                color = linkColor,
                                textDecoration = TextDecoration.Underline,
                            ),
                            start,
                            end,
                        )
                    }
                }
                ChatTextStyle.Mention -> {
                    val username = text.substring(start, end).removePrefix("@")
                    if (username.isNotBlank()) {
                        addLink(LinkAnnotation.Url("https://t.me/$username"), start, end)
                        addStyle(SpanStyle(color = linkColor), start, end)
                    }
                }
                ChatTextStyle.MentionName -> addStyle(
                    SpanStyle(color = linkColor, fontWeight = FontWeight.Medium),
                    start,
                    end,
                )
                ChatTextStyle.Hashtag,
                ChatTextStyle.Cashtag,
                ChatTextStyle.BotCommand,
                -> addStyle(
                    SpanStyle(color = linkColor, fontWeight = FontWeight.Medium),
                    start,
                    end,
                )
                ChatTextStyle.Email -> {
                    addLink(
                        LinkAnnotation.Url("mailto:${text.substring(start, end)}"),
                        start,
                        end,
                    )
                    addStyle(
                        SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline),
                        start,
                        end,
                    )
                }
                ChatTextStyle.Phone -> {
                    addLink(
                        LinkAnnotation.Url("tel:${text.substring(start, end)}"),
                        start,
                        end,
                    )
                    addStyle(
                        SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline),
                        start,
                        end,
                    )
                }
                ChatTextStyle.BankCard,
                ChatTextStyle.TonAddress,
                -> addStyle(
                    SpanStyle(fontFamily = FontFamily.Monospace, color = linkColor),
                    start,
                    end,
                )
                ChatTextStyle.MediaTimestamp -> addStyle(
                    SpanStyle(color = linkColor, fontWeight = FontWeight.Medium),
                    start,
                    end,
                )
                ChatTextStyle.DateTime,
                ChatTextStyle.CustomEmoji,
                -> Unit
            }
        }
    }
}

private fun wordRangeAt(text: String, offset: Int): TextRange? {
    if (text.isBlank()) {
        return null
    }
    var position = offset.coerceIn(0, text.length - 1)
    if (text[position].isWhitespace()) {
        val backward = (position downTo 0).firstOrNull { !text[it].isWhitespace() }
        val forward = (position until text.length).firstOrNull { !text[it].isWhitespace() }
        position = when {
            backward == null && forward == null -> return null
            backward == null -> forward!!
            forward == null -> backward!!
            position - backward <= forward - position -> backward
            else -> forward
        }
    }
    var start = position
    while (start > 0 && !text[start - 1].isWhitespace()) {
        start--
    }
    var end = position + 1
    while (end < text.length && !text[end].isWhitespace()) {
        end++
    }
    return TextRange(start, end)
}

@Composable
private fun QuoteSelectionDialog(
    message: ChatMessage,
    onDismiss: () -> Unit,
    onQuote: (String, Int, List<ChatTextEntity>) -> Unit,
) {
    var value by remember(message.id) {
        mutableStateOf(
            TextFieldValue(
                text = message.text,
                selection = TextRange(0, message.text.length),
            ),
        )
    }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
    val entityTransformation = remember(message.text, message.textEntities) {
        VisualTransformation { text ->
            TransformedText(
                formattedAnnotatedString(text.text, message.textEntities),
                OffsetMapping.Identity,
            )
        }
    }
    val selection = value.selection
    AppSheet(onDismissRequest = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.chat_quote_title),
            iconRes = R.drawable.ic_format_quote,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            Text(
                text = stringResource(R.string.chat_quote_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            ExpressiveTextField(
                value = value,
                onValueChange = { newValue ->
                    value = if (newValue.selection.collapsed) {
                        val range = wordRangeAt(newValue.text, newValue.selection.start)
                        if (range != null) {
                            newValue.copy(selection = range)
                        } else {
                            newValue
                        }
                    } else {
                        newValue
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .focusRequester(focusRequester),
                readOnly = true,
                textStyle = MaterialTheme.typography.bodyLarge,
                visualTransformation = entityTransformation,
            )
        }
        SheetActions(
            confirmLabelRes = R.string.chat_quote_action,
            confirmEnabled = !selection.collapsed,
            onConfirm = {
                val start = selection.min.coerceIn(0, message.text.length)
                val end = selection.max.coerceIn(start, message.text.length)
                val raw = message.text.substring(start, end)
                val leading = raw.indexOfFirst { !it.isWhitespace() }
                if (leading >= 0) {
                    val trailing = raw.indexOfLast { !it.isWhitespace() } + 1
                    val quoteStart = start + leading
                    val quoteEnd = start + trailing
                    val text = message.text.substring(quoteStart, quoteEnd)
                    if (text.isNotEmpty()) {
                        val entities = message.textEntities
                            .filter { it.style.isQuotable }
                            .mapNotNull { entity ->
                            val from = maxOf(entity.offset, quoteStart)
                            val to = minOf(entity.offset + entity.length, quoteEnd)
                            if (to > from) {
                                entity.copy(
                                    offset = from - quoteStart,
                                    length = to - from,
                                )
                            } else {
                                null
                            }
                        }
                        onQuote(text, quoteStart, entities)
                    }
                }
            },
            cancelLabelRes = R.string.action_cancel,
            onCancel = onDismiss,
        )
    }
}

@Composable
private fun ForumTopicBar(
    topics: List<ForumTopicSummary>,
    selectedTopicId: Int?,
    canManage: Boolean,
    onSelect: (Int?) -> Unit,
    onCreate: () -> Unit,
    onManage: () -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "all_topics") {
            FilterChip(
                selected = selectedTopicId == null,
                onClick = { onSelect(null) },
                label = { Text(text = stringResource(R.string.forum_topics_all)) },
            )
        }
        items(topics, key = { it.id }) { topic ->
            FilterChip(
                selected = selectedTopicId == topic.id,
                onClick = { onSelect(topic.id) },
                label = {
                    Text(
                        text = topic.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                trailingIcon = if (topic.unreadCount > 0) {
                    {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Text(
                                text = topic.unreadCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                } else {
                    null
                },
            )
        }
        item(key = "create_topic") {
            FilledTonalIconButton(onClick = onCreate) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = stringResource(R.string.forum_topic_create),
                )
            }
        }
        if (canManage && topics.isNotEmpty()) {
            item(key = "manage_topics") {
                IconButton(onClick = onManage) {
                    Icon(
                        painter = painterResource(R.drawable.ic_edit),
                        contentDescription = stringResource(R.string.forum_topic_manage),
                    )
                }
            }
        }
    }
}

@Composable
private fun ManageForumTopicsDialog(
    topics: List<ForumTopicSummary>,
    onDismiss: () -> Unit,
    onRename: (ForumTopicSummary, String) -> Unit,
    onDelete: (ForumTopicSummary) -> Unit,
) {
    var renameTarget by remember { mutableStateOf<ForumTopicSummary?>(null) }
    var deleteTarget by remember { mutableStateOf<ForumTopicSummary?>(null) }
    val target = renameTarget
    if (target != null) {
        var name by remember(target.id) { mutableStateOf(target.name) }
        AppSheet(onDismissRequest = { renameTarget = null }) {
            SheetHeader(
                title = stringResource(R.string.forum_topic_rename),
                subtitle = target.name,
                iconRes = R.drawable.ic_edit,
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
            Box(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            ) {
                ExpressiveTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(text = stringResource(R.string.forum_topic_name)) },
                    singleLine = true,
                )
            }
            SheetActions(
                confirmLabelRes = R.string.action_save,
                confirmEnabled = name.isNotBlank() && name.trim() != target.name,
                onConfirm = {
                    onRename(target, name.trim())
                    renameTarget = null
                },
                cancelLabelRes = R.string.action_cancel,
                onCancel = { renameTarget = null },
            )
        }
    }
    val toDelete = deleteTarget
    if (toDelete != null) {
        AppSheet(onDismissRequest = { deleteTarget = null }) {
            SheetHeader(
                title = stringResource(R.string.forum_topic_delete),
                subtitle = toDelete.name,
                iconRes = R.drawable.ic_delete,
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
            Text(
                text = stringResource(
                    R.string.forum_topic_delete_confirm,
                    toDelete.name,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )
            SheetActionItem(
                label = stringResource(R.string.action_delete),
                iconRes = R.drawable.ic_delete,
                destructive = true,
                onClick = {
                    onDelete(toDelete)
                    deleteTarget = null
                },
            )
            SheetActionItem(
                label = stringResource(R.string.action_cancel),
                iconRes = R.drawable.ic_close,
                onClick = { deleteTarget = null },
            )
        }
    }
    if (renameTarget == null && deleteTarget == null) {
        AppSheet(onDismissRequest = onDismiss) {
            SheetHeader(
                title = stringResource(R.string.forum_topic_manage),
                iconRes = R.drawable.ic_group,
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
            if (topics.isEmpty()) {
                Text(
                    text = stringResource(R.string.forum_topic_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    items(topics, key = { it.id }) { topic ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = topic.name,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { renameTarget = topic }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_edit),
                                    contentDescription = stringResource(
                                        R.string.forum_topic_rename,
                                    ),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { deleteTarget = topic }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_delete),
                                    contentDescription = stringResource(
                                        R.string.forum_topic_delete,
                                    ),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
            SheetActions(
                confirmLabelRes = R.string.action_done,
                onConfirm = onDismiss,
            )
        }
    }
}

@Composable
private fun CreateForumTopicDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    AppSheet(onDismissRequest = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.forum_topic_create),
            iconRes = R.drawable.ic_group,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        Box(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            ExpressiveTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(R.string.forum_topic_name)) },
                singleLine = true,
            )
        }
        SheetActions(
            confirmLabelRes = R.string.action_create,
            confirmEnabled = name.isNotBlank(),
            onConfirm = { onCreate(name.trim()) },
            cancelLabelRes = R.string.action_cancel,
            onCancel = onDismiss,
        )
    }
}

@Composable
private fun ChatWallpaperDialog(
    selected: ChatWallpaper,
    onDismiss: () -> Unit,
    onSelect: (ChatWallpaper) -> Unit,
) {
    AppSheet(onDismissRequest = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.chat_wallpaper_title),
            iconRes = R.drawable.ic_palette,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ChatWallpaper.entries.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { wallpaper ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onSelect(wallpaper) },
                            shape = MaterialTheme.shapes.medium,
                            color = chatWallpaperColor(wallpaper),
                            border = if (wallpaper == selected) {
                                BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                )
                            },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(wallpaperLabelRes(wallpaper)),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                    repeat(3 - row.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private fun wallpaperLabelRes(wallpaper: ChatWallpaper): Int = when (wallpaper) {
    ChatWallpaper.Default -> R.string.chat_wallpaper_default
    ChatWallpaper.Meadow -> R.string.chat_wallpaper_meadow
    ChatWallpaper.Sunset -> R.string.chat_wallpaper_sunset
    ChatWallpaper.Lavender -> R.string.chat_wallpaper_lavender
    ChatWallpaper.Graphite -> R.string.chat_wallpaper_graphite
    ChatWallpaper.Ocean -> R.string.chat_wallpaper_ocean
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StickerPackDialog(
    setId: Long,
    service: TdlibService,
    onDismiss: () -> Unit,
    onSendSticker: (StickerPickerItem) -> Unit,
) {
    var details by remember(setId) { mutableStateOf<StickerPackDetails?>(null) }
    var loading by remember(setId) { mutableStateOf(true) }
    var changing by remember(setId) { mutableStateOf(false) }
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val current = details
    val cover = current?.stickers?.firstOrNull()

    LaunchedEffect(setId) {
        service.loadStickerPackDetails(setId) { result ->
            details = result
            loading = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(bottom = 12.dp)) {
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
                        .clip(MaterialShapes.Cookie4Sided.toShape())
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    val coverEmoji = cover?.emoji
                    val coverPath = cover?.thumbnailPath
                    if (coverPath != null) {
                        AsyncImage(
                            model = File(coverPath),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } else if (!coverEmoji.isNullOrBlank()) {
                        Text(
                            text = coverEmoji,
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_sticker),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = current?.title ?: stringResource(R.string.chat_sticker_pack),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (current != null && current.stickers.isNotEmpty()) {
                        Text(
                            text = pluralStringResource(
                                R.plurals.chat_sticker_pack_count,
                                current.stickers.size,
                                current.stickers.size,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
            when {
                loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        DelayedLoadingIndicator()
                    }
                }

                current == null -> {
                    Text(
                        text = stringResource(R.string.chat_sticker_pack_load_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp),
                    )
                }

                current.stickers.isEmpty() -> {
                    Text(
                        text = stringResource(R.string.chat_picker_empty_pack_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp),
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(current.stickers.chunked(4)) { rowStickers ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                rowStickers.forEach { sticker ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(MaterialTheme.shapes.medium)
                                            .clickable {
                                                onSendSticker(sticker)
                                                onDismiss()
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        PickerThumbnail(
                                            service = service,
                                            fileId = sticker.thumbnailFileId,
                                            initialPath = sticker.thumbnailPath,
                                            contentDescription = sticker.emoji.ifBlank {
                                                stringResource(R.string.preview_sticker)
                                            },
                                            placeholderIconRes = R.drawable.ic_sticker,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(6.dp),
                                        )
                                    }
                                }
                                repeat(4 - rowStickers.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
                    val interactionSource = remember { MutableInteractionSource() }
                    ListItem(
                        headlineContent = {
                            Text(
                                text = stringResource(
                                    if (current.isInstalled) {
                                        R.string.chat_sticker_pack_remove
                                    } else {
                                        R.string.chat_sticker_pack_add
                                    },
                                ),
                                style = MaterialTheme.typography.bodyLargeEmphasized,
                                color = if (current.isInstalled) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        },
                        leadingContent = {
                            Icon(
                                painter = painterResource(
                                    if (current.isInstalled) {
                                        R.drawable.ic_delete
                                    } else {
                                        R.drawable.ic_add
                                    },
                                ),
                                contentDescription = null,
                                tint = if (current.isInstalled) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        },
                        colors = ListItemDefaults.colors(
                            containerColor = Color.Transparent,
                        ),
                        modifier = Modifier
                            .expressivePressScale(interactionSource)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = LocalIndication.current,
                                enabled = !changing,
                                onClick = {
                                    changing = true
                                    val installing = !current.isInstalled
                                    service.setStickerPackInstalled(setId, installing) { success ->
                                        changing = false
                                        if (success) {
                                            details = current.copy(isInstalled = installing)
                                            Toast.makeText(
                                                context,
                                                if (installing) {
                                                    R.string.chat_sticker_pack_added
                                                } else {
                                                    R.string.chat_sticker_pack_removed
                                                },
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        } else {
                                            Toast.makeText(
                                                context,
                                                R.string.chat_sticker_pack_update_failed,
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    }
                                },
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduledMessagesDialog(
    messages: List<ChatMessage>,
    loading: Boolean,
    onDismiss: () -> Unit,
    onSendNow: (ChatMessage) -> Unit = {},
    onDelete: (ChatMessage) -> Unit = {},
    onReschedule: (ChatMessage) -> Unit = {},
) {
    AppSheet(onDismissRequest = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.chat_scheduled_title),
            iconRes = R.drawable.ic_schedule,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        when {
            loading -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentAlignment = Alignment.Center,
            ) {
                DelayedLoadingIndicator()
            }
            messages.isEmpty() -> Text(
                text = stringResource(R.string.chat_scheduled_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(24.dp),
            )
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(messages, key = { it.id }) { message ->
                    val scheduledTime = remember(message.dateSeconds) {
                        java.text.DateFormat.getDateTimeInstance(
                            java.text.DateFormat.MEDIUM,
                            java.text.DateFormat.SHORT,
                        ).format(java.util.Date(message.dateSeconds * 1000L))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = scheduledTime,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = formattedAnnotatedString(
                                    message.text,
                                    message.textEntities,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { onSendNow(message) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_send),
                                contentDescription = stringResource(
                                    R.string.chat_schedule_send_now,
                                ),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(onClick = { onReschedule(message) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_schedule),
                                contentDescription = stringResource(
                                    R.string.chat_schedule_reschedule,
                                ),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(onClick = { onDelete(message) }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_delete),
                                contentDescription = stringResource(
                                    R.string.chat_action_delete,
                                ),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeleteMessagesDialog(
    count: Int,
    canDeleteForEveryone: Boolean,
    onDismiss: () -> Unit,
    onDeleteForMe: () -> Unit,
    onDeleteForEveryone: () -> Unit,
) {
    AppSheet(onDismissRequest = onDismiss) {
        SheetHeader(
            title = pluralStringResource(R.plurals.chat_delete_title_plural, count, count),
            iconRes = R.drawable.ic_delete,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        SheetActionItem(
            label = stringResource(R.string.chat_delete_for_me),
            iconRes = R.drawable.ic_person,
            onClick = onDeleteForMe,
        )
        if (canDeleteForEveryone) {
            SheetActionItem(
                label = stringResource(R.string.chat_delete_for_everyone),
                iconRes = R.drawable.ic_delete,
                destructive = true,
                onClick = onDeleteForEveryone,
            )
        }
        SheetActionItem(
            label = stringResource(R.string.action_cancel),
            iconRes = R.drawable.ic_close,
            onClick = onDismiss,
        )
    }
}

@Composable
private fun ScheduleMessageDialog(
    onDismiss: () -> Unit,
    onSchedule: (Int) -> Unit,
) {
    val context = LocalContext.current
    val choices = remember {
        fun inHours(hours: Int): Int {
            val calendar = java.util.Calendar.getInstance()
            calendar.add(java.util.Calendar.HOUR_OF_DAY, hours)
            return (calendar.timeInMillis / 1000L).toInt()
        }
        fun atDay(days: Int, hour: Int): Int {
            val calendar = java.util.Calendar.getInstance()
            calendar.add(java.util.Calendar.DAY_OF_YEAR, days)
            calendar.set(java.util.Calendar.HOUR_OF_DAY, hour)
            calendar.set(java.util.Calendar.MINUTE, 0)
            calendar.set(java.util.Calendar.SECOND, 0)
            calendar.set(java.util.Calendar.MILLISECOND, 0)
            return (calendar.timeInMillis / 1000L).toInt()
        }
        listOf(
            R.string.chat_schedule_in_hour to inHours(1),
            R.string.chat_schedule_in_three_hours to inHours(3),
            R.string.chat_schedule_tomorrow to atDay(1, 9),
            R.string.chat_schedule_next_week to atDay(7, 9),
        )
    }
    fun pickCustomDateTime() {
        val now = java.util.Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, year, month, day ->
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        val chosen = java.util.Calendar.getInstance().apply {
                            set(java.util.Calendar.YEAR, year)
                            set(java.util.Calendar.MONTH, month)
                            set(java.util.Calendar.DAY_OF_MONTH, day)
                            set(java.util.Calendar.HOUR_OF_DAY, hour)
                            set(java.util.Calendar.MINUTE, minute)
                            set(java.util.Calendar.SECOND, 0)
                            set(java.util.Calendar.MILLISECOND, 0)
                        }
                        val sendAt = (chosen.timeInMillis / 1000L).toInt()
                        if (sendAt > System.currentTimeMillis() / 1000L) {
                            onSchedule(sendAt)
                        }
                    },
                    now.get(java.util.Calendar.HOUR_OF_DAY),
                    now.get(java.util.Calendar.MINUTE),
                    true,
                ).show()
            },
            now.get(java.util.Calendar.YEAR),
            now.get(java.util.Calendar.MONTH),
            now.get(java.util.Calendar.DAY_OF_MONTH),
        ).apply {
            datePicker.minDate = System.currentTimeMillis()
        }.show()
    }
    AppSheet(onDismissRequest = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.chat_schedule_title),
            iconRes = R.drawable.ic_schedule,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            choices.forEach { (labelRes, timestamp) ->
                SheetActionItem(
                    label = stringResource(labelRes),
                    iconRes = R.drawable.ic_schedule,
                    onClick = { onSchedule(timestamp) },
                )
            }
            SheetActionItem(
                label = stringResource(R.string.chat_schedule_custom),
                iconRes = R.drawable.ic_schedule,
                onClick = { pickCustomDateTime() },
            )
            Text(
                text = stringResource(R.string.chat_schedule_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReactionPickerDialog(
    emojis: List<String>,
    loading: Boolean,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    AppSheet(onDismissRequest = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.chat_reaction_title),
            iconRes = R.drawable.ic_emoji_emotions,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        Box(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
            when {
                loading && emojis.isEmpty() -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    DelayedLoadingIndicator()
                }
                emojis.isEmpty() -> Text(
                    text = stringResource(R.string.chat_reaction_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    emojis.forEach { emoji ->
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { onPick(emoji) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = emoji,
                                style = MaterialTheme.typography.headlineSmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageInfoDialog(
    message: ChatMessage,
    onDismiss: () -> Unit,
) {
    val dateText = remember(message.dateSeconds) {
        if (message.dateSeconds > 0) {
            java.text.DateFormat.getDateTimeInstance(
                java.text.DateFormat.MEDIUM,
                java.text.DateFormat.SHORT,
            ).format(java.util.Date(message.dateSeconds * 1000L))
        } else {
            message.time
        }
    }
    AppSheet(onDismissRequest = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.chat_info_title),
            iconRes = R.drawable.ic_info,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            InfoRow(
                labelRes = R.string.chat_info_sender,
                value = message.senderName ?: stringResource(R.string.chats_you),
            )
            InfoRow(labelRes = R.string.chat_info_date, value = dateText)
            InfoRow(labelRes = R.string.chat_info_id, value = message.id.toString())
            InfoRow(
                labelRes = R.string.chat_info_status,
                value = message.sendState.name,
            )
            InfoRow(
                labelRes = R.string.chat_info_read,
                value = stringResource(
                    if (message.read) R.string.chat_info_yes else R.string.chat_info_no,
                ),
            )
            if (message.isPinned) {
                InfoRow(
                    labelRes = R.string.chat_info_pinned,
                    value = stringResource(R.string.chat_info_yes),
                )
            }
            if (message.reactions.isNotEmpty()) {
                InfoRow(
                    labelRes = R.string.chat_info_reactions,
                    value = message.reactions.joinToString(" ") { it.emoji },
                )
            }
            message.replyToMessageId?.let { replyId ->
                InfoRow(
                    labelRes = R.string.chat_info_reply,
                    value = replyId.toString(),
                )
            }
        }
    }
}

@Composable
private fun InfoRow(labelRes: Int, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun ShareContactDialog(
    contacts: List<GlobalContactResult>,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSelect: (GlobalContactResult) -> Unit,
) {
    val shareableContacts = remember(contacts) {
        contacts
            .filter { !it.phoneNumber.isNullOrBlank() }
            .sortedBy { it.displayName.lowercase() }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.chat_contact_title)) },
        text = {
            when {
                shareableContacts.isEmpty() && isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        DelayedLoadingIndicator()
                    }
                }
                shareableContacts.isEmpty() -> {
                    Text(text = stringResource(R.string.chat_contact_empty))
                }
                else -> {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(shareableContacts, key = { it.userId }) { contact ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable { onSelect(contact) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    modifier = Modifier.size(40.dp),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = contact.initial,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = contact.displayName,
                                        style = MaterialTheme.typography.titleSmallEmphasized,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = contact.phoneNumber.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun CreatePollDialog(
    onDismiss: () -> Unit,
    onCreate: (String, List<String>, Boolean) -> Unit,
) {
    var question by remember { mutableStateOf("") }
    var options by remember { mutableStateOf(listOf("", "")) }
    var allowMultiple by remember { mutableStateOf(false) }
    val canCreate = question.trim().isNotEmpty() &&
        options.count { it.trim().isNotEmpty() } >= 2
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.chat_poll_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExpressiveTextField(
                    value = question,
                    onValueChange = { question = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(text = stringResource(R.string.chat_poll_question_hint)) },
                    singleLine = true,
                )
                options.forEachIndexed { index, option ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ExpressiveTextField(
                            value = option,
                            onValueChange = { newValue ->
                                options = options.toMutableList().also { it[index] = newValue }
                            },
                            modifier = Modifier.weight(1f),
                            label = {
                                Text(
                                    text = stringResource(
                                        R.string.chat_poll_option_hint,
                                        index + 1,
                                    ),
                                )
                            },
                            singleLine = true,
                        )
                        if (options.size > 2) {
                            IconButton(
                                onClick = {
                                    options = options.filterIndexed { optionIndex, _ ->
                                        optionIndex != index
                                    }
                                },
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_close),
                                    contentDescription = stringResource(R.string.cd_close),
                                )
                            }
                        }
                    }
                }
                if (options.size < 10) {
                    TextButton(onClick = { options = options + "" }) {
                        Text(text = stringResource(R.string.chat_poll_add_option))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.chat_poll_multiple),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(
                        checked = allowMultiple,
                        onCheckedChange = { allowMultiple = it },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onCreate(
                        question.trim(),
                        options.map { it.trim() }.filter { it.isNotEmpty() },
                        allowMultiple,
                    )
                },
                enabled = canCreate,
            ) {
                Text(text = stringResource(R.string.chat_poll_create))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    )
}
