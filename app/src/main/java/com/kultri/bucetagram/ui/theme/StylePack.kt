package com.kultri.bucetagram.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

interface StylePack {
    val id: String

    @Composable
    fun colorScheme(darkTheme: Boolean): ColorScheme

    @Composable
    fun typography(): Typography

    @Composable
    fun shapes(): Shapes
}

object Material3StylePack : StylePack {
    override val id: String = "material3"

    @Composable
    override fun colorScheme(darkTheme: Boolean): ColorScheme =
        if (darkTheme) darkColorScheme() else lightColorScheme()

    @Composable
    override fun typography(): Typography = Typography()

    @Composable
    override fun shapes(): Shapes = Shapes()
}

val LocalStylePack = staticCompositionLocalOf<StylePack> { Material3StylePack }
