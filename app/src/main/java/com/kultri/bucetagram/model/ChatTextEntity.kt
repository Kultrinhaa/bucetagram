package com.kultri.bucetagram.model

/** Formatting that can be preserved in a manually selected quote. */
enum class ChatTextStyle {
    Bold,
    Italic,
    Underline,
    Strikethrough,
    Spoiler,
}

/**
 * A formatted range inside [ChatMessage.text].
 *
 * Offsets and lengths use UTF-16 code units, matching TDLib and Compose.
 */
data class ChatTextEntity(
    val offset: Int,
    val length: Int,
    val style: ChatTextStyle,
)
