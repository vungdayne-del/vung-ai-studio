package com.vungai.studio.data.db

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
import androidx.room.Transaction

@Entity(tableName = "media")
data class MediaEntity(
    @PrimaryKey val id: String,
    val path: String,
    val isVideo: Boolean,
    val position: Int,
)

@Dao
interface MediaDao {
    @Query("SELECT * FROM media ORDER BY position ASC")
    suspend fun getAll(): List<MediaEntity>

    @Query("DELETE FROM media")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<MediaEntity>)

    /** Ghi lại toàn bộ danh sách trong một giao dịch để không bị lệch giữa chừng. */
    @Transaction
    suspend fun replaceAll(items: List<MediaEntity>) {
        deleteAll()
        insertAll(items)
    }
}

@Database(entities = [MediaEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun mediaDao(): MediaDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "vung_ai_studio.db",
            ).build().also { instance = it }
        }
    }
}
