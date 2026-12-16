package com.kultri.bucetagram.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.annotation.RequiresApi
import com.kultri.bucetagram.model.ChatMedia
import com.kultri.bucetagram.model.ChatMediaKind
import com.kultri.bucetagram.model.kind
import java.io.File

/** Copies downloaded Telegram media into the user's public collections. */
object MediaSaver {
    fun save(context: Context, sourcePath: String, media: ChatMedia): Boolean {
        val source = File(sourcePath)
        if (!source.isFile) {
            return false
        }
        val name = displayName(media, source)
        val mime = mimeType(media, source)
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveScoped(context, source, media.kind, name, mime)
            } else {
                saveLegacy(context, source, media.kind, name, mime)
            }
        }.getOrDefault(false)
    }

    fun mimeType(media: ChatMedia, source: File): String {
        val explicit = (media as? ChatMedia.Document)?.mimeType
        if (!explicit.isNullOrBlank()) {
            return explicit
        }
        val extension = (media as? ChatMedia.Document)?.fileName
            ?.substringAfterLast('.', "")
            ?.takeIf { it.isNotBlank() }
            ?: source.extension
        return MimeTypeMap.getSingleton()
            .getMimeTypeFromExtension(extension.lowercase())
            ?: when (media.kind) {
                ChatMediaKind.Photo -> "image/jpeg"
                ChatMediaKind.Video, ChatMediaKind.VideoNote, ChatMediaKind.Animation -> "video/mp4"
                ChatMediaKind.Audio, ChatMediaKind.Voice -> "audio/mpeg"
                else -> "application/octet-stream"
            }
    }

    private fun displayName(media: ChatMedia, source: File): String {
        val named = when (media) {
            is ChatMedia.Document -> media.fileName
            is ChatMedia.Video -> media.fileName
            is ChatMedia.Animation -> media.fileName
            is ChatMedia.Audio -> media.fileName
            else -> null
        }
        if (!named.isNullOrBlank()) {
            return named
        }
        val extension = source.extension.ifBlank {
            when (media.kind) {
                ChatMediaKind.Photo -> "jpg"
                ChatMediaKind.Video, ChatMediaKind.VideoNote, ChatMediaKind.Animation -> "mp4"
                ChatMediaKind.Audio, ChatMediaKind.Voice -> "m4a"
                else -> "bin"
            }
        }
        return "bucetagram-${System.currentTimeMillis()}.$extension"
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveScoped(
        context: Context,
        source: File,
        kind: ChatMediaKind,
        name: String,
        mime: String,
    ): Boolean {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath(kind))
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(collectionFor(kind), values) ?: return false
        val copied = runCatching {
            val output = resolver.openOutputStream(uri) ?: return@runCatching false
            output.use { stream ->
                source.inputStream().use { input -> input.copyTo(stream) }
            }
            true
        }.getOrDefault(false)
        if (!copied) {
            runCatching { resolver.delete(uri, null, null) }
            return false
        }
        values.clear()
        values.put(MediaStore.MediaColumns.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        return true
    }

    @Suppress("DEPRECATION")
    private fun saveLegacy(
        context: Context,
        source: File,
        kind: ChatMediaKind,
        name: String,
        mime: String,
    ): Boolean {
        val directory = Environment.getExternalStoragePublicDirectory(legacyDirectory(kind))
            .resolve("Bucetagram")
            .apply { mkdirs() }
        val target = uniqueTarget(directory, name)
        return runCatching {
            source.copyTo(target, overwrite = false)
            MediaScannerConnection.scanFile(
                context,
                arrayOf(target.absolutePath),
                arrayOf(mime),
                null,
            )
            true
        }.getOrElse {
            val fallbackDirectory = context.getExternalFilesDir(null) ?: context.filesDir
            val fallback = uniqueTarget(fallbackDirectory, name)
            source.copyTo(fallback, overwrite = false)
            true
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun collectionFor(kind: ChatMediaKind): android.net.Uri = when (kind) {
        ChatMediaKind.Photo -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        ChatMediaKind.Video, ChatMediaKind.VideoNote, ChatMediaKind.Animation ->
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        ChatMediaKind.Audio, ChatMediaKind.Voice ->
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        else -> MediaStore.Downloads.EXTERNAL_CONTENT_URI
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun relativePath(kind: ChatMediaKind): String = when (kind) {
        ChatMediaKind.Photo -> "${Environment.DIRECTORY_PICTURES}/Bucetagram"
        ChatMediaKind.Video, ChatMediaKind.VideoNote, ChatMediaKind.Animation ->
            "${Environment.DIRECTORY_MOVIES}/Bucetagram"
        ChatMediaKind.Audio, ChatMediaKind.Voice ->
            "${Environment.DIRECTORY_MUSIC}/Bucetagram"
        else -> "${Environment.DIRECTORY_DOWNLOADS}/Bucetagram"
    }

    private fun legacyDirectory(kind: ChatMediaKind): String = when (kind) {
        ChatMediaKind.Photo -> Environment.DIRECTORY_PICTURES
        ChatMediaKind.Video, ChatMediaKind.VideoNote, ChatMediaKind.Animation ->
            Environment.DIRECTORY_MOVIES
        ChatMediaKind.Audio, ChatMediaKind.Voice -> Environment.DIRECTORY_MUSIC
        else -> Environment.DIRECTORY_DOWNLOADS
    }

    private fun uniqueTarget(directory: File, name: String): File {
        var candidate = File(directory, name)
        if (!candidate.exists()) {
            return candidate
        }
        val base = name.substringBeforeLast('.', name)
        val extension = name.substringAfterLast('.', "")
        var index = 1
        while (candidate.exists()) {
            val suffix = if (extension.isBlank()) "" else ".$extension"
            candidate = File(directory, "$base ($index)$suffix")
            index++
        }
        return candidate
    }
}
