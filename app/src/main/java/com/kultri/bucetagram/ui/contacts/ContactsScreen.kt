package com.kultri.bucetagram.ui.contacts

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kultri.bucetagram.R
import com.kultri.bucetagram.data.TdlibService
import com.kultri.bucetagram.model.GlobalContactResult
import com.kultri.bucetagram.ui.components.EmptyState
import com.kultri.bucetagram.ui.chats.AppSheet
import com.kultri.bucetagram.ui.chats.SheetActionItem
import com.kultri.bucetagram.ui.chats.SheetActions
import com.kultri.bucetagram.ui.chats.SheetHeader
import com.kultri.bucetagram.ui.components.expressivePressScale
import com.kultri.bucetagram.ui.components.rememberLongPressHaptic
import java.io.File
import com.kultri.bucetagram.ui.components.ExpressiveSearchField
import com.kultri.bucetagram.ui.components.ExpressiveTextField
import com.kultri.bucetagram.ui.components.DelayedLoadingIndicator

@Composable
fun ContactsScreen(
    service: TdlibService,
    modifier: Modifier = Modifier,
    hidePhoneNumbers: Boolean = false,
    onOpenContact: (Long) -> Unit,
    onOpenSearch: (() -> Unit)? = null,
) {
    val state by service.contacts.collectAsState()
    val context = LocalContext.current
    val haptic = rememberLongPressHaptic()
    var query by rememberSaveable { mutableStateOf("") }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var deletingContact by remember { mutableStateOf<GlobalContactResult?>(null) }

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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExpressiveSearchField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text(text = stringResource(R.string.contacts_search_hint)) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                    )
                },
                trailingIcon = if (query.isNotBlank()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = stringResource(R.string.cd_close),
                            )
                        }
                    }
                } else {
                    null
                },
            )
            IconButton(onClick = { showAddDialog = true }) {
                Icon(
                    painter = painterResource(R.drawable.ic_person_add),
                    contentDescription = stringResource(R.string.contacts_add),
                )
            }
        }

        when {
            state.isLoading && state.contacts.isEmpty() -> {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    DelayedLoadingIndicator(modifier = Modifier.size(40.dp))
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
                    iconRes = R.drawable.ic_error,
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
                        iconRes = R.drawable.ic_contacts,
                    )
                } else {
                    EmptyState(
                        title = stringResource(R.string.contacts_no_results_title),
                        description = stringResource(R.string.contacts_no_results_description),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        iconRes = R.drawable.ic_search,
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
                            onLongClick = {
                                haptic()
                                deletingContact = contact
                            },
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddContactDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { firstName, lastName, phone ->
                service.addContact(
                    firstName = firstName,
                    lastName = lastName,
                    phoneNumber = phone,
                    onSuccess = {
                        Toast.makeText(
                            context,
                            R.string.contacts_add_success,
                            Toast.LENGTH_SHORT,
                        ).show()
                        showAddDialog = false
                    },
                    onError = { message ->
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    },
                )
            },
        )
    }

    deletingContact?.let { contact ->
        AppSheet(onDismissRequest = { deletingContact = null }) {
            SheetHeader(
                title = stringResource(R.string.contacts_delete_confirm_title),
                subtitle = contact.displayName,
                iconRes = R.drawable.ic_delete,
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
            Text(
                text = stringResource(
                    R.string.contacts_delete_confirm_text,
                    contact.displayName,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )
            SheetActionItem(
                label = stringResource(R.string.contacts_delete),
                iconRes = R.drawable.ic_delete,
                destructive = true,
                onClick = {
                    deletingContact = null
                    service.deleteContact(
                        userId = contact.userId,
                        onSuccess = {
                            Toast.makeText(
                                context,
                                R.string.contacts_delete_success,
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                        onError = { message ->
                            Toast.makeText(
                                context,
                                message,
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                    )
                },
            )
            SheetActionItem(
                label = stringResource(R.string.action_cancel),
                iconRes = R.drawable.ic_close,
                onClick = { deletingContact = null },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContactRow(
    contact: GlobalContactResult,
    hidePhoneNumbers: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .expressivePressScale(interactionSource)
            .clip(MaterialTheme.shapes.medium)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick,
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

@Composable
private fun AddContactDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String) -> Unit,
) {
    var firstName by rememberSaveable { mutableStateOf("") }
    var lastName by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    val canSave = firstName.isNotBlank() && phone.isNotBlank()

    AppSheet(onDismissRequest = onDismiss) {
        SheetHeader(
            title = stringResource(R.string.contacts_add_title),
            iconRes = R.drawable.ic_person_add,
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ExpressiveTextField(
                value = firstName,
                onValueChange = { firstName = it },
                label = { Text(text = stringResource(R.string.contacts_first_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            ExpressiveTextField(
                value = lastName,
                onValueChange = { lastName = it },
                label = { Text(text = stringResource(R.string.contacts_last_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            ExpressiveTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text(text = stringResource(R.string.contacts_phone)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        SheetActions(
            confirmLabelRes = R.string.contacts_add_action,
            confirmEnabled = canSave,
            onConfirm = {
                if (canSave) {
                    onAdd(firstName.trim(), lastName.trim(), phone.trim())
                }
            },
            cancelLabelRes = R.string.action_cancel,
            onCancel = onDismiss,
        )
    }
}
