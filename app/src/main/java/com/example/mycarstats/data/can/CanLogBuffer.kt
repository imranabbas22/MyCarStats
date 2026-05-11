package com.example.mycarstats.data.can

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentLinkedQueue

@Serializable
data class TimestampedFrame(
    val id: String,
    val data: String,
    val timestamp: Long
)

class CanLogBuffer {
    private val buffer = ConcurrentLinkedQueue<TimestampedFrame>()
    private val windowMs = 5000L

    fun addFrame(frame: CanFrame) {
        val now = System.currentTimeMillis()
        buffer.add(TimestampedFrame(
            id = "0x${frame.id.toString(16).uppercase()}",
            data = frame.data.joinToString(",") { "%02X".format(it) },
            timestamp = now
        ))
        
        // Trim old frames
        val threshold = now - windowMs
        while (buffer.isNotEmpty() && buffer.peek()!!.timestamp < threshold) {
            buffer.poll()
        }
    }

    fun getSnapshot(): List<TimestampedFrame> {
        return buffer.toList()
    }

    fun getSnapshotJson(): String {
        val snapshot = buffer.toList()
        return Json.encodeToString(snapshot)
    }

    fun clear() {
        buffer.clear()
    }
}
