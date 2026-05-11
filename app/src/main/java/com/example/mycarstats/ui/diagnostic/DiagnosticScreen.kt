package com.example.mycarstats.ui.diagnostic

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mycarstats.data.can.SignalMapping
import com.example.mycarstats.data.can.DecodeMode
import com.example.mycarstats.data.can.CanFrame
import com.example.mycarstats.ui.components.GlassCard

@Composable
fun DiagnosticScreen(
    viewModel: DiagnosticViewModel, 
    localModel: com.example.mycarstats.data.can.GemmaModel,
    onAskAi: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp)) {
        Text(
            text = "CAN BUS INTERROGATOR",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 2.sp,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(uiState.frames) { frame ->
                CanFrameRow(
                    frame = frame,
                    onCalibrate = { id, bytes -> viewModel.onStartCalibration(id, bytes) },
                    onAskAi = onAskAi
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
    
    if (uiState.calibrationTarget != null) {
        CalibrationScanner(
            id = uiState.calibrationTarget!!.first,
            mapping = uiState.calibrationTarget!!.second,
            previewValue = uiState.calibrationPreview,
            onUpdate = { viewModel.onUpdateCalibration(it) },
            onConfirm = { viewModel.onConfirmAudit() },
            onDismiss = { viewModel.onDismissCalibration() },
            onDelete = { viewModel.onDeleteCalibration(uiState.calibrationTarget!!.first, uiState.calibrationTarget!!.second.name) }
        )
    }
}

@Composable
fun CanFrameRow(
    frame: FrameState, 
    onCalibrate: (Int, List<Int>) -> Unit,
    onAskAi: (String) -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "ID: 0x${frame.id.toString(16).uppercase()}",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = { 
                        val dataStr = frame.bytes.joinToString(",") { "%02X".format(it.value) }
                        onAskAi("ID 0x${frame.id.toString(16).uppercase()} with data [$dataStr] just shifted. What is this signal?") 
                    },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "Ask AI", tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                }
            }
            
            IconButton(
                onClick = { onCalibrate(frame.id, frame.bytes.mapIndexed { i, _ -> i }) }, 
                modifier = Modifier.size(24.dp)
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = "Calibrate", tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
            }
        }
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            frame.bytes.forEachIndexed { index, byteStatus ->
                ByteBox(
                    status = byteStatus, 
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onCalibrate(frame.id, listOf(index)) }
                )
            }
        }
    }
}

