package com.kultri.bucetagram.data

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.kultri.bucetagram.BuildConfig
import com.kultri.bucetagram.Constants
import com.kultri.bucetagram.R
import com.kultri.bucetagram.model.ActiveSession
import com.kultri.bucetagram.model.AuthState
import com.kultri.bucetagram.model.ChatMedia
import com.kultri.bucetagram.model.ChatMessage
import com.kultri.bucetagram.model.ChatSummary
import com.kultri.bucetagram.model.ConnectionStatus
import com.kultri.bucetagram.model.GlobalMessageResult
import com.kultri.bucetagram.model.GlobalSearchState
import com.kultri.bucetagram.model.MessageHistoryState
import com.kultri.bucetagram.model.StorageInfo
import com.kultri.bucetagram.model.UserProfile
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.drinkless.tdlib.Client
import org.drinkless.tdlib.TdApi

private const val MESSAGE_PAGE_SIZE = 50

private data class PreparedMedia(
    val file: File,
    val mimeType: String,
    val width: Int,
    val height: Int,
    val duration: Int,
)

private data class MediaMetadata(
    val width: Int = 0,
    val height: Int = 0,
    val duration: Int = 0,
)

private val photoMimeTypes = setOf(
    "image/jpeg",
    "image/jpg",
    "image/png",
    "image/webp",
    "image/heic",
    "image/heif",
)

private val audioMimeTypes = setOf(
    "audio/aac",
    "audio/flac",
    "audio/m4a",
    "audio/mp4",
    "audio/mpeg",
    "audio/ogg",
    "audio/opus",
    "audio/wav",
    "audio/x-m4a",
    "audio/x-wav",
)

