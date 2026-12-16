package com.kultri.bucetagram.ui.chats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.foundation.lazy.itemsIndexed as listItemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kultri.bucetagram.R
import com.kultri.bucetagram.data.TdlibService
import com.kultri.bucetagram.model.EmojiCategoryItem
import com.kultri.bucetagram.model.SavedAnimationItem
import com.kultri.bucetagram.model.StickerPackItem
import com.kultri.bucetagram.model.StickerPickerItem
import com.kultri.bucetagram.ui.components.EmptyState
import java.io.File
import kotlinx.coroutines.delay
import com.kultri.bucetagram.ui.components.DelayedLoadingIndicator

private val pickerPanelHeight = 300.dp

private enum class ChatPickerTab(
    val labelRes: Int,
    val iconRes: Int,
) {
    Emoji(R.string.chat_picker_tab_emoji, R.drawable.ic_emoji_emotions),
    Stickers(R.string.chat_picker_tab_stickers, R.drawable.ic_sticker),
    Gifs(R.string.chat_picker_tab_gifs, R.drawable.ic_gif_box),
}

@Composable
internal fun ChatPickerPanel(
    service: TdlibService,
    onEmoji: (String) -> Unit,
    onSendSticker: (StickerPickerItem) -> Unit,
    onSendAnimation: (SavedAnimationItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    var tab by remember { mutableStateOf(ChatPickerTab.Emoji) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(pickerPanelHeight)
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            ChatPickerTab.entries.forEachIndexed { index, item ->
                SegmentedButton(
                    selected = tab == item,
                    onClick = { tab = item },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = ChatPickerTab.entries.size,
                    ),
                    label = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                painter = painterResource(item.iconRes),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(item.labelRes),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                )
            }
        }
        when (tab) {
            ChatPickerTab.Emoji -> EmojiPickerContent(
                service = service,
                onEmoji = onEmoji,
            )
            ChatPickerTab.Stickers -> StickerPickerContent(
                service = service,
                onSendSticker = onSendSticker,
            )
            ChatPickerTab.Gifs -> GifPickerContent(
                service = service,
                onSendAnimation = onSendAnimation,
            )
        }
    }
}

