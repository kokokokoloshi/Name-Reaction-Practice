package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.QuizScope
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.ReactionDetailScreen
import com.example.ui.screens.ReviewScreen

private data class NavDestination(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val navDestinations = listOf(
    NavDestination(AppTab.REVIEW, "背诵", Icons.Filled.Style, Icons.Outlined.Style),
    NavDestination(AppTab.CATALOG, "图鉴", Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    NavDestination(AppTab.QUIZ, "测验", Icons.Filled.Quiz, Icons.Outlined.Quiz),
    NavDestination(AppTab.PROFILE, "我的", Icons.Filled.BarChart, Icons.Outlined.BarChart),
)

@Composable
fun OrganicApp(viewModel: AppViewModel) {
    val isInitializing by viewModel.isInitializing.collectAsStateWithLifecycle()
    val allCards by viewModel.allCards.collectAsStateWithLifecycle()
    val chapterSummaries by viewModel.chapterSummaries.collectAsStateWithLifecycle()
    val stats by viewModel.overallStats.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val dailyLogs by viewModel.dailyLogs.collectAsStateWithLifecycle()
    val quizRecords by viewModel.quizRecords.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val detailStack by viewModel.detailStack.collectAsStateWithLifecycle()
    val reviewState by viewModel.reviewState.collectAsStateWithLifecycle()
    val catalogState by viewModel.catalogState.collectAsStateWithLifecycle()
    val quizState by viewModel.quizState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    val cardsById = remember(allCards) { allCards.associateBy { it.id } }
    val currentReviewCard = reviewState.currentCardId?.let { cardsById[it] }
    val activeDetailCard = detailStack.lastOrNull()?.let { cardsById[it] }
    val notedCards = remember(allCards) { allCards.filter { it.userNote.isNotBlank() } }

    // 宽屏下支持侧边导航与图鉴列表-详情双栏视图
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp

        if (isInitializing || allCards.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(36.dp))
                    Text(
                        text = "正在加载有机人名反应知识库…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return@BoxWithConstraints
        }

        // 若处于非背诵主标签且无详情页覆盖，按系统返回先回到背诵页
        if (activeDetailCard == null && currentTab != AppTab.REVIEW) {
            BackHandler { viewModel.selectTab(AppTab.REVIEW) }
        }

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!isWide && activeDetailCard == null) {
                    Column {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            tonalElevation = 0.dp,
                            windowInsets = NavigationBarDefaults.windowInsets,
                        ) {
                            navDestinations.forEach { dest ->
                                val selected = currentTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        viewModel.clearDetailStack()
                                        viewModel.selectTab(dest.tab)
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}"),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isWide) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ) {
                        navDestinations.forEach { dest ->
                            val selected = currentTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (dest.tab != AppTab.CATALOG) {
                                        viewModel.clearDetailStack()
                                    }
                                    viewModel.selectTab(dest.tab)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("rail_${dest.tab.name.lowercase()}"),
                            )
                        }
                    }
                    VerticalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }

                // 主工作区
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (isWide && currentTab == AppTab.CATALOG) {
                        // 宽屏双栏：左列表，右详情
                        Row(modifier = Modifier.fillMaxSize()) {
                            CatalogScreen(
                                allCards = allCards,
                                chapterSummaries = chapterSummaries,
                                catalogState = catalogState,
                                onSearchQueryChange = viewModel::setSearchQuery,
                                onViewModeChange = viewModel::setCatalogViewMode,
                                onSelectChapter = viewModel::selectCatalogChapter,
                                onToggleBookmarkedOnly = viewModel::toggleCatalogBookmarkedOnly,
                                onToggleWrongOnly = viewModel::toggleCatalogWrongOnly,
                                onToggleBookmark = viewModel::toggleBookmark,
                                onOpenReaction = viewModel::openDetail,
                                modifier = Modifier.width(380.dp),
                            )
                            VerticalDivider()
                            val detailCard = activeDetailCard ?: allCards.first()
                            val related = remember(detailCard, cardsById) {
                                detailCard.relatedIds.mapNotNull { cardsById[it] }
                            }
                            ReactionDetailScreen(
                                card = detailCard,
                                relatedCards = related,
                                onBack = { viewModel.popDetail() },
                                onToggleBookmark = { viewModel.toggleBookmark(detailCard.id) },
                                onMarkMastery = { viewModel.markMastery(detailCard.id, it) },
                                onSaveNote = { viewModel.saveNote(detailCard.id, it) },
                                onOpenRelated = viewModel::openDetail,
                                showTopBar = false,
                            )
                        }
                    } else {
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "tab_content_transition",
                        ) { tab ->
                            when (tab) {
                                AppTab.REVIEW -> ReviewScreen(
                                    stats = stats,
                                    reviewState = reviewState,
                                    currentCard = currentReviewCard,
                                    previewInterval = viewModel::previewInterval,
                                    onSelectFilter = { viewModel.setReviewFilter(it) },
                                    onToggleDirection = viewModel::toggleReviewDirection,
                                    onFlipCard = viewModel::flipReviewCard,
                                    onPreviousCard = viewModel::goToPreviousCard,
                                    onNextCard = viewModel::goToNextCard,
                                    onRateCard = viewModel::rateCurrentCard,
                                    onToggleBookmark = viewModel::toggleBookmark,
                                    onOpenDetail = viewModel::openDetail,
                                    onPracticeMore = viewModel::practiceMoreCards,
                                    onStartQuiz = { viewModel.selectTab(AppTab.QUIZ) },
                                )

                                AppTab.CATALOG -> CatalogScreen(
                                    allCards = allCards,
                                    chapterSummaries = chapterSummaries,
                                    catalogState = catalogState,
                                    onSearchQueryChange = viewModel::setSearchQuery,
                                    onViewModeChange = viewModel::setCatalogViewMode,
                                    onSelectChapter = viewModel::selectCatalogChapter,
                                    onToggleBookmarkedOnly = viewModel::toggleCatalogBookmarkedOnly,
                                    onToggleWrongOnly = viewModel::toggleCatalogWrongOnly,
                                    onToggleBookmark = viewModel::toggleBookmark,
                                    onOpenReaction = viewModel::openDetail,
                                )

                                AppTab.QUIZ -> QuizScreen(
                                    stats = stats,
                                    quizState = quizState,
                                    recentRecords = quizRecords,
                                    onSelectScope = viewModel::setQuizScope,
                                    onSelectCount = viewModel::setQuizCount,
                                    onToggleType = viewModel::toggleQuizType,
                                    onStartQuiz = { viewModel.startQuiz() },
                                    onSubmitAnswer = viewModel::submitQuizAnswer,
                                    onNextQuestion = viewModel::nextQuizQuestion,
                                    onBackToSetup = viewModel::backToQuizSetup,
                                    onRetryWrong = {
                                        viewModel.startQuiz(
                                            overrideScope = QuizScope.WrongBook,
                                            overrideIds = quizState.wrongReactionIds,
                                        )
                                    },
                                    onOpenReactionDetail = viewModel::openDetail,
                                )

                                AppTab.PROFILE -> ProfileScreen(
                                    stats = stats,
                                    chapterSummaries = chapterSummaries,
                                    dailyLogs = dailyLogs,
                                    notedCards = notedCards,
                                    preferences = preferences,
                                    themeMode = themeMode,
                                    onJumpBookmarks = {
                                        viewModel.jumpToCatalogWithFilter(onlyBookmarked = true)
                                    },
                                    onJumpWrongBook = {
                                        viewModel.jumpToCatalogWithFilter(onlyWrong = true)
                                    },
                                    onOpenReaction = viewModel::openDetail,
                                    onThemeModeChange = viewModel::setThemeMode,
                                    onDailyGoalChange = viewModel::setDailyNewGoal,
                                    onDefaultDirectionChange = viewModel::setDefaultDirection,
                                    onResetProgress = viewModel::resetAllProgress,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 紧凑屏（或宽屏非图鉴页）点击条目时覆盖显示详情页
        if (activeDetailCard != null && !(isWide && currentTab == AppTab.CATALOG)) {
            val related = remember(activeDetailCard, cardsById) {
                activeDetailCard.relatedIds.mapNotNull { cardsById[it] }
            }
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                ReactionDetailScreen(
                    card = activeDetailCard,
                    relatedCards = related,
                    onBack = { viewModel.popDetail() },
                    onToggleBookmark = { viewModel.toggleBookmark(activeDetailCard.id) },
                    onMarkMastery = { viewModel.markMastery(activeDetailCard.id, it) },
                    onSaveNote = { viewModel.saveNote(activeDetailCard.id, it) },
                    onOpenRelated = viewModel::openDetail,
                    showTopBar = true,
                )
            }
        }
    }
}
