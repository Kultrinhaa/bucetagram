package com.kultri.bucetagram.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext

@Composable
fun BucetagramTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    accentPalette: AccentPalette = AccentPalette.Default,
    stylePack: StylePack = LocalStylePack.current,
    content: @Composable () -> Unit,
) {
    val baseColorScheme = when {
        dynamicColor && accentPalette == AccentPalette.Default &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        else -> stylePack.colorScheme(darkTheme)
    }
    val colorScheme = baseColorScheme.withAccent(accentPalette, darkTheme)

    CompositionLocalProvider(LocalStylePack provides stylePack) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            typography = stylePack.typography(),
            shapes = stylePack.shapes(),
            content = content,
        )
    }
}
