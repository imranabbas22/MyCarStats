package com.example.mycarstats.ui.dashboard

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mycarstats.data.can.DownloadState
import com.example.mycarstats.data.can.GemmaModel
import com.example.mycarstats.ui.components.GlassCard
import com.example.mycarstats.ui.components.StatGridItem
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DashboardScreen(viewModel: DashboardViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Main Gauge Section
        Box(
            modifier = Modifier
                .height(320.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            RpmSpeedGauge(
                rpm = uiState.telemetry.rpm.toFloat(),
                speed = uiState.telemetry.speed
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Performance Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatGridItem(
                label = "TEMP",
                value = "${uiState.telemetry.temp}°C",
                icon = Icons.Rounded.Thermostat,
                color = if (uiState.telemetry.temp > 100) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            StatGridItem(
                label = "VOLT",
                value = "%.1f".format(uiState.telemetry.volt),
                unit = "V",
                icon = Icons.Rounded.FlashOn,
                color = if (uiState.telemetry.volt < 12.0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Odo Row
        StatGridItem(
            label = "ODOMETER",
            value = "${uiState.telemetry.odo}",
            unit = "KM",
            icon = Icons.Rounded.Route,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Fuel Section
        FuelCard(uiState)

        Spacer(modifier = Modifier.height(24.dp))

        // Body Status
        BodyStatusSection(uiState)

        Spacer(modifier = Modifier.height(24.dp))

        // AI Analyze Section
        AiAssistantCard(viewModel)
    }
}

@Composable
fun FuelCard(uiState: DashboardUiState) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("FUEL ECONOMY", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Black)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("%.1f".format(uiState.averageKmL), fontSize = 24.sp, fontWeight = FontWeight.Black)
                    Text(" km/L", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("EST. RANGE", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Black)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("${uiState.telemetry.dte.toInt()}", fontSize = 24.sp, fontWeight = FontWeight.Black)
                    Text(" km", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        LinearProgressIndicator(
            progress = { (uiState.fuelLevelPercentage / 100f).toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = if (uiState.fuelLevelPercentage < 15) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round
        )
        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("FUEL LEVEL", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text("${uiState.fuelLevelPercentage.toInt()}%", color = MaterialTheme.colorScheme.onSurface, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun BodyStatusSection(uiState: DashboardUiState) {
    Text(
        "BODY STATUS", 
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), 
        fontSize = 12.sp, 
        fontWeight = FontWeight.Black, 
        letterSpacing = 1.sp,
        modifier = Modifier.padding(bottom = 12.dp, start = 4.dp).fillMaxWidth()
    )
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatusTag("AC", uiState.telemetry.ac == 1, Icons.Rounded.AcUnit)
        StatusTag("GEARBOX", uiState.telemetry.gearbox == 1, Icons.Rounded.Settings)
        StatusTag("LIGHTS", uiState.telemetry.lights == 1, Icons.Rounded.Lightbulb)
        StatusTag("DOORS", uiState.telemetry.doors == 0, Icons.Rounded.DoorFront)
    }
}

@Composable
fun StatusTag(label: String, isActive: Boolean, icon: ImageVector) {
    Surface(
        color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else Color.Transparent)
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                icon, 
                contentDescription = null, 
                tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                label, 
                color = if (isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                fontSize = 10.sp, 
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun AiAssistantCard(viewModel: DashboardViewModel) {
    val analysisState by viewModel.analysisState.collectAsState()
    var showActionDialog by remember { mutableStateOf(false) }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("OFFLINE AI ASSISTANT", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.Black)
                ModelSelector(analysisState.localModel) { viewModel.selectLocalModel(it) }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        LocalModelStatusSection(analysisState, viewModel)
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Button(
            onClick = { showActionDialog = true },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(12.dp),
            enabled = analysisState.isModelPresent
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("ANALYZE CAN TRAFFIC", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Black)
            }
        }
    }

    if (showActionDialog) {
        var userActionText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showActionDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("What did you just do?") },
            text = {
                TextField(
                    value = userActionText,
                    onValueChange = { userActionText = it },
                    placeholder = { Text("e.g. Pressed Accelerator") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent)
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.runAnalysis(userActionText)
                    showActionDialog = false
                }) {
                    Text("START ANALYSIS")
                }
            }
        )
    }

    if (analysisState.results.isNotEmpty()) {
        val result = analysisState.results.first()
        var signalName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { viewModel.dismissAnalysis() },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("AI DISCOVERY", color = MaterialTheme.colorScheme.tertiary) },
            text = {
                Column {
                    Text("ID: ${result.id}", fontWeight = FontWeight.Bold)
                    Text("Confidence: ${(result.confidence * 100).toInt()}%")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(result.explanation, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    TextField(
                        value = signalName,
                        onValueChange = { signalName = it },
                        placeholder = { Text("Name this signal (e.g. Gas Pedal)") }
                    )
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.confirmMapping(result, signalName) }, enabled = signalName.isNotEmpty()) {
                    Text("CONFIRM & MAP")
                }
            }
        )
    }
}

@Composable
fun LocalModelStatusSection(state: com.example.mycarstats.ui.dashboard.AnalysisUiState, viewModel: DashboardViewModel) {
    if (!state.isModelPresent) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Model file not found", color = MaterialTheme.colorScheme.error, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            
            if (state.downloadState is DownloadState.Progress) {
                val progress = (state.downloadState as DownloadState.Progress).progress
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(4.dp),
                    color = MaterialTheme.colorScheme.tertiary
                )
            } else {
                var hfToken by remember { mutableStateOf("") }
                
                if (state.downloadState is DownloadState.Error) {
                    Text(
                        text = (state.downloadState as DownloadState.Error).message,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                TextField(
                    value = hfToken,
                    onValueChange = { hfToken = it },
                    placeholder = { Text("HF Token (Optional for gated models)", fontSize = 10.sp) },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(48.dp),
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )

                Button(
                    onClick = { viewModel.downloadCurrentModel(hfToken.ifEmpty { null }) },
                    modifier = Modifier.padding(top = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.1f))
                ) {
                    Text("DOWNLOAD MODEL", color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                }
            }
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Offline Intelligence Ready", color = MaterialTheme.colorScheme.tertiary, fontSize = 10.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun ModelSelector(selectedModel: GemmaModel, onModelSelected: (GemmaModel) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) {
            Text(selectedModel.displayName, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            GemmaModel.entries.forEach { model ->
                DropdownMenuItem(
                    text = { Text(model.displayName) },
                    onClick = { onModelSelected(model); expanded = false }
                )
            }
        }
    }
}

@Composable
fun RpmSpeedGauge(rpm: Float, speed: Int) {
    val animatedRpm by animateFloatAsState(
        targetValue = rpm,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "RpmAnimation"
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(300.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sweepAngle = 270f
            val startAngle = 135f
            val strokeWidth = 14.dp.toPx()
            
            // Background Arc
            drawArc(
                color = primaryColor.copy(alpha = 0.1f),
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // RPM Progress
            drawArc(
                brush = Brush.sweepGradient(
                    0.0f to primaryColor,
                    0.5f to secondaryColor,
                    1.0f to primaryColor
                ),
                startAngle = startAngle,
                sweepAngle = (animatedRpm / 8000f) * sweepAngle,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$speed",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 72.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "km/h",
                color = primaryColor.copy(alpha = 0.6f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "RPM: ${animatedRpm.toInt()}",
                color = if (animatedRpm > 6500) MaterialTheme.colorScheme.error else primaryColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
