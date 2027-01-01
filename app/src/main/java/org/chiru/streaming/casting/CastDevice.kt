package org.chiru.streaming.casting

data class CastDevice(
    val id: String,
    val name: String,
    val hostAddress: String,
    val port: Int,
    val receiverType: String,
)