class TdlibService private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val dispatcher = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "tdlib-service")
    }.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val updateChannel = Channel<TdApi.Object>(Channel.UNLIMITED)

    @Volatile
    private var client: Client? = null
    private var currentUserId = 0L
    private var loggingOut = false

    private val chatCache = mutableMapOf<Long, TdApi.Chat>()
    private val chatTitles = mutableMapOf<Long, String>()
    private val userNames = mutableMapOf<Long, String>()
    private val loadedMessageChats = mutableSetOf<Long>()
    private val filePaths = mutableMapOf<Int, String>()
    private val downloadingFiles = mutableSetOf<Int>()
    private val userPhotoIds = mutableMapOf<Long, Int>()
    private val userPhotoPaths = mutableMapOf<Long, String>()
    private val groupMemberCounts = mutableMapOf<Long, Int>()
    private val loadedChatDetails = mutableSetOf<Long>()
    private var searchJob: Job? = null

    private val _authState = MutableStateFlow<AuthState>(AuthState.Starting)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _profile = MutableStateFlow<UserProfile?>(null)
    val profile: StateFlow<UserProfile?> = _profile.asStateFlow()

    private val _chats = MutableStateFlow<List<ChatSummary>>(emptyList())
    val chats: StateFlow<List<ChatSummary>> = _chats.asStateFlow()

    private val _archivedChats = MutableStateFlow<List<ChatSummary>>(emptyList())
    val archivedChats: StateFlow<List<ChatSummary>> = _archivedChats.asStateFlow()

    private val _archivedLoading = MutableStateFlow(false)
    val archivedLoading: StateFlow<Boolean> = _archivedLoading.asStateFlow()

    private val _globalSearch = MutableStateFlow(GlobalSearchState())
    val globalSearch: StateFlow<GlobalSearchState> = _globalSearch.asStateFlow()

    private val _messages = MutableStateFlow<Map<Long, List<ChatMessage>>>(emptyMap())
    val messages: StateFlow<Map<Long, List<ChatMessage>>> = _messages.asStateFlow()

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.Loading)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _sessions = MutableStateFlow<List<ActiveSession>>(emptyList())
    val sessions: StateFlow<List<ActiveSession>> = _sessions.asStateFlow()

    private val _sessionsLoading = MutableStateFlow(false)
    val sessionsLoading: StateFlow<Boolean> = _sessionsLoading.asStateFlow()

    private val _storage = MutableStateFlow<StorageInfo?>(null)
    val storage: StateFlow<StorageInfo?> = _storage.asStateFlow()

    private val _storageLoading = MutableStateFlow(false)
    val storageLoading: StateFlow<Boolean> = _storageLoading.asStateFlow()

    private val _tdlibVersion = MutableStateFlow("")
    val tdlibVersion: StateFlow<String> = _tdlibVersion.asStateFlow()

    private val _twoStepEnabled = MutableStateFlow<Boolean?>(null)
    val twoStepEnabled: StateFlow<Boolean?> = _twoStepEnabled.asStateFlow()

    private val _settingsBusy = MutableStateFlow(false)
    val settingsBusy: StateFlow<Boolean> = _settingsBusy.asStateFlow()

    private val _settingsMessage = MutableStateFlow<String?>(null)
    val settingsMessage: StateFlow<String?> = _settingsMessage.asStateFlow()

    private val _settingsError = MutableStateFlow<String?>(null)
    val settingsError: StateFlow<String?> = _settingsError.asStateFlow()

    private val _historyStates = MutableStateFlow<Map<Long, MessageHistoryState>>(emptyMap())
    val historyStates: StateFlow<Map<Long, MessageHistoryState>> = _historyStates.asStateFlow()

    init {
        Client.setLogMessageHandler(1) { _, _ -> }
        scope.launch {
            startClient()
            for (update in updateChannel) {
                handleUpdate(update)
            }
        }
    }

    private fun startClient() {
        client = try {
            Client.create(
                { update -> updateChannel.trySend(update) },
                { exception ->
                    scope.launch {
                        _authError.value = exception.message ?: appContext.getString(R.string.login_unsupported)
                    }
                },
                { exception ->
                    scope.launch {
                        _authError.value = exception.message ?: appContext.getString(R.string.login_unsupported)
                    }
                },
            )
        } catch (throwable: Throwable) {
            _authState.value = AuthState.Closed
            _authError.value = throwable.message ?: appContext.getString(R.string.login_unsupported)
            null
        }
    }

    fun clearError() {
        _authError.value = null
    }

    fun submitPhone(dialCode: String, phone: String) {
        scope.launch {
            _authError.value = null
            val fullNumber = dialCode.trim().let { if (it.startsWith("+")) it else "+$it" } +
                phone.filter(Char::isDigit)
            val settings = TdApi.PhoneNumberAuthenticationSettings(
                false,
                true,
                false,
                false,
                false,
                null,
                null,
            )
            send(TdApi.SetAuthenticationPhoneNumber(fullNumber, settings))
        }
    }

    fun submitCode(code: String) {
        scope.launch {
            _authError.value = null
            send(TdApi.CheckAuthenticationCode(code))
        }
    }

    fun submitPassword(password: String) {
        scope.launch {
            _authError.value = null
            send(TdApi.CheckAuthenticationPassword(password))
        }
    }

    fun resendCode() {
        scope.launch {
            _authError.value = null
            send(TdApi.ResendAuthenticationCode(TdApi.ResendCodeReasonUserRequest()))
        }
    }

    fun logout() {
        scope.launch {
            loggingOut = true
            _authError.value = null
            send(TdApi.LogOut(), onError = { error ->
                loggingOut = false
                _authError.value = mapError(error)
            })
        }
    }

    fun restart() {
        scope.launch {
            client = null
            resetState()
            startClient()
        }
    }

    fun loadMessages(chatId: Long) {
        scope.launch {
            requestChatDetails(chatId)
            if (!loadedMessageChats.add(chatId)) {
                return@launch
            }
            updateHistoryState(chatId) { it.copy(isLoading = true) }
            send(
                TdApi.GetChatHistory(chatId, 0, 0, MESSAGE_PAGE_SIZE, false),
                onError = {
                    loadedMessageChats.remove(chatId)
                    updateHistoryState(chatId) { it.copy(isLoading = false) }
                },
            ) { result ->
                val loaded = result.messages.map(::toChatMessage).reversed()
                _messages.update { it + (chatId to loaded) }
                updateHistoryState(chatId) {
                    it.copy(
                        isLoading = false,
                        hasMore = result.messages.isNotEmpty(),
                    )
                }
                loaded.mapNotNull { it.senderId }.distinct().forEach(::requestUserName)
                result.messages.lastOrNull()?.let { last ->
                    send(
                        TdApi.ViewMessages(chatId, longArrayOf(last.id), null, true),
                        onError = {},
                    )
                }
            }
        }
    }

    fun loadOlderMessages(chatId: Long) {
        scope.launch {
            val state = _historyStates.value[chatId] ?: MessageHistoryState()
            val oldestId = _messages.value[chatId]?.firstOrNull()?.id ?: 0L
            if (state.isLoading || !state.hasMore || oldestId == 0L) {
                return@launch
            }
            updateHistoryState(chatId) { it.copy(isLoading = true) }
            send(
                TdApi.GetChatHistory(chatId, oldestId, 0, MESSAGE_PAGE_SIZE, false),
                onError = {
                    updateHistoryState(chatId) { it.copy(isLoading = false) }
                },
            ) { result ->
                val older = result.messages.map(::toChatMessage).reversed()
                val existingIds = _messages.value[chatId].orEmpty().mapTo(mutableSetOf()) { it.id }
                val newMessages = older.filterNot { it.id in existingIds }
                if (newMessages.isNotEmpty()) {
                    _messages.update { allMessages ->
                        val latest = allMessages[chatId].orEmpty()
                        allMessages + (
                            chatId to (newMessages + latest)
                                .distinctBy { it.id }
                                .sortedBy { it.id }
                        )
                    }
                    newMessages.mapNotNull { it.senderId }.distinct().forEach(::requestUserName)
                }
                updateHistoryState(chatId) {
                    it.copy(
                        isLoading = false,
                        hasMore = newMessages.isNotEmpty(),
                    )
                }
            }
        }
    }

    private fun applyChatPosition(chat: TdApi.Chat, position: TdApi.ChatPosition) {
        val positions = chat.positions?.toMutableList() ?: mutableListOf()
        val index = positions.indexOfFirst { it.list.javaClass == position.list.javaClass }
        if (position.order == 0L) {
            if (index >= 0) {
                positions.removeAt(index)
            }
        } else if (index >= 0) {
            positions[index] = position
        } else {
            positions.add(position)
        }
        chat.positions = positions.toTypedArray()
        upsertChat(toChatSummary(chat))
    }

    private fun markMessagesRead(chatId: Long, lastReadMessageId: Long) {
        _messages.update { allMessages ->
            val current = allMessages[chatId] ?: return@update allMessages
            allMessages + (
                chatId to current.map { message ->
                    if (message.outgoing && message.id <= lastReadMessageId && !message.read) {
                        message.copy(read = true)
                    } else {
                        message
                    }
                }
                )
        }
    }

    private fun removeChat(chatId: Long) {
        chatCache.remove(chatId)
        chatTitles.remove(chatId)
        loadedMessageChats.remove(chatId)
        loadedChatDetails.remove(chatId)
        _chats.update { chats -> chats.filterNot { it.id == chatId } }
        _archivedChats.update { chats -> chats.filterNot { it.id == chatId } }
        _messages.update { messages -> messages - chatId }
    }

    private fun updateHistoryState(
        chatId: Long,
        transform: (MessageHistoryState) -> MessageHistoryState,
    ) {
        _historyStates.update { states ->
            val current = states[chatId] ?: MessageHistoryState()
            states + (chatId to transform(current))
        }
    }

    fun editMessage(chatId: Long, messageId: Long, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return
        }
        scope.launch {
            send(
                TdApi.EditMessageText(
                    chatId,
                    messageId,
                    null,
                    TdApi.InputMessageText(
                        TdApi.FormattedText(trimmed, emptyArray()),
                        null,
                        true,
                    ),
                ),
            )
        }
    }

    fun setMessagePinned(message: ChatMessage, pinned: Boolean) {
        scope.launch {
            if (pinned) {
                send(
                    TdApi.PinChatMessage(message.chatId, message.id, true, false),
                )
            } else {
                send(
                    TdApi.UnpinChatMessage(message.chatId, message.id),
                )
            }
        }
    }

    fun setChatPinned(chat: ChatSummary, pinned: Boolean) {
        scope.launch {
            send(
                TdApi.ToggleChatIsPinned(TdApi.ChatListMain(), chat.id, pinned),
            )
        }
    }

    fun markChatRead(chat: ChatSummary) {
        val lastMessageId = chat.lastMessageId
        if (lastMessageId == 0L) {
            return
        }
        scope.launch {
            send(
                TdApi.ViewMessages(chat.id, longArrayOf(lastMessageId), null, true),
            ) {
                chatCache[chat.id]?.let { cached ->
                    cached.unreadCount = 0
                    cached.isMarkedAsUnread = false
                    upsertChat(toChatSummary(cached))
                }
            }
        }
    }

    fun markChatUnread(chat: ChatSummary) {
        scope.launch {
            send(
                TdApi.ToggleChatIsMarkedAsUnread(chat.id, true),
            )
        }
    }

    fun leaveChat(chat: ChatSummary) {
        scope.launch {
            send(TdApi.LeaveChat(chat.id)) {
                removeChat(chat.id)
            }
        }
    }

    fun deleteChat(chat: ChatSummary) {
        scope.launch {
            send(
                TdApi.DeleteChatHistory(chat.id, true, false),
            ) {
                removeChat(chat.id)
            }
        }
    }

    fun setChatArchived(chat: ChatSummary, archived: Boolean) {
        scope.launch {
            send(
                TdApi.AddChatToList(
                    chat.id,
                    if (archived) TdApi.ChatListArchive() else TdApi.ChatListMain(),
                ),
            )
        }
    }

    fun sendMedia(
        chatId: Long,
        uri: Uri,
        caption: String?,
        replyToMessageId: Long?,
    ) {
        scope.launch {
            val prepared = withContext(Dispatchers.IO) { prepareMedia(uri) }
            if (prepared == null) {
                _settingsError.value = appContext.getString(R.string.media_send_failed)
                return@launch
            }
            val content = buildInputMessageContent(prepared, caption)
            val replyTo = replyToMessageId?.let {
                TdApi.InputMessageReplyToMessage(it, null, 0, null)
            }
            send(
                TdApi.SendMessage(chatId, null, replyTo, null, null, content),
                onError = { error -> _settingsError.value = mapError(error) },
            ) { message ->
                if (loadedMessageChats.contains(chatId)) {
                    upsertMessage(message)
                }
            }
        }
    }

    private fun prepareMedia(uri: Uri): PreparedMedia? {
        val resolver = appContext.contentResolver
        val mimeType = (resolver.getType(uri) ?: mimeTypeFor(uri))
            .orEmpty()
            .ifBlank { "application/octet-stream" }
        val originalName = runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
        val fallbackName = "file" + MimeTypeMap.getSingleton()
            .getExtensionFromMimeType(mimeType)
            ?.let { ".$it" }
            .orEmpty()
        val sanitized = (originalName ?: fallbackName)
            .substringAfterLast('/')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .takeLast(100)
            .ifBlank { fallbackName }
        val directory = File(appContext.cacheDir, "outgoing/${System.currentTimeMillis()}")
        if (!directory.mkdirs()) {
            return null
        }
        val file = File(directory, sanitized)
        val copied = runCatching {
            resolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            } != null
        }.getOrDefault(false)
        if (!copied) {
            file.delete()
            return null
        }
        val metadata = readMediaMetadata(file, mimeType)
        return PreparedMedia(
            file = file,
            mimeType = mimeType,
            width = metadata.width,
            height = metadata.height,
            duration = metadata.duration,
        )
    }

    private fun mimeTypeFor(uri: Uri): String? {
        val extension = uri.lastPathSegment
            ?.substringAfterLast('.', "")
            ?.takeIf { it.isNotBlank() }
            ?: return null
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension.lowercase(Locale.US))
    }

    private fun readMediaMetadata(file: File, mimeType: String): MediaMetadata {
        var width = 0
        var height = 0
        var duration = 0
        if (mimeType.startsWith("image/")) {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, options)
            width = options.outWidth.coerceAtLeast(0)
            height = options.outHeight.coerceAtLeast(0)
        }
        if (mimeType.startsWith("video/") || mimeType.startsWith("audio/") || mimeType == "image/gif") {
            val retriever = MediaMetadataRetriever()
            runCatching {
                retriever.setDataSource(file.absolutePath)
                if (width == 0) {
                    width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                        ?.toIntOrNull() ?: 0
                }
                if (height == 0) {
                    height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                        ?.toIntOrNull() ?: 0
                }
                duration = (
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull() ?: 0L
                    ).div(1000L).toInt()
            }
            retriever.release()
        }
        return MediaMetadata(width = width, height = height, duration = duration)
    }

    private fun buildInputMessageContent(
        media: PreparedMedia,
        caption: String?,
    ): TdApi.InputMessageContent {
        val inputFile = TdApi.InputFileLocal(media.file.absolutePath)
        val formattedCaption = caption
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.let { TdApi.FormattedText(it, emptyArray()) }
        return when {
            media.mimeType == "image/gif" -> TdApi.InputMessageAnimation(
                TdApi.InputAnimation(
                    inputFile,
                    null,
                    IntArray(0),
                    media.duration,
                    media.width,
                    media.height,
                ),
                formattedCaption,
                false,
                false,
            )
            media.mimeType in photoMimeTypes -> TdApi.InputMessagePhoto(
                TdApi.InputPhoto(
                    inputFile,
                    null,
                    null,
                    IntArray(0),
                    media.width,
                    media.height,
                ),
                formattedCaption,
                false,
                null,
                false,
            )
            media.mimeType == "video/mp4" -> TdApi.InputMessageVideo(
                TdApi.InputVideo(
                    inputFile,
                    null,
                    null,
                    0,
                    IntArray(0),
                    media.duration,
                    media.width,
                    media.height,
                    true,
                ),
                formattedCaption,
                false,
                null,
                false,
            )
            media.mimeType in audioMimeTypes -> TdApi.InputMessageAudio(
                TdApi.InputAudio(
                    inputFile,
                    null,
                    media.duration,
                    media.file.nameWithoutExtension,
                    "",
                ),
                formattedCaption,
            )
            else -> TdApi.InputMessageDocument(
                TdApi.InputDocument(inputFile, null, false),
                formattedCaption,
            )
        }
    }

    fun sendMessage(chatId: Long, text: String, replyToMessageId: Long?) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return
        }
        scope.launch {
            _authError.value = null
            val content = TdApi.InputMessageText(
                TdApi.FormattedText(trimmed, emptyArray()),
                null,
                true,
            )
            val replyTo = replyToMessageId?.let {
                TdApi.InputMessageReplyToMessage(it, null, 0, null)
            }
            send(
                TdApi.SendMessage(chatId, null, replyTo, null, null, content),
            ) { message ->
                if (loadedMessageChats.contains(chatId)) {
                    upsertMessage(message)
                }
            }
        }
    }

    fun deleteMessage(message: ChatMessage) {
        scope.launch {
            send(
                TdApi.DeleteMessages(message.chatId, longArrayOf(message.id), true),
            ) {
                removeMessage(message.chatId, message.id)
            }
        }
    }

    fun clearSettingsFeedback() {
        _settingsMessage.value = null
        _settingsError.value = null
    }

    fun updateName(firstName: String, lastName: String) {
        val first = firstName.trim()
        val last = lastName.trim()
        if (first.isEmpty()) {
            _settingsError.value = appContext.getString(R.string.profile_name_required)
            return
        }
        val current = _profile.value
        if (current != null && first == current.firstName && last == current.lastName) {
            return
        }
        scope.launch {
            _settingsBusy.value = true
            send(
                TdApi.SetName(first, last),
                onError = ::finishSettingsError,
            ) {
                _settingsBusy.value = false
                _settingsMessage.value = appContext.getString(R.string.profile_saved)
                loadProfile()
            }
        }
    }

    fun updateUsername(username: String) {
        val value = username.trim().removePrefix("@")
        if (value == _profile.value?.username.orEmpty()) {
            return
        }
        scope.launch {
            _settingsBusy.value = true
            send(
                TdApi.SetUsername(value),
                onError = ::finishSettingsError,
            ) {
                _settingsBusy.value = false
                _profile.update { it?.copy(username = value.takeIf { text -> text.isNotBlank() }) }
                _settingsMessage.value = appContext.getString(R.string.profile_saved)
                loadProfile()
            }
        }
    }

    fun updateBio(bio: String) {
        val value = bio.trim()
        if (value == _profile.value?.bio.orEmpty()) {
            return
        }
        scope.launch {
            _settingsBusy.value = true
            send(
                TdApi.SetBio(value),
                onError = ::finishSettingsError,
            ) {
                _settingsBusy.value = false
                _profile.update { it?.copy(bio = value.takeIf { text -> text.isNotBlank() }) }
                _settingsMessage.value = appContext.getString(R.string.profile_saved)
                loadProfile()
            }
        }
    }

    fun loadSessions() {
        scope.launch {
            _sessionsLoading.value = true
            send(
                TdApi.GetActiveSessions(),
                onError = { error ->
                    _sessionsLoading.value = false
                    _settingsError.value = mapError(error)
                },
            ) { sessions ->
                _sessions.value = sessions.sessions
                    .sortedWith(
                        compareByDescending<TdApi.Session> { it.isCurrent }
                            .thenByDescending { it.lastActiveDate },
                    )
                    .map(::toActiveSession)
                _sessionsLoading.value = false
            }
        }
    }

    fun terminateSession(sessionId: Long) {
        scope.launch {
            _settingsBusy.value = true
            send(
                TdApi.TerminateSession(sessionId),
                onError = ::finishSettingsError,
            ) {
                _settingsBusy.value = false
                _settingsMessage.value = appContext.getString(R.string.devices_terminated)
                loadSessions()
            }
        }
    }

    fun terminateOtherSessions() {
        val targets = _sessions.value.filterNot { it.isCurrent }
        if (targets.isEmpty()) {
            return
        }
        scope.launch {
            _settingsBusy.value = true
            var failed = false
            fun terminateNext(index: Int) {
                if (index >= targets.size) {
                    _settingsBusy.value = false
                    if (failed) {
                        _settingsError.value = appContext.getString(R.string.devices_terminate_failed)
                    } else {
                        _settingsMessage.value = appContext.getString(R.string.devices_terminated_all)
                    }
                    loadSessions()
                    return
                }
                send(
                    TdApi.TerminateSession(targets[index].id),
                    onError = {
                        failed = true
                        terminateNext(index + 1)
                    },
                ) {
                    terminateNext(index + 1)
                }
            }
            terminateNext(0)
        }
    }

    fun loadStorage() {
        scope.launch {
            _storageLoading.value = true
            send(
                TdApi.GetStorageStatistics(20),
                onError = { error ->
                    _storageLoading.value = false
                    _settingsError.value = mapError(error)
                },
            ) { statistics ->
                _storage.value = StorageInfo(
                    sizeBytes = statistics.size,
                    fileCount = statistics.count,
                )
                _storageLoading.value = false
            }
        }
    }

    fun clearCache() {
        scope.launch {
            _settingsBusy.value = true
            send(
                TdApi.OptimizeStorage(
                    0L,
                    -1,
                    -1,
                    0,
                    emptyArray<TdApi.FileType>(),
                    longArrayOf(),
                    longArrayOf(),
                    false,
                    20,
                ),
                onError = ::finishSettingsError,
            ) { statistics ->
                filePaths.clear()
                downloadingFiles.clear()
                clearMessageMediaPaths()
                _storage.value = StorageInfo(
                    sizeBytes = statistics.size,
                    fileCount = statistics.count,
                )
                _settingsBusy.value = false
                _settingsMessage.value = appContext.getString(R.string.data_cache_cleared)
                loadStorage()
            }
        }
    }

    fun loadPrivacyState() {
        scope.launch {
            send(
                TdApi.GetPasswordState(),
                onError = {},
            ) { state ->
                _twoStepEnabled.value = state.hasPassword
            }
        }
    }

    private fun handleUpdate(update: TdApi.Object) {
        when (update) {
            is TdApi.UpdateAuthorizationState -> handleAuthorization(update.authorizationState)
            is TdApi.UpdateConnectionState -> handleConnection(update.state)
            is TdApi.UpdateNewChat -> updateChat(update.chat)
            is TdApi.UpdateChatLastMessage -> {
                val chat = chatCache[update.chatId] ?: return
                chat.lastMessage = update.lastMessage
                update.positions?.takeIf { it.isNotEmpty() }?.let { chat.positions = it }
                upsertChat(toChatSummary(chat))
            }
            is TdApi.UpdateChatPosition -> {
                val chat = chatCache[update.chatId] ?: return
                applyChatPosition(chat, update.position)
            }
            is TdApi.UpdateChatTitle -> {
                val chat = chatCache[update.chatId] ?: return
                chat.title = update.title
                chatTitles[update.chatId] = update.title
                upsertChat(toChatSummary(chat))
            }
            is TdApi.UpdateChatReadInbox -> {
                val chat = chatCache[update.chatId] ?: return
                chat.unreadCount = update.unreadCount
                chat.lastReadInboxMessageId = update.lastReadInboxMessageId
                upsertChat(toChatSummary(chat))
            }
            is TdApi.UpdateChatReadOutbox -> {
                val chat = chatCache[update.chatId] ?: return
                chat.lastReadOutboxMessageId = update.lastReadOutboxMessageId
                markMessagesRead(update.chatId, update.lastReadOutboxMessageId)
                upsertChat(toChatSummary(chat))
            }
            is TdApi.UpdateChatIsMarkedAsUnread -> {
                val chat = chatCache[update.chatId] ?: return
                chat.isMarkedAsUnread = update.isMarkedAsUnread
                upsertChat(toChatSummary(chat))
            }
            is TdApi.UpdateMessageIsPinned -> {
                _messages.update { allMessages ->
                    val current = allMessages[update.chatId] ?: return@update allMessages
                    allMessages + (
                        update.chatId to current.map { message ->
                            if (message.id == update.messageId) {
                                message.copy(isPinned = update.isPinned)
                            } else {
                                message
                            }
                        }
                        )
                }
            }
            is TdApi.UpdateNewMessage -> {
                val message = update.message
                val chat = chatCache[message.chatId]
                if (chat != null) {
                    chat.lastMessage = message
                    upsertChat(toChatSummary(chat))
                }
                if (loadedMessageChats.contains(message.chatId)) {
                    upsertMessage(message)
                }
            }
            is TdApi.UpdateMessageContent -> updateMessageContent(update)
            is TdApi.UpdateDeleteMessages -> {
                update.messageIds.forEach { messageId ->
                    removeMessage(update.chatId, messageId)
                }
            }
            is TdApi.UpdateMessageSendSucceeded -> {
                replaceMessageId(update.message, update.oldMessageId)
            }
            is TdApi.UpdateMessageSendFailed -> {
                removeMessage(update.message.chatId, update.oldMessageId)
                _authError.value = mapError(update.error)
            }
            is TdApi.UpdateUser -> cacheUserName(update.user)
            is TdApi.UpdateChatPhoto -> {
                val chat = chatCache[update.chatId] ?: return
                chat.photo = update.photo
                upsertChat(toChatSummary(chat))
            }
            is TdApi.UpdateFile -> {
                val file = update.file
                val path = file.local?.takeIf { it.isDownloadingCompleted }?.path
                if (!path.isNullOrBlank()) {
                    downloadingFiles.remove(file.id)
                    applyFilePath(file.id, path)
                }
            }
        }
    }

    private fun handleAuthorization(state: TdApi.AuthorizationState) {
        when (state) {
            is TdApi.AuthorizationStateWaitTdlibParameters -> sendTdlibParameters()
            is TdApi.AuthorizationStateWaitPhoneNumber -> {
                _authState.value = AuthState.WaitPhone
                _authError.value = null
            }
            is TdApi.AuthorizationStateWaitCode -> {
                val info = state.codeInfo
                _authState.value = AuthState.WaitCode(
                    phoneNumber = info.phoneNumber,
                    codeLength = codeLength(info.type),
                    resendTimeout = info.timeout,
                    isCall = info.type is TdApi.AuthenticationCodeTypeCall ||
                        info.type is TdApi.AuthenticationCodeTypeMissedCall,
                )
                _authError.value = null
            }
            is TdApi.AuthorizationStateWaitPassword -> {
                _authState.value = AuthState.WaitPassword(
                    state.passwordHint.takeIf { it.isNotBlank() },
                )
                _authError.value = null
            }
            is TdApi.AuthorizationStateReady -> {
                _authState.value = AuthState.Ready
                _authError.value = null
                loadProfile()
                loadChats()
            }
            is TdApi.AuthorizationStateLoggingOut -> Unit
            is TdApi.AuthorizationStateClosing -> Unit
            is TdApi.AuthorizationStateClosed -> {
                _authState.value = AuthState.Closed
                if (loggingOut) {
                    loggingOut = false
                    resetState()
                    startClient()
                }
            }
            else -> {
                _authState.value = AuthState.Unsupported(state.javaClass.simpleName)
            }
        }
    }

    private fun handleConnection(state: TdApi.ConnectionState) {
        _connectionStatus.value = when (state) {
            is TdApi.ConnectionStateReady -> ConnectionStatus.Ready
            is TdApi.ConnectionStateUpdating -> ConnectionStatus.Ready
            is TdApi.ConnectionStateConnecting -> ConnectionStatus.Connecting
            is TdApi.ConnectionStateConnectingToProxy -> ConnectionStatus.Connecting
            is TdApi.ConnectionStateWaitingForNetwork -> ConnectionStatus.Connecting
            else -> ConnectionStatus.Loading
        }
    }

    private fun sendTdlibParameters() {
        if (!Constants.hasTelegramCredentials) {
            _authState.value = AuthState.Closed
            _authError.value = appContext.getString(R.string.login_credentials_missing)
            return
        }
        val databaseDirectory = File(appContext.filesDir, "tdlib/database").apply { mkdirs() }
        val filesDirectory = File(appContext.filesDir, "tdlib/files").apply { mkdirs() }
        send(
            TdApi.SetTdlibParameters(
                false,
                databaseDirectory.absolutePath,
                filesDirectory.absolutePath,
                null,
                true,
                true,
                true,
                false,
                Constants.telegramApiId,
                Constants.telegramApiHash,
                Locale.getDefault().language.ifBlank { "en" },
                Build.MODEL.ifBlank { "Android" },
                Build.VERSION.RELEASE.ifBlank { "" },
                BuildConfig.VERSION_NAME,
            ),
        )
    }

    private fun loadProfile() {
        send(TdApi.GetMe()) { user ->
            currentUserId = user.id
            _profile.update { current -> toProfile(user).copy(bio = current?.bio) }
            cacheUserName(user)
            send(
                TdApi.GetUserFullInfo(user.id),
                onError = {},
            ) { info ->
                _profile.update { current ->
                    current?.copy(bio = info.bio?.text?.takeIf { it.isNotBlank() })
                }
            }
        }
        loadTdlibVersion()
    }

    private fun loadTdlibVersion() {
        send(
            TdApi.GetOption("version"),
            onError = {},
        ) { option ->
            if (option is TdApi.OptionValueString) {
                _tdlibVersion.value = option.value
            }
        }
    }

    private fun loadChats() {
        send(
            TdApi.LoadChats(TdApi.ChatListMain(), 100),
            onError = { loadChatsFromCache() },
        ) {
            loadChatsFromCache()
        }
    }

    private fun loadChatsFromCache() {
        send(
            TdApi.GetChats(TdApi.ChatListMain(), 100),
            onError = {},
        ) { result ->
            result.chatIds.forEach { chatId ->
                if (chatCache.containsKey(chatId)) {
                    return@forEach
                }
                send(TdApi.GetChat(chatId), onError = {}) { chat ->
                    updateChat(chat)
                }
            }
        }
    }

    fun loadArchivedChats() {
        if (_archivedLoading.value) {
            return
        }
        _archivedLoading.value = true
        send(
            TdApi.LoadChats(TdApi.ChatListArchive(), 100),
            onError = { loadArchivedChatsFromCache() },
        ) {
            loadArchivedChatsFromCache()
        }
    }

    private fun loadArchivedChatsFromCache() {
        send(
            TdApi.GetChats(TdApi.ChatListArchive(), 100),
            onError = { _archivedLoading.value = false },
        ) { result ->
            if (result.chatIds.isEmpty()) {
                _archivedLoading.value = false
                return@send
            }
            var pending = result.chatIds.size
            fun finishOne() {
                pending -= 1
                if (pending <= 0) {
                    _archivedLoading.value = false
                }
            }
            result.chatIds.forEach { chatId ->
                val cached = chatCache[chatId]
                if (cached != null) {
                    val summary = toChatSummary(cached)
                    if (summary.isArchived) {
                        upsertChat(summary)
                    }
                    finishOne()
                } else {
                    send(
                        TdApi.GetChat(chatId),
                        onError = { finishOne() },
                    ) { chat ->
                        updateChat(chat)
                        finishOne()
                    }
                }
            }
        }
    }

    fun searchGlobal(rawQuery: String) {
        val query = rawQuery.trim()
        searchJob?.cancel()
        if (query.isEmpty()) {
            _globalSearch.value = GlobalSearchState()
            return
        }
        _globalSearch.value = GlobalSearchState(query = query, isLoading = true)
        searchJob = scope.launch {
            send(
                TdApi.SearchChats(query, null, 30),
                onError = {},
            ) { result ->
                if (_globalSearch.value.query != query) {
                    return@send
                }
                result.chatIds.forEach { chatId -> addSearchChat(chatId, query) }
            }
            send(
                TdApi.SearchMessages(
                    TdApi.ChatListMain(),
                    query,
                    "",
                    30,
                    TdApi.SearchMessagesFilterEmpty(),
                    null,
                    0,
                    0,
                ),
                onError = {
                    _globalSearch.update { state ->
                        if (state.query == query) state.copy(isLoading = false) else state
                    }
                },
            ) { result ->
                if (_globalSearch.value.query != query) {
                    return@send
                }
                val messages = result.messages.mapNotNull { message ->
                    val cached = chatCache[message.chatId]
                    if (cached == null) {
                        send(TdApi.GetChat(message.chatId), onError = {}) { chat ->
                            updateChat(chat)
                        }
                        null
                    } else {
                        GlobalMessageResult(
                            chat = toChatSummary(cached),
                            message = toChatMessage(message),
                        )
                    }
                }
                _globalSearch.update { state ->
                    if (state.query == query) {
                        state.copy(messages = messages, isLoading = false)
                    } else {
                        state
                    }
                }
                result.messages
                    .mapNotNull { (it.senderId as? TdApi.MessageSenderUser)?.userId }
                    .distinct()
                    .forEach(::requestUserName)
            }
        }
    }

    private fun addSearchChat(chatId: Long, query: String) {
        val cached = chatCache[chatId]
        if (cached != null) {
            addSearchChatSummary(toChatSummary(cached), query)
            return
        }
        send(TdApi.GetChat(chatId), onError = {}) { chat ->
            updateChat(chat)
            addSearchChatSummary(toChatSummary(chat), query)
        }
    }

    private fun addSearchChatSummary(summary: ChatSummary, query: String) {
        _globalSearch.update { state ->
            if (state.query != query) {
                state
            } else {
                state.copy(
                    chats = (state.chats.filterNot { it.id == summary.id } + summary)
                        .sortedByDescending { it.lastMessageDate },
                )
            }
        }
    }

    private fun updateChat(chat: TdApi.Chat) {
        chatCache[chat.id] = chat
        chatTitles[chat.id] = chat.title
        upsertChat(toChatSummary(chat))
    }

    private fun upsertChat(summary: ChatSummary) {
        if (summary.isArchived) {
            _chats.update { current -> current.filterNot { it.id == summary.id } }
            _archivedChats.update { current ->
                (current.filterNot { it.id == summary.id } + summary)
                    .sortedByDescending { it.lastMessageDate }
            }
        } else {
            _archivedChats.update { current -> current.filterNot { it.id == summary.id } }
            _chats.update { current ->
                (current.filterNot { it.id == summary.id } + summary)
                    .sortedWith(
                        compareByDescending<ChatSummary> { it.isPinned }
                            .thenByDescending { it.order }
                            .thenByDescending { it.lastMessageDate },
                    )
            }
        }
    }

    private fun toChatSummary(chat: TdApi.Chat): ChatSummary {
        val lastMessage = chat.lastMessage
        val mainPosition = chat.positions?.firstOrNull { it.list is TdApi.ChatListMain }
        val archivePosition = chat.positions?.firstOrNull { it.list is TdApi.ChatListArchive }
        val position = mainPosition ?: archivePosition
        val photoFile = chat.photo?.big ?: chat.photo?.small
        val isGroup = when (chat.type) {
            is TdApi.ChatTypeBasicGroup -> true
            is TdApi.ChatTypeSupergroup -> true
            else -> false
        }
        return ChatSummary(
            id = chat.id,
            title = chat.title,
            lastMessage = lastMessage?.let { messagePreview(it.content) }.orEmpty(),
            time = formatTime(lastMessage?.date ?: 0),
            unreadCount = chat.unreadCount,
            isGroup = isGroup,
            memberCount = groupMemberCounts[chat.id] ?: 0,
            lastMessageDate = lastMessage?.date ?: 0,
            photoFileId = photoFile?.id,
            photoPath = requestFile(photoFile, priority = 1),
            isPinned = mainPosition?.isPinned == true,
            isMarkedAsUnread = chat.isMarkedAsUnread,
            isArchived = (archivePosition?.order ?: 0L) != 0L,
            order = position?.order ?: 0L,
            lastMessageId = lastMessage?.id ?: 0L,
            lastMessageOutgoing = lastMessage?.isOutgoing == true,
            lastMessageRead = lastMessage?.let {
                it.isOutgoing && it.id <= chat.lastReadOutboxMessageId
            } == true,
        )
    }

    private fun toChatMessage(message: TdApi.Message): ChatMessage {
        val outgoing = message.isOutgoing
        val (senderId, senderName) = if (outgoing) {
            null to null
        } else {
            senderInfo(message.senderId)
        }
        val reply = message.replyTo
        val replyText = if (reply is TdApi.MessageReplyToMessage) {
            messagePreview(reply.content)
        } else {
            null
        }
        val lastReadOutbox = chatCache[message.chatId]?.lastReadOutboxMessageId ?: 0L
        return ChatMessage(
            id = message.id,
            chatId = message.chatId,
            senderId = senderId,
            senderName = senderName,
            text = messagePreview(message.content),
            time = formatTime(message.date),
            outgoing = outgoing,
            read = outgoing && message.id <= lastReadOutbox,
            replyToText = replyText?.takeIf { it.isNotBlank() },
            media = mediaFor(message.content),
            senderPhotoFileId = senderId?.let { userPhotoIds[it] },
            senderPhotoPath = senderId?.let { userPhotoPaths[it] },
            isPinned = message.isPinned,
        )
    }

    private fun senderInfo(sender: TdApi.MessageSender?): Pair<Long?, String?> {
        return when (sender) {
            is TdApi.MessageSenderUser -> {
                if (sender.userId == currentUserId) {
                    null to null
                } else {
                    sender.userId to userNames[sender.userId]
                }
            }
            is TdApi.MessageSenderChat -> {
                null to chatTitles[sender.chatId]
            }
            else -> null to null
        }
    }

    private fun requestUserName(userId: Long) {
        if (userNames.containsKey(userId)) {
            return
        }
        userNames[userId] = ""
        send(TdApi.GetUser(userId), onError = {}) { user ->
            cacheUserName(user)
        }
    }

    private fun cacheUserName(user: TdApi.User) {
        val name = displayName(user)
        val photoFile = user.profilePhoto?.big ?: user.profilePhoto?.small
        val photoId = photoFile?.id
        val photoPath = requestFile(photoFile, priority = 8)
        userNames[user.id] = name
        if (photoId != null) {
            userPhotoIds[user.id] = photoId
        } else {
            userPhotoIds.remove(user.id)
        }
        if (photoPath != null) {
            userPhotoPaths[user.id] = photoPath
        } else {
            userPhotoPaths.remove(user.id)
        }
        _messages.update { allMessages ->
            allMessages.mapValues { (_, messages) ->
                messages.map { message ->
                    if (message.senderId == user.id &&
                        (message.senderName != name ||
                            message.senderPhotoFileId != photoId ||
                            message.senderPhotoPath != photoPath)
                    ) {
                        message.copy(
                            senderName = name,
                            senderPhotoFileId = photoId,
                            senderPhotoPath = photoPath,
                        )
                    } else {
                        message
                    }
                }
            }
        }
        if (user.id == currentUserId) {
            _profile.update { current -> toProfile(user).copy(bio = current?.bio) }
        }
    }

    private fun upsertMessage(message: TdApi.Message) {
        val uiMessage = toChatMessage(message)
        _messages.update { allMessages ->
            val current = allMessages[message.chatId].orEmpty()
            val updated = (current.filterNot { it.id == uiMessage.id } + uiMessage)
                .sortedBy { it.id }
            allMessages + (message.chatId to updated)
        }
        uiMessage.senderId?.let(::requestUserName)
    }

    private fun replaceMessageId(message: TdApi.Message, oldMessageId: Long) {
        if (!loadedMessageChats.contains(message.chatId)) {
            return
        }
        val uiMessage = toChatMessage(message)
        _messages.update { allMessages ->
            val current = allMessages[message.chatId].orEmpty()
            val updated = (current.filterNot { it.id == oldMessageId || it.id == uiMessage.id } + uiMessage)
                .sortedBy { it.id }
            allMessages + (message.chatId to updated)
        }
    }

    private fun updateMessageContent(update: TdApi.UpdateMessageContent) {
        val text = messagePreview(update.newContent)
        val media = mediaFor(update.newContent)
        _messages.update { allMessages ->
            val current = allMessages[update.chatId].orEmpty()
            allMessages + (
                update.chatId to current.map { message ->
                    if (message.id == update.messageId) {
                        message.copy(text = text, media = media)
                    } else {
                        message
                    }
                }
                )
        }
    }

    private fun removeMessage(chatId: Long, messageId: Long) {
        _messages.update { allMessages ->
            val current = allMessages[chatId] ?: return@update allMessages
            allMessages + (chatId to current.filterNot { it.id == messageId })
        }
    }

    private fun resetState() {
        chatCache.clear()
        chatTitles.clear()
        userNames.clear()
        loadedMessageChats.clear()
        currentUserId = 0L
        filePaths.clear()
        downloadingFiles.clear()
        userPhotoIds.clear()
        userPhotoPaths.clear()
        groupMemberCounts.clear()
        loadedChatDetails.clear()
        _profile.value = null
        _chats.value = emptyList()
        _archivedChats.value = emptyList()
        _archivedLoading.value = false
        _globalSearch.value = GlobalSearchState()
        _messages.value = emptyMap()
        _connectionStatus.value = ConnectionStatus.Loading
        _authState.value = AuthState.Starting
        _sessions.value = emptyList()
        _sessionsLoading.value = false
        _storage.value = null
        _storageLoading.value = false
        _tdlibVersion.value = ""
        _twoStepEnabled.value = null
        _settingsBusy.value = false
        _settingsMessage.value = null
        _settingsError.value = null
        _historyStates.value = emptyMap()
    }

    private fun requestChatDetails(chatId: Long) {
        if (chatId in loadedChatDetails) {
            return
        }
        val chat = chatCache[chatId] ?: return
        loadedChatDetails.add(chatId)
        when (val type = chat.type) {
            is TdApi.ChatTypeBasicGroup -> send(
                TdApi.GetBasicGroup(type.basicGroupId),
                onError = {},
            ) { group ->
                groupMemberCounts[chatId] = group.memberCount
                chatCache[chatId]?.let { upsertChat(toChatSummary(it)) }
            }
            is TdApi.ChatTypeSupergroup -> send(
                TdApi.GetSupergroup(type.supergroupId),
                onError = {},
            ) { group ->
                groupMemberCounts[chatId] = group.memberCount
                chatCache[chatId]?.let { upsertChat(toChatSummary(it)) }
            }
            else -> Unit
        }
    }

    private fun requestFile(file: TdApi.File?, priority: Int = 16): String? {
        if (file == null) {
            return null
        }
        val completedPath = file.local
            ?.takeIf { it.isDownloadingCompleted }
            ?.path
            ?.takeIf { it.isNotBlank() }
        if (completedPath != null) {
            filePaths[file.id] = completedPath
            return completedPath
        }
        filePaths[file.id]?.let { return it }
        if (file.local?.canBeDownloaded == true && downloadingFiles.add(file.id)) {
            send(
                TdApi.DownloadFile(file.id, priority, 0, 0, false),
                onError = { downloadingFiles.remove(file.id) },
            )
        }
        return null
    }

    private fun applyFilePath(fileId: Int, path: String) {
        if (filePaths[fileId] == path) {
            return
        }
        filePaths[fileId] = path
        _chats.update { chats ->
            chats.map { chat ->
                if (chat.photoFileId == fileId && chat.photoPath != path) {
                    chat.copy(photoPath = path)
                } else {
                    chat
                }
            }
        }
        userPhotoIds.forEach { (userId, id) ->
            if (id == fileId) {
                userPhotoPaths[userId] = path
            }
        }
        _messages.update { allMessages ->
            allMessages.mapValues { (_, messages) ->
                var changed = false
                val updated = messages.map { message ->
                    val media = message.media
                    val mediaChanged = media != null &&
                        media.hasFile(fileId) &&
                        media.filePath(fileId) != path
                    val senderChanged = message.senderPhotoFileId == fileId &&
                        message.senderPhotoPath != path
                    if (mediaChanged || senderChanged) {
                        changed = true
                        message.copy(
                            media = if (mediaChanged) media?.withPath(fileId, path) else media,
                            senderPhotoPath = if (senderChanged) path else message.senderPhotoPath,
                        )
                    } else {
                        message
                    }
                }
                if (changed) updated else messages
            }
        }
        _profile.update { profile ->
            if (profile != null && profile.photoFileId == fileId && profile.photoPath != path) {
                profile.copy(photoPath = path)
            } else {
                profile
            }
        }
    }

    private fun ChatMedia.hasFile(fileId: Int): Boolean = when (this) {
        is ChatMedia.Video -> this.fileId == fileId || thumbnailFileId == fileId
        is ChatMedia.Animation -> this.fileId == fileId || thumbnailFileId == fileId
        else -> this.fileId == fileId
    }

    private fun ChatMedia.filePath(fileId: Int): String? = when (this) {
        is ChatMedia.Video -> if (this.fileId == fileId) path else thumbnailPath
        is ChatMedia.Animation -> if (this.fileId == fileId) path else thumbnailPath
        else -> path
    }

    private fun ChatMedia.withPath(fileId: Int, path: String): ChatMedia = when (this) {
        is ChatMedia.Photo -> if (this.fileId == fileId) copy(path = path) else this
        is ChatMedia.Sticker -> if (this.fileId == fileId) copy(path = path) else this
        is ChatMedia.Voice -> if (this.fileId == fileId) copy(path = path) else this
        is ChatMedia.Video -> copy(
            path = if (this.fileId == fileId) path else this.path,
            thumbnailPath = if (thumbnailFileId == fileId) path else thumbnailPath,
        )
        is ChatMedia.Animation -> copy(
            path = if (this.fileId == fileId) path else this.path,
            thumbnailPath = if (thumbnailFileId == fileId) path else thumbnailPath,
        )
        is ChatMedia.Audio -> if (this.fileId == fileId) copy(path = path) else this
        is ChatMedia.Document -> if (this.fileId == fileId) copy(path = path) else this
    }

    private fun clearMessageMediaPaths() {
        _messages.update { allMessages ->
            allMessages.mapValues { (_, messages) ->
                messages.map { message ->
                    val media = message.media
                    if (media != null && media !is ChatMedia.Sticker &&
                        (media.path != null || (media is ChatMedia.Video && media.thumbnailPath != null) ||
                            (media is ChatMedia.Animation && media.thumbnailPath != null))
                    ) {
                        message.copy(media = media.withoutPaths())
                    } else {
                        message
                    }
                }
            }
        }
    }

    private fun ChatMedia.withoutPaths(): ChatMedia = when (this) {
        is ChatMedia.Photo -> copy(path = null)
        is ChatMedia.Sticker -> this
        is ChatMedia.Voice -> copy(path = null)
        is ChatMedia.Video -> copy(path = null, thumbnailPath = null)
        is ChatMedia.Animation -> copy(path = null, thumbnailPath = null)
        is ChatMedia.Audio -> copy(path = null)
        is ChatMedia.Document -> copy(path = null)
    }

    private fun toActiveSession(session: TdApi.Session): ActiveSession {
        val device = listOf(session.deviceModel, session.platform)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
            .ifBlank { session.applicationName.ifBlank { appContext.getString(R.string.devices_unknown) } }
        val subtitle = listOf(session.applicationName, session.applicationVersion)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { appContext.getString(R.string.devices_unknown) }
        val location = session.location.ifBlank { session.ipAddress }.ifBlank {
            appContext.getString(R.string.devices_location_unknown)
        }
        return ActiveSession(
            id = session.id,
            title = device,
            subtitle = subtitle,
            location = location,
            lastActive = if (session.isCurrent) "" else formatTime(session.lastActiveDate),
            isCurrent = session.isCurrent,
        )
    }

    private fun mediaFor(content: TdApi.MessageContent?): ChatMedia? {
        return when (content) {
            is TdApi.MessagePhoto -> {
                val sizes = content.photo.sizes.orEmpty()
                val size = sizes.maxByOrNull { it.width.toLong() * it.height.toLong() }
                    ?: return null
                ChatMedia.Photo(
                    fileId = size.photo.id,
                    path = requestFile(size.photo),
                    width = size.width,
                    height = size.height,
                    caption = content.caption?.text?.takeIf { it.isNotBlank() },
                )
            }
            is TdApi.MessageSticker -> {
                val sticker = content.sticker
                val animated = sticker.format !is TdApi.StickerFormatWebp
                ChatMedia.Sticker(
                    fileId = sticker.sticker?.id ?: 0,
                    path = if (animated) null else requestFile(sticker.sticker),
                    emoji = sticker.emoji.orEmpty(),
                    isAnimated = animated,
                )
            }
            is TdApi.MessageVoiceNote -> {
                val note = content.voiceNote
                ChatMedia.Voice(
                    fileId = note.voice?.id ?: 0,
                    path = requestFile(note.voice),
                    duration = note.duration,
                    caption = content.caption?.text?.takeIf { it.isNotBlank() },
                )
            }
            is TdApi.MessageVideo -> {
                val video = content.video
                val thumbnail = video.thumbnail?.file
                ChatMedia.Video(
                    fileId = video.video?.id ?: 0,
                    path = requestFile(video.video),
                    thumbnailFileId = thumbnail?.id,
                    thumbnailPath = requestFile(thumbnail, priority = 12),
                    width = video.width,
                    height = video.height,
                    duration = video.duration,
                    fileName = video.fileName.takeIf { it.isNotBlank() },
                    caption = content.caption?.text?.takeIf { it.isNotBlank() },
                )
            }
            is TdApi.MessageAnimation -> {
                val animation = content.animation
                val thumbnail = animation.thumbnail?.file
                ChatMedia.Animation(
                    fileId = animation.animation?.id ?: 0,
                    path = requestFile(animation.animation),
                    thumbnailFileId = thumbnail?.id,
                    thumbnailPath = requestFile(thumbnail, priority = 12),
                    width = animation.width,
                    height = animation.height,
                    fileName = animation.fileName.takeIf { it.isNotBlank() },
                    caption = content.caption?.text?.takeIf { it.isNotBlank() },
                )
            }
            is TdApi.MessageAudio -> {
                val audio = content.audio
                ChatMedia.Audio(
                    fileId = audio.audio?.id ?: 0,
                    path = requestFile(audio.audio),
                    duration = audio.duration,
                    title = audio.title.takeIf { it.isNotBlank() },
                    performer = audio.performer.takeIf { it.isNotBlank() },
                    fileName = audio.fileName.takeIf { it.isNotBlank() },
                    caption = content.caption?.text?.takeIf { it.isNotBlank() },
                )
            }
            is TdApi.MessageDocument -> {
                val document = content.document
                ChatMedia.Document(
                    fileId = document.document?.id ?: 0,
                    path = requestFile(document.document),
                    fileName = document.fileName.takeIf { it.isNotBlank() },
                    mimeType = document.mimeType.takeIf { it.isNotBlank() },
                    size = document.document?.size ?: 0L,
                    caption = content.caption?.text?.takeIf { it.isNotBlank() },
                )
            }
            else -> null
        }
    }

    private fun messagePreview(content: TdApi.MessageContent?): String {
        return when (content) {
            is TdApi.MessageText -> content.text.text
            is TdApi.MessagePhoto -> content.caption?.text?.takeIf { it.isNotBlank() }
                ?: appContext.getString(R.string.preview_photo)
            is TdApi.MessageVideo -> content.caption?.text?.takeIf { it.isNotBlank() }
                ?: appContext.getString(R.string.preview_video)
            is TdApi.MessageAnimation -> content.caption?.text?.takeIf { it.isNotBlank() }
                ?: appContext.getString(R.string.preview_gif)
            is TdApi.MessageDocument -> content.caption?.text?.takeIf { it.isNotBlank() }
                ?: appContext.getString(R.string.preview_file)
            is TdApi.MessageAudio -> content.caption?.text?.takeIf { it.isNotBlank() }
                ?: appContext.getString(R.string.preview_audio)
            is TdApi.MessageVoiceNote -> content.caption?.text?.takeIf { it.isNotBlank() }
                ?: appContext.getString(R.string.preview_voice)
            is TdApi.MessageVideoNote -> appContext.getString(R.string.preview_video_message)
            is TdApi.MessageSticker -> content.sticker.emoji.ifBlank {
                appContext.getString(R.string.preview_sticker)
            }
            is TdApi.MessageLocation -> appContext.getString(R.string.preview_location)
            is TdApi.MessageContact -> appContext.getString(R.string.preview_contact)
            is TdApi.MessagePoll -> content.poll.question.text.ifBlank {
                appContext.getString(R.string.preview_poll)
            }
            is TdApi.MessageCall -> appContext.getString(R.string.preview_call)
            else -> ""
        }
    }

    private fun displayName(user: TdApi.User): String {
        val fullName = listOf(user.firstName, user.lastName)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        if (fullName.isNotBlank()) {
            return fullName
        }
        return user.usernames?.activeUsernames?.firstOrNull()?.takeIf { it.isNotBlank() }
            ?: appContext.getString(R.string.app_name)
    }

    private fun toProfile(user: TdApi.User): UserProfile {
        val photoFile = user.profilePhoto?.big ?: user.profilePhoto?.small
        return UserProfile(
            displayName = displayName(user),
            username = user.usernames?.activeUsernames?.firstOrNull()?.takeIf { it.isNotBlank() },
            firstName = user.firstName,
            lastName = user.lastName,
            phoneNumber = user.phoneNumber?.takeIf { it.isNotBlank() },
            bio = _profile.value?.bio,
            photoFileId = photoFile?.id,
            photoPath = requestFile(photoFile, priority = 1),
        )
    }

    private fun codeLength(type: TdApi.AuthenticationCodeType?): Int {
        return when (type) {
            is TdApi.AuthenticationCodeTypeSms -> type.length
            is TdApi.AuthenticationCodeTypeCall -> type.length
            is TdApi.AuthenticationCodeTypeFlashCall -> type.pattern.length
            is TdApi.AuthenticationCodeTypeMissedCall -> type.length
            is TdApi.AuthenticationCodeTypeFragment -> type.length
            is TdApi.AuthenticationCodeTypeFirebaseAndroid -> type.length
            else -> 5
        }
    }

    private fun formatTime(seconds: Int): String {
        if (seconds <= 0) {
            return ""
        }
        val date = Date(seconds * 1000L)
        val now = Calendar.getInstance()
        val then = Calendar.getInstance().apply { time = date }
        return when {
            now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
                now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR) ->
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
            now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
                now.get(Calendar.DAY_OF_YEAR) - then.get(Calendar.DAY_OF_YEAR) == 1 ->
                appContext.getString(R.string.time_yesterday)
            else -> SimpleDateFormat("dd/MM/yy", Locale.getDefault()).format(date)
        }
    }

    private fun mapError(error: TdApi.Error): String {
        val message = error.message
        return when {
            message.startsWith("PHONE_NUMBER_INVALID") ->
                appContext.getString(R.string.login_phone_invalid)
            message.startsWith("PHONE_CODE_INVALID") ->
                appContext.getString(R.string.login_code_invalid)
            message.startsWith("PHONE_CODE_EXPIRED") ->
                appContext.getString(R.string.login_code_expired)
            message.startsWith("PASSWORD_HASH_INVALID") ->
                appContext.getString(R.string.login_2fa_password_invalid)
            message.startsWith("FLOOD_WAIT_") -> {
                val seconds = message.removePrefix("FLOOD_WAIT_").toIntOrNull() ?: 0
                appContext.getString(R.string.login_flood_wait, formatWait(seconds))
            }
            message.startsWith("USERNAME_INVALID") ->
                appContext.getString(R.string.settings_username_invalid)
            message.startsWith("USERNAME_OCCUPIED") ->
                appContext.getString(R.string.settings_username_occupied)
            else -> message
        }
    }

    private fun finishSettingsError(error: TdApi.Error) {
        _settingsBusy.value = false
        if (error.message.endsWith("_NOT_MODIFIED")) {
            _settingsMessage.value = appContext.getString(R.string.profile_saved)
        } else {
            _settingsError.value = mapError(error)
        }
    }

    private fun formatWait(seconds: Int): String {
        return if (seconds >= 60) {
            String.format(Locale.getDefault(), "%d:%02d", seconds / 60, seconds % 60)
        } else {
            "${seconds}s"
        }
    }

    private fun <T : TdApi.Object> send(
        function: TdApi.Function<T>,
        onError: (TdApi.Error) -> Unit = { error -> _authError.value = mapError(error) },
        onResult: (T) -> Unit = {},
    ) {
        val activeClient = client
        if (activeClient == null) {
            _authError.value = appContext.getString(R.string.login_unsupported)
            return
        }
        activeClient.send(
            function,
            { result ->
                scope.launch {
                    if (result is TdApi.Error) {
                        onError(result)
                    } else {
                        @Suppress("UNCHECKED_CAST")
                        onResult(result as T)
                    }
                }
            },
            { exception ->
                scope.launch {
                    _authError.value = exception.message ?: appContext.getString(R.string.login_unsupported)
                }
            },
        )
    }

    companion object {
        @Volatile
        private var instance: TdlibService? = null

        fun get(context: Context): TdlibService {
            return instance ?: synchronized(this) {
                instance ?: TdlibService(context).also { instance = it }
            }
        }
    }
}
