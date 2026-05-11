package com.example.mycarstats.ui.diagnostic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mycarstats.data.can.CanDecoder
import com.example.mycarstats.data.can.DiscoveryEvent
import com.example.mycarstats.data.can.SignalMapping
import com.example.mycarstats.data.repository.VehicleRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class Trend {
    UP, DOWN, STATIC
}

data class ByteStatus(
    val value: Byte,
    val isKnown: Boolean,
    val isChanged: Boolean,
    val signalName: String?,
    val trend: Trend = Trend.STATIC
)

data class FrameState(
    val id: Int,
    val bytes: List<ByteStatus>
)

data class DiagnosticUiState(
    val frames: List<FrameState> = emptyList(),
    val calibrationTarget: Pair<Int, SignalMapping>? = null,
    val calibrationPreview: Float = 0f
)

class DiagnosticViewModel(
    private val repository: VehicleRepository
) : ViewModel() {

    private val canDecoder = CanDecoder()
    private val _uiState = MutableStateFlow(DiagnosticUiState())
    val uiState: StateFlow<DiagnosticUiState> = _uiState.asStateFlow()

    private var previousSnapshot: Map<Int, ByteArray> = emptyMap()
    private var currentSnapshot: Map<Int, ByteArray> = emptyMap()

    init {
        observeConnectionAndSampling()
        observeData()
    }

    private fun observeConnectionAndSampling() {
        repository.isConnected
            .flatMapLatest { connected ->
                if (connected) {
                    flow {
                        while (true) {
                            val unknownIds = repository.unknownIds.value
                            val newSnapshot = unknownIds.associateWith { id ->
                                repository.getLatestData(id) ?: ByteArray(8)
                            }
                            emit(newSnapshot)
                            delay(1000)
                        }
                    }
                } else {
                    emptyFlow()
                }
            }
            .onEach { newSnapshot ->
                previousSnapshot = currentSnapshot
                currentSnapshot = newSnapshot
            }
            .launchIn(viewModelScope)
    }

    private fun observeData() {
        combine(
            repository.unknownIds, 
            repository.telemetry.filterNotNull().sample(500)
        ) { ids, _ ->
            val allMappings = repository.getAllMappings()
            ids.map { id ->
                val data = repository.getLatestData(id) ?: ByteArray(8)
                val prevData = previousSnapshot[id] ?: ByteArray(8)
                val currSnapshotData = currentSnapshot[id] ?: ByteArray(8)

                val bytes = data.mapIndexed { index, byte ->
                    // Check if byte is known by any mapping in the repository
                    val isKnown = allMappings[id]?.any { 
                        it.mode == com.example.mycarstats.data.can.DecodeMode.BYTE_INDEX && it.bytes.contains(index) 
                    } ?: false
                    
                    val trend = if (!isKnown && prevData.size > index && currSnapshotData.size > index) {
                        val prevVal = prevData[index].toInt() and 0xFF
                        val currVal = currSnapshotData[index].toInt() and 0xFF
                        when {
                            currVal > prevVal -> Trend.UP
                            currVal < prevVal -> Trend.DOWN
                            else -> Trend.STATIC
                        }
                    } else {
                        Trend.STATIC
                    }

                    ByteStatus(
                        value = byte,
                        isKnown = isKnown,
                        isChanged = false,
                        signalName = allMappings[id]?.find { it.bytes.contains(index) }?.name,
                        trend = trend
                    )
                }
                FrameState(id, bytes)
            }
        }.onEach { frames ->
            _uiState.update { it.copy(frames = frames.sortedBy { it.id }) }
        }.launchIn(viewModelScope)
    }

    fun onStartCalibration(id: Int, bytes: List<Int>) {
        val mapping = SignalMapping(
            name = "Signal_${id.toString(16).uppercase()}_${bytes.firstOrNull() ?: 0}", 
            bytes = bytes,
            bitStart = (bytes.firstOrNull() ?: 0) * 8,
            bitLength = bytes.size * 8
        )
        _uiState.update { it.copy(calibrationTarget = id to mapping) }
        updatePreview()
    }

    fun onUpdateCalibration(mapping: SignalMapping) {
        val id = _uiState.value.calibrationTarget?.first ?: return
        _uiState.update { it.copy(calibrationTarget = id to mapping) }
        updatePreview()
    }

    private fun updatePreview() {
        val target = _uiState.value.calibrationTarget ?: return
        val preview = repository.previewCalibration(target.first, target.second)
        _uiState.update { it.copy(calibrationPreview = preview) }
    }

    fun onConfirmAudit() {
        val target = _uiState.value.calibrationTarget ?: return
        repository.addSignalMapping(target.first, target.second)
        _uiState.update { it.copy(calibrationTarget = null) }
    }

    fun onDismissCalibration() {
        _uiState.update { it.copy(calibrationTarget = null) }
    }

    fun onDeleteCalibration(id: Int, name: String) {
        repository.removeSignalMapping(id, name)
        _uiState.update { it.copy(calibrationTarget = null) }
    }
}
