package com.example.data.model

import androidx.annotation.StringRes

enum class EntryType(val label: String) {
    REACTION("人名反应"),
    REAGENT("经典试剂"),
    LIGAND("手性配体"),
    RULE("规则模型"),
}

enum class MasteryStage(val label: String) {
    NEW("未学习"),
    LEARNING("学习中"),
    REVIEWING("复习中"),
    MASTERED("已熟记"),
}

enum class ReviewRating(val label: String, val quality: Int, val hint: String) {
    AGAIN("忘记", 1, "今日重学"),
    HARD("模糊", 3, "较短间隔"),
    GOOD("掌握", 4, "标准间隔"),
    EASY("熟记", 5, "延长间隔"),
}

enum class ReviewDirection(val label: String) {
    NAME_TO_FORMULA("看名称 → 想通式与试剂"),
    FORMULA_TO_NAME("看通式与试剂 → 猜反应名"),
}

enum class CatalogViewMode(val label: String) {
    CHAPTERS("按篇章"),
    ENGLISH_INDEX("英文索引"),
    CHINESE_INDEX("中文索引"),
}

enum class QuizQuestionType(val label: String) {
    NAME_TO_REAGENT("看名称选试剂/条件"),
    EQUATION_TO_NAME("看通式选人名反应"),
    FEATURE_MATCH("特征与选择性辨析"),
    CHAPTER_IDENTIFY("经典归属与改良"),
}

sealed class QuizScope {
    data object All : QuizScope()
    data class Chapter(val chapterId: Int, val title: String) : QuizScope()
    data object Bookmarked : QuizScope()
    data object WrongBook : QuizScope()
}

data class ChapterInfo(
    val id: Int,
    val numberLabel: String,
    val title: String,
    val englishSubtitle: String,
    val pageRange: String,
    val colorIndex: Int,
    val description: String,
)

data class ReactionCard(
    val id: String,
    val chapterId: Int,
    val nameZh: String,
    val nameEn: String,
    val pinyinInitial: String,
    val bookPage: Int,
    val type: EntryType,
    val yearAuthorNote: String,
    val isChineseContribution: Boolean,
    val substrate: String,
    val reagentTop: String,
    val conditionBottom: String,
    val product: String,
    val transformationSummary: String,
    val mechanismSteps: List<String>,
    val selectivityAndScope: String,
    val mnemonic: String,
    val application: String,
    val improvementNote: String,
    val relatedIds: List<String>,
    val importance: Int,
    // 进度与笔记信息
    val stage: MasteryStage = MasteryStage.NEW,
    val easeFactor: Double = 2.5,
    val intervalDays: Int = 0,
    val repetitions: Int = 0,
    val nextReviewAt: Long = 0L,
    val isBookmarked: Boolean = false,
    val wrongCount: Int = 0,
    val reviewCount: Int = 0,
    val userNote: String = "",
)

data class QuizQuestion(
    val reactionId: String,
    val type: QuizQuestionType,
    val promptTitle: String,
    val promptSubtitle: String,
    val equationSubstrate: String? = null,
    val equationReagent: String? = null,
    val equationCondition: String? = null,
    val equationProduct: String? = null,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val bookRef: String,
    val chapterId: Int,
)

data class ChapterProgressSummary(
    val chapter: ChapterInfo,
    val totalCount: Int,
    val masteredCount: Int,
    val learningCount: Int,
    val dueCount: Int,
)

data class DailyLogPoint(
    val dateKey: String,
    val label: String,
    val totalActions: Int,
    val reviewedCards: Int,
    val quizCorrect: Int,
    val quizTotal: Int,
)

data class OverallStats(
    val totalEntries: Int,
    val newCount: Int,
    val learningCount: Int,
    val reviewingCount: Int,
    val masteredCount: Int,
    val dueTodayCount: Int,
    val bookmarkedCount: Int,
    val wrongBookCount: Int,
    val notesCount: Int,
    val streakDays: Int,
    val totalQuizzesTaken: Int,
    val averageQuizAccuracy: Float,
)

data class AppPreferences(
    val themeModeName: String = "SYSTEM",
    val dailyNewGoal: Int = 15,
    val defaultDirectionName: String = ReviewDirection.NAME_TO_FORMULA.name,
    val seedVersion: Int = 0,
    val streakDays: Int = 0,
    val lastStudyDate: String = "",
)
