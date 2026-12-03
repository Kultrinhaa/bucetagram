package com.kultri.bucetagram.model

data class ChatSummary(
    val id: Long,
    val title: String,
    val lastMessage: String,
    val time: String,
    val unreadCount: Int = 0,
    val isGroup: Boolean = false,
    val memberCount: Int = 0,
    val lastMessageDate: Int = 0,
    val online: Boolean = false,
    val photoFileId: Int? = null,
    val photoPath: String? = null,
) {
    val initial: String
        get() = title.trim().take(1).uppercase().ifBlank { "?" }
}
