package org.chiru.streaming.media

import java.net.URI

data class MediaSource(
    val uri: URI,
    val title: String,
    val mimeType: String?,
)
