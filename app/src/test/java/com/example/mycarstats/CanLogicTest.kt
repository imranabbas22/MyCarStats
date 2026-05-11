package com.example.mycarstats

import com.example.mycarstats.data.can.CanDecoder
import com.example.mycarstats.data.can.CanFrame
import com.example.mycarstats.data.can.StateMonitor
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class CanLogicTest {

    @Test
    fun `test CanFrame parsing`() {
        val text = "ID:181|D:1A,2B,00,00,00,00,00,00"
        val frame = CanFrame.fromString(text)
        assertNotNull(frame)
        assertEquals(0x181, frame?.id)
        assertArrayEquals(byteArrayOf(0x1A.toByte(), 0x2B.toByte(), 0, 0, 0, 0, 0, 0), frame?.data)
    }

    @Test
    fun `test CanDecoder Byte Known`() {
        val decoder = CanDecoder()
        assertTrue(decoder.isByteKnown(0x181, 0))
        assertTrue(decoder.isByteKnown(0x181, 1))
        assertFalse(decoder.isByteKnown(0x181, 2))
    }

    @Test
    fun `test Significance Filter - Change gt 10 percent`() {
        val decoder = CanDecoder()
        var eventTriggered = false
        val monitor = StateMonitor(decoder) { event ->
            eventTriggered = true
        }

        // Initialize state for unknown ID 0x999
        monitor.processFrame(CanFrame(0x999, byteArrayOf(100, 0, 0, 0, 0, 0, 0, 0)))
        
        // Change from 100 to 111 (> 10%)
        monitor.processFrame(CanFrame(0x999, byteArrayOf(111, 0, 0, 0, 0, 0, 0, 0)))
        assertTrue("Event should trigger for > 10% change", eventTriggered)
    }

    @Test
    fun `test Significance Filter - Change lt 10 percent`() {
        val decoder = CanDecoder()
        var eventTriggered = false
        val monitor = StateMonitor(decoder) { event ->
            eventTriggered = true
        }

        // Initialize state
        monitor.processFrame(CanFrame(0x999, byteArrayOf(100, 0, 0, 0, 0, 0, 0, 0)))
        
        // Change from 100 to 105 (< 10%)
        monitor.processFrame(CanFrame(0x999, byteArrayOf(105, 0, 0, 0, 0, 0, 0, 0)))
        assertFalse("Event should NOT trigger for < 10% change immediately", eventTriggered)
    }
}
