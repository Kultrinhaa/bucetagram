package com.kultri.bucetagram.data

import android.content.Context
import com.kultri.bucetagram.model.CopyFormat
import com.kultri.bucetagram.model.CopyStyles
import com.kultri.bucetagram.model.HeaderPosition
import com.kultri.bucetagram.model.HeaderTitleMode
import com.kultri.bucetagram.model.ReplyTextSize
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

    var blurMenuBackground: Boolean
        get() = preferences.getBoolean(KEY_BLUR_MENU_BACKGROUND, true)
        set(value) {
            preferences.edit().putBoolean(KEY_BLUR_MENU_BACKGROUND, value).apply()
        }

    var hidePhoneNumbers: Boolean
        get() = preferences.getBoolean(KEY_HIDE_PHONE_NUMBERS, false)
        set(value) {
            preferences.edit().putBoolean(KEY_HIDE_PHONE_NUMBERS, value).apply()
        }

    var loggedIn: Boolean
        get() = preferences.getBoolean(KEY_LOGGED_IN, false)
        set(value) {
            preferences.edit().putBoolean(KEY_LOGGED_IN, value).apply()
        }

    var backgroundSyncEnabled: Boolean
        get() = preferences.getBoolean(KEY_BACKGROUND_SYNC_ENABLED, true)
        set(value) {
            preferences.edit().putBoolean(KEY_BACKGROUND_SYNC_ENABLED, value).apply()
        }

    var rememberChatScrollPosition: Boolean
        get() = preferences.getBoolean(KEY_REMEMBER_CHAT_SCROLL_POSITION, true)
        set(value) {
            preferences.edit().putBoolean(KEY_REMEMBER_CHAT_SCROLL_POSITION, value).apply()
        }

    var hiddenChatFolderIds: Set<Int>
        get() = preferences.getStringSet(KEY_HIDDEN_CHAT_FOLDERS, emptySet())
            .orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .toSet()
        set(value) {
            preferences.edit()
                .putStringSet(KEY_HIDDEN_CHAT_FOLDERS, value.map { it.toString() }.toSet())
                .apply()
        }

    var headerPosition: HeaderPosition
        get() = runCatching {
            HeaderPosition.valueOf(
                preferences.getString(KEY_HEADER_POSITION, HeaderPosition.Top.name)
                    ?: HeaderPosition.Top.name,
            )
        }.getOrDefault(HeaderPosition.Top)
        set(value) {
            preferences.edit().putString(KEY_HEADER_POSITION, value.name).apply()
        }

    var replyTextSize: ReplyTextSize
        get() = runCatching {
            ReplyTextSize.valueOf(
                preferences.getString(KEY_REPLY_TEXT_SIZE, ReplyTextSize.Default.name)
                    ?: ReplyTextSize.Default.name,
            )
        }.getOrDefault(ReplyTextSize.Default)
        set(value) {
            preferences.edit().putString(KEY_REPLY_TEXT_SIZE, value.name).apply()
        }

    var copyFormat: CopyFormat
        get() = runCatching {
            CopyFormat.valueOf(
                preferences.getString(KEY_COPY_FORMAT, CopyFormat.Plain.name)
                    ?: CopyFormat.Plain.name,
            )
        }.getOrDefault(CopyFormat.Plain)
        set(value) {
            preferences.edit().putString(KEY_COPY_FORMAT, value.name).apply()
        }

    var copyTemplate: String
        get() = preferences.getString(KEY_COPY_TEMPLATE, CopyStyles.CUSTOM_DEFAULT)
            ?: CopyStyles.CUSTOM_DEFAULT
        set(value) {
            preferences.edit().putString(KEY_COPY_TEMPLATE, value).apply()
        }

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_HEADER_TITLE_MODE = "header_title_mode"
        const val KEY_CUSTOM_HEADER_TEXT = "custom_header_text"
        const val KEY_HEADER_POSITION = "header_position"
        const val KEY_COPY_FORMAT = "copy_format"
        const val KEY_COPY_TEMPLATE = "copy_template"
        const val KEY_REPLY_TEXT_SIZE = "reply_text_size"
        const val KEY_BLUR_MENU_BACKGROUND = "blur_menu_background"
        const val KEY_HIDE_PHONE_NUMBERS = "hide_phone_numbers"
        const val KEY_LOGGED_IN = "logged_in"
        const val KEY_BACKGROUND_SYNC_ENABLED = "background_sync_enabled"
        const val KEY_REMEMBER_CHAT_SCROLL_POSITION = "remember_chat_scroll_position"
        const val KEY_HIDDEN_CHAT_FOLDERS = "hidden_chat_folders"
    }
}
