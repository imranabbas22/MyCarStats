package com.example.mycarstats.data.can

import android.util.Log

data class CanFrame(
    val id: Int,
    val data: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as CanFrame
        if (id != other.id) return false
        if (!data.contentEquals(other.data)) return false
        return true
    }

    override fun hashCode(): Int {
        var result = id
        result = 31 * result + data.contentHashCode()
        return result
    }

    companion object {
        fun fromString(text: String): CanFrame? {
            return try {
                // Format: ID:xxx|D:xx,xx,xx,xx,xx,xx,xx,xx
                val parts = text.split("|")
                if (parts.size != 2) return null
                
                val idPart = parts[0].substringAfter("ID:")
                val dataPart = parts[1].substringAfter("D:")
                
                val id = idPart.toInt(16)
                // Use .toInt(16) and 0xFF to avoid signed issues as requested
                val data = dataPart.split(",")
                    .map { (it.trim().toInt(16) and 0xFF).toByte() }
                    .toByteArray()
                
                CanFrame(id, data)
            } catch (e: Exception) {
                Log.e("CanFrame", "Error parsing CAN frame: $text", e)
                null
            }
        }
    }
}
