package com.kultri.bucetagram.model

data class GlobalChatResult(
    val chat: ChatSummary,
    val username: String? = null,
    val isChannel: Boolean = false,
)

data class GlobalContactResult(
    val userId: Long,
    val displayName: String,
    val username: String? = null,
    val phoneNumber: String? = null,
    val photoPath: String? = null,
) {
    val initial: String
        get() = displayName.trim().take(1).uppercase().ifBlank { "?" }
}

data class GlobalMessageResult(
    val chat: ChatSummary,
    val message: ChatMessage,
)

data class GlobalSearchState(
    val query: String = "",
    val publicChats: List<GlobalChatResult> = emptyList(),
    val chats: List<ChatSummary> = emptyList(),
    val messages: List<GlobalMessageResult> = emptyList(),
    val contacts: List<GlobalContactResult> = emptyList(),
    val isLoading: Boolean = false,
)
