package com.kultri.bucetagram.model

sealed interface ChatMedia {
    val fileId: Int
    val path: String?

    data class Photo(
        override val fileId: Int,
        override val path: String?,
        val width: Int,
        val height: Int,
        val caption: String? = null,
    ) : ChatMedia

    data class Sticker(
        override val fileId: Int,
        override val path: String?,
        val emoji: String,
        val isAnimated: Boolean,
    ) : ChatMedia

    data class Voice(
        override val fileId: Int,
        override val path: String?,
        val duration: Int,
        val caption: String? = null,
    ) : ChatMedia
}
