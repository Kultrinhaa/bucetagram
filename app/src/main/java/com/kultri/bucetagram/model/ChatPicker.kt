package com.kultri.bucetagram.model

enum class StickerPackKind {
    Recent,
    Favorites,
    Installed,
}

data class StickerPackItem(
    val id: Long,
    val title: String,
    val thumbnailFileId: Int?,
    val thumbnailPath: String?,
    val count: Int,
    val kind: StickerPackKind = StickerPackKind.Installed,
)

data class StickerPickerItem(
    val id: Long,
    val setId: Long,
    val emoji: String,
    val fileId: Int,
    val thumbnailFileId: Int?,
    val thumbnailPath: String?,
    val width: Int,
    val height: Int,
    val isAnimated: Boolean,
)

data class StickerPackDetails(
    val id: Long,
    val title: String,
    val name: String,
    val isInstalled: Boolean,
    val isOfficial: Boolean,
    val stickers: List<StickerPickerItem>,
)

data class SavedAnimationItem(
    val fileId: Int,
    val thumbnailFileId: Int?,
    val thumbnailPath: String?,
    val width: Int,
    val height: Int,
    val duration: Int,
)

data class EmojiCategoryItem(
    val name: String,
    val emojis: List<String>,
)
