package com.kultri.bucetagram.model

enum class ChatMediaKind {
    Photo,
    Sticker,
    Voice,
    Video,
    Animation,
    Audio,
    Document,
}

val ChatMedia.captionText: String?
    get() = when (this) {
        is ChatMedia.Photo -> caption
        is ChatMedia.Voice -> caption
        is ChatMedia.Video -> caption
        is ChatMedia.Animation -> caption
        is ChatMedia.Audio -> caption
        is ChatMedia.Document -> caption
        is ChatMedia.Sticker -> null
    }

val ChatMedia.kind: ChatMediaKind
    get() = when (this) {
        is ChatMedia.Photo -> ChatMediaKind.Photo
        is ChatMedia.Sticker -> ChatMediaKind.Sticker
        is ChatMedia.Voice -> ChatMediaKind.Voice
        is ChatMedia.Video -> ChatMediaKind.Video
        is ChatMedia.Animation -> ChatMediaKind.Animation
        is ChatMedia.Audio -> ChatMediaKind.Audio
        is ChatMedia.Document -> ChatMediaKind.Document
    }

sealed interface ChatMedia {
    val fileId: Int
    val path: String?
    val captionEntities: List<ChatTextEntity>
        get() = emptyList()

    data class Photo(
        override val fileId: Int,
        override val path: String?,
        val width: Int,
        val height: Int,
        val caption: String? = null,
        override val captionEntities: List<ChatTextEntity> = emptyList(),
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
        override val captionEntities: List<ChatTextEntity> = emptyList(),
    ) : ChatMedia

    data class Video(
        override val fileId: Int,
        override val path: String?,
        val thumbnailFileId: Int?,
        val thumbnailPath: String?,
        val width: Int,
        val height: Int,
        val duration: Int,
        val fileName: String? = null,
        val caption: String? = null,
        override val captionEntities: List<ChatTextEntity> = emptyList(),
    ) : ChatMedia

    data class Animation(
        override val fileId: Int,
        override val path: String?,
        val thumbnailFileId: Int?,
        val thumbnailPath: String?,
        val width: Int,
        val height: Int,
        val fileName: String? = null,
        val caption: String? = null,
        override val captionEntities: List<ChatTextEntity> = emptyList(),
    ) : ChatMedia

    data class Audio(
        override val fileId: Int,
        override val path: String?,
        val duration: Int,
        val title: String? = null,
        val performer: String? = null,
        val fileName: String? = null,
        val caption: String? = null,
        override val captionEntities: List<ChatTextEntity> = emptyList(),
    ) : ChatMedia

    data class Document(
        override val fileId: Int,
        override val path: String?,
        val fileName: String? = null,
        val mimeType: String? = null,
        val size: Long = 0L,
        val caption: String? = null,
        override val captionEntities: List<ChatTextEntity> = emptyList(),
    ) : ChatMedia
}
