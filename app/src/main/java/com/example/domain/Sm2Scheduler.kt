package com.example.domain

import com.example.data.local.ReviewProgressEntity
import com.example.data.model.MasteryStage
import com.example.data.model.ReviewRating
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 轻量级 SM-2 间隔重复调度算法，纯函数实现便于单元测试。
 */
object Sm2Scheduler {
    private const val DAY_MS = 24L * 60L * 60L * 1000L
    private const val MINUTE_MS = 60L * 1000L

    fun nextProgress(
        reactionId: String,
        current: ReviewProgressEntity?,
        rating: ReviewRating,
        nowMillis: Long = System.currentTimeMillis(),
    ): ReviewProgressEntity {
        val prevEase = current?.easeFactor ?: 2.5
        val prevInterval = current?.intervalDays ?: 0
        val prevReps = current?.repetitions ?: 0
        val prevWrong = current?.wrongCount ?: 0
        val prevReviews = current?.reviewCount ?: 0
        val bookmarked = current?.isBookmarked ?: false

        val q = rating.quality
        var nextReps: Int
        var nextIntervalDays: Int
        var nextReviewAt: Long
        var nextStage: MasteryStage
        var nextWrong = prevWrong

        if (rating == ReviewRating.AGAIN) {
            nextReps = 0
            nextIntervalDays = 0
            // 10 分钟后再次出现在今日复习队列
            nextReviewAt = nowMillis + 10L * MINUTE_MS
            nextStage = MasteryStage.LEARNING
            nextWrong = prevWrong + 1
        } else {
            nextReps = prevReps + 1
            nextIntervalDays = when {
                nextReps == 1 -> if (rating == ReviewRating.EASY) 4 else 1
                nextReps == 2 -> when (rating) {
                    ReviewRating.HARD -> 3
                    ReviewRating.GOOD -> 6
                    else -> 10
                }
                else -> {
                    val multiplier = when (rating) {
                        ReviewRating.HARD -> 1.2
                        ReviewRating.GOOD -> prevEase
                        else -> prevEase * 1.3
                    }
                    max(1, (prevInterval * multiplier).roundToInt())
                }
            }
            nextReviewAt = nowMillis + nextIntervalDays * DAY_MS
            nextStage = when {
                nextReps >= 3 && nextIntervalDays >= 14 -> MasteryStage.MASTERED
                nextIntervalDays >= 3 -> MasteryStage.REVIEWING
                else -> MasteryStage.LEARNING
            }
        }

        // SM-2 经典易度因子更新公式
        val delta = 0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)
        val nextEase = (prevEase + delta).coerceIn(1.3, 3.0)

        return ReviewProgressEntity(
            reactionId = reactionId,
            stage = nextStage.name,
            easeFactor = nextEase,
            intervalDays = nextIntervalDays,
            repetitions = nextReps,
            nextReviewAt = nextReviewAt,
            lastReviewedAt = nowMillis,
            isBookmarked = bookmarked,
            wrongCount = nextWrong,
            reviewCount = prevReviews + 1,
        )
    }

    fun previewIntervalText(
        current: ReviewProgressEntity?,
        rating: ReviewRating,
    ): String {
        val next = nextProgress(
            reactionId = current?.reactionId ?: "",
            current = current,
            rating = rating,
            nowMillis = 0L,
        )
        return when {
            rating == ReviewRating.AGAIN -> "10 分钟后"
            next.intervalDays <= 1 -> "1 天后"
            next.intervalDays < 30 -> "${next.intervalDays} 天后"
            else -> "${(next.intervalDays / 30.0).let { String.format("%.1f", it) }} 个月后"
        }
    }

    fun applyQuizWrongPenalty(
        reactionId: String,
        current: ReviewProgressEntity?,
        nowMillis: Long = System.currentTimeMillis(),
    ): ReviewProgressEntity {
        val base = current ?: ReviewProgressEntity(
            reactionId = reactionId,
            stage = MasteryStage.LEARNING.name,
            easeFactor = 2.4,
            intervalDays = 0,
            repetitions = 0,
            nextReviewAt = nowMillis,
            lastReviewedAt = nowMillis,
            isBookmarked = false,
            wrongCount = 0,
            reviewCount = 0,
        )
        return base.copy(
            stage = MasteryStage.LEARNING.name,
            easeFactor = (base.easeFactor - 0.15).coerceAtLeast(1.3),
            repetitions = 0,
            intervalDays = 0,
            nextReviewAt = nowMillis, // 立即推回待复习队列
            wrongCount = base.wrongCount + 1,
        )
    }
}
