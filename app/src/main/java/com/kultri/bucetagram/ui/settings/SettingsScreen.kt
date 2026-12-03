package com.kultri.bucetagram.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.kultri.bucetagram.R

private val settingsItems = listOf(
    R.string.settings_devices,
    R.string.settings_notifications,
    R.string.settings_data_storage,
    R.string.settings_privacy_security,
    R.string.settings_themes,
    R.string.settings_language,
    R.string.settings_about,
    R.string.settings_logout,
)

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onLogout: () -> Unit = {},
) {
    LazyColumn(modifier = modifier.fillMaxSize()) {
        items(settingsItems) { titleRes ->
            ListItem(
                headlineContent = { Text(text = stringResource(titleRes)) },
                modifier = Modifier.clickable {
                    if (titleRes == R.string.settings_logout) {
                        onLogout()
                    }
                },
            )
            HorizontalDivider()
        }
    }
}
