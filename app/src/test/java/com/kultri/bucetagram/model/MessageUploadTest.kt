package com.kultri.bucetagram.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MessageUploadTest {
    @Test
    fun indeterminateUntilUploadStartsOrSizeIsKnown() {
        assertNull(
            messageUploadState(
                uploadedSize = 0L,
                size = 100L,
                expectedSize = 100L,
                isActive = false,
                isCompleted = false,
            ).progress,
        )
        assertNull(
            messageUploadState(
                uploadedSize = 10L,
                size = 0L,
                expectedSize = 0L,
                isActive = true,
                isCompleted = false,
            ).progress,
        )
        assertEquals(
            0f,
            messageUploadState(
                uploadedSize = 0L,
                size = 100L,
                expectedSize = 100L,
                isActive = true,
                isCompleted = false,
            ).progress,
        )
    }

    @Test
    fun progressUsesKnownSizeAndExpectedSizeFallback() {
        assertEquals(
            0.25f,
            messageUploadState(
                uploadedSize = 25L,
                size = 100L,
                expectedSize = 200L,
                isActive = true,
                isCompleted = false,
            ).progress,
        )
        assertEquals(
            0.5f,
            messageUploadState(
                uploadedSize = 50L,
                size = 0L,
                expectedSize = 100L,
                isActive = false,
                isCompleted = false,
            ).progress,
        )
    }

    @Test
    fun progressIsClampedAndCompletedUploadIsFull() {
        assertEquals(
            1f,
            messageUploadState(
                uploadedSize = 150L,
                size = 100L,
                expectedSize = 100L,
                isActive = true,
                isCompleted = false,
            ).progress,
        )
        assertEquals(
            1f,
            messageUploadState(
                uploadedSize = 0L,
                size = 100L,
                expectedSize = 100L,
                isActive = false,
                isCompleted = true,
            ).progress,
        )
    }
}
