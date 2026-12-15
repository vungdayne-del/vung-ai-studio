package com.vungai.studio.data.jobs

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

object JobStatus {
    const val QUEUED = "QUEUED"
    const val RUNNING = "RUNNING"
    const val SUCCEEDED = "SUCCEEDED"
    const val FAILED = "FAILED"
    const val CANCELED = "CANCELED"

    fun isActive(s: String) = s == QUEUED || s == RUNNING
}

/** Một yêu cầu tạo video. Lưu đủ thông tin để tạo lại hoặc tiếp tục sau khi app bị tắt. */
@Entity(tableName = "jobs")
data class JobEntity(
    @PrimaryKey val id: String,
    val createdAt: Long,
    val topic: String,
    val useOwnScript: Boolean,
    val mediaJson: String,
    val seconds: Int,
    val quality: String,
    val aspect: String,
    val language: String,
    val template: String,
    val voiceStyle: String,
    val speed: Float,
    val scriptProvider: String,
    val ttsProvider: String,
    val voiceId: String,
    val status: String,
    val stage: String,
    val progress: Int,
    val scriptText: String,
    val audioPath: String,
    val outputPath: String,
    val error: String,
)

@Dao
interface JobDao {
    @Query("SELECT * FROM jobs ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<JobEntity>>

    @Query("SELECT * FROM jobs WHERE id = :id")
    suspend fun get(id: String): JobEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(job: JobEntity)

    @Query("DELETE FROM jobs WHERE id = :id")
    suspend fun delete(id: String)
}

@Database(entities = [JobEntity::class], version = 1, exportSchema = false)
abstract class JobDatabase : RoomDatabase() {
    abstract fun jobDao(): JobDao

    companion object {
        @Volatile private var instance: JobDatabase? = null

        fun get(context: Context): JobDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, JobDatabase::class.java, "vung_jobs.db")
                .build().also { instance = it }
        }
    }
}
