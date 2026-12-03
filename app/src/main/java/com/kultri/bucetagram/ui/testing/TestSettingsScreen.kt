package com.kultri.bucetagram.ui.testing

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kultri.bucetagram.R
import com.kultri.bucetagram.model.ConnectionStatus
import com.kultri.bucetagram.model.HeaderTitleMode
import com.kultri.bucetagram.model.UserNameFormat
import com.kultri.bucetagram.model.UserProfile

object TestSettingsKeys {
    const val HeaderBrand = "header_brand"
    const val HeaderFirstName = "header_first_name"
    const val HeaderUsername = "header_username"
    const val HeaderFullName = "header_full_name"
    const val HeaderSectionOnly = "header_section_only"

    const val ConnectionLive = "connection_live"
    const val ConnectionReady = "connection_ready"
    const val ConnectionConnecting = "connection_connecting"
    const val ConnectionLoading = "connection_loading"
}

fun headerModeForKey(key: String): HeaderTitleMode = when (key) {
    TestSettingsKeys.HeaderFirstName -> HeaderTitleMode.UserName(UserNameFormat.FirstName)
    TestSettingsKeys.HeaderUsername -> HeaderTitleMode.UserName(UserNameFormat.Username)
    TestSettingsKeys.HeaderFullName -> HeaderTitleMode.UserName(UserNameFormat.FullName)
    TestSettingsKeys.HeaderSectionOnly -> HeaderTitleMode.SectionOnly
    else -> HeaderTitleMode.Brand
}

fun connectionStatusForKey(key: String): ConnectionStatus? = when (key) {
    TestSettingsKeys.ConnectionReady -> ConnectionStatus.Ready
    TestSettingsKeys.ConnectionConnecting -> ConnectionStatus.Connecting
    TestSettingsKeys.ConnectionLoading -> ConnectionStatus.Loading
    else -> null
}

fun HeaderTitleMode.toTestSettingsKey(): String = when (this) {
    HeaderTitleMode.Brand -> TestSettingsKeys.HeaderBrand
    HeaderTitleMode.SectionOnly -> TestSettingsKeys.HeaderSectionOnly
    is HeaderTitleMode.UserName -> when (format) {
        UserNameFormat.FirstName -> TestSettingsKeys.HeaderFirstName
        UserNameFormat.Username -> TestSettingsKeys.HeaderUsername
        UserNameFormat.FullName -> TestSettingsKeys.HeaderFullName
    }
}

private data class TestOption(
    val key: String,
    val labelRes: Int,
)

private val headerOptions = listOf(
    TestOption(TestSettingsKeys.HeaderBrand, R.string.test_header_brand),
    TestOption(TestSettingsKeys.HeaderFirstName, R.string.test_header_first_name),
    TestOption(TestSettingsKeys.HeaderUsername, R.string.test_header_username),
    TestOption(TestSettingsKeys.HeaderFullName, R.string.test_header_full_name),
    TestOption(TestSettingsKeys.HeaderSectionOnly, R.string.test_header_section_only),
)

private val connectionOptions = listOf(
    TestOption(TestSettingsKeys.ConnectionLive, R.string.test_connection_live),
    TestOption(TestSettingsKeys.ConnectionReady, R.string.test_connection_ready),
    TestOption(TestSettingsKeys.ConnectionConnecting, R.string.test_connection_connecting),
    TestOption(TestSettingsKeys.ConnectionLoading, R.string.test_connection_loading),
)

@Composable
fun TestSettingsScreen(
    headerModeKey: String,
    onHeaderModeKeyChange: (String) -> Unit,
    connectionKey: String,
    onConnectionKeyChange: (String) -> Unit,
    sampleUser: UserProfile,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier.fillMaxSize()) {
        item {
            SectionTitle(text = stringResource(R.string.test_section_header))
        }
        items(headerOptions) { option ->
            RadioRow(
                label = stringResource(option.labelRes),
                selected = option.key == headerModeKey,
                onClick = { onHeaderModeKeyChange(option.key) },
            )
        }
        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            SectionTitle(text = stringResource(R.string.test_section_connection))
        }
        items(connectionOptions) { option ->
            RadioRow(
                label = stringResource(option.labelRes),
                selected = option.key == connectionKey,
                onClick = { onConnectionKeyChange(option.key) },
            )
        }
        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            SectionTitle(text = stringResource(R.string.test_section_sample_user))
            Text(
                text = stringResource(
                    R.string.test_sample_user_summary,
                    sampleUser.displayName,
                    sampleUser.username.orEmpty(),
                ),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            SectionTitle(text = stringResource(R.string.test_section_gestures))
        }
        item { GestureHint(R.string.test_gesture_reply) }
        item { GestureHint(R.string.test_gesture_drawer) }
        item { GestureHint(R.string.test_gesture_back) }
        item { GestureHint(R.string.test_gesture_long_press) }
    }
}

@Composable
private fun GestureHint(labelRes: Int) {
    Text(
        text = stringResource(labelRes),
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun RadioRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}
