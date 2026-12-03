package com.kultri.bucetagram.model

data class UserProfile(
    val displayName: String,
    val username: String?,
    val firstName: String = "",
    val lastName: String = "",
    val phoneNumber: String? = null,
    val bio: String? = null,
    val photoFileId: Int? = null,
    val photoPath: String? = null,
) {
    val initial: String
        get() = displayName.trim().take(1).uppercase().ifBlank { "?" }
}
