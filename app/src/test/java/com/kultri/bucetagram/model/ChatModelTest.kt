package com.kultri.bucetagram.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatModelTest {
    @Test
    fun hasCommentsRequiresCountOrAvailableChannelComments() {
        assertFalse(message().hasComments)
        assertTrue(message(commentCount = 2).hasComments)
        assertTrue(
            message(
                isChannelPost = true,
                commentsAvailable = true,
            ).hasComments,
        )
        assertFalse(
            message(
                isChannelPost = false,
                commentsAvailable = true,
            ).hasComments,
        )
    }

    @Test
    fun initialsTrimAndFallBackToQuestionMark() {
        assertEquals("A", ChatSummary(1, "  alice", "", "").initial)
        assertEquals("?", ChatSummary(2, "   ", "", "").initial)
        assertEquals("G", ChatProfile(key = 3, title = "group").initial)
        assertEquals("?", ChatProfile(key = 4, title = "").initial)
        assertEquals("?", GlobalContactResult(5, "  ").initial)
        assertEquals("B", GlobalContactResult(6, "bob").initial)
    }

    @Test
    fun folderSummaryResolvesIconEmoji() {
        assertEquals("\u2764\uFE0F", ChatFolderSummary(1, "Love", "Love").emoji)
        assertEquals("", ChatFolderSummary(2, "Unknown", "Unknown").emoji)
        assertEquals("", ChatFolderSummary(3, "Empty").emoji)
    }

    @Test
    fun onlyInlineStylesAreQuotable() {
        val quotable = setOf(
            ChatTextStyle.Bold,
            ChatTextStyle.Italic,
            ChatTextStyle.Underline,
            ChatTextStyle.Strikethrough,
            ChatTextStyle.Spoiler,
        )
        ChatTextStyle.entries.forEach { style ->
            assertEquals(style.name, style in quotable, style.isQuotable)
        }
    }

    @Test
    fun replyTextSizeScalesIncrease() {
        assertTrue(ReplyTextSize.Small.scale < ReplyTextSize.Default.scale)
        assertTrue(ReplyTextSize.Default.scale < ReplyTextSize.Large.scale)
    }

    private fun message(
        commentCount: Int = 0,
        isChannelPost: Boolean = false,
        commentsAvailable: Boolean = false,
    ) = ChatMessage(
        id = 1L,
        chatId = 2L,
        senderId = 3L,
        senderName = "Alice",
        text = "hello",
        time = "12:00",
        outgoing = false,
        read = true,
        commentCount = commentCount,
        isChannelPost = isChannelPost,
        commentsAvailable = commentsAvailable,
    )
}
