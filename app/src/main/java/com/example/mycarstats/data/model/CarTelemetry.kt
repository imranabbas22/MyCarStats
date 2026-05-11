package com.example.mycarstats.data.model

import kotlinx.serialization.Serializable

@Serializable
data class CarTelemetry(
    val rpm: Double = 0.0,
    val temp: Int = 0,
    val odo: Long = 0L,
    val volt: Double = 0.0,
    val dte: Double = 0.0,
    val brake: Double = 0.0,
    val gear: Int = 0,
    val gearbox: Int = 0,
    val ac: Int = 0,
    val doors: Int = 0,
    val ind: Int = 0,
    val lights: Int = 0,
    val maf: Double = 0.0,
    val stft: Double = 0.0,
    val speed: Int = 0,
    val customSignals: Map<String, Double> = emptyMap(),
    val debug: String = ""
)
