package org.chiru.streaming.remote

sealed interface PlaybackCommand {
    data object Play : PlaybackCommand
    data object Pause : PlaybackCommand
    data object Stop : PlaybackCommand

    data class SeekTo(val positionMillis: Long) : PlaybackCommand {
        init {
            require(positionMillis >= 0L) { "Position must not be negative." }
        }
    }

    data class SetVolume(val volume: Float) : PlaybackCommand {
        init {
            require(volume in 0.0f..1.0f) { "Volume must be between 0 and 1." }
        }
    }
}
