package com.kultri.bucetagram.ui.chats

data class FakeMessage(
    val id: Long,
    val text: String,
    val time: String,
    val outgoing: Boolean,
)

data class FakeChat(
    val id: String,
    val name: String,
    val lastMessage: String,
    val time: String,
    val unread: Int = 0,
    val online: Boolean = false,
    val messages: List<FakeMessage> = emptyList(),
)

val fakeChats: List<FakeChat> = listOf(
    FakeChat(
        id = "alice",
        name = "Alice",
        lastMessage = "See you later!",
        time = "10:42",
        unread = 2,
        online = true,
        messages = listOf(
            FakeMessage(1, "Hey! Did you see the new design?", "10:38", false),
            FakeMessage(2, "Yes, looks great.", "10:39", true),
            FakeMessage(3, "I liked the drawer.", "10:40", false),
            FakeMessage(4, "Same here.", "10:41", true),
            FakeMessage(5, "See you later!", "10:42", false),
        ),
    ),
    FakeChat(
        id = "bob",
        name = "Bob",
        lastMessage = "The build passed.",
        time = "09:15",
        messages = listOf(
            FakeMessage(1, "Any news on the build?", "09:10", true),
            FakeMessage(2, "Running now.", "09:12", false),
            FakeMessage(3, "The build passed.", "09:15", false),
        ),
    ),
    FakeChat(
        id = "carol",
        name = "Carol",
        lastMessage = "Sending the files now.",
        time = "Yesterday",
        unread = 5,
        messages = listOf(
            FakeMessage(1, "Can you send the assets?", "Yesterday", true),
            FakeMessage(2, "Sending the files now.", "Yesterday", false),
        ),
    ),
    FakeChat(
        id = "dave",
        name = "Dave",
        lastMessage = "Thanks!",
        time = "Mon",
        messages = listOf(
            FakeMessage(1, "Here is the logo.", "Mon", true),
            FakeMessage(2, "Thanks!", "Mon", false),
        ),
    ),
)
