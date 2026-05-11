package com.example.mycarstats.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed class Dest {
    @Serializable
    data object Dashboard : Dest()
    
    @Serializable
    data object Telemetry : Dest()

    @Serializable
    data object Diagnostic : Dest()

    @Serializable
    data object Chat : Dest()
}
