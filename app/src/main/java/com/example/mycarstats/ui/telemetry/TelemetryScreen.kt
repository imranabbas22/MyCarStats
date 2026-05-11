package com.example.mycarstats.ui.telemetry

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mycarstats.ui.components.GlassCard
import com.example.mycarstats.ui.components.StatGridItem
import com.example.mycarstats.ui.dashboard.DashboardViewModel
import com.example.mycarstats.data.can.SignalMapping
import com.example.mycarstats.data.can.DecodeMode
import com.example.mycarstats.data.can.CanFrame

@Composable
fun TelemetryScreen(viewModel: DashboardViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    
    // Core icons mapping
    val iconMap = mapOf(
        "rpm" to Icons.Rounded.Speed,
        "speed" to Icons.Rounded.Timer,
        "temp" to Icons.Rounded.Thermostat,
        "volt" to Icons.Rounded.FlashOn,
        "fuel" to Icons.Rounded.LocalGasStation,
        "dte" to Icons.Rounded.Route,
        "gear" to Icons.Rounded.Settings,
        "gearbox" to Icons.Rounded.Settings,
        "ac" to Icons.Rounded.Air,
        "doors" to Icons.Rounded.SensorDoor,
        "ind" to Icons.Rounded.TurnRight,
        "lights" to Icons.Rounded.LightMode,
        "maf" to Icons.Rounded.Air,
        "stft" to Icons.Rounded.Tune,
        "odo" to Icons.Rounded.DirectionsCar,
        "voltage" to Icons.Rounded.FlashOn
    )

    // Build the display list from ALL mappings in the registry
    val displayItems = uiState.allMappings.flatMap { (id, mappings) ->
        mappings.map { mapping ->
            val key = mapping.name.lowercase().replace(" ", "_")
            
            // Get value from either core telemetry or custom signals
            val value: Any? = when(key) {
                "rpm" -> uiState.telemetry.rpm
                "temp" -> uiState.telemetry.temp
                "odo" -> uiState.telemetry.odo
                "volt", "voltage" -> uiState.telemetry.volt
                "dte" -> uiState.telemetry.dte
                "brake" -> uiState.telemetry.brake
                "gear" -> uiState.telemetry.gear
                "gearbox" -> uiState.telemetry.gearbox
                "ac" -> uiState.telemetry.ac
                "doors" -> uiState.telemetry.doors
                "ind" -> uiState.telemetry.ind
                "lights" -> uiState.telemetry.lights
                "maf" -> uiState.telemetry.maf
                "stft" -> uiState.telemetry.stft
                "speed" -> uiState.telemetry.speed
                else -> uiState.telemetry.customSignals[key]
            }

            val valueStr = when(value) {
                is Double -> if (value % 1.0 == 0.0) value.toInt().toString() else "%.2f".format(value)
                is Long -> value.toString()
                is Int -> value.toString()
                else -> "0"
            }

            val unit = when(key) {
                "rpm" -> "RPM"
                "speed" -> "km/h"
                "temp" -> "°C"
                "volt", "voltage" -> "V"
                "odo", "dte" -> "km"
                "maf" -> "g/s"
                "stft" -> "%"
                else -> ""
            }

            val color = when {
                key == "temp" && (value as? Int ?: 0) > 100 -> MaterialTheme.colorScheme.error
                key == "volt" && (value as? Double ?: 14.0) < 12.0 -> MaterialTheme.colorScheme.error
                key in listOf("rpm", "speed", "temp", "volt", "voltage") -> MaterialTheme.colorScheme.primary
                key in listOf("fuel", "dte", "odo") -> MaterialTheme.colorScheme.tertiary
                else -> MaterialTheme.colorScheme.secondary
            }

            val icon = iconMap[key] ?: Icons.Rounded.Analytics

            TelemetryDisplayData(
                id = id,
                mapping = mapping,
                label = mapping.name.uppercase(),
                value = valueStr,
                unit = unit,
                icon = icon,
                color = color
            )
        }
    }.sortedBy { item -> 
        // Keep core signals at the top
        val coreOrder = listOf("rpm", "speed", "temp", "volt", "voltage", "fuel", "dte", "odo")
        val index = coreOrder.indexOf(item.mapping.name.lowercase())
        if (index != -1) index else 100
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        DebugStatusCard(uiState.debug)
        
        Spacer(modifier = Modifier.height(24.dp))

        Text(
            "VEHICLE TELEMETRY ENGINE", 
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), 
            fontSize = 12.sp, 
            fontWeight = FontWeight.Black, 
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 12.dp, start = 4.dp)
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(displayItems) { item ->
                StatGridItem(
                    label = item.label,
                    value = item.value,
                    unit = item.unit,
                    icon = item.icon,
                    color = item.color,
                    onClick = { viewModel.onStartEdit(item.id, item.mapping) },
                    onLongClick = { /* Optionally show Reset menu */ }
                )
            }
        }
    }

    // Universal Edit BottomSheet
    uiState.editingTarget?.let { (id, mapping) ->
        com.example.mycarstats.ui.diagnostic.CalibrationScanner(
            id = id,
            mapping = mapping,
            previewValue = uiState.editPreview,
            onUpdate = { viewModel.onUpdateEdit(it) },
            onConfirm = { viewModel.onConfirmEdit() },
            onDismiss = { viewModel.onDismissEdit() },
            onDelete = { viewModel.onDeleteSignal(id, mapping.name); viewModel.onDismissEdit() }
        )
    }
}

data class TelemetryDisplayData(
    val id: Int,
    val mapping: SignalMapping,
    val label: String,
    val value: String,
    val unit: String,
    val icon: ImageVector,
    val color: Color
)

data class TelemetryItem(
    val label: String,
    val value: String,
    val unit: String,
    val icon: ImageVector,
    val color: Color
)

@Composable
fun DebugStatusCard(debugString: String) {
    val statusColor = when {
        debugString.contains("FAIL", ignoreCase = true) -> MaterialTheme.colorScheme.error
        debugString.contains("TIMEOUT", ignoreCase = true) -> Color(0xFFFFA500) // Orange
        debugString.contains("RX_OK", ignoreCase = true) -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Text(
                text = "SYSTEM STATUS",
                color = statusColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (debugString.isEmpty()) "WAITING FOR DATA..." else debugString,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
