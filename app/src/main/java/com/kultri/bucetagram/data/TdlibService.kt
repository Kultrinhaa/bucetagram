package com.kultri.bucetagram.data

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.kultri.bucetagram.BuildConfig
import com.kultri.bucetagram.Constants
import com.kultri.bucetagram.R
import com.kultri.bucetagram.model.ActiveSession
import com.kultri.bucetagram.model.AuthState
import com.kultri.bucetagram.model.BotButton
import com.kultri.bucetagram.model.BotButtonKind
import com.kultri.bucetagram.model.ChatFolderSummary
import com.kultri.bucetagram.model.ChatLinkPreview
import com.kultri.bucetagram.model.ChatMedia
import com.kultri.bucetagram.model.ChatMediaKind
import com.kultri.bucetagram.model.ChatMessage
import com.kultri.bucetagram.model.ChatPoll
import com.kultri.bucetagram.model.ChatPollOption
import com.kultri.bucetagram.model.ChatPermissionsState
import com.kultri.bucetagram.model.ChatTextEntity
import com.kultri.bucetagram.model.ChatTextStyle
import com.kultri.bucetagram.model.ChatProfile
import com.kultri.bucetagram.model.ChatProfileMember
import com.kultri.bucetagram.model.ChatSearchFilter
import com.kultri.bucetagram.model.ChatSummary
import com.kultri.bucetagram.model.DeepLinkResult
import com.kultri.bucetagram.model.ConnectionStatus
import com.kultri.bucetagram.model.ContactsState
import com.kultri.bucetagram.model.CopyFormat
import com.kultri.bucetagram.model.EmojiCategoryItem
import com.kultri.bucetagram.model.ForumTopicSummary
import com.kultri.bucetagram.model.GlobalChatResult
import com.kultri.bucetagram.model.GlobalContactResult
import com.kultri.bucetagram.model.GlobalMessageResult
import com.kultri.bucetagram.model.GlobalSearchState
import com.kultri.bucetagram.model.InviteLinkPreview
import com.kultri.bucetagram.model.MessageHistoryState
import com.kultri.bucetagram.model.MessageReaction
import com.kultri.bucetagram.model.MessageSendState
import com.kultri.bucetagram.model.MessageUpload
import com.kultri.bucetagram.model.PrivacyAudience
import com.kultri.bucetagram.model.ProxyDraft
import com.kultri.bucetagram.model.ProxyEntry
import com.kultri.bucetagram.model.ProxyKind
import com.kultri.bucetagram.model.PrivacySetting
import com.kultri.bucetagram.model.ReplyTarget
import com.kultri.bucetagram.model.SavedAnimationItem
import com.kultri.bucetagram.model.StickerPackItem
import com.kultri.bucetagram.model.StickerPackKind
import com.kultri.bucetagram.model.StickerPackDetails
import com.kultri.bucetagram.model.StickerPickerItem
import com.kultri.bucetagram.model.StorageInfo
import com.kultri.bucetagram.model.TwoStepState
import com.kultri.bucetagram.model.UserProfile
import com.kultri.bucetagram.model.mergeRefreshedHistory
import com.kultri.bucetagram.model.messageUploadState
import com.kultri.bucetagram.notifications.AppVisibility
import com.kultri.bucetagram.notifications.NotificationCenter
import com.kultri.bucetagram.notifications.NotificationSyncService
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.drinkless.tdlib.Client
import org.drinkless.tdlib.TdApi
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

