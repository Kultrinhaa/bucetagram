package com.kultri.bucetagram.data

import android.content.Context
import com.kultri.bucetagram.ui.theme.ThemeMode

class AppPreferences(context: Context) {
    private val preferences = context.getSharedPreferences("bucetagram_preferences", Context.MODE_PRIVATE)

    var themeMode: ThemeMode
        get() = runCatching {
            ThemeMode.valueOf(
                preferences.getString(KEY_THEME_MODE, ThemeMode.System.name) ?: ThemeMode.System.name,
            )
        }.getOrDefault(ThemeMode.System)
        set(value) {
            preferences.edit().putString(KEY_THEME_MODE, value.name).apply()
        }

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
    }
}
