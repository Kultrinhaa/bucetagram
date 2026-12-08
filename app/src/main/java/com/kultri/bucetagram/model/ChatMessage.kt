package com.kultri.bucetagram.model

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
    val media: ChatMedia? = null,
    val senderPhotoFileId: Int? = null,
    val senderPhotoPath: String? = null,
    val isPinned: Boolean = false,
    val sendState: MessageSendState = MessageSendState.Sent,
    val canRetry: Boolean = true,
)
