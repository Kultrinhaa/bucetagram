package com.kultri.bucetagram.model

data class MessageReaction(
    val emoji: String,
    val count: Int,
    val isChosen: Boolean,
    val customEmojiId: Long? = null,
)

data class ChatPollOption(
    val id: String,
    val text: String,
    val voterCount: Int,
    val percentage: Int,
    val isChosen: Boolean,
)

data class ChatPoll(
    val id: Long,
    val question: String,
    val description: String? = null,
    val options: List<ChatPollOption> = emptyList(),
    val totalVoters: Int = 0,
    val isAnonymous: Boolean = true,
    val allowsMultipleAnswers: Boolean = false,
    val allowsRevoting: Boolean = false,
    val isClosed: Boolean = false,
    val isQuiz: Boolean = false,
    val canSeeResults: Boolean = true,
    val canVote: Boolean = true,
)

data class ChatLinkPreview(
    val url: String,
    val displayUrl: String = "",
    val siteName: String = "",
    val title: String = "",
    val description: String = "",
    val imageFileId: Int? = null,
    val imagePath: String? = null,
    val hasLargeMedia: Boolean = false,
    val showAboveText: Boolean = false,
)

enum class BotButtonKind {
    Callback,
    Url,
    CopyText,
    User,
    Unsupported,
}

data class BotButton(
    val text: String,
    val kind: BotButtonKind,
    val url: String? = null,
    val callbackData: ByteArray? = null,
    val copyText: String? = null,
    val userId: Long? = null,
)

data class ChatMessage(
    val id: Long,
    val chatId: Long,
    val senderId: Long?,
    val senderName: String?,
    val text: String,
    val time: String,
    val outgoing: Boolean,
    val read: Boolean,
    val dateSeconds: Int = 0,
    val isForwarded: Boolean = false,
    val forwardedFrom: String? = null,
    val replyToSender: String? = null,
    val replyToText: String? = null,
    val replyToMediaKind: ChatMediaKind? = null,
    val replyToMessageId: Long? = null,
    val replyToChatId: Long? = null,
    val replyToQuoteText: String? = null,
    val replyToQuoteEntities: List<ChatTextEntity> = emptyList(),
    val textEntities: List<ChatTextEntity> = emptyList(),
    val canBeQuoted: Boolean = false,
    val media: ChatMedia? = null,
    val albumId: Long = 0L,
    val poll: ChatPoll? = null,
    val linkPreview: ChatLinkPreview? = null,
    val botKeyboard: List<List<BotButton>> = emptyList(),
    val senderPhotoFileId: Int? = null,
    val senderPhotoPath: String? = null,
    val isPinned: Boolean = false,
    val reactions: List<MessageReaction> = emptyList(),
    val viewCount: Int = 0,
    val forwardCount: Int = 0,
    val commentCount: Int = 0,
    val isChannelPost: Boolean = false,
    val commentsAvailable: Boolean = false,
    val forumTopicId: Int = 0,
    val sendState: MessageSendState = MessageSendState.Sent,
    val canRetry: Boolean = true,
    val upload: MessageUpload? = null,
) {
    val hasComments: Boolean
        get() = commentCount > 0 || (isChannelPost && commentsAvailable)
}
