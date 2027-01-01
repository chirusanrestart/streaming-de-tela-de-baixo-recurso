package org.chiru.streaming.buffer

data class BufferAllocation(
    val ramBytes: Long,
    val diskBytes: Long,
    val targetDurationMs: Long,
)
