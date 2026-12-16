package com.kultri.bucetagram.model

/**
 * Upload of an outgoing media message: [progress] from 0 to 1, or null while TDLib has not
 * reported progress yet.
 */
data class MessageUpload(val progress: Float? = null)

/**
 * Builds the upload state from TDLib file fields. Completed uploads stay at full progress until
 * the message itself finishes sending.
 */
fun messageUploadState(
    uploadedSize: Long,
    size: Long,
    expectedSize: Long,
    isActive: Boolean,
    isCompleted: Boolean,
): MessageUpload {
    if (isCompleted) {
        return MessageUpload(progress = 1f)
    }
    val knownSize = if (size > 0L) size else expectedSize
    val started = isActive || uploadedSize > 0L
    val progress = if (knownSize > 0L && started) {
        (uploadedSize.toFloat() / knownSize.toFloat()).coerceIn(0f, 1f)
    } else {
        null
    }
    return MessageUpload(progress)
}
