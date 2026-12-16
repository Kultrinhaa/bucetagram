package com.kultri.bucetagram.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatMediaTest {
    @Test
    fun kindMatchesEveryMediaSubtype() {
        assertEquals(ChatMediaKind.Photo, ChatMedia.Photo(1, null, 100, 100).kind)
        assertEquals(ChatMediaKind.Sticker, ChatMedia.Sticker(2, null, "😀", false).kind)
        assertEquals(42L, ChatMedia.Sticker(2, null, "😀", false, setId = 42L).setId)
        assertEquals(ChatMediaKind.Voice, ChatMedia.Voice(3, null, 5).kind)
        assertEquals(
            ChatMediaKind.Video,
            ChatMedia.Video(4, null, null, null, 640, 480, 10).kind,
        )
        assertEquals(
            ChatMediaKind.VideoNote,
            ChatMedia.VideoNote(5, null, 7, 480).kind,
        )
        assertEquals(
            ChatMediaKind.Animation,
            ChatMedia.Animation(6, null, null, null, 320, 240).kind,
        )
        assertEquals(ChatMediaKind.Audio, ChatMedia.Audio(7, null, 30).kind)
        assertEquals(ChatMediaKind.Document, ChatMedia.Document(8, null).kind)
    }

    @Test
    fun expiredKindReflectsOriginalMedia() {
        assertEquals(ChatMediaKind.Photo, ChatMedia.Expired(isVideo = false).kind)
        assertEquals(ChatMediaKind.Video, ChatMedia.Expired(isVideo = true).kind)
    }

    @Test
    fun captionTextOnlyExposesSupportedCaptions() {
        val entities = listOf(ChatTextEntity(0, 4, ChatTextStyle.Bold))
        assertEquals(
            "photo",
            ChatMedia.Photo(
                1,
                null,
                100,
                100,
                caption = "photo",
                captionEntities = entities,
            ).captionText,
        )
        assertEquals("voice", ChatMedia.Voice(2, null, 3, caption = "voice").captionText)
        assertEquals(
            "video",
            ChatMedia.Video(3, null, null, null, 640, 360, 12, caption = "video").captionText,
        )
        assertEquals(
            "gif",
            ChatMedia.Animation(4, null, null, null, 320, 240, caption = "gif").captionText,
        )
        assertEquals("audio", ChatMedia.Audio(5, null, 30, caption = "audio").captionText)
        assertEquals("doc", ChatMedia.Document(6, null, caption = "doc").captionText)

        assertNull(ChatMedia.VideoNote(7, null, 5, 480).captionText)
        assertNull(ChatMedia.Sticker(8, null, "😀", false).captionText)
        assertNull(ChatMedia.Expired(isVideo = true).captionText)

        val photo = ChatMedia.Photo(
            9,
            null,
            10,
            10,
            caption = "caption",
            captionEntities = entities,
        )
        assertEquals(entities, photo.captionEntities)
        assertTrue(ChatMedia.VideoNote(10, null, 5, 480).captionEntities.isEmpty())
    }

    @Test
    fun videoNoteKeepsThumbnailAndViewOnceMetadata() {
        val note = ChatMedia.VideoNote(
            fileId = 11,
            path = "/cache/note.mp4",
            duration = 8,
            length = 720,
            thumbnailFileId = 12,
            thumbnailPath = "/cache/thumb.jpg",
            isSecret = true,
        )
        assertEquals(11, note.fileId)
        assertEquals("/cache/note.mp4", note.path)
        assertEquals(8, note.duration)
        assertEquals(720, note.length)
        assertEquals(12, note.thumbnailFileId)
        assertEquals("/cache/thumb.jpg", note.thumbnailPath)
        assertTrue(note.isSecret)

        val cleared = note.copy(path = null, thumbnailPath = null)
        assertNull(cleared.path)
        assertNull(cleared.thumbnailPath)
        assertEquals(12, cleared.thumbnailFileId)
    }
}
