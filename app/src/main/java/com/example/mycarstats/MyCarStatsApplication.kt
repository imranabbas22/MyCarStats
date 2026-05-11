package com.example.mycarstats

import android.app.Application
import com.example.mycarstats.di.AppContainer

class MyCarStatsApplication : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
