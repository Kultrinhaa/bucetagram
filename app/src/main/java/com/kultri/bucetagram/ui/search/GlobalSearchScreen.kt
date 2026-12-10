package com.kultri.bucetagram.ui.search

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kultri.bucetagram.R
import com.kultri.bucetagram.data.TdlibService
import com.kultri.bucetagram.model.ChatSummary
import com.kultri.bucetagram.model.GlobalChatResult
import com.kultri.bucetagram.model.GlobalContactResult
import com.kultri.bucetagram.model.GlobalMessageResult
import com.kultri.bucetagram.ui.components.EmptyState
import com.kultri.bucetagram.ui.components.expressivePressScale
import kotlinx.coroutines.delay
import java.io.File

private const val SECTION_LIMIT = 5

private data class SettingsSearchResult(
    val title: String,
    val subtitle: String,
)

@Composable
fun GlobalSearchScreen(
    service: TdlibService,
    onOpenChat: (ChatSummary) -> Unit,
    onOpenContact: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    hidePhoneNumbers: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val state by service.globalSearch.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var publicExpanded by rememberSaveable { mutableStateOf(false) }
    var chatsExpanded by rememberSaveable { mutableStateOf(false) }
    var contactsExpanded by rememberSaveable { mutableStateOf(false) }
    var messagesExpanded by rememberSaveable { mutableStateOf(false) }
    var settingsExpanded by rememberSaveable { mutableStateOf(false) }

    val settingsResults = rememberSettingsResults(query)

    LaunchedEffect(query) {
        publicExpanded = false
        chatsExpanded = false
        contactsExpanded = false
        messagesExpanded = false
        settingsExpanded = false
        if (query.isBlank()) {
            service.searchGlobal("")
            return@LaunchedEffect
        }
        delay(250)
        service.searchGlobal(query)
    }

    val localChatIds = remember(state.chats) { state.chats.mapTo(mutableSetOf()) { it.id } }
    val publicChats = remember(state.publicChats, localChatIds) {
        state.publicChats.filterNot { it.chat.id in localChatIds }
    }
    val hasResults = publicChats.isNotEmpty() ||
        state.chats.isNotEmpty() ||
        state.contacts.isNotEmpty() ||
        state.messages.isNotEmpty() ||
        settingsResults.isNotEmpty()

    Column(modifier = modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            placeholder = { Text(text = stringResource(R.string.search_hint)) },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null,
                )
            },
            trailingIcon = {
                if (query.isNotBlank()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.cd_close),
                        )
                    }
                }
            },
            shape = CircleShape,
            singleLine = true,
        )

        when {
            state.query.isBlank() -> EmptyState(
                title = stringResource(R.string.search_empty_title),
                description = stringResource(R.string.search_empty_description),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                iconRes = R.drawable.ic_search,
            )
            state.isLoading && !hasResults -> Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                LoadingIndicator(modifier = Modifier.size(40.dp))
            }
            !hasResults -> EmptyState(
                title = stringResource(R.string.search_no_results),
                description = stringResource(R.string.search_no_results_description),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                iconRes = R.drawable.ic_search,
            )
            else -> LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 88.dp),
            ) {
                if (publicChats.isNotEmpty()) {
                    item(key = "public_header") {
                        SearchSectionHeader(title = stringResource(R.string.search_global_section))
                    }
                    val shown = if (publicExpanded) publicChats else publicChats.take(SECTION_LIMIT)
                    items(shown, key = { "public_${it.chat.id}" }) { result ->
                        SearchPublicChatRow(
                            result = result,
                            onClick = { onOpenChat(result.chat) },
                        )
                    }
                    if (!publicExpanded && publicChats.size > SECTION_LIMIT) {
                        item(key = "public_more") {
                            SearchSeeMoreRow(
                                count = publicChats.size - SECTION_LIMIT,
                                onClick = { publicExpanded = true },
                            )
                        }
                    } else if (publicExpanded && publicChats.size > SECTION_LIMIT) {
                        item(key = "public_less") {
                            SearchShowLessRow(onClick = { publicExpanded = false })
                        }
                    }
                }
                if (state.chats.isNotEmpty()) {
                    item(key = "chats_header") {
                        SearchSectionHeader(title = stringResource(R.string.search_chats_section))
                    }
                    val shown = if (chatsExpanded) state.chats else state.chats.take(SECTION_LIMIT)
                    items(shown, key = { "chat_${it.id}" }) { chat ->
                        SearchChatRow(chat = chat, onClick = { onOpenChat(chat) })
                    }
                    if (!chatsExpanded && state.chats.size > SECTION_LIMIT) {
                        item(key = "chats_more") {
                            SearchSeeMoreRow(
                                count = state.chats.size - SECTION_LIMIT,
                                onClick = { chatsExpanded = true },
                            )
                        }
                    }
                }
                if (state.contacts.isNotEmpty()) {
                    item(key = "contacts_header") {
                        SearchSectionHeader(title = stringResource(R.string.search_contacts_section))
                    }
                    val shown = if (contactsExpanded) {
                        state.contacts
                    } else {
                        state.contacts.take(SECTION_LIMIT)
                    }
                    items(shown, key = { "contact_${it.userId}" }) { contact ->
                        SearchContactRow(
                            contact = contact,
                            hidePhoneNumbers = hidePhoneNumbers,
                            onClick = { onOpenContact(contact.userId) },
                        )
                    }
                    if (!contactsExpanded && state.contacts.size > SECTION_LIMIT) {
                        item(key = "contacts_more") {
                            SearchSeeMoreRow(
                                count = state.contacts.size - SECTION_LIMIT,
                                onClick = { contactsExpanded = true },
                            )
                        }
                    }
                }
                if (state.messages.isNotEmpty()) {
                    item(key = "messages_header") {
                        SearchSectionHeader(title = stringResource(R.string.search_messages_section))
                    }
                    val shown = if (messagesExpanded) {
                        state.messages
                    } else {
                        state.messages.take(SECTION_LIMIT)
                    }
                    items(
                        shown,
                        key = { "message_${it.chat.id}_${it.message.id}" },
                    ) { result ->
                        SearchMessageRow(
                            result = result,
                            onClick = { onOpenChat(result.chat) },
                        )
                    }
                    if (!messagesExpanded && state.messages.size > SECTION_LIMIT) {
                        item(key = "messages_more") {
                            SearchSeeMoreRow(
                                count = state.messages.size - SECTION_LIMIT,
                                onClick = { messagesExpanded = true },
                            )
                        }
                    }
                }
                if (settingsResults.isNotEmpty()) {
                    item(key = "settings_header") {
                        SearchSectionHeader(title = stringResource(R.string.search_settings_section))
                    }
                    val shown = if (settingsExpanded) {
                        settingsResults
                    } else {
                        settingsResults.take(SECTION_LIMIT)
                    }
                    items(shown, key = { "setting_${it.title}" }) { result ->
                        SearchSettingRow(
                            result = result,
                            onClick = onOpenSettings,
                        )
                    }
                    if (!settingsExpanded && settingsResults.size > SECTION_LIMIT) {
                        item(key = "settings_more") {
                            SearchSeeMoreRow(
                                count = settingsResults.size - SECTION_LIMIT,
                                onClick = { settingsExpanded = true },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberSettingsResults(query: String): List<SettingsSearchResult> {
    val entries = listOf(
        SettingsSearchResult(
            stringResource(R.string.settings_profile),
            stringResource(R.string.settings_profile),
        ),
        SettingsSearchResult(
            stringResource(R.string.settings_devices),
            stringResource(R.string.settings_privacy_security),
        ),
        SettingsSearchResult(
            stringResource(R.string.settings_notifications),
            stringResource(R.string.settings_notifications),
        ),
        SettingsSearchResult(
            stringResource(R.string.settings_data_storage),
            stringResource(R.string.settings_data_storage),
        ),
        SettingsSearchResult(
            stringResource(R.string.settings_privacy_security),
            stringResource(R.string.settings_privacy_security),
        ),
        SettingsSearchResult(
            stringResource(R.string.settings_themes),
            stringResource(R.string.settings_themes),
        ),
        SettingsSearchResult(
            stringResource(R.string.themes_style),
            stringResource(R.string.settings_themes),
        ),
        SettingsSearchResult(
            stringResource(R.string.themes_header_position),
            stringResource(R.string.settings_themes),
        ),
        SettingsSearchResult(
            stringResource(R.string.themes_blur_menu),
            stringResource(R.string.settings_themes),
        ),
        SettingsSearchResult(
            stringResource(R.string.copy_format_title),
            stringResource(R.string.settings_themes),
        ),
        SettingsSearchResult(
            stringResource(R.string.settings_language),
            stringResource(R.string.settings_language),
        ),
        SettingsSearchResult(
            stringResource(R.string.settings_about),
            stringResource(R.string.settings_about),
        ),
    )
    return remember(query, entries) {
        val term = query.trim()
        if (term.isBlank()) {
            emptyList()
        } else {
            entries.filter { entry ->
                entry.title.contains(term, ignoreCase = true) ||
                    entry.subtitle.contains(term, ignoreCase = true)
            }.distinctBy { it.title to it.subtitle }
        }
    }
}

@Composable
private fun SearchSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
    )
}

@Composable
private fun SearchSeeMoreRow(
    count: Int,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .blur(5.dp)
                .padding(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(12.dp)
                    .background(
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
                        RoundedCornerShape(6.dp),
                    ),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.45f)
                    .height(10.dp)
                    .background(
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f),
                        RoundedCornerShape(5.dp),
                    ),
            )
        }
        Surface(
            modifier = Modifier.align(Alignment.Center),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Text(
                text = stringResource(R.string.search_see_more, count),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun SearchShowLessRow(onClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        TextButton(onClick = onClick) {
            Text(text = stringResource(R.string.search_show_less))
        }
    }
}

@Composable
private fun SearchPublicChatRow(
    result: GlobalChatResult,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .expressivePressScale(interactionSource)
            .clip(MaterialTheme.shapes.medium)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchAvatar(chat = result.chat)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = result.chat.title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = listOfNotNull(
                    result.username?.takeIf { it.isNotBlank() }?.let { "@$it" },
                    stringResource(
                        if (result.isChannel) R.string.search_channel_label
                        else R.string.search_group_label,
                    ),
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SearchChatRow(
    chat: ChatSummary,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .expressivePressScale(interactionSource)
            .clip(MaterialTheme.shapes.medium)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchAvatar(chat = chat)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = chat.title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (chat.lastMessage.isNotBlank()) {
                Text(
                    text = chat.lastMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SearchContactRow(
    contact: GlobalContactResult,
    hidePhoneNumbers: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .expressivePressScale(interactionSource)
            .clip(MaterialTheme.shapes.medium)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ContactAvatar(contact = contact)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.displayName,
                style = MaterialTheme.typography.titleMediumEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val supporting = listOfNotNull(
                contact.username?.takeIf { it.isNotBlank() }?.let { "@$it" },
                contact.phoneNumber?.takeIf { !hidePhoneNumbers && it.isNotBlank() },
            ).joinToString(" · ")
            if (supporting.isNotBlank()) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SearchMessageRow(
    result: GlobalMessageResult,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .expressivePressScale(interactionSource)
            .clip(MaterialTheme.shapes.medium)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchAvatar(chat = result.chat)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = result.chat.title,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(modifier = Modifier.width(8.dp))
                if (!result.message.replyToQuoteText.isNullOrBlank()) {
                    Icon(
                        painter = painterResource(R.drawable.ic_format_quote),
                        contentDescription = stringResource(R.string.chat_quoted_marker),
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = result.message.time,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = result.message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SearchSettingRow(
    result: SettingsSearchResult,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .expressivePressScale(interactionSource)
            .clip(MaterialTheme.shapes.medium)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier.size(44.dp),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.tertiaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = result.title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = result.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SearchAvatar(chat: ChatSummary) {
    Surface(
        modifier = Modifier.size(44.dp),
        shape = MaterialTheme.shapes.medium,
        color = if (chat.isGroup) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
    ) {
        Box(contentAlignment = Alignment.Center) {
            val photoPath = chat.photoPath
            if (photoPath != null) {
                AsyncImage(
                    model = File(photoPath),
                    contentDescription = stringResource(R.string.cd_avatar),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else if (chat.isGroup) {
                Icon(
                    painter = painterResource(R.drawable.ic_group),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            } else {
                Text(
                    text = chat.initial,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun ContactAvatar(contact: GlobalContactResult) {
    Surface(
        modifier = Modifier.size(44.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            val photoPath = contact.photoPath
            if (photoPath != null) {
                AsyncImage(
                    model = File(photoPath),
                    contentDescription = stringResource(R.string.cd_avatar),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Text(
                    text = contact.initial,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}
