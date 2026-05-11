package com.example.mycarstats.data.can

import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.google.ai.client.generativeai.type.generationConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AnalysisResult(
    val id: String,
    val byte_index: List<Int>,
    val confidence: Double,
    val explanation: String
)

class GeminiAnalyst(apiKey: String) {
    private val model = GenerativeModel(
        modelName = "gemini-2.5-flash",
        apiKey = "apikjey",
            generationConfig = generationConfig {
            responseMimeType = "application/json"
        },
        systemInstruction = content {
            text("You are a CAN bus protocol expert specialized in Nissan GCC-spec vehicles. You will receive a 5-second log of raw frames and a user action (e.g., 'I pressed the accelerator'). Your goal is to identify which ID and specific Byte(s) show a correlation with that action. Check for linear increases (unsigned) or two's complement wraps (signed). Return the result in JSON format: { 'id': '0xXXX', 'byte_index': [0,1], 'confidence': 0.95, 'explanation': 'Reasoning...' }. If multiple candidates exist, list them by confidence score.")
        }
    )

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun analyze(userAction: String, logSnapshot: String): List<AnalysisResult> {
        val prompt = "User Action: $userAction\n\nCAN Log Snapshot:\n$logSnapshot"
        val response = model.generateContent(prompt)
        return try {
            val text = response.text ?: "[]"
            // If it's a single object, wrap in list, or parse as list if AI followed instructions
            if (text.trim().startsWith("[")) {
                json.decodeFromString<List<AnalysisResult>>(text)
            } else {
                listOf(json.decodeFromString<AnalysisResult>(text))
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
