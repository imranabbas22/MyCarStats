package com.example.mycarstats

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.mycarstats.ui.chat.ChatScreen
import com.example.mycarstats.ui.chat.ChatViewModel
import com.example.mycarstats.ui.dashboard.DashboardScreen
import com.example.mycarstats.ui.dashboard.DashboardViewModel
import com.example.mycarstats.ui.diagnostic.DiagnosticScreen
import com.example.mycarstats.ui.diagnostic.DiagnosticViewModel
import com.example.mycarstats.ui.navigation.Dest
import com.example.mycarstats.ui.telemetry.TelemetryScreen
import com.example.mycarstats.ui.theme.AppTheme
import com.example.mycarstats.ui.theme.MyCarStatsTheme

class MainActivity : ComponentActivity() {
    
    private val viewModel: DashboardViewModel by viewModels {
        val container = (application as MyCarStatsApplication).container
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DashboardViewModel(container.vehicleRepository, container.settingsRepository) as T
            }
        }
    }

    private val diagnosticViewModel: DiagnosticViewModel by viewModels {
        val container = (application as MyCarStatsApplication).container
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DiagnosticViewModel(container.vehicleRepository) as T
            }
        }
    }

    private val chatViewModel: ChatViewModel by viewModels {
        val container = (application as MyCarStatsApplication).container
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ChatViewModel(container.vehicleRepository) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsState()
            MyCarStatsTheme(appTheme = uiState.appTheme) {
                MainContent(
                    viewModel = viewModel, 
                    diagnosticViewModel = diagnosticViewModel,
                    chatViewModel = chatViewModel
                )
            }
        }
    }
}

@Composable
fun MainContent(
    viewModel: DashboardViewModel, 
    diagnosticViewModel: DiagnosticViewModel,
    chatViewModel: ChatViewModel
) {
    var currentDest by remember { mutableStateOf<Dest>(Dest.Dashboard) }
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        modifier = Modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
                HeaderSection(
                    isConnected = uiState.isConnected,
                    currentTheme = uiState.appTheme,
                    onThemeChange = { viewModel.onThemeChanged(it) }
                )
                TabRow(
                    selectedTabIndex = when(currentDest) {
                        is Dest.Dashboard -> 0
                        is Dest.Telemetry -> 1
                        is Dest.Diagnostic -> 2
                        is Dest.Chat -> 3
                        else -> 0
                    },
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.primary,
                    indicator = { tabPositions ->
                        val index = when(currentDest) {
                            is Dest.Dashboard -> 0
                            is Dest.Telemetry -> 1
                            is Dest.Diagnostic -> 2
                            is Dest.Chat -> 3
                            else -> 0
                        }
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[index]),
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    divider = { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)) }
                ) {
                    Tab(
                        selected = currentDest is Dest.Dashboard,
                        onClick = { currentDest = Dest.Dashboard },
                        text = { Text("DASHBOARD", fontWeight = FontWeight.Bold, fontSize = 10.sp) },
                        icon = { Icon(Icons.Rounded.Dashboard, contentDescription = null, modifier = Modifier.size(20.dp)) },
                        selectedContentColor = MaterialTheme.colorScheme.primary,
                        unselectedContentColor = Color.Gray
                    )
                    Tab(
                        selected = currentDest is Dest.Telemetry,
                        onClick = { currentDest = Dest.Telemetry },
                        text = { Text("TELEMETRY", fontWeight = FontWeight.Bold, fontSize = 10.sp) },
                        icon = { Icon(Icons.Rounded.SettingsInputComponent, contentDescription = null, modifier = Modifier.size(20.dp)) },
                        selectedContentColor = MaterialTheme.colorScheme.primary,
                        unselectedContentColor = Color.Gray
                    )
                    Tab(
                        selected = currentDest is Dest.Diagnostic,
                        onClick = { currentDest = Dest.Diagnostic },
                        text = { Text("DIAGNOSTIC", fontWeight = FontWeight.Bold, fontSize = 10.sp) },
                        icon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                        selectedContentColor = MaterialTheme.colorScheme.secondary,
                        unselectedContentColor = Color.Gray
                    )
                    Tab(
                        selected = currentDest is Dest.Chat,
                        onClick = { currentDest = Dest.Chat },
                        text = { Text("CHAT", fontWeight = FontWeight.Bold, fontSize = 10.sp) },
                        icon = { Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(20.dp)) },
                        selectedContentColor = MaterialTheme.colorScheme.primary,
                        unselectedContentColor = Color.Gray
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            val analysisState by viewModel.analysisState.collectAsState()
            AnimatedContent(
                targetState = currentDest,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally { it } + fadeIn()).togetherWith(slideOutHorizontally { -it } + fadeOut())
                    } else {
                        (slideInHorizontally { -it } + fadeIn()).togetherWith(slideOutHorizontally { it } + fadeOut())
                    }.using(SizeTransform(clip = false))
                },
                label = "ScreenTransition"
            ) { dest ->
                when (dest) {
                    is Dest.Dashboard -> DashboardScreen(viewModel = viewModel)
                    is Dest.Telemetry -> TelemetryScreen(viewModel = viewModel)
                    is Dest.Diagnostic -> DiagnosticScreen(
                        viewModel = diagnosticViewModel, 
                        localModel = analysisState.localModel,
                        onAskAi = { promptText: String -> 
                            chatViewModel.sendMessage(promptText)
                            currentDest = Dest.Chat
                        }
                    )
                    is Dest.Chat -> ChatScreen(viewModel = chatViewModel)
                    else -> { /* Handle other destinations */ }
                }
            }
        }
    }
}

// Extension to compare destinations for animation direction
private operator fun Dest.compareTo(other: Dest): Int {
    fun Dest.rank() = when(this) {
        is Dest.Dashboard -> 0
        is Dest.Telemetry -> 1
        is Dest.Diagnostic -> 2
        else -> 3
    }
    return this.rank() - other.rank()
}

@Composable
fun HeaderSection(
    isConnected: Boolean,
    currentTheme: AppTheme,
    onThemeChange: (AppTheme) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "MY CAR STATS",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.width(12.dp))
            // Theme Switcher Icon
            Icon(
                imageVector = when(currentTheme) {
                    AppTheme.CYBER_OCEAN -> Icons.Rounded.WaterDrop
                    AppTheme.STEALTH_MODE -> Icons.Rounded.DarkMode
                    AppTheme.TRACK_MODE -> Icons.Rounded.LightMode
                },
                contentDescription = "Switch Theme",
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .clickable {
                        val nextTheme = when (currentTheme) {
                            AppTheme.CYBER_OCEAN -> AppTheme.STEALTH_MODE
                            AppTheme.STEALTH_MODE -> AppTheme.TRACK_MODE
                            AppTheme.TRACK_MODE -> AppTheme.CYBER_OCEAN
                        }
                        onThemeChange(nextTheme)
                    }
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            val statusColor = if (isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            val infiniteTransition = rememberInfiniteTransition(label = "StatusTransition")
            val alpha by if (!isConnected) {
                infiniteTransition.animateFloat(
                    initialValue = 0.4f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1000, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "PulseAlpha"
                )
            } else {
                remember { mutableStateOf(1f) }
            }

            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(statusColor.copy(alpha = alpha), MaterialTheme.shapes.extraSmall)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isConnected) "CONNECTED" else "DISCONNECTED",
                color = statusColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
