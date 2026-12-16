package com.kultri.bucetagram.playback

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.kultri.bucetagram.MainActivity
import com.kultri.bucetagram.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AudioPlaybackState(
    val key: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val speed: Float = 1f,
)

object AudioPlaybackController {
    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    internal fun update(state: AudioPlaybackState) {
        _state.value = state
    }

    internal fun clear(key: String? = null) {
        if (key == null || _state.value.key == key) {
            _state.value = AudioPlaybackState()
        }
    }

    fun toggle(
        context: Context,
        key: String,
        path: String,
        title: String,
        durationMs: Int,
        speed: Float,
    ) {
        val current = _state.value
        if (current.key == key) {
            if (current.isPlaying) {
                pause(context)
            } else {
                resume(context)
            }
        } else {
            play(context, key, path, title, durationMs, speed)
        }
    }

    fun play(
        context: Context,
        key: String,
        path: String,
        title: String,
        durationMs: Int,
        speed: Float,
    ) {
        val intent = Intent(context, AudioPlaybackService::class.java)
            .setAction(AudioPlaybackService.ACTION_PLAY)
            .putExtra(AudioPlaybackService.EXTRA_KEY, key)
            .putExtra(AudioPlaybackService.EXTRA_PATH, path)
            .putExtra(AudioPlaybackService.EXTRA_TITLE, title)
            .putExtra(AudioPlaybackService.EXTRA_DURATION_MS, durationMs)
            .putExtra(AudioPlaybackService.EXTRA_SPEED, speed)
        runCatching { ContextCompat.startForegroundService(context, intent) }
    }

    fun pause(context: Context) {
        send(context, AudioPlaybackService.ACTION_PAUSE)
    }

    fun resume(context: Context) {
        send(context, AudioPlaybackService.ACTION_RESUME)
    }

    fun seek(context: Context, positionMs: Int) {
        val intent = Intent(context, AudioPlaybackService::class.java)
            .setAction(AudioPlaybackService.ACTION_SEEK)
            .putExtra(AudioPlaybackService.EXTRA_POSITION_MS, positionMs)
        runCatching { context.startService(intent) }
    }

    fun setSpeed(context: Context, speed: Float) {
        val intent = Intent(context, AudioPlaybackService::class.java)
            .setAction(AudioPlaybackService.ACTION_SPEED)
            .putExtra(AudioPlaybackService.EXTRA_SPEED, speed)
        runCatching { context.startService(intent) }
    }

    fun stop(context: Context) {
        send(context, AudioPlaybackService.ACTION_STOP)
    }

    private fun send(context: Context, action: String) {
        val intent = Intent(context, AudioPlaybackService::class.java).setAction(action)
        runCatching { context.startService(intent) }
    }
}

class AudioPlaybackService : Service() {
    companion object {
        const val ACTION_PLAY = "com.kultri.bucetagram.playback.action.PLAY"
        const val ACTION_PAUSE = "com.kultri.bucetagram.playback.action.PAUSE"
        const val ACTION_RESUME = "com.kultri.bucetagram.playback.action.RESUME"
        const val ACTION_SEEK = "com.kultri.bucetagram.playback.action.SEEK"
        const val ACTION_SPEED = "com.kultri.bucetagram.playback.action.SPEED"
        const val ACTION_STOP = "com.kultri.bucetagram.playback.action.STOP"

        const val EXTRA_KEY = "com.kultri.bucetagram.playback.extra.KEY"
        const val EXTRA_PATH = "com.kultri.bucetagram.playback.extra.PATH"
        const val EXTRA_TITLE = "com.kultri.bucetagram.playback.extra.TITLE"
        const val EXTRA_DURATION_MS = "com.kultri.bucetagram.playback.extra.DURATION_MS"
        const val EXTRA_SPEED = "com.kultri.bucetagram.playback.extra.SPEED"
        const val EXTRA_POSITION_MS = "com.kultri.bucetagram.playback.extra.POSITION_MS"

        private const val CHANNEL_ID = "audio_playback"
        private const val NOTIFICATION_ID = 1_000_777
        private const val PROGRESS_INTERVAL_MS = 250L
    }

