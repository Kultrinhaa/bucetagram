package com.kultri.bucetagram.model

/**
 * Telegram folders only accept a fixed set of icon names (see DialogFilter in TDLib).
 * The UI lets people type either one of those names or the matching emoji, so this
 * helper keeps both representations in sync.
 */
object ChatFolderIcons {
    val entries: List<Pair<String, String>> = listOf(
        "All" to "\uD83D\uDCAC",
        "Unread" to "\u2705",
        "Unmuted" to "\uD83D\uDD14",
        "Bots" to "\uD83E\uDD16",
        "Channels" to "\uD83D\uDCE2",
        "Groups" to "\uD83D\uDC65",
        "Private" to "\uD83D\uDC64",
        "Custom" to "\uD83D\uDCC1",
        "Setup" to "\uD83D\uDCCB",
        "Cat" to "\uD83D\uDC31",
        "Crown" to "\uD83D\uDC51",
        "Favorite" to "\u2B50\uFE0F",
        "Flower" to "\uD83C\uDF39",
        "Game" to "\uD83C\uDFAE",
        "Home" to "\uD83C\uDFE0",
        "Love" to "\u2764\uFE0F",
        "Mask" to "\uD83C\uDFAD",
        "Party" to "\uD83C\uDF78",
        "Sport" to "\u26BD\uFE0F",
        "Study" to "\uD83C\uDF93",
        "Trade" to "\uD83D\uDCC8",
        "Travel" to "\u2708\uFE0F",
        "Work" to "\uD83D\uDCBC",
        "Airplane" to "\uD83D\uDEFB",
        "Book" to "\uD83D\uDCD5",
        "Light" to "\uD83D\uDCA1",
        "Like" to "\uD83D\uDC4D",
        "Money" to "\uD83D\uDCB0",
        "Note" to "\uD83C\uDFB5",
        "Palette" to "\uD83C\uDFA8",
    )

    private val byName: Map<String, String> = entries.toMap()
    private val byEmoji: Map<String, String> = entries.associate { (name, emoji) ->
        normalize(emoji) to name
    }

    /** Returns the emoji used to display an icon name. Unknown names are kept as-is. */
    fun emojiFor(name: String): String {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return ""
        }
        byName.keys.firstOrNull { it.equals(trimmed, ignoreCase = true) }
            ?.let { return byName.getValue(it) }
        return if (byEmoji.containsKey(normalize(trimmed))) trimmed else ""
    }

    /** Returns the TDLib icon name for a name or emoji typed by the user, or null when invalid. */
    fun nameFor(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return ""
        }
        byName.keys.firstOrNull { it.equals(trimmed, ignoreCase = true) }?.let { return it }
        return byEmoji[normalize(trimmed)]
    }

    private fun normalize(value: String): String = value.replace("\uFE0F", "")
}
