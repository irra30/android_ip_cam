package com.example.homecam

import android.util.Base64
import fi.iki.elonen.NanoHTTPD
import java.io.ByteArrayInputStream
import java.io.InputStream

/**
 * Tiny HTTP server:
 *   /          - simple viewer page
 *   /video     - live MJPEG stream (multipart/x-mixed-replace)
 *   /shot.jpg  - single still image
 */
class MjpegServer(
    port: Int,
    private val user: String,
    private val password: String,
) : NanoHTTPD(port) {

    @Volatile private var running = true

    override fun stop() {
        running = false
        super.stop()
    }

    override fun serve(session: IHTTPSession): Response {
        if (!authorized(session)) {
            return newFixedLengthResponse(Response.Status.UNAUTHORIZED, MIME_PLAINTEXT, "Unauthorized")
                .apply { addHeader("WWW-Authenticate", "Basic realm=\"HomeCam\"") }
        }
        return when (session.uri) {
            "/video" -> streamResponse()
            "/shot.jpg" -> snapshotResponse()
            "/" -> newFixedLengthResponse(Response.Status.OK, "text/html", INDEX_HTML)
            else -> newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not found")
        }
    }

    private fun authorized(session: IHTTPSession): Boolean {
        if (user.isEmpty() && password.isEmpty()) return true
        val header = session.headers["authorization"] ?: return false
        if (!header.startsWith("Basic ", ignoreCase = true)) return false
        val decoded = runCatching {
            String(Base64.decode(header.substring(6).trim(), Base64.DEFAULT))
        }.getOrNull() ?: return false
        return decoded == "$user:$password"
    }

    private fun snapshotResponse(): Response {
        // Wait briefly for a first frame if the camera just started.
        val jpeg = FrameStore.latestFrame() ?: FrameStore.awaitNext(-1, 3000)?.second
            ?: return newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, MIME_PLAINTEXT, "No frame yet")
        return newFixedLengthResponse(Response.Status.OK, "image/jpeg", ByteArrayInputStream(jpeg), jpeg.size.toLong())
            .apply { addHeader("Cache-Control", "no-cache") }
    }

    private fun streamResponse(): Response =
        newChunkedResponse(Response.Status.OK, "multipart/x-mixed-replace; boundary=$BOUNDARY", MjpegStream())
            .apply {
                addHeader("Cache-Control", "no-cache, no-store, must-revalidate")
                addHeader("Pragma", "no-cache")
            }

    /** Endless InputStream that yields one multipart part per new camera frame. */
    private inner class MjpegStream : InputStream() {
        private var buf = ByteArray(0)
        private var pos = 0
        private var lastSeq = -1L
        private var closed = false

        init { FrameStore.activeStreams.incrementAndGet() }

        private fun fill(): Boolean {
            while (running && !closed) {
                val next = FrameStore.awaitNext(lastSeq, 1000) ?: continue
                lastSeq = next.first
                val jpeg = next.second
                val header = "--$BOUNDARY\r\nContent-Type: image/jpeg\r\nContent-Length: ${jpeg.size}\r\n\r\n"
                    .toByteArray()
                buf = header + jpeg + "\r\n".toByteArray()
                pos = 0
                return true
            }
            return false
        }

        override fun read(): Int {
            if (pos >= buf.size && !fill()) return -1
            return buf[pos++].toInt() and 0xFF
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (pos >= buf.size && !fill()) return -1
            val n = minOf(len, buf.size - pos)
            System.arraycopy(buf, pos, b, off, n)
            pos += n
            return n
        }

        override fun close() {
            if (!closed) {
                closed = true
                FrameStore.activeStreams.decrementAndGet()
            }
        }
    }

    companion object {
        private const val BOUNDARY = "homecamframe"
        private val INDEX_HTML = """
            <!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
            <title>HomeCam</title><style>body{margin:0;background:#111;color:#eee;font-family:sans-serif;text-align:center}
            img{max-width:100%;max-height:90vh}a{color:#8cf}</style></head><body>
            <img src="/video" alt="live"><p><a href="/shot.jpg">snapshot</a></p></body></html>
        """.trimIndent()
    }
}
