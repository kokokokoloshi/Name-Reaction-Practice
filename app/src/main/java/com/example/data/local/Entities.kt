package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reactions")
data class ReactionEntity(
    @PrimaryKey val id: String,
    val chapterId: Int,
    val nameZh: String,
    val nameEn: String,
    val pinyinInitial: String,
    val bookPage: Int,
    val type: String,
    val yearAuthorNote: String,
    val isChineseContribution: Boolean,
    val substrate: String,
    val reagentTop: String,
    val conditionBottom: String,
    val product: String,
    val transformationSummary: String,
    val mechanismStepsPacked: String, // 以 "||" 分隔步骤
    val selectivityAndScope: String,
    val mnemonic: String,
    val application: String,
    val improvementNote: String,
    val relatedIdsPacked: String, // 以 "," 分隔关联 ID
    val importance: Int,
)

@Entity(tableName = "review_progress")
data class ReviewProgressEntity(
    @PrimaryKey val reactionId: String,
    val stage: String,
    val easeFactor: Double,
    val intervalDays: Int,
    val repetitions: Int,
    val nextReviewAt: Long,
    val lastReviewedAt: Long,
    val isBookmarked: Boolean,
    val wrongCount: Int,
    val reviewCount: Int,
)

@Entity(tableName = "user_notes")
data class UserNoteEntity(
    @PrimaryKey val reactionId: String,
    val content: String,
    val updatedAt: Long,
)

@Entity(tableName = "quiz_records")
data class QuizRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scopeLabel: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val durationSeconds: Int,
    val createdAt: Long,
)

@Entity(tableName = "daily_study_logs")
data class DailyStudyLogEntity(
    @PrimaryKey val dateKey: String, // yyyy-MM-dd
    val newCardsCount: Int,
    val reviewedCardsCount: Int,
    val quizTotalCount: Int,
    val quizCorrectCount: Int,
)
