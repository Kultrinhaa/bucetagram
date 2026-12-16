package com.kultri.bucetagram.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay

/**
 * Material 3 Expressive indeterminate [LoadingIndicator] that only appears when loading takes
 * longer than [delayMillis], so quick loads do not flash an indicator. It fades in on the
 * theme's default effects spring.
 */
@Composable
fun DelayedLoadingIndicator(
    modifier: Modifier = Modifier,
    delayMillis: Long = 200L,
    contentDescription: String? = null,
    color: Color = Color.Unspecified,
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(delayMillis)
        shown = true
    }
    if (shown) {
        val alpha = remember { Animatable(0f) }
        val fadeSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
        LaunchedEffect(Unit) {
            alpha.animateTo(1f, fadeSpec)
        }
        LoadingIndicator(
            color = color,
            modifier = modifier
                .graphicsLayer { this.alpha = alpha.value }
                .then(
                    if (contentDescription != null) {
                        Modifier.semantics {
                            this.contentDescription = contentDescription
                        }
                    } else {
                        Modifier
                    },
                ),
        )
    }
}
