package com.example.mycarstats.di

import android.content.Context
import com.example.mycarstats.data.can.CalibrationStore
import com.example.mycarstats.data.can.GeminiAnalyst
import com.example.mycarstats.data.can.JsonLogger
import com.example.mycarstats.data.can.LocalModelManager
import com.example.mycarstats.data.can.ModelDownloader
import com.example.mycarstats.data.repository.VehicleRepository
import com.example.mycarstats.data.repository.VehicleRepositoryImpl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient

class AppContainer(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val okHttpClient = OkHttpClient()
    private val jsonLogger = JsonLogger(context)
    private val calibrationStore = CalibrationStore(context)
    private val localModelManager = LocalModelManager(context)
    private val modelDownloader = ModelDownloader(context)
    
    // API Key should be stored securely, using placeholder for now
    private val geminiAnalyst = GeminiAnalyst("YOUR_API_KEY")

    val settingsRepository: com.example.mycarstats.data.repository.SettingsRepository by lazy {
        com.example.mycarstats.data.repository.SettingsRepository(context)
    }

    val vehicleRepository: VehicleRepository by lazy {
        VehicleRepositoryImpl(okHttpClient, scope, jsonLogger, geminiAnalyst, localModelManager, modelDownloader, calibrationStore)
    }
}