    private val handler = Handler(Looper.getMainLooper())
    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var player: MediaPlayer? = null
    private var currentKey: String? = null
    private var currentTitle: String = ""
    private var currentSpeed: Float = 1f
    private var currentDurationMs: Int = 0
    private var foregroundStarted = false

    private val audioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pausePlayback()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> player?.setVolume(0.25f, 0.25f)
            AudioManager.AUDIOFOCUS_GAIN -> player?.setVolume(1f, 1f)
        }
    }

    private val progressRunnable = object : Runnable {
        override fun run() {
            val active = player ?: return
            val state = AudioPlaybackController.state.value
            if (state.key != currentKey) {
                return
            }
            val duration = active.duration.takeIf { it > 0 } ?: currentDurationMs
            if (duration > 0) {
                currentDurationMs = duration
            }
            val playing = active.isPlaying
            AudioPlaybackController.update(
                state.copy(
                    isPlaying = playing,
                    positionMs = active.currentPosition.coerceAtLeast(0),
                    durationMs = currentDurationMs,
                    speed = currentSpeed,
                ),
            )
            if (playing) {
                handler.postDelayed(this, PROGRESS_INTERVAL_MS)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (manager != null && manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.audio_playback_channel),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.audio_playback_channel_description)
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            stopPlayback()
            stopSelf()
            return START_NOT_STICKY
        }
        when (intent.action) {
            ACTION_PLAY -> handlePlay(intent)
            ACTION_PAUSE -> pausePlayback()
            ACTION_RESUME -> resumePlayback()
            ACTION_SEEK -> handleSeek(intent.getIntExtra(EXTRA_POSITION_MS, 0))
            ACTION_SPEED -> handleSpeed(intent.getFloatExtra(EXTRA_SPEED, currentSpeed))
            ACTION_STOP -> {
                stopPlayback()
                stopSelf()
            }
        }
        if (player == null && intent.action != ACTION_PLAY) {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun handlePlay(intent: Intent) {
        val key = intent.getStringExtra(EXTRA_KEY)
        val path = intent.getStringExtra(EXTRA_PATH)
        if (key.isNullOrBlank() || path.isNullOrBlank()) {
            finishFailedStart(key)
            return
        }
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val fallbackDuration = intent.getIntExtra(EXTRA_DURATION_MS, 0).coerceAtLeast(0)
        val speed = intent.getFloatExtra(EXTRA_SPEED, 1f).coerceIn(0.5f, 3f)
        releasePlayer()
        val created = MediaPlayer()
        try {
            created.setAudioAttributes(audioAttributes)
            created.setOnCompletionListener {
                stopPlayback()
                stopSelf()
            }
            created.setOnErrorListener { _, _, _ ->
                stopPlayback()
                stopSelf()
                true
            }
            created.setDataSource(path)
            created.prepare()
            created.start()
            applySpeed(created, speed)
            player = created
            currentKey = key
            currentTitle = title
            currentSpeed = speed
            currentDurationMs = created.duration.takeIf { it > 0 } ?: fallbackDuration
            requestAudioFocus()
            AudioPlaybackController.update(
                AudioPlaybackState(
                    key = key,
                    isPlaying = true,
                    positionMs = 0,
                    durationMs = currentDurationMs,
                    speed = speed,
                ),
            )
            startForegroundCompat()
            scheduleProgress()
        } catch (_: Exception) {
            runCatching { created.release() }
            player = null
            finishFailedStart(key)
        }
    }

    private fun finishFailedStart(key: String?) {
        currentKey = null
        AudioPlaybackController.clear(key)
        runCatching { startForegroundCompat() }
        stopForegroundCompat()
        stopSelf()
    }

    private fun pausePlayback() {
        val active = player ?: return
        runCatching { if (active.isPlaying) active.pause() }
        handler.removeCallbacks(progressRunnable)
        currentKey?.let { key ->
            AudioPlaybackController.update(
                AudioPlaybackController.state.value.copy(
                    key = key,
                    isPlaying = false,
                    positionMs = active.currentPosition.coerceAtLeast(0),
                    durationMs = currentDurationMs,
                    speed = currentSpeed,
                ),
            )
        }
        updateNotification()
    }

    private fun resumePlayback() {
        val active = player ?: return
        val resumed = runCatching {
            applySpeed(active, currentSpeed)
            active.start()
        }.isSuccess
        if (!resumed) {
            stopPlayback()
            stopSelf()
            return
        }
        requestAudioFocus()
        val duration = active.duration.takeIf { it > 0 } ?: currentDurationMs
        if (duration > 0) {
            currentDurationMs = duration
        }
        AudioPlaybackController.update(
            AudioPlaybackController.state.value.copy(
                key = currentKey,
                isPlaying = true,
                positionMs = active.currentPosition.coerceAtLeast(0),
                durationMs = currentDurationMs,
                speed = currentSpeed,
            ),
        )
        updateNotification()
        scheduleProgress()
    }

    private fun handleSeek(positionMs: Int) {
        val active = player ?: return
        val maxPosition = active.duration.takeIf { it > 0 } ?: currentDurationMs
        val target = positionMs.coerceIn(0, maxPosition.coerceAtLeast(0))
        runCatching { active.seekTo(target) }
        AudioPlaybackController.update(
            AudioPlaybackController.state.value.copy(positionMs = target),
        )
    }

    private fun handleSpeed(speed: Float) {
        currentSpeed = speed.coerceIn(0.5f, 3f)
        player?.let { active ->
            runCatching { applySpeed(active, currentSpeed) }
        }
        AudioPlaybackController.update(
            AudioPlaybackController.state.value.copy(speed = currentSpeed),
        )
    }

    private fun applySpeed(player: MediaPlayer, speed: Float) {
        player.playbackParams = player.playbackParams.setSpeed(speed)
    }

    private fun scheduleProgress() {
        handler.removeCallbacks(progressRunnable)
        handler.post(progressRunnable)
    }

    private fun requestAudioFocus() {
        val manager = audioManager ?: return
        abandonAudioFocus()
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(audioAttributes)
            .setOnAudioFocusChangeListener(audioFocusListener, handler)
            .build()
        audioFocusRequest = request
        runCatching { manager.requestAudioFocus(request) }
    }

    private fun abandonAudioFocus() {
        val manager = audioManager ?: return
        val request = audioFocusRequest ?: return
        audioFocusRequest = null
        runCatching { manager.abandonAudioFocusRequest(request) }
    }

    private fun releasePlayer() {
        handler.removeCallbacks(progressRunnable)
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
    }

    private fun stopPlayback() {
        releasePlayer()
        abandonAudioFocus()
        val key = currentKey
        currentKey = null
        AudioPlaybackController.clear(key)
        stopForegroundCompat()
    }

    private fun startForegroundCompat() {
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            },
        )
        foregroundStarted = true
    }

    private fun stopForegroundCompat() {
        if (foregroundStarted) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            foregroundStarted = false
        }
    }

    @SuppressLint("MissingPermission")
    private fun updateNotification() {
        if (!foregroundStarted) {
            return
        }
        runCatching {
            NotificationManagerCompat.from(this)
                .notify(NOTIFICATION_ID, buildNotification())
        }
    }

    private fun buildNotification(): Notification {
        val playing = player?.isPlaying == true
        val openIntent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val toggleAction = if (playing) ACTION_PAUSE else ACTION_RESUME
        val toggleIntent = Intent(this, AudioPlaybackService::class.java)
            .setAction(toggleAction)
        val togglePendingIntent = PendingIntent.getService(
            this,
            1,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = Intent(this, AudioPlaybackService::class.java)
            .setAction(ACTION_STOP)
        val stopPendingIntent = PendingIntent.getService(
            this,
            2,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val title = currentTitle.ifBlank { getString(R.string.preview_voice) }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_play)
            .setContentTitle(title)
            .setContentText(getString(R.string.audio_playback_now_playing))
            .setContentIntent(contentIntent)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setShowWhen(false)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .addAction(
                if (playing) R.drawable.ic_pause else R.drawable.ic_play,
                getString(if (playing) R.string.audio_pause else R.string.audio_play),
                togglePendingIntent,
            )
            .addAction(
                R.drawable.ic_close,
                getString(R.string.audio_stop),
                stopPendingIntent,
            )
            .build()
    }

    override fun onDestroy() {
        handler.removeCallbacks(progressRunnable)
        releasePlayer()
        abandonAudioFocus()
        val key = currentKey
        currentKey = null
        if (key != null) {
            AudioPlaybackController.clear(key)
        }
        stopForegroundCompat()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
