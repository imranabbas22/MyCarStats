package com.example.mycarstats.ui.dashboard

import com.example.mycarstats.data.model.CarTelemetry

data class DashboardUiState(
    val telemetry: CarTelemetry = CarTelemetry(),
    val isConnected: Boolean = false,
    val instantKmL: Double = 0.0,
    val averageKmL: Double = 0.0,
    val fuelLevelPercentage: Double = 0.0,
    val debug: String = "",
    val appTheme: com.example.mycarstats.ui.theme.AppTheme = com.example.mycarstats.ui.theme.AppTheme.CYBER_OCEAN,
    val allMappings: Map<Int, List<com.example.mycarstats.data.can.SignalMapping>> = emptyMap(),
    val editingTarget: Pair<Int, com.example.mycarstats.data.can.SignalMapping>? = null,
    val editPreview: Float = 0f
)
