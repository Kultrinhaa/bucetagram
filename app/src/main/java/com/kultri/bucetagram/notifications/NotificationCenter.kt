package com.kultri.bucetagram.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.kultri.bucetagram.MainActivity
import com.kultri.bucetagram.R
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
    private const val CHANNEL_ID = "messages"
    private const val CHANNEL_NAME = "Messages"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) {
            return
        }
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "New message notifications"
        }
        manager.createNotificationChannel(channel)
    }

    fun showMessage(
        context: Context,
        chatId: Long,
        title: String,
        text: String,
    ) {
        ensureChannel(context)
        val notificationManager = NotificationManagerCompat.from(context)
        if (!notificationManager.areNotificationsEnabled()) {
            return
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
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_chat)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setGroup("chat_messages")
            .build()
        runCatching {
            notificationManager.notify(chatId.hashCode(), notification)
        }
    }
}
