package com.example

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AudioDownload
import com.example.data.AudioRepository
import com.example.utils.AudioExtractorEngine
import com.example.utils.AudioPlayer
import com.example.utils.DownloadState
import com.example.utils.PlayerState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: AudioRepository
    private val audioPlayer = AudioPlayer()

    private val _urlInput = MutableStateFlow("")
    val urlInput: StateFlow<String> = _urlInput.asStateFlow()

    private val _downloadState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val downloadState: StateFlow<DownloadState> = _downloadState.asStateFlow()

    init {
        val db = AppDatabase.getDatabase(application)
        repository = AudioRepository(db.audioDownloadDao())
    }

    val downloadsList: StateFlow<List<AudioDownload>> = repository.allDownloads
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val playerState: StateFlow<PlayerState> = audioPlayer.state

    fun onUrlInputChanged(newUrl: String) {
        _urlInput.value = newUrl
    }

    fun startExtraction() {
        val url = _urlInput.value.trim()
        if (url.isEmpty()) {
            _downloadState.value = DownloadState.Error("Please enter or paste a valid video URL first.")
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            // Check if we already have this exact URL downloaded to avoid waste
            val existing = repository.getByUrl(url)
            if (existing != null && File(existing.filePath).exists()) {
                _downloadState.value = DownloadState.Error("This video audio has already been downloaded: ${existing.fileName}")
                return@launch
            }

            AudioExtractorEngine.downloadAndExtractAudio(url, getApplication()) { state ->
                _downloadState.value = state
                if (state is DownloadState.Success) {
                    viewModelScope.launch(Dispatchers.IO) {
                        try {
                            val entity = AudioDownload(
                                fileName = state.fileName,
                                filePath = state.filePath,
                                originalUrl = url,
                                fileSize = state.fileSize,
                                durationMs = state.durationMs
                            )
                            repository.insert(entity)
                            _urlInput.value = "" // clear input immediately limit success loops
                        } catch (e: Exception) {
                            Log.e("MainViewModel", "Failed to save to database: ${e.message}")
                        }
                    }
                }
            }
        }
    }

    fun deleteDownload(id: Int, filePath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            // If deleting the active playing track, stop playback first
            playerState.value.filePath?.let { activePath ->
                if (activePath == filePath) {
                    audioPlayer.stop()
                }
            }

            try {
                val file = File(filePath)
                if (file.exists()) {
                    file.delete()
                }
            } catch (e: Exception) {
                Log.e("MainViewModel", "Failed file delete logic: ${e.message}")
            }
            repository.delete(id)
        }
    }

    fun playAudio(filePath: String, fileName: String) {
        audioPlayer.play(filePath, fileName)
    }

    fun togglePlayPause() {
        audioPlayer.togglePlayPause()
    }

    fun seekAudio(positionMs: Int) {
        audioPlayer.seekTo(positionMs)
    }

    fun resetDownloadState() {
        _downloadState.value = DownloadState.Idle
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
    }
}
