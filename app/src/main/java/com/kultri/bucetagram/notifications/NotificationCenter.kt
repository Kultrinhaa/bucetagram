package com.kultri.bucetagram.notifications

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

    private const val CHANNEL_GROUP_ID = "messages"
    private const val PRIVATE_CHANNEL_ID = "messages_private"
    private const val GROUP_CHANNEL_ID = "messages_groups"
    private const val BROADCAST_CHANNEL_ID = "messages_channels"
    private const val MENTION_CHANNEL_ID = "messages_mentions"
    private const val NOTIFICATION_GROUP_KEY = "bucetagram_messages"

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
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_chat)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(style)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setGroup(NOTIFICATION_GROUP_KEY)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setWhen(timestamp)
            .setShowWhen(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .addPerson(sender)
        avatarPath?.let(::decodeAvatar)?.let { avatar -> builder.setLargeIcon(avatar) }
        runCatching {
            notificationManager.notify(chatId.hashCode(), builder.build())
        }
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
