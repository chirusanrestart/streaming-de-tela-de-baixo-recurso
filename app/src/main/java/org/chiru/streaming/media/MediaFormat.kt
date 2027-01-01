package org.chiru.streaming.media

/**
 * Technical format reported by a media probe or extractor.
 *
 * A null codec means that the corresponding track is absent, not unknown.
 */
data class MediaFormat(
    val container: String,
    val videoCodec: String?,
    val audioCodec: String?,
) {
    init {
        require(container.isNotBlank()) { "Container must not be blank." }
        require(videoCodec != null || audioCodec != null) {
            "A media format must contain at least one audio or video track."
        }
    }
}

data class ReceiverCapabilities(
    val containers: Set<String> = emptySet(),
    val videoCodecs: Set<String> = emptySet(),
    val audioCodecs: Set<String> = emptySet(),
)

enum class PlaybackMode {
    DIRECT_PLAY,
    REMUX,
    HARDWARE_TRANSCODE,
    UNSUPPORTED,
}

data class PlaybackPlan(
    val mode: PlaybackMode,
    val explanation: String,
)
