package com.example.mycarstats.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mycarstats.data.can.AnalysisResult
import com.example.mycarstats.data.can.DownloadState
import com.example.mycarstats.data.can.GemmaModel
import com.example.mycarstats.data.repository.VehicleRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AnalysisUiState(
    val isAnalyzing: Boolean = false,
    val results: List<AnalysisResult> = emptyList(),
    val error: String? = null,
    val useLocal: Boolean = false,
    val localModel: GemmaModel = GemmaModel.E2B,
    val isModelPresent: Boolean = false,
    val downloadState: DownloadState = DownloadState.Idle
)

class DashboardViewModel(
    private val repository: VehicleRepository,
    private val settingsRepository: com.example.mycarstats.data.repository.SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val _analysisState = MutableStateFlow(AnalysisUiState())
    val analysisState: StateFlow<AnalysisUiState> = _analysisState.asStateFlow()

    private var instantKmLSum = 0.0
    private var dataPointCount = 0

    init {
        repository.connect()
        observeTelemetry()
        observeConnection()
        observeModelPresence()
        observeDownloadState()
        observeTheme()
    }

    private fun observeTheme() {
        settingsRepository.appTheme
            .onEach { theme ->
                _uiState.update { it.copy(appTheme = theme) }
            }.launchIn(viewModelScope)
    }

    private fun observeModelPresence() {
        // Simple polling/refresh on model selection change
        _analysisState.map { it.localModel }
            .distinctUntilChanged()
            .onEach { model ->
                val present = repository.isModelPresent(model)
                _analysisState.update { it.copy(isModelPresent = present) }
            }.launchIn(viewModelScope)
    }

    private fun observeDownloadState() {
        repository.downloadState
            .onEach { state ->
                _analysisState.update { it.copy(
                    downloadState = state,
                    isModelPresent = state is DownloadState.Success || repository.isModelPresent(_analysisState.value.localModel)
                ) }
            }.launchIn(viewModelScope)
    }

    fun downloadCurrentModel(hfToken: String? = null) {
        viewModelScope.launch {
            repository.downloadModel(_analysisState.value.localModel, hfToken)
        }
    }

    private fun observeTelemetry() {
        repository.telemetry
            .filterNotNull()
            .onEach { telemetry ->
                val instantKmL = calculateInstantKmL(telemetry.maf, telemetry.speed.toDouble())
                
                // Update average if vehicle is moving
                if (telemetry.speed > 0 && instantKmL > 0) {
                    instantKmLSum += instantKmL
                    dataPointCount++
                }

                val averageKmL = if (dataPointCount > 0) instantKmLSum / dataPointCount else 0.0
                val fuelLevelPct = calculateFuelLevel(telemetry.dte, averageKmL)

                _uiState.update { currentState ->
                    currentState.copy(
                        telemetry = telemetry,
                        instantKmL = instantKmL,
                        averageKmL = averageKmL,
                        fuelLevelPercentage = fuelLevelPct,
                        debug = telemetry.debug,
                        allMappings = repository.getAllMappings()
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun onStartEdit(id: Int, mapping: com.example.mycarstats.data.can.SignalMapping) {
        _uiState.update { it.copy(editingTarget = id to mapping) }
        updateEditPreview()
    }

    fun onUpdateEdit(mapping: com.example.mycarstats.data.can.SignalMapping) {
        val target = _uiState.value.editingTarget ?: return
        _uiState.update { it.copy(editingTarget = target.first to mapping) }
        updateEditPreview()
    }

    private fun updateEditPreview() {
        val target = _uiState.value.editingTarget ?: return
        val preview = repository.previewCalibration(target.first, target.second)
        _uiState.update { it.copy(editPreview = preview) }
    }

    fun onConfirmEdit() {
        val target = _uiState.value.editingTarget ?: return
        repository.addSignalMapping(target.first, target.second)
        _uiState.update { it.copy(editingTarget = null) }
    }

    fun onDeleteSignal(id: Int, name: String) {
        repository.removeSignalMapping(id, name)
    }

    fun onDismissEdit() {
        _uiState.update { it.copy(editingTarget = null) }
    }

    private fun observeConnection() {
        repository.isConnected
            .onEach { connected ->
                _uiState.update { it.copy(isConnected = connected) }
            }
            .launchIn(viewModelScope)
    }

    private fun calculateInstantKmL(maf: Double, speed: Double): Double {
        if (maf <= 0.0 || speed <= 0.0) return 0.0
        
        // Fuel Flow (L/hr) = (MAF * 3600) / (14.7 * 740)
        val fuelFlowLHr = (maf * 3600.0) / (14.7 * 740.0)
        
        // Instant km/L = Speed / Fuel Flow
        return if (fuelFlowLHr > 0) speed / fuelFlowLHr else 0.0
    }

    private fun calculateFuelLevel(dte: Double, averageKmL: Double): Double {
        if (averageKmL <= 0.0) return 0.0
        
        // Estimated Liters Left = DTE / Average km/L
        val estimatedLitersLeft = dte / averageKmL
        
        // Fuel Level % = (Estimated Liters Left / 52.0) * 100
        val percentage = (estimatedLitersLeft / 52.0) * 100.0
        
        return percentage.coerceIn(0.0, 100.0)
    }

    fun runAnalysis(action: String) {
        viewModelScope.launch {
            _analysisState.update { it.copy(isAnalyzing = true, error = null) }
            try {
                val results = repository.analyzeWithAI(
                    userAction = action, 
                    useLocal = _analysisState.value.useLocal,
                    localModel = _analysisState.value.localModel
                )
                _analysisState.update { it.copy(results = results, isAnalyzing = false) }
            } catch (e: Exception) {
                _analysisState.update { it.copy(error = e.message, isAnalyzing = false) }
            }
        }
    }

    fun toggleLocalAi(enabled: Boolean) {
        _analysisState.update { it.copy(useLocal = enabled) }
    }

    fun selectLocalModel(model: GemmaModel) {
        _analysisState.update { it.copy(localModel = model) }
    }

    fun confirmMapping(result: AnalysisResult, name: String) {
        val id = result.id.substringAfter("0x").toInt(16)
        repository.addSignalMapping(id, com.example.mycarstats.data.can.SignalMapping(name = name, bytes = result.byte_index))
        _analysisState.update { it.copy(results = emptyList()) }
    }

    fun dismissAnalysis() {
        _analysisState.update { it.copy(results = emptyList(), error = null) }
    }

    fun onThemeChanged(theme: com.example.mycarstats.ui.theme.AppTheme) {
        viewModelScope.launch {
            settingsRepository.setTheme(theme)
        }
    }

    override fun onCleared() {
        super.onCleared()
        repository.disconnect()
    }
}
