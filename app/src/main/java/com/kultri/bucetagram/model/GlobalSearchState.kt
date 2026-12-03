package com.kultri.bucetagram.model

data class GlobalMessageResult(
    val chat: ChatSummary,
    val message: ChatMessage,
)

data class GlobalSearchState(
    val query: String = "",
    val chats: List<ChatSummary> = emptyList(),
    val messages: List<GlobalMessageResult> = emptyList(),
    val isLoading: Boolean = false,
)
