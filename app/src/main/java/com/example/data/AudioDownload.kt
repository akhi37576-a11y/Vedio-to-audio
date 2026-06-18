package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "audio_downloads")
data class AudioDownload(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val fileName: String,
    val filePath: String,
    val originalUrl: String,
    val fileSize: Long,
    val durationMs: Long,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface AudioDownloadDao {
    @Query("SELECT * FROM audio_downloads ORDER BY timestamp DESC")
    fun getAllDownloads(): Flow<List<AudioDownload>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDownload(download: AudioDownload)

    @Query("DELETE FROM audio_downloads WHERE id = :id")
    suspend fun deleteDownloadById(id: Int)

    @Query("SELECT * FROM audio_downloads WHERE originalUrl = :url LIMIT 1")
    suspend fun getDownloadByUrl(url: String): AudioDownload?
}

@Database(entities = [AudioDownload::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun audioDownloadDao(): AudioDownloadDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "video_audio_downloader_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class AudioRepository(private val dao: AudioDownloadDao) {
    val allDownloads: Flow<List<AudioDownload>> = dao.getAllDownloads()

    suspend fun insert(download: AudioDownload) {
        dao.insertDownload(download)
    }

    suspend fun delete(id: Int) {
        dao.deleteDownloadById(id)
    }

    suspend fun getByUrl(url: String): AudioDownload? {
        return dao.getDownloadByUrl(url)
    }
}
