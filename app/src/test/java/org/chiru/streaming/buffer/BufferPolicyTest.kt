package org.chiru.streaming.buffer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BufferPolicyTest {
    @Test
    fun diskBufferPreservesMinimumFreeSpaceReserve() {
        val allocation = BufferPolicy.calculate(
            availableMemoryBytes = 512L * 1024L * 1024L,
            freeDiskBytes = 200L * 1024L * 1024L,
            bitrateBitsPerSecond = 4_000_000L,
            lowRamDevice = false,
        )

        assertEquals(0L, allocation.diskBytes)
    }

    @Test
    fun lowRamDeviceUsesSmallerCaps() {
        val allocation = BufferPolicy.calculate(
            availableMemoryBytes = 2L * 1024L * 1024L * 1024L,
            freeDiskBytes = 2L * 1024L * 1024L * 1024L,
            bitrateBitsPerSecond = 4_000_000L,
            lowRamDevice = true,
        )

        assertTrue(allocation.ramBytes <= 6L * 1024L * 1024L)
        assertTrue(allocation.diskBytes <= 24L * 1024L * 1024L)
    }

    @Test
    fun higherBitrateNeverProducesLongerBufferForSameBudget() {
        val lowBitrate = BufferPolicy.calculate(
            availableMemoryBytes = 256L * 1024L * 1024L,
            freeDiskBytes = 512L * 1024L * 1024L,
            bitrateBitsPerSecond = 2_000_000L,
            lowRamDevice = false,
        )
        val highBitrate = BufferPolicy.calculate(
            availableMemoryBytes = 256L * 1024L * 1024L,
            freeDiskBytes = 512L * 1024L * 1024L,
            bitrateBitsPerSecond = 8_000_000L,
            lowRamDevice = false,
        )

        assertTrue(highBitrate.targetDurationMs <= lowBitrate.targetDurationMs)
        assertTrue(lowBitrate.targetDurationMs <= 8_000L)
    }
}
