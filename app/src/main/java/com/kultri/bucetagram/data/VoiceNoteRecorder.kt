package com.kultri.bucetagram.data

import android.annotation.SuppressLint
import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import java.io.File

data class RecordedVoiceNote(
    val file: File,
    val durationSeconds: Int,
)

class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAt = 0L

    @SuppressLint("InlinedApi")
    fun start(): Boolean {
        if (recorder != null) {
            return false
        }
        val directory = File(context.cacheDir, "voice_notes").apply { mkdirs() }
        val file = File(directory, "voice_${System.currentTimeMillis()}.ogg")
        val mediaRecorder = createRecorder()
        return try {
            mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.OGG)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.OPUS)
            } else {
                @Suppress("DEPRECATION")
                mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.VORBIS)
            }
            mediaRecorder.setAudioSamplingRate(48_000)
            mediaRecorder.setAudioEncodingBitRate(64_000)
            mediaRecorder.setOutputFile(file.absolutePath)
            mediaRecorder.prepare()
            mediaRecorder.start()
            recorder = mediaRecorder
            outputFile = file
            startedAt = SystemClock.elapsedRealtime()
            true
        } catch (exception: Exception) {
            runCatching { mediaRecorder.release() }
            file.delete()
            false
        }
    }

    fun stop(): RecordedVoiceNote? {
        val activeRecorder = recorder ?: return null
        val file = outputFile
        val durationSeconds = ((SystemClock.elapsedRealtime() - startedAt) / 1_000L)
            .toInt()
            .coerceAtLeast(1)
        recorder = null
        outputFile = null
        return try {
            activeRecorder.stop()
            activeRecorder.release()
            if (file != null && file.exists() && file.length() > 0L) {
                RecordedVoiceNote(file = file, durationSeconds = durationSeconds)
            } else {
                file?.delete()
                null
            }
        } catch (exception: Exception) {
            runCatching { activeRecorder.release() }
            file?.delete()
            null
        }
    }

    fun cancel() {
        val activeRecorder = recorder ?: return
        val file = outputFile
        recorder = null
        outputFile = null
        runCatching { activeRecorder.stop() }
        runCatching { activeRecorder.release() }
        file?.delete()
    }

    private fun createRecorder(): MediaRecorder = createMediaRecorder(context)
}

@Suppress("DEPRECATION")
internal fun createMediaRecorder(context: Context): MediaRecorder {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        MediaRecorder(context)
    } else {
        MediaRecorder()
    }
}
