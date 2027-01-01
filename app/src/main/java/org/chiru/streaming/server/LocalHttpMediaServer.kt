package org.chiru.streaming.server

import android.content.Context
import android.net.Uri
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.InputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.URI
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import org.chiru.streaming.media.MediaSource

/** Single-file LAN HTTP server with HTML5 player and byte-range support. */
class LocalHttpMediaServer(context: Context) : MediaServer {
    private val resolver = context.applicationContext.contentResolver
    private val workers = Executors.newCachedThreadPool()
    private val running = AtomicBoolean(false)

    @Volatile private var serverSocket: ServerSocket? = null
    @Volatile private var source: MediaSource? = null
    @Volatile private var token = newToken()
    @Volatile private var mediaLength = -1L
    @Volatile private var mediaType = "application/octet-stream"

    @Synchronized
    override fun start(source: MediaSource): URI {
        stop()
        this.source = source
        token = newToken()
        val uri = Uri.parse(source.uri.toString())
        mediaType = source.mimeType ?: resolver.getType(uri) ?: "application/octet-stream"
        mediaLength = queryLength(uri)

        val socket = ServerSocket(0, 16, InetAddress.getByName("0.0.0.0"))
        serverSocket = socket
        running.set(true)
        workers.execute { acceptLoop(socket) }

        val address = findLanAddress()
            ?: run {
                stop()
                throw IllegalStateException("Não foi possível encontrar um endereço IPv4 da rede local.")
            }
        return URI("http", null, address, socket.localPort, "/", null, null)
    }

    @Synchronized
    override fun updateSource(source: MediaSource) {
        this.source = source
        token = newToken()
        val uri = Uri.parse(source.uri.toString())
        mediaType = source.mimeType ?: resolver.getType(uri) ?: "application/octet-stream"
        mediaLength = queryLength(uri)
    }

    @Synchronized
    override fun stop() {
        running.set(false)
        try { serverSocket?.close() } catch (_: Exception) {}
        serverSocket = null
        source = null
    }

    private fun acceptLoop(socket: ServerSocket) {
        while (running.get()) {
            try {
                val client = socket.accept()
                workers.execute { handleClient(client) }
            } catch (_: Exception) {
                if (!running.get()) break
            }
        }
    }

    private fun handleClient(client: java.net.Socket) {
        client.use { socket ->
            socket.soTimeout = 15_000
            val input = BufferedInputStream(socket.getInputStream())
            val output = BufferedOutputStream(socket.getOutputStream())
            try {
                val request = readLine(input)?.split(' ') ?: return
                if (request.size < 2) {
                    respond(output, 400, "Bad Request", "text/plain", "Bad request".toByteArray())
                    return
                }
                val method = request[0].uppercase()
                val path = request[1].substringBefore('?')
                val headers = readHeaders(input)
                if (method != "GET" && method != "HEAD") {
                    respond(output, 405, "Method Not Allowed", "text/plain", "Method not allowed".toByteArray())
                    return
                }
                when (path) {
                    "/" -> respond(output, 200, "OK", "text/html; charset=utf-8", playerPage().toByteArray(), method == "HEAD")
                    "/media/$token" -> streamMedia(output, headers["range"], method == "HEAD")
                    else -> respond(output, 404, "Not Found", "text/plain", "Not found".toByteArray())
                }
            } catch (_: Exception) {
                // A disconnected client must not stop the local server.
            }
        }
    }

    private fun streamMedia(output: BufferedOutputStream, rangeHeader: String?, headOnly: Boolean) {
        val current = source ?: run {
            respond(output, 503, "Service Unavailable", "text/plain", "No media selected".toByteArray())
            return
        }
        val uri = Uri.parse(current.uri.toString())
        val length = mediaLength
        val range = if (length > 0L) parseRange(rangeHeader, length) else null

        if (rangeHeader != null && length > 0L && range == null) {
            headers(output, 416, "Range Not Satisfiable", "text/plain", 0L, mapOf("Content-Range" to "bytes */$length"))
            return
        }

        val start = range?.first ?: 0L
        val end = range?.last ?: if (length >= 0L) length - 1L else -1L
        val count = if (length >= 0L) (end - start + 1L).coerceAtLeast(0L) else -1L
        val status = if (range != null) 206 else 200
        val extra = if (range != null) {
            mapOf("Accept-Ranges" to "bytes", "Content-Range" to "bytes $start-$end/$length")
        } else {
            mapOf("Accept-Ranges" to if (length >= 0L) "bytes" else "none")
        }

        headers(output, status, if (status == 206) "Partial Content" else "OK", mediaType, count, extra)
        if (headOnly) return

        resolver.openInputStream(uri)?.use { stream ->
            skipFully(stream, start)
            copyLimited(stream, output, count)
        } ?: throw IllegalStateException("Unable to open selected media")
        output.flush()
    }

