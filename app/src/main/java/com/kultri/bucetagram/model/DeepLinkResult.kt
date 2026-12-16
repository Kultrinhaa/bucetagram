package com.kultri.bucetagram.model

sealed interface DeepLinkResult {
    data class Chat(
        val chat: ChatSummary,
        val messageId: Long? = null,
    ) : DeepLinkResult

    data class Invite(
        val link: String,
        val preview: InviteLinkPreview,
    ) : DeepLinkResult
}
