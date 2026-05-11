package com.example.mycarstats.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mycarstats.data.can.AiBackend
import com.example.mycarstats.data.can.AnalysisResult
import com.example.mycarstats.data.can.ChatMessage
import com.example.mycarstats.data.can.GemmaModel
import com.example.mycarstats.data.can.MessageSender
import com.example.mycarstats.data.repository.VehicleRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isTyping: Boolean = false,
    val useLocal: Boolean = true,
    val localModel: GemmaModel = GemmaModel.E2B,
    val preferredBackend: AiBackend = AiBackend.GPU
)

class ChatViewModel(
    private val repository: VehicleRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    fun sendMessage(text: String) {
        val userMsg = ChatMessage(text = text, sender = MessageSender.USER)
        _uiState.update { it.copy(messages = it.messages + userMsg, isTyping = true) }

        viewModelScope.launch {
            try {
                // Add a placeholder for the AI response
                val aiPlaceholder = ChatMessage(text = "", sender = MessageSender.GEMMA)
                _uiState.update { it.copy(messages = it.messages + aiPlaceholder) }

                repository.chatWithGemma(
                    history = _uiState.value.messages.dropLast(1),
                    prompt = text,
                    localModel = _uiState.value.localModel,
                    preferredBackend = _uiState.value.preferredBackend
                )
                    .onCompletion { 
                        _uiState.update { it.copy(isTyping = false) }
                        // Final pass to extract suggestion from the complete text
                        _uiState.update { state ->
                            val updatedMessages = state.messages.toMutableList()
                            val lastIndex = updatedMessages.lastIndex
                            if (lastIndex >= 0 && updatedMessages[lastIndex].sender == MessageSender.GEMMA) {
                                val fullText = updatedMessages[lastIndex].text
                                val suggestion = extractSuggestion(fullText)
                                updatedMessages[lastIndex] = updatedMessages[lastIndex].copy(
                                    text = fullText.replace(Regex("\\{.*\\}"), "").trim(),
                                    suggestion = suggestion
                                )
                            }
                            state.copy(messages = updatedMessages)
                        }
                    }
                    .collect { chunk ->
                        _uiState.update { state ->
                            val updatedMessages = state.messages.toMutableList()
                            val lastIndex = updatedMessages.lastIndex
                            if (lastIndex >= 0 && updatedMessages[lastIndex].sender == MessageSender.GEMMA) {
                                // Accumulate the response
                                updatedMessages[lastIndex] = updatedMessages[lastIndex].copy(
                                    text = updatedMessages[lastIndex].text + chunk
                                )
                            }
                            state.copy(messages = updatedMessages)
                        }
                    }
            } catch (e: Exception) {
                val errorMsg = ChatMessage(text = "Error: ${e.message}", sender = MessageSender.GEMMA)
                _uiState.update { it.copy(messages = it.messages + errorMsg, isTyping = false) }
            }
        }
    }

    private fun extractSuggestion(text: String): AnalysisResult? {
        try {
            val match = Regex("\\{.*\\}").find(text.replace("\n", ""))?.value ?: return null
            val idStr = Regex("\"id\"\\s*:\\s*\"(.*?)\"").find(match)?.groupValues?.get(1) ?: return null
            val byteStr = Regex("\"byte\"\\s*:\\s*(\\d+)").find(match)?.groupValues?.get(1) ?: return null
            
            return AnalysisResult(
                id = idStr,
                byte_index = listOf(byteStr.toInt()),
                confidence = 0.9,
                explanation = "Suggestion from chat"
            )
        } catch (e: Exception) {
            return null
        }
    }

    fun applySuggestion(suggestion: AnalysisResult) {
        val id = try { 
            suggestion.id.substringAfter("0x").toInt(16) 
        } catch (e: Exception) { 
            0 
        }
        if (id != 0) {
            repository.addSignalMapping(id, com.example.mycarstats.data.can.SignalMapping(name = "Discovered Signal", bytes = suggestion.byte_index))
        }
    }

    fun toggleLocalAi(enabled: Boolean) {
        _uiState.update { it.copy(useLocal = enabled) }
    }

    fun selectLocalModel(model: GemmaModel) {
        _uiState.update { it.copy(localModel = model) }
    }

    fun selectBackend(backend: AiBackend) {
        _uiState.update { it.copy(preferredBackend = backend) }
    }
    
    fun clearChat() {
        _uiState.update { it.copy(messages = emptyList()) }
    }
}
