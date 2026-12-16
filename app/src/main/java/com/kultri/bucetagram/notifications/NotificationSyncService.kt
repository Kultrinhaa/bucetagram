package com.kultri.bucetagram.notifications

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.kultri.bucetagram.MainActivity
import com.kultri.bucetagram.R
import com.kultri.bucetagram.data.AppPreferences
import com.kultri.bucetagram.data.TdlibService
import com.kultri.bucetagram.model.AuthState
import com.kultri.bucetagram.model.ConnectionStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class NotificationSyncService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var statusJob: Job? = null
    private lateinit var service: TdlibService

    @SuppressLint("MissingPermission")
    override fun onCreate() {
        super.onCreate()
        ensureServiceChannel()
        ServiceCompat.startForeground(
            this,
            SERVICE_NOTIFICATION_ID,
            buildNotification(ConnectionStatus.Loading),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            },
        )
        service = TdlibService.get(this)
        statusJob = serviceScope.launch {
            service.connectionStatus.collectLatest { status ->
                runCatching {
                    NotificationManagerCompat.from(this@NotificationSyncService)
                        .notify(SERVICE_NOTIFICATION_ID, buildNotification(status))
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val keepRunning = shouldRunInBackground()
        if (intent == null) {
            if (!keepRunning) {
                stopSelf(startId)
            }
            return if (keepRunning) START_STICKY else START_NOT_STICKY
        }
        when (intent.action) {
            ACTION_REPLY -> handleReply(intent, startId, keepRunning)
            ACTION_MARK_READ -> handleMarkRead(intent, startId, keepRunning)
            ACTION_MARK_ALL_READ -> handleMarkAllRead(startId, keepRunning)
            else -> if (!keepRunning) stopSelf(startId)
        }
        return if (keepRunning) START_STICKY else START_NOT_STICKY
    }

    private fun handleReply(intent: Intent, startId: Int, keepRunning: Boolean) {
        val chatId = intent.getLongExtra(NotificationCenter.EXTRA_CHAT_ID, 0L)
        if (chatId == 0L) {
            finishAction(startId, keepRunning)
            return
        }
        val text = RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence(KEY_TEXT_REPLY)
            ?.toString()
            ?.trim()
            .orEmpty()
        serviceScope.launch {
            if (awaitReady()) {
                if (text.isNotEmpty()) {
                    service.sendMessage(
                        chatId = chatId,
                        text = text,
                        reply = null,
                        onError = { error ->
                            NotificationCenter.showSendError(
                                this@NotificationSyncService,
                                chatId,
                                error,
                            )
                        },
                    )
                }
                service.markChatRead(chatId)
                NotificationCenter.clearChat(this@NotificationSyncService, chatId)
            }
            finishAction(startId, keepRunning)
        }
    }

    private fun handleMarkRead(intent: Intent, startId: Int, keepRunning: Boolean) {
        val chatId = intent.getLongExtra(NotificationCenter.EXTRA_CHAT_ID, 0L)
        if (chatId == 0L) {
            finishAction(startId, keepRunning)
            return
        }
        serviceScope.launch {
            if (awaitReady()) {
                service.markChatRead(chatId)
                NotificationCenter.clearChat(this@NotificationSyncService, chatId)
            }
            finishAction(startId, keepRunning)
        }
    }

    private fun handleMarkAllRead(startId: Int, keepRunning: Boolean) {
        serviceScope.launch {
            if (awaitReady()) {
                NotificationCenter.summaryChatIds().forEach { chatId ->
                    service.markChatRead(chatId)
                }
                NotificationCenter.clearAll(this@NotificationSyncService)
            }
            finishAction(startId, keepRunning)
        }
    }

    private fun finishAction(startId: Int, keepRunning: Boolean) {
        val state = service.authState.value
        val authFailed = state is AuthState.WaitPhone ||
            state is AuthState.WaitOtherDeviceConfirmation ||
            state is AuthState.WaitCode ||
            state is AuthState.WaitPassword ||
            state == AuthState.Closed ||
            state is AuthState.Unsupported
        if (keepRunning && !authFailed) {
            return
        }
        serviceScope.launch {
            delay(5_000)
            stopSelf(startId)
        }
    }

    private fun shouldRunInBackground(): Boolean {
        val preferences = AppPreferences(this)
        return preferences.loggedIn && preferences.backgroundSyncEnabled
    }

    private suspend fun awaitReady(): Boolean {
        val state = withTimeoutOrNull(15_000) {
            service.authState.first { it != AuthState.Starting }
        }
        return state == AuthState.Ready
    }

    override fun onDestroy() {
        statusJob?.cancel()
        serviceScope.cancel()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(status: ConnectionStatus): Notification {
        val text = when (status) {
            ConnectionStatus.Ready -> getString(R.string.notifications_service_connected)
            ConnectionStatus.Connecting -> getString(R.string.notifications_service_connecting)
            ConnectionStatus.Loading -> getString(R.string.notifications_service_starting)
        }
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            SERVICE_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, SERVICE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_sync)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun ensureServiceChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return
        }
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (manager.getNotificationChannel(SERVICE_CHANNEL_ID) != null) {
            return
        }
        val channel = NotificationChannel(
            SERVICE_CHANNEL_ID,
            getString(R.string.notifications_service_channel),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.notifications_service_channel_description)
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val ACTION_REPLY = "com.kultri.bucetagram.action.REPLY"
        const val ACTION_MARK_READ = "com.kultri.bucetagram.action.MARK_READ"
        const val ACTION_MARK_ALL_READ = "com.kultri.bucetagram.action.MARK_ALL_READ"
        const val KEY_TEXT_REPLY = "com.kultri.bucetagram.extra.REPLY_TEXT"

        private const val SERVICE_CHANNEL_ID = "service_status"
        private const val SERVICE_NOTIFICATION_ID = 1_000_002

        fun start(context: Context) {
            runCatching {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, NotificationSyncService::class.java),
                )
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, NotificationSyncService::class.java))
        }
    }
}
