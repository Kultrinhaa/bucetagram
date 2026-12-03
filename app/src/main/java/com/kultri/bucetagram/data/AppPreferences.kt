package com.kultri.bucetagram.data

import android.content.Context
import com.kultri.bucetagram.model.HeaderTitleMode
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

    var headerTitleMode: HeaderTitleMode
        get() = runCatching {
            HeaderTitleMode.valueOf(
                preferences.getString(KEY_HEADER_TITLE_MODE, HeaderTitleMode.Brand.name)
                    ?: HeaderTitleMode.Brand.name,
            )
        }.getOrDefault(HeaderTitleMode.Brand)
        set(value) {
            preferences.edit().putString(KEY_HEADER_TITLE_MODE, value.name).apply()
        }

    var customHeaderText: String
        get() = preferences.getString(KEY_CUSTOM_HEADER_TEXT, "").orEmpty()
        set(value) {
            preferences.edit().putString(KEY_CUSTOM_HEADER_TEXT, value).apply()
        }

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_HEADER_TITLE_MODE = "header_title_mode"
        const val KEY_CUSTOM_HEADER_TEXT = "custom_header_text"
    }
}
