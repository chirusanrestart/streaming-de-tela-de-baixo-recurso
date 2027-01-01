package org.chiru.streaming.casting

interface DeviceDiscovery {
    fun discover(onResult: (Result<List<CastDevice>>) -> Unit)

    fun stopDiscovery()
}
