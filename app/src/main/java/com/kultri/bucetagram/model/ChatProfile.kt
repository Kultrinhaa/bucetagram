package com.kultri.bucetagram.model

data class ChatProfileMember(
    val userId: Long,
    val displayName: String,
    val username: String? = null,
    val phoneNumber: String? = null,
    val photoFileId: Int? = null,
    val photoPath: String? = null,
    val isDeleted: Boolean = false,
)

data class ChatProfile(
    val key: Long,
    val title: String,
    val username: String? = null,
    val identifier: String? = null,
    val bio: String? = null,
    val description: String? = null,
    val phoneNumber: String? = null,
    val memberCount: Int = 0,
    val photoFileId: Int? = null,
    val photoPath: String? = null,
    val music: String? = null,
    val pinnedChannel: String? = null,
    val members: List<ChatProfileMember> = emptyList(),
    val isGroup: Boolean = false,
    val isChannel: Boolean = false,
    val isDeleted: Boolean = false,
    val isSavedMessages: Boolean = false,
    val isLoading: Boolean = true,
) {
    val initial: String
        get() = title.trim().take(1).uppercase().ifBlank { "?" }
}
