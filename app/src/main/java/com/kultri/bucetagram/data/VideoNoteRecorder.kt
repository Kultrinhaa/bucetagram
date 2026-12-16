package com.kultri.bucetagram.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.CamcorderProfile
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.os.SystemClock
import java.io.File
import kotlin.math.max
import kotlin.math.min

data class RecordedVideoNote(
    val file: File,
    val durationSeconds: Int,
    val length: Int,
    val thumbnailFile: File? = null,
    val thumbnailWidth: Int = 0,
    val thumbnailHeight: Int = 0,
)

class VideoNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAt = 0L

    fun start(): Boolean {
        if (recorder != null) {
            return false
        }
        val directory = File(context.cacheDir, "video_notes").apply { mkdirs() }
        val cutoff = System.currentTimeMillis() - CACHE_MAX_AGE_MS
        directory.listFiles()?.forEach { old ->
            if (old.lastModified() < cutoff) {
                old.delete()
            }
        }
        val file = File(directory, "video_note_${System.currentTimeMillis()}.mp4")
        val cameraId = defaultCameraId()
        val orientation = cameraOrientationHint(cameraId)
        for (config in recordingConfigs(cameraId)) {
            val mediaRecorder = startRecorder(file, orientation, config)
            if (mediaRecorder != null) {
                recorder = mediaRecorder
                outputFile = file
                startedAt = SystemClock.elapsedRealtime()
                return true
            }
        }
        file.delete()
        return false
    }

    fun stop(): RecordedVideoNote? {
        val activeRecorder = recorder ?: return null
        val file = outputFile
        val elapsedSeconds = ((SystemClock.elapsedRealtime() - startedAt) / 1_000L)
            .toInt()
            .coerceAtLeast(1)
        recorder = null
        outputFile = null
        return try {
            activeRecorder.stop()
            activeRecorder.release()
            if (file != null && file.exists() && file.length() > 0L) {
                readRecordedVideo(file, elapsedSeconds).also { note ->
                    if (note == null) file.delete()
                }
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

    private fun startRecorder(
        file: File,
        orientation: Int,
        config: VideoConfig,
    ): MediaRecorder? {
        val mediaRecorder = createMediaRecorder(context)
        val hasAudio = config.audioSampleRate > 0 && config.audioBitRate > 0
        return try {
            mediaRecorder.setVideoSource(MediaRecorder.VideoSource.CAMERA)
            if (hasAudio) {
                mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            }
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mediaRecorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            if (hasAudio) {
                mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            }
            mediaRecorder.setVideoSize(config.width, config.height)
            mediaRecorder.setVideoFrameRate(config.frameRate)
            mediaRecorder.setVideoEncodingBitRate(config.videoBitRate)
            if (hasAudio) {
                mediaRecorder.setAudioSamplingRate(config.audioSampleRate)
                mediaRecorder.setAudioEncodingBitRate(config.audioBitRate)
            }
            mediaRecorder.setOrientationHint(orientation)
            mediaRecorder.setOutputFile(file.absolutePath)
            mediaRecorder.prepare()
            mediaRecorder.start()
            mediaRecorder
        } catch (exception: Exception) {
            runCatching { mediaRecorder.release() }
            file.delete()
            null
        }
    }

    private fun recordingConfigs(cameraId: String?): List<VideoConfig> {
        val configs = mutableListOf<VideoConfig>()
        val id = cameraId?.toIntOrNull()
        if (id != null) {
            listOf(
                CamcorderProfile.QUALITY_480P,
                CamcorderProfile.QUALITY_CIF,
                CamcorderProfile.QUALITY_LOW,
            ).forEach { quality ->
                val profile = runCatching {
                    if (CamcorderProfile.hasProfile(id, quality)) {
                        CamcorderProfile.get(id, quality)
                    } else {
                        null
                    }
                }.getOrNull()
                if (profile != null && profile.videoFrameWidth > 0 && profile.videoFrameHeight > 0) {
                    configs += VideoConfig(
                        width = profile.videoFrameWidth,
                        height = profile.videoFrameHeight,
                        frameRate = profile.videoFrameRate.takeIf { it > 0 }
                            ?: VIDEO_FRAME_RATE,
                        videoBitRate = profile.videoBitRate
                            .takeIf { it in 1..VIDEO_BIT_RATE }
                            ?: VIDEO_BIT_RATE,
                        audioSampleRate = profile.audioSampleRate.takeIf { it > 0 }
                            ?: AUDIO_SAMPLE_RATE,
                        audioBitRate = AUDIO_BIT_RATE,
                    )
                }
            }
        }
        configs += VideoConfig(
            width = 640,
            height = 480,
            frameRate = 30,
            videoBitRate = VIDEO_BIT_RATE,
            audioSampleRate = AUDIO_SAMPLE_RATE,
            audioBitRate = AUDIO_BIT_RATE,
        )
        configs += VideoConfig(
            width = 640,
            height = 480,
            frameRate = 24,
            videoBitRate = VIDEO_BIT_RATE,
            audioSampleRate = 44_100,
            audioBitRate = AUDIO_BIT_RATE,
        )
        configs += VideoConfig(
            width = 320,
            height = 240,
            frameRate = 15,
            videoBitRate = 600_000,
            audioSampleRate = 44_100,
            audioBitRate = AUDIO_BIT_RATE,
        )
        configs += VideoConfig(
            width = 640,
            height = 480,
            frameRate = 24,
            videoBitRate = 800_000,
            audioSampleRate = 0,
            audioBitRate = 0,
        )
        return configs.distinct()
    }

    private fun defaultCameraId(): String? {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return null
        return runCatching { manager.cameraIdList.firstOrNull() }.getOrNull()
    }

    private fun readRecordedVideo(file: File, fallbackDurationSeconds: Int): RecordedVideoNote? {
        var durationSeconds = fallbackDurationSeconds
        var length = DEFAULT_LENGTH
        var thumbnailFile: File? = null
        var thumbnailWidth = 0
        var thumbnailHeight = 0
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            val durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?: 0L
            if (durationMs > 0L) {
                durationSeconds = ((durationMs + 500L) / 1_000L).toInt().coerceAtLeast(1)
            }
            val width = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull()
                ?: 0
            val height = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull()
                ?: 0
            if (width > 0 && height > 0) {
                length = min(width, height)
            }
            val rotation = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull()
                ?: 0
            val frame = runCatching {
                retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }.getOrNull() ?: runCatching {
                retriever.getFrameAtTime()
            }.getOrNull()
            if (frame != null) {
                val thumbnail = writeThumbnail(frame, rotation, file)
                if (thumbnail != null) {
                    thumbnailFile = thumbnail.first
                    thumbnailWidth = thumbnail.second.width
                    thumbnailHeight = thumbnail.second.height
                }
            }
        } catch (exception: Exception) {
            length = DEFAULT_LENGTH
        } finally {
            runCatching { retriever.release() }
        }
        if (!file.isFile || file.length() <= 0L) {
            thumbnailFile?.delete()
            return null
        }
        return RecordedVideoNote(
            file = file,
            durationSeconds = durationSeconds,
            length = length.coerceAtLeast(1),
            thumbnailFile = thumbnailFile,
            thumbnailWidth = thumbnailWidth,
            thumbnailHeight = thumbnailHeight,
        )
    }

    private fun writeThumbnail(frame: Bitmap, rotation: Int, video: File): Pair<File, IntSize>? {
        val scale = THUMBNAIL_SIDE.toFloat() / max(frame.width, frame.height)
        val matrix = Matrix().apply {
            if (scale in 0f..1f) {
                postScale(scale, scale)
            }
            if (rotation != 0) {
                postRotate(rotation.toFloat())
            }
        }
        val bitmap = runCatching {
            Bitmap.createBitmap(frame, 0, 0, frame.width, frame.height, matrix, true)
        }.getOrNull() ?: return null
        if (bitmap !== frame) {
            frame.recycle()
        }
        val file = File(video.parentFile, "thumb_${video.nameWithoutExtension}.jpg")
        val saved = runCatching {
            file.outputStream().use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, THUMBNAIL_QUALITY, output)
            }
        }.getOrDefault(false)
        val size = IntSize(bitmap.width, bitmap.height)
        bitmap.recycle()
        if (!saved || file.length() <= 0L) {
            file.delete()
            return null
        }
        return file to size
    }

    private fun cameraOrientationHint(cameraId: String?): Int {
        return runCatching {
            val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                ?: return@runCatching 90
            val id = cameraId ?: manager.cameraIdList.firstOrNull() ?: return@runCatching 90
            manager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.SENSOR_ORIENTATION)
                ?.takeIf { it in setOf(0, 90, 180, 270) }
                ?: 90
        }.getOrDefault(90)
    }

    private data class VideoConfig(
        val width: Int,
        val height: Int,
        val frameRate: Int,
        val videoBitRate: Int,
        val audioSampleRate: Int,
        val audioBitRate: Int,
    )

    private data class IntSize(val width: Int, val height: Int)

    private companion object {
        const val VIDEO_BIT_RATE = 1_000_000
        const val VIDEO_FRAME_RATE = 30
        const val AUDIO_SAMPLE_RATE = 48_000
        const val AUDIO_BIT_RATE = 64_000
        const val DEFAULT_LENGTH = 480
        const val THUMBNAIL_SIDE = 320
        const val THUMBNAIL_QUALITY = 85
        const val CACHE_MAX_AGE_MS = 24 * 60 * 60 * 1000L
    }
}
