package com.kultri.bucetagram.model

data class ChatSummary(
    val id: Long,
    val title: String,
    val lastMessage: String,
    val time: String,
    val unreadCount: Int = 0,
    val isGroup: Boolean = false,
    val isChannel: Boolean = false,
    val isForum: Boolean = false,
    val isSavedMessages: Boolean = false,
    val memberCount: Int = 0,
    val lastMessageDate: Int = 0,
    val online: Boolean = false,
    val presenceText: String? = null,
    val photoFileId: Int? = null,
    val photoPath: String? = null,
    val isPinned: Boolean = false,
    val isMarkedAsUnread: Boolean = false,
    val isMuted: Boolean = false,
    val muteForSeconds: Int = 0,
    val showPreview: Boolean = true,
    val disableMentionNotifications: Boolean = false,
    val isBlocked: Boolean = false,
    val isArchived: Boolean = false,
    val order: Long = 0L,
    val lastMessageId: Long = 0L,
    val lastMessageOutgoing: Boolean = false,
    val lastMessageRead: Boolean = false,
    val hasScheduledMessages: Boolean = false,
) {
    val initial: String
        get() = title.trim().take(1).uppercase().ifBlank { "?" }
}
