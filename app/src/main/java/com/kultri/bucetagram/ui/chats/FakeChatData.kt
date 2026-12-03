package com.kultri.bucetagram.ui.chats

data class FakeMessage(
    val id: Long,
    val text: String,
    val time: String,
    val outgoing: Boolean,
    val senderName: String? = null,
    val read: Boolean = false,
    val replyToSender: String? = null,
    val replyToText: String? = null,
)

data class FakeChat(
    val id: String,
    val name: String,
    val lastMessage: String,
    val time: String,
    val unread: Int = 0,
    val online: Boolean = false,
    val isGroup: Boolean = false,
    val memberCount: Int = 0,
    val messages: List<FakeMessage> = emptyList(),
)

val fakeChats: List<FakeChat> = listOf(
    FakeChat(
        id = "design",
        name = "Design Team",
        lastMessage = "Carol: Sending the files now.",
        time = "10:45",
        unread = 3,
        isGroup = true,
        memberCount = 5,
        messages = listOf(
            FakeMessage(1, "New mockups are up.", "10:30", false, senderName = "Alice"),
            FakeMessage(2, "I liked the chat bubbles.", "10:31", false, senderName = "Bob"),
            FakeMessage(
                3,
                "Me too. The drawer is clean.",
                "10:33",
                true,
                read = true,
            ),
            FakeMessage(4, "Sending the files now.", "10:45", false, senderName = "Carol"),
        ),
    ),
    FakeChat(
        id = "alice",
        name = "Alice",
        lastMessage = "See you later!",
        time = "10:42",
        unread = 2,
        online = true,
        messages = listOf(
            FakeMessage(1, "Hey! Did you see the new design?", "10:38", false),
            FakeMessage(2, "Yes, looks great.", "10:39", true, read = true),
            FakeMessage(3, "I liked the drawer.", "10:40", false),
            FakeMessage(4, "Same here.", "10:41", true, read = true),
            FakeMessage(5, "See you later!", "10:42", false),
        ),
    ),
    FakeChat(
        id = "bob",
        name = "Bob",
        lastMessage = "The build passed.",
        time = "09:15",
        messages = listOf(
            FakeMessage(1, "Any news on the build?", "09:10", true, read = true),
            FakeMessage(2, "Running now.", "09:12", false),
            FakeMessage(3, "The build passed.", "09:15", false),
        ),
    ),
    FakeChat(
        id = "devs",
        name = "Bucetagram Devs",
        lastMessage = "Bob: The build passed.",
        time = "09:15",
        isGroup = true,
        memberCount = 4,
        messages = listOf(
            FakeMessage(1, "Can we test group headers?", "09:05", false, senderName = "Dave"),
            FakeMessage(2, "Yes, adding a group now.", "09:06", true, read = true),
            FakeMessage(3, "The build passed.", "09:15", false, senderName = "Bob"),
        ),
    ),
    FakeChat(
        id = "carol",
        name = "Carol",
        lastMessage = "Sending the files now.",
        time = "Yesterday",
        unread = 5,
        messages = listOf(
            FakeMessage(1, "Can you send the assets?", "Yesterday", true, read = true),
            FakeMessage(2, "Sending the files now.", "Yesterday", false),
        ),
    ),
    FakeChat(
        id = "dave",
        name = "Dave",
        lastMessage = "Thanks!",
        time = "Mon",
        messages = listOf(
            FakeMessage(1, "Here is the logo.", "Mon", true, read = true),
            FakeMessage(2, "Thanks!", "Mon", false),
        ),
    ),
)
