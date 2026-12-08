package com.kultri.bucetagram.ui.contacts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kultri.bucetagram.R
import com.kultri.bucetagram.data.TdlibService
import com.kultri.bucetagram.model.GlobalContactResult
import com.kultri.bucetagram.ui.components.EmptyState
import java.io.File

@Composable
fun ContactsScreen(
    service: TdlibService,
    hidePhoneNumbers: Boolean = false,
    onOpenContact: (Long) -> Unit,
    onOpenSearch: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val state by service.contacts.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        service.loadContacts(force = true)
    }

    val filtered = remember(state.contacts, query, hidePhoneNumbers) {
        val needle = query.trim()
        if (needle.isBlank()) {
            state.contacts
        } else {
            state.contacts.filter { contact ->
                contact.displayName.contains(needle, ignoreCase = true) ||
                    contact.username?.contains(needle, ignoreCase = true) == true ||
                    (!hidePhoneNumbers &&
                        contact.phoneNumber?.contains(needle, ignoreCase = true) == true)
            }
        }
    }
    val searchActionLabel = if (onOpenSearch != null) {
        stringResource(R.string.contacts_search_action)
    } else {
        null
    }

    Column(modifier = modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            placeholder = { Text(text = stringResource(R.string.contacts_search_hint)) },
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
            singleLine = true,
        )

        when {
            state.isLoading && state.contacts.isEmpty() -> {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingIndicator(modifier = Modifier.size(40.dp))
                }
            }
            state.error != null && state.contacts.isEmpty() -> {
                EmptyState(
                    title = stringResource(R.string.contacts_load_error_title),
                    description = state.error
                        ?: stringResource(R.string.contacts_load_error_description),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    actionLabel = stringResource(R.string.action_retry),
                    onAction = { service.loadContacts(force = true) },
                )
            }
            filtered.isEmpty() -> {
                if (state.contacts.isEmpty()) {
                    EmptyState(
                        title = stringResource(R.string.contacts_empty_title),
                        description = stringResource(R.string.contacts_empty_description),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        actionLabel = searchActionLabel,
                        onAction = onOpenSearch,
                    )
                } else {
                    EmptyState(
                        title = stringResource(R.string.contacts_no_results_title),
                        description = stringResource(R.string.contacts_no_results_description),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(filtered, key = { it.userId }) { contact ->
                        ContactRow(
                            contact = contact,
                            hidePhoneNumbers = hidePhoneNumbers,
                            onClick = { onOpenContact(contact.userId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactRow(
    contact: GlobalContactResult,
    hidePhoneNumbers: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ContactAvatar(contact = contact)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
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
private fun ContactAvatar(contact: GlobalContactResult) {
    Surface(
        modifier = Modifier.size(44.dp),
        shape = CircleShape,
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
