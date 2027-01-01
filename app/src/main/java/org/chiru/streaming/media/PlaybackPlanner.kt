package org.chiru.streaming.media

/**
 * Chooses the least expensive playback path supported by both ends.
 *
 * This is a pure decision component. It does not probe codecs or perform media work.
 */
object PlaybackPlanner {
    fun plan(
        format: MediaFormat,
        receiver: ReceiverCapabilities,
        hardwareTranscodeEnabled: Boolean,
        hardwareTranscodeAvailable: Boolean,
    ): PlaybackPlan {
        val containerSupported = receiver.containers.supports(format.container)
        val videoSupported = format.videoCodec?.let(receiver.videoCodecs::supports) ?: true
        val audioSupported = format.audioCodec?.let(receiver.audioCodecs::supports) ?: true
        val codecsSupported = videoSupported && audioSupported

        return when {
            containerSupported && codecsSupported -> PlaybackPlan(
                PlaybackMode.DIRECT_PLAY,
                "O receptor aceita o contêiner e todos os codecs presentes.",
            )

            codecsSupported -> PlaybackPlan(
                PlaybackMode.REMUX,
                "Os codecs são compatíveis; somente o contêiner precisa ser reorganizado.",
            )

            hardwareTranscodeEnabled && hardwareTranscodeAvailable -> PlaybackPlan(
                PlaybackMode.HARDWARE_TRANSCODE,
                "Há incompatibilidade de codec e a conversão por hardware foi habilitada.",
            )

            else -> PlaybackPlan(
                PlaybackMode.UNSUPPORTED,
                "Não há caminho compatível sem transcode por hardware habilitado e disponível.",
            )
        }
    }

    private fun Set<String>.supports(value: String): Boolean {
        val normalizedValue = value.trim().lowercase()
        return any { it.trim().lowercase() == normalizedValue }
    }
}