private const val MESSAGE_PAGE_SIZE = 50
private const val MESSAGE_SEARCH_LIMIT = 100
private const val EXPORT_PAGE_SIZE = 100
private const val EXPORT_MAX_MESSAGES = 5000
private const val EXPORT_KEEP_FILES = 5
private const val MEMBER_PAGE_SIZE = 30
private const val MEMBER_SEARCH_LIMIT = 50
private const val JOIN_REQUEST_SENT_WINDOW_MS = 2 * 60 * 1000L
private const val RECENT_STICKER_PACK_ID = -1L
private const val FAVORITE_STICKER_PACK_ID = -2L
private const val STICKER_SEARCH_LIMIT = 60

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

    private val mainHandler = Handler(Looper.getMainLooper())
    private val chatCache = mutableMapOf<Long, TdApi.Chat>()
    private val chatTitles = mutableMapOf<Long, String>()
    private val chatUsernames = mutableMapOf<Long, String>()
    private val chatIsChannel = mutableMapOf<Long, Boolean>()
    private val chatIsForum = mutableMapOf<Long, Boolean>()
    private val chatIsMember = mutableMapOf<Long, Boolean>()
    private val chatJoinByRequest = mutableMapOf<Long, Boolean>()
    private val pendingJoinRequests =
        AppPreferences(context).pendingJoinRequests().toMutableMap()
    private val chatCanSendMessages = mutableMapOf<Long, Boolean>()
    private val supergroupChatIds = mutableMapOf<Long, Long>()
    private val basicGroupChatIds = mutableMapOf<Long, Long>()
    private val chatLinkedChatIds = mutableMapOf<Long, Long>()
    private val userCache = mutableMapOf<Long, TdApi.User>()
    private val userNames = mutableMapOf<Long, String>()
    private val userStatuses = mutableMapOf<Long, TdApi.UserStatus>()
    private val lastTypingSentAt = mutableMapOf<Long, Long>()
    private val chatActionJobs = mutableMapOf<Long, Job>()
    private val loadedMessageChats = mutableSetOf<Long>()
    private val refreshingHistoryChats = mutableSetOf<Long>()
    private val filePaths = mutableMapOf<Int, String>()
    private val downloadingFiles = mutableSetOf<Int>()
    private val uploadFileIds = mutableSetOf<Int>()
    private val exportingChatIds = mutableSetOf<Long>()
    private val downloadCallbacks = mutableMapOf<Int, MutableList<(String?) -> Unit>>()
    private var stickerPacksCache: List<StickerPackItem>? = null
    private val stickerPackItemsCache = mutableMapOf<Long, List<StickerPickerItem>>()
    private var savedAnimationsCache: List<SavedAnimationItem>? = null
    private var emojiCategoriesCache: List<EmojiCategoryItem>? = null
    private val userPhotoIds = mutableMapOf<Long, Int>()
    private val userPhotoPaths = mutableMapOf<Long, String>()
    private val groupMemberCounts = mutableMapOf<Long, Int>()
    private val loadedChatDetails = mutableSetOf<Long>()
    private val loadingProfiles = mutableSetOf<Long>()
    private var searchJob: Job? = null
    @Volatile
    private var chatSearchRequestId = 0L
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            updateNetworkType()
        }

        override fun onLost(network: Network) {
            updateNetworkType()
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities,
        ) {
            updateNetworkType()
        }
    }

    private val _authState = MutableStateFlow<AuthState>(AuthState.Starting)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _profile = MutableStateFlow<UserProfile?>(null)
    val profile: StateFlow<UserProfile?> = _profile.asStateFlow()

    private val _chats = MutableStateFlow<List<ChatSummary>>(emptyList())
    val chats: StateFlow<List<ChatSummary>> = _chats.asStateFlow()

    private val _chatSummaries = MutableStateFlow<Map<Long, ChatSummary>>(emptyMap())

    fun chatSummaryUpdates(chatId: Long): Flow<ChatSummary> {
        return _chatSummaries.mapNotNull { it[chatId] }.distinctUntilChanged()
    }

    private val _archivedChats = MutableStateFlow<List<ChatSummary>>(emptyList())
    val archivedChats: StateFlow<List<ChatSummary>> = _archivedChats.asStateFlow()

    private val _chatFolders = MutableStateFlow<List<ChatFolderSummary>>(emptyList())
    val chatFolders: StateFlow<List<ChatFolderSummary>> = _chatFolders.asStateFlow()

    private val _mainChatListPosition = MutableStateFlow(0)
    val mainChatListPosition: StateFlow<Int> = _mainChatListPosition.asStateFlow()

    private val _folderChats = MutableStateFlow<Map<Int, List<ChatSummary>>>(emptyMap())
    val folderChats: StateFlow<Map<Int, List<ChatSummary>>> = _folderChats.asStateFlow()

    private val folderUnreadCounts = mutableMapOf<Int, Int>()
    private val loadedFolderChats = mutableSetOf<Int>()
    private val loadingFolderChats = mutableSetOf<Int>()
    private val pendingMarkReadFolders = mutableSetOf<Int>()

    private val _archivedLoading = MutableStateFlow(false)
    val archivedLoading: StateFlow<Boolean> = _archivedLoading.asStateFlow()

    private val _globalSearch = MutableStateFlow(GlobalSearchState())
    val globalSearch: StateFlow<GlobalSearchState> = _globalSearch.asStateFlow()

    private val _contacts = MutableStateFlow(ContactsState())
    val contacts: StateFlow<ContactsState> = _contacts.asStateFlow()

    private val _blockedUsers = MutableStateFlow<List<GlobalContactResult>>(emptyList())
    val blockedUsers: StateFlow<List<GlobalContactResult>> = _blockedUsers.asStateFlow()

    private val _blockedUsersLoading = MutableStateFlow(false)
    val blockedUsersLoading: StateFlow<Boolean> = _blockedUsersLoading.asStateFlow()
    private var blockedUsersLoaded = false

    private val _chatProfiles = MutableStateFlow<Map<Long, ChatProfile>>(emptyMap())
    val chatProfiles: StateFlow<Map<Long, ChatProfile>> = _chatProfiles.asStateFlow()

    private val _forumTopics = MutableStateFlow<Map<Long, List<ForumTopicSummary>>>(emptyMap())
    val forumTopics: StateFlow<Map<Long, List<ForumTopicSummary>>> = _forumTopics.asStateFlow()

    private val _messages = MutableStateFlow<Map<Long, List<ChatMessage>>>(emptyMap())
    val messages: StateFlow<Map<Long, List<ChatMessage>>> = _messages.asStateFlow()

    private val _typingStates = MutableStateFlow<Map<Long, String>>(emptyMap())
    val typingStates: StateFlow<Map<Long, String>> = _typingStates.asStateFlow()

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

    private val _proxies = MutableStateFlow<List<ProxyEntry>>(emptyList())
    val proxies: StateFlow<List<ProxyEntry>> = _proxies.asStateFlow()

    private val _proxiesLoading = MutableStateFlow(false)
    val proxiesLoading: StateFlow<Boolean> = _proxiesLoading.asStateFlow()

    private val _tdlibVersion = MutableStateFlow("")
    val tdlibVersion: StateFlow<String> = _tdlibVersion.asStateFlow()

    private val _twoStepEnabled = MutableStateFlow<Boolean?>(null)
    val twoStepEnabled: StateFlow<Boolean?> = _twoStepEnabled.asStateFlow()

    private val _twoStepState = MutableStateFlow<TwoStepState?>(null)
    val twoStepState: StateFlow<TwoStepState?> = _twoStepState.asStateFlow()

    private val _privacyRules =
        MutableStateFlow<Map<PrivacySetting, PrivacyAudience>>(emptyMap())
    val privacyRules: StateFlow<Map<PrivacySetting, PrivacyAudience>> =
        _privacyRules.asStateFlow()

    private val _privacyLoading = MutableStateFlow(false)
    val privacyLoading: StateFlow<Boolean> = _privacyLoading.asStateFlow()

    private val _privacyUpdating = MutableStateFlow<PrivacySetting?>(null)
    val privacyUpdating: StateFlow<PrivacySetting?> = _privacyUpdating.asStateFlow()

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
        connectivityManager?.registerDefaultNetworkCallback(networkCallback)
        scope.launch {
            startClient()
            for (update in updateChannel) {
                handleUpdate(update)
            }
        }
    }

    fun refreshNetwork() {
        if (client == null || connectivityManager == null) {
            return
        }
        send(TdApi.SetNetworkType(TdApi.NetworkTypeNone()), onError = {})
        updateNetworkType()
    }

    private fun updateNetworkType() {
        if (client == null) {
            return
        }
        val manager = connectivityManager ?: return
        val network = manager.activeNetwork
        val capabilities = network?.let(manager::getNetworkCapabilities)
        val type = when {
            network == null || capabilities == null -> TdApi.NetworkTypeNone()
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ->
                TdApi.NetworkTypeWiFi()
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ->
                TdApi.NetworkTypeMobile()
            else -> TdApi.NetworkTypeOther()
        }
        send(TdApi.SetNetworkType(type), onError = {})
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
        if (client != null) {
            updateNetworkType()
            if (!BuildConfig.DEBUG) {
                send(TdApi.SetLogVerbosityLevel(0), onError = {})
            }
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

    fun requestQrLogin() {
        scope.launch {
            _authError.value = null
            send(TdApi.RequestQrCodeAuthentication(longArrayOf()))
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

    fun cancelQrLogin() {
        logout()
    }

    fun logout() {
        scope.launch {
            if (loggingOut) {
                return@launch
            }
            if (client == null) {
                _authError.value = appContext.getString(R.string.login_unsupported)
                return@launch
            }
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
            markChatRead(chatId)
            val firstLoad = loadedMessageChats.add(chatId)
            if (!refreshingHistoryChats.add(chatId)) {
                return@launch
            }
            updateHistoryState(chatId) { it.copy(isLoading = true) }
            send(
                TdApi.GetChatHistory(chatId, 0, 0, MESSAGE_PAGE_SIZE, false),
                onError = {
                    refreshingHistoryChats.remove(chatId)
                    if (firstLoad) {
                        loadedMessageChats.remove(chatId)
                    }
                    updateHistoryState(chatId) { it.copy(isLoading = false) }
                },
            ) { result ->
                refreshingHistoryChats.remove(chatId)
                val loaded = result.messages.map(::toChatMessage).reversed()
                _messages.update { allMessages ->
                    val existing = allMessages[chatId].orEmpty()
                    allMessages + (chatId to mergeRefreshedHistory(existing, loaded))
                }
                updateHistoryState(chatId) {
                    it.copy(
                        isLoading = false,
                        hasMore = when {
                            firstLoad -> loaded.isNotEmpty()
                            loaded.isEmpty() -> false
                            else -> it.hasMore
                        },
                    )
                }
                loaded.mapNotNull { it.senderId }.distinct().forEach(::requestUserName)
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

    fun exportChat(
        chat: ChatSummary,
        onResult: (File) -> Unit,
        onError: (String) -> Unit,
    ) {
        scope.launch {
            if (!exportingChatIds.add(chat.id)) {
                return@launch
            }
            try {
                val rawMessages = fetchExportMessages(chat.id)
                if (rawMessages.isEmpty()) {
                    mainHandler.post {
                        onError(appContext.getString(R.string.chat_export_empty))
                    }
                    return@launch
                }
                val senderIds = rawMessages
                    .mapNotNull { message ->
                        (message.senderId as? TdApi.MessageSenderUser)?.userId
                    }
                    .filter { it != currentUserId }
                    .distinct()
                senderIds.chunked(16).forEach { chunk ->
                    coroutineScope {
                        chunk.map { userId ->
                            async { resolveUserNameForExport(userId) }
                        }.awaitAll()
                    }
                }
                val messages = rawMessages
                    .map(::toChatMessage)
                    .sortedBy { it.id }
                val currentUserName = _profile.value?.displayName.orEmpty()
                val body = withContext(Dispatchers.Default) {
                    MessageCopyFormatter.format(
                        context = appContext,
                        messages = messages,
                        format = CopyFormat.Timeline,
                        customTemplate = "",
                        currentUserName = currentUserName,
                        chatTitle = chat.title,
                        allChatMessages = messages,
                    )
                }
                if (body.isBlank()) {
                    mainHandler.post {
                        onError(appContext.getString(R.string.chat_export_empty))
                    }
                    return@launch
                }
                val now = Date()
                val header = appContext.getString(
                    R.string.chat_export_header,
                    chat.title,
                    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(now),
                )
                val file = withContext(Dispatchers.IO) {
                    val dir = File(appContext.filesDir, "exports").apply { mkdirs() }
                    val safeTitle = chat.title
                        .replace(Regex("[^A-Za-z0-9._-]+"), "_")
                        .trim('_')
                        .ifBlank { "chat" }
                        .take(48)
                    val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(now)
                    val target = File(dir, "${safeTitle}_$stamp.txt")
                    target.writeText(header + "\n\n" + body + "\n")
                    dir.listFiles()
                        ?.sortedByDescending { it.lastModified() }
                        ?.drop(EXPORT_KEEP_FILES)
                        ?.forEach { old -> old.delete() }
                    target
                }
                mainHandler.post { onResult(file) }
            } catch (error: Exception) {
                mainHandler.post {
                    onError(
                        error.message?.takeIf { it.isNotBlank() }
                            ?: appContext.getString(R.string.chat_export_failed),
                    )
                }
            } finally {
                exportingChatIds.remove(chat.id)
            }
        }
    }

    private suspend fun fetchExportMessages(chatId: Long): List<TdApi.Message> {
        val collected = mutableListOf<TdApi.Message>()
        val seenIds = mutableSetOf<Long>()
        var fromMessageId = 0L
        while (collected.size < EXPORT_MAX_MESSAGES) {
            val page = sendForExport(
                TdApi.GetChatHistory(
                    chatId,
                    fromMessageId,
                    0,
                    EXPORT_PAGE_SIZE,
                    false,
                ),
            ) ?: break
            val pageMessages = page.messages.toList()
            if (pageMessages.isEmpty()) {
                break
            }
            var added = 0
            for (message in pageMessages) {
                if (seenIds.add(message.id)) {
                    collected.add(message)
                    added += 1
                    if (collected.size >= EXPORT_MAX_MESSAGES) {
                        break
                    }
                }
            }
            val nextFromMessageId = pageMessages.last().id
            if (added == 0 || nextFromMessageId == fromMessageId) {
                break
            }
            fromMessageId = nextFromMessageId
        }
        return collected
    }

    private suspend fun resolveUserNameForExport(userId: Long) {
        userNames[userId]?.takeIf { it.isNotBlank() }?.let { return }
        userCache[userId]?.let { user ->
            userNames[userId] = displayName(user)
            return
        }
        val user = sendForExport(TdApi.GetUser(userId)) ?: return
        cacheUserName(user)
    }

    private suspend fun <T : TdApi.Object> sendForExport(
        function: TdApi.Function<T>,
    ): T? {
        val activeClient = client ?: return null
        val deferred = CompletableDeferred<TdApi.Object?>()
        activeClient.send(
            function,
            { result ->
                if (!deferred.isCompleted) {
                    deferred.complete(result)
                }
            },
            { exception ->
                if (!deferred.isCompleted) {
                    deferred.complete(
                        TdApi.Error(500, exception.message.orEmpty()),
                    )
                }
            },
        )
        val result = withTimeoutOrNull(20_000L) { deferred.await() }
        if (result == null || result is TdApi.Error) {
            return null
        }
        @Suppress("UNCHECKED_CAST")
        return result as? T
    }

    fun searchChatMessages(
        chatId: Long,
        query: String,
        filter: ChatSearchFilter = ChatSearchFilter.All,
        onResult: (List<ChatMessage>) -> Unit,
    ) {
        val trimmed = query.trim()
        val requestId = ++chatSearchRequestId
        if (trimmed.isEmpty() && filter == ChatSearchFilter.All) {
            mainHandler.post { onResult(emptyList()) }
            return
        }
        scope.launch {
            send(
                TdApi.SearchChatMessages(
                    chatId,
                    null,
                    trimmed,
                    null,
                    0L,
                    0,
                    MESSAGE_SEARCH_LIMIT,
                    filter.toTdlib(),
                ),
                onError = {
                    mainHandler.post {
                        if (requestId == chatSearchRequestId) {
                            onResult(emptyList())
                        }
                    }
                },
            ) { result ->
                val found = result.messages.map(::toChatMessage)
                found.mapNotNull { it.senderId }.distinct().forEach(::requestUserName)
                mainHandler.post {
                    if (requestId == chatSearchRequestId) {
                        onResult(found)
                    }
                }
            }
        }
    }

    fun openMessageThread(
        chatId: Long,
        messageId: Long,
        onResult: (Long, Long) -> Unit,
        onError: (String) -> Unit = {},
    ) {
        scope.launch {
            send(
                TdApi.GetMessageThread(chatId, messageId),
                onError = { error -> mainHandler.post { onError(mapError(error)) } },
            ) { thread ->
                mainHandler.post { onResult(thread.chatId, thread.messageThreadId) }
            }
        }
    }

    fun loadMessagesAround(
        chatId: Long,
        messageId: Long,
        onLoaded: (Boolean) -> Unit = {},
    ) {
        scope.launch {
            send(
                TdApi.GetChatHistory(
                    chatId,
                    messageId,
                    -MESSAGE_PAGE_SIZE / 2,
                    MESSAGE_PAGE_SIZE,
                    false,
                ),
                onError = {
                    mainHandler.post { onLoaded(false) }
                },
            ) { result ->
                val around = result.messages.map(::toChatMessage)
                if (around.isNotEmpty()) {
                    _messages.update { allMessages ->
                        val existing = allMessages[chatId].orEmpty()
                        allMessages + (
                            chatId to (existing + around)
                                .distinctBy { it.id }
                                .sortedBy { it.id }
                        )
                    }
                    around.mapNotNull { it.senderId }.distinct().forEach(::requestUserName)
                    updateHistoryState(chatId) { it.copy(hasMore = true) }
                }
                mainHandler.post { onLoaded(around.isNotEmpty()) }
            }
        }
    }

    private fun applyChatPosition(chat: TdApi.Chat, position: TdApi.ChatPosition) {
        val positions = chat.positions?.toMutableList() ?: mutableListOf()
        val index = positions.indexOfFirst { sameChatList(it.list, position.list) }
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

    private fun sameChatList(first: TdApi.ChatList?, second: TdApi.ChatList?): Boolean {
        return when {
            first is TdApi.ChatListMain && second is TdApi.ChatListMain -> true
            first is TdApi.ChatListArchive && second is TdApi.ChatListArchive -> true
            first is TdApi.ChatListFolder && second is TdApi.ChatListFolder ->
                first.chatFolderId == second.chatFolderId
            else -> false
        }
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
        refreshingHistoryChats.remove(chatId)
        loadedChatDetails.remove(chatId)
        if (pendingJoinRequests.remove(chatId) != null) {
            persistPendingJoinRequests()
        }
        _chatSummaries.update { it - chatId }
        _chats.update { chats -> chats.filterNot { it.id == chatId } }
        _archivedChats.update { chats -> chats.filterNot { it.id == chatId } }
        _folderChats.update { folders ->
            folders.mapValues { (_, chats) -> chats.filterNot { it.id == chatId } }
        }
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

    fun loadDraft(chatId: Long, onResult: (String) -> Unit) {
        scope.launch {
            send(
                TdApi.GetChat(chatId),
                onError = { mainHandler.post { onResult("") } },
            ) { chat ->
                val draft = chat.draftMessage
                val content = draft?.content as? TdApi.DraftMessageContentText
                mainHandler.post { onResult(content?.text?.text.orEmpty()) }
            }
        }
    }

    fun loadScheduledMessages(chatId: Long, onResult: (List<ChatMessage>) -> Unit) {
        scope.launch {
            send(
                TdApi.GetChatScheduledMessages(chatId),
                onError = { mainHandler.post { onResult(emptyList()) } },
            ) { result ->
                val scheduled = result.messages.orEmpty().map(::toChatMessage)
                mainHandler.post { onResult(scheduled) }
            }
        }
    }

    fun saveDraft(chatId: Long, text: String) {
        scope.launch {
            val draft = if (text.isBlank()) {
                null
            } else {
                TdApi.DraftMessage(
                    null,
                    0,
                    TdApi.DraftMessageContentText(
                        TdApi.FormattedText(text, emptyArray()),
                        null,
                    ),
                    0L,
                    null,
                )
            }
            send(
                TdApi.SetChatDraftMessage(chatId, null, draft),
                onError = {},
            )
        }
    }

    fun editMessageCaption(message: ChatMessage, caption: String) {
        scope.launch {
            send(
                TdApi.EditMessageCaption(
                    message.chatId,
                    message.id,
                    null,
                    MessageMarkup.parse(caption.trim()),
                    false,
                ),
            )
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
                        MessageMarkup.parse(trimmed),
                        null,
                        true,
                    ),
                ),
            )
        }
    }

    fun loadPinnedMessage(chatId: Long, onResult: (ChatMessage?) -> Unit) {
        scope.launch {
            send(
                TdApi.GetChatPinnedMessage(chatId),
                onError = { mainHandler.post { onResult(null) } },
            ) { message ->
                val pinned = if (message.id == 0L) null else toChatMessage(message)
                mainHandler.post { onResult(pinned) }
            }
        }
    }

    fun getMessageLink(message: ChatMessage, onResult: (String?) -> Unit) {
        scope.launch {
            send(
                TdApi.GetMessageLink(message.chatId, message.id, 0, 0, "", false, false),
                onError = { mainHandler.post { onResult(null) } },
            ) { link ->
                mainHandler.post { onResult(link.link) }
            }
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

    fun loadAvailableReactions(
        message: ChatMessage,
        onResult: (List<String>) -> Unit,
    ) {
        scope.launch {
            send(
                TdApi.GetMessageAvailableReactions(message.chatId, message.id, 16),
                onError = { mainHandler.post { onResult(emptyList()) } },
            ) { reactions ->
                val emojis = buildList {
                    addAll(reactions.recentReactions.orEmpty().mapNotNull { it.reactionEmoji() })
                    addAll(reactions.topReactions.orEmpty().mapNotNull { it.reactionEmoji() })
                    addAll(reactions.popularReactions.orEmpty().mapNotNull { it.reactionEmoji() })
                }.distinct()
                mainHandler.post { onResult(emojis) }
            }
        }
    }

    private fun TdApi.AvailableReaction.reactionEmoji(): String? {
        return (type as? TdApi.ReactionTypeEmoji)?.emoji
    }

    fun toggleMessageReaction(message: ChatMessage, reaction: MessageReaction) {
        scope.launch {
            val type = reaction.customEmojiId
                ?.let { TdApi.ReactionTypeCustomEmoji(it) }
                ?: TdApi.ReactionTypeEmoji(reaction.emoji)
            if (reaction.isChosen) {
                send(
                    TdApi.RemoveMessageReaction(message.chatId, message.id, type),
                    onError = {},
                )
            } else {
                send(
                    TdApi.AddMessageReaction(message.chatId, message.id, type, false, true),
                    onError = {},
                )
            }
        }
    }

    fun setChatPinned(chat: ChatSummary, pinned: Boolean, folderId: Int? = null) {
        scope.launch {
            val chatList = folderId?.let { TdApi.ChatListFolder(it) } ?: TdApi.ChatListMain()
            send(
                TdApi.ToggleChatIsPinned(chatList, chat.id, pinned),
            )
        }
    }

    fun markChatRead(chatId: Long) {
        val cached = chatCache[chatId]
        if (cached != null) {
            markChatRead(toChatSummary(cached))
            return
        }
        scope.launch {
            send(TdApi.GetChat(chatId), onError = {}) { chat ->
                updateChat(chat)
                markChatRead(toChatSummary(chat))
            }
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

    fun joinChat(
        chatId: Long,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        val isChannel = isChannelChat(chatId)
        val failedRes = if (isChannel) {
            R.string.chat_channel_join_failed
        } else {
            R.string.chat_group_join_failed
        }
        send(
            TdApi.JoinChat(chatId),
            onError = { error ->
                if (error.message.startsWith("USER_ALREADY_PARTICIPANT")) {
                    clearPendingJoinRequest(chatId)
                    refreshChatState(chatId) {
                        mainHandler.post(onSuccess)
                    }
                } else if (error.message.startsWith("INVITE_REQUEST_DECLINED")) {
                    clearPendingJoinRequest(chatId)
                    mainHandler.post {
                        onError(appContext.getString(R.string.chat_join_request_declined))
                    }
                } else {
                    mainHandler.post { onError(mapError(error)) }
                }
            },
        ) { result ->
            when (result) {
                is TdApi.ChatJoinResultSuccess -> {
                    clearPendingJoinRequest(chatId)
                    refreshChatState(chatId) {
                        mainHandler.post(onSuccess)
                    }
                }
                is TdApi.ChatJoinResultRequestSent -> {
                    rememberPendingJoinRequest(chatId)
                    mainHandler.post(onSuccess)
                }
                is TdApi.ChatJoinResultDeclined -> {
                    clearPendingJoinRequest(chatId)
                    mainHandler.post {
                        onError(appContext.getString(R.string.chat_join_request_declined))
                    }
                }
                is TdApi.ChatJoinResultGuardBotApprovalRequired -> mainHandler.post {
                    onError(
                        appContext.getString(
                            if (isChannel) {
                                R.string.chat_channel_join_guard_required
                            } else {
                                R.string.chat_group_join_guard_required
                            },
                        ),
                    )
                }
                else -> mainHandler.post {
                    onError(appContext.getString(failedRes))
                }
            }
        }
    }

    private fun rememberPendingJoinRequest(chatId: Long) {
        pendingJoinRequests[chatId] = System.currentTimeMillis()
        persistPendingJoinRequests()
        chatCache[chatId]?.let { upsertChat(toChatSummary(it)) }
    }

    private fun clearPendingJoinRequest(chatId: Long) {
        if (pendingJoinRequests.remove(chatId) != null) {
            persistPendingJoinRequests()
        }
        chatCache[chatId]?.let { upsertChat(toChatSummary(it)) }
    }

    private fun persistPendingJoinRequests() {
        AppPreferences(appContext).setPendingJoinRequests(pendingJoinRequests)
    }

    private fun isJoinRequestPending(chatId: Long): Boolean {
        val sentAt = pendingJoinRequests[chatId] ?: return false
        if (System.currentTimeMillis() - sentAt > JOIN_REQUEST_SENT_WINDOW_MS) {
            pendingJoinRequests.remove(chatId)
            persistPendingJoinRequests()
            return false
        }
        return true
    }

    private fun isChannelChat(chatId: Long): Boolean {
        return (chatCache[chatId]?.type as? TdApi.ChatTypeSupergroup)?.isChannel == true
    }

    private fun refreshChatState(chatId: Long, onDone: () -> Unit = {}) {
        send(
            TdApi.GetChat(chatId),
            onError = { onDone() },
        ) { chat ->
            updateChat(chat)
            when (val type = chat.type) {
                is TdApi.ChatTypeSupergroup -> send(
                    TdApi.GetSupergroup(type.supergroupId),
                    onError = { onDone() },
                ) { supergroup ->
                    applySupergroupState(chatId, supergroup)
                    chatCache[chatId]?.let { upsertChat(toChatSummary(it)) }
                    onDone()
                }
                is TdApi.ChatTypeBasicGroup -> send(
                    TdApi.GetBasicGroup(type.basicGroupId),
                    onError = { onDone() },
                ) { group ->
                    groupMemberCounts[chatId] = group.memberCount
                    applyCurrentUserStatus(chatId, group.status, basicGroup = true)
                    chatCache[chatId]?.let { upsertChat(toChatSummary(it)) }
                    onDone()
                }
                else -> onDone()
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

    fun setChatMuted(
        chatId: Long,
        muteForSeconds: Int,
        onError: (String) -> Unit = {},
    ) {
        val chat = chatCache[chatId] ?: return
        val current = chat.notificationSettings ?: return
        val updated = TdApi.ChatNotificationSettings(
            false,
            muteForSeconds,
            current.useDefaultSound,
            current.soundId,
            current.useDefaultShowPreview,
            current.showPreview,
            current.useDefaultMuteStories,
            current.muteStories,
            current.useDefaultStorySound,
            current.storySoundId,
            current.useDefaultShowStoryPoster,
            current.showStoryPoster,
            current.useDefaultDisablePinnedMessageNotifications,
            current.disablePinnedMessageNotifications,
            current.useDefaultDisableMentionNotifications,
            current.disableMentionNotifications,
        )
        chat.notificationSettings = updated
        upsertChat(toChatSummary(chat))
        scope.launch {
            send(
                TdApi.SetChatNotificationSettings(chatId, updated),
                onError = { error -> mainHandler.post { onError(mapError(error)) } },
            )
        }
    }

    fun setChatNotificationPreview(
        chatId: Long,
        showPreview: Boolean,
        onError: (String) -> Unit = {},
    ) {
        val chat = chatCache[chatId] ?: return
        val current = chat.notificationSettings ?: return
        val updated = TdApi.ChatNotificationSettings(
            current.useDefaultMuteFor,
            current.muteFor,
            current.useDefaultSound,
            current.soundId,
            false,
            showPreview,
            current.useDefaultMuteStories,
            current.muteStories,
            current.useDefaultStorySound,
            current.storySoundId,
            current.useDefaultShowStoryPoster,
            current.showStoryPoster,
            current.useDefaultDisablePinnedMessageNotifications,
            current.disablePinnedMessageNotifications,
            current.useDefaultDisableMentionNotifications,
            current.disableMentionNotifications,
        )
        chat.notificationSettings = updated
        upsertChat(toChatSummary(chat))
        scope.launch {
            send(
                TdApi.SetChatNotificationSettings(chatId, updated),
                onError = { error -> mainHandler.post { onError(mapError(error)) } },
            )
        }
    }

    fun loadBlockedUsers(force: Boolean = false, onError: (String) -> Unit = {}) {
        if (_blockedUsersLoading.value || (blockedUsersLoaded && !force)) {
            return
        }
        _blockedUsersLoading.value = true
        send(
            TdApi.GetBlockedMessageSenders(TdApi.BlockListMain(), 0, 100),
            onError = { error ->
                _blockedUsersLoading.value = false
                mainHandler.post { onError(mapError(error)) }
            },
        ) { senders ->
            val userIds = senders.senders.orEmpty()
                .mapNotNull { (it as? TdApi.MessageSenderUser)?.userId }
            if (userIds.isEmpty()) {
                _blockedUsers.value = emptyList()
                _blockedUsersLoading.value = false
                blockedUsersLoaded = true
                return@send
            }
            val collected = mutableListOf<GlobalContactResult>()
            userIds.forEach { userId ->
                send(
                    TdApi.GetUser(userId),
                    onError = { error ->
                        _blockedUsersLoading.value = false
                        mainHandler.post { onError(mapError(error)) }
                    },
                ) { user ->
                    collected += toGlobalContact(user)
                    if (collected.size == userIds.size) {
                        _blockedUsers.value = collected.sortedBy { it.displayName.lowercase() }
                        _blockedUsersLoading.value = false
                        blockedUsersLoaded = true
                    }
                }
            }
        }
    }

    fun unblockUser(
        userId: Long,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        send(
            TdApi.SetMessageSenderBlockList(TdApi.MessageSenderUser(userId), null),
            onError = { error -> mainHandler.post { onError(mapError(error)) } },
        ) {
            _blockedUsers.update { list -> list.filterNot { it.userId == userId } }
            mainHandler.post(onSuccess)
        }
    }

    fun setChatBlocked(
        chatId: Long,
        blocked: Boolean,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit = {},
    ) {
        fun apply(chat: TdApi.Chat) {
            val userId = (chat.type as? TdApi.ChatTypePrivate)?.userId
            if (userId == null) {
                mainHandler.post { onError(appContext.getString(R.string.chat_block_failed)) }
                return
            }
            send(
                TdApi.SetMessageSenderBlockList(
                    TdApi.MessageSenderUser(userId),
                    if (blocked) TdApi.BlockListMain() else null,
                ),
                onError = { error -> mainHandler.post { onError(mapError(error)) } },
            ) {
                mainHandler.post { onSuccess() }
            }
        }

        val cached = chatCache[chatId]
        if (cached != null) {
            apply(cached)
            return
        }
        scope.launch {
            send(
                TdApi.GetChat(chatId),
                onError = { error -> mainHandler.post { onError(mapError(error)) } },
            ) { chat ->
                updateChat(chat)
                apply(chat)
            }
        }
    }

    fun findSavedMessages(onResult: (ChatSummary?) -> Unit) {
        scope.launch {
            val cached = chatCache.values.firstOrNull(::isSavedMessagesChat)
            if (cached != null) {
                mainHandler.post { onResult(toChatSummary(cached)) }
                return@launch
            }
            fun fallback() {
                send(
                    TdApi.SearchChats("Saved Messages", null, 10),
                    onError = { mainHandler.post { onResult(null) } },
                ) { result ->
                    val chatId = result.chatIds.firstOrNull()
                    if (chatId == null) {
                        mainHandler.post { onResult(null) }
                    } else {
                        send(
                            TdApi.GetChat(chatId),
                            onError = { mainHandler.post { onResult(null) } },
                        ) { chat ->
                            updateChat(chat)
                            mainHandler.post { onResult(toChatSummary(chat)) }
                        }
                    }
                }
            }
            if (currentUserId == 0L) {
                fallback()
                return@launch
            }
            send(
                TdApi.GetChat(currentUserId),
                onError = { fallback() },
            ) { chat ->
                updateChat(chat)
                if (isSavedMessagesChat(chat)) {
                    mainHandler.post { onResult(toChatSummary(chat)) }
                } else {
                    fallback()
                }
            }
        }
    }

    fun openPrivateChat(
        userId: Long,
        onError: () -> Unit = {},
        onResult: (ChatSummary) -> Unit,
    ) {
        scope.launch {
            send(
                TdApi.CreatePrivateChat(userId, false),
                onError = { mainHandler.post(onError) },
            ) { chat ->
                updateChat(chat)
                mainHandler.post { onResult(toChatSummary(chat)) }
            }
        }
    }

    fun createSecretChat(
        userId: Long,
        onSuccess: (ChatSummary) -> Unit,
        onError: (String) -> Unit,
    ) {
        send(
            TdApi.CreateNewSecretChat(userId),
            onError = { error -> mainHandler.post { onError(mapError(error)) } },
        ) { chat ->
            updateChat(chat)
            mainHandler.post { onSuccess(toChatSummary(chat)) }
        }
    }

    fun setChatMessageAutoDeleteTime(
        chatId: Long,
        seconds: Int,
        onError: (String) -> Unit = {},
        onResult: () -> Unit = {},
    ) {
        send(
            TdApi.SetChatMessageAutoDeleteTime(chatId, seconds),
            onError = { error -> mainHandler.post { onError(mapError(error)) } },
        ) {
            chatCache[chatId]?.let { chat ->
                chat.messageAutoDeleteTime = seconds
                upsertChat(toChatSummary(chat))
            }
            mainHandler.post(onResult)
        }
    }

    fun openChatById(
        chatId: Long,
        onResult: (ChatSummary) -> Unit,
        onError: () -> Unit = {},
    ) {
        val cached = chatCache[chatId]
        if (cached != null) {
            mainHandler.post { onResult(toChatSummary(cached)) }
            return
        }
        scope.launch {
            send(
                TdApi.GetChat(chatId),
                onError = { mainHandler.post(onError) },
            ) { chat ->
                updateChat(chat)
                mainHandler.post { onResult(toChatSummary(chat)) }
            }
        }
    }

    fun createBasicGroup(
        title: String,
        memberIds: LongArray,
        onSuccess: (ChatSummary) -> Unit,
        onError: (String) -> Unit,
    ) {
        send(
            TdApi.CreateNewBasicGroupChat(memberIds, title, 0),
            onError = { error -> mainHandler.post { onError(mapError(error)) } },
        ) { created ->
            send(
                TdApi.GetChat(created.chatId),
                onError = { error -> mainHandler.post { onError(mapError(error)) } },
            ) { chat ->
                updateChat(chat)
                mainHandler.post { onSuccess(toChatSummary(chat)) }
            }
        }
    }

    fun createChannel(
        title: String,
        description: String,
        onSuccess: (ChatSummary) -> Unit,
        onError: (String) -> Unit,
    ) {
        send(
            TdApi.CreateNewSupergroupChat(title, false, true, description, null, 0, false),
            onError = { error -> mainHandler.post { onError(mapError(error)) } },
        ) { chat ->
            updateChat(chat)
            mainHandler.post { onSuccess(toChatSummary(chat)) }
        }
    }

    fun loadInviteLink(chatId: Long, onResult: (String?) -> Unit) {
        send(
            TdApi.GetChat(chatId),
            onError = { mainHandler.post { onResult(null) } },
        ) { chat ->
            when (val type = chat.type) {
                is TdApi.ChatTypeBasicGroup -> send(
                    TdApi.GetBasicGroupFullInfo(type.basicGroupId),
                    onError = { mainHandler.post { onResult(null) } },
                ) { info ->
                    val link = info.inviteLink?.inviteLink?.takeIf { it.isNotBlank() }
                    mainHandler.post { onResult(link) }
                }
                is TdApi.ChatTypeSupergroup -> send(
                    TdApi.GetSupergroupFullInfo(type.supergroupId),
                    onError = { mainHandler.post { onResult(null) } },
                ) { info ->
                    val link = info.inviteLink?.inviteLink?.takeIf { it.isNotBlank() }
                    mainHandler.post { onResult(link) }
                }
                else -> mainHandler.post { onResult(null) }
            }
        }
    }

    fun addChatMembers(
        chatId: Long,
        userIds: List<Long>,
        onError: (String) -> Unit = {},
    ) {
        if (userIds.isEmpty()) {
            return
        }
        send(
            TdApi.AddChatMembers(chatId, userIds.toLongArray()),
            onError = { error -> mainHandler.post { onError(mapError(error)) } },
        )
    }

    fun setChatTitle(
        chatId: Long,
        title: String,
        onResult: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) {
            return
        }
        send(
            TdApi.SetChatTitle(chatId, trimmed),
            onError = { error -> mainHandler.post { onError(mapError(error)) } },
        ) {
            updateChatProfile(chatId) { profile -> profile.copy(title = trimmed) }
            send(TdApi.GetChat(chatId), onError = {}) { chat -> updateChat(chat) }
            mainHandler.post(onResult)
        }
    }

    fun setChatDescription(
        chatId: Long,
        description: String,
        onResult: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        val trimmed = description.trim()
        send(
            TdApi.SetChatDescription(chatId, trimmed),
            onError = { error -> mainHandler.post { onError(mapError(error)) } },
        ) {
            updateChatProfile(chatId) { profile ->
                profile.copy(description = trimmed.takeIf { it.isNotBlank() })
            }
            mainHandler.post(onResult)
        }
    }

    fun setChatPhoto(
        chatId: Long,
        uri: Uri,
        onResult: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        scope.launch {
            val file = withContext(Dispatchers.IO) {
                runCatching {
                    val directory = File(appContext.cacheDir, "chat_photos").apply { mkdirs() }
                    val output = File(directory, "chat_$chatId.jpg")
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        output.outputStream().use { target -> input.copyTo(target) }
                    }
                    output.takeIf { it.exists() && it.length() > 0L }
                }.getOrNull()
            }
            if (file == null) {
                mainHandler.post {
                    onError(appContext.getString(R.string.chat_photo_update_failed))
                }
                return@launch
            }
            send(
                TdApi.SetChatPhoto(
                    chatId,
                    TdApi.InputChatPhotoStatic(TdApi.InputFileLocal(file.absolutePath)),
                ),
                onError = { error -> mainHandler.post { onError(mapError(error)) } },
            ) {
                send(TdApi.GetChat(chatId), onError = {}) { chat -> updateChat(chat) }
                send(TdApi.GetChat(chatId), onError = {}) { chat ->
                    val photoFile = chat.photo?.big ?: chat.photo?.small
                    updateChatProfile(chatId) { profile ->
                        profile.copy(
                            photoFileId = photoFile?.id,
                            photoPath = requestFile(photoFile, priority = 8),
                        )
                    }
                }
                mainHandler.post(onResult)
            }
        }
    }

    fun setChatPermissions(
        chatId: Long,
        permissions: ChatPermissionsState,
        onResult: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        val tdPermissions = TdApi.ChatPermissions(
            permissions.canSendBasicMessages,
            permissions.canSendMedia,
            permissions.canSendMedia,
            permissions.canSendMedia,
            permissions.canSendMedia,
            permissions.canSendMedia,
            permissions.canSendMedia,
            permissions.canSendPolls,
            permissions.canSendMedia,
            permissions.canAddLinkPreviews,
            permissions.canReactToMessages,
            false,
            permissions.canChangeInfo,
            permissions.canInviteUsers,
            permissions.canPinMessages,
            permissions.canCreateTopics,
        )
        send(
            TdApi.SetChatPermissions(chatId, tdPermissions),
            onError = { error -> mainHandler.post { onError(mapError(error)) } },
        ) {
            updateChatProfile(chatId) { profile ->
                profile.copy(permissions = permissions)
            }
            send(TdApi.GetChat(chatId), onError = {}) { chat -> updateChat(chat) }
            mainHandler.post(onResult)
        }
    }

    fun setChatMemberRights(
        chatId: Long,
        userId: Long,
        rights: TdApi.ChatAdministratorRights?,
        onResult: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        val status = if (rights == null) {
            TdApi.ChatMemberStatusMember(0)
        } else {
            TdApi.ChatMemberStatusAdministrator(true, rights)
        }
        send(
            TdApi.SetChatMemberStatus(
                chatId,
                TdApi.MessageSenderUser(userId),
                status,
            ),
            onError = { error -> mainHandler.post { onError(mapError(error)) } },
        ) {
            loadChatAdministrators(chatId)
            mainHandler.post(onResult)
        }
    }

    fun resolveDeepLink(
        url: String,
        onResult: (DeepLinkResult) -> Unit,
        onError: (String) -> Unit,
    ) {
        val link = url.trim()
        if (link.isEmpty()) {
            onError(appContext.getString(R.string.deep_link_unsupported))
            return
        }
        send(
            TdApi.GetInternalLinkType(link),
            onError = { error -> mainHandler.post { onError(mapError(error)) } },
        ) { type ->
            when (type) {
                is TdApi.InternalLinkTypePublicChat ->
                    resolvePublicChatDeepLink(type.chatUsername, onResult, onError)
                is TdApi.InternalLinkTypeUserToken ->
                    resolvePublicChatDeepLink(type.token, onResult, onError)
                is TdApi.InternalLinkTypeBotStart ->
                    resolvePublicChatDeepLink(type.botUsername, onResult, onError)
                is TdApi.InternalLinkTypeBotStartInGroup ->
                    resolvePublicChatDeepLink(type.botUsername, onResult, onError)
                is TdApi.InternalLinkTypeChatInvite ->
                    resolveInviteDeepLink(type.inviteLink, onResult, onError)
                is TdApi.InternalLinkTypeMessage ->
                    resolveMessageDeepLink(type.url, onResult, onError)
                else -> mainHandler.post {
                    onError(appContext.getString(R.string.deep_link_unsupported))
                }
            }
        }
    }

    private fun resolvePublicChatDeepLink(
        username: String,
        onResult: (DeepLinkResult) -> Unit,
        onError: (String) -> Unit,
    ) {
        send(
            TdApi.SearchPublicChat(username),
            onError = { error -> mainHandler.post { onError(mapError(error)) } },
        ) { chat ->
            updateChat(chat)
            mainHandler.post { onResult(DeepLinkResult.Chat(toChatSummary(chat))) }
        }
    }

    private fun resolveMessageDeepLink(
        url: String,
        onResult: (DeepLinkResult) -> Unit,
        onError: (String) -> Unit,
    ) {
        send(
            TdApi.GetMessageLinkInfo(url),
            onError = { error -> mainHandler.post { onError(mapError(error)) } },
        ) { info ->
            val chatId = info.chatId
            if (chatId == 0L) {
                mainHandler.post { onError(appContext.getString(R.string.deep_link_unsupported)) }
                return@send
            }
            val messageId = info.message?.id?.takeIf { it > 0L }
            val cached = chatCache[chatId]
            if (cached != null) {
                val summary = toChatSummary(cached)
                mainHandler.post { onResult(DeepLinkResult.Chat(summary, messageId)) }
            } else {
                send(
                    TdApi.GetChat(chatId),
                    onError = { error -> mainHandler.post { onError(mapError(error)) } },
                ) { chat ->
                    updateChat(chat)
                    mainHandler.post {
                        onResult(DeepLinkResult.Chat(toChatSummary(chat), messageId))
                    }
                }
            }
        }
    }

    private fun resolveInviteDeepLink(
        inviteLink: String,
        onResult: (DeepLinkResult) -> Unit,
        onError: (String) -> Unit,
    ) {
        send(
            TdApi.CheckChatInviteLink(inviteLink.trim()),
            onError = { error -> mainHandler.post { onError(mapError(error)) } },
        ) { info ->
            if (info.chatId != 0L) {
                val cached = chatCache[info.chatId]
                if (cached != null) {
                    val summary = toChatSummary(cached)
                    mainHandler.post { onResult(DeepLinkResult.Chat(summary)) }
                } else {
                    send(
                        TdApi.GetChat(info.chatId),
                        onError = { error -> mainHandler.post { onError(mapError(error)) } },
                    ) { chat ->
                        updateChat(chat)
                        mainHandler.post { onResult(DeepLinkResult.Chat(toChatSummary(chat))) }
                    }
                }
                return@send
            }
            val preview = InviteLinkPreview(
                title = info.title,
                description = info.description?.takeIf { it.isNotBlank() },
                memberCount = info.memberCount,
                isChannel = info.type is TdApi.InviteLinkChatTypeChannel,
                isPublic = info.isPublic,
                requiresApproval = info.createsJoinRequest,
            )
            mainHandler.post {
                onResult(DeepLinkResult.Invite(inviteLink.trim(), preview))
            }
        }
    }

    fun checkInviteLink(
        inviteLink: String,
        onResult: (InviteLinkPreview) -> Unit,
        onError: (String) -> Unit,
    ) {
        send(
            TdApi.CheckChatInviteLink(inviteLink.trim()),
            onError = { error -> mainHandler.post { onError(mapError(error)) } },
        ) { info ->
            val preview = InviteLinkPreview(
                title = info.title,
                description = info.description?.takeIf { it.isNotBlank() },
                memberCount = info.memberCount,
                isChannel = info.type is TdApi.InviteLinkChatTypeChannel,
                isPublic = info.isPublic,
                requiresApproval = info.createsJoinRequest,
            )
            mainHandler.post { onResult(preview) }
        }
    }

    fun joinChatByInviteLink(
        inviteLink: String,
        onSuccess: (ChatSummary) -> Unit,
        onRequestSent: () -> Unit,
        onError: (String) -> Unit,
    ) {
        send(
            TdApi.JoinChatByInviteLink(inviteLink.trim()),
            onError = { error -> mainHandler.post { onError(mapError(error)) } },
        ) { result ->
            when (result) {
                is TdApi.ChatJoinResultSuccess -> {
                    send(
                        TdApi.GetChat(result.chatId),
                        onError = { error -> mainHandler.post { onError(mapError(error)) } },
                    ) { chat ->
                        updateChat(chat)
                        mainHandler.post { onSuccess(toChatSummary(chat)) }
                    }
                }
                is TdApi.ChatJoinResultRequestSent -> mainHandler.post(onRequestSent)
                else -> mainHandler.post {
                    onError(appContext.getString(R.string.join_link_declined))
                }
            }
        }
    }

    fun canReplyInAnotherChat(
        chatId: Long,
        messageId: Long,
        onResult: (Boolean) -> Unit,
    ) {
        scope.launch {
            send(
                TdApi.GetMessageProperties(chatId, messageId),
                onError = { mainHandler.post { onResult(false) } },
            ) { properties ->
                mainHandler.post { onResult(properties.canBeRepliedInAnotherChat) }
            }
        }
    }

    private fun inputReplyTo(
        reply: ReplyTarget?,
        quote: TdApi.InputTextQuote? = null,
    ): TdApi.InputMessageReplyTo? = reply?.let { target ->
        if (target.chatId != null) {
            TdApi.InputMessageReplyToExternalMessage(
                target.chatId,
                target.messageId,
                quote,
                0,
                null,
            )
        } else {
            TdApi.InputMessageReplyToMessage(target.messageId, quote, 0, null)
        }
    }

    private fun messageSendOptions(silent: Boolean): TdApi.MessageSendOptions? {
        if (!silent) {
            return null
        }
        return TdApi.MessageSendOptions(
            null,
            true,
            false,
            false,
            false,
            0L,
            false,
            null,
            0L,
            0,
            false,
        )
    }

    fun sendMedia(
        chatId: Long,
        uri: Uri,
        caption: String?,
        reply: ReplyTarget?,
        viewOnce: Boolean = false,
        spoiler: Boolean = false,
        topicId: Int? = null,
        silent: Boolean = false,
    ) {
        cancelTyping(chatId)
        scope.launch {
            val prepared = withContext(Dispatchers.IO) { prepareMedia(uri) }
            if (prepared == null) {
                _settingsError.value = appContext.getString(R.string.media_send_failed)
                return@launch
            }
            val content = buildInputMessageContent(prepared, caption, viewOnce, spoiler)
            val replyTo = inputReplyTo(reply)
            send(
                TdApi.SendMessage(
                    chatId,
                    inputTopic(topicId),
                    replyTo,
                    messageSendOptions(silent),
                    null,
                    content,
                ),
                onError = { error -> _settingsError.value = mapError(error) },
            ) { message ->
                if (loadedMessageChats.contains(chatId)) {
                    upsertMessage(message)
                }
            }
        }
    }

    fun sendMediaAlbum(
        chatId: Long,
        uris: List<Uri>,
        caption: String?,
        reply: ReplyTarget?,
        viewOnce: Boolean = false,
        spoiler: Boolean = false,
        topicId: Int? = null,
        silent: Boolean = false,
    ) {
        if (uris.isEmpty()) {
            return
        }
        if (viewOnce && uris.size > 1) {
            uris.forEachIndexed { index, uri ->
                sendMedia(
                    chatId = chatId,
                    uri = uri,
                    caption = if (index == 0) caption else null,
                    reply = if (index == 0) reply else null,
                    viewOnce = true,
                    spoiler = spoiler,
                    topicId = topicId,
                    silent = silent,
                )
            }
            return
        }
        if (uris.size == 1 || viewOnce) {
            sendMedia(chatId, uris.first(), caption, reply, viewOnce, spoiler, topicId, silent)
            return
        }
        cancelTyping(chatId)
        scope.launch {
            val prepared = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri -> prepareMedia(uri) }
            }
            if (prepared.isEmpty()) {
                _settingsError.value = appContext.getString(R.string.media_send_failed)
                return@launch
            }
            val contents = prepared.mapIndexed { index, media ->
                buildInputMessageContent(media, if (index == 0) caption else null, spoiler = spoiler)
            }.toTypedArray()
            send(
                TdApi.SendMessageAlbum(
                    chatId,
                    inputTopic(topicId),
                    inputReplyTo(reply),
                    messageSendOptions(silent),
                    contents,
                ),
                onError = { error -> _settingsError.value = mapError(error) },
            ) { messages ->
                if (loadedMessageChats.contains(chatId)) {
                    messages.messages.orEmpty().forEach(::upsertMessage)
                }
            }
        }
    }

    fun sendContact(
        chatId: Long,
        userId: Long,
        reply: ReplyTarget?,
        topicId: Int? = null,
        silent: Boolean = false,
        onError: (String) -> Unit = {},
    ) {
        cancelTyping(chatId)
        scope.launch {
            send(
                TdApi.GetUser(userId),
                onError = { error -> mainHandler.post { onError(mapError(error)) } },
            ) { user ->
                val replyTo = inputReplyTo(reply)
                val contact = TdApi.Contact(
                    user.phoneNumber,
                    user.firstName,
                    user.lastName,
                    "",
                    user.id,
                )
                send(
                    TdApi.SendMessage(
                        chatId,
                        inputTopic(topicId),
                        replyTo,
                        messageSendOptions(silent),
                        null,
                        TdApi.InputMessageContact(contact),
                    ),
                    onError = { error -> mainHandler.post { onError(mapError(error)) } },
                ) { message ->
                    if (loadedMessageChats.contains(chatId)) {
                        upsertMessage(message)
                    }
                }
            }
        }
    }

    fun sendPoll(
        chatId: Long,
        question: String,
        options: List<String>,
        allowsMultipleAnswers: Boolean,
        reply: ReplyTarget?,
        topicId: Int? = null,
        silent: Boolean = false,
        onError: (String) -> Unit = {},
    ) {
        val cleanQuestion = question.trim()
        val cleanOptions = options.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanQuestion.isEmpty() || cleanOptions.size < 2) {
            return
        }
        cancelTyping(chatId)
        scope.launch {
            val replyTo = inputReplyTo(reply)
            val content = TdApi.InputMessagePoll(
                TdApi.FormattedText(cleanQuestion, emptyArray()),
                cleanOptions.map {
                    TdApi.InputPollOption(TdApi.FormattedText(it, emptyArray()), null)
                }.toTypedArray(),
                null,
                null,
                true,
                allowsMultipleAnswers,
                true,
                false,
                emptyArray(),
                false,
                false,
                TdApi.InputPollTypeRegular(false),
                0,
                0,
                false,
            )
            send(
                TdApi.SendMessage(
                    chatId,
                    inputTopic(topicId),
                    replyTo,
                    messageSendOptions(silent),
                    null,
                    content,
                ),
                onError = { error -> mainHandler.post { onError(mapError(error)) } },
            ) { message ->
                if (loadedMessageChats.contains(chatId)) {
                    upsertMessage(message)
                }
            }
        }
    }

    fun pressBotCallback(
        message: ChatMessage,
        callbackData: ByteArray,
        onAnswer: (text: String?, showAlert: Boolean) -> Unit,
        onError: (String) -> Unit = {},
    ) {
        scope.launch {
            send(
                TdApi.GetCallbackQueryAnswer(
                    message.chatId,
                    message.id,
                    TdApi.CallbackQueryPayloadData(callbackData),
                ),
                onError = { error -> mainHandler.post { onError(mapError(error)) } },
            ) { answer ->
                mainHandler.post { onAnswer(answer.text, answer.showAlert) }
            }
        }
    }

    fun votePoll(
        message: ChatMessage,
        optionIndices: List<Int>,
        onError: (String) -> Unit = {},
    ) {
        if (optionIndices.isEmpty()) {
            return
        }
        scope.launch {
            send(
                TdApi.SetPollAnswer(
                    message.chatId,
                    message.id,
                    optionIndices.toIntArray(),
                ),
                onError = { error -> mainHandler.post { onError(mapError(error)) } },
            )
        }
    }

    fun sendLocation(
        chatId: Long,
        latitude: Double,
        longitude: Double,
        horizontalAccuracy: Double,
        reply: ReplyTarget?,
        topicId: Int? = null,
        silent: Boolean = false,
        onError: (String) -> Unit = {},
    ) {
        cancelTyping(chatId)
        scope.launch {
            val replyTo = inputReplyTo(reply)
            val content = TdApi.InputMessageLocation(
                TdApi.Location(latitude, longitude, horizontalAccuracy),
            )
            send(
                TdApi.SendMessage(
                    chatId,
                    inputTopic(topicId),
                    replyTo,
                    messageSendOptions(silent),
                    null,
                    content,
                ),
                onError = { error -> mainHandler.post { onError(mapError(error)) } },
            ) { message ->
                if (loadedMessageChats.contains(chatId)) {
                    upsertMessage(message)
                }
            }
        }
    }

    fun sendVoiceNote(
        chatId: Long,
        file: File,
        durationSeconds: Int,
        reply: ReplyTarget?,
        topicId: Int? = null,
        silent: Boolean = false,
        onError: (String) -> Unit = {},
    ) {
        cancelTyping(chatId)
        scope.launch {
            val replyTo = inputReplyTo(reply)
            val content = TdApi.InputMessageVoiceNote(
                TdApi.InputVoiceNote(
                    TdApi.InputFileLocal(file.absolutePath),
                    durationSeconds,
                    byteArrayOf(),
                ),
                null,
                null,
            )
            send(
                TdApi.SendMessage(
                    chatId,
                    inputTopic(topicId),
                    replyTo,
                    messageSendOptions(silent),
                    null,
                    content,
                ),
                onError = { error -> mainHandler.post { onError(mapError(error)) } },
            ) { message ->
                if (loadedMessageChats.contains(chatId)) {
                    upsertMessage(message)
                }
            }
        }
    }

    fun sendVideoNote(
        chatId: Long,
        file: File,
        durationSeconds: Int,
        length: Int,
        reply: ReplyTarget?,
        thumbnailFile: File? = null,
        thumbnailWidth: Int = 0,
        thumbnailHeight: Int = 0,
        topicId: Int? = null,
        silent: Boolean = false,
        onError: (String) -> Unit = {},
    ) {
        cancelTyping(chatId)
        scope.launch {
            val replyTo = inputReplyTo(reply)
            val thumbnail = thumbnailFile
                ?.takeIf {
                    it.isFile && thumbnailWidth > 0 && thumbnailHeight > 0
                }
                ?.let {
                    TdApi.InputThumbnail(
                        TdApi.InputFileLocal(it.absolutePath),
                        thumbnailWidth,
                        thumbnailHeight,
                    )
                }
            val content = TdApi.InputMessageVideoNote(
                TdApi.InputVideoNote(
                    TdApi.InputFileLocal(file.absolutePath),
                    thumbnail,
                    durationSeconds,
                    length.coerceAtLeast(1),
                ),
                null,
            )
            send(
                TdApi.SendMessage(
                    chatId,
                    inputTopic(topicId),
                    replyTo,
                    messageSendOptions(silent),
                    null,
                    content,
                ),
                onError = { error -> mainHandler.post { onError(mapError(error)) } },
            ) { message ->
                if (loadedMessageChats.contains(chatId)) {
                    upsertMessage(message)
                }
            }
        }
    }

    fun sendSticker(
        chatId: Long,
        sticker: StickerPickerItem,
        reply: ReplyTarget?,
        topicId: Int? = null,
        silent: Boolean = false,
        onError: (String) -> Unit = {},
    ) {
        cancelTyping(chatId)
        scope.launch {
            val content = TdApi.InputMessageSticker(
                TdApi.InputSticker(
                    TdApi.InputFileId(sticker.fileId),
                    null,
                    sticker.width,
                    sticker.height,
                ),
                sticker.emoji,
            )
            send(
                TdApi.SendMessage(
                    chatId,
                    inputTopic(topicId),
                    inputReplyTo(reply),
                    messageSendOptions(silent),
                    null,
                    content,
                ),
                onError = { error -> mainHandler.post { onError(mapError(error)) } },
            ) { message ->
                if (loadedMessageChats.contains(chatId)) {
                    upsertMessage(message)
                }
            }
        }
    }

    fun sendSavedAnimation(
        chatId: Long,
        animation: SavedAnimationItem,
        reply: ReplyTarget?,
        topicId: Int? = null,
        silent: Boolean = false,
        onError: (String) -> Unit = {},
    ) {
        cancelTyping(chatId)
        scope.launch {
            val content = TdApi.InputMessageAnimation(
                TdApi.InputAnimation(
                    TdApi.InputFileId(animation.fileId),
                    null,
                    IntArray(0),
                    animation.duration,
                    animation.width,
                    animation.height,
                ),
                null,
                false,
                false,
            )
            send(
                TdApi.SendMessage(
                    chatId,
                    inputTopic(topicId),
                    inputReplyTo(reply),
                    messageSendOptions(silent),
                    null,
                    content,
                ),
                onError = { error -> mainHandler.post { onError(mapError(error)) } },
            ) { message ->
                if (loadedMessageChats.contains(chatId)) {
                    upsertMessage(message)
                }
            }
        }
    }

    fun addSavedAnimation(
        fileId: Int,
        onResult: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        if (fileId == 0) {
            return
        }
        scope.launch {
            send(
                TdApi.AddSavedAnimation(TdApi.InputFileId(fileId)),
                onError = { error -> mainHandler.post { onError(mapError(error)) } },
            ) {
                savedAnimationsCache = null
                mainHandler.post { onResult() }
            }
        }
    }

    fun loadEmojiCategories(
        force: Boolean = false,
        onResult: (List<EmojiCategoryItem>) -> Unit,
    ) {
        scope.launch {
            val cached = emojiCategoriesCache
            if (!force && cached != null) {
                mainHandler.post { onResult(cached) }
                return@launch
            }
            send(
                TdApi.GetEmojiCategories(TdApi.EmojiCategoryTypeDefault()),
                onError = { mainHandler.post { onResult(emptyList()) } },
            ) { result ->
                val categories = result.categories.orEmpty().mapNotNull { category ->
                    val emojis = (category.source as? TdApi.EmojiCategorySourceSearch)
                        ?.emojis
                        ?.filter { it.isNotBlank() }
                        .orEmpty()
                    if (emojis.isEmpty()) {
                        null
                    } else {
                        EmojiCategoryItem(
                            name = category.name.ifBlank { emojis.first() },
                            emojis = emojis,
                        )
                    }
                }
                emojiCategoriesCache = categories
                mainHandler.post { onResult(categories) }
            }
        }
    }

    fun loadStickerPacks(
        force: Boolean = false,
        onResult: (List<StickerPackItem>) -> Unit,
    ) {
        scope.launch {
            val cached = stickerPacksCache
            if (!force && cached != null) {
                mainHandler.post { onResult(cached) }
                return@launch
            }
            send(
                TdApi.GetInstalledStickerSets(TdApi.StickerTypeRegular()),
                onError = { loadRecentStickerPacks(emptyList(), onResult) },
            ) { sets ->
                loadRecentStickerPacks(
                    sets.sets.orEmpty().mapNotNull(::toStickerPackItem),
                    onResult,
                )
            }
        }
    }

    private fun loadRecentStickerPacks(
        installed: List<StickerPackItem>,
        onResult: (List<StickerPackItem>) -> Unit,
    ) {
        send(
            TdApi.GetRecentStickers(false),
            onError = { loadFavoriteStickerPacks(installed, emptyList(), onResult) },
        ) { recent ->
            loadFavoriteStickerPacks(
                installed,
                recent.stickers.orEmpty().mapNotNull(::toStickerPickerItem),
                onResult,
            )
        }
    }

    private fun loadFavoriteStickerPacks(
        installed: List<StickerPackItem>,
        recent: List<StickerPickerItem>,
        onResult: (List<StickerPackItem>) -> Unit,
    ) {
        send(
            TdApi.GetFavoriteStickers(),
            onError = { finishStickerPacks(installed, recent, emptyList(), onResult) },
        ) { favorites ->
            finishStickerPacks(
                installed,
                recent,
                favorites.stickers.orEmpty().mapNotNull(::toStickerPickerItem),
                onResult,
            )
        }
    }

    private fun finishStickerPacks(
        installed: List<StickerPackItem>,
        recent: List<StickerPickerItem>,
        favorites: List<StickerPickerItem>,
        onResult: (List<StickerPackItem>) -> Unit,
    ) {
        val packs = buildList {
            if (recent.isNotEmpty()) {
                add(
                    packFromStickers(
                        RECENT_STICKER_PACK_ID,
                        appContext.getString(R.string.chat_picker_recent_stickers),
                        recent,
                        StickerPackKind.Recent,
                    ),
                )
            }
            if (favorites.isNotEmpty()) {
                add(
                    packFromStickers(
                        FAVORITE_STICKER_PACK_ID,
                        appContext.getString(R.string.chat_picker_favorite_stickers),
                        favorites,
                        StickerPackKind.Favorites,
                    ),
                )
            }
            addAll(installed)
        }
        if (recent.isNotEmpty()) {
            stickerPackItemsCache[RECENT_STICKER_PACK_ID] = recent
        }
        if (favorites.isNotEmpty()) {
            stickerPackItemsCache[FAVORITE_STICKER_PACK_ID] = favorites
        }
        stickerPacksCache = packs
        mainHandler.post { onResult(packs) }
    }

    fun loadStickerPack(
        packId: Long,
        onResult: (List<StickerPickerItem>) -> Unit,
    ) {
        scope.launch {
            val cached = stickerPackItemsCache[packId]
            if (cached != null) {
                mainHandler.post { onResult(cached) }
                return@launch
            }
            if (packId <= 0L) {
                mainHandler.post { onResult(emptyList()) }
                return@launch
            }
            send(
                TdApi.GetStickerSet(packId),
                onError = { mainHandler.post { onResult(emptyList()) } },
            ) { set ->
                val items = set.stickers.orEmpty().mapNotNull(::toStickerPickerItem)
                stickerPackItemsCache[packId] = items
                mainHandler.post { onResult(items) }
            }
        }
    }

    fun loadStickerPackDetails(
        setId: Long,
        onResult: (StickerPackDetails?) -> Unit,
    ) {
        scope.launch {
            send(
                TdApi.GetStickerSet(setId),
                onError = { mainHandler.post { onResult(null) } },
            ) { set ->
                val items = set.stickers.orEmpty().mapNotNull(::toStickerPickerItem)
                stickerPackItemsCache[setId] = items
                val details = StickerPackDetails(
                    id = set.id,
                    title = set.title.ifBlank { set.name },
                    name = set.name,
                    isInstalled = set.isInstalled,
                    isOfficial = set.isOfficial,
                    stickers = items,
                )
                mainHandler.post { onResult(details) }
            }
        }
    }

    fun setStickerPackInstalled(
        setId: Long,
        installed: Boolean,
        onResult: (Boolean) -> Unit,
    ) {
        scope.launch {
            send(
                TdApi.ChangeStickerSet(setId, installed, false),
                onError = { mainHandler.post { onResult(false) } },
            ) {
                stickerPacksCache = null
                mainHandler.post { onResult(true) }
            }
        }
    }

    fun searchStickers(
        query: String,
        onResult: (List<StickerPickerItem>) -> Unit,
    ) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            mainHandler.post { onResult(emptyList()) }
            return
        }
        scope.launch {
            val request = TdApi.GetStickers(
                TdApi.StickerTypeRegular(),
                trimmed,
                STICKER_SEARCH_LIMIT,
                0L,
            )
            send(
                request,
                onError = { mainHandler.post { onResult(emptyList()) } },
            ) { result ->
                val stickers = result.stickers.orEmpty().mapNotNull(::toStickerPickerItem)
                mainHandler.post { onResult(stickers) }
            }
        }
    }

    fun loadSavedAnimations(
        force: Boolean = false,
        onResult: (List<SavedAnimationItem>) -> Unit,
    ) {
        scope.launch {
            val cached = savedAnimationsCache
            if (!force && cached != null) {
                mainHandler.post { onResult(cached) }
                return@launch
            }
            send(
                TdApi.GetSavedAnimations(),
                onError = { mainHandler.post { onResult(emptyList()) } },
            ) { result ->
                val animations = result.animations.orEmpty().mapNotNull(::toSavedAnimationItem)
                savedAnimationsCache = animations
                mainHandler.post { onResult(animations) }
            }
        }
    }

    private fun toStickerPackItem(info: TdApi.StickerSetInfo): StickerPackItem? {
        val title = info.title.takeIf { it.isNotBlank() } ?: return null
        val cover = info.thumbnail?.file
            ?: info.covers.orEmpty().firstOrNull()?.thumbnail?.file
        return StickerPackItem(
            id = info.id,
            title = title,
            thumbnailFileId = cover?.id,
            thumbnailPath = cover?.let { filePaths[it.id] },
            count = info.size,
            kind = StickerPackKind.Installed,
        )
    }

    private fun packFromStickers(
        id: Long,
        title: String,
        stickers: List<StickerPickerItem>,
        kind: StickerPackKind,
    ): StickerPackItem {
        val cover = stickers.firstOrNull()
        return StickerPackItem(
            id = id,
            title = title,
            thumbnailFileId = cover?.thumbnailFileId,
            thumbnailPath = cover?.thumbnailPath,
            count = stickers.size,
            kind = kind,
        )
    }

    private fun toStickerPickerItem(sticker: TdApi.Sticker): StickerPickerItem? {
        val fileId = sticker.sticker?.id ?: 0
        if (fileId == 0) {
            return null
        }
        val thumbnail = sticker.thumbnail?.file
        return StickerPickerItem(
            id = sticker.id,
            setId = sticker.setId,
            emoji = sticker.emoji.orEmpty(),
            fileId = fileId,
            thumbnailFileId = thumbnail?.id,
            thumbnailPath = thumbnail?.let { filePaths[it.id] },
            width = sticker.width,
            height = sticker.height,
            isAnimated = sticker.format !is TdApi.StickerFormatWebp,
        )
    }

    private fun toSavedAnimationItem(animation: TdApi.Animation): SavedAnimationItem? {
        val fileId = animation.animation?.id ?: 0
        if (fileId == 0) {
            return null
        }
        val thumbnail = animation.thumbnail?.file
        return SavedAnimationItem(
            fileId = fileId,
            thumbnailFileId = thumbnail?.id,
            thumbnailPath = thumbnail?.let { filePaths[it.id] },
            width = animation.width,
            height = animation.height,
            duration = animation.duration,
        )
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
        viewOnce: Boolean = false,
        spoiler: Boolean = false,
    ): TdApi.InputMessageContent {
        val inputFile = TdApi.InputFileLocal(media.file.absolutePath)
        val formattedCaption = caption
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.let(MessageMarkup::parse)
        val selfDestructType = if (viewOnce) {
            TdApi.MessageSelfDestructTypeImmediately()
        } else {
            null
        }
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
                spoiler,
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
                selfDestructType,
                spoiler,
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
                    !viewOnce,
                ),
                formattedCaption,
                false,
                selfDestructType,
                spoiler,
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

    fun sendTyping(chatId: Long) {
        if (client == null) {
            return
        }
        val now = System.currentTimeMillis()
        val shouldSend = synchronized(lastTypingSentAt) {
            val last = lastTypingSentAt[chatId] ?: 0L
            if (now - last < 4000L) {
                false
            } else {
                lastTypingSentAt[chatId] = now
                true
            }
        }
        if (!shouldSend) {
            return
        }
        send(
            TdApi.SendChatAction(
                chatId,
                null,
                null,
                TdApi.ChatActionTyping(),
            ),
            onError = {},
        )
    }

    fun cancelTyping(chatId: Long) {
        if (client == null) {
            return
        }
        val hadTyping = synchronized(lastTypingSentAt) {
            lastTypingSentAt.remove(chatId) != null
        }
        if (!hadTyping) {
            return
        }
        send(
            TdApi.SendChatAction(
                chatId,
                null,
                null,
                TdApi.ChatActionCancel(),
            ),
            onError = {},
        )
    }

    fun sendMessage(
        chatId: Long,
        text: String,
        reply: ReplyTarget?,
        quote: TdApi.InputTextQuote? = null,
        topicId: Int? = null,
        silent: Boolean = false,
        onSent: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return
        }
        cancelTyping(chatId)
        scope.launch {
            _authError.value = null
            val content = TdApi.InputMessageText(
                MessageMarkup.parse(trimmed),
                null,
                true,
            )
            val replyTo = inputReplyTo(reply, quote)
            send(
                TdApi.SendMessage(
                    chatId,
                    inputTopic(topicId),
                    replyTo,
                    messageSendOptions(silent),
                    null,
                    content,
                ),
                onError = { error -> onError(mapError(error)) },
            ) { message ->
                if (loadedMessageChats.contains(chatId)) {
                    upsertMessage(message)
                }
                onSent()
            }
        }
    }

    fun scheduleMessage(
        chatId: Long,
        text: String,
        reply: ReplyTarget?,
        quote: TdApi.InputTextQuote?,
        sendAt: Int,
        topicId: Int? = null,
        onResult: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || sendAt <= 0) {
            return
        }
        cancelTyping(chatId)
        scope.launch {
            val content = TdApi.InputMessageText(
                MessageMarkup.parse(trimmed),
                null,
                true,
            )
            val replyTo = inputReplyTo(reply, quote)
            val options = TdApi.MessageSendOptions(
                null,
                false,
                false,
                false,
                false,
                0L,
                false,
                TdApi.MessageSchedulingStateSendAtDate(sendAt, 0),
                0L,
                0,
                false,
            )
            send(
                TdApi.SendMessage(
                    chatId,
                    inputTopic(topicId),
                    replyTo,
                    options,
                    null,
                    content,
                ),
                onError = { error -> mainHandler.post { onError(mapError(error)) } },
            ) {
                mainHandler.post { onResult() }
            }
        }
    }

    fun translateMessage(
        message: ChatMessage,
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        val text = message.text.trim()
        if (text.isEmpty()) {
            onError(appContext.getString(R.string.chat_translation_failed))
            return
        }
        val targetLanguage = Locale.getDefault().language
            .takeIf { it.isNotBlank() }
            ?: "en"
        send(
            TdApi.TranslateText(
                TdApi.FormattedText(text, emptyArray()),
                targetLanguage,
                "",
            ),
            onError = { error -> mainHandler.post { onError(mapError(error)) } },
        ) { translated ->
            val result = translated.text.trim()
            mainHandler.post {
                if (result.isEmpty()) {
                    onError(appContext.getString(R.string.chat_translation_failed))
                } else {
                    onResult(result)
                }
            }
        }
    }

    fun retryMessage(message: ChatMessage) {
        val current = _messages.value[message.chatId]
            ?.firstOrNull { it.id == message.id }
            ?: message
        if (current.sendState != MessageSendState.Failed || !current.canRetry) {
            return
        }
        scope.launch {
            setMessageSendState(message.chatId, message.id, MessageSendState.Sending)
            send(
                TdApi.ResendMessages(
                    message.chatId,
                    longArrayOf(message.id),
                    null,
                    0,
                ),
                onError = {
                    setMessageSendState(message.chatId, message.id, MessageSendState.Failed)
                },
            ) { result ->
                var resent: TdApi.Message? = null
                for (candidate in result.messages) {
                    if (candidate != null && candidate.chatId == message.chatId) {
                        resent = candidate
                        break
                    }
                }
                if (resent != null) {
                    replaceMessageId(resent, message.id)
                } else {
                    setMessageSendState(message.chatId, message.id, MessageSendState.Failed)
                }
            }
        }
    }

    fun deleteMessage(message: ChatMessage) {
        deleteMessage(message, revoke = true)
    }

    fun deleteMessage(message: ChatMessage, revoke: Boolean) {
        scope.launch {
            send(
                TdApi.DeleteMessages(message.chatId, longArrayOf(message.id), revoke),
            ) {
                removeMessage(message.chatId, message.id)
            }
        }
    }

    fun deleteMessages(chatId: Long, messageIds: LongArray) {
        deleteMessages(chatId, messageIds, revoke = true)
    }

    fun deleteMessages(chatId: Long, messageIds: LongArray, revoke: Boolean) {
        if (messageIds.isEmpty()) {
            return
        }
        scope.launch {
            send(
                TdApi.DeleteMessages(chatId, messageIds, revoke),
            ) {
                messageIds.forEach { messageId -> removeMessage(chatId, messageId) }
            }
        }
    }

    fun clearChatHistory(chatId: Long) {
        scope.launch {
            send(
                TdApi.DeleteChatHistory(chatId, false, false),
            ) {
                loadedMessageChats.remove(chatId)
                _messages.update { it - chatId }
                updateHistoryState(chatId) { MessageHistoryState() }
            }
        }
    }

    fun sendScheduledMessageNow(message: ChatMessage, onResult: () -> Unit = {}) {
        scope.launch {
            send(
                TdApi.EditMessageSchedulingState(message.chatId, message.id, null),
            ) {
                mainHandler.post { onResult() }
            }
        }
    }

    fun rescheduleScheduledMessage(
        message: ChatMessage,
        sendAt: Int,
        onResult: () -> Unit = {},
    ) {
        if (sendAt <= 0) {
            return
        }
        scope.launch {
            send(
                TdApi.EditMessageSchedulingState(
                    message.chatId,
                    message.id,
                    TdApi.MessageSchedulingStateSendAtDate(sendAt, 0),
                ),
            ) {
                mainHandler.post { onResult() }
            }
        }
    }

    fun deleteScheduledMessage(message: ChatMessage, onResult: () -> Unit = {}) {
        scope.launch {
            send(
                TdApi.DeleteMessages(message.chatId, longArrayOf(message.id), false),
            ) {
                mainHandler.post { onResult() }
            }
        }
    }

    fun forwardMessages(
        fromChatId: Long,
        messageIds: LongArray,
        toChatId: Long,
        onResult: () -> Unit = {},
        onError: () -> Unit = {},
    ) {
        if (messageIds.isEmpty()) {
            return
        }
        scope.launch {
            send(
                TdApi.ForwardMessages(
                    toChatId,
                    null,
                    fromChatId,
                    messageIds,
                    null,
                    false,
                    false,
                ),
                onError = { mainHandler.post(onError) },
            ) { result ->
                if (loadedMessageChats.contains(toChatId)) {
                    result.messages.filterNotNull().forEach(::upsertMessage)
                }
                mainHandler.post(onResult)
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
            var firstError: String? = null
            fun terminateNext(index: Int) {
                if (index >= targets.size) {
                    _settingsBusy.value = false
                    val error = firstError
                    if (error != null) {
                        _settingsError.value = error
                    } else {
                        _settingsMessage.value = appContext.getString(R.string.devices_terminated_all)
                    }
                    loadSessions()
                    return
                }
                send(
                    TdApi.TerminateSession(targets[index].id),
                    onError = { error ->
                        if (firstError == null) {
                            firstError = mapError(error)
                        }
                        terminateNext(index + 1)
                    },
                ) {
                    terminateNext(index + 1)
                }
            }
            terminateNext(0)
        }
    }

    fun loadProxies() {
        scope.launch {
            _proxiesLoading.value = true
            send(
                TdApi.GetProxies(),
                onError = { error ->
                    _proxiesLoading.value = false
                    _settingsError.value = mapError(error)
                },
            ) { result ->
                _proxies.value = (result.proxies ?: emptyArray()).map(::toProxyEntry)
                _proxiesLoading.value = false
            }
        }
    }

    private fun toProxyEntry(added: TdApi.AddedProxy): ProxyEntry {
        val proxy = added.proxy
        return ProxyEntry(
            id = added.id,
            server = proxy.server,
            port = proxy.port,
            kind = when (proxy.type) {
                is TdApi.ProxyTypeHttp -> ProxyKind.Http
                is TdApi.ProxyTypeMtproto -> ProxyKind.Mtproto
                else -> ProxyKind.Socks5
            },
            isEnabled = added.isEnabled,
        )
    }

    fun addProxy(draft: ProxyDraft) {
        val server = draft.server.trim()
        val port = draft.port.trim().toIntOrNull()
        if (server.isEmpty() || port == null || port !in 1..65535) {
            _settingsError.value = appContext.getString(R.string.proxy_server_required)
            return
        }
        val type = when (draft.kind) {
            ProxyKind.Socks5 -> TdApi.ProxyTypeSocks5(
                draft.username.trim(),
                draft.password,
            )
            ProxyKind.Http -> TdApi.ProxyTypeHttp(
                draft.username.trim(),
                draft.password,
                false,
            )
            ProxyKind.Mtproto -> {
                val secret = draft.secret.trim()
                if (secret.isEmpty()) {
                    _settingsError.value = appContext.getString(R.string.proxy_secret_required)
                    return
                }
                TdApi.ProxyTypeMtproto(secret)
            }
        }
        val proxy = TdApi.Proxy(server, port, type)
        scope.launch {
            _settingsBusy.value = true
            send(
                TdApi.AddProxy(proxy, true, ""),
                onError = ::finishSettingsError,
            ) {
                _settingsBusy.value = false
                _settingsMessage.value = appContext.getString(R.string.proxy_added)
                loadProxies()
            }
        }
    }

    fun enableProxy(proxyId: Int) {
        scope.launch {
            _settingsBusy.value = true
            send(
                TdApi.EnableProxy(proxyId),
                onError = ::finishSettingsError,
            ) {
                _settingsBusy.value = false
                _settingsMessage.value = appContext.getString(R.string.proxy_enabled)
                loadProxies()
            }
        }
    }

    fun disableProxy() {
        scope.launch {
            _settingsBusy.value = true
            send(
                TdApi.DisableProxy(),
                onError = ::finishSettingsError,
            ) {
                _settingsBusy.value = false
                _settingsMessage.value = appContext.getString(R.string.proxy_disabled)
                loadProxies()
            }
        }
    }

    fun removeProxy(proxyId: Int) {
        scope.launch {
            _settingsBusy.value = true
            send(
                TdApi.RemoveProxy(proxyId),
                onError = ::finishSettingsError,
            ) {
                _settingsBusy.value = false
                _settingsMessage.value = appContext.getString(R.string.proxy_removed)
                loadProxies()
            }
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
                clearPickerCaches()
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
                applyPasswordState(state)
            }
        }
    }

    fun loadPrivacySettings() {
        _privacyLoading.value = true
        scope.launch {
            val loaded = mutableMapOf<PrivacySetting, PrivacyAudience>()
            var remaining = PrivacySetting.entries.size
            fun finishOne() {
                remaining -= 1
                if (remaining <= 0) {
                    _privacyRules.value = loaded.toMap()
                    _privacyLoading.value = false
                }
            }
            PrivacySetting.entries.forEach { setting ->
                send(
                    TdApi.GetUserPrivacySettingRules(setting.toTdlib()),
                    onError = { finishOne() },
                ) { rules ->
                    loaded[setting] = rules.toAudience()
                    finishOne()
                }
            }
        }
    }

    fun updatePrivacySetting(setting: PrivacySetting, audience: PrivacyAudience) {
        val rule = audience.toTdlibRule() ?: return
        scope.launch {
            _privacyUpdating.value = setting
            send(
                TdApi.SetUserPrivacySettingRules(
                    setting.toTdlib(),
                    TdApi.UserPrivacySettingRules(arrayOf(rule)),
                ),
                onError = { error ->
                    _privacyUpdating.value = null
                    _settingsError.value = mapError(error)
                },
            ) {
                _privacyRules.update { it + (setting to audience) }
                _privacyUpdating.value = null
                _settingsMessage.value = appContext.getString(R.string.privacy_saved)
            }
        }
    }

    fun updateTwoStepPassword(
        currentPassword: String,
        newPassword: String,
        hint: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        scope.launch {
            _settingsBusy.value = true
            send(
                TdApi.SetPassword(
                    currentPassword,
                    newPassword,
                    hint,
                    false,
                    "",
                ),
                onError = { error ->
                    _settingsBusy.value = false
                    val message = mapError(error)
                    _settingsError.value = message
                    onError(message)
                },
            ) { state ->
                _settingsBusy.value = false
                applyPasswordState(state)
                _settingsMessage.value =
                    appContext.getString(R.string.privacy_two_step_saved)
                onSuccess()
            }
        }
    }

    fun removeTwoStepPassword(
        currentPassword: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        updateTwoStepPassword(
            currentPassword = currentPassword,
            newPassword = "",
            hint = "",
            onSuccess = onSuccess,
            onError = onError,
        )
    }

    private fun applyPasswordState(state: TdApi.PasswordState) {
        _twoStepEnabled.value = state.hasPassword
        _twoStepState.value = TwoStepState(
            hasPassword = state.hasPassword,
            hint = state.passwordHint.takeIf { it.isNotBlank() },
            hasRecoveryEmailAddress = state.hasRecoveryEmailAddress,
            recoveryEmailAddress = state.recoveryEmailAddressCodeInfo
                ?.emailAddressPattern
                ?.takeIf { it.isNotBlank() },
        )
    }

    fun updateProfilePhoto(uri: Uri) {
        scope.launch {
            _settingsBusy.value = true
            val prepared = withContext(Dispatchers.IO) { prepareMedia(uri) }
            if (prepared == null || !prepared.mimeType.startsWith("image/")) {
                _settingsBusy.value = false
                _settingsError.value = appContext.getString(R.string.profile_photo_failed)
                return@launch
            }
            send(
                TdApi.SetProfilePhoto(
                    TdApi.InputChatPhotoStatic(
                        TdApi.InputFileLocal(prepared.file.absolutePath),
                    ),
                    true,
                ),
                onError = ::finishSettingsError,
            ) {
                _settingsBusy.value = false
                _settingsMessage.value = appContext.getString(R.string.profile_photo_updated)
                loadProfile()
            }
        }
    }

    private fun PrivacySetting.toTdlib(): TdApi.UserPrivacySetting = when (this) {
        PrivacySetting.LastSeen -> TdApi.UserPrivacySettingShowStatus()
        PrivacySetting.ProfilePhoto -> TdApi.UserPrivacySettingShowProfilePhoto()
        PrivacySetting.PhoneNumber -> TdApi.UserPrivacySettingShowPhoneNumber()
        PrivacySetting.Invites -> TdApi.UserPrivacySettingAllowChatInvites()
        PrivacySetting.FindingByPhoneNumber ->
            TdApi.UserPrivacySettingAllowFindingByPhoneNumber()
    }

    private fun PrivacyAudience.toTdlibRule(): TdApi.UserPrivacySettingRule? = when (this) {
        PrivacyAudience.Everybody -> TdApi.UserPrivacySettingRuleAllowAll()
        PrivacyAudience.Contacts -> TdApi.UserPrivacySettingRuleAllowContacts()
        PrivacyAudience.Nobody -> TdApi.UserPrivacySettingRuleRestrictAll()
        PrivacyAudience.Custom -> null
    }

    private fun TdApi.UserPrivacySettingRules.toAudience(): PrivacyAudience {
        val values = rules.orEmpty()
        return when {
            values.any { it is TdApi.UserPrivacySettingRuleAllowAll } ->
                PrivacyAudience.Everybody
            values.any { it is TdApi.UserPrivacySettingRuleRestrictAll } ->
                PrivacyAudience.Nobody
            values.any { it is TdApi.UserPrivacySettingRuleAllowContacts } ->
                PrivacyAudience.Contacts
            else -> PrivacyAudience.Custom
        }
    }

    private fun ChatSearchFilter.toTdlib(): TdApi.SearchMessagesFilter = when (this) {
        ChatSearchFilter.All -> TdApi.SearchMessagesFilterEmpty()
        ChatSearchFilter.Media -> TdApi.SearchMessagesFilterPhotoAndVideo()
        ChatSearchFilter.Files -> TdApi.SearchMessagesFilterDocument()
        ChatSearchFilter.Links -> TdApi.SearchMessagesFilterUrl()
        ChatSearchFilter.Voice -> TdApi.SearchMessagesFilterVoiceNote()
        ChatSearchFilter.Music -> TdApi.SearchMessagesFilterAudio()
    }

    private fun handleUpdate(update: TdApi.Object) {
        when (update) {
            is TdApi.UpdateAuthorizationState -> handleAuthorization(update.authorizationState)
            is TdApi.UpdateConnectionState -> handleConnection(update.state)
            is TdApi.UpdateChatFolders -> updateChatFolders(update)
            is TdApi.UpdateUnreadChatCount -> updateUnreadChatCount(update)
            is TdApi.UpdateChatAddedToList -> {
                if (update.chatList is TdApi.ChatListFolder) {
                    syncFolderChats(update.chatId)
                }
            }
            is TdApi.UpdateChatRemovedFromList -> {
                val list = update.chatList
                if (list is TdApi.ChatListFolder) {
                    _folderChats.update { current ->
                        val chats = current[list.chatFolderId] ?: return@update current
                        if (chats.none { it.id == update.chatId }) {
                            current
                        } else {
                            current + (list.chatFolderId to chats.filterNot { it.id == update.chatId })
                        }
                    }
                }
            }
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
            is TdApi.UpdateChatNotificationSettings -> {
                val chat = chatCache[update.chatId] ?: return
                chat.notificationSettings = update.notificationSettings
                upsertChat(toChatSummary(chat))
            }
            is TdApi.UpdateChatBlockList -> {
                val chat = chatCache[update.chatId] ?: return
                chat.blockList = update.blockList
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
            is TdApi.UpdateChatDraftMessage -> {
                val chat = chatCache[update.chatId] ?: return
                chat.draftMessage = update.draftMessage
                update.positions?.takeIf { it.isNotEmpty() }?.let { chat.positions = it }
                upsertChat(toChatSummary(chat))
            }
            is TdApi.UpdateChatUnreadMentionCount -> {
                val chat = chatCache[update.chatId] ?: return
                chat.unreadMentionCount = update.unreadMentionCount
                upsertChat(toChatSummary(chat))
            }
            is TdApi.UpdateChatUnreadReactionCount -> {
                val chat = chatCache[update.chatId] ?: return
                chat.unreadReactionCount = update.unreadReactionCount
                upsertChat(toChatSummary(chat))
            }
            is TdApi.UpdateChatMessageAutoDeleteTime -> {
                val chat = chatCache[update.chatId] ?: return
                chat.messageAutoDeleteTime = update.messageAutoDeleteTime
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
                maybeNotifyNewMessage(message)
            }
            is TdApi.UpdateMessageContent -> updateMessageContent(update)
            is TdApi.UpdateMessageInteractionInfo -> updateMessageInteractionInfo(update)
            is TdApi.UpdateMessageReactions -> updateMessageReactions(
                update.chatId,
                update.messageId,
                toMessageReactions(update.reactions),
            )
            is TdApi.UpdateDeleteMessages -> {
                // Cache-only deletions come from TDLib unloading old messages after a
                // while; the messages still exist and must stay visible in the chat.
                if (!update.fromCache) {
                    update.messageIds.forEach { messageId ->
                        removeMessage(update.chatId, messageId)
                    }
                }
            }
            is TdApi.UpdateMessageSendSucceeded -> {
                replaceMessageId(update.message, update.oldMessageId)
            }
            is TdApi.UpdateMessageSendFailed -> {
                replaceMessageId(update.message, update.oldMessageId)
            }
            is TdApi.UpdateUser -> cacheUserName(update.user)
            is TdApi.UpdateUserStatus -> updateUserStatus(update)
            is TdApi.UpdateChatAction -> updateChatAction(update)
            is TdApi.UpdateSupergroup -> {
                val supergroup = update.supergroup
                val chatId = supergroupChatIds[supergroup.id] ?: return
                applySupergroupState(chatId, supergroup)
                chatCache[chatId]?.let { upsertChat(toChatSummary(it)) }
            }
            is TdApi.UpdateBasicGroup -> {
                val group = update.basicGroup
                val chatId = basicGroupChatIds[group.id] ?: return
                groupMemberCounts[chatId] = group.memberCount
                applyCurrentUserStatus(chatId, group.status, basicGroup = true)
                chatCache[chatId]?.let { upsertChat(toChatSummary(it)) }
            }
            is TdApi.UpdateChatJoinResult -> {
                val chatId = update.chatId
                when (update.result) {
                    is TdApi.ChatJoinRequestResultApproved -> {
                        clearPendingJoinRequest(chatId)
                        refreshChatState(chatId)
                    }
                    is TdApi.ChatJoinRequestResultQueued -> rememberPendingJoinRequest(chatId)
                    is TdApi.ChatJoinRequestResultDeclined -> clearPendingJoinRequest(chatId)
                    else -> Unit
                }
            }
            is TdApi.UpdateChatPermissions -> {
                val chat = chatCache[update.chatId] ?: return
                chat.permissions = update.permissions
                upsertChat(toChatSummary(chat))
            }
            is TdApi.UpdateChatPhoto -> {
                val chat = chatCache[update.chatId] ?: return
                chat.photo = update.photo
                upsertChat(toChatSummary(chat))
            }
            is TdApi.UpdateFile -> {
                val file = update.file
                updateUploadProgress(file)
                val path = file.local?.takeIf { it.isDownloadingCompleted }?.path
                if (!path.isNullOrBlank()) {
                    downloadingFiles.remove(file.id)
                    applyFilePath(file.id, path)
                    finishDownload(file.id, path)
                }
            }
        }
    }

    private fun maybeNotifyNewMessage(message: TdApi.Message) {
        if (message.isOutgoing) {
            return
        }
        val age = (System.currentTimeMillis() / 1000L) - message.date
        if (age > 180) {
            return
        }
        if (AppVisibility.isForeground && AppVisibility.activeChatId == message.chatId) {
            markChatRead(message.chatId)
            return
        }
        val preferences = AppPreferences(appContext)
        if (!preferences.notificationsEnabled) {
            return
        }
        val chat = chatCache[message.chatId]
        val notificationSettings = chat?.notificationSettings
        val muteFor = notificationSettings?.takeIf { !it.useDefaultMuteFor }?.muteFor ?: 0
        if (muteFor > 0) {
            return
        }
        val mentionNotificationsDisabled = notificationSettings?.let {
            if (it.useDefaultDisableMentionNotifications) {
                false
            } else {
                it.disableMentionNotifications
            }
        } ?: false
        val mention = message.containsUnreadMention && !mentionNotificationsDisabled
        val chatPreviewEnabled = notificationSettings?.let {
            if (it.useDefaultShowPreview) true else it.showPreview
        } ?: true
        val showPreview = preferences.notificationPreviews && chatPreviewEnabled
        val title = chatTitles[message.chatId]
            ?: chat?.title
            ?: appContext.getString(R.string.app_name)
        val text = if (showPreview) {
            messagePreview(message.content)
                .takeIf { it.isNotBlank() }
                ?: appContext.getString(R.string.notifications_new_message)
        } else {
            appContext.getString(R.string.notifications_hidden_preview)
        }
        val type = chat?.type
        val category = when {
            mention -> NotificationCenter.MessageCategory.Mention
            type is TdApi.ChatTypeSupergroup && type.isChannel ->
                NotificationCenter.MessageCategory.Channel
            type is TdApi.ChatTypeBasicGroup || type is TdApi.ChatTypeSupergroup ->
                NotificationCenter.MessageCategory.Group
            else -> NotificationCenter.MessageCategory.Private
        }
        val senderName = if (showPreview) {
            when (val sender = message.senderId) {
                is TdApi.MessageSenderUser -> userNames[sender.userId]
                is TdApi.MessageSenderChat ->
                    message.authorSignature?.takeIf { it.isNotBlank() }
                        ?: chatTitles[sender.chatId]
                else -> null
            }
        } else {
            null
        }
        val avatarPath = chat?.photo?.big?.local?.path?.takeIf { it.isNotBlank() }
        NotificationCenter.showMessage(
            context = appContext,
            chatId = message.chatId,
            title = title,
            text = text,
            senderName = senderName,
            category = category,
            avatarPath = avatarPath,
            timestamp = message.date * 1000L,
        )
    }

    private fun handleAuthorization(state: TdApi.AuthorizationState) {
        when (state) {
            is TdApi.AuthorizationStateWaitTdlibParameters -> sendTdlibParameters()
            is TdApi.AuthorizationStateWaitPhoneNumber -> {
                _authState.value = AuthState.WaitPhone
                _authError.value = null
                updateBackgroundSync(hasSession = false)
            }
            is TdApi.AuthorizationStateWaitOtherDeviceConfirmation -> {
                _authState.value = AuthState.WaitOtherDeviceConfirmation(state.link)
                _authError.value = null
                updateBackgroundSync(hasSession = false)
            }
            is TdApi.AuthorizationStateWaitCode -> {
                val info = state.codeInfo
                _authState.value = AuthState.WaitCode(
                    phoneNumber = info.phoneNumber,
                    codeLength = codeLength(info.type),
                    resendTimeout = info.timeout,
                )
                _authError.value = null
                updateBackgroundSync(hasSession = false)
            }
            is TdApi.AuthorizationStateWaitPassword -> {
                _authState.value = AuthState.WaitPassword(
                    state.passwordHint.takeIf { it.isNotBlank() },
                )
                _authError.value = null
                updateBackgroundSync(hasSession = false)
            }
            is TdApi.AuthorizationStateReady -> {
                _authState.value = AuthState.Ready
                _authError.value = null
                updateBackgroundSync(hasSession = true)
                loadProfile()
                loadChats()
                _chatFolders.value.forEach { loadFolderChats(it.id) }
            }
            is TdApi.AuthorizationStateLoggingOut -> Unit
            is TdApi.AuthorizationStateClosing -> Unit
            is TdApi.AuthorizationStateClosed -> {
                _authState.value = AuthState.Closed
                updateBackgroundSync(hasSession = false)
                if (loggingOut) {
                    loggingOut = false
                    resetState()
                    startClient()
                }
            }
            else -> {
                _authState.value = AuthState.Unsupported(state.javaClass.simpleName)
                updateBackgroundSync(hasSession = false)
            }
        }
    }

    private fun updateBackgroundSync(hasSession: Boolean) {
        val preferences = AppPreferences(appContext)
        preferences.loggedIn = hasSession
        if (hasSession && preferences.backgroundSyncEnabled) {
            NotificationSyncService.start(appContext)
        } else {
            NotificationSyncService.stop(appContext)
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

    fun loadFolderChats(folderId: Int, force: Boolean = false) {
        if (_authState.value != AuthState.Ready) {
            return
        }
        if (!force && (folderId in loadedFolderChats || folderId in loadingFolderChats)) {
            return
        }
        loadingFolderChats.add(folderId)
        send(
            TdApi.LoadChats(TdApi.ChatListFolder(folderId), 100),
            onError = { loadFolderChatsFromCache(folderId) },
        ) {
            loadFolderChatsFromCache(folderId)
        }
    }

    private fun loadFolderChatsFromCache(folderId: Int) {
        send(
            TdApi.GetChats(TdApi.ChatListFolder(folderId), 100),
            onError = {
                loadingFolderChats.remove(folderId)
                loadedFolderChats.add(folderId)
            },
        ) { result ->
            val chatIds = result.chatIds ?: LongArray(0)
            if (chatIds.isEmpty()) {
                _folderChats.update { it + (folderId to emptyList()) }
                loadingFolderChats.remove(folderId)
                loadedFolderChats.add(folderId)
                if (pendingMarkReadFolders.remove(folderId)) {
                    markFolderAsRead(folderId)
                }
                return@send
            }
            val summaries = mutableMapOf<Long, ChatSummary>()
            var pending = chatIds.size
            fun finish() {
                pending -= 1
                if (pending > 0) {
                    return
                }
                val ordered = chatIds.toList().mapNotNull { summaries[it] }
                _folderChats.update { it + (folderId to ordered) }
                loadingFolderChats.remove(folderId)
                loadedFolderChats.add(folderId)
                if (pendingMarkReadFolders.remove(folderId)) {
                    markFolderAsRead(folderId)
                }
            }
            chatIds.forEach { chatId ->
                val cached = chatCache[chatId]
                if (cached != null) {
                    summaries[chatId] = toFolderChatSummary(cached, folderId)
                        ?: toChatSummary(cached)
                    finish()
                } else {
                    send(
                        TdApi.GetChat(chatId),
                        onError = { finish() },
                    ) { chat ->
                        updateChat(chat)
                        summaries[chatId] = toFolderChatSummary(chat, folderId)
                            ?: toChatSummary(chat)
                        finish()
                    }
                }
            }
        }
    }

    fun loadChatFolder(folderId: Int, onResult: (TdApi.ChatFolder?) -> Unit) {
        send(
            TdApi.GetChatFolder(folderId),
            onError = { mainHandler.post { onResult(null) } },
        ) { folder ->
            mainHandler.post { onResult(folder) }
        }
    }

    fun saveChatFolder(
        folderId: Int?,
        folder: TdApi.ChatFolder,
        onSuccess: () -> Unit = {},
    ) {
        _settingsBusy.value = true
        _settingsError.value = null
        val onError: (TdApi.Error) -> Unit = { error ->
            _settingsBusy.value = false
            _settingsError.value = mapError(error)
        }
        val onSaved: () -> Unit = {
            _settingsBusy.value = false
            _settingsMessage.value = appContext.getString(R.string.chats_folder_saved)
            mainHandler.post { onSuccess() }
        }
        if (folderId == null) {
            send(TdApi.CreateChatFolder(folder), onError = onError) { onSaved() }
        } else {
            send(TdApi.EditChatFolder(folderId, folder), onError = onError) { onSaved() }
        }
    }

    fun deleteChatFolder(folderId: Int) {
        _settingsBusy.value = true
        _settingsError.value = null
        send(
            TdApi.DeleteChatFolder(folderId, longArrayOf()),
            onError = { error ->
                _settingsBusy.value = false
                _settingsError.value = mapError(error)
            },
        ) {
            _settingsBusy.value = false
            _settingsMessage.value = appContext.getString(R.string.chats_folder_deleted)
            _chatFolders.update { folders -> folders.filterNot { it.id == folderId } }
            _folderChats.update { it - folderId }
            folderUnreadCounts.remove(folderId)
            loadedFolderChats.remove(folderId)
            loadingFolderChats.remove(folderId)
            pendingMarkReadFolders.remove(folderId)
        }
    }

    fun markFolderAsRead(folderId: Int) {
        val chats = _folderChats.value[folderId]
        if (chats == null) {
            pendingMarkReadFolders.add(folderId)
            loadFolderChats(folderId, force = true)
            return
        }
        pendingMarkReadFolders.remove(folderId)
        chats.forEach { chat ->
            if (chat.unreadCount > 0 && chat.lastMessageId != 0L) {
                send(
                    TdApi.ViewMessages(
                        chat.id,
                        longArrayOf(chat.lastMessageId),
                        TdApi.MessageSourceChatList(),
                        true,
                    ),
                    onError = {},
                )
            }
            if (chat.isMarkedAsUnread) {
                send(TdApi.ToggleChatIsMarkedAsUnread(chat.id, false), onError = {})
            }
        }
    }

    fun shareChatFolder(
        folderId: Int,
        onError: (String) -> Unit = {},
        onReady: (String) -> Unit,
    ) {
        fun reportError(error: TdApi.Error) {
            val message = mapError(error)
            mainHandler.post { onError(message) }
        }
        send(
            TdApi.GetChatFolderInviteLinks(folderId),
            onError = ::reportError,
        ) { links ->
            val existing = links.inviteLinks.orEmpty().firstOrNull()
            if (existing != null) {
                mainHandler.post { onReady(existing.inviteLink) }
            } else {
                send(
                    TdApi.GetChatsForChatFolderInviteLink(folderId),
                    onError = ::reportError,
                ) { chats ->
                    val chatIds = chats.chatIds ?: LongArray(0)
                    if (chatIds.isEmpty()) {
                        val message = appContext.getString(
                            R.string.chats_folder_share_unavailable,
                        )
                        mainHandler.post { onError(message) }
                        return@send
                    }
                    send(
                        TdApi.CreateChatFolderInviteLink(folderId, "", chatIds),
                        onError = ::reportError,
                    ) { link ->
                        mainHandler.post { onReady(link.inviteLink) }
                    }
                }
            }
        }
    }

    fun reorderChatFolders(orderedIds: List<Int>, mainPosition: Int) {
        val byId = _chatFolders.value.associateBy { it.id }
        val reordered = orderedIds.mapNotNull { byId[it] }
        if (reordered.size == orderedIds.size) {
            _chatFolders.value = reordered
            _mainChatListPosition.value = mainPosition.coerceIn(0, reordered.size)
        }
        send(
            TdApi.ReorderChatFolders(orderedIds.toIntArray(), mainPosition),
            onError = { error -> _settingsError.value = mapError(error) },
        )
    }

    fun loadContacts(force: Boolean = false) {
        val current = _contacts.value
        if (current.isLoading || (!force && current.loaded)) {
            return
        }
        _contacts.update { it.copy(isLoading = true, error = null) }
        send(
            TdApi.GetContacts(),
            onError = { error ->
                _contacts.update { it.copy(isLoading = false, error = mapError(error)) }
            },
        ) { users ->
            val userIds = users.userIds.distinct()
            if (userIds.isEmpty()) {
                _contacts.update {
                    it.copy(contacts = emptyList(), isLoading = false, loaded = true)
                }
                return@send
            }
            val loadedContacts = mutableListOf<GlobalContactResult>()
            var pending = userIds.size
            fun finishOne() {
                pending -= 1
                if (pending == 0) {
                    _contacts.update { state ->
                        state.copy(
                            contacts = loadedContacts
                                .distinctBy(GlobalContactResult::userId)
                                .sortedBy { it.displayName.lowercase(Locale.getDefault()) },
                            isLoading = false,
                            loaded = true,
                        )
                    }
                }
            }
            userIds.forEach { userId ->
                val cached = userCache[userId]
                if (cached != null) {
                    loadedContacts += toGlobalContact(cached)
                    finishOne()
                } else {
                    send(
                        TdApi.GetUser(userId),
                        onError = { finishOne() },
                    ) { user ->
                        cacheUserName(user)
                        loadedContacts += toGlobalContact(user)
                        finishOne()
                    }
                }
            }
        }
    }

    fun addContact(
        firstName: String,
        lastName: String,
        phoneNumber: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val first = firstName.trim()
        val phone = phoneNumber.trim()
        if (first.isBlank() || phone.isBlank()) {
            return
        }
        scope.launch {
            send(
                TdApi.AddContact(
                    0L,
                    TdApi.ImportedContact(
                        phone,
                        first,
                        lastName.trim(),
                        TdApi.FormattedText("", emptyArray()),
                    ),
                    false,
                ),
                onError = { error -> mainHandler.post { onError(mapError(error)) } },
            ) {
                mainHandler.post {
                    onSuccess()
                    loadContacts(force = true)
                }
            }
        }
    }

    fun deleteContact(
        userId: Long,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        scope.launch {
            send(
                TdApi.RemoveContacts(longArrayOf(userId)),
                onError = { error -> mainHandler.post { onError(mapError(error)) } },
            ) {
                mainHandler.post {
                    onSuccess()
                    loadContacts(force = true)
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
            var pending = 5
            fun finishOne() {
                pending -= 1
                if (pending <= 0) {
                    _globalSearch.update { state ->
                        if (state.query == query) state.copy(isLoading = false) else state
                    }
                }
            }

            send(
                TdApi.SearchChats(query, null, 30),
                onError = { finishOne() },
            ) { result ->
                if (_globalSearch.value.query == query) {
                    result.chatIds.forEach { chatId -> addSearchChat(chatId, query) }
                }
                finishOne()
            }
            send(
                TdApi.SearchChatsOnServer(query, null, 30),
                onError = { finishOne() },
            ) { result ->
                if (_globalSearch.value.query == query) {
                    result.chatIds.forEach { chatId -> addSearchPublicChat(chatId, query) }
                }
                finishOne()
            }
            send(
                TdApi.SearchPublicChats(query, null),
                onError = { finishOne() },
            ) { result ->
                if (_globalSearch.value.query == query) {
                    result.chatIds.take(30).forEach { chatId -> addSearchPublicChat(chatId, query) }
                }
                finishOne()
            }
            send(
                TdApi.SearchContacts(query, 30),
                onError = { finishOne() },
            ) { users ->
                if (_globalSearch.value.query == query) {
                    users.userIds.forEach { userId -> addSearchContact(userId, query) }
                }
                finishOne()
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
                onError = { finishOne() },
            ) { result ->
                if (_globalSearch.value.query == query) {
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
                            state.copy(messages = messages)
                        } else {
                            state
                        }
                    }
                    result.messages
                        .mapNotNull { (it.senderId as? TdApi.MessageSenderUser)?.userId }
                        .distinct()
                        .forEach(::requestUserName)
                }
                finishOne()
            }
        }
    }

    private fun cacheChat(chat: TdApi.Chat) {
        chatCache[chat.id] = chat
        chatTitles[chat.id] = chat.title
        rememberGroupChat(chat)
    }

    private fun addSearchChat(chatId: Long, query: String) {
        val cached = chatCache[chatId]
        if (cached != null) {
            addSearchChatSummary(toChatSummary(cached), query)
            return
        }
        send(TdApi.GetChat(chatId), onError = {}) { chat ->
            cacheChat(chat)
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

    private fun addSearchPublicChat(chatId: Long, query: String) {
        val cached = chatCache[chatId]
        if (cached != null) {
            resolveSearchPublicChat(cached, query)
            return
        }
        send(TdApi.GetChat(chatId), onError = {}) { chat ->
            cacheChat(chat)
            resolveSearchPublicChat(chat, query)
        }
    }

    private fun resolveSearchPublicChat(chat: TdApi.Chat, query: String) {
        val summary = toChatSummary(chat)
        when (val type = chat.type) {
            is TdApi.ChatTypeSupergroup -> send(
                TdApi.GetSupergroup(type.supergroupId),
                onError = {
                    addSearchPublicSummary(summary, chatIsChannel[chat.id] ?: false, query)
                },
            ) { supergroup ->
                val username = supergroup.usernames?.activeUsernames
                    ?.firstOrNull { it.isNotBlank() }
                chatUsernames[chat.id] = username.orEmpty()
                applySupergroupState(chat.id, supergroup)
                addSearchPublicSummary(toChatSummary(chat), supergroup.isChannel, query)
            }
            is TdApi.ChatTypePrivate -> {
                val user = userCache[type.userId]
                if (user != null) {
                    chatUsernames[chat.id] = usernameFor(user).orEmpty()
                    addSearchPublicSummary(summary, false, query)
                } else {
                    send(
                        TdApi.GetUser(type.userId),
                        onError = { addSearchPublicSummary(summary, false, query) },
                    ) { resolved ->
                        cacheUserName(resolved)
                        addSearchPublicSummary(summary, false, query)
                    }
                }
            }
            else -> addSearchPublicSummary(summary, false, query)
        }
    }

    private fun addSearchPublicSummary(
        summary: ChatSummary,
        isChannel: Boolean,
        query: String,
    ) {
        val username = chatUsernames[summary.id]?.takeIf { it.isNotBlank() }
        _globalSearch.update { state ->
            if (state.query != query) {
                state
            } else {
                state.copy(
                    publicChats = (
                        state.publicChats.filterNot { it.chat.id == summary.id } +
                            GlobalChatResult(summary, username, isChannel)
                        ).sortedBy { it.chat.title.lowercase(Locale.getDefault()) },
                )
            }
        }
    }

    private fun addSearchContact(userId: Long, query: String) {
        val cached = userCache[userId]
        if (cached != null) {
            addSearchContactResult(cached, query)
            return
        }
        send(TdApi.GetUser(userId), onError = {}) { user ->
            cacheUserName(user)
            addSearchContactResult(user, query)
        }
    }

    private fun addSearchContactResult(user: TdApi.User, query: String) {
        val contact = toGlobalContact(user)
        _globalSearch.update { state ->
            if (state.query != query) {
                state
            } else {
                state.copy(
                    contacts = (state.contacts.filterNot { it.userId == user.id } + contact)
                        .sortedBy { it.displayName.lowercase(Locale.getDefault()) },
                )
            }
        }
    }

    private fun updateChat(chat: TdApi.Chat) {
        chatCache[chat.id] = chat
        chatTitles[chat.id] = chat.title
        rememberGroupChat(chat)
        (chat.type as? TdApi.ChatTypePrivate)?.userId?.let(::requestUserName)
        upsertChat(toChatSummary(chat))
    }

    private fun updateUserStatus(update: TdApi.UpdateUserStatus) {
        userStatuses[update.userId] = update.status
        userCache[update.userId]?.status = update.status
        refreshPrivateChatPresence(update.userId)
    }

    private fun refreshPrivateChatPresence(userId: Long) {
        chatCache.values.forEach { chat ->
            if ((chat.type as? TdApi.ChatTypePrivate)?.userId == userId) {
                upsertChat(toChatSummary(chat))
            }
        }
    }

    private fun updateChatAction(update: TdApi.UpdateChatAction) {
        val senderUserId = (update.senderId as? TdApi.MessageSenderUser)?.userId
        if (currentUserId != 0L && senderUserId == currentUserId) {
            return
        }
        if (chatIsChannel[update.chatId] == true) {
            return
        }
        if (update.action is TdApi.ChatActionCancel) {
            setChatAction(update.chatId, null)
            return
        }
        val actionText = chatActionText(update.action) ?: return
        val isGroup = chatCache[update.chatId]?.let { chatIsGroup(it) } == true
        val senderName = when (val sender = update.senderId) {
            is TdApi.MessageSenderUser -> userNames[sender.userId]
            is TdApi.MessageSenderChat -> chatTitles[sender.chatId]
            else -> null
        }
        val text = if (isGroup && !senderName.isNullOrBlank()) {
            appContext.getString(R.string.chat_action_named, senderName, actionText)
        } else {
            actionText
        }
        setChatAction(update.chatId, text)
    }

    private fun setChatAction(chatId: Long, text: String?) {
        chatActionJobs.remove(chatId)?.cancel()
        if (text == null) {
            _typingStates.update { it - chatId }
            return
        }
        _typingStates.update { it + (chatId to text) }
        chatActionJobs[chatId] = scope.launch {
            delay(6000L)
            _typingStates.update { current ->
                if (current[chatId] == text) current - chatId else current
            }
            chatActionJobs.remove(chatId)
        }
    }

    private fun chatActionText(action: TdApi.ChatAction): String? {
        val stringRes = when (action) {
            is TdApi.ChatActionTyping -> R.string.chat_action_typing
            is TdApi.ChatActionRecordingVoiceNote -> R.string.chat_action_recording_voice
            is TdApi.ChatActionUploadingVoiceNote -> R.string.chat_action_sending_voice
            is TdApi.ChatActionUploadingPhoto -> R.string.chat_action_sending_photo
            is TdApi.ChatActionUploadingVideo -> R.string.chat_action_sending_video
            is TdApi.ChatActionUploadingDocument -> R.string.chat_action_sending_file
            is TdApi.ChatActionChoosingSticker -> R.string.chat_action_choosing_sticker
            is TdApi.ChatActionRecordingVideoNote -> R.string.chat_action_recording_video_note
            is TdApi.ChatActionUploadingVideoNote -> R.string.chat_action_sending_video_note
            else -> return null
        }
        return appContext.getString(stringRes)
    }

    private fun chatIsGroup(chat: TdApi.Chat): Boolean {
        return chat.type is TdApi.ChatTypeBasicGroup ||
            chat.type is TdApi.ChatTypeSupergroup
    }

    private fun rememberGroupChat(chat: TdApi.Chat) {
        when (val type = chat.type) {
            is TdApi.ChatTypeSupergroup -> {
                supergroupChatIds[type.supergroupId] = chat.id
                chatIsChannel[chat.id] = type.isChannel
            }
            is TdApi.ChatTypeBasicGroup -> basicGroupChatIds[type.basicGroupId] = chat.id
            else -> Unit
        }
    }

    private fun applySupergroupState(chatId: Long, supergroup: TdApi.Supergroup) {
        chatIsChannel[chatId] = supergroup.isChannel
        chatIsForum[chatId] = supergroup.isForum
        chatIsMember[chatId] = when (val status = supergroup.status) {
            is TdApi.ChatMemberStatusCreator -> status.isMember
            is TdApi.ChatMemberStatusAdministrator -> true
            is TdApi.ChatMemberStatusMember -> true
            is TdApi.ChatMemberStatusRestricted -> status.isMember
            else -> false
        }
        val canSend = when (val status = supergroup.status) {
            is TdApi.ChatMemberStatusCreator -> status.isMember
            is TdApi.ChatMemberStatusAdministrator ->
                if (supergroup.isChannel) status.rights.canPostMessages else true
            is TdApi.ChatMemberStatusMember ->
                if (supergroup.isChannel) false else null
            is TdApi.ChatMemberStatusRestricted ->
                status.isMember && status.permissions.canSendBasicMessages
            else -> false
        }
        if (canSend == null) {
            chatCanSendMessages.remove(chatId)
        } else {
            chatCanSendMessages[chatId] = canSend
        }
        val wasJoinByRequest = chatJoinByRequest[chatId] == true
        chatJoinByRequest[chatId] = supergroup.joinByRequest
        val shouldClearPending = chatIsMember[chatId] == true ||
            (wasJoinByRequest && !supergroup.joinByRequest)
        if (shouldClearPending && pendingJoinRequests.remove(chatId) != null) {
            persistPendingJoinRequests()
        }
    }

    private fun userStatusText(status: TdApi.UserStatus?): String? {
        return when (status) {
            is TdApi.UserStatusOnline -> appContext.getString(R.string.chats_online)
            is TdApi.UserStatusOffline -> {
                if (status.wasOnline <= 0) {
                    appContext.getString(R.string.chats_last_seen_recently)
                } else {
                    lastSeenText(status.wasOnline)
                }
            }
            is TdApi.UserStatusRecently -> appContext.getString(R.string.chats_last_seen_recently)
            is TdApi.UserStatusLastWeek -> appContext.getString(R.string.chats_last_seen_last_week)
            is TdApi.UserStatusLastMonth -> appContext.getString(R.string.chats_last_seen_last_month)
            else -> null
        }
    }

    private fun lastSeenText(timestamp: Int): String {
        val diff = ((System.currentTimeMillis() / 1000L) - timestamp).coerceAtLeast(0L)
        return when {
            diff < 60L -> appContext.getString(R.string.chats_last_seen_just_now)
            diff < 3600L -> appContext.getString(
                R.string.chats_last_seen_minutes,
                diff / 60L,
            )
            diff < 86400L -> appContext.getString(
                R.string.chats_last_seen_hours,
                diff / 3600L,
            )
            diff < 7L * 86400L -> appContext.getString(
                R.string.chats_last_seen_days,
                diff / 86400L,
            )
            else -> appContext.getString(
                R.string.chats_last_seen_date,
                SimpleDateFormat("dd/MM/yy", Locale.getDefault())
                    .format(Date(timestamp * 1000L)),
            )
        }
    }

    private fun upsertChat(summary: ChatSummary) {
        _chatSummaries.update { current -> current + (summary.id to summary) }
        updateChatProfile(summary.id) {
            it.copy(
                isMember = summary.isMember,
                membershipKnown = summary.membershipKnown,
                joinByRequest = summary.joinByRequest,
                joinRequestPending = summary.joinRequestPending,
                isMuted = summary.isMuted,
            )
        }
        when {
            summary.isArchived -> {
                _chats.update { current -> current.filterNot { it.id == summary.id } }
                _archivedChats.update { current ->
                    (current.filterNot { it.id == summary.id } + summary)
                        .sortedByDescending { it.lastMessageDate }
                }
            }
            summary.order != 0L -> {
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
            else -> {
                _chats.update { current -> current.filterNot { it.id == summary.id } }
                _archivedChats.update { current -> current.filterNot { it.id == summary.id } }
            }
        }
        syncFolderChats(summary.id)
    }

    private fun syncFolderChats(chatId: Long) {
        val chat = chatCache[chatId] ?: return
        val folders = _folderChats.value
        if (folders.isEmpty()) {
            return
        }
        _folderChats.update { current ->
            var changed = false
            val next = current.toMutableMap()
            for (folderId in current.keys) {
                val existing = current[folderId].orEmpty()
                val summary = toFolderChatSummary(chat, folderId)
                val updated = if (summary == null) {
                    existing.filterNot { it.id == chatId }
                } else {
                    (existing.filterNot { it.id == chatId } + summary)
                        .sortedWith(folderChatComparator)
                }
                if (updated != existing) {
                    next[folderId] = updated
                    changed = true
                }
            }
            if (changed) next else current
        }
    }

    private fun folderPosition(chat: TdApi.Chat, folderId: Int): TdApi.ChatPosition? {
        return chat.positions?.firstOrNull {
            (it.list as? TdApi.ChatListFolder)?.chatFolderId == folderId
        }
    }

    private fun toFolderChatSummary(chat: TdApi.Chat, folderId: Int): ChatSummary? {
        val position = folderPosition(chat, folderId) ?: return null
        if (position.order == 0L) {
            return null
        }
        return toChatSummary(chat).copy(
            isPinned = position.isPinned,
            order = position.order,
        )
    }

    private fun updateChatFolders(update: TdApi.UpdateChatFolders) {
        _mainChatListPosition.value = update.mainChatListPosition
        val folders = update.chatFolders.orEmpty().map { info ->
            ChatFolderSummary(
                id = info.id,
                title = info.name?.text?.text?.takeIf { it.isNotBlank() }
                    ?: appContext.getString(R.string.chats_folder_untitled),
                icon = info.icon?.name.orEmpty(),
                colorId = info.colorId,
                isShareable = info.isShareable,
                unreadCount = folderUnreadCounts[info.id] ?: 0,
            )
        }
        _chatFolders.value = folders
        val ids = folders.mapTo(mutableSetOf()) { it.id }
        _folderChats.update { current -> current.filterKeys { it in ids } }
        loadedFolderChats.retainAll(ids)
        loadingFolderChats.retainAll(ids)
        folderUnreadCounts.keys.retainAll(ids)
        folders.forEach { loadFolderChats(it.id) }
    }

    private fun updateUnreadChatCount(update: TdApi.UpdateUnreadChatCount) {
        val list = update.chatList as? TdApi.ChatListFolder ?: return
        folderUnreadCounts[list.chatFolderId] = update.unreadCount
        _chatFolders.update { folders ->
            folders.map { folder ->
                if (folder.id == list.chatFolderId) {
                    folder.copy(unreadCount = update.unreadCount)
                } else {
                    folder
                }
            }
        }
    }

    private val folderChatComparator = compareByDescending<ChatSummary> { it.isPinned }
        .thenByDescending { it.order }
        .thenByDescending { it.lastMessageDate }
        .thenByDescending { it.id }

    private fun isSavedMessagesChat(chat: TdApi.Chat): Boolean {
        val type = chat.type as? TdApi.ChatTypePrivate ?: return false
        return currentUserId != 0L && type.userId == currentUserId
    }

    private fun draftText(draft: TdApi.DraftMessage?): String {
        val content = draft?.content as? TdApi.DraftMessageContentText ?: return ""
        return content.text.text.replace('\n', ' ').trim()
    }

    private fun toChatSummary(chat: TdApi.Chat): ChatSummary {
        val lastMessage = chat.lastMessage
        val mainPosition = chat.positions?.firstOrNull { it.list is TdApi.ChatListMain }
        val archivePosition = chat.positions?.firstOrNull { it.list is TdApi.ChatListArchive }
        val position = mainPosition ?: archivePosition
        val photoFile = chat.photo?.big ?: chat.photo?.small
        val isGroup = chatIsGroup(chat)
        val privateUserId = (chat.type as? TdApi.ChatTypePrivate)?.userId
        val userStatus = privateUserId?.let { userStatuses[it] ?: userCache[it]?.status }
        val notificationSettings = chat.notificationSettings
        val muteFor = notificationSettings?.takeIf { !it.useDefaultMuteFor }?.muteFor ?: 0
        val showPreview = notificationSettings?.let {
            if (it.useDefaultShowPreview) true else it.showPreview
        } ?: true
        val disableMentionNotifications = notificationSettings?.let {
            if (it.useDefaultDisableMentionNotifications) {
                false
            } else {
                it.disableMentionNotifications
            }
        } ?: false
        val savedMessages = isSavedMessagesChat(chat)
        val supergroupType = chat.type as? TdApi.ChatTypeSupergroup
        val isSupergroup = supergroupType != null
        val isChannel = supergroupType?.isChannel == true || chatIsChannel[chat.id] == true
        val isBasicGroup = chat.type is TdApi.ChatTypeBasicGroup
        val hasListPosition = chat.positions?.any { it.order != 0L } == true
        val membershipKnown = chatIsMember.containsKey(chat.id) ||
            ((isSupergroup || isBasicGroup) && hasListPosition)
        val isMember = chatIsMember[chat.id] ?: ((isSupergroup || isBasicGroup) && membershipKnown)
        val canSendMessages = chatCanSendMessages[chat.id]
            ?: if (isSupergroup && !membershipKnown) {
                false
            } else {
                chat.permissions.canSendBasicMessages
            }
        return ChatSummary(
            id = chat.id,
            title = if (savedMessages) {
                appContext.getString(R.string.menu_saved_messages)
            } else {
                chat.title
            },
            lastMessage = lastMessage?.let { messagePreview(it.content) }.orEmpty(),
            time = formatTime(lastMessage?.date ?: 0),
            unreadCount = chat.unreadCount,
            isGroup = isGroup,
            isSupergroup = isSupergroup,
            isChannel = isChannel,
            canSendMessages = canSendMessages,
            isMember = isMember,
            membershipKnown = membershipKnown,
            joinByRequest = chatJoinByRequest[chat.id] == true,
            joinRequestPending = isJoinRequestPending(chat.id),
            isForum = chatIsForum[chat.id] == true,
            isSavedMessages = savedMessages,
            memberCount = groupMemberCounts[chat.id] ?: 0,
            lastMessageDate = lastMessage?.date ?: 0,
            online = userStatus is TdApi.UserStatusOnline,
            presenceText = userStatusText(userStatus),
            photoFileId = photoFile?.id,
            photoPath = requestFile(photoFile, priority = 1),
            isPinned = mainPosition?.isPinned == true,
            isMarkedAsUnread = chat.isMarkedAsUnread,
            isMuted = muteFor > 0,
            muteForSeconds = muteFor,
            showPreview = showPreview,
            disableMentionNotifications = disableMentionNotifications,
            isBlocked = chat.blockList != null,
            isArchived = (archivePosition?.order ?: 0L) != 0L,
            order = position?.order ?: 0L,
            lastMessageId = lastMessage?.id ?: 0L,
            lastMessageOutgoing = lastMessage?.isOutgoing == true,
            lastMessageRead = lastMessage?.let {
                it.isOutgoing && it.id <= chat.lastReadOutboxMessageId
            } == true,
            hasScheduledMessages = chat.hasScheduledMessages,
            draft = draftText(chat.draftMessage),
            unreadMentionCount = chat.unreadMentionCount,
            unreadReactionCount = chat.unreadReactionCount,
            isSecret = chat.type is TdApi.ChatTypeSecret,
            messageAutoDeleteTime = chat.messageAutoDeleteTime,
        )
    }

    private fun toChatMessage(message: TdApi.Message): ChatMessage {
        val outgoing = message.isOutgoing
        val (senderId, senderName) = if (outgoing) {
            null to null
        } else {
            senderInfo(message.senderId)
        }
        val reply = message.replyTo as? TdApi.MessageReplyToMessage
        val replyText = reply?.let { messagePreview(it.content) }
        val lastReadOutbox = chatCache[message.chatId]?.lastReadOutboxMessageId ?: 0L
        val formattedText = when (val content = message.content) {
            is TdApi.MessageText -> content.text
            else -> messageContentCaption(content)
        }
        val linkPreview = (message.content as? TdApi.MessageText)
            ?.linkPreview
            ?.let(::toChatLinkPreview)
        val media = mediaFor(message.content)
        return ChatMessage(
            id = message.id,
            chatId = message.chatId,
            senderId = senderId,
            senderName = senderName,
            text = messagePreview(message.content),
            time = formatTime(message.date),
            dateSeconds = message.date,
            isForwarded = message.forwardInfo != null,
            forwardedFrom = message.forwardInfo?.origin
                ?.let(::replySenderName)
                ?.takeIf { it.isNotBlank() },
            outgoing = outgoing,
            read = outgoing && message.id <= lastReadOutbox,
            replyToSender = reply?.origin?.let { replySenderName(it) },
            replyToText = replyText?.takeIf { it.isNotBlank() },
            replyToMediaKind = reply?.content?.let { mediaKindFor(it) },
            replyToMessageId = reply?.messageId,
            replyToChatId = reply?.chatId,
            replyToQuoteText = reply?.quote?.text?.text?.takeIf { it.isNotBlank() },
            replyToQuoteEntities = reply?.quote?.text?.entities
                ?.mapNotNull(::toChatTextEntity)
                .orEmpty(),
            textEntities = formattedText
                ?.entities
                ?.mapNotNull(::toChatTextEntity)
                .orEmpty(),
            canBeQuoted = formattedText?.text?.isNotBlank() == true,
            media = media,
            albumId = message.mediaAlbumId,
            poll = pollFor(message.content),
            linkPreview = linkPreview,
            botKeyboard = botKeyboardFor(message.replyMarkup),
            senderPhotoFileId = senderId?.let { userPhotoIds[it] },
            senderPhotoPath = senderId?.let { userPhotoPaths[it] },
            isPinned = message.isPinned,
            reactions = toMessageReactions(message.interactionInfo),
            viewCount = message.interactionInfo?.viewCount ?: 0,
            forwardCount = message.interactionInfo?.forwardCount ?: 0,
            commentCount = message.interactionInfo?.replyInfo?.replyCount ?: 0,
            isChannelPost = message.isChannelPost,
            commentsAvailable = message.interactionInfo?.replyInfo != null,
            forumTopicId = (message.topicId as? TdApi.MessageTopicForum)
                ?.forumTopicId
                ?: 0,
            sendState = when (message.sendingState) {
                is TdApi.MessageSendingStatePending -> MessageSendState.Sending
                is TdApi.MessageSendingStateFailed -> MessageSendState.Failed
                else -> MessageSendState.Sent
            },
            canRetry = (message.sendingState as? TdApi.MessageSendingStateFailed)
                ?.canRetry
                ?: true,
            upload = uploadForMessage(message),
        )
    }

    private fun toMessageReactions(info: TdApi.MessageInteractionInfo?): List<MessageReaction> {
        return toMessageReactions(info?.reactions?.reactions)
    }

    private fun toMessageReactions(reactions: Array<out TdApi.MessageReaction>?): List<MessageReaction> {
        return reactions.orEmpty().mapNotNull { reaction ->
            when (val type = reaction.type) {
                is TdApi.ReactionTypeEmoji -> MessageReaction(
                    emoji = type.emoji,
                    count = reaction.totalCount,
                    isChosen = reaction.isChosen,
                )
                is TdApi.ReactionTypeCustomEmoji -> MessageReaction(
                    emoji = "✨",
                    count = reaction.totalCount,
                    isChosen = reaction.isChosen,
                    customEmojiId = type.customEmojiId,
                )
                else -> null
            }
        }
    }

    private fun replySenderName(origin: TdApi.MessageOrigin?): String? {
        return when (origin) {
            is TdApi.MessageOriginUser -> {
                userNames[origin.senderUserId]?.takeIf { it.isNotBlank() }
                    ?: userCache[origin.senderUserId]?.let(::displayName)
            }
            is TdApi.MessageOriginChat -> {
                origin.authorSignature.takeIf { it.isNotBlank() }
                    ?: chatCache[origin.senderChatId]?.title
            }
            is TdApi.MessageOriginChannel -> {
                origin.authorSignature.takeIf { it.isNotBlank() }
                    ?: chatCache[origin.chatId]?.title
            }
            is TdApi.MessageOriginHiddenUser -> {
                origin.senderName.takeIf { it.isNotBlank() }
            }
            else -> null
        }
    }

    private fun largestPhotoFile(photo: TdApi.Photo?): TdApi.File? {
        return photo?.sizes
            .orEmpty()
            .maxByOrNull { it.width.toLong() * it.height.toLong() }
            ?.photo
    }

    private fun toChatLinkPreview(preview: TdApi.LinkPreview): ChatLinkPreview? {
        val imageFile = when (val type = preview.type) {
            is TdApi.LinkPreviewTypePhoto -> largestPhotoFile(type.photo)
            is TdApi.LinkPreviewTypeArticle -> largestPhotoFile(type.photo)
            is TdApi.LinkPreviewTypeApp -> largestPhotoFile(type.photo)
            is TdApi.LinkPreviewTypeVideo -> largestPhotoFile(type.cover)
            is TdApi.LinkPreviewTypeAnimation -> type.animation.thumbnail?.file
            is TdApi.LinkPreviewTypeDocument -> type.document.thumbnail?.file
            is TdApi.LinkPreviewTypeEmbeddedVideoPlayer -> largestPhotoFile(type.thumbnail)
            is TdApi.LinkPreviewTypeEmbeddedAnimationPlayer -> largestPhotoFile(type.thumbnail)
            is TdApi.LinkPreviewTypeSticker -> type.sticker.thumbnail?.file
            else -> null
        }
        val title = preview.title.trim()
        val description = preview.description?.text?.trim().orEmpty()
        val siteName = preview.siteName.trim()
        if (title.isEmpty() && description.isEmpty() && siteName.isEmpty() && imageFile == null) {
            return null
        }
        return ChatLinkPreview(
            url = preview.url,
            displayUrl = preview.displayUrl.trim().ifBlank { preview.url },
            siteName = siteName,
            title = title,
            description = description,
            imageFileId = imageFile?.id,
            imagePath = requestFile(imageFile, priority = 12),
            hasLargeMedia = preview.hasLargeMedia,
            showAboveText = preview.showAboveText,
        )
    }

    private fun mediaKindFor(content: TdApi.MessageContent?): ChatMediaKind? {
        return when (content) {
            is TdApi.MessagePhoto -> ChatMediaKind.Photo
            is TdApi.MessageSticker -> ChatMediaKind.Sticker
            is TdApi.MessageVoiceNote -> ChatMediaKind.Voice
            is TdApi.MessageVideo -> ChatMediaKind.Video
            is TdApi.MessageVideoNote -> ChatMediaKind.VideoNote
            is TdApi.MessageAnimation -> ChatMediaKind.Animation
            is TdApi.MessageExpiredPhoto -> ChatMediaKind.Photo
            is TdApi.MessageExpiredVideo -> ChatMediaKind.Video
            is TdApi.MessageAudio -> ChatMediaKind.Audio
            is TdApi.MessageDocument -> ChatMediaKind.Document
            else -> null
        }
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
        userCache[user.id] = user
        user.status?.let {
            userStatuses[user.id] = it
            refreshPrivateChatPresence(user.id)
        }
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
        updateProfilesForUser(user)
        updateContactsForUser(user)
    }

    private fun updateContactsForUser(user: TdApi.User) {
        _contacts.update { state ->
            if (state.contacts.none { it.userId == user.id }) {
                state
            } else {
                state.copy(
                    contacts = (
                        state.contacts.filterNot { it.userId == user.id } +
                            toGlobalContact(user)
                        ).sortedBy { it.displayName.lowercase(Locale.getDefault()) },
                )
            }
        }
    }

    private fun updateProfilesForUser(user: TdApi.User) {
        val name = displayName(user)
        val username = usernameFor(user)
        val phone = user.phoneNumber?.takeIf { it.isNotBlank() }
        val deleted = isDeletedUser(user)
        val photoFile = user.profilePhoto?.big ?: user.profilePhoto?.small
        val photoPath = photoFile?.let { filePaths[it.id] } ?: requestFile(photoFile, priority = 8)
        _chatProfiles.update { profiles ->
            profiles.mapValues { (key, profile) ->
                var updated = profile
                if (key == -user.id) {
                    updated = updated.copy(
                        title = name,
                        username = username,
                        phoneNumber = phone,
                        photoFileId = photoFile?.id,
                        photoPath = photoPath,
                        isDeleted = deleted,
                    )
                }
                if (profile.members.any { it.userId == user.id }) {
                    updated = updated.copy(
                        members = updated.members.map { member ->
                            if (member.userId == user.id) {
                                member.copy(
                                    displayName = name,
                                    username = username,
                                    phoneNumber = phone,
                                    photoFileId = photoFile?.id,
                                    photoPath = photoPath,
                                    isDeleted = deleted,
                                )
                            } else {
                                member
                            }
                        },
                    )
                }
                updated
            }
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

    private fun setMessageSendState(chatId: Long, messageId: Long, state: MessageSendState) {
        _messages.update { allMessages ->
            val current = allMessages[chatId] ?: return@update allMessages
            allMessages + (
                chatId to current.map { message ->
                    if (message.id == messageId) {
                        message.copy(sendState = state)
                    } else {
                        message
                    }
                }
                )
        }
    }

    private fun updateMessageContent(update: TdApi.UpdateMessageContent) {
        val text = messagePreview(update.newContent)
        val media = mediaFor(update.newContent)
        val poll = pollFor(update.newContent)
        _messages.update { allMessages ->
            val current = allMessages[update.chatId].orEmpty()
            allMessages + (
                update.chatId to current.map { message ->
                    if (message.id == update.messageId) {
                        message.copy(text = text, media = media, poll = poll)
                    } else {
                        message
                    }
                }
                )
        }
    }

    private fun updateMessageInteractionInfo(update: TdApi.UpdateMessageInteractionInfo) {
        val info = update.interactionInfo
        _messages.update { allMessages ->
            val current = allMessages[update.chatId] ?: return@update allMessages
            allMessages + (
                update.chatId to current.map { message ->
                    if (message.id == update.messageId) {
                        message.copy(
                            reactions = toMessageReactions(info),
                            viewCount = info?.viewCount ?: 0,
                            forwardCount = info?.forwardCount ?: 0,
                            commentCount = info?.replyInfo?.replyCount ?: 0,
                            commentsAvailable = info?.replyInfo != null,
                        )
                    } else {
                        message
                    }
                }
                )
        }
    }

    private fun updateMessageReactions(
        chatId: Long,
        messageId: Long,
        reactions: List<MessageReaction>,
    ) {
        _messages.update { allMessages ->
            val current = allMessages[chatId] ?: return@update allMessages
            allMessages + (
                chatId to current.map { message ->
                    if (message.id == messageId) {
                        message.copy(reactions = reactions)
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

    private fun clearPickerCaches() {
        stickerPacksCache = null
        stickerPackItemsCache.clear()
        savedAnimationsCache = null
        emojiCategoriesCache = null
    }

    private fun resetState() {
        chatCache.clear()
        chatTitles.clear()
        userNames.clear()
        userCache.clear()
        userStatuses.clear()
        lastTypingSentAt.clear()
        chatActionJobs.values.forEach { it.cancel() }
        chatActionJobs.clear()
        chatUsernames.clear()
        chatIsChannel.clear()
        chatIsForum.clear()
        chatIsMember.clear()
        chatJoinByRequest.clear()
        pendingJoinRequests.clear()
        persistPendingJoinRequests()
        chatCanSendMessages.clear()
        supergroupChatIds.clear()
        basicGroupChatIds.clear()
        chatLinkedChatIds.clear()
        loadedMessageChats.clear()
        refreshingHistoryChats.clear()
        currentUserId = 0L
        filePaths.clear()
        downloadingFiles.clear()
        uploadFileIds.clear()
        clearPickerCaches()
        userPhotoIds.clear()
        userPhotoPaths.clear()
        groupMemberCounts.clear()
        loadedChatDetails.clear()
        loadingProfiles.clear()
        _chatProfiles.value = emptyMap()
        _forumTopics.value = emptyMap()
        _profile.value = null
        _chats.value = emptyList()
        _chatSummaries.value = emptyMap()
        _archivedChats.value = emptyList()
        _chatFolders.value = emptyList()
        _mainChatListPosition.value = 0
        _folderChats.value = emptyMap()
        folderUnreadCounts.clear()
        loadedFolderChats.clear()
        loadingFolderChats.clear()
        pendingMarkReadFolders.clear()
        _archivedLoading.value = false
        _globalSearch.value = GlobalSearchState()
        _contacts.value = ContactsState()
        _messages.value = emptyMap()
        _typingStates.value = emptyMap()
        _connectionStatus.value = ConnectionStatus.Loading
        _authState.value = AuthState.Starting
        _sessions.value = emptyList()
        _sessionsLoading.value = false
        _storage.value = null
        _storageLoading.value = false
        _proxies.value = emptyList()
        _proxiesLoading.value = false
        _tdlibVersion.value = ""
        _twoStepEnabled.value = null
        _twoStepState.value = null
        _privacyRules.value = emptyMap()
        _privacyLoading.value = false
        _privacyUpdating.value = null
        _settingsBusy.value = false
        _settingsMessage.value = null
        _settingsError.value = null
        _historyStates.value = emptyMap()
    }

    fun loadChatProfile(chatId: Long) {
        if (chatId in loadingProfiles) {
            return
        }
        val chat = chatCache[chatId]
        if (chat == null) {
            loadingProfiles.add(chatId)
            send(TdApi.GetChat(chatId), onError = { finishProfile(chatId) }) { resolved ->
                updateChat(resolved)
                loadingProfiles.remove(chatId)
                loadChatProfile(chatId)
            }
            return
        }
        loadingProfiles.add(chatId)
        val summary = toChatSummary(chat)
        _chatProfiles.update { profiles ->
            val current = profiles[chatId]
            profiles + (
                chatId to (current ?: ChatProfile(
                    key = chatId,
                    title = summary.title,
                    photoFileId = summary.photoFileId,
                    photoPath = summary.photoPath,
                    isGroup = summary.isGroup && !summary.isChannel,
                    isChannel = summary.isChannel,
                    isMember = summary.isMember,
                    membershipKnown = summary.membershipKnown,
                    joinByRequest = summary.joinByRequest,
                    joinRequestPending = summary.joinRequestPending,
                    isMuted = summary.isMuted,
                    isSavedMessages = summary.isSavedMessages,
                ))
                )
        }
        when (val type = chat.type) {
            is TdApi.ChatTypePrivate -> {
                val userId = type.userId
                updateChatProfile(chatId) {
                    it.copy(identifier = "ID $userId", isGroup = false, isChannel = false)
                }
                loadUserProfileDetails(chatId, userId)
            }
            is TdApi.ChatTypeBasicGroup -> {
                val groupId = type.basicGroupId
                updateChatProfile(chatId) {
                    it.copy(
                        identifier = "ID $groupId",
                        isGroup = true,
                        isChannel = false,
                        permissions = toPermissionsState(chat.permissions),
                    )
                }
                send(
                    TdApi.GetBasicGroup(groupId),
                    onError = { finishProfile(chatId) },
                ) { group ->
                    updateChatProfile(chatId) {
                        it.copy(memberCount = group.memberCount)
                    }
                    applyCurrentUserStatus(chatId, group.status, basicGroup = true)
                    send(
                        TdApi.GetBasicGroupFullInfo(groupId),
                        onError = { finishProfile(chatId) },
                    ) { info ->
                        updateChatProfile(chatId) {
                            it.copy(
                                description = info.description.takeIf { text -> text.isNotBlank() },
                                memberCount = info.members?.size ?: group.memberCount,
                                canManage = it.canManage ||
                                    info.creatorUserId == currentUserId,
                                canGetMembers = info.members != null,
                                membersOffset = info.members?.size ?: 0,
                                membersHasMore = false,
                                isForum = false,
                                linkedChatId = null,
                            )
                        }
                        addProfileMembers(chatId, info.members)
                        loadChatAdministrators(chatId)
                        finishProfile(chatId)
                    }
                }
            }
            is TdApi.ChatTypeSupergroup -> {
                val supergroupId = type.supergroupId
                updateChatProfile(chatId) {
                    it.copy(
                        identifier = "ID $supergroupId",
                        isGroup = true,
                        permissions = toPermissionsState(chat.permissions),
                    )
                }
                send(
                    TdApi.GetSupergroup(supergroupId),
                    onError = { finishProfile(chatId) },
                ) { supergroup ->
                    val username = supergroup.usernames?.activeUsernames
                        ?.firstOrNull { it.isNotBlank() }
                    chatUsernames[chatId] = username.orEmpty()
                    applySupergroupState(chatId, supergroup)
                    updateChatProfile(chatId) {
                        it.copy(
                            username = username,
                            memberCount = supergroup.memberCount,
                            isChannel = supergroup.isChannel,
                            isGroup = !supergroup.isChannel,
                            isForum = supergroup.isForum,
                        )
                    }
                    applyCurrentUserStatus(chatId, supergroup.status)
                    loadChatAdministrators(chatId)
                    send(
                        TdApi.GetSupergroupFullInfo(supergroupId),
                        onError = { finishProfile(chatId) },
                    ) { info ->
                        updateChatProfile(chatId) {
                            it.copy(
                                description = info.description.takeIf { text -> text.isNotBlank() },
                                memberCount = info.memberCount,
                                linkedChatId = info.linkedChatId.takeIf { id -> id != 0L },
                                isForum = supergroup.isForum,
                                canGetMembers = info.canGetMembers,
                                membersLoading = info.canGetMembers,
                            )
                        }
                        chatLinkedChatIds[chatId] = info.linkedChatId
                        if (info.canGetMembers) {
                            send(
                                TdApi.GetSupergroupMembers(
                                    supergroupId,
                                    TdApi.SupergroupMembersFilterRecent(),
                                    0,
                                    MEMBER_PAGE_SIZE,
                                ),
                                onError = {
                                    updateChatProfile(chatId) {
                                        it.copy(membersLoading = false)
                                    }
                                    finishProfile(chatId)
                                },
                            ) { members ->
                                val loaded = members.members.orEmpty()
                                addProfileMembers(chatId, loaded)
                                updateChatProfile(chatId) {
                                    it.copy(
                                        membersLoading = false,
                                        membersOffset = loaded.size,
                                        membersHasMore = loaded.size >= MEMBER_PAGE_SIZE,
                                    )
                                }
                                finishProfile(chatId)
                            }
                        } else {
                            finishProfile(chatId)
                        }
                    }
                }
            }
            else -> finishProfile(chatId)
        }
    }

    fun loadMoreChatMembers(chatId: Long) {
        val profile = _chatProfiles.value[chatId] ?: return
        if (!profile.canGetMembers || profile.membersLoading || !profile.membersHasMore) {
            return
        }
        val chat = chatCache[chatId] ?: return
        val type = chat.type as? TdApi.ChatTypeSupergroup ?: return
        val offset = profile.membersOffset
        updateChatProfile(chatId) { it.copy(membersLoading = true) }
        send(
            TdApi.GetSupergroupMembers(
                type.supergroupId,
                TdApi.SupergroupMembersFilterRecent(),
                offset,
                MEMBER_PAGE_SIZE,
            ),
            onError = {
                updateChatProfile(chatId) { it.copy(membersLoading = false) }
            },
        ) { members ->
            val loaded = members.members.orEmpty()
            addProfileMembers(chatId, loaded)
            updateChatProfile(chatId) {
                it.copy(
                    membersLoading = false,
                    membersOffset = offset + loaded.size,
                    membersHasMore = loaded.size >= MEMBER_PAGE_SIZE,
                )
            }
        }
    }

    fun searchChatMembers(
        chatId: Long,
        query: String,
        onResult: (List<Long>) -> Unit,
    ) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            mainHandler.post { onResult(emptyList()) }
            return
        }
        val chat = chatCache[chatId]
        if (chat == null) {
            mainHandler.post { onResult(emptyList()) }
            return
        }
        fun deliver(members: Array<out TdApi.ChatMember>?) {
            addProfileMembers(chatId, members)
            mainHandler.post { onResult(chatMemberUserIds(members)) }
        }
        when (val type = chat.type) {
            is TdApi.ChatTypeSupergroup -> send(
                TdApi.GetSupergroupMembers(
                    type.supergroupId,
                    TdApi.SupergroupMembersFilterSearch(trimmed),
                    0,
                    MEMBER_SEARCH_LIMIT,
                ),
                onError = { mainHandler.post { onResult(emptyList()) } },
            ) { result ->
                deliver(result.members)
            }
            is TdApi.ChatTypeBasicGroup -> send(
                TdApi.SearchChatMembers(chatId, trimmed, MEMBER_SEARCH_LIMIT, null),
                onError = { mainHandler.post { onResult(emptyList()) } },
            ) { result ->
                deliver(result.members)
            }
            else -> mainHandler.post { onResult(emptyList()) }
        }
    }

    fun loadUserProfile(userId: Long) {
        val key = -userId
        if (key in loadingProfiles) {
            return
        }
        loadingProfiles.add(key)
        val cached = userCache[userId]
        _chatProfiles.update { profiles ->
            val current = profiles[key]
            profiles + (
                key to (current ?: ChatProfile(
                    key = key,
                    title = cached?.let { displayName(it) }
                        ?: appContext.getString(R.string.chat_profile_member_unknown),
                    username = cached?.let { usernameFor(it) },
                    phoneNumber = cached?.phoneNumber?.takeIf { it.isNotBlank() },
                    photoFileId = cached?.let { user ->
                        (user.profilePhoto?.big ?: user.profilePhoto?.small)?.id
                    },
                    photoPath = cached?.let { user ->
                        requestFile(user.profilePhoto?.big ?: user.profilePhoto?.small, priority = 8)
                    },
                    identifier = "ID $userId",
                    isDeleted = cached?.let(::isDeletedUser) ?: false,
                ))
                )
        }
        loadUserProfileDetails(key, userId)
    }

    private fun loadUserProfileDetails(key: Long, userId: Long) {
        val cached = userCache[userId]
        if (cached != null) {
            applyUserToProfile(key, cached)
        } else {
            send(TdApi.GetUser(userId), onError = { finishProfile(key) }) { user ->
                cacheUserName(user)
                applyUserToProfile(key, user)
            }
        }
        send(
            TdApi.GetUserFullInfo(userId),
            onError = { finishProfile(key) },
        ) { info ->
            updateChatProfile(key) {
                it.copy(
                    bio = info.bio?.text?.takeIf { text -> text.isNotBlank() },
                    music = info.firstProfileAudio?.let(::audioLabel),
                )
            }
            val personalChatId = info.personalChatId
            if (personalChatId != 0L) {
                send(TdApi.GetChat(personalChatId), onError = { finishProfile(key) }) { chat ->
                    updateChat(chat)
                    updateChatProfile(key) {
                        it.copy(pinnedChannel = chat.title.takeIf { title -> title.isNotBlank() })
                    }
                    finishProfile(key)
                }
            } else {
                finishProfile(key)
            }
        }
    }

    private fun applyUserToProfile(key: Long, user: TdApi.User) {
        val photoFile = user.profilePhoto?.big ?: user.profilePhoto?.small
        updateChatProfile(key) {
            it.copy(
                title = displayName(user),
                username = usernameFor(user),
                phoneNumber = user.phoneNumber?.takeIf { phone -> phone.isNotBlank() },
                photoFileId = photoFile?.id,
                photoPath = requestFile(photoFile, priority = 8),
                identifier = "ID ${user.id}",
                isGroup = false,
                isChannel = false,
                isDeleted = isDeletedUser(user),
            )
        }
    }

    private fun addProfileMembers(chatId: Long, members: Array<out TdApi.ChatMember>?) {
        members.orEmpty().forEach { member ->
            (member.memberId as? TdApi.MessageSenderUser)?.let { sender ->
                addProfileMember(
                    chatId = chatId,
                    userId = sender.userId,
                    status = member.status,
                    tag = member.tag,
                )
            }
        }
    }

    private fun chatMemberUserIds(members: Array<out TdApi.ChatMember>?): List<Long> {
        return members.orEmpty().mapNotNull { member ->
            (member.memberId as? TdApi.MessageSenderUser)?.userId
        }
    }

    private fun addProfileMember(
        chatId: Long,
        userId: Long,
        status: TdApi.ChatMemberStatus? = null,
        tag: String? = null,
    ) {
        val existing = _chatProfiles.value[chatId]?.members?.any { it.userId == userId } == true
        val isOwner = status is TdApi.ChatMemberStatusCreator
        val isAdministrator = status is TdApi.ChatMemberStatusAdministrator
        val canBeEdited = (status as? TdApi.ChatMemberStatusAdministrator)?.canBeEdited == true
        if (!existing) {
            val cached = userCache[userId]
            val photoFile = cached?.profilePhoto?.big ?: cached?.profilePhoto?.small
            updateChatProfile(chatId) {
                it.copy(
                    members = it.members + ChatProfileMember(
                        userId = userId,
                        displayName = userNames[userId]?.takeIf { name -> name.isNotBlank() }
                            ?: cached?.let(::displayName)
                            ?: appContext.getString(R.string.chat_profile_member_unknown),
                        username = cached?.let { usernameFor(it) },
                        phoneNumber = cached?.phoneNumber?.takeIf { phone -> phone.isNotBlank() },
                        photoFileId = photoFile?.id,
                        photoPath = cached?.let { requestFile(photoFile, priority = 12) },
                        isDeleted = cached?.let(::isDeletedUser) ?: false,
                        isAdministrator = isAdministrator,
                        isOwner = isOwner,
                        canBeEdited = canBeEdited,
                    ),
                )
            }
        } else if (status != null) {
            updateProfileMember(chatId, userId) {
                it.copy(
                    isAdministrator = isAdministrator,
                    isOwner = isOwner,
                    canBeEdited = canBeEdited,
                )
            }
        }
        if (userCache.containsKey(userId)) {
            cacheUserName(userCache.getValue(userId))
        } else {
            send(TdApi.GetUser(userId), onError = {}) { user ->
                cacheUserName(user)
            }
        }
    }

    private fun updateProfileMember(
        chatId: Long,
        userId: Long,
        transform: (ChatProfileMember) -> ChatProfileMember,
    ) {
        updateChatProfile(chatId) { profile ->
            profile.copy(
                members = profile.members.map { member ->
                    if (member.userId == userId) transform(member) else member
                },
            )
        }
    }

    private fun applyCurrentUserStatus(
        chatId: Long,
        status: TdApi.ChatMemberStatus?,
        basicGroup: Boolean = false,
    ) {
        val rights = (status as? TdApi.ChatMemberStatusAdministrator)?.rights
        val isCreator = status is TdApi.ChatMemberStatusCreator
        val isAdministrator = status is TdApi.ChatMemberStatusAdministrator
        val admin = basicGroup && (isCreator || isAdministrator)
        val isMember = when (status) {
            is TdApi.ChatMemberStatusCreator -> status.isMember
            is TdApi.ChatMemberStatusAdministrator -> true
            is TdApi.ChatMemberStatusMember -> true
            is TdApi.ChatMemberStatusRestricted -> status.isMember
            else -> false
        }
        chatIsMember[chatId] = isMember
        if (isMember && pendingJoinRequests.remove(chatId) != null) {
            persistPendingJoinRequests()
        }
        updateChatProfile(chatId) {
            it.copy(
                canManage = isCreator || admin || rights?.canChangeInfo == true,
                canManageMembers = isCreator || admin || rights?.canInviteUsers == true,
                canPromoteMembers = isCreator || admin || rights?.canPromoteMembers == true,
                canPinMessages = isCreator || admin || rights?.canPinMessages == true,
                canCreateTopics = isCreator || admin || rights?.canManageTopics == true,
                canPostMessages = isCreator || admin || rights?.canPostMessages == true,
                isMember = isMember,
                membershipKnown = true,
                joinByRequest = chatJoinByRequest[chatId] == true,
                joinRequestPending = !isMember && isJoinRequestPending(chatId),
            )
        }
    }

    private fun loadChatAdministrators(chatId: Long) {
        send(TdApi.GetChatAdministrators(chatId), onError = {}) { result ->
            val administrators = result.administrators.mapNotNull { admin ->
                addProfileMember(chatId, admin.userId)
                val member = _chatProfiles.value[chatId]
                    ?.members
                    ?.firstOrNull { it.userId == admin.userId }
                    ?: return@mapNotNull null
                member.copy(
                    isAdministrator = true,
                    isOwner = admin.isOwner,
                    canBeEdited = admin.canBeEdited,
                )
            }
            updateChatProfile(chatId) {
                it.copy(administrators = administrators)
            }
            result.administrators.forEach { admin ->
                updateProfileMember(chatId, admin.userId) { member ->
                    member.copy(
                        isAdministrator = true,
                        isOwner = admin.isOwner,
                        canBeEdited = admin.canBeEdited,
                    )
                }
            }
        }
    }

    fun loadForumTopics(chatId: Long) {
        send(
            TdApi.GetForumTopics(chatId, "", 0L, false, false, 0, 0L, 0, 100),
            onError = {},
        ) { result ->
            val topics = result.topics.orEmpty().map { topic ->
                ForumTopicSummary(
                    id = topic.info.forumTopicId,
                    chatId = chatId,
                    name = topic.info.name,
                    unreadCount = topic.unreadCount,
                    isClosed = topic.info.isClosed,
                    isGeneral = topic.info.isGeneral,
                    isPinned = topic.isPinned,
                    lastMessageId = topic.lastMessage?.id ?: 0L,
                )
            }
            _forumTopics.update { all -> all + (chatId to topics) }
        }
    }

    fun loadForumTopicHistory(chatId: Long, topicId: Int) {
        send(
            TdApi.GetForumTopicHistory(chatId, topicId, 0L, 0, 100),
            onError = {},
        ) { result ->
            val loaded = result.messages.map(::toChatMessage).reversed()
            if (loaded.isNotEmpty()) {
                _messages.update { allMessages ->
                    val existing = allMessages[chatId].orEmpty()
                    allMessages + (
                        chatId to (existing + loaded)
                            .distinctBy { it.id }
                            .sortedBy { it.id }
                        )
                }
                loaded.mapNotNull { it.senderId }.distinct().forEach(::requestUserName)
            }
        }
    }

    fun createForumTopic(
        chatId: Long,
        name: String,
        onResult: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return
        }
        send(
            TdApi.CreateForumTopic(chatId, trimmed, false, null),
            onError = { error -> mainHandler.post { onError(mapError(error)) } },
        ) {
            loadForumTopics(chatId)
            mainHandler.post(onResult)
        }
    }

    fun editForumTopic(
        chatId: Long,
        topicId: Int,
        name: String,
        onResult: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return
        }
        send(
            TdApi.EditForumTopic(chatId, topicId, trimmed, false, 0L),
            onError = { error -> mainHandler.post { onError(mapError(error)) } },
        ) {
            loadForumTopics(chatId)
            mainHandler.post(onResult)
        }
    }

    fun deleteForumTopic(
        chatId: Long,
        topicId: Int,
        onResult: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        send(
            TdApi.DeleteForumTopic(chatId, topicId),
            onError = { error -> mainHandler.post { onError(mapError(error)) } },
        ) {
            loadForumTopics(chatId)
            mainHandler.post(onResult)
        }
    }

    private fun inputTopic(topicId: Int?): TdApi.MessageTopic? {
        return topicId?.let { TdApi.MessageTopicForum(it) }
    }

    private fun toPermissionsState(permissions: TdApi.ChatPermissions?): ChatPermissionsState? {        return permissions?.let {
            ChatPermissionsState(
                canSendBasicMessages = it.canSendBasicMessages,
                canSendMedia = it.canSendAudios || it.canSendDocuments ||
                    it.canSendPhotos || it.canSendVideos ||
                    it.canSendVideoNotes || it.canSendVoiceNotes ||
                    it.canSendOtherMessages,
                canSendPolls = it.canSendPolls,
                canAddLinkPreviews = it.canAddLinkPreviews,
                canReactToMessages = it.canReactToMessages,
                canChangeInfo = it.canChangeInfo,
                canInviteUsers = it.canInviteUsers,
                canPinMessages = it.canPinMessages,
                canCreateTopics = it.canCreateTopics,
            )
        }
    }

    private fun updateChatProfile(key: Long, transform: (ChatProfile) -> ChatProfile) {
        _chatProfiles.update { profiles ->
            val current = profiles[key] ?: return@update profiles
            profiles + (key to transform(current))
        }
    }

    private fun finishProfile(key: Long) {
        loadingProfiles.remove(key)
        updateChatProfile(key) { it.copy(isLoading = false) }
    }

    private fun audioLabel(audio: TdApi.Audio): String? {
        val title = audio.title.takeIf { it.isNotBlank() }
        val performer = audio.performer.takeIf { it.isNotBlank() }
        return when {
            performer != null && title != null -> "$performer · $title"
            title != null -> title
            performer != null -> performer
            audio.fileName.isNotBlank() -> audio.fileName
            else -> null
        }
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
                onError = { loadedChatDetails.remove(chatId) },
            ) { group ->
                groupMemberCounts[chatId] = group.memberCount
                applyCurrentUserStatus(chatId, group.status, basicGroup = true)
                chatCache[chatId]?.let { upsertChat(toChatSummary(it)) }
            }
            is TdApi.ChatTypeSupergroup -> send(
                TdApi.GetSupergroup(type.supergroupId),
                onError = { loadedChatDetails.remove(chatId) },
            ) { group ->
                groupMemberCounts[chatId] = group.memberCount
                applySupergroupState(chatId, group)
                chatCache[chatId]?.let { upsertChat(toChatSummary(it)) }
                send(
                    TdApi.GetSupergroupFullInfo(type.supergroupId),
                    onError = {},
                ) { info ->
                    chatLinkedChatIds[chatId] = info.linkedChatId
                }
            }
            else -> Unit
        }
    }

    fun downloadFile(fileId: Int, onResult: (String?) -> Unit) {
        val existing = filePaths[fileId]
        if (!existing.isNullOrBlank() && File(existing).exists()) {
            onResult(existing)
            return
        }
        synchronized(downloadCallbacks) {
            downloadCallbacks.getOrPut(fileId) { mutableListOf() }.add(onResult)
        }
        if (downloadingFiles.add(fileId)) {
            send(
                TdApi.DownloadFile(fileId, 16, 0, 0, false),
                onError = { finishDownload(fileId, null) },
            ) { file ->
                val path = file.local
                    ?.takeIf { it.isDownloadingCompleted }
                    ?.path
                    ?.takeIf { it.isNotBlank() }
                if (path != null) {
                    applyFilePath(fileId, path)
                    finishDownload(fileId, path)
                }
            }
        }
    }

    private fun finishDownload(fileId: Int, path: String?) {
        val callbacks = synchronized(downloadCallbacks) {
            downloadCallbacks.remove(fileId)
        }
        if (callbacks.isNullOrEmpty()) {
            return
        }
        mainHandler.post { callbacks.forEach { callback -> callback(path) } }
    }

    fun openMessageContent(chatId: Long, messageId: Long) {
        send(TdApi.OpenMessageContent(chatId, messageId), onError = {})
    }

    /**
     * Copies view-once media to the app cache before TDLib destroys the message content,
     * so the viewer still has a readable file while the media is displayed.
     */
    fun cacheViewOnceFile(messageId: Long, path: String, onResult: (String?) -> Unit) {
        scope.launch {
            val cached = withContext(Dispatchers.IO) {
                runCatching {
                    val source = File(path)
                    val target = File(appContext.cacheDir, "view_once_${messageId}_${source.name}")
                    source.copyTo(target, overwrite = true)
                    target.absolutePath
                }.getOrNull()
            }
            mainHandler.post { onResult(cached) }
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
        _contacts.update { state ->
            state.copy(
                contacts = state.contacts.map { contact ->
                    if (userPhotoIds[contact.userId] == fileId &&
                        contact.photoPath != path
                    ) {
                        contact.copy(photoPath = path)
                    } else {
                        contact
                    }
                },
            )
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
                    val preview = message.linkPreview
                    val previewChanged = preview != null &&
                        preview.imageFileId == fileId &&
                        preview.imagePath != path
                    if (mediaChanged || senderChanged || previewChanged) {
                        changed = true
                        message.copy(
                            media = if (mediaChanged) media?.withPath(fileId, path) else media,
                            senderPhotoPath = if (senderChanged) path else message.senderPhotoPath,
                            linkPreview = if (previewChanged) {
                                preview?.copy(imagePath = path)
                            } else {
                                message.linkPreview
                            },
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
        _chatProfiles.update { profiles ->
            profiles.mapValues { (_, profile) ->
                var updated = profile
                if (profile.photoFileId == fileId && profile.photoPath != path) {
                    updated = updated.copy(photoPath = path)
                }
                if (profile.members.any { it.photoFileId == fileId && it.photoPath != path }) {
                    updated = updated.copy(
                        members = updated.members.map { member ->
                            if (member.photoFileId == fileId) {
                                member.copy(photoPath = path)
                            } else {
                                member
                            }
                        },
                    )
                }
                updated
            }
        }
    }

    private fun ChatMedia.hasFile(fileId: Int): Boolean = when (this) {
        is ChatMedia.Sticker -> this.fileId == fileId || thumbnailFileId == fileId
        is ChatMedia.Video -> this.fileId == fileId || thumbnailFileId == fileId
        is ChatMedia.VideoNote -> this.fileId == fileId || thumbnailFileId == fileId
        is ChatMedia.Animation -> this.fileId == fileId || thumbnailFileId == fileId
        else -> this.fileId == fileId
    }

    private fun ChatMedia.filePath(fileId: Int): String? = when (this) {
        is ChatMedia.Sticker -> if (this.fileId == fileId) path else thumbnailPath
        is ChatMedia.Video -> if (this.fileId == fileId) path else thumbnailPath
        is ChatMedia.VideoNote -> if (this.fileId == fileId) path else thumbnailPath
        is ChatMedia.Animation -> if (this.fileId == fileId) path else thumbnailPath
        else -> path
    }

    private fun ChatMedia.withPath(fileId: Int, path: String): ChatMedia = when (this) {
        is ChatMedia.Photo -> if (this.fileId == fileId) copy(path = path) else this
        is ChatMedia.Sticker -> copy(
            path = if (this.fileId == fileId) path else this.path,
            thumbnailPath = if (thumbnailFileId == fileId) path else thumbnailPath,
        )
        is ChatMedia.Voice -> if (this.fileId == fileId) copy(path = path) else this
        is ChatMedia.Video -> copy(
            path = if (this.fileId == fileId) path else this.path,
            thumbnailPath = if (thumbnailFileId == fileId) path else thumbnailPath,
        )
        is ChatMedia.VideoNote -> copy(
            path = if (this.fileId == fileId) path else this.path,
            thumbnailPath = if (thumbnailFileId == fileId) path else thumbnailPath,
        )
        is ChatMedia.Animation -> copy(
            path = if (this.fileId == fileId) path else this.path,
            thumbnailPath = if (thumbnailFileId == fileId) path else thumbnailPath,
        )
        is ChatMedia.Audio -> if (this.fileId == fileId) copy(path = path) else this
        is ChatMedia.Document -> if (this.fileId == fileId) copy(path = path) else this
        is ChatMedia.Expired -> this
    }

    private fun clearMessageMediaPaths() {
        _messages.update { allMessages ->
            allMessages.mapValues { (_, messages) ->
                messages.map { message ->
                    val media = message.media
                    if (media != null && media !is ChatMedia.Sticker &&
                        (media.path != null ||
                            (media is ChatMedia.Video && media.thumbnailPath != null) ||
                            (media is ChatMedia.VideoNote && media.thumbnailPath != null) ||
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
        is ChatMedia.VideoNote -> copy(path = null, thumbnailPath = null)
        is ChatMedia.Animation -> copy(path = null, thumbnailPath = null)
        is ChatMedia.Audio -> copy(path = null)
        is ChatMedia.Document -> copy(path = null)
        is ChatMedia.Expired -> this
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

    private fun botKeyboardFor(markup: TdApi.ReplyMarkup?): List<List<BotButton>> {
        val inline = markup as? TdApi.ReplyMarkupInlineKeyboard ?: return emptyList()
        return inline.rows.orEmpty().map { row ->
            row.orEmpty().mapNotNull { button ->
                val text = button.text.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                when (val type = button.type) {
                    is TdApi.InlineKeyboardButtonTypeCallback -> BotButton(
                        text = text,
                        kind = BotButtonKind.Callback,
                        callbackData = type.data,
                    )
                    is TdApi.InlineKeyboardButtonTypeCallbackWithPassword -> BotButton(
                        text = text,
                        kind = BotButtonKind.Callback,
                        callbackData = type.data,
                    )
                    is TdApi.InlineKeyboardButtonTypeUrl -> BotButton(
                        text = text,
                        kind = BotButtonKind.Url,
                        url = type.url,
                    )
                    is TdApi.InlineKeyboardButtonTypeWebApp -> BotButton(
                        text = text,
                        kind = BotButtonKind.Url,
                        url = type.url,
                    )
                    is TdApi.InlineKeyboardButtonTypeCopyText -> BotButton(
                        text = text,
                        kind = BotButtonKind.CopyText,
                        copyText = type.text,
                    )
                    is TdApi.InlineKeyboardButtonTypeUser -> BotButton(
                        text = text,
                        kind = BotButtonKind.User,
                        userId = type.userId,
                    )
                    else -> BotButton(
                        text = text,
                        kind = BotButtonKind.Unsupported,
                    )
                }
            }
        }.filter { it.isNotEmpty() }
    }

    private fun pollFor(content: TdApi.MessageContent?): ChatPoll? {
        val messagePoll = content as? TdApi.MessagePoll ?: return null
        val poll = messagePoll.poll
        return ChatPoll(
            id = poll.id,
            question = poll.question.text,
            description = messagePoll.description?.text?.takeIf { it.isNotBlank() },
            options = poll.options.orEmpty().map { option ->
                ChatPollOption(
                    id = option.id,
                    text = option.text.text,
                    voterCount = option.voterCount,
                    percentage = option.votePercentage,
                    isChosen = option.isChosen,
                )
            },
            totalVoters = poll.totalVoterCount,
            isAnonymous = poll.isAnonymous,
            allowsMultipleAnswers = poll.allowsMultipleAnswers,
            allowsRevoting = poll.allowsRevoting,
            isClosed = poll.isClosed,
            isQuiz = poll.type is TdApi.PollTypeQuiz,
            canSeeResults = poll.canSeeResults,
            canVote = poll.voteRestrictionReason == null,
        )
    }

    private fun uploadFileFor(content: TdApi.MessageContent?): TdApi.File? {
        return when (content) {
            is TdApi.MessagePhoto -> content.photo.sizes.orEmpty()
                .maxByOrNull { it.width.toLong() * it.height.toLong() }
                ?.photo
            is TdApi.MessageVideo -> content.video.video
            is TdApi.MessageVideoNote -> content.videoNote.video
            is TdApi.MessageAnimation -> content.animation.animation
            is TdApi.MessageAudio -> content.audio.audio
            is TdApi.MessageVoiceNote -> content.voiceNote.voice
            is TdApi.MessageDocument -> content.document.document
            else -> null
        }
    }

    private fun uploadForMessage(message: TdApi.Message): MessageUpload? {
        if (!message.isOutgoing || message.sendingState !is TdApi.MessageSendingStatePending) {
            return null
        }
        val file = uploadFileFor(message.content) ?: return null
        if (file.remote?.isUploadingCompleted == true) {
            return null
        }
        uploadFileIds += file.id
        return uploadState(file)
    }

    private fun uploadState(file: TdApi.File): MessageUpload {
        val remote = file.remote
        return messageUploadState(
            uploadedSize = remote?.uploadedSize ?: 0L,
            size = file.size,
            expectedSize = file.expectedSize,
            isActive = remote?.isUploadingActive == true,
            isCompleted = remote?.isUploadingCompleted == true,
        )
    }

    private fun updateUploadProgress(file: TdApi.File) {
        if (file.id !in uploadFileIds) {
            return
        }
        val upload = uploadState(file)
        _messages.update { allMessages ->
            var changed = false
            val updated = allMessages.mapValues { (_, messages) ->
                messages.map { message ->
                    if (message.upload != null && message.media?.fileId == file.id) {
                        if (message.upload == upload) {
                            message
                        } else {
                            changed = true
                            message.copy(upload = upload)
                        }
                    } else {
                        message
                    }
                }
            }
            if (changed) updated else allMessages
        }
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
                    captionEntities = content.caption?.entities
                        ?.mapNotNull(::toChatTextEntity)
                        .orEmpty(),
                    hasSpoiler = content.hasSpoiler,
                    isSecret = content.isSecret,
                )
            }
            is TdApi.MessageSticker -> {
                val sticker = content.sticker
                val animated = sticker.format !is TdApi.StickerFormatWebp
                val thumbnail = sticker.thumbnail?.file
                ChatMedia.Sticker(
                    fileId = sticker.sticker?.id ?: 0,
                    path = requestFile(sticker.sticker),
                    emoji = sticker.emoji.orEmpty(),
                    isAnimated = animated,
                    thumbnailFileId = thumbnail?.id,
                    thumbnailPath = requestFile(thumbnail, priority = 12),
                    setId = sticker.setId,
                )
            }
            is TdApi.MessageVoiceNote -> {
                val note = content.voiceNote
                ChatMedia.Voice(
                    fileId = note.voice?.id ?: 0,
                    path = requestFile(note.voice),
                    duration = note.duration,
                    caption = content.caption?.text?.takeIf { it.isNotBlank() },
                    captionEntities = content.caption?.entities
                        ?.mapNotNull(::toChatTextEntity)
                        .orEmpty(),
                )
            }
            is TdApi.MessageVideoNote -> {
                val note = content.videoNote
                val thumbnail = note.thumbnail?.file
                ChatMedia.VideoNote(
                    fileId = note.video?.id ?: 0,
                    path = requestFile(note.video),
                    duration = note.duration,
                    length = note.length,
                    thumbnailFileId = thumbnail?.id,
                    thumbnailPath = requestFile(thumbnail, priority = 12),
                    isSecret = content.isSecret,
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
                    captionEntities = content.caption?.entities
                        ?.mapNotNull(::toChatTextEntity)
                        .orEmpty(),
                    hasSpoiler = content.hasSpoiler,
                    isSecret = content.isSecret,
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
                    captionEntities = content.caption?.entities
                        ?.mapNotNull(::toChatTextEntity)
                        .orEmpty(),
                    hasSpoiler = content.hasSpoiler,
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
                    captionEntities = content.caption?.entities
                        ?.mapNotNull(::toChatTextEntity)
                        .orEmpty(),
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
                    captionEntities = content.caption?.entities
                        ?.mapNotNull(::toChatTextEntity)
                        .orEmpty(),
                )
            }
            is TdApi.MessageExpiredPhoto -> ChatMedia.Expired(isVideo = false)
            is TdApi.MessageExpiredVideo -> ChatMedia.Expired(isVideo = true)
            else -> null
        }
    }

    private fun messageContentCaption(content: TdApi.MessageContent?): TdApi.FormattedText? {
        return when (content) {
            is TdApi.MessagePhoto -> content.caption
            is TdApi.MessageVideo -> content.caption
            is TdApi.MessageAnimation -> content.caption
            is TdApi.MessageDocument -> content.caption
            is TdApi.MessageAudio -> content.caption
            is TdApi.MessageVoiceNote -> content.caption
            else -> null
        }
    }

    private fun toChatTextEntity(entity: TdApi.TextEntity): ChatTextEntity? {
        if (entity.length <= 0) {
            return null
        }
        val type = entity.type
        val style = when (type) {
            is TdApi.TextEntityTypeBold -> ChatTextStyle.Bold
            is TdApi.TextEntityTypeItalic -> ChatTextStyle.Italic
            is TdApi.TextEntityTypeUnderline -> ChatTextStyle.Underline
            is TdApi.TextEntityTypeStrikethrough -> ChatTextStyle.Strikethrough
            is TdApi.TextEntityTypeSpoiler -> ChatTextStyle.Spoiler
            is TdApi.TextEntityTypeCode -> ChatTextStyle.Code
            is TdApi.TextEntityTypePre -> ChatTextStyle.Pre
            is TdApi.TextEntityTypePreCode -> ChatTextStyle.PreCode
            is TdApi.TextEntityTypeBlockQuote -> ChatTextStyle.BlockQuote
            is TdApi.TextEntityTypeExpandableBlockQuote -> ChatTextStyle.ExpandableBlockQuote
            is TdApi.TextEntityTypeUrl -> ChatTextStyle.Url
            is TdApi.TextEntityTypeTextUrl -> ChatTextStyle.TextUrl
            is TdApi.TextEntityTypeMention -> ChatTextStyle.Mention
            is TdApi.TextEntityTypeMentionName -> ChatTextStyle.MentionName
            is TdApi.TextEntityTypeHashtag -> ChatTextStyle.Hashtag
            is TdApi.TextEntityTypeCashtag -> ChatTextStyle.Cashtag
            is TdApi.TextEntityTypeBotCommand -> ChatTextStyle.BotCommand
            is TdApi.TextEntityTypeEmailAddress -> ChatTextStyle.Email
            is TdApi.TextEntityTypePhoneNumber -> ChatTextStyle.Phone
            is TdApi.TextEntityTypeBankCardNumber -> ChatTextStyle.BankCard
            is TdApi.TextEntityTypeTonAddress -> ChatTextStyle.TonAddress
            is TdApi.TextEntityTypeDateTime -> ChatTextStyle.DateTime
            is TdApi.TextEntityTypeMediaTimestamp -> ChatTextStyle.MediaTimestamp
            is TdApi.TextEntityTypeCustomEmoji -> ChatTextStyle.CustomEmoji
            else -> return null
        }
        return ChatTextEntity(
            offset = entity.offset,
            length = entity.length,
            style = style,
            url = (type as? TdApi.TextEntityTypeTextUrl)?.url,
            userId = (type as? TdApi.TextEntityTypeMentionName)?.userId ?: 0L,
            language = (type as? TdApi.TextEntityTypePreCode)?.language,
            unixTime = (type as? TdApi.TextEntityTypeDateTime)?.unixTime ?: 0,
            mediaTimestamp = (type as? TdApi.TextEntityTypeMediaTimestamp)?.mediaTimestamp ?: 0,
            customEmojiId = (type as? TdApi.TextEntityTypeCustomEmoji)?.customEmojiId ?: 0L,
        )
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
            is TdApi.MessageSticker -> content.sticker.emoji.orEmpty()
                .takeIf { it.isNotBlank() }
                ?.let { emoji ->
                    appContext.getString(R.string.preview_sticker_with_emoji, emoji)
                }
                ?: appContext.getString(R.string.preview_sticker)
            is TdApi.MessageLocation -> appContext.getString(R.string.preview_location)
            is TdApi.MessageContact -> appContext.getString(R.string.preview_contact)
            is TdApi.MessagePoll -> content.poll.question.text.ifBlank {
                appContext.getString(R.string.preview_poll)
            }
            is TdApi.MessageCall -> appContext.getString(R.string.preview_call)
            is TdApi.MessageExpiredPhoto -> appContext.getString(R.string.preview_photo)
            is TdApi.MessageExpiredVideo -> appContext.getString(R.string.preview_video)
            else -> ""
        }
    }

    private fun displayName(user: TdApi.User): String {
        if (isDeletedUser(user)) {
            return appContext.getString(R.string.chat_profile_deleted_account)
        }
        val fullName = listOf(user.firstName, user.lastName)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        if (fullName.isNotBlank()) {
            return fullName
        }
        return user.usernames?.activeUsernames?.firstOrNull()?.takeIf { it.isNotBlank() }
            ?: appContext.getString(R.string.app_name)
    }

    private fun isDeletedUser(user: TdApi.User): Boolean {
        return user.type is TdApi.UserTypeDeleted
    }

    private fun usernameFor(user: TdApi.User): String? {
        return user.usernames?.activeUsernames?.firstOrNull { it.isNotBlank() }
    }

    private fun toGlobalContact(user: TdApi.User): GlobalContactResult {
        val photoFile = user.profilePhoto?.big ?: user.profilePhoto?.small
        return GlobalContactResult(
            userId = user.id,
            displayName = displayName(user),
            username = usernameFor(user),
            phoneNumber = user.phoneNumber?.takeIf { it.isNotBlank() },
            photoPath = requestFile(photoFile, priority = 8),
        )
    }

    private fun toProfile(user: TdApi.User): UserProfile {
        val photoFile = user.profilePhoto?.big ?: user.profilePhoto?.small
        return UserProfile(
            displayName = displayName(user),
            username = usernameFor(user),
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
            message.startsWith("FRESH_RESET_AUTHORISATION_FORBIDDEN") ->
                appContext.getString(R.string.devices_fresh_reset_forbidden)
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
