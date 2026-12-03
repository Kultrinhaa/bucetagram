package com.kultri.bucetagram.ui.contacts

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.kultri.bucetagram.R
import com.kultri.bucetagram.ui.components.EmptyState

@Composable
fun ContactsScreen(modifier: Modifier = Modifier) {
    EmptyState(
        title = stringResource(R.string.contacts_empty_title),
        description = stringResource(R.string.contacts_empty_description),
        modifier = modifier,
    )
}
