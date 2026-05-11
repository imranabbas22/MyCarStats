package com.example.mycarstats.data.can

import kotlinx.serialization.Serializable

enum class DecodeMode { BYTE_INDEX, BIT_RANGE }

@Serializable
data class SignalMapping(
    val name: String,
    val bytes: List<Int> = emptyList(),
    val factor: Float = 1.0f,
    val offset: Float = 0.0f,
    val isBigEndian: Boolean = true,
    val isSigned: Boolean = false,
    val mode: DecodeMode = DecodeMode.BYTE_INDEX,
    val bitStart: Int = 0,
    val bitLength: Int = 8
)

class CanDecoder(initialMappings: Map<Int, List<SignalMapping>>? = null) {
    private val signalMappings: MutableMap<Int, MutableList<SignalMapping>> = mutableMapOf()
    private val factoryDefaults: Map<Int, List<SignalMapping>>

    init {
        val defaults = mutableMapOf<Int, MutableList<SignalMapping>>()
        defaults[0x181] = mutableListOf(SignalMapping("RPM", listOf(0, 1), factor = 0.125f))
        defaults[0x551] = mutableListOf(SignalMapping("Temp", listOf(0), offset = -40f))
        defaults[0x5C5] = mutableListOf(SignalMapping("Odometer", listOf(1, 2, 3)))
        defaults[0x794] = mutableListOf(SignalMapping("Voltage", listOf(2), factor = 0.1f))
        defaults[0x2DE] = mutableListOf(
            SignalMapping("Gear", listOf(0)),
            SignalMapping("Brake", listOf(1), factor = 0.125f),
            SignalMapping("DTE", listOf(6, 7), factor = 0.1f)
        )
        defaults[0x251] = mutableListOf(SignalMapping("Gearbox", listOf(3)))
        defaults[0x35D] = mutableListOf(SignalMapping("AC", listOf(0)))
        defaults[0x60D] = mutableListOf(
            SignalMapping("Doors", listOf(0)),
            SignalMapping("Indicators", listOf(1))
        )
        defaults[0x625] = mutableListOf(SignalMapping("Lights", listOf(1)))
        defaults[0x7E8] = mutableListOf(
            SignalMapping("PID", listOf(2)),
            SignalMapping("Data", listOf(3, 4))
        )
        factoryDefaults = defaults

        if (initialMappings != null) {
            initialMappings.forEach { (id, mappings) ->
                signalMappings[id] = mappings.toMutableList()
            }
        } else {
            factoryDefaults.forEach { (id, mappings) ->
                signalMappings[id] = mappings.toMutableList()
            }
        }
    }

    fun isKnown(id: Int): Boolean = signalMappings.containsKey(id)

    fun decode(frame: CanFrame): Map<String, Any>? {
        val mappings = signalMappings[frame.id] ?: return null
        val result = mutableMapOf<String, Any>()
        
        mappings.forEach { mapping ->
            val raw = parseRaw(frame.data, mapping)
            val calibrated = (raw * mapping.factor) + mapping.offset
            result[mapping.name.lowercase().replace(" ", "_")] = if (calibrated % 1.0f == 0.0f) calibrated.toInt() else calibrated.toDouble()
        }
        
        // Special logic for OBD2 PID-based decoding (re-routing if needed)
        if (frame.id == 0x7E8) {
            val pid = (frame.data[2].toInt() and 0xFF)
            when (pid) {
                0x10 -> result["maf"] = (((frame.data[3].toInt() and 0xFF) * 256) + (frame.data[4].toInt() and 0xFF)) / 100.0
                0x06 -> result["stft"] = ((frame.data[3].toInt() and 0xFF) / 1.28) - 100.0
                0x0D -> result["speed"] = frame.data[3].toInt() and 0xFF
            }
        }
        
        return result
    }

    private fun parseRaw(data: ByteArray, mapping: SignalMapping): Long {
        return if (mapping.mode == DecodeMode.BIT_RANGE) {
            parseBitRange(data, mapping)
        } else {
            parseByteIndices(data, mapping)
        }
    }

    private fun parseByteIndices(data: ByteArray, mapping: SignalMapping): Long {
        val indices = if (mapping.isBigEndian) mapping.bytes else mapping.bytes.reversed()
        var raw = 0L
        indices.forEach { idx ->
            if (idx < data.size) {
                raw = (raw shl 8) or (data[idx].toLong() and 0xFF)
            }
        }
        return applySignExtension(raw, mapping.bytes.size * 8, mapping.isSigned)
    }

    private fun parseBitRange(data: ByteArray, mapping: SignalMapping): Long {
        // Concatenate all 8 bytes into a 64-bit long
        var buffer = 0L
        if (mapping.isBigEndian) {
            for (i in 0 until 8) {
                if (i < data.size) {
                    buffer = (buffer shl 8) or (data[i].toLong() and 0xFF)
                }
            }
        } else {
            for (i in 7 downTo 0) {
                if (i < data.size) {
                    buffer = (buffer shl 8) or (data[i].toLong() and 0xFF)
                }
            }
        }

        // Shift and mask
        // Note: bitStart is from MSB (0) for Big Endian, or LSB (0) for Little Endian
        val shift = if (mapping.isBigEndian) {
            64 - mapping.bitStart - mapping.bitLength
        } else {
            mapping.bitStart
        }
        
        val mask = (1L shl mapping.bitLength) - 1
        val raw = (buffer shr shift) and mask
        
        return applySignExtension(raw, mapping.bitLength, mapping.isSigned)
    }

    private fun applySignExtension(raw: Long, bitCount: Int, isSigned: Boolean): Long {
        if (!isSigned || bitCount >= 64 || bitCount <= 0) return raw
        val mask = 1L shl (bitCount - 1)
        return if (raw and mask != 0L) {
            raw or ((-1L) shl bitCount)
        } else {
            raw
        }
    }

    fun previewDecode(data: ByteArray, mapping: SignalMapping): Float {
        val raw = parseRaw(data, mapping)
        return (raw * mapping.factor) + mapping.offset
    }

    fun getAllMappings(): Map<Int, List<SignalMapping>> = signalMappings

    fun getSignalForByte(id: Int, byteIndex: Int): String? {
        return signalMappings[id]?.find { 
            it.mode == DecodeMode.BYTE_INDEX && it.bytes.contains(byteIndex) 
        }?.name
    }
    
    fun isByteKnown(id: Int, byteIndex: Int): Boolean {
        return signalMappings[id]?.any { 
            it.mode == DecodeMode.BYTE_INDEX && it.bytes.contains(byteIndex) 
        } ?: false
    }

    fun addMapping(id: Int, mapping: SignalMapping) {
        val list = signalMappings.getOrPut(id) { mutableListOf() }
        list.removeAll { it.name.lowercase() == mapping.name.lowercase() } // Replace if name exists (case-insensitive)
        list.add(mapping)
    }

    fun removeMapping(id: Int, name: String) {
        signalMappings[id]?.removeIf { it.name.lowercase() == name.lowercase() }
        if (signalMappings[id]?.isEmpty() == true) {
            signalMappings.remove(id)
        }
    }

    fun resetSignalToFactory(id: Int, name: String) {
        val factoryMapping = factoryDefaults[id]?.find { it.name.lowercase() == name.lowercase() }
        if (factoryMapping != null) {
            addMapping(id, factoryMapping)
        } else {
            removeMapping(id, name)
        }
    }

    fun getMapping(id: Int, name: String): SignalMapping? {
        return signalMappings[id]?.find { it.name.lowercase() == name.lowercase() }
    }
}
