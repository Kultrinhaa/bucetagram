package com.kultri.bucetagram.model

data class UserProfile(
    val displayName: String,
    val username: String?,
) {
    val initial: String
        get() = displayName.trim().take(1).uppercase().ifBlank { "?" }
}
