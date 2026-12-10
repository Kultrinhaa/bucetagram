package com.kultri.bucetagram.model

/** Telegram privacy settings that can be changed from the app. */
enum class PrivacySetting {
    LastSeen,
    ProfilePhoto,
    PhoneNumber,
    Calls,
    Invites,
    FindingByPhoneNumber,
}

/** Simple audience presets supported by the privacy picker. */
enum class PrivacyAudience {
    Everybody,
    Contacts,
    Nobody,
    Custom,
}

data class TwoStepState(
    val hasPassword: Boolean,
    val hint: String? = null,
    val hasRecoveryEmailAddress: Boolean = false,
    val recoveryEmailAddress: String? = null,
)
