package com.kultri.bucetagram.notifications

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationChannelGroup
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import com.kultri.bucetagram.MainActivity
import com.kultri.bucetagram.R
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow

object AppVisibility {
    @Volatile
    var isForeground: Boolean = false

    @Volatile
    var activeChatId: Long? = null
}

object NotificationNavigation {
    val pendingChatId = MutableStateFlow<Long?>(null)
}

object NotificationCenter {
    const val EXTRA_CHAT_ID = "com.kultri.bucetagram.extra.CHAT_ID"

    enum class MessageCategory {
        Private,
        Group,
        Channel,
        Mention,
    }

    private data class ChannelSpec(
        val id: String,
        val nameRes: Int,
        val descriptionRes: Int,
    )

    private data class SummaryEntry(
        val title: String,
        val text: String,
        val timestamp: Long,
        val count: Int,
    )

    private const val CHANNEL_GROUP_ID = "messages"
    private const val PRIVATE_CHANNEL_ID = "messages_private"
    private const val GROUP_CHANNEL_ID = "messages_groups"
    private const val BROADCAST_CHANNEL_ID = "messages_channels"
    private const val MENTION_CHANNEL_ID = "messages_mentions"
    private const val SUMMARY_CHANNEL_ID = "messages_summary"
    private const val NOTIFICATION_GROUP_KEY = "bucetagram_messages"
    private const val SUMMARY_NOTIFICATION_ID = 1_000_001

    private val summaryEntries = LinkedHashMap<Long, SummaryEntry>()

    private val channelSpecs = listOf(
        ChannelSpec(
            PRIVATE_CHANNEL_ID,
            R.string.notifications_channel_private,
            R.string.notifications_channel_private_description,
        ),
        ChannelSpec(
            GROUP_CHANNEL_ID,
            R.string.notifications_channel_groups,
            R.string.notifications_channel_groups_description,
        ),
        ChannelSpec(
            BROADCAST_CHANNEL_ID,
            R.string.notifications_channel_channels,
            R.string.notifications_channel_channels_description,
        ),
        ChannelSpec(
            MENTION_CHANNEL_ID,
            R.string.notifications_channel_mentions,
            R.string.notifications_channel_mentions_description,
        ),
        ChannelSpec(
            SUMMARY_CHANNEL_ID,
            R.string.notifications_channel_summary,
            R.string.notifications_channel_summary_description,
        ),
    )

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        manager.createNotificationChannelGroup(
            NotificationChannelGroup(
                CHANNEL_GROUP_ID,
                context.getString(R.string.notifications_channel_group),
            ),
        )
        channelSpecs.forEach { spec ->
            if (manager.getNotificationChannel(spec.id) != null) {
                return@forEach
            }
            val channel = NotificationChannel(
                spec.id,
                context.getString(spec.nameRes),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(spec.descriptionRes)
                group = CHANNEL_GROUP_ID
                setShowBadge(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    @Synchronized
    @SuppressLint("MissingPermission")
    fun showMessage(
        context: Context,
        chatId: Long,
        title: String,
        text: String,
        senderName: String?,
        category: MessageCategory,
        avatarPath: String?,
        timestamp: Long,
    ) {
        ensureChannels(context)
        val notificationManager = NotificationManagerCompat.from(context)
        if (!notificationManager.areNotificationsEnabled()) {
            return
        }
        val activeIds = runCatching {
            notificationManager.activeNotifications.mapTo(mutableSetOf()) { it.id }
        }.getOrDefault(emptySet())
        summaryEntries.keys.removeAll { it.hashCode() !in activeIds }
        val channelId = when (category) {
            MessageCategory.Private -> PRIVATE_CHANNEL_ID
            MessageCategory.Group -> GROUP_CHANNEL_ID
            MessageCategory.Channel -> BROADCAST_CHANNEL_ID
            MessageCategory.Mention -> MENTION_CHANNEL_ID
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_CHAT_ID, chatId)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            chatId.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val self = Person.Builder()
            .setName(context.getString(R.string.notifications_you))
            .build()
        val sender = Person.Builder()
            .setName(senderName?.takeIf { it.isNotBlank() } ?: title)
            .build()
        val style = NotificationCompat.MessagingStyle(self)
        if (category == MessageCategory.Group || category == MessageCategory.Mention) {
            style.setConversationTitle(title)
        }
        style.addMessage(text, timestamp, sender)
        val previous = summaryEntries[chatId]
        val count = (previous?.count ?: 0) + 1
        val childTitle = if (count > 1) "$title ($count)" else title
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_chat)
            .setContentTitle(childTitle)
            .setContentText(text)
            .setStyle(style)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setGroup(NOTIFICATION_GROUP_KEY)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_SUMMARY)
            .setWhen(timestamp)
            .setShowWhen(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .addPerson(sender)
        if (category != MessageCategory.Channel) {
            builder.addAction(buildReplyAction(context, chatId))
        }
        builder.addAction(buildMarkReadAction(context, chatId))
        avatarPath?.let(::decodeAvatar)?.let { avatar -> builder.setLargeIcon(avatar) }
        runCatching {
            notificationManager.notify(chatId.hashCode(), builder.build())
        }
        summaryEntries[chatId] = SummaryEntry(
            title = title,
            text = text,
            timestamp = timestamp,
            count = count,
        )
        postSummary(context, notificationManager)
    }

    @Synchronized
    fun clearChat(context: Context, chatId: Long) {
        val notificationManager = NotificationManagerCompat.from(context)
        runCatching { notificationManager.cancel(chatId.hashCode()) }
        val hadEntries = summaryEntries.isNotEmpty()
        summaryEntries.remove(chatId)
        if (hadEntries && summaryEntries.isEmpty()) {
            runCatching { notificationManager.cancel(SUMMARY_NOTIFICATION_ID) }
        } else if (summaryEntries.isNotEmpty()) {
            postSummary(context, notificationManager)
        }
    }

    @SuppressLint("MissingPermission")
    fun showSendError(context: Context, chatId: Long, message: String) {
        ensureChannels(context)
        val notificationManager = NotificationManagerCompat.from(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_CHAT_ID, chatId)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            chatId.hashCode() xor 0x91,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(context, PRIVATE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_chat)
            .setContentTitle(context.getString(R.string.notifications_send_failed))
            .setContentText(message)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ERROR)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        runCatching {
            notificationManager.notify(chatId.hashCode() xor 0x91, builder.build())
        }
    }

    @Synchronized
    fun summaryChatIds(): List<Long> = summaryEntries.keys.toList()

    @Synchronized
    fun clearAll(context: Context) {
        val notificationManager = NotificationManagerCompat.from(context)
        summaryEntries.keys.forEach { chatId ->
            runCatching { notificationManager.cancel(chatId.hashCode()) }
        }
        summaryEntries.clear()
        runCatching { notificationManager.cancel(SUMMARY_NOTIFICATION_ID) }
    }

    @SuppressLint("MissingPermission")
    private fun postSummary(
        context: Context,
        notificationManager: NotificationManagerCompat,
    ) {
        if (summaryEntries.isEmpty()) {
            return
        }
        val total = summaryEntries.values.sumOf { it.count }
        val chatCount = summaryEntries.size
        val summaryTitle = if (total == 1) {
            context.getString(R.string.notifications_summary_title_single)
        } else {
            context.getString(
                R.string.notifications_summary_title,
                total,
                chatCount,
            )
        }
        val summaryText = context.getString(R.string.notifications_summary_text)
        val style = NotificationCompat.InboxStyle()
            .setBigContentTitle(summaryTitle)
            .setSummaryText(summaryText)
        summaryEntries.values
            .sortedByDescending { it.timestamp }
            .take(5)
            .forEach { entry ->
                val label = if (entry.count > 1) {
                    "${entry.title} (${entry.count})"
                } else {
                    entry.title
                }
                style.addLine("$label: ${entry.text}")
            }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            summaryEntries.maxByOrNull { it.value.timestamp }?.key?.let { chatId ->
                putExtra(EXTRA_CHAT_ID, chatId)
            }
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            SUMMARY_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(context, SUMMARY_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_chat)
            .setContentTitle(summaryTitle)
            .setContentText(summaryText)
            .setStyle(style)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setGroup(NOTIFICATION_GROUP_KEY)
            .setGroupSummary(true)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_SUMMARY)
            .setNumber(chatCount)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .addAction(buildMarkAllReadAction(context))
        runCatching {
            notificationManager.notify(SUMMARY_NOTIFICATION_ID, builder.build())
        }
    }

