package vn.vung.localbrain

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "messages", indices = [Index("chatId")])
data class Message(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chatId: Long,
    val fromUser: Boolean,
    val text: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY id")
    fun observe(chatId: Long): Flow<List<Message>>
    @Query("SELECT MAX(chatId) FROM messages")
    suspend fun latestChat(): Long?
    @Insert suspend fun insert(message: Message)
}

@Database(entities = [Message::class], version = 1, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun messages(): MessageDao
    companion object {
        @Volatile private var instance: AppDb? = null
        fun get(context: Context) = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDb::class.java, "brain.db")
                .build().also { instance = it }
        }
    }
}
