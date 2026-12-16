package com.kultri.bucetagram.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ChatHistoryTest {
    @Test
    fun refreshReplacesUpdatedMessagesAndKeepsOlderPages() {
        val existing = listOf(
            message(1),
            message(2, text = "older page"),
            message(3, text = "deleted"),
            message(4, text = "old"),
            message(5, text = "deleted"),
        )
        val refreshed = listOf(
            message(4, text = "edited"),
            message(6, text = "new"),
        )

        assertEquals(
            listOf(
                message(1),
                message(2, text = "older page"),
                message(4, text = "edited"),
                message(6, text = "new"),
            ),
            mergeRefreshedHistory(existing, refreshed),
        )
    }

    @Test
    fun refreshKeepsMessagesFromOtherForumTopics() {
        val existing = listOf(
            message(5, text = "deleted", forumTopicId = 0),
            message(6, text = "topic", forumTopicId = 7),
            message(8, text = "topic", forumTopicId = 7),
        )
        val refreshed = listOf(
            message(5, text = "updated", forumTopicId = 0),
            message(9, text = "new", forumTopicId = 0),
        )

        assertEquals(
            listOf(
                message(5, text = "updated", forumTopicId = 0),
                message(6, text = "topic", forumTopicId = 7),
                message(8, text = "topic", forumTopicId = 7),
                message(9, text = "new", forumTopicId = 0),
            ),
            mergeRefreshedHistory(existing, refreshed),
        )
    }

    @Test
    fun refreshKeepsLocallySendingMessages() {
        val sending = message(5, sendState = MessageSendState.Sending)
        val failed = message(6, sendState = MessageSendState.Failed)
        val existing = listOf(
            message(4),
            sending,
            failed,
        )
        val refreshed = listOf(
            message(4, text = "updated"),
        )

        assertEquals(
            listOf(
                message(4, text = "updated"),
                sending,
                failed,
            ),
            mergeRefreshedHistory(existing, refreshed),
        )
    }

    @Test
    fun emptyRefreshClearsSentMessagesButKeepsSendingOnes() {
        val sending = message(5, sendState = MessageSendState.Sending)
        val existing = listOf(
            message(4),
            sending,
        )

        assertEquals(
            listOf(sending),
            mergeRefreshedHistory(existing, emptyList()),
        )
    }

    private fun message(
        id: Long,
        text: String = "message",
        sendState: MessageSendState = MessageSendState.Sent,
        forumTopicId: Int = 0,
    ) = ChatMessage(
        id = id,
        chatId = 10L,
        senderId = 20L,
        senderName = "Alice",
        text = text,
        time = "12:00",
        outgoing = false,
        read = true,
        forumTopicId = forumTopicId,
        sendState = sendState,
    )
}
