package com.example.mycarstats.data.repository

import com.example.mycarstats.data.can.*
import com.example.mycarstats.data.model.CarTelemetry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

interface VehicleRepository {
    val telemetry: StateFlow<CarTelemetry?>
    val isConnected: StateFlow<Boolean>
    val unknownIds: StateFlow<Set<Int>>
    val discoveryEvents: SharedFlow<DiscoveryEvent>
    val downloadState: StateFlow<DownloadState>
    
    fun connect()
    fun disconnect()
    fun logDiscoveryAction(event: DiscoveryEvent, action: String)
    fun getLatestData(id: Int): ByteArray?
    fun getLogSnapshot(): String
    suspend fun analyzeWithAI(userAction: String, useLocal: Boolean = false, localModel: GemmaModel = GemmaModel.E2B, preferredBackend: AiBackend = AiBackend.GPU): List<AnalysisResult>
    fun addSignalMapping(id: Int, mapping: SignalMapping)
    fun removeSignalMapping(id: Int, name: String)
    fun resetSignalToFactory(id: Int, name: String)
    fun getAllMappings(): Map<Int, List<SignalMapping>>
    fun previewCalibration(id: Int, mapping: SignalMapping): Float
    fun chatWithGemma(history: List<ChatMessage>, prompt: String, localModel: GemmaModel, preferredBackend: AiBackend): Flow<String>
    fun isModelPresent(model: GemmaModel): Boolean
    suspend fun downloadModel(model: GemmaModel, hfToken: String? = null)
}
