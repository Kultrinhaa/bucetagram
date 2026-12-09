package com.kultri.bucetagram.model

data class ChatFolderSummary(
    val id: Int,
    val title: String,
    val icon: String = "",
    val colorId: Int = 0,
    val isShareable: Boolean = false,
    val unreadCount: Int = 0,
) {
    val emoji: String
        get() = ChatFolderIcons.emojiFor(icon)
}
