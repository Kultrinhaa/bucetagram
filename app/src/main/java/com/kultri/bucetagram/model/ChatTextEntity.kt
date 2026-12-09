package com.kultri.bucetagram.model

/** Formatting and semantic ranges that can be attached to message text. */
enum class ChatTextStyle {
    Bold,
    Italic,
    Underline,
    Strikethrough,
    Spoiler,
    Code,
    Pre,
    PreCode,
    BlockQuote,
    ExpandableBlockQuote,
    Url,
    TextUrl,
    Mention,
    MentionName,
    Hashtag,
    Cashtag,
    BotCommand,
    Email,
    Phone,
    BankCard,
    TonAddress,
    DateTime,
    MediaTimestamp,
    CustomEmoji,
    ;

    /** TDLib only accepts these styles inside a manually selected quote. */
    val isQuotable: Boolean
        get() = this == Bold ||
            this == Italic ||
            this == Underline ||
            this == Strikethrough ||
            this == Spoiler
}

/**
 * A formatted range inside a message text.
 *
 * Offsets and lengths use UTF-16 code units, matching TDLib and Compose.
 * Extra fields are only set for the styles that need them.
 */
data class ChatTextEntity(
    val offset: Int,
    val length: Int,
    val style: ChatTextStyle,
    val url: String? = null,
    val userId: Long = 0L,
    val language: String? = null,
    val unixTime: Int = 0,
    val mediaTimestamp: Int = 0,
    val customEmojiId: Long = 0L,
)
