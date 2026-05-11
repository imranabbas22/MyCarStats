package com.example.mycarstats.data.can

import android.content.Context
import android.util.Log
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.google.mediapipe.tasks.genai.llminference.ProgressListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

enum class GemmaModel(val fileName: String, val displayName: String) {
    E2B("gemma-4-e2b.litertlm", "Gemma 4 E2B IT"),
    E4B("gemma-4-e4b.litertlm", "Gemma 4 E4B IT"),
    PHI2("phi-2.litertlm", "Phi-2 Reasoning")
}

enum class AiBackend {
    GPU, CPU
}

class LocalModelManager(private val context: Context) {
    private var llmInference: LlmInference? = null
    private var currentModel: GemmaModel? = null
    private var currentBackend: AiBackend? = null
    private val initMutex = Mutex()

    fun isModelPresent(model: GemmaModel): Boolean {
        val file = File(context.getExternalFilesDir(null), model.fileName)
        return file.exists() && file.length() > 50 * 1024 * 1024 // 50MB minimum for LiteRT models
    }

    private suspend fun initializeLlm(model: GemmaModel, preferredBackend: AiBackend) = initMutex.withLock {
        if (llmInference != null && currentModel == model && currentBackend == preferredBackend) return@withLock
        
        if (!isModelPresent(model)) {
            Log.e("LocalModelManager", "Model file missing: ${model.fileName}")
            return@withLock
        }

        try {
            llmInference?.close()
        } catch (e: Exception) {
            Log.w("LocalModelManager", "Error closing old inference: ${e.message}")
        }

        val modelPath = File(context.getExternalFilesDir(null), model.fileName).absolutePath
        
        try {
            // Attempt 1: Preferred Backend
            llmInference = createInference(modelPath, preferredBackend)
            currentModel = model
            currentBackend = preferredBackend
            Log.d("LocalModelManager", "Model initialized with preferred $preferredBackend")
        } catch (e: Exception) {
            Log.e("LocalModelManager", "Primary initialization failed for $preferredBackend: ${e.message}")
            
            // Attempt 2: Fallback to CPU if GPU failed
            if (preferredBackend == AiBackend.GPU) {
                Log.w("LocalModelManager", "Falling back to CPU due to GPU error...")
                try {
                    llmInference = createInference(modelPath, AiBackend.CPU)
                    currentModel = model
                    currentBackend = AiBackend.CPU
                    Log.i("LocalModelManager", "Fallback initialization successful (CPU)")
                } catch (fallbackEx: Exception) {
                    Log.e("LocalModelManager", "Double failure: CPU fallback also failed: ${fallbackEx.message}")
                    llmInference = null
                    throw fallbackEx
                }
            } else {
                llmInference = null
                throw e
            }
        }
    }

    private fun createInference(modelPath: String, backendType: AiBackend): LlmInference {
        val backend = when (backendType) {
            AiBackend.GPU -> LlmInference.Backend.GPU
            AiBackend.CPU -> LlmInference.Backend.CPU
        }

        val options = LlmInference.LlmInferenceOptions.builder()
            .setModelPath(modelPath)
            .setMaxTokens(4096)
            .setPreferredBackend(backend)
            .build()
        
        return LlmInference.createFromOptions(context, options)
    }

    fun chatWithContext(
        chatHistory: List<ChatMessage>,
        latestPrompt: String,
        contextSnapshot: String,
        model: GemmaModel,
        preferredBackend: AiBackend
    ): Flow<String> = callbackFlow {
        withContext(Dispatchers.IO) {
            try {
                initializeLlm(model, preferredBackend)
            } catch (e: Exception) {
                trySend("Error: Initialization failed for $preferredBackend - ${e.message}")
                close()
                return@withContext
            }
        }
        
        val inference = llmInference
        if (inference == null) {
            trySend("Error: Model not initialized. Check storage permissions and model presence.")
            close()
            return@callbackFlow
        }

        val prompt = buildMechanicalPrompt(chatHistory, latestPrompt, contextSnapshot)
        Log.d("LocalModelManager", "Sending prompt (${prompt.length} chars)")

        try {
            var isStopped = false
            inference.generateResponseAsync(prompt, object : ProgressListener<String> {
                override fun run(partialResult: String?, done: Boolean) {
                    if (isStopped) return
                    
                    val chunk = partialResult ?: ""
                    
                    // Gemma/Phi-2 sometimes leak special control tokens into the output stream
                    // We need to filter these to prevent loops and UI clutter
                    val specialTokens = listOf("<eos>", "<end_of_turn>", "<start_of_turn>", "<turn|>", "<tool_call|>", "<|tool_response>", "_output>")
                    
                    var cleanedChunk = chunk
                    for (token in specialTokens) {
                        if (cleanedChunk.contains(token)) {
                            // If we hit a stop token, truncate and signal stop
                            if (token == "<eos>" || token == "<end_of_turn>") {
                                cleanedChunk = cleanedChunk.substringBefore(token)
                                isStopped = true
                            } else {
                                cleanedChunk = cleanedChunk.replace(token, "")
                            }
                        }
                    }

                    if (cleanedChunk.isNotEmpty()) {
                        trySend(cleanedChunk)
                    }
                    
                    if (done || isStopped) {
                        Log.d("LocalModelManager", "Inference complete (Stopped: $isStopped)")
                        close()
                    }
                }
            })
        } catch (e: Exception) {
            Log.e("LocalModelManager", "Inference execution error", e)
            trySend("Error: ${e.message}")
            close()
        }
        
        awaitClose { 
            Log.d("LocalModelManager", "Chat flow closed")
            // Note: MediaPipe GenAI doesn't support cancelling a specific request yet,
            // but closing the flow prevents further trySend calls.
        }
    }

    private fun buildMechanicalPrompt(history: List<ChatMessage>, prompt: String, context: String): String {
        // Streamlined prompt for faster token generation and lower latency
        val historyContext = history.takeLast(5).joinToString("\n") { 
            if (it.sender == MessageSender.USER) "U: ${it.text}" else "A: ${it.text}" 
        }

        return """
            <start_of_turn>user
            Role: Nissan Tiida CAN Assistant.
            Data (5 FPS/5s): $context
            History: $historyContext
            Task: Answer question. Identify signals as JSON: {"id": "0xXXX", "byte": X}.
            Q: $prompt
            <end_of_turn>
            <start_of_turn>model
        """.trimIndent()
    }

    suspend fun performLocalAnalysis(userAction: String, logSnapshot: String, model: GemmaModel, preferredBackend: AiBackend): String = withContext(Dispatchers.IO) {
        try {
            initializeLlm(model, preferredBackend)
            val prompt = """
                <start_of_turn>user
                Analyze the following CAN log for correlation with the user action.
                Action: $userAction
                Log: $logSnapshot
                Return the ID and Byte index if found.
                <end_of_turn>
                <start_of_turn>model
            """.trimIndent()
            
            val rawResponse = llmInference?.generateResponse(prompt) ?: "Error: Inference failed"
            
            // Sanitize
            rawResponse.replace("<eos>", "")
                .replace("<end_of_turn>", "")
                .replace("_output>", "")
                .trim()
        } catch (e: Exception) {
            "Error: ${e.message}"
        }
    }
}
