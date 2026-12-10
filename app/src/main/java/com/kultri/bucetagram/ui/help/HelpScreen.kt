package com.kultri.bucetagram.ui.help

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kultri.bucetagram.BuildConfig
import com.kultri.bucetagram.R
import com.kultri.bucetagram.data.TdlibService
import com.kultri.bucetagram.ui.components.expressivePressScale
import kotlin.random.Random

private enum class HelpSection {
    Folders,
    Links,
}

private object HelpSessionSection {
    val current: HelpSection = if (Random.nextBoolean()) {
        HelpSection.Folders
    } else {
        HelpSection.Links
    }
}

@Composable
fun HelpScreen(
    service: TdlibService,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val tdlibVersion by service.tdlibVersion.collectAsState()
    var showTips by remember {
        mutableStateOf(HelpSessionSection.current == HelpSection.Folders)
    }

    fun openLink(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            Toast.makeText(context, R.string.help_open_failed, Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            HelpHero()
        }
        item {
            TextButton(
                onClick = { showTips = !showTips },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    painter = painterResource(
                        if (showTips) R.drawable.ic_link else R.drawable.ic_help,
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = stringResource(
                        if (showTips) R.string.help_show_links else R.string.help_show_tips,
                    ),
                    style = MaterialTheme.typography.labelLargeEmphasized,
                )
            }
        }
        if (showTips) {
            item {
                HelpSectionTitle(stringResource(R.string.help_folders_title))
            }
            item {
                HelpTip(
                    iconRes = R.drawable.ic_folder_custom,
                    title = stringResource(R.string.help_folder_actions_title),
                    description = stringResource(R.string.help_folder_actions_description),
                )
            }
            item {
                HelpTip(
                    iconRes = R.drawable.ic_visibility_off,
                    title = stringResource(R.string.help_folder_hidden_title),
                    description = stringResource(R.string.help_folder_hidden_description),
                )
            }
            item {
                HelpTip(
                    iconRes = R.drawable.ic_share,
                    title = stringResource(R.string.help_folder_share_title),
                    description = stringResource(R.string.help_folder_share_description),
                )
            }
        } else {
            item {
                HelpSectionTitle(stringResource(R.string.help_links_title))
            }
            item {
                HelpLink(
                    iconRes = R.drawable.ic_help,
                    title = stringResource(R.string.help_telegram_faq),
                    onClick = { openLink("https://telegram.org/faq") },
                )
            }
            item {
                HelpLink(
                    iconRes = R.drawable.ic_lock,
                    title = stringResource(R.string.help_privacy_policy),
                    onClick = { openLink("https://telegram.org/privacy") },
                )
            }
            item {
                HelpLink(
                    iconRes = R.drawable.ic_description,
                    title = stringResource(R.string.help_terms),
                    onClick = { openLink("https://telegram.org/tos") },
                )
            }
            item {
                HelpLink(
                    iconRes = R.drawable.ic_android_logo,
                    title = stringResource(R.string.about_source_code),
                    onClick = { openLink("https://github.com/Kultrinhaa/bucetagram") },
                )
            }
            item {
                HelpLink(
                    iconRes = R.drawable.ic_error,
                    title = stringResource(R.string.help_report_bug),
                    onClick = { openLink("https://github.com/Kultrinhaa/bucetagram/issues") },
                )
            }
        }
        item {
            Spacer(modifier = Modifier.height(4.dp))
        }
        item {
            HelpAbout(versionName = BuildConfig.VERSION_NAME, tdlibVersion = tdlibVersion)
        }
    }
}

@Composable
private fun HelpHero() {
    val heroShape = MaterialShapes.Cookie9Sided.toShape()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(MaterialTheme.colorScheme.primary, heroShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_help),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(32.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.help_hero_title),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.help_hero_description),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun HelpSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmallEmphasized,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp),
    )
}

@Composable
private fun HelpTip(
    iconRes: Int,
    title: String,
    description: String,
) {
    val iconShape = MaterialShapes.Cookie4Sided.toShape()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, iconShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HelpLink(
    iconRes: Int,
    title: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .expressivePressScale(interactionSource),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        ListItem(
            headlineContent = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLargeEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingContent = {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            trailingContent = {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_forward),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            modifier = Modifier.clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            ),
        )
    }
}

@Composable
private fun HelpAbout(
    versionName: String,
    tdlibVersion: String,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        Text(
            text = stringResource(R.string.about_app_version, versionName),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        if (tdlibVersion.isNotBlank()) {
            Text(
                text = stringResource(R.string.about_tdlib_version, tdlibVersion),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}
