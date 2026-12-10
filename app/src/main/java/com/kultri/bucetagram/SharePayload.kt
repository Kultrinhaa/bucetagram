package com.kultri.bucetagram

import android.net.Uri

/** Content received from another app through an ACTION_SEND intent. */
data class SharePayload(
    val text: String?,
    val uris: List<Uri>,
) {
    val isEmpty: Boolean
        get() = text.isNullOrBlank() && uris.isEmpty()
}
