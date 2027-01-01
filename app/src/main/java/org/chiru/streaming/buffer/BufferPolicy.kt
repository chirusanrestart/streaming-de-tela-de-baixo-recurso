package org.chiru.streaming.buffer

/**
 * Calculates a small, bounded prefetch budget.
 *
 * The caller supplies the latest available-memory and free-disk measurements.
 * This policy reserves disk space for the rest of the app and never promises
 * more buffering time than the selected byte budget can hold at the given bitrate.
 */
object BufferPolicy {
    private const val MIB = 1024L * 1024L
    private const val DISK_RESERVE_BYTES = 256L * MIB
    private const val NORMAL_RAM_CAP_BYTES = 16L * MIB
    private const val LOW_RAM_CAP_BYTES = 6L * MIB
    private const val NORMAL_DISK_CAP_BYTES = 48L * MIB
    private const val LOW_RAM_DISK_CAP_BYTES = 24L * MIB
    private const val MAX_TARGET_DURATION_MS = 8_000L

    fun calculate(
        availableMemoryBytes: Long,
        freeDiskBytes: Long,
        bitrateBitsPerSecond: Long,
        lowRamDevice: Boolean,
    ): BufferAllocation {
        if (bitrateBitsPerSecond <= 0L) {
            return BufferAllocation(ramBytes = 0L, diskBytes = 0L, targetDurationMs = 0L)
        }

        val ramDivisor = if (lowRamDevice) 32L else 16L
        val ramCap = if (lowRamDevice) LOW_RAM_CAP_BYTES else NORMAL_RAM_CAP_BYTES
        val diskCap = if (lowRamDevice) LOW_RAM_DISK_CAP_BYTES else NORMAL_DISK_CAP_BYTES

        val ramBytes = (availableMemoryBytes.coerceAtLeast(0L) / ramDivisor)
            .coerceAtMost(ramCap)

        val usableDiskBytes = (freeDiskBytes - DISK_RESERVE_BYTES).coerceAtLeast(0L)
        val diskBytes = usableDiskBytes.coerceAtMost(diskCap)

        // bytes * 8 bits/byte * 1000 ms/second / bits/second
        val capacityDurationMs = ((ramBytes + diskBytes) * 8_000L) / bitrateBitsPerSecond
        val targetDurationMs = capacityDurationMs.coerceAtMost(MAX_TARGET_DURATION_MS)

        return BufferAllocation(
            ramBytes = ramBytes,
            diskBytes = diskBytes,
            targetDurationMs = targetDurationMs,
        )
    }
}
