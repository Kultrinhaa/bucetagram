package com.kultri.bucetagram.model

data class InviteLinkPreview(
    val title: String,
    val description: String? = null,
    val memberCount: Int = 0,
    val isChannel: Boolean = false,
    val isPublic: Boolean = false,
    val requiresApproval: Boolean = false,
)
