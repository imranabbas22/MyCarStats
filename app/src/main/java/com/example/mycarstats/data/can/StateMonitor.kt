package com.example.mycarstats.data.can

import java.util.*
import kotlin.concurrent.schedule

data class DiscoveryEvent(
    val id: Int,
    val oldData: ByteArray,
    val newData: ByteArray,
    val changedByteIndices: List<Int>
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as DiscoveryEvent
        if (id != other.id) return false
        if (!oldData.contentEquals(other.oldData)) return false
        if (!newData.contentEquals(other.newData)) return false
        return true
    }

    override fun hashCode(): Int {
        var result = id
        result = 31 * result + oldData.contentHashCode()
        result = 31 * result + newData.contentHashCode()
        return result
    }
}

class StateMonitor(
    private val canDecoder: CanDecoder,
    private val onDiscovery: (DiscoveryEvent) -> Unit
) {
    private val previousStates = mutableMapOf<Int, ByteArray>()
    private val lastDiscoveryTime = mutableMapOf<Int, Long>()
    private val pendingStabilities = mutableMapOf<Int, TimerTask>()
    private val timer = Timer()

    fun processFrame(frame: CanFrame) {
        val previousData = previousStates[frame.id]
        val isKnownId = canDecoder.isKnown(frame.id)
        
        if (previousData != null) {
            val changedIndices = mutableListOf<Int>()
            var hasSignificantChange = false

            for (i in frame.data.indices) {
                if (frame.data[i] != previousData[i]) {
                    changedIndices.add(i)
                    
                    // Only check significance for UNKNOWN bytes
                    if (!canDecoder.isByteKnown(frame.id, i)) {
                        val oldVal = previousData[i].toInt() and 0xFF
                        val newVal = frame.data[i].toInt() and 0xFF
                        
                        // Rule: Change > 10%
                        val diff = Math.abs(newVal - oldVal)
                        if (oldVal == 0 || diff.toDouble() / oldVal > 0.1) {
                            hasSignificantChange = true
                        }
                    }
                }
            }

            if (changedIndices.isNotEmpty()) {
                if (hasSignificantChange) {
                    checkDebounceAndTrigger(frame.id, previousData, frame.data, changedIndices)
                } else {
                    // Rule: Stay at a new value for more than 500ms
                    scheduleStabilityCheck(frame.id, previousData, frame.data, changedIndices)
                }
            }
        }
        
        previousStates[frame.id] = frame.data
    }

    private fun scheduleStabilityCheck(id: Int, oldData: ByteArray, newData: ByteArray, indices: List<Int>) {
        // Cancel existing check for this ID
        pendingStabilities[id]?.cancel()

        val task = timer.schedule(500) {
            pendingStabilities.remove(id)
            checkDebounceAndTrigger(id, oldData, newData, indices)
        }
        
        pendingStabilities[id] = task
    }

    private fun checkDebounceAndTrigger(id: Int, oldData: ByteArray, newData: ByteArray, indices: List<Int>) {
        val now = System.currentTimeMillis()
        val lastTime = lastDiscoveryTime[id] ?: 0
        
        // Rule: Debounce 5 seconds
        if (now - lastTime > 5000) {
            lastDiscoveryTime[id] = now
            onDiscovery(DiscoveryEvent(id, oldData, newData, indices))
        }
    }

    fun getLatestData(id: Int): ByteArray? = previousStates[id]
}
