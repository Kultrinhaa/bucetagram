package com.kultri.bucetagram.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatFolderIconsTest {
    @Test
    fun resolvesNamesAndEmoji() {
        assertEquals("\uD83D\uDCAC", ChatFolderIcons.emojiFor("All"))
        assertEquals("\uD83D\uDC31", ChatFolderIcons.emojiFor("  cat "))
        assertEquals("\uD83D\uDC31", ChatFolderIcons.emojiFor("\uD83D\uDC31"))
        assertEquals("", ChatFolderIcons.emojiFor("Unknown"))
        assertEquals("", ChatFolderIcons.emojiFor("   "))

        assertEquals("All", ChatFolderIcons.nameFor("all"))
        assertEquals("Cat", ChatFolderIcons.nameFor("\uD83D\uDC31"))
        assertEquals("Love", ChatFolderIcons.nameFor("\u2764\uFE0F"))
        assertEquals("Favorite", ChatFolderIcons.nameFor("\u2B50"))
        assertEquals("", ChatFolderIcons.nameFor(""))
        assertNull(ChatFolderIcons.nameFor("Unknown"))
    }

    @Test
    fun entriesHaveUniqueNamesAndEmoji() {
        assertEquals(ChatFolderIcons.entries.size, ChatFolderIcons.entries.map { it.first }.toSet().size)
        val normalized = ChatFolderIcons.entries.map { (_, emoji) ->
            emoji.replace("\uFE0F", "")
        }
        assertEquals(ChatFolderIcons.entries.size, normalized.toSet().size)
        assertTrue(ChatFolderIcons.entries.isNotEmpty())
    }
}