    private fun parseRange(header: String?, length: Long): ByteRange? {
        if (header == null || !header.startsWith("bytes=") || length <= 0L) return null
        val parts = header.removePrefix("bytes=").substringBefore(',').split('-', limit = 2)
        if (parts.size != 2) return null
        return try {
            val first: Long
            val last: Long
            if (parts[0].isBlank()) {
                val suffix = parts[1].toLong()
                if (suffix <= 0L) return null
                first = (length - suffix).coerceAtLeast(0L)
                last = length - 1L
            } else {
                first = parts[0].toLong()
                last = if (parts[1].isBlank()) length - 1L else parts[1].toLong()
            }
            if (first < 0L || first >= length || last < first) null
            else ByteRange(first, last.coerceAtMost(length - 1L))
        } catch (_: NumberFormatException) { null }
    }

    private fun queryLength(uri: Uri): Long = try {
        resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
    } catch (_: Exception) { -1L }

    private fun readHeaders(input: InputStream): Map<String, String> {
        val result = mutableMapOf<String, String>()
        while (true) {
            val line = readLine(input) ?: break
            if (line.isEmpty()) break
            val split = line.indexOf(':')
            if (split > 0) result[line.substring(0, split).trim().lowercase()] = line.substring(split + 1).trim()
        }
        return result
    }

    private fun readLine(input: InputStream): String? {
        val bytes = ArrayList<Byte>()
        var previous = -1
        while (bytes.size < 8192) {
            val value = input.read()
            if (value == -1) break
            if (previous == 13 && value == 10) {
                bytes.removeAt(bytes.lastIndex)
                return bytes.toByteArray().toString(Charsets.ISO_8859_1)
            }
            bytes.add(value.toByte())
            previous = value
        }
        return if (bytes.isEmpty()) null else bytes.toByteArray().toString(Charsets.ISO_8859_1).trimEnd('\r')
    }

    private fun respond(
        output: BufferedOutputStream,
        status: Int,
        reason: String,
        type: String,
        body: ByteArray,
        headOnly: Boolean = false,
    ) {
        headers(output, status, reason, type, body.size.toLong(), emptyMap())
        if (!headOnly) output.write(body)
        output.flush()
    }

    private fun headers(
        output: BufferedOutputStream,
        status: Int,
        reason: String,
        type: String,
        length: Long,
        extra: Map<String, String>,
    ) {
        val text = StringBuilder()
            .append("HTTP/1.1 ").append(status).append(' ').append(reason).append("\r\n")
            .append("Content-Type: ").append(type).append("\r\n")
            .append("Connection: close\r\n")
            .append("Cache-Control: no-store\r\n")
        if (length >= 0L) text.append("Content-Length: ").append(length).append("\r\n")
        extra.forEach { (key, value) -> text.append(key).append(": ").append(value).append("\r\n") }
        text.append("\r\n")
        output.write(text.toString().toByteArray(Charsets.ISO_8859_1))
        output.flush()
    }

    private fun playerPage(): String = """<!doctype html>
<html lang="pt-BR"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>StreamLite</title><style>
html,body{margin:0;width:100%;height:100%;background:#090d13;color:#fff;font:16px sans-serif}
main{height:100%;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:16px}
video{width:100%;max-height:88vh;background:#000}p{color:#aab4c3}
</style></head><body><main><video controls autoplay playsinline preload="metadata" src="/media/$token"></video><p>Transmitido pelo StreamLite</p></main></body></html>"""

    private fun findLanAddress(): String? {
        val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
        while (interfaces.hasMoreElements()) {
            val network = interfaces.nextElement()
            if (!network.isUp || network.isLoopback) continue
            val addresses = network.inetAddresses
            while (addresses.hasMoreElements()) {
                val address = addresses.nextElement()
                if (address is Inet4Address && !address.isLoopbackAddress && address.isSiteLocalAddress) {
                    return address.hostAddress
                }
            }
        }
        return null
    }

    private fun skipFully(input: InputStream, amount: Long) {
        var remaining = amount
        while (remaining > 0L) {
            val skipped = input.skip(remaining)
            if (skipped > 0L) remaining -= skipped
            else if (input.read() == -1) break
            else remaining--
        }
    }

    private fun copyLimited(input: InputStream, output: BufferedOutputStream, limit: Long) {
        val buffer = ByteArray(16 * 1024)
        var remaining = limit
        while (true) {
            val request = if (limit < 0L) buffer.size else minOf(buffer.size.toLong(), remaining).toInt()
            if (request <= 0) break
            val count = input.read(buffer, 0, request)
            if (count < 0) break
            output.write(buffer, 0, count)
            if (limit >= 0L) remaining -= count
        }
    }

    private fun newToken() = UUID.randomUUID().toString().replace("-", "")
    private data class ByteRange(val first: Long, val last: Long)
}
