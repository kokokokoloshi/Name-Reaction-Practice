package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReactionDao {
    @Query("SELECT * FROM reactions ORDER BY chapterId ASC, bookPage ASC")
    fun observeAllReactions(): Flow<List<ReactionEntity>>

    @Query("SELECT * FROM reactions ORDER BY chapterId ASC, bookPage ASC")
    suspend fun getAllReactionsOnce(): List<ReactionEntity>

    @Query("SELECT COUNT(*) FROM reactions")
    suspend fun getReactionCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReactions(items: List<ReactionEntity>)

    @Query("SELECT * FROM review_progress")
    fun observeAllProgress(): Flow<List<ReviewProgressEntity>>

    @Query("SELECT * FROM review_progress WHERE reactionId = :reactionId LIMIT 1")
    suspend fun getProgress(reactionId: String): ReviewProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: ReviewProgressEntity)

    @Query("DELETE FROM review_progress")
    suspend fun clearAllProgress()

    @Query("SELECT * FROM user_notes")
    fun observeAllNotes(): Flow<List<UserNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: UserNoteEntity)

    @Query("DELETE FROM user_notes WHERE reactionId = :reactionId")
    suspend fun deleteNote(reactionId: String)

    @Query("DELETE FROM user_notes")
    suspend fun clearAllNotes()

    @Query("SELECT * FROM quiz_records ORDER BY createdAt DESC LIMIT 30")
    fun observeRecentQuizRecords(): Flow<List<QuizRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizRecord(record: QuizRecordEntity)

    @Query("DELETE FROM quiz_records")
    suspend fun clearAllQuizRecords()

    @Query("SELECT * FROM daily_study_logs ORDER BY dateKey DESC LIMIT 42")
    fun observeRecentDailyLogs(): Flow<List<DailyStudyLogEntity>>

    @Query("SELECT * FROM daily_study_logs WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getDailyLog(dateKey: String): DailyStudyLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyLog(log: DailyStudyLogEntity)

    @Query("DELETE FROM daily_study_logs")
    suspend fun clearAllDailyLogs()
}
