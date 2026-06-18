package com.example.utils

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.os.Environment
import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.util.UUID

sealed class DownloadState {
    object Idle : DownloadState()
    object Validating : DownloadState()
    data class Downloading(val progress: Float, val downloadedBytes: Long, val totalBytes: Long) : DownloadState()
    object Extracting : DownloadState()
    data class Success(val filePath: String, val fileName: String, val fileSize: Long, val durationMs: Long) : DownloadState()
    data class Error(val error: String) : DownloadState()
}

object AudioExtractorEngine {
    private const val TAG = "AudioExtractorEngine"
    private val client = OkHttpClient.Builder().build()

    suspend fun downloadAndExtractAudio(
        url: String,
        context: Context,
        onProgress: (DownloadState) -> Unit
    ) {
        onProgress(DownloadState.Validating)

        // Basic validation
        if (url.isBlank() || (!url.startsWith("http://") && !url.startsWith("https://"))) {
            onProgress(DownloadState.Error("Invalid URL format. Please paste a valid web link starting with http:// or https://"))
            return
        }

        val cacheDir = context.cacheDir
        val tempVideoFile = File(cacheDir, "temp_video_${UUID.randomUUID()}.tmp")
        
        try {
            // Build the download request with typical web headers to prevent 403 blocks
            val request = Request.Builder()
                .url(url)
                .addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/123.0.0.0 Safari/537.36")
                .addHeader("Accept", "*/*")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    onProgress(DownloadState.Error("Server returned error code: ${response.code}"))
                    return
                }

                val body = response.body
                if (body == null) {
                    onProgress(DownloadState.Error("Empty server response wrapper"))
                    return
                }

                val totalBytes = body.contentLength()
                val inputStream = body.byteStream()
                val outputStream = FileOutputStream(tempVideoFile)

                val buffer = ByteArray(128 * 1024) // 128KB buffer chunks
                var bytesRead: Int
                var totalDownloaded: Long = 0

                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                    outputStream.write(buffer, 0, bytesRead)
                    totalDownloaded += bytesRead
                    if (totalBytes > 0) {
                        val progress = totalDownloaded.toFloat() / totalBytes
                        onProgress(DownloadState.Downloading(progress, totalDownloaded, totalBytes))
                    } else {
                        // Unknown length
                        onProgress(DownloadState.Downloading(-1f, totalDownloaded, 0L))
                    }
                }

                outputStream.flush()
                outputStream.close()
                inputStream.close()
            }

            // Successfully downloaded, now extract
            onProgress(DownloadState.Extracting)

            // Auto-detect file content type
            val isDirectAudio = url.lowercase().run {
                contains(".mp3") || contains(".m4a") || contains(".aac") || contains(".wav") || contains(".ogg")
            }

            // Resolve name of the file
            val originalUriName = url.substringAfterLast("/").substringBefore("?")
            val pureName = if (originalUriName.isNotBlank() && originalUriName.length > 3) {
                originalUriName.substringBeforeLast(".")
            } else {
                "extracted_audio_${System.currentTimeMillis()}"
            }

            val downloadsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
            val finalAudioFile = File(downloadsDir, "$pureName.m4a")

            var extractionSuccessful = false

            if (isDirectAudio) {
                // If it is already a direct audio file, copy directly!
                try {
                    tempVideoFile.copyTo(finalAudioFile, overwrite = true)
                    extractionSuccessful = true
                } catch (e: Exception) {
                    Log.e(TAG, "Failed direct copy: ${e.message}")
                }
            } else {
                // Try video-to-audio separation utilizing MediaExtractor + MediaMuxer
                extractionSuccessful = extractAudioNatively(tempVideoFile.absolutePath, finalAudioFile.absolutePath)

                if (!extractionSuccessful) {
                    Log.w(TAG, "Native extraction failed. Attempting direct raw format copy fallback.")
                    // Fallback copy: maybe the video is actually just a stream we can play as is
                    try {
                        tempVideoFile.copyTo(finalAudioFile, overwrite = true)
                        extractionSuccessful = true
                    } catch (e: Exception) {
                        Log.e(TAG, "Fallback copy also failed: ${e.message}")
                    }
                }
            }

            if (extractionSuccessful && finalAudioFile.exists()) {
                val size = finalAudioFile.length()
                val duration = getFileDuration(finalAudioFile.absolutePath)
                onProgress(DownloadState.Success(
                    filePath = finalAudioFile.absolutePath,
                    fileName = finalAudioFile.name,
                    fileSize = size,
                    durationMs = duration
                ))
            } else {
                onProgress(DownloadState.Error("Failed to extract audio stream layers from this video link. Ensure it is a valid video format."))
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error in downloadAndExtract: ${e.message}", e)
            onProgress(DownloadState.Error("Extraction interrupted or net failure: ${e.localizedMessage ?: "Unknown error"}"))
        } finally {
            // Delete temp file asynchronously or immediately to preserve storage
            try {
                if (tempVideoFile.exists()) {
                    tempVideoFile.delete()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Could not clear temp file: ${e.message}")
            }
        }
    }

    private fun extractAudioNatively(videoPath: String, audioPath: String): Boolean {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            extractor.setDataSource(videoPath)
            var audioTrackIndex = -1
            
            // Look for audio track in the media stream layers
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    extractor.selectTrack(i)
                    break
                }
            }

            if (audioTrackIndex == -1) {
                Log.e(TAG, "No audio track found in downloaded file")
                return false
            }

            val format = extractor.getTrackFormat(audioTrackIndex)
            muxer = MediaMuxer(audioPath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val outputTrackIndex = muxer.addTrack(format)
            muxer.start()

            val maxBufferSize = 512 * 1024 // 512KB
            val buffer = ByteBuffer.allocate(maxBufferSize)
            val bufferInfo = MediaCodec.BufferInfo()

            while (true) {
                bufferInfo.offset = 0
                bufferInfo.size = extractor.readSampleData(buffer, 0)
                if (bufferInfo.size < 0) {
                    break
                }
                bufferInfo.presentationTimeUs = extractor.sampleTime
                bufferInfo.flags = extractor.sampleFlags
                muxer.writeSampleData(outputTrackIndex, buffer, bufferInfo)
                extractor.advance()
            }
            return true
        } catch (e: Exception) {
            Log.e(TAG, "Failed native extraction: ${e.message}", e)
            return false
        } finally {
            try {
                extractor.release()
            } catch (e: Exception) {}
            try {
                muxer?.stop()
                muxer?.release()
            } catch (e: Exception) {}
        }
    }

    private fun getFileDuration(path: String): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            durationStr?.toLongOrNull() ?: 0L
        } catch (e: Exception) {
            0L
        } finally {
            try {
                retriever.release()
            } catch (e: Exception) {}
        }
    }
}
