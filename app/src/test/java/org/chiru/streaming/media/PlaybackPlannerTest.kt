package org.chiru.streaming.media

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackPlannerTest {
    private val receiver = ReceiverCapabilities(
        containers = setOf("mp4"),
        videoCodecs = setOf("h264"),
        audioCodecs = setOf("aac"),
    )

    @Test
    fun choosesDirectPlayWhenContainerAndCodecsMatch() {
        val plan = PlaybackPlanner.plan(
            format = MediaFormat("MP4", "H264", "AAC"),
            receiver = receiver,
            hardwareTranscodeEnabled = true,
            hardwareTranscodeAvailable = true,
        )

        assertEquals(PlaybackMode.DIRECT_PLAY, plan.mode)
    }

    @Test
    fun choosesRemuxWhenOnlyContainerDiffers() {
        val plan = PlaybackPlanner.plan(
            format = MediaFormat("mkv", "h264", "aac"),
            receiver = receiver,
            hardwareTranscodeEnabled = false,
            hardwareTranscodeAvailable = false,
        )

        assertEquals(PlaybackMode.REMUX, plan.mode)
    }

    @Test
    fun doesNotTranscodeUnlessEnabledAndAvailable() {
        val plan = PlaybackPlanner.plan(
            format = MediaFormat("mp4", "vp9", "aac"),
            receiver = receiver,
            hardwareTranscodeEnabled = false,
            hardwareTranscodeAvailable = true,
        )

        assertEquals(PlaybackMode.UNSUPPORTED, plan.mode)
    }

    @Test
    fun usesHardwareTranscodeOnlyWhenEnabledAndAvailable() {
        val plan = PlaybackPlanner.plan(
            format = MediaFormat("mp4", "vp9", "aac"),
            receiver = receiver,
            hardwareTranscodeEnabled = true,
            hardwareTranscodeAvailable = true,
        )

        assertEquals(PlaybackMode.HARDWARE_TRANSCODE, plan.mode)
    }
}
