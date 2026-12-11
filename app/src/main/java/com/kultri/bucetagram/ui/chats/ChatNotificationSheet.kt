package com.kultri.bucetagram.ui.chats

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kultri.bucetagram.R
import com.kultri.bucetagram.ui.components.expressivePressScale
import kotlinx.coroutines.launch

private const val MUTE_1_HOUR = 3_600
private const val MUTE_8_HOURS = 28_800
private const val MUTE_1_DAY = 86_400
private const val MUTE_1_WEEK = 604_800

// TDLib satura qualquer mute acima de 366 dias em "para sempre".
private const val MUTE_FOREVER_THRESHOLD = 366 * 86_400

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatNotificationSheet(
    chatTitle: String,
    isMuted: Boolean,
    muteForSeconds: Int,
    showPreview: Boolean = true,
    onDismiss: () -> Unit,
    onSelectMute: (Int) -> Unit,
    onTogglePreview: (Boolean) -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var previewEnabled by remember(showPreview) { mutableStateOf(showPreview) }

    fun choose(seconds: Int) {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) {
                onSelectMute(seconds)
                onDismiss()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialShapes.Cookie4Sided.toShape(),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(
                            if (isMuted) R.drawable.ic_volume_off else R.drawable.ic_notifications,
                        ),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.chat_notifications_title),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                    )
                    Text(
                        text = chatTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            !isMuted -> stringResource(R.string.chat_notifications_on)
                            muteForSeconds >= MUTE_FOREVER_THRESHOLD ->
                                stringResource(R.string.chat_notifications_muted_forever)
                            else -> stringResource(R.string.chat_notifications_muted)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Text(
                text = stringResource(R.string.chat_notifications_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            if (isMuted) {
                NotificationOption(
                    iconRes = R.drawable.ic_notifications,
                    labelRes = R.string.chat_notifications_unmute,
                    onClick = { choose(0) },
                )
            }
            NotificationOption(
                iconRes = R.drawable.ic_schedule,
                labelRes = R.string.chat_notifications_for_1h,
                onClick = { choose(MUTE_1_HOUR) },
            )
            NotificationOption(
                iconRes = R.drawable.ic_schedule,
                labelRes = R.string.chat_notifications_for_8h,
                onClick = { choose(MUTE_8_HOURS) },
            )
            NotificationOption(
                iconRes = R.drawable.ic_schedule,
                labelRes = R.string.chat_notifications_for_1d,
                onClick = { choose(MUTE_1_DAY) },
            )
            NotificationOption(
                iconRes = R.drawable.ic_schedule,
                labelRes = R.string.chat_notifications_for_1w,
                onClick = { choose(MUTE_1_WEEK) },
            )
            NotificationOption(
                iconRes = R.drawable.ic_volume_off,
                labelRes = R.string.chat_notifications_forever,
                onClick = { choose(Int.MAX_VALUE) },
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.chat_notifications_preview),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                    )
                    Text(
                        text = stringResource(R.string.chat_notifications_preview_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = previewEnabled,
                    onCheckedChange = { checked ->
                        previewEnabled = checked
                        onTogglePreview(checked)
                    },
                )
            }
        }
    }
}

@Composable
private fun NotificationOption(
    iconRes: Int,
    labelRes: Int,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    ListItem(
        headlineContent = {
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.bodyLargeEmphasized,
            )
        },
        leadingContent = {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier
            .expressivePressScale(interactionSource)
            .clip(MaterialTheme.shapes.medium)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            ),
    )
}
