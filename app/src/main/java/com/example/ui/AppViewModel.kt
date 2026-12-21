package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ReactionRepository
import com.example.data.local.OrganicDatabase
import com.example.data.local.QuizRecordEntity
import com.example.data.local.ReviewProgressEntity
import com.example.data.model.AppPreferences
import com.example.data.model.CatalogViewMode
import com.example.data.model.ChapterProgressSummary
import com.example.data.model.DailyLogPoint
import com.example.data.model.MasteryStage
import com.example.data.model.OverallStats
import com.example.data.model.QuizQuestion
import com.example.data.model.QuizQuestionType
import com.example.data.model.QuizScope
import com.example.data.model.ReactionCard
import com.example.data.model.ReviewDirection
import com.example.data.model.ReviewRating
import com.example.data.preferences.UserPreferences
import com.example.data.seed.TextbookChapters
import com.example.domain.QuizEngine
import com.example.domain.Sm2Scheduler
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    REVIEW("背诵"),
    CATALOG("图鉴"),
    QUIZ("测验"),
    PROFILE("我的"),
}

enum class ReviewFilter(val label: String) {
    DUE_AND_NEW("今日推荐"),
    BOOKMARKED("仅收藏"),
    WRONG_BOOK("错题强化"),
}

data class ReviewUiState(
    val filter: ReviewFilter = ReviewFilter.DUE_AND_NEW,
    val selectedChapterId: Int? = null,
    val direction: ReviewDirection = ReviewDirection.NAME_TO_FORMULA,
    val isFlipped: Boolean = false,
    val currentIndex: Int = 0,
    val currentCardId: String? = null,
    val sessionReviewedCount: Int = 0,
    val sessionQueueIds: List<String> = emptyList(),
    val isPracticeMoreMode: Boolean = false,
)

data class CatalogUiState(
    val searchQuery: String = "",
    val viewMode: CatalogViewMode = CatalogViewMode.CHAPTERS,
    val selectedChapterId: Int? = null,
    val onlyBookmarked: Boolean = false,
    val onlyWrong: Boolean = false,
)

data class QuizUiState(
    val phase: QuizPhase = QuizPhase.SETUP,
    val scope: QuizScope = QuizScope.All,
    val questionCount: Int = 10,
    val enabledTypes: Set<QuizQuestionType> = QuizQuestionType.entries.toSet(),
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val answers: List<Boolean> = emptyList(),
    val wrongReactionIds: List<String> = emptyList(),
    val startTimeMillis: Long = 0L,
    val durationSeconds: Int = 0,
)

