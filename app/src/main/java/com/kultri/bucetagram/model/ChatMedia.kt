package com.kultri.bucetagram.model

enum class ChatMediaKind {
    Photo,
    Sticker,
    Voice,
    Video,
    VideoNote,
    Animation,
    Audio,
    Document,
}

val ChatMedia.captionText: String?
    get() = when (this) {
        is ChatMedia.Photo -> caption
        is ChatMedia.Voice -> caption
        is ChatMedia.Video -> caption
        is ChatMedia.VideoNote -> null
        is ChatMedia.Animation -> caption
        is ChatMedia.Audio -> caption
        is ChatMedia.Document -> caption
        is ChatMedia.Sticker -> null
        is ChatMedia.Expired -> null
    }

val ChatMedia.kind: ChatMediaKind
    get() = when (this) {
        is ChatMedia.Photo -> ChatMediaKind.Photo
        is ChatMedia.Sticker -> ChatMediaKind.Sticker
        is ChatMedia.Voice -> ChatMediaKind.Voice
        is ChatMedia.Video -> ChatMediaKind.Video
        is ChatMedia.VideoNote -> ChatMediaKind.VideoNote
        is ChatMedia.Animation -> ChatMediaKind.Animation
        is ChatMedia.Audio -> ChatMediaKind.Audio
        is ChatMedia.Document -> ChatMediaKind.Document
        is ChatMedia.Expired -> if (isVideo) ChatMediaKind.Video else ChatMediaKind.Photo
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
        val hasSpoiler: Boolean = false,
        val isSecret: Boolean = false,
    ) : ChatMedia

    data class Sticker(
        override val fileId: Int,
        override val path: String?,
        val emoji: String,
        val isAnimated: Boolean,
        val thumbnailFileId: Int? = null,
        val thumbnailPath: String? = null,
        val setId: Long = 0L,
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
        val hasSpoiler: Boolean = false,
        val isSecret: Boolean = false,
    ) : ChatMedia

    data class VideoNote(
        override val fileId: Int,
        override val path: String?,
        val duration: Int,
        val length: Int,
        val thumbnailFileId: Int? = null,
        val thumbnailPath: String? = null,
        val isSecret: Boolean = false,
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
        val hasSpoiler: Boolean = false,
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

    /** Content that was opened and destroyed (view-once media). */
    data class Expired(val isVideo: Boolean) : ChatMedia {
        override val fileId: Int = 0
        override val path: String? = null
    }
}
