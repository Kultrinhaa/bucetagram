package com.kultri.bucetagram.model

/**
 * Merges a freshly fetched latest history page into the already loaded messages.
 *
 * Fresh messages replace any previous version, sent messages that disappeared from the
 * refreshed range were deleted and are dropped, and older loaded pages are kept. Messages
 * that are still being sent or failed locally are kept visible.
 */
fun mergeRefreshedHistory(
    existing: List<ChatMessage>,
    refreshed: List<ChatMessage>,
): List<ChatMessage> {
    if (refreshed.isEmpty()) {
        return existing.filter { it.sendState != MessageSendState.Sent }
    }
    val refreshedIds = refreshed.mapTo(mutableSetOf()) { it.id }
    val refreshedTopicIds = refreshed.mapTo(mutableSetOf()) { it.forumTopicId }
    val minRefreshedId = refreshed.minOf { it.id }
    val maxRefreshedId = refreshed.maxOf { it.id }
    val kept = existing.filter { message ->
        when {
            message.id in refreshedIds -> false
            message.sendState != MessageSendState.Sent -> true
            message.forumTopicId !in refreshedTopicIds -> true
            message.id in minRefreshedId..maxRefreshedId -> false
            else -> true
        }
    }
    return (kept + refreshed)
        .distinctBy { it.id }
        .sortedBy { it.id }
}
