package com.scrolled.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val hash: String,
    val createdAt: Long,
)

@Entity(tableName = "quiz_attempts")
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val noteId: Long,
    val score: Int,
    val total: Int,
    val passed: Boolean,
    val usedAi: Boolean,
    val createdAt: Long,
)

@Entity(tableName = "study_reels")
data class StudyReelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val noteId: Long,
    val title: String,
    val body: String,
    val createdAt: Long,
)

fun StudyReelEntity.lines(): List<String> = body.split("\n").filter { it.isNotBlank() }

@Entity(tableName = "block_events")
data class BlockEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val createdAt: Long,
)

@Dao
interface ScrollEdDao {
    @Insert
    suspend fun insertNote(note: NoteEntity): Long

    @Query("SELECT * FROM notes WHERE hash = :hash LIMIT 1")
    suspend fun noteByHash(hash: String): NoteEntity?

    @Query(
        "SELECT COUNT(*) FROM quiz_attempts a INNER JOIN notes n ON a.noteId = n.id " +
            "WHERE n.hash = :hash AND a.passed = 1 AND a.createdAt > :since"
    )
    suspend fun passedWithHashSince(hash: String, since: Long): Int

    @Query("SELECT COUNT(*) FROM notes")
    fun noteCount(): Flow<Int>

    @Insert
    suspend fun insertAttempt(attempt: QuizAttemptEntity): Long

    @Query("SELECT * FROM quiz_attempts ORDER BY createdAt DESC LIMIT 100")
    fun recentAttempts(): Flow<List<QuizAttemptEntity>>

    @Query("SELECT COUNT(*) FROM quiz_attempts WHERE passed = 1")
    fun passedCount(): Flow<Int>

    @Query(
        "SELECT DISTINCT ((createdAt + :offset) / 86400000) AS day FROM quiz_attempts " +
            "WHERE passed = 1 ORDER BY day DESC"
    )
    fun passedDays(offset: Long): Flow<List<Long>>

    @Insert
    suspend fun insertReels(reels: List<StudyReelEntity>)

    @Query("SELECT * FROM study_reels ORDER BY createdAt DESC, id ASC")
    fun reels(): Flow<List<StudyReelEntity>>

    @Query("SELECT COUNT(*) FROM study_reels")
    fun reelCount(): Flow<Int>

    @Insert
    suspend fun insertBlockEvent(event: BlockEventEntity)

    @Query("SELECT COUNT(*) FROM block_events WHERE createdAt > :since")
    fun blockCountSince(since: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM block_events")
    fun blockCountAll(): Flow<Int>
}

@Database(
    entities = [NoteEntity::class, QuizAttemptEntity::class, StudyReelEntity::class, BlockEventEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): ScrollEdDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "scrolled.db",
            ).build().also { instance = it }
        }
    }
}