@Composable
fun ByteBox(status: ByteStatus, modifier: Modifier = Modifier) {
    val backgroundColor = when {
        status.isKnown -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.8f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }
    
    val borderColor = if (status.isKnown) MaterialTheme.colorScheme.tertiary else Color.Transparent

    Box(
        modifier = modifier
            .aspectRatio(0.8f)
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.height(12.dp)) {
                when (status.trend) {
                    Trend.UP -> Icon(Icons.Rounded.ArrowDropUp, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                    Trend.DOWN -> Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    else -> {}
                }
            }
            Text(
                text = "%02X".format(status.value),
                color = if (status.isKnown) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black
            )
            if (status.signalName != null) {
                Text(
                    text = status.signalName,
                    color = MaterialTheme.colorScheme.onTertiary,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalibrationScanner(
    id: Int,
    mapping: SignalMapping,
    previewValue: Float,
    onUpdate: (SignalMapping) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var factorText by remember(mapping.name) { mutableStateOf(mapping.factor.toString()) }
    var offsetText by remember(mapping.name) { mutableStateOf(mapping.offset.toString()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DECODE: 0x${id.toString(16).uppercase()}",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    letterSpacing = 1.sp
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = if (previewValue % 1.0f == 0.0f) previewValue.toInt().toString() else "%.2f".format(previewValue),
                color = MaterialTheme.colorScheme.tertiary,
                fontSize = 64.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace
            )
            Text("LIVE PREVIEW", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            
            Spacer(modifier = Modifier.height(32.dp))

            // Signal Name
            TextField(
                value = mapping.name,
                onValueChange = { onUpdate(mapping.copy(name = it)) },
                label = { Text("Signal Name") },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("e.g. Steering Angle") }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Decode Mode Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("BIT-LEVEL DECODING", fontWeight = FontWeight.Black, fontSize = 12.sp)
                    Text("Select individual bits for precise extraction", fontSize = 10.sp, color = Color.Gray)
                }
                Switch(
                    checked = mapping.mode == DecodeMode.BIT_RANGE,
                    onCheckedChange = { 
                        onUpdate(mapping.copy(mode = if (it) DecodeMode.BIT_RANGE else DecodeMode.BYTE_INDEX))
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (mapping.mode == DecodeMode.BIT_RANGE) {
                BitGridSelector(
                    bitStart = mapping.bitStart,
                    bitLength = mapping.bitLength,
                    onRangeChange = { start, len -> 
                        onUpdate(mapping.copy(bitStart = start, bitLength = len))
                    }
                )
            } else {
                ByteSelector(
                    selectedBytes = mapping.bytes,
                    onBytesChange = { onUpdate(mapping.copy(bytes = it)) }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Endianness & Sign
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("ENDIANNESS", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = mapping.isBigEndian, onClick = { onUpdate(mapping.copy(isBigEndian = true)) })
                        Text("BE", fontSize = 12.sp)
                        RadioButton(selected = !mapping.isBigEndian, onClick = { onUpdate(mapping.copy(isBigEndian = false)) })
                        Text("LE", fontSize = 12.sp)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("VALUE TYPE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = mapping.isSigned, onClick = { onUpdate(mapping.copy(isSigned = true)) })
                        Text("Signed", fontSize = 12.sp)
                        RadioButton(selected = !mapping.isSigned, onClick = { onUpdate(mapping.copy(isSigned = false)) })
                        Text("Unsign", fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TextField(
                    value = factorText,
                    onValueChange = { 
                        factorText = it
                        it.toFloatOrNull()?.let { f -> onUpdate(mapping.copy(factor = f)) }
                    },
                    label = { Text("Factor") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                TextField(
                    value = offsetText,
                    onValueChange = { 
                        offsetText = it
                        it.toFloatOrNull()?.let { o -> onUpdate(mapping.copy(offset = o)) }
                    },
                    label = { Text("Offset") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Button(
                onClick = onConfirm,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("SAVE TO TELEMETRY", fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun ByteSelector(selectedBytes: List<Int>, onBytesChange: (List<Int>) -> Unit) {
    Column {
        Text("SELECT BYTES", fontWeight = FontWeight.Black, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            (0..7).forEach { i ->
                val isSelected = selectedBytes.contains(i)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                        .clickable {
                            val newList = if (isSelected) selectedBytes - i else selectedBytes + i
                            onBytesChange(newList.sorted())
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = i.toString(),
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun BitGridSelector(bitStart: Int, bitLength: Int, onRangeChange: (Int, Int) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("BIT SELECTION", fontWeight = FontWeight.Black, fontSize = 12.sp)
            Text("Start: $bitStart, Len: $bitLength", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(modifier = Modifier.height(8.dp))
        
        // 8x8 Grid
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            (0..7).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    (0..7).forEach { col ->
                        val bitIndex = row * 8 + col
                        val isInRange = bitIndex >= bitStart && bitIndex < (bitStart + bitLength)
                        
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (isInRange) MaterialTheme.colorScheme.primary 
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                )
                                .clickable {
                                    // Simple logic: tap a bit to set it as start, or expand range
                                    if (bitIndex < bitStart) {
                                        onRangeChange(bitIndex, bitLength + (bitStart - bitIndex))
                                    } else if (bitIndex >= bitStart + bitLength) {
                                        onRangeChange(bitStart, bitIndex - bitStart + 1)
                                    } else {
                                        // Tapping inside range resets to single bit at start
                                        onRangeChange(bitIndex, 1)
                                    }
                                }
                        )
                    }
                }
            }
        }
    }
}
