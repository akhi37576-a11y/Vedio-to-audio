package com.example.utils

import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class PlayerState(
    val isPlaying: Boolean = false,
    val filePath: String? = null,
    val fileName: String? = null,
    val currentPositionMs: Int = 0,
    val durationMs: Int = 0
)

class AudioPlayer {
    private var mediaPlayer: MediaPlayer? = null
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var job: Job? = null
    private val playerScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    fun play(filePath: String, fileName: String) {
        val file = File(filePath)
        if (!file.exists()) {
            _state.value = PlayerState(isPlaying = false, filePath = null, fileName = null)
            return
        }

        // If playing the same file, toggle play/pause instead
        if (_state.value.filePath == filePath) {
            togglePlayPause()
            return
        }

        stop()

        try {
            val player = MediaPlayer().apply {
                setDataSource(filePath)
                prepare()
                start()
            }
            mediaPlayer = player

            _state.value = PlayerState(
                isPlaying = true,
                filePath = filePath,
                fileName = fileName,
                currentPositionMs = 0,
                durationMs = player.duration
            )

            startProgressTracker()

            player.setOnCompletionListener {
                _state.value = _state.value.copy(isPlaying = false, currentPositionMs = 0)
                stopProgressTracker()
            }
        } catch (e: Exception) {
            Log.e("AudioPlayer", "Error initializing MediaPlayer: ${e.message}", e)
        }
    }

    fun togglePlayPause() {
        val player = mediaPlayer ?: return
        if (player.isPlaying) {
            player.pause()
            _state.value = _state.value.copy(isPlaying = false)
            stopProgressTracker()
        } else {
            player.start()
            _state.value = _state.value.copy(isPlaying = true)
            startProgressTracker()
        }
    }

    fun seekTo(positionMs: Int) {
        val player = mediaPlayer ?: return
        player.seekTo(positionMs)
        _state.value = _state.value.copy(currentPositionMs = positionMs)
    }

    fun stop() {
        stopProgressTracker()
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (e: Exception) {
            Log.e("AudioPlayer", "Error releasing MediaPlayer: ${e.message}")
        }
        mediaPlayer = null
        _state.value = PlayerState()
    }

    private fun startProgressTracker() {
        job?.cancel()
        job = playerScope.launch {
            while (isActive) {
                delay(250) // Update 4 times a second
                val player = mediaPlayer
                if (player != null && player.isPlaying) {
                    _state.value = _state.value.copy(
                        currentPositionMs = player.currentPosition,
                        durationMs = player.duration
                    )
                }
            }
        }
    }

    private fun stopProgressTracker() {
        job?.cancel()
        job = null
    }

    fun release() {
        stop()
        playerScope.cancel()
    }
}
