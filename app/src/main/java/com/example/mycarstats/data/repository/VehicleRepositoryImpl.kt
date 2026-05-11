package com.example.mycarstats.data.repository

import android.util.Log
import com.example.mycarstats.data.can.*
import com.example.mycarstats.data.model.CarTelemetry
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.Json
import okhttp3.*

class VehicleRepositoryImpl(
    private val client: OkHttpClient,
    private val scope: CoroutineScope,
    private val jsonLogger: JsonLogger? = null,
    private val geminiAnalyst: GeminiAnalyst? = null,
    private val localModelManager: LocalModelManager? = null,
    private val modelDownloader: ModelDownloader? = null,
    private val calibrationStore: CalibrationStore? = null
) : VehicleRepository {

    private val _telemetry = MutableStateFlow<CarTelemetry?>(CarTelemetry())
    override val telemetry: StateFlow<CarTelemetry?> = _telemetry

    private val _isConnected = MutableStateFlow(false)
    override val isConnected: StateFlow<Boolean> = _isConnected

    private val _unknownIds = MutableStateFlow<Set<Int>>(emptySet())
    override val unknownIds: StateFlow<Set<Int>> = _unknownIds

    private val _discoveryEvents = MutableSharedFlow<DiscoveryEvent>()
    override val discoveryEvents: SharedFlow<DiscoveryEvent> = _discoveryEvents

    override val downloadState: StateFlow<DownloadState> = modelDownloader?.downloadState 
        ?: MutableStateFlow(DownloadState.Idle)

    private val canLogBuffer = CanLogBuffer()
    private val canDecoder = CanDecoder(calibrationStore?.loadCalibrations())
    private val stateMonitor = StateMonitor(canDecoder) { event ->
        scope.launch {
            _discoveryEvents.emit(event)
        }
    }

    private var webSocket: WebSocket? = null
    private var isConnecting = false
    private var connectionJob: Job? = null

    private val json = Json { ignoreUnknownKeys = true }

    override fun connect() {
        if (connectionJob != null && connectionJob?.isActive == true) return
        
        connectionJob = scope.launch {
            while (isActive) {
                if (!_isConnected.value && !isConnecting) {
                    isConnecting = true
                    Log.d("VehicleRepository", "Attempting to connect...")
                    val request = Request.Builder()
                        .url("ws://192.168.4.1:81")
                        .build()
                    webSocket = client.newWebSocket(request, createListener())
                }
                delay(3000) // Reconnect retry interval
            }
        }
    }

    private fun createListener() = object : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            Log.d("VehicleRepository", "WebSocket Connected")
            _isConnected.value = true
            isConnecting = false
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            try {
                if (text.startsWith("ID:")) {
                    val frame = CanFrame.fromString(text) ?: return
                    canLogBuffer.addFrame(frame)
                    val isKnown = canDecoder.isKnown(frame.id)
                    
                    if (isKnown) {
                        val decoded = canDecoder.decode(frame)
                        if (decoded != null) {
                            updateTelemetry(decoded)
                        }
                    }
                    
                    if (!_unknownIds.value.contains(frame.id)) {
                        _unknownIds.update { it + frame.id }
                    }
                    
                    stateMonitor.processFrame(frame)
                } else {
                    val data = json.decodeFromString<CarTelemetry>(text)
                    _telemetry.value = data
                }
            } catch (e: Exception) {
                Log.e("VehicleRepository", "Error parsing message: ${e.message}")
            }
        }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            Log.d("VehicleRepository", "WebSocket Closing: $reason")
            _isConnected.value = false
            isConnecting = false
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            Log.e("VehicleRepository", "WebSocket Failure: ${t.message}")
            _isConnected.value = false
            isConnecting = false
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            Log.d("VehicleRepository", "WebSocket Closed: $reason")
            _isConnected.value = false
            isConnecting = false
        }
    }

    private val knownTelemetryKeys = setOf(
        "rpm", "temp", "odo", "volt", "dte", "gear", "brake", "gearbox", "ac", 
        "doors", "ind", "lights", "maf", "stft", "speed"
    )

    private fun updateTelemetry(decoded: Map<String, Any>) {
        _telemetry.update { current ->
            val base = current ?: CarTelemetry()
            base.copy(
                rpm = decoded["rpm"] as? Double ?: base.rpm,
                temp = decoded["temp"] as? Int ?: base.temp,
                odo = decoded["odo"] as? Long ?: base.odo,
                volt = decoded["volt"] as? Double ?: base.volt,
                dte = decoded["dte"] as? Double ?: base.dte,
                gear = decoded["gear"] as? Int ?: base.gear,
                brake = decoded["brake"] as? Double ?: base.brake,
                gearbox = decoded["gearbox"] as? Int ?: base.gearbox,
                ac = decoded["ac"] as? Int ?: base.ac,
                doors = decoded["doors"] as? Int ?: base.doors,
                ind = decoded["ind"] as? Int ?: base.ind,
                lights = decoded["lights"] as? Int ?: base.lights,
                maf = decoded["maf"] as? Double ?: base.maf,
                stft = decoded["stft"] as? Double ?: base.stft,
                speed = decoded["speed"] as? Int ?: base.speed,
                customSignals = base.customSignals + (decoded.filterKeys { it !in knownTelemetryKeys } as Map<String, Double>)
            )
        }
    }

    override fun logDiscoveryAction(event: DiscoveryEvent, action: String) {
        jsonLogger?.logEvent(event, action)
    }

    override fun getLatestData(id: Int): ByteArray? {
        return stateMonitor.getLatestData(id)
    }

    override fun getLogSnapshot(): String = canLogBuffer.getSnapshotJson()

    override suspend fun analyzeWithAI(userAction: String, useLocal: Boolean, localModel: GemmaModel, preferredBackend: AiBackend): List<AnalysisResult> {
        val snapshot = if (useLocal) getFilteredLogSnapshot() else getLogSnapshot()
        
        if (useLocal && localModelManager != null) {
            val response = localModelManager.performLocalAnalysis(userAction, snapshot, localModel, preferredBackend)
            return parseLocalResponse(response)
        }
        
        return geminiAnalyst?.analyze(userAction, snapshot) ?: emptyList()
    }

    private fun getFilteredLogSnapshot(): String {
        // Sample 5 frames per second (every 200ms) to prevent AI overloading
        val buffer = canLogBuffer.getSnapshot()
        val unknownFrames = buffer.filter { !canDecoder.isKnown(it.id.substringAfter("0x").toInt(16)) }
        
        val sampled = mutableListOf<TimestampedFrame>()
        var lastTimestamp = 0L
        val sampleInterval = 200L // 5 FPS = 1 frame per 200ms
        
        for (frame in unknownFrames) {
            if (frame.timestamp >= lastTimestamp + sampleInterval) {
                sampled.add(frame)
                lastTimestamp = frame.timestamp
            }
        }
        
        // Limit to 25 frames (approx 5 seconds of activity)
        val finalFrames = sampled.takeLast(25)
        return Json.encodeToString(finalFrames)
    }

    private fun parseLocalResponse(response: String): List<AnalysisResult> {
        return try {
            // Very simple parser for local "ID: 0xXXX, Byte: X" output
            val id = "0x" + response.substringAfter("0x").substringBefore(",").substringBefore(" ").trim()
            val byteStr = response.substringAfter("Index:").substringAfter("Byte:").trim().filter { it.isDigit() }
            val byteIndex = if (byteStr.isNotEmpty()) listOf(byteStr.toInt()) else emptyList()
            
            if (id.length >= 3 && byteIndex.isNotEmpty()) {
                listOf(AnalysisResult(id, byteIndex, 0.8, "Local Discovery: $response"))
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    override fun addSignalMapping(id: Int, mapping: SignalMapping) {
        canDecoder.addMapping(id, mapping)
        saveMappings()
    }

    override fun removeSignalMapping(id: Int, name: String) {
        canDecoder.removeMapping(id, name)
        saveMappings()
        // Clean up from telemetry if it's not a factory signal
        _telemetry.update { it?.copy(customSignals = it.customSignals - name.lowercase().replace(" ", "_")) }
    }

    override fun resetSignalToFactory(id: Int, name: String) {
        canDecoder.resetSignalToFactory(id, name)
        saveMappings()
    }

    override fun getAllMappings(): Map<Int, List<SignalMapping>> {
        return canDecoder.getAllMappings()
    }

    override fun previewCalibration(id: Int, mapping: SignalMapping): Float {
        val data = stateMonitor.getLatestData(id) ?: return 0f
        return canDecoder.previewDecode(data, mapping)
    }

    override fun chatWithGemma(history: List<ChatMessage>, prompt: String, localModel: GemmaModel, preferredBackend: AiBackend): Flow<String> {
        val manager = localModelManager ?: return kotlinx.coroutines.flow.flowOf("Error: Model Manager not initialized.")
        val snapshot = getFilteredLogSnapshot()
        return manager.chatWithContext(history, prompt, snapshot, localModel, preferredBackend)
    }

    override fun isModelPresent(model: GemmaModel): Boolean {
        return localModelManager?.isModelPresent(model) ?: false
    }

    override suspend fun downloadModel(model: GemmaModel, hfToken: String?) {
        modelDownloader?.downloadModel(model, hfToken)
    }

    private fun saveMappings() {
        calibrationStore?.saveCalibrations(canDecoder.getAllMappings())
    }

    override fun disconnect() {
        connectionJob?.cancel()
        connectionJob = null
        webSocket?.close(1000, "App disconnected")
        webSocket = null
        _isConnected.value = false
        isConnecting = false
    }
}