    private fun buildReplyAction(context: Context, chatId: Long): NotificationCompat.Action {
        val intent = Intent(context, NotificationSyncService::class.java).apply {
            action = NotificationSyncService.ACTION_REPLY
            putExtra(EXTRA_CHAT_ID, chatId)
        }
        val pendingIntentFlags = PendingIntent.FLAG_UPDATE_CURRENT or if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        ) {
            PendingIntent.FLAG_MUTABLE
        } else {
            0
        }
        val pendingIntent = PendingIntent.getService(
            context,
            chatId.hashCode() xor 0x52,
            intent,
            pendingIntentFlags,
        )
        val remoteInput = RemoteInput.Builder(NotificationSyncService.KEY_TEXT_REPLY)
            .setLabel(context.getString(R.string.notifications_reply_hint))
            .build()
        return NotificationCompat.Action.Builder(
            R.drawable.ic_reply,
            context.getString(R.string.notifications_action_reply),
            pendingIntent,
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(true)
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
            .build()
    }

    private fun buildMarkReadAction(context: Context, chatId: Long): NotificationCompat.Action {
        val intent = Intent(context, NotificationSyncService::class.java).apply {
            action = NotificationSyncService.ACTION_MARK_READ
            putExtra(EXTRA_CHAT_ID, chatId)
        }
        val pendingIntent = PendingIntent.getService(
            context,
            chatId.hashCode() xor 0x53,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Action.Builder(
            R.drawable.ic_done_all,
            context.getString(R.string.notifications_action_mark_read),
            pendingIntent,
        )
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_MARK_AS_READ)
            .build()
    }

    private fun buildMarkAllReadAction(context: Context): NotificationCompat.Action {
        val intent = Intent(context, NotificationSyncService::class.java).apply {
            action = NotificationSyncService.ACTION_MARK_ALL_READ
        }
        val pendingIntent = PendingIntent.getService(
            context,
            SUMMARY_NOTIFICATION_ID xor 0x54,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Action.Builder(
            R.drawable.ic_done_all,
            context.getString(R.string.notifications_action_mark_all_read),
            pendingIntent,
        )
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_MARK_AS_READ)
            .build()
    }

    private fun decodeAvatar(path: String): Bitmap? {
        if (!File(path).isFile) {
            return null
        }
        return runCatching {
            val options = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeFile(path, options)
        }.getOrNull()
    }
}