@Composable
private fun EmojiPickerContent(
    service: TdlibService,
    onEmoji: (String) -> Unit,
) {
    var categories by remember { mutableStateOf<List<EmojiCategoryItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var selectedIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        service.loadEmojiCategories { loaded ->
            categories = loaded
            loading = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            loading -> PickerLoading()
            categories.isEmpty() -> EmptyState(
                title = stringResource(R.string.chat_picker_no_emojis_title),
                description = stringResource(R.string.chat_picker_no_emojis_description),
            )
            else -> {
                val safeIndex = selectedIndex.coerceIn(0, categories.lastIndex)
                val current = categories[safeIndex]
                Column(modifier = Modifier.fillMaxSize()) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listItemsIndexed(categories) { index, category ->
                            FilterChip(
                                selected = index == safeIndex,
                                onClick = { selectedIndex = index },
                                label = {
                                    Text(
                                        text = category.name,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(42.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        gridItems(current.emojis) { emoji ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onEmoji(emoji) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = emoji,
                                    style = MaterialTheme.typography.titleLarge,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StickerPickerContent(
    service: TdlibService,
    onSendSticker: (StickerPickerItem) -> Unit,
) {
    var packs by remember { mutableStateOf<List<StickerPackItem>>(emptyList()) }
    var packsLoading by remember { mutableStateOf(true) }
    var selectedPackId by remember { mutableStateOf<Long?>(null) }
    var stickers by remember { mutableStateOf<List<StickerPickerItem>>(emptyList()) }
    var stickersLoading by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<StickerPickerItem>>(emptyList()) }
    var searchLoading by remember { mutableStateOf(false) }
    var searchPerformed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        service.loadStickerPacks { loaded ->
            packs = loaded
            packsLoading = false
            if (selectedPackId == null) {
                selectedPackId = loaded.firstOrNull()?.id
            }
        }
    }

    LaunchedEffect(selectedPackId) {
        val packId = selectedPackId ?: return@LaunchedEffect
        stickersLoading = true
        service.loadStickerPack(packId) { loaded ->
            stickers = loaded
            stickersLoading = false
        }
    }

    LaunchedEffect(searchQuery) {
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            searchResults = emptyList()
            searchLoading = false
            searchPerformed = false
            return@LaunchedEffect
        }
        searchLoading = true
        delay(300)
        service.searchStickers(query) { loaded ->
            if (searchQuery.trim() == query) {
                searchResults = loaded
                searchLoading = false
                searchPerformed = true
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StickerSearchField(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
        )
        if (searchQuery.isNotBlank()) {
            when {
                searchLoading || !searchPerformed -> PickerLoading(Modifier.weight(1f))
                searchResults.isEmpty() -> EmptyState(
                    title = stringResource(R.string.chat_picker_search_empty_title),
                    description = stringResource(
                        R.string.chat_picker_search_empty_description,
                    ),
                    modifier = Modifier.weight(1f),
                )
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(82.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    gridItems(searchResults, key = { it.fileId }) { sticker ->
                        StickerCell(
                            service = service,
                            sticker = sticker,
                            onClick = { onSendSticker(sticker) },
                        )
                    }
                }
            }
        } else {
            when {
                packsLoading -> PickerLoading(Modifier.weight(1f))
                packs.isEmpty() -> EmptyState(
                    title = stringResource(R.string.chat_picker_no_stickers_title),
                    description = stringResource(R.string.chat_picker_no_stickers_description),
                    modifier = Modifier.weight(1f),
                )
                else -> {
                    val selectedPack = packs.firstOrNull { it.id == selectedPackId }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listItems(packs, key = { it.id }) { pack ->
                                StickerPackTab(
                                    service = service,
                                    pack = pack,
                                    selected = pack.id == selectedPackId,
                                    onClick = { selectedPackId = pack.id },
                                )
                            }
                        }
                        if (selectedPack != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = selectedPack.title,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = selectedPack.count.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        when {
                            stickersLoading -> PickerLoading(Modifier.weight(1f))
                            stickers.isEmpty() -> EmptyState(
                                title = stringResource(R.string.chat_picker_empty_pack_title),
                                description = stringResource(
                                    R.string.chat_picker_empty_pack_description,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            else -> LazyVerticalGrid(
                                columns = GridCells.Adaptive(82.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentPadding = PaddingValues(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                gridItems(stickers, key = { it.fileId }) { sticker ->
                                    StickerCell(
                                        service = service,
                                        sticker = sticker,
                                        onClick = { onSendSticker(sticker) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StickerSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(8.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 6.dp),
            decorationBox = { innerTextField ->
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.chat_picker_search_stickers),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                innerTextField()
            },
        )
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable { onQueryChange("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.chat_picker_search_clear),
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun GifPickerContent(
    service: TdlibService,
    onSendAnimation: (SavedAnimationItem) -> Unit,
) {
    var animations by remember { mutableStateOf<List<SavedAnimationItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        service.loadSavedAnimations { loaded ->
            animations = loaded
            loading = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            loading -> PickerLoading()
            animations.isEmpty() -> EmptyState(
                title = stringResource(R.string.chat_picker_no_gifs_title),
                description = stringResource(R.string.chat_picker_no_gifs_description),
            )
            else -> Column(modifier = Modifier.fillMaxSize()) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    gridItems(animations, key = { it.fileId }) { animation ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.4f)
                                .clip(MaterialTheme.shapes.medium)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .clickable { onSendAnimation(animation) },
                        ) {
                            PickerThumbnail(
                                service = service,
                                fileId = animation.thumbnailFileId,
                                initialPath = animation.thumbnailPath,
                                contentDescription = stringResource(R.string.preview_gif),
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                placeholderIconRes = R.drawable.ic_gif_box,
                            )
                            Text(
                                text = stringResource(R.string.preview_gif),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StickerPackTab(
    service: TdlibService,
    pack: StickerPackItem,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(shape)
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
            )
            .then(
                if (selected) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        PickerThumbnail(
            service = service,
            fileId = pack.thumbnailFileId,
            initialPath = pack.thumbnailPath,
            contentDescription = pack.title,
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            placeholderIconRes = R.drawable.ic_sticker,
        )
    }
}

@Composable
private fun StickerCell(
    service: TdlibService,
    sticker: StickerPickerItem,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        PickerThumbnail(
            service = service,
            fileId = sticker.thumbnailFileId,
            initialPath = sticker.thumbnailPath,
            contentDescription = sticker.emoji.ifBlank {
                stringResource(R.string.preview_sticker)
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            placeholderIconRes = R.drawable.ic_sticker,
        )
    }
}

@Composable
private fun PickerThumbnail(
    service: TdlibService,
    fileId: Int?,
    initialPath: String?,
    contentDescription: String?,
    placeholderIconRes: Int,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
) {
    var path by remember(fileId, initialPath) { mutableStateOf(initialPath) }

    LaunchedEffect(fileId, initialPath) {
        val id = fileId
        if (path == null && id != null && id != 0) {
            service.downloadFile(id) { downloaded ->
                if (downloaded != null) {
                    path = downloaded
                }
            }
        }
    }

    val currentPath = path
    if (currentPath != null) {
        AsyncImage(
            model = File(currentPath),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
        )
    } else {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(placeholderIconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun PickerLoading(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        DelayedLoadingIndicator(
            modifier = Modifier.size(28.dp),
        )
    }
}
