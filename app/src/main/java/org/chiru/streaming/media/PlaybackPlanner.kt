package org.chiru.streaming.media

object PlaybackPlanner {
    fun plan(
        format: MediaFormat,
        receiver: ReceiverCapabilities,
        hardwareTranscodeEnabled: Boolean,
        hardwareTranscodeAvailable: Boolean,
    ): PlaybackPlan {
        val containerSupported = receiver.containers.supports(format.container)
        val videoSupported = format.videoCodec?.let { receiver.videoCodecs.supports(it) } ?: true
        val audioSupported = format.audioCodec?.let { receiver.audioCodecs.supports(it) } ?: true
        val codecsSupported = videoSupported && audioSupported

        return when {
            containerSupported && codecsSupported -> PlaybackPlan(PlaybackMode.DIRECT_PLAY, "Contêiner e codecs compatíveis.")
            codecsSupported -> PlaybackPlan(PlaybackMode.REMUX, "Codecs compatíveis; somente o contêiner precisa mudar.")
            hardwareTranscodeEnabled && hardwareTranscodeAvailable ->
                PlaybackPlan(PlaybackMode.HARDWARE_TRANSCODE, "Transcode por hardware habilitado e disponível.")
            else -> PlaybackPlan(PlaybackMode.UNSUPPORTED, "Não há caminho compatível sem transcode.")
        }
    }

    private fun Set<String>.supports(value: String): Boolean {
        val normalized = value.trim().lowercase()
        return any { it.trim().lowercase() == normalized }
    }
}