enum class QuizPhase { SETUP, ACTIVE, RESULT }

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val database = OrganicDatabase.getInstance(application)
    private val prefsStore = UserPreferences(application)
    private val repository = ReactionRepository(database.reactionDao(), prefsStore)

    private val _isInitializing = MutableStateFlow(true)
    val isInitializing: StateFlow<Boolean> = _isInitializing.asStateFlow()

    val allCards: StateFlow<List<ReactionCard>> = repository.cardsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chapterSummaries: StateFlow<List<ChapterProgressSummary>> = repository.chapterSummariesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val overallStats: StateFlow<OverallStats> = repository.overallStatsFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            OverallStats(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0f),
        )

    val preferences: StateFlow<AppPreferences> = repository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    val dailyLogs: StateFlow<List<DailyLogPoint>> = repository.recentDailyLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quizRecords: StateFlow<List<QuizRecordEntity>> = repository.quizRecordsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val themeMode: StateFlow<ThemeMode> = preferences.combine(MutableStateFlow(Unit)) { p, _ ->
        runCatching { ThemeMode.valueOf(p.themeModeName) }.getOrDefault(ThemeMode.SYSTEM)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

    private val _currentTab = MutableStateFlow(AppTab.REVIEW)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    // 详情页导航栈（支持在详情页内点击“相关反应”连续跳转与返回）
    private val _detailStack = MutableStateFlow<List<String>>(emptyList())
    val detailStack: StateFlow<List<String>> = _detailStack.asStateFlow()

    private val _reviewState = MutableStateFlow(ReviewUiState())
    val reviewState: StateFlow<ReviewUiState> = _reviewState.asStateFlow()

    private val _catalogState = MutableStateFlow(CatalogUiState())
    val catalogState: StateFlow<CatalogUiState> = _catalogState.asStateFlow()

    private val _quizState = MutableStateFlow(QuizUiState())
    val quizState: StateFlow<QuizUiState> = _quizState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            preferences.collect { p ->
                val defaultDir = runCatching { ReviewDirection.valueOf(p.defaultDirectionName) }
                    .getOrDefault(ReviewDirection.NAME_TO_FORMULA)
                if (_isInitializing.value) {
                    _reviewState.update { it.copy(direction = defaultDir) }
                    _isInitializing.value = false
                }
            }
        }
        viewModelScope.launch {
            allCards.collect { cards ->
                if (cards.isNotEmpty() && _reviewState.value.sessionQueueIds.isEmpty()) {
                    rebuildReviewQueue(cards = cards, practiceMore = false)
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun openDetail(reactionId: String) {
        _detailStack.update { stack ->
            if (stack.lastOrNull() == reactionId) stack else stack + reactionId
        }
    }

    fun popDetail(): Boolean {
        val stack = _detailStack.value
        return if (stack.isNotEmpty()) {
            _detailStack.value = stack.dropLast(1)
            true
        } else {
            false
        }
    }

    fun clearDetailStack() {
        _detailStack.value = emptyList()
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    // ===== 复习逻辑 =====
    fun setReviewFilter(filter: ReviewFilter, chapterId: Int? = null) {
        _reviewState.update {
            it.copy(
                filter = filter,
                selectedChapterId = chapterId,
                isFlipped = false,
                isPracticeMoreMode = false,
            )
        }
        rebuildReviewQueue(allCards.value, practiceMore = false)
    }

    fun toggleReviewDirection() {
        _reviewState.update {
            val next = if (it.direction == ReviewDirection.NAME_TO_FORMULA) {
                ReviewDirection.FORMULA_TO_NAME
            } else {
                ReviewDirection.NAME_TO_FORMULA
            }
            it.copy(direction = next, isFlipped = false)
        }
    }

    fun flipReviewCard() {
        _reviewState.update { it.copy(isFlipped = !it.isFlipped) }
    }

    fun goToNextCard() {
        _reviewState.update { state ->
            val queue = state.sessionQueueIds
            if (queue.isEmpty()) return@update state
            val nextIdx = (state.currentIndex + 1).coerceAtMost(queue.lastIndex)
            if (nextIdx == state.currentIndex) return@update state
            state.copy(
                currentIndex = nextIdx,
                currentCardId = queue[nextIdx],
                isFlipped = false,
            )
        }
    }

    fun goToPreviousCard() {
        _reviewState.update { state ->
            val queue = state.sessionQueueIds
            if (queue.isEmpty()) return@update state
            val prevIdx = (state.currentIndex - 1).coerceAtLeast(0)
            if (prevIdx == state.currentIndex) return@update state
            state.copy(
                currentIndex = prevIdx,
                currentCardId = queue[prevIdx],
                isFlipped = false,
            )
        }
    }

    fun rateCurrentCard(rating: ReviewRating) {
        val cardId = _reviewState.value.currentCardId ?: return
        viewModelScope.launch {
            repository.submitReview(cardId, rating)
            _reviewState.update { state ->
                val remaining = state.sessionQueueIds.filterNot { it == cardId }
                val updatedQueue = if (rating == ReviewRating.AGAIN) {
                    // 忘记的卡片插回当前位置稍后处，巩固记忆
                    val insertPos = (state.currentIndex + 2).coerceAtMost(remaining.size)
                    remaining.toMutableList().apply { add(insertPos, cardId) }
                } else {
                    remaining
                }
                val nextIndex = if (updatedQueue.isEmpty()) {
                    0
                } else {
                    state.currentIndex.coerceIn(0, updatedQueue.lastIndex)
                }
                state.copy(
                    sessionQueueIds = updatedQueue,
                    currentIndex = nextIndex,
                    currentCardId = updatedQueue.getOrNull(nextIndex),
                    isFlipped = false,
                    sessionReviewedCount = state.sessionReviewedCount + 1,
                )
            }
        }
    }

    fun practiceMoreCards() {
        rebuildReviewQueue(allCards.value, practiceMore = true)
    }

    fun previewInterval(card: ReactionCard, rating: ReviewRating): String {
        val entity = ReviewProgressEntity(
            reactionId = card.id,
            stage = card.stage.name,
            easeFactor = card.easeFactor,
            intervalDays = card.intervalDays,
            repetitions = card.repetitions,
            nextReviewAt = card.nextReviewAt,
            lastReviewedAt = 0L,
            isBookmarked = card.isBookmarked,
            wrongCount = card.wrongCount,
            reviewCount = card.reviewCount,
        )
        return Sm2Scheduler.previewIntervalText(entity, rating)
    }

    private fun rebuildReviewQueue(cards: List<ReactionCard>, practiceMore: Boolean) {
        val state = _reviewState.value
        val now = System.currentTimeMillis()
        val dailyGoal = preferences.value.dailyNewGoal

        var pool = when (state.filter) {
            ReviewFilter.DUE_AND_NEW -> cards
            ReviewFilter.BOOKMARKED -> cards.filter { it.isBookmarked }
            ReviewFilter.WRONG_BOOK -> cards.filter { it.wrongCount > 0 }
        }
        if (state.selectedChapterId != null) {
            pool = pool.filter { it.chapterId == state.selectedChapterId }
        }

        val queue = if (practiceMore) {
            val newOnes = pool.filter { it.stage == MasteryStage.NEW }.shuffled()
            val rest = pool.filter { it.stage != MasteryStage.NEW }.sortedBy { it.nextReviewAt }
            (newOnes.take(10) + rest.take(10)).ifEmpty { pool.shuffled().take(10) }
        } else {
            val due = pool.filter { it.stage != MasteryStage.NEW && it.nextReviewAt <= now }
                .sortedBy { it.nextReviewAt }
            val newOnes = pool.filter { it.stage == MasteryStage.NEW }
                .sortedWith(compareByDescending<ReactionCard> { it.importance }.thenBy { it.chapterId })
                .take(dailyGoal)
            if (state.filter == ReviewFilter.DUE_AND_NEW) {
                due + newOnes
            } else {
                pool.sortedBy { if (it.stage == MasteryStage.NEW) 0 else 1 }
            }
        }

        val ids = queue.map { it.id }
        _reviewState.update {
            it.copy(
                sessionQueueIds = ids,
                currentIndex = 0,
                currentCardId = ids.firstOrNull(),
                isFlipped = false,
                isPracticeMoreMode = practiceMore,
            )
        }
    }

    // ===== 图鉴筛选逻辑 =====
    fun setSearchQuery(query: String) {
        _catalogState.update { it.copy(searchQuery = query) }
    }

    fun setCatalogViewMode(mode: CatalogViewMode) {
        _catalogState.update { it.copy(viewMode = mode) }
    }

    fun selectCatalogChapter(chapterId: Int?) {
        _catalogState.update { it.copy(selectedChapterId = chapterId) }
    }

    fun toggleCatalogBookmarkedOnly() {
        _catalogState.update { it.copy(onlyBookmarked = !it.onlyBookmarked) }
    }

    fun toggleCatalogWrongOnly() {
        _catalogState.update { it.copy(onlyWrong = !it.onlyWrong) }
    }

    fun jumpToCatalogWithFilter(
        onlyBookmarked: Boolean = false,
        onlyWrong: Boolean = false,
        chapterId: Int? = null,
    ) {
        _catalogState.value = CatalogUiState(
            searchQuery = "",
            viewMode = CatalogViewMode.CHAPTERS,
            selectedChapterId = chapterId,
            onlyBookmarked = onlyBookmarked,
            onlyWrong = onlyWrong,
        )
        _currentTab.value = AppTab.CATALOG
    }

    // ===== 收藏、笔记与手动标记 =====
    fun toggleBookmark(reactionId: String) {
        viewModelScope.launch {
            repository.toggleBookmark(reactionId)
        }
    }

    fun markMastery(reactionId: String, stage: MasteryStage) {
        viewModelScope.launch {
            repository.markMasteryManually(reactionId, stage)
            _snackbarMessage.value = "已标记为「${stage.label}」"
        }
    }

    fun saveNote(reactionId: String, content: String) {
        viewModelScope.launch {
            repository.saveNote(reactionId, content)
            _snackbarMessage.value = if (content.isBlank()) "已清空个人笔记" else "个人笔记已保存"
        }
    }

    // ===== 测验逻辑 =====
    fun setQuizScope(scope: QuizScope) {
        _quizState.update { it.copy(scope = scope) }
    }

    fun setQuizCount(count: Int) {
        _quizState.update { it.copy(questionCount = count) }
    }

    fun toggleQuizType(type: QuizQuestionType) {
        _quizState.update { state ->
            val next = state.enabledTypes.toMutableSet()
            if (next.contains(type) && next.size > 1) {
                next.remove(type)
            } else {
                next.add(type)
            }
            state.copy(enabledTypes = next)
        }
    }

    fun startQuiz(overrideScope: QuizScope? = null, overrideIds: List<String>? = null) {
        val state = _quizState.value
        val scope = overrideScope ?: state.scope
        val cards = allCards.value
        val generated = if (!overrideIds.isNullOrEmpty()) {
            QuizEngine.generateForIds(
                allCards = cards,
                targetIds = overrideIds,
                enabledTypes = state.enabledTypes,
            )
        } else {
            QuizEngine.generateQuiz(
                allCards = cards,
                scope = scope,
                questionCount = state.questionCount,
                enabledTypes = state.enabledTypes,
            )
        }
        if (generated.isEmpty()) {
            _snackbarMessage.value = "当前筛选范围条目不足，请切换其他范围"
            return
        }
        _quizState.value = state.copy(
            scope = scope,
            phase = QuizPhase.ACTIVE,
            questions = generated,
            currentIndex = 0,
            selectedOptionIndex = null,
            answers = emptyList(),
            wrongReactionIds = emptyList(),
            startTimeMillis = System.currentTimeMillis(),
            durationSeconds = 0,
        )
        _currentTab.value = AppTab.QUIZ
    }

    fun submitQuizAnswer(optionIndex: Int) {
        val state = _quizState.value
        if (state.phase != QuizPhase.ACTIVE || state.selectedOptionIndex != null) return
        val question = state.questions.getOrNull(state.currentIndex) ?: return
        val isCorrect = optionIndex == question.correctIndex
        if (!isCorrect) {
            viewModelScope.launch { repository.recordQuizWrong(question.reactionId) }
        }
        _quizState.update {
            it.copy(
                selectedOptionIndex = optionIndex,
                answers = it.answers + isCorrect,
                wrongReactionIds = if (isCorrect) it.wrongReactionIds else (it.wrongReactionIds + question.reactionId).distinct(),
            )
        }
    }

    fun nextQuizQuestion() {
        val state = _quizState.value
        if (state.currentIndex + 1 < state.questions.size) {
            _quizState.update {
                it.copy(currentIndex = it.currentIndex + 1, selectedOptionIndex = null)
            }
        } else {
            val durationSec = ((System.currentTimeMillis() - state.startTimeMillis) / 1000L)
                .toInt().coerceAtLeast(1)
            val correctCount = state.answers.count { it }
            val scopeLabel = when (val s = state.scope) {
                QuizScope.All -> "全书综合"
                is QuizScope.Chapter -> TextbookChapters.getById(s.chapterId).numberLabel
                QuizScope.Bookmarked -> "收藏夹"
                QuizScope.WrongBook -> "错题本"
            }
            viewModelScope.launch {
                repository.recordQuizSession(
                    scopeLabel = scopeLabel,
                    totalQuestions = state.questions.size,
                    correctCount = correctCount,
                    durationSeconds = durationSec,
                )
            }
            _quizState.update {
                it.copy(phase = QuizPhase.RESULT, durationSeconds = durationSec)
            }
        }
    }

    fun backToQuizSetup() {
        _quizState.update { it.copy(phase = QuizPhase.SETUP, selectedOptionIndex = null) }
    }

    // ===== 偏好与重置 =====
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode.name) }
    }

    fun setDailyNewGoal(goal: Int) {
        viewModelScope.launch {
            repository.setDailyNewGoal(goal)
            _snackbarMessage.value = "每日新卡目标已设为 $goal 张"
        }
    }

    fun setDefaultDirection(direction: ReviewDirection) {
        viewModelScope.launch {
            repository.setDefaultDirection(direction.name)
            _reviewState.update { it.copy(direction = direction, isFlipped = false) }
            _snackbarMessage.value = "已更新默认复习方向"
        }
    }

    fun resetAllProgress() {
        viewModelScope.launch {
            repository.resetAllProgress()
            _reviewState.update {
                it.copy(
                    sessionReviewedCount = 0,
                    sessionQueueIds = emptyList(),
                    currentIndex = 0,
                    currentCardId = null,
                )
            }
            _snackbarMessage.value = "学习进度与笔记已重置"
        }
    }
}
