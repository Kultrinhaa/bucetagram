package com.kultri.bucetagram.model

data class ForumTopicSummary(
    val id: Int,
    val chatId: Long,
    val name: String,
    val unreadCount: Int = 0,
    val isClosed: Boolean = false,
    val isGeneral: Boolean = false,
    val isPinned: Boolean = false,
    val lastMessageId: Long = 0L,
)
