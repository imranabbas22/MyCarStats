package com.example.mycarstats

import com.example.mycarstats.data.can.DownloadState
import com.example.mycarstats.data.can.GemmaModel
import com.example.mycarstats.data.repository.VehicleRepository
import com.example.mycarstats.ui.dashboard.DashboardViewModel
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LlmIntegrationTest {

    private val repository = mockk<VehicleRepository>(relaxed = true)
    private val settingsRepository = mockk<com.example.mycarstats.data.repository.SettingsRepository>(relaxed = true)
    private val testDispatcher = StandardTestDispatcher()
    
    private val downloadStateFlow = MutableStateFlow<DownloadState>(DownloadState.Idle)
    private val themeFlow = MutableStateFlow(com.example.mycarstats.ui.theme.AppTheme.CYBER_OCEAN)

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { repository.downloadState } returns downloadStateFlow
        every { repository.telemetry } returns MutableStateFlow(null)
        every { repository.isConnected } returns MutableStateFlow(false)
        every { repository.unknownIds } returns MutableStateFlow(emptySet())
        every { repository.isModelPresent(any()) } returns false
        every { settingsRepository.appTheme } returns themeFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `test download progress updates analysis state`() = runTest {
        val viewModel = DashboardViewModel(repository, settingsRepository)
        
        // Initial state
        assertEquals(DownloadState.Idle, viewModel.analysisState.value.downloadState)
        
        // Simulate progress
        downloadStateFlow.value = DownloadState.Progress(0.5f)
        advanceUntilIdle()
        
        assertEquals(0.5f, (viewModel.analysisState.value.downloadState as DownloadState.Progress).progress)
        
        // Simulate success
        downloadStateFlow.value = DownloadState.Success
        advanceUntilIdle()
        
        assertEquals(DownloadState.Success, viewModel.analysisState.value.downloadState)
        assertEquals(true, viewModel.analysisState.value.isModelPresent)
    }

    @Test
    fun `test model selection change refreshes presence`() = runTest {
        every { repository.isModelPresent(GemmaModel.E4B) } returns true
        
        val viewModel = DashboardViewModel(repository, settingsRepository)
        
        // Change to E4B
        viewModel.selectLocalModel(GemmaModel.E4B)
        advanceUntilIdle()
        
        assertEquals(true, viewModel.analysisState.value.isModelPresent)
    }
}
