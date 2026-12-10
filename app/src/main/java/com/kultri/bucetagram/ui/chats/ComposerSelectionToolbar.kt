package com.kultri.bucetagram.ui.chats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.kultri.bucetagram.R
import kotlin.math.roundToInt

internal data class ComposerToolbarMenu(
    val anchor: Rect,
    val onCopyRequested: (() -> Unit)?,
    val onPasteRequested: (() -> Unit)?,
    val onCutRequested: (() -> Unit)?,
    val onSelectAllRequested: (() -> Unit)?,
)

/**
 * Text toolbar for the composer. It replaces the platform toolbar so the formatting actions can
 * live next to the text selection instead of in a permanent bar above the input.
 */
internal class ComposerTextToolbar : TextToolbar {
    var menu by mutableStateOf<ComposerToolbarMenu?>(null)
        private set

    private var currentStatus by mutableStateOf(TextToolbarStatus.Hidden)

    override val status: TextToolbarStatus
        get() = currentStatus

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?,
    ) {
        menu = ComposerToolbarMenu(
            anchor = rect,
            onCopyRequested = onCopyRequested,
            onPasteRequested = onPasteRequested,
            onCutRequested = onCutRequested,
            onSelectAllRequested = onSelectAllRequested,
        )
        currentStatus = TextToolbarStatus.Shown
    }

    override fun hide() {
        menu = null
        currentStatus = TextToolbarStatus.Hidden
    }
}

@Composable
internal fun ComposerSelectionToolbar(
    toolbar: ComposerTextToolbar,
    selection: TextRange,
    onFormat: (String) -> Unit,
    onQuote: () -> Unit,
) {
    val menu = toolbar.menu ?: return
    var formatsExpanded by remember { mutableStateOf(false) }
    val hasSelection = !selection.collapsed ||
        menu.onCutRequested != null ||
        menu.onCopyRequested != null
    val margin = with(LocalDensity.current) { 8.dp.roundToPx() }
    val positionProvider = remember(menu.anchor, margin) {
        SelectionToolbarPositionProvider(menu.anchor, margin)
    }

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = toolbar::hide,
        properties = PopupProperties(focusable = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 3.dp,
            shadowElevation = 8.dp,
        ) {
            Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    menu.onCutRequested?.let { onCut ->
                        ToolbarTextAction(
                            label = stringResource(R.string.chat_action_cut),
                            onClick = {
                                toolbar.hide()
                                onCut()
                            },
                        )
                    }
                    menu.onCopyRequested?.let { onCopy ->
                        ToolbarTextAction(
                            label = stringResource(R.string.chat_action_copy),
                            onClick = {
                                toolbar.hide()
                                onCopy()
                            },
                        )
                    }
                    menu.onPasteRequested?.let { onPaste ->
                        ToolbarTextAction(
                            label = stringResource(R.string.chat_action_paste),
                            onClick = {
                                toolbar.hide()
                                onPaste()
                            },
                        )
                    }
                    menu.onSelectAllRequested?.let { onSelectAll ->
                        ToolbarTextAction(
                            label = stringResource(R.string.chat_action_select_all),
                            onClick = onSelectAll,
                        )
                    }
                    if (hasSelection) {
                        IconButton(
                            onClick = { formatsExpanded = !formatsExpanded },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (formatsExpanded) {
                                        R.drawable.ic_close
                                    } else {
                                        R.drawable.ic_more_vert
                                    },
                                ),
                                contentDescription = stringResource(R.string.chat_format_tools),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                if (formatsExpanded && hasSelection) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SelectionFormatAction(
                            iconRes = R.drawable.ic_format_bold,
                            labelRes = R.string.chat_format_bold,
                        ) { onFormat("**") }
                        SelectionFormatAction(
                            iconRes = R.drawable.ic_format_italic,
                            labelRes = R.string.chat_format_italic,
                        ) { onFormat("*") }
                        SelectionFormatAction(
                            iconRes = R.drawable.ic_format_underline,
                            labelRes = R.string.chat_format_underline,
                        ) { onFormat("__") }
                        SelectionFormatAction(
                            iconRes = R.drawable.ic_format_strike,
                            labelRes = R.string.chat_format_strike,
                        ) { onFormat("~~") }
                        SelectionFormatAction(
                            iconRes = R.drawable.ic_format_code,
                            labelRes = R.string.chat_format_code,
                        ) { onFormat("`") }
                        SelectionFormatAction(
                            iconRes = R.drawable.ic_format_spoiler,
                            labelRes = R.string.chat_format_spoiler,
                        ) { onFormat("||") }
                        SelectionFormatAction(
                            iconRes = R.drawable.ic_format_quote,
                            labelRes = R.string.chat_format_quote,
                            onClick = {
                                onQuote()
                                toolbar.hide()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolbarTextAction(
    label: String,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLargeEmphasized,
        )
    }
}

@Composable
private fun SelectionFormatAction(
    iconRes: Int,
    labelRes: Int,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(40.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = stringResource(labelRes),
            modifier = Modifier.size(20.dp),
        )
    }
}

private class SelectionToolbarPositionProvider(
    private val anchor: Rect,
    private val margin: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val maxX = (windowSize.width - popupContentSize.width - margin).coerceAtLeast(margin)
        val centeredX = (anchor.left + (anchor.width - popupContentSize.width) / 2f).roundToInt()
        val x = centeredX.coerceIn(margin, maxX)
        val above = anchor.top.roundToInt() - popupContentSize.height - margin
        val below = anchor.bottom.roundToInt() + margin
        val y = if (above >= margin) above else below
        return IntOffset(x, y)
    }
}
