package com.kultri.bucetagram.data

import android.content.Context
import com.kultri.bucetagram.model.BubbleStyle
import com.kultri.bucetagram.model.ChatDensity
import com.kultri.bucetagram.model.ChatWallpaper
import com.kultri.bucetagram.model.CopyFormat
import com.kultri.bucetagram.model.CopyStyles
import com.kultri.bucetagram.model.HeaderPosition
import com.kultri.bucetagram.model.HeaderTitleMode
import com.kultri.bucetagram.model.ReplyTextSize
import com.kultri.bucetagram.ui.theme.AccentPalette
import com.kultri.bucetagram.ui.theme.ThemeMode
import java.security.MessageDigest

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

    var hideNameInDrawer: Boolean
        get() = preferences.getBoolean(KEY_HIDE_NAME_IN_DRAWER, false)
        set(value) {
            preferences.edit().putBoolean(KEY_HIDE_NAME_IN_DRAWER, value).apply()
        }

    var deleteForEveryoneByDefault: Boolean
        get() = preferences.getBoolean(KEY_DELETE_FOR_EVERYONE_DEFAULT, false)
        set(value) {
            preferences.edit().putBoolean(KEY_DELETE_FOR_EVERYONE_DEFAULT, value).apply()
        }

    var appLockEnabled: Boolean
        get() = preferences.getBoolean(KEY_APP_LOCK_ENABLED, false) &&
            appLockPinHash.isNotBlank()
        set(value) {
            preferences.edit().putBoolean(KEY_APP_LOCK_ENABLED, value).apply()
            if (!value) {
                preferences.edit().remove(KEY_APP_LOCK_PIN_HASH).apply()
            }
        }

    val appLockPinHash: String
        get() = preferences.getString(KEY_APP_LOCK_PIN_HASH, "").orEmpty()

    fun setAppLockPin(pin: String) {
        preferences.edit()
            .putString(KEY_APP_LOCK_PIN_HASH, hashPin(pin))
            .putBoolean(KEY_APP_LOCK_ENABLED, true)
            .apply()
    }

    fun verifyAppLockPin(pin: String): Boolean {
        val stored = appLockPinHash
        return stored.isNotBlank() && stored == hashPin(pin)
    }

    private fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("bucetagram-app-lock:$pin".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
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

    var notificationsEnabled: Boolean
        get() = preferences.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)
        set(value) {
            preferences.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, value).apply()
        }

    var notificationPreviews: Boolean
        get() = preferences.getBoolean(KEY_NOTIFICATION_PREVIEWS, true)
        set(value) {
            preferences.edit().putBoolean(KEY_NOTIFICATION_PREVIEWS, value).apply()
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

    var accentPalette: AccentPalette
        get() = runCatching {
            AccentPalette.valueOf(
                preferences.getString(KEY_ACCENT_PALETTE, AccentPalette.Default.name)
                    ?: AccentPalette.Default.name,
            )
        }.getOrDefault(AccentPalette.Default)
        set(value) {
            preferences.edit().putString(KEY_ACCENT_PALETTE, value.name).apply()
        }

    var messageTextSize: ReplyTextSize
        get() = runCatching {
            ReplyTextSize.valueOf(
                preferences.getString(KEY_MESSAGE_TEXT_SIZE, ReplyTextSize.Default.name)
                    ?: ReplyTextSize.Default.name,
            )
        }.getOrDefault(ReplyTextSize.Default)
        set(value) {
            preferences.edit().putString(KEY_MESSAGE_TEXT_SIZE, value.name).apply()
        }

    var chatDensity: ChatDensity
        get() = runCatching {
            ChatDensity.valueOf(
                preferences.getString(KEY_CHAT_DENSITY, ChatDensity.Comfortable.name)
                    ?: ChatDensity.Comfortable.name,
            )
        }.getOrDefault(ChatDensity.Comfortable)
        set(value) {
            preferences.edit().putString(KEY_CHAT_DENSITY, value.name).apply()
        }

    var bubbleStyle: BubbleStyle
        get() = runCatching {
            BubbleStyle.valueOf(
                preferences.getString(KEY_BUBBLE_STYLE, BubbleStyle.Rounded.name)
                    ?: BubbleStyle.Rounded.name,
            )
        }.getOrDefault(BubbleStyle.Rounded)
        set(value) {
            preferences.edit().putString(KEY_BUBBLE_STYLE, value.name).apply()
        }

    fun pendingJoinRequests(): Map<Long, Long> {
        return preferences.getStringSet(KEY_PENDING_JOIN_REQUESTS, emptySet())
            .orEmpty()
            .mapNotNull { entry ->
                val parts = entry.split(':', limit = 2)
                val chatId = parts.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
                val sentAt = parts.getOrNull(1)?.toLongOrNull() ?: return@mapNotNull null
                chatId to sentAt
            }
            .toMap()
    }

    fun setPendingJoinRequests(requests: Map<Long, Long>) {
        preferences.edit()
            .putStringSet(
                KEY_PENDING_JOIN_REQUESTS,
                requests.mapTo(mutableSetOf<String>()) { (chatId, sentAt) ->
                    "$chatId:$sentAt"
                },
            )
            .apply()
    }

    fun chatWallpaper(chatId: Long): ChatWallpaper {
        val stored = preferences.getString(
            "$KEY_CHAT_WALLPAPER_PREFIX$chatId",
            ChatWallpaper.Default.name,
        ) ?: ChatWallpaper.Default.name
        return runCatching { ChatWallpaper.valueOf(stored) }.getOrDefault(ChatWallpaper.Default)
    }

    fun setChatWallpaper(chatId: Long, wallpaper: ChatWallpaper) {
        preferences.edit()
            .putString("$KEY_CHAT_WALLPAPER_PREFIX$chatId", wallpaper.name)
            .apply()
    }

    fun chatSendSilently(chatId: Long): Boolean =
        preferences.getBoolean("$KEY_CHAT_SEND_SILENTLY_PREFIX$chatId", false)

    fun setChatSendSilently(chatId: Long, silent: Boolean) {
        preferences.edit()
            .putBoolean("$KEY_CHAT_SEND_SILENTLY_PREFIX$chatId", silent)
            .apply()
    }

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_HEADER_TITLE_MODE = "header_title_mode"
        const val KEY_CUSTOM_HEADER_TEXT = "custom_header_text"
        const val KEY_HEADER_POSITION = "header_position"
        const val KEY_COPY_FORMAT = "copy_format"
        const val KEY_COPY_TEMPLATE = "copy_template"
        const val KEY_REPLY_TEXT_SIZE = "reply_text_size"
        const val KEY_ACCENT_PALETTE = "accent_palette"
        const val KEY_MESSAGE_TEXT_SIZE = "message_text_size"
        const val KEY_CHAT_DENSITY = "chat_density"
        const val KEY_BUBBLE_STYLE = "bubble_style"
        const val KEY_PENDING_JOIN_REQUESTS = "pending_join_requests"
        const val KEY_CHAT_WALLPAPER_PREFIX = "chat_wallpaper_"
        const val KEY_CHAT_SEND_SILENTLY_PREFIX = "chat_send_silently_"
        const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        const val KEY_NOTIFICATION_PREVIEWS = "notification_previews"
        const val KEY_BLUR_MENU_BACKGROUND = "blur_menu_background"
        const val KEY_HIDE_PHONE_NUMBERS = "hide_phone_numbers"
        const val KEY_HIDE_NAME_IN_DRAWER = "hide_name_in_drawer"
        const val KEY_DELETE_FOR_EVERYONE_DEFAULT = "delete_for_everyone_default"
        const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
        const val KEY_APP_LOCK_PIN_HASH = "app_lock_pin_hash"
        const val KEY_LOGGED_IN = "logged_in"
        const val KEY_BACKGROUND_SYNC_ENABLED = "background_sync_enabled"
        const val KEY_REMEMBER_CHAT_SCROLL_POSITION = "remember_chat_scroll_position"
        const val KEY_HIDDEN_CHAT_FOLDERS = "hidden_chat_folders"
    }
}
