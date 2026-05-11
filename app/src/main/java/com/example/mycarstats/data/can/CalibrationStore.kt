package com.example.mycarstats.data.can

import android.content.Context
import android.util.Log
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class CalibrationConfig(
    val mappings: Map<Int, List<SignalMapping>>
)

class CalibrationStore(private val context: Context) {
    private val fileName = "calibrations.json"
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    fun saveCalibrations(mappings: Map<Int, List<SignalMapping>>) {
        try {
            val file = File(context.filesDir, fileName)
            val config = CalibrationConfig(mappings)
            file.writeText(json.encodeToString(config))
            Log.d("CalibrationStore", "Saved calibrations to $fileName")
        } catch (e: Exception) {
            Log.e("CalibrationStore", "Error saving calibrations", e)
        }
    }

    fun loadCalibrations(): Map<Int, List<SignalMapping>>? {
        return try {
            val file = File(context.filesDir, fileName)
            if (file.exists()) {
                val content = file.readText()
                json.decodeFromString<CalibrationConfig>(content).mappings
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e("CalibrationStore", "Error loading calibrations", e)
            null
        }
    }
}
