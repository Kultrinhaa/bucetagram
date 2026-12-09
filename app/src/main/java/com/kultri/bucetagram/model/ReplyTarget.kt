package com.kultri.bucetagram.model

/**
 * The message a new message is replying to.
 *
 * [chatId] is null when the target lives in the chat the message is sent to.
 * A non-null [chatId] represents a reply to a message from another chat.
 */
data class ReplyTarget(
    val chatId: Long?,
    val messageId: Long,
    val senderName: String,
    val text: String,
    val quoteText: String? = null,
    val quotePosition: Int = 0,
    val quoteEntities: List<ChatTextEntity> = emptyList(),
)
