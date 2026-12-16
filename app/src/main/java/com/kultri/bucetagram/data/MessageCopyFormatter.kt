package com.kultri.bucetagram.data

import android.content.Context
import com.kultri.bucetagram.R
import com.kultri.bucetagram.model.ChatMedia
import com.kultri.bucetagram.model.ChatMediaKind
import com.kultri.bucetagram.model.ChatMessage
import com.kultri.bucetagram.model.CopyFormat
import com.kultri.bucetagram.model.CopyStyles
import com.kultri.bucetagram.model.kind
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MessageCopyFormatter {
    private val placeholders = Regex("\\{(sender|date|date_dots|time|body|reply|reply_full)\\}")

    fun format(
        context: Context,
        messages: List<ChatMessage>,
        format: CopyFormat,
        customTemplate: String,
        currentUserName: String,
        chatTitle: String,
        allChatMessages: List<ChatMessage> = emptyList(),
    ): String {
        if (messages.isEmpty()) {
            return ""
        }
        if (format == CopyFormat.Plain) {
            return messages
                .map { messageBody(context, it) }
                .filter { it.isNotBlank() }
                .joinToString("\n")
        }
        val template = when (format) {
            CopyFormat.Timeline -> CopyStyles.TIMELINE
            CopyFormat.Brackets -> CopyStyles.BRACKETS
            CopyFormat.Custom -> customTemplate.ifBlank { CopyStyles.CUSTOM_DEFAULT }
            CopyFormat.Plain -> ""
        }.replace("\\n", "\n")
        return messages
            .mapNotNull { message ->
                renderTemplate(
                    template = template,
                    values = templateValues(
                        context = context,
                        message = message,
                        currentUserName = currentUserName,
                        chatTitle = chatTitle,
                        allChatMessages = allChatMessages,
                    ),
                ).takeIf { it.isNotBlank() }
            }
            .joinToString("\n\n")
    }

    private fun templateValues(
        context: Context,
        message: ChatMessage,
        currentUserName: String,
        chatTitle: String,
        allChatMessages: List<ChatMessage>,
    ): Map<String, String> {
        val sender = senderName(
            context = context,
            message = message,
            currentUserName = currentUserName,
            chatTitle = chatTitle,
        )
        val replyTarget = message.replyToMessageId?.let { id ->
            allChatMessages.firstOrNull { it.id == id }
        }
        val replySender = message.replyToSender?.trim()?.takeIf { it.isNotEmpty() }
            ?: replyTarget?.let { target ->
                if (target.outgoing) {
                    currentUserName.trim().takeIf { it.isNotEmpty() }
                        ?: context.getString(R.string.chats_you)
                } else {
                    target.senderName?.trim()?.takeIf { it.isNotEmpty() }
                }
            }
        val replyKind = message.replyToMediaKind ?: replyTarget?.media?.kind
        val replyText = message.replyToQuoteText?.trim()?.takeIf { it.isNotEmpty() }
            ?: message.replyToText?.trim()?.takeIf { it.isNotEmpty() }
            ?: replyTarget?.text?.trim()?.takeIf { it.isNotEmpty() }
        val hasReply = message.replyToMessageId != null ||
            replySender != null ||
            replyKind != null ||
            replyText != null
        return mapOf(
            "sender" to sender,
            "date" to formatDate(message.dateSeconds, "d/M/yy"),
            "date_dots" to formatDate(message.dateSeconds, "d.M.yy"),
            "time" to formatClock(message.dateSeconds),
            "body" to messageBody(context, message),
            "reply" to if (hasReply) replyShort(context, replySender) else "",
            "reply_full" to if (hasReply) replyFull(context, replySender, replyText, replyKind) else "",
        )
    }

    private fun senderName(
        context: Context,
        message: ChatMessage,
        currentUserName: String,
        chatTitle: String,
    ): String {
        if (message.outgoing) {
            return currentUserName.trim().takeIf { it.isNotEmpty() }
                ?: context.getString(R.string.chats_you)
        }
        return message.senderName?.trim()?.takeIf { it.isNotEmpty() }
            ?: chatTitle.trim().takeIf { it.isNotEmpty() }
            ?: context.getString(R.string.copy_unknown_sender)
    }

    private fun messageBody(context: Context, message: ChatMessage): String {
        val media = message.media
        if (media == null) {
            return message.text.trim()
        }
        val placeholder = mediaPlaceholder(context, media.kind)
        val caption = mediaCaption(media)?.trim()?.takeIf { it.isNotEmpty() }
        return if (caption == null) {
            placeholder
        } else {
            "$placeholder\n$caption"
        }
    }

    private fun mediaCaption(media: ChatMedia): String? = when (media) {
        is ChatMedia.Photo -> media.caption
        is ChatMedia.Sticker -> null
        is ChatMedia.Voice -> media.caption
        is ChatMedia.Video -> media.caption
        is ChatMedia.VideoNote -> null
        is ChatMedia.Animation -> media.caption
        is ChatMedia.Audio -> media.caption
        is ChatMedia.Document -> media.caption
        is ChatMedia.Expired -> null
    }

    private fun replyShort(context: Context, replySender: String?): String {
        val sender = replySender ?: context.getString(R.string.copy_reply_unknown_sender)
        return "[In reply to $sender]"
    }

    private fun replyFull(
        context: Context,
        replySender: String?,
        replyText: String?,
        replyKind: ChatMediaKind?,
    ): String {
        val sender = replySender ?: context.getString(R.string.copy_reply_unknown_sender)
        val preview = if (replyKind != null) {
            mediaPlaceholder(context, replyKind)
        } else {
            replyText
                ?.replace('\n', ' ')
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.let { "\"$it\"" }
        } ?: return replyShort(context, replySender)
        return "[In reply to $sender: $preview]"
    }

    private fun mediaPlaceholder(context: Context, kind: ChatMediaKind): String {
        val emoji = when (kind) {
            ChatMediaKind.Photo -> "📷"
            ChatMediaKind.Sticker -> "🎨"
            ChatMediaKind.Voice -> "🎤"
            ChatMediaKind.Video -> "🎬"
            ChatMediaKind.VideoNote -> "🎥"
            ChatMediaKind.Animation -> "🎞"
            ChatMediaKind.Audio -> "🎵"
            ChatMediaKind.Document -> "📄"
        }
        val label = when (kind) {
            ChatMediaKind.Photo -> R.string.preview_photo
            ChatMediaKind.Sticker -> R.string.preview_sticker
            ChatMediaKind.Voice -> R.string.preview_voice
            ChatMediaKind.Video -> R.string.preview_video
            ChatMediaKind.VideoNote -> R.string.preview_video_message
            ChatMediaKind.Animation -> R.string.preview_gif
            ChatMediaKind.Audio -> R.string.preview_audio
            ChatMediaKind.Document -> R.string.preview_file
        }
        return "[$emoji ${context.getString(label)}]"
    }

    private fun renderTemplate(template: String, values: Map<String, String>): String {
        return placeholders
            .replace(template) { match -> values[match.groupValues[1]].orEmpty() }
            .lines()
            .map { it.trimEnd() }
            .filter { it.isNotBlank() }
            .joinToString("\n")
            .trim()
    }

    private fun formatDate(seconds: Int, pattern: String): String {
        if (seconds <= 0) {
            return ""
        }
        return SimpleDateFormat(pattern, Locale.getDefault())
            .format(Date(seconds * 1000L))
    }

    private fun formatClock(seconds: Int): String {
        if (seconds <= 0) {
            return ""
        }
        return SimpleDateFormat("h:mm a", Locale.getDefault())
            .format(Date(seconds * 1000L))
    }
}
