package com.kultri.bucetagram.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

enum class AccentPalette {
    Default,
    Blue,
    Teal,
    Purple,
    Orange,
    Pink,
    Green,
    Red,
}

private data class AccentColors(
    val primaryLight: Color,
    val onPrimaryLight: Color,
    val containerLight: Color,
    val onContainerLight: Color,
    val primaryDark: Color,
    val onPrimaryDark: Color,
    val containerDark: Color,
    val onContainerDark: Color,
)

private fun AccentPalette.colors(): AccentColors? = when (this) {
    AccentPalette.Default -> null
    AccentPalette.Blue -> AccentColors(
        primaryLight = Color(0xFF0061A4),
        onPrimaryLight = Color(0xFFFFFFFF),
        containerLight = Color(0xFFD1E4FF),
        onContainerLight = Color(0xFF001D36),
        primaryDark = Color(0xFF9ECAFF),
        onPrimaryDark = Color(0xFF003258),
        containerDark = Color(0xFF00497D),
        onContainerDark = Color(0xFFD1E4FF),
    )
    AccentPalette.Teal -> AccentColors(
        primaryLight = Color(0xFF006A60),
        onPrimaryLight = Color(0xFFFFFFFF),
        containerLight = Color(0xFF74F8E5),
        onContainerLight = Color(0xFF00201C),
        primaryDark = Color(0xFF53DBC9),
        onPrimaryDark = Color(0xFF003731),
        containerDark = Color(0xFF005048),
        onContainerDark = Color(0xFF74F8E5),
    )
    AccentPalette.Purple -> AccentColors(
        primaryLight = Color(0xFF6442A5),
        onPrimaryLight = Color(0xFFFFFFFF),
        containerLight = Color(0xFFEADDFF),
        onContainerLight = Color(0xFF23005C),
        primaryDark = Color(0xFFCFBCFF),
        onPrimaryDark = Color(0xFF381E72),
        containerDark = Color(0xFF4B2E8C),
        onContainerDark = Color(0xFFEADDFF),
    )
    AccentPalette.Orange -> AccentColors(
        primaryLight = Color(0xFF8B5000),
        onPrimaryLight = Color(0xFFFFFFFF),
        containerLight = Color(0xFFFFDCBE),
        onContainerLight = Color(0xFF2D1600),
        primaryDark = Color(0xFFFFB870),
        onPrimaryDark = Color(0xFF4A2800),
        containerDark = Color(0xFF6A3C00),
        onContainerDark = Color(0xFFFFDCBE),
    )
    AccentPalette.Pink -> AccentColors(
        primaryLight = Color(0xFF9C4059),
        onPrimaryLight = Color(0xFFFFFFFF),
        containerLight = Color(0xFFFFD9E1),
        onContainerLight = Color(0xFF3F001C),
        primaryDark = Color(0xFFFFB1C4),
        onPrimaryDark = Color(0xFF5E1130),
        containerDark = Color(0xFF7D2843),
        onContainerDark = Color(0xFFFFD9E1),
    )
    AccentPalette.Green -> AccentColors(
        primaryLight = Color(0xFF3F6B00),
        onPrimaryLight = Color(0xFFFFFFFF),
        containerLight = Color(0xFFC8F17C),
        onContainerLight = Color(0xFF112000),
        primaryDark = Color(0xFFACD46A),
        onPrimaryDark = Color(0xFF1F3700),
        containerDark = Color(0xFF2F5100),
        onContainerDark = Color(0xFFC8F17C),
    )
    AccentPalette.Red -> AccentColors(
        primaryLight = Color(0xFFBA1A1A),
        onPrimaryLight = Color(0xFFFFFFFF),
        containerLight = Color(0xFFFFDAD6),
        onContainerLight = Color(0xFF410002),
        primaryDark = Color(0xFFFFB4AB),
        onPrimaryDark = Color(0xFF690005),
        containerDark = Color(0xFF93000A),
        onContainerDark = Color(0xFFFFDAD6),
    )
}

fun ColorScheme.withAccent(palette: AccentPalette, darkTheme: Boolean): ColorScheme {
    val colors = palette.colors() ?: return this
    return if (darkTheme) {
        copy(
            primary = colors.primaryDark,
            onPrimary = colors.onPrimaryDark,
            primaryContainer = colors.containerDark,
            onPrimaryContainer = colors.onContainerDark,
        )
    } else {
        copy(
            primary = colors.primaryLight,
            onPrimary = colors.onPrimaryLight,
            primaryContainer = colors.containerLight,
            onPrimaryContainer = colors.onContainerLight,
        )
    }
}
