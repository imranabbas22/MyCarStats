package com.example.mycarstats.data.can

import android.content.Context
import android.util.Log
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*

@Serializable
data class LogEntry(
    val timestamp: String,
    val id: String,
    val oldData: String,
    val newData: String,
    val action: String
)

class JsonLogger(private val context: Context) {
    private val fileName = "discovery_log.json"
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
    private val json = Json { prettyPrint = true }

    fun logEvent(event: DiscoveryEvent, action: String) {
        val file = File(context.filesDir, fileName)
        val entry = LogEntry(
            timestamp = dateFormat.format(Date()),
            id = "0x${event.id.toString(16).uppercase()}",
            oldData = event.oldData.joinToString(",") { "%02X".format(it) },
            newData = event.newData.joinToString(",") { "%02X".format(it) },
            action = action
        )

        try {
            // Read existing or create new list
            val entries = if (file.exists()) {
                val content = file.readText()
                try {
                    Json.decodeFromString<List<LogEntry>>(content).toMutableList()
                } catch (e: Exception) {
                    mutableListOf()
                }
            } else {
                mutableListOf()
            }
            
            entries.add(entry)
            file.writeText(json.encodeToString(entries))
            
            Log.d("JsonLogger", "Logged event to JSON for ${entry.id}")
        } catch (e: Exception) {
            Log.e("JsonLogger", "Error writing to JSON file", e)
        }
    }
}
