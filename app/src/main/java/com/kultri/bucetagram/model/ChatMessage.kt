package com.kultri.bucetagram.model

data class MessageReaction(
    val emoji: String,
    val count: Int,
    val isChosen: Boolean,
    val customEmojiId: Long? = null,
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
    val senderPhotoFileId: Int? = null,
    val senderPhotoPath: String? = null,
    val isPinned: Boolean = false,
    val reactions: List<MessageReaction> = emptyList(),
    val sendState: MessageSendState = MessageSendState.Sent,
    val canRetry: Boolean = true,
)
