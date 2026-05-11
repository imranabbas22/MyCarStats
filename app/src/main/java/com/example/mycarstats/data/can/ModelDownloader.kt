package com.example.mycarstats.data.can

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

sealed class DownloadState {
    object Idle : DownloadState()
    data class Progress(val progress: Float) : DownloadState()
    object Success : DownloadState()
    data class Error(val message: String) : DownloadState()
}

class ModelDownloader(
    private val context: Context
) {
    private val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    private val _downloadState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val downloadState: StateFlow<DownloadState> = _downloadState

    private val modelUrls = mapOf(
        GemmaModel.E2B to "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it.litertlm", 
        GemmaModel.E4B to "https://huggingface.co/litert-community/gemma-4-E4B-it-litert-lm/resolve/main/gemma-4-E4B-it.litertlm",
        GemmaModel.PHI2 to "https://huggingface.co/litert-community/phi-2-it-litert-lm/resolve/main/phi-2-it.litertlm"
    )

    suspend fun downloadModel(model: GemmaModel, hfToken: String? = null) {
        val targetFile = File(context.getExternalFilesDir(null), model.fileName)
        
        // Verification: Skip if exists and has size
        if (targetFile.exists() && targetFile.length() > 1024 * 1024) { // > 1MB sanity check
            Log.d("ModelDownloader", "${model.displayName} already exists. Skipping.")
            _downloadState.value = DownloadState.Success
            return
        }

        val url = modelUrls[model] ?: run {
            _downloadState.value = DownloadState.Error("URL not found for this model")
            return
        }

        // Clean up invalid/corrupted file to prevent DownloadManager from appending "-1" to the filename
        if (targetFile.exists()) {
            targetFile.delete()
        }

        try {
            _downloadState.value = DownloadState.Progress(0f)
            
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle("Downloading ${model.displayName}")
                .setDescription("Preparing LLM for offline analysis")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalFilesDir(context, null, model.fileName)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
            
            // Add HF Token if provided (Crucial for gated models)
            hfToken?.let {
                request.addRequestHeader("Authorization", "Bearer $it")
            }

            val downloadId = downloadManager.enqueue(request)
            monitorDownload(downloadId)
        } catch (e: Exception) {
            Log.e("ModelDownloader", "Download failed to start", e)
            _downloadState.value = DownloadState.Error(e.message ?: "Unknown error")
        }
    }

    private suspend fun monitorDownload(downloadId: Long) {
        var isDownloading = true
        while (isDownloading) {
            val query = DownloadManager.Query().setFilterById(downloadId)
            val cursor = downloadManager.query(query)
            
            if (cursor != null && cursor.moveToFirst()) {
                val statusIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                if (statusIndex != -1) {
                    val status = cursor.getInt(statusIndex)
                    
                    val bytesDownloadedIndex = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                    val totalBytesIndex = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                    
                    if (bytesDownloadedIndex != -1 && totalBytesIndex != -1) {
                        val downloaded = cursor.getLong(bytesDownloadedIndex)
                        val total = cursor.getLong(totalBytesIndex)
                        if (total > 0) {
                            _downloadState.value = DownloadState.Progress(downloaded.toFloat() / total)
                        }
                    }

                    when (status) {
                        DownloadManager.STATUS_SUCCESSFUL -> {
                            _downloadState.value = DownloadState.Success
                            isDownloading = false
                        }
                        DownloadManager.STATUS_FAILED -> {
                            val reasonIndex = cursor.getColumnIndex(DownloadManager.COLUMN_REASON)
                            val reason = if (reasonIndex != -1) cursor.getInt(reasonIndex) else -1
                            val errorMessage = when (reason) {
                                DownloadManager.ERROR_CANNOT_RESUME -> "Cannot resume download"
                                DownloadManager.ERROR_DEVICE_NOT_FOUND -> "External storage not found"
                                DownloadManager.ERROR_FILE_ALREADY_EXISTS -> "File already exists"
                                DownloadManager.ERROR_FILE_ERROR -> "File system error"
                                DownloadManager.ERROR_HTTP_DATA_ERROR -> "HTTP data error (Check Token/URL)"
                                DownloadManager.ERROR_INSUFFICIENT_SPACE -> "Insufficient storage space"
                                DownloadManager.ERROR_TOO_MANY_REDIRECTS -> "Too many redirects"
                                DownloadManager.ERROR_UNHANDLED_HTTP_CODE -> "Unhandled HTTP code (401/403: Token Required?)"
                                else -> "Download failed (Error $reason)"
                            }
                            Log.e("ModelDownloader", "Download ID $downloadId failed with reason: $reason")
                            _downloadState.value = DownloadState.Error(errorMessage)
                            isDownloading = false
                        }
                    }
                }
            } else {
                isDownloading = false
            }
            cursor?.close()
            if (isDownloading) delay(1000)
        }
    }

    fun resetState() {
        _downloadState.value = DownloadState.Idle
    }
}
