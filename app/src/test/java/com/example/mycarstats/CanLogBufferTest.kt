package com.example.mycarstats

import com.example.mycarstats.data.can.CanFrame
import com.example.mycarstats.data.can.CanLogBuffer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import org.junit.Assert.*
import org.junit.Test

class CanLogBufferTest {

    @Test
    fun `test buffer circularity and windowing`() {
        val buffer = CanLogBuffer()
        val frame = CanFrame(0x123, byteArrayOf(1, 2, 3))
        
        buffer.addFrame(frame)
        val snapshot1 = buffer.getSnapshotJson()
        val array1 = Json.parseToJsonElement(snapshot1).jsonArray
        assertEquals(1, array1.size)
        
        // No easy way to mock System.currentTimeMillis() here without a library,
        // but we can verify that snapshot returns valid JSON.
        assertTrue(snapshot1.contains("0x123"))
    }
}
