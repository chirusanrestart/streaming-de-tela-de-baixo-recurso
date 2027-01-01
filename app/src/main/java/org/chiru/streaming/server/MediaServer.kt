package org.chiru.streaming.server

import java.net.URI
import org.chiru.streaming.media.MediaSource

/**
 * Local HTTP media server contract.
 *
 * The implementation must support progressive delivery and byte-range requests
 * before it is used by a TV receiver.
 */
interface MediaServer {
    fun start(source: MediaSource): URI

    fun updateSource(source: MediaSource)

    fun stop()
}
