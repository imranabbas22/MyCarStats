package com.example.mycarstats.data.can

import java.util.UUID

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: MessageSender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val suggestion: AnalysisResult? = null
)

enum class MessageSender {
    USER, GEMMA, SYSTEM
}
