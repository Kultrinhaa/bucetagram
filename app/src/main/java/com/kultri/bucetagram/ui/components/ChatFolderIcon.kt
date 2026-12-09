package com.kultri.bucetagram.ui.components

import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import com.kultri.bucetagram.R
import com.kultri.bucetagram.model.ChatFolderIcons

private val folderIconRes: Map<String, Int> = mapOf(
    "All" to R.drawable.ic_folder_all,
    "Unread" to R.drawable.ic_folder_unread,
    "Unmuted" to R.drawable.ic_folder_unmuted,
    "Bots" to R.drawable.ic_folder_bots,
    "Channels" to R.drawable.ic_folder_channels,
    "Groups" to R.drawable.ic_folder_groups,
    "Private" to R.drawable.ic_folder_private,
    "Custom" to R.drawable.ic_folder_custom,
    "Setup" to R.drawable.ic_folder_setup,
    "Cat" to R.drawable.ic_folder_cat,
    "Crown" to R.drawable.ic_folder_crown,
    "Favorite" to R.drawable.ic_folder_favorite,
    "Flower" to R.drawable.ic_folder_flower,
    "Game" to R.drawable.ic_folder_game,
    "Home" to R.drawable.ic_folder_home,
    "Love" to R.drawable.ic_folder_love,
    "Mask" to R.drawable.ic_folder_mask,
    "Party" to R.drawable.ic_folder_party,
    "Sport" to R.drawable.ic_folder_sport,
    "Study" to R.drawable.ic_folder_study,
    "Trade" to R.drawable.ic_folder_trade,
    "Travel" to R.drawable.ic_folder_travel,
    "Work" to R.drawable.ic_folder_work,
    "Airplane" to R.drawable.ic_folder_airplane,
    "Book" to R.drawable.ic_folder_book,
    "Light" to R.drawable.ic_folder_light,
    "Like" to R.drawable.ic_folder_like,
    "Money" to R.drawable.ic_folder_money,
    "Note" to R.drawable.ic_folder_note,
    "Palette" to R.drawable.ic_folder_palette,
)

fun chatFolderIconRes(name: String): Int? = folderIconRes[name]

@Composable
fun ChatFolderIcon(
    name: String,
    modifier: Modifier = Modifier,
) {
    val res = folderIconRes[name]
    if (res != null) {
        Icon(
            painter = painterResource(res),
            contentDescription = null,
            modifier = modifier,
        )
    } else {
        Text(
            text = ChatFolderIcons.emojiFor(name).ifBlank { "📁" },
            modifier = modifier,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
}
