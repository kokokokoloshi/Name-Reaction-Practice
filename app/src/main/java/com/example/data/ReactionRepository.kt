package com.example.data

import com.example.data.local.DailyStudyLogEntity
import com.example.data.local.QuizRecordEntity
import com.example.data.local.ReactionDao
import com.example.data.local.ReactionEntity
import com.example.data.local.ReviewProgressEntity
import com.example.data.local.UserNoteEntity
import com.example.data.model.AppPreferences
import com.example.data.model.ChapterProgressSummary
import com.example.data.model.DailyLogPoint
import com.example.data.model.EntryType
import com.example.data.model.MasteryStage
import com.example.data.model.OverallStats
import com.example.data.model.ReactionCard
import com.example.data.model.ReviewRating
import com.example.data.preferences.UserPreferences
import com.example.data.seed.SeedReactionsCatalog
import com.example.data.seed.TextbookChapters
import com.example.domain.Sm2Scheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ReactionRepository(
    private val dao: ReactionDao,
    private val userPreferences: UserPreferences,
) {
    val preferencesFlow: Flow<AppPreferences> = userPreferences.preferencesFlow

    val cardsFlow: Flow<List<ReactionCard>> = combine(
        dao.observeAllReactions(),
        dao.observeAllProgress(),
        dao.observeAllNotes(),
    ) { reactions, progressList, notes ->
        val progressMap = progressList.associateBy { it.reactionId }
        val noteMap = notes.associateBy { it.reactionId }
        reactions.map { entity ->
            entity.toDomain(progressMap[entity.id], noteMap[entity.id])
        }
    }

    val quizRecordsFlow: Flow<List<QuizRecordEntity>> = dao.observeRecentQuizRecords()

    val recentDailyLogsFlow: Flow<List<DailyLogPoint>> = dao.observeRecentDailyLogs().map { list ->
        val map = list.associateBy { it.dateKey }
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelSdf = SimpleDateFormat("M/d", Locale.US)
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -27)
        (0..27).map {
            val key = sdf.format(cal.time)
            val label = labelSdf.format(cal.time)
            val entity = map[key]
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val reviewed = entity?.reviewedCardsCount ?: 0
            val quizTotal = entity?.quizTotalCount ?: 0
            DailyLogPoint(
                dateKey = key,
                label = label,
                totalActions = reviewed + quizTotal,
                reviewedCards = reviewed,
                quizCorrect = entity?.quizCorrectCount ?: 0,
                quizTotal = quizTotal,
            )
        }
    }

    val chapterSummariesFlow: Flow<List<ChapterProgressSummary>> = cardsFlow.map { cards ->
        val now = System.currentTimeMillis()
        val grouped = cards.groupBy { it.chapterId }
        TextbookChapters.all.map { chapter ->
            val items = grouped[chapter.id].orEmpty()
            ChapterProgressSummary(
                chapter = chapter,
                totalCount = items.size,
                masteredCount = items.count { it.stage == MasteryStage.MASTERED },
                learningCount = items.count {
                    it.stage == MasteryStage.LEARNING || it.stage == MasteryStage.REVIEWING
                },
                dueCount = items.count { it.stage != MasteryStage.NEW && it.nextReviewAt <= now },
            )
        }
    }

    val overallStatsFlow: Flow<OverallStats> = combine(
        cardsFlow,
        quizRecordsFlow,
        preferencesFlow,
    ) { cards, quizRecords, prefs ->
        val now = System.currentTimeMillis()
        val totalQuiz = quizRecords.size
        val totalQ = quizRecords.sumOf { it.totalQuestions }
        val totalCorrect = quizRecords.sumOf { it.correctCount }
        val accuracy = if (totalQ > 0) totalCorrect.toFloat() / totalQ.toFloat() else 0f
        val today = todayKey()
        val yesterday = yesterdayKey()
        val activeStreak = if (prefs.lastStudyDate == today || prefs.lastStudyDate == yesterday) {
            prefs.streakDays
        } else {
            0
        }
        OverallStats(
            totalEntries = cards.size,
            newCount = cards.count { it.stage == MasteryStage.NEW },
            learningCount = cards.count { it.stage == MasteryStage.LEARNING },
            reviewingCount = cards.count { it.stage == MasteryStage.REVIEWING },
            masteredCount = cards.count { it.stage == MasteryStage.MASTERED },
            dueTodayCount = cards.count { it.stage != MasteryStage.NEW && it.nextReviewAt <= now },
            bookmarkedCount = cards.count { it.isBookmarked },
            wrongBookCount = cards.count { it.wrongCount > 0 },
            notesCount = cards.count { it.userNote.isNotBlank() },
            streakDays = activeStreak,
            totalQuizzesTaken = totalQuiz,
            averageQuizAccuracy = accuracy,
        )
    }

    suspend fun ensureSeeded() {
        val prefs = userPreferences.preferencesFlow.first()
        val count = dao.getReactionCount()
        if (count == 0 || prefs.seedVersion < SeedReactionsCatalog.CURRENT_SEED_VERSION) {
            dao.upsertReactions(SeedReactionsCatalog.allEntries())
            userPreferences.setSeedVersion(SeedReactionsCatalog.CURRENT_SEED_VERSION)
        }
    }

    suspend fun submitReview(reactionId: String, rating: ReviewRating) {
        val now = System.currentTimeMillis()
        val current = dao.getProgress(reactionId)
        val isNew = current == null || current.stage == MasteryStage.NEW.name
        val next = Sm2Scheduler.nextProgress(reactionId, current, rating, now)
        dao.upsertProgress(next)
        bumpDailyLog(addedNew = if (isNew) 1 else 0, reviewed = 1, quizTotal = 0, quizCorrect = 0)
        userPreferences.updateStreak(todayKey(), yesterdayKey())
    }

    suspend fun toggleBookmark(reactionId: String) {
        val current = dao.getProgress(reactionId)
        val next = if (current == null) {
            ReviewProgressEntity(
                reactionId = reactionId,
                stage = MasteryStage.NEW.name,
                easeFactor = 2.5,
                intervalDays = 0,
                repetitions = 0,
                nextReviewAt = 0L,
                lastReviewedAt = 0L,
                isBookmarked = true,
                wrongCount = 0,
                reviewCount = 0,
            )
        } else {
            current.copy(isBookmarked = !current.isBookmarked)
        }
        dao.upsertProgress(next)
    }

    suspend fun markMasteryManually(reactionId: String, target: MasteryStage) {
        val now = System.currentTimeMillis()
        val current = dao.getProgress(reactionId)
        val next = ReviewProgressEntity(
            reactionId = reactionId,
            stage = target.name,
            easeFactor = current?.easeFactor ?: 2.5,
            intervalDays = when (target) {
                MasteryStage.NEW -> 0
                MasteryStage.LEARNING -> 1
                MasteryStage.REVIEWING -> 7
                MasteryStage.MASTERED -> 30
            },
            repetitions = when (target) {
                MasteryStage.NEW -> 0
                MasteryStage.LEARNING -> 1
                MasteryStage.REVIEWING -> 2
                MasteryStage.MASTERED -> 4
            },
            nextReviewAt = when (target) {
                MasteryStage.NEW -> 0L
                MasteryStage.LEARNING -> now + 24L * 3600_000L
                MasteryStage.REVIEWING -> now + 7L * 24L * 3600_000L
                MasteryStage.MASTERED -> now + 30L * 24L * 3600_000L
            },
            lastReviewedAt = now,
            isBookmarked = current?.isBookmarked ?: false,
            wrongCount = current?.wrongCount ?: 0,
            reviewCount = (current?.reviewCount ?: 0) + 1,
        )
        dao.upsertProgress(next)
        if (target != MasteryStage.NEW) {
            userPreferences.updateStreak(todayKey(), yesterdayKey())
        }
    }

    suspend fun saveNote(reactionId: String, content: String) {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) {
            dao.deleteNote(reactionId)
        } else {
            dao.upsertNote(
                UserNoteEntity(
                    reactionId = reactionId,
                    content = trimmed,
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun recordQuizWrong(reactionId: String) {
        val current = dao.getProgress(reactionId)
        val updated = Sm2Scheduler.applyQuizWrongPenalty(reactionId, current)
        dao.upsertProgress(updated)
    }

    suspend fun recordQuizSession(
        scopeLabel: String,
        totalQuestions: Int,
        correctCount: Int,
        durationSeconds: Int,
    ) {
        dao.insertQuizRecord(
            QuizRecordEntity(
                scopeLabel = scopeLabel,
                totalQuestions = totalQuestions,
                correctCount = correctCount,
                durationSeconds = durationSeconds,
                createdAt = System.currentTimeMillis(),
            )
        )
        bumpDailyLog(addedNew = 0, reviewed = 0, quizTotal = totalQuestions, quizCorrect = correctCount)
        userPreferences.updateStreak(todayKey(), yesterdayKey())
    }

    suspend fun setThemeMode(modeName: String) = userPreferences.setThemeMode(modeName)
    suspend fun setDailyNewGoal(goal: Int) = userPreferences.setDailyNewGoal(goal)
    suspend fun setDefaultDirection(directionName: String) =
        userPreferences.setDefaultDirection(directionName)

    suspend fun resetAllProgress() {
        dao.clearAllProgress()
        dao.clearAllNotes()
        dao.clearAllQuizRecords()
        dao.clearAllDailyLogs()
        userPreferences.resetStudyStats()
    }

    private suspend fun bumpDailyLog(
        addedNew: Int,
        reviewed: Int,
        quizTotal: Int,
        quizCorrect: Int,
    ) {
        val key = todayKey()
        val prev = dao.getDailyLog(key)
        dao.upsertDailyLog(
            DailyStudyLogEntity(
                dateKey = key,
                newCardsCount = (prev?.newCardsCount ?: 0) + addedNew,
                reviewedCardsCount = (prev?.reviewedCardsCount ?: 0) + reviewed,
                quizTotalCount = (prev?.quizTotalCount ?: 0) + quizTotal,
                quizCorrectCount = (prev?.quizCorrectCount ?: 0) + quizCorrect,
            )
        )
    }

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)

    private fun yesterdayKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun ReactionEntity.toDomain(
        progress: ReviewProgressEntity?,
        note: UserNoteEntity?,
    ): ReactionCard {
        val parsedType = runCatching { EntryType.valueOf(type) }.getOrDefault(EntryType.REACTION)
        val parsedStage = progress?.let {
            runCatching { MasteryStage.valueOf(it.stage) }.getOrDefault(MasteryStage.NEW)
        } ?: MasteryStage.NEW
        return ReactionCard(
            id = id,
            chapterId = chapterId,
            nameZh = nameZh,
            nameEn = nameEn,
            pinyinInitial = pinyinInitial,
            bookPage = bookPage,
            type = parsedType,
            yearAuthorNote = yearAuthorNote,
            isChineseContribution = isChineseContribution,
            substrate = substrate,
            reagentTop = reagentTop,
            conditionBottom = conditionBottom,
            product = product,
            transformationSummary = transformationSummary,
            mechanismSteps = mechanismStepsPacked.split("||").filter { it.isNotBlank() },
            selectivityAndScope = selectivityAndScope,
            mnemonic = mnemonic,
            application = application,
            improvementNote = improvementNote,
            relatedIds = relatedIdsPacked.split(",").filter { it.isNotBlank() },
            importance = importance,
            stage = parsedStage,
            easeFactor = progress?.easeFactor ?: 2.5,
            intervalDays = progress?.intervalDays ?: 0,
            repetitions = progress?.repetitions ?: 0,
            nextReviewAt = progress?.nextReviewAt ?: 0L,
            isBookmarked = progress?.isBookmarked ?: false,
            wrongCount = progress?.wrongCount ?: 0,
            reviewCount = progress?.reviewCount ?: 0,
            userNote = note?.content.orEmpty(),
        )
    }
}
