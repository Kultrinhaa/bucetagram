package com.kultri.bucetagram.ui.chats

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.kultri.bucetagram.R
import com.kultri.bucetagram.model.MessageUpload

/**
 * Upload ring with a cancel button, drawn over sending media. The ring is indeterminate until
 * TDLib reports progress, then follows it on the motion scheme's default effects spring.
 */
@Composable
internal fun MediaUploadProgress(
    upload: MessageUpload,
    contentDescription: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress by animateFloatAsState(
        targetValue = upload.progress ?: 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "uploadProgress",
    )
    Box(
        modifier = modifier
            .size(WavyProgressIndicatorDefaults.CircularContainerSize)
            .background(Color.Black.copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (upload.progress == null) {
            CircularWavyProgressIndicator(
                modifier = Modifier
                    .matchParentSize()
                    .semantics { this.contentDescription = contentDescription },
                color = Color.White,
                trackColor = Color.Transparent,
            )
        } else {
            CircularWavyProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .matchParentSize()
                    .semantics { this.contentDescription = contentDescription },
                color = Color.White,
                trackColor = Color.Transparent,
            )
        }
        IconButton(
            onClick = onCancel,
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = stringResource(R.string.chat_upload_cancel),
            )
        }
    }
}
