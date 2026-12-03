package com.example.homecam

import java.util.concurrent.atomic.AtomicInteger

/** Holds the most recent JPEG frame and wakes up stream clients when a new one arrives. */
object FrameStore {
    private val lock = Object()
    private var latest: ByteArray? = null
    private var seq = 0L

    /** Number of browsers / Home Assistant connections currently watching the live stream. */
    val activeStreams = AtomicInteger(0)

    fun publish(jpeg: ByteArray) = synchronized(lock) {
        latest = jpeg
        seq++
        lock.notifyAll()
    }

    fun latestFrame(): ByteArray? = synchronized(lock) { latest }

    /** Blocks until a frame newer than [lastSeq] exists, or returns null after [timeoutMs]. */
    fun awaitNext(lastSeq: Long, timeoutMs: Long): Pair<Long, ByteArray>? = synchronized(lock) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (seq == lastSeq || latest == null) {
            val remaining = deadline - System.currentTimeMillis()
            if (remaining <= 0) return null
            lock.wait(remaining)
        }
        seq to latest!!
    }

    fun clear() = synchronized(lock) { latest = null }
}
