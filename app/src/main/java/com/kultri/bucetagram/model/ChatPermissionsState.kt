package com.kultri.bucetagram.model

data class ChatPermissionsState(
    val canSendBasicMessages: Boolean = true,
    val canSendMedia: Boolean = true,
    val canSendPolls: Boolean = true,
    val canAddLinkPreviews: Boolean = true,
    val canReactToMessages: Boolean = true,
    val canChangeInfo: Boolean = false,
    val canInviteUsers: Boolean = false,
    val canPinMessages: Boolean = false,
    val canCreateTopics: Boolean = false,
)
