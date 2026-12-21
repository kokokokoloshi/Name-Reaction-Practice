package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.OverallStats
import com.example.data.model.ReactionCard
import com.example.data.model.ReviewDirection
import com.example.data.model.ReviewRating
import com.example.data.seed.TextbookChapters
import com.example.ui.ReviewFilter
import com.example.ui.ReviewUiState
import com.example.ui.book.SeamlessReactionBookCard
import com.example.ui.components.BookPageChip
import com.example.ui.components.ImportanceStars
import com.example.ui.components.MasteryBadge
import com.example.ui.components.MnemonicCallout
import com.example.ui.theme.FormulaMonoFontFamily
import com.example.ui.theme.OrganicTheme

@Composable
fun ReviewScreen(
    stats: OverallStats,
    reviewState: ReviewUiState,
    currentCard: ReactionCard?,
    previewInterval: (ReactionCard, ReviewRating) -> String,
    onSelectFilter: (ReviewFilter) -> Unit,
    onToggleDirection: () -> Unit,
    onFlipCard: () -> Unit,
    onPreviousCard: () -> Unit,
    onNextCard: () -> Unit,
    onRateCard: (ReviewRating) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onOpenDetail: (String) -> Unit,
    onPracticeMore: () -> Unit,
    onStartQuiz: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val queueSize = reviewState.sessionQueueIds.size
    val canGoPrev = reviewState.currentIndex > 0
    val canGoNext = reviewState.currentIndex < queueSize - 1

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(12.dp))

            // 极简黑白进度横幅
            ReviewHeroBanner(stats = stats)

            Spacer(Modifier.height(14.dp))

            // 复习范围筛选
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ReviewFilter.entries.forEach { filter ->
                    val selected = reviewState.filter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFilter(filter) },
                        label = {
                            Text(
                                text = filter.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            selectedBorderColor = Color.Transparent,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("review_filter_${filter.name.lowercase()}"),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // 队列状态与翻转模式切换条
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val queueLabel = if (queueSize == 0) {
                    "本轮已清空 · 已复习 ${reviewState.sessionReviewedCount} 张"
                } else {
                    "第 ${reviewState.currentIndex + 1}/$queueSize 张 · 已评 ${reviewState.sessionReviewedCount}"
                }
                Text(
                    text = queueLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    onClick = onToggleDirection,
                    modifier = Modifier.testTag("review_direction_toggle"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = if (reviewState.direction == ReviewDirection.NAME_TO_FORMULA) {
                                "名 → 式"
                            } else {
                                "式 → 名"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // 主内容区：支持左右滑动切卡 + 点击翻面
            AnimatedContent(
                targetState = currentCard,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "review_card_transition",
            ) { card ->
                if (card == null) {
                    ReviewCompletedCard(
                        filter = reviewState.filter,
                        onPracticeMore = onPracticeMore,
                        onStartQuiz = onStartQuiz,
                        onResetFilter = { onSelectFilter(ReviewFilter.DUE_AND_NEW) },
                    )
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        FlippableStudyCard(
                            card = card,
                            direction = reviewState.direction,
                            isFlipped = reviewState.isFlipped,
                            canGoPrev = canGoPrev,
                            canGoNext = canGoNext,
                            onFlip = onFlipCard,
                            onPreviousCard = onPreviousCard,
                            onNextCard = onNextCard,
                            onToggleBookmark = { onToggleBookmark(card.id) },
                            onOpenDetail = { onOpenDetail(card.id) },
                        )

                        Spacer(Modifier.height(12.dp))

                        // 常驻底部切卡栏：上一张 / 进度 / 下一张
                        CardNavigationBar(
                            currentIndex = reviewState.currentIndex,
                            totalCount = queueSize,
                            canGoPrev = canGoPrev,
                            canGoNext = canGoNext,
                            onPrevious = onPreviousCard,
                            onNext = onNextCard,
                        )

                        Spacer(Modifier.height(12.dp))

                        if (!reviewState.isFlipped) {
                            Button(
                                onClick = onFlipCard,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("reveal_answer_button"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.TouchApp,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "显示原书图页与解析",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        } else {
                            RatingActionBar(
                                card = card,
                                previewInterval = previewInterval,
                                onRate = onRateCard,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardNavigationBar(
    currentIndex: Int,
    totalCount: Int,
    canGoPrev: Boolean,
    canGoNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            onClick = onPrevious,
            enabled = canGoPrev,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("review_prev_card_button"),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(
                1.dp,
                if (canGoPrev) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
            ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "上一张反应",
                    modifier = Modifier.size(20.dp),
                    tint = if (canGoPrev) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = "上一张",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = if (canGoPrev) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                )
            }
        }

        Text(
            text = "${currentIndex + 1} / $totalCount",
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = FormulaMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 60.dp),
        )

        Surface(
            onClick = onNext,
            enabled = canGoNext,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("review_next_card_button"),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(
                1.dp,
                if (canGoNext) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
            ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "下一张",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = if (canGoNext) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "下一张反应",
                    modifier = Modifier.size(20.dp),
                    tint = if (canGoNext) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                )
            }
        }
    }
}

@Composable
private fun ReviewHeroBanner(stats: OverallStats) {
    val isDark = OrganicTheme.extendedColors.isDark
    val progress = if (stats.totalEntries > 0) {
        (stats.masteredCount + stats.reviewingCount * 0.6f + stats.learningCount * 0.25f) / stats.totalEntries
    } else {
        0f
    }.coerceIn(0f, 1f)

    // 浅色模式采用高对比墨黑编辑横幅；深色模式采用克制深灰卡片加极细描边
    val containerColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerLowest
    } else {
        Color(0xFF111111)
    }
    val contentColor = Color(0xFFFAFAFA)
    val mutedContentColor = contentColor.copy(alpha = 0.64f)
    val borderStroke = if (isDark) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    } else {
        null
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = borderStroke,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "有机反应卡",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2).sp,
                        ),
                        color = contentColor,
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = contentColor.copy(alpha = 0.12f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = contentColor,
                            )
                            Text(
                                text = "${stats.streakDays} 天",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = contentColor,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    HeroMiniStat(label = "待复习", value = "${stats.dueTodayCount}", textColor = contentColor, labelColor = mutedContentColor)
                    HeroMiniStat(label = "已熟记", value = "${stats.masteredCount}", textColor = contentColor, labelColor = mutedContentColor)
                    HeroMiniStat(label = "总词条", value = "${stats.totalEntries}", textColor = contentColor, labelColor = mutedContentColor)
                }
            }

            Spacer(Modifier.width(12.dp))

            Box(
                modifier = Modifier.size(66.dp),
                contentAlignment = Alignment.Center,
            ) {
                val trackColor = contentColor.copy(alpha = 0.16f)
                val arcColor = contentColor
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = arcColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = FormulaMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = contentColor,
                )
            }
        }
    }
}

@Composable
private fun HeroMiniStat(
    label: String,
    value: String,
    textColor: Color,
    labelColor: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = FormulaMonoFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = textColor,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
        )
    }
}

@Composable
private fun FlippableStudyCard(
    card: ReactionCard,
    direction: ReviewDirection,
    isFlipped: Boolean,
    canGoPrev: Boolean,
    canGoNext: Boolean,
    onFlip: () -> Unit,
    onPreviousCard: () -> Unit,
    onNextCard: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenDetail: () -> Unit,
) {
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 80.dp.toPx() }
    var rawDragX by remember(card.id) { mutableFloatStateOf(0f) }
    val dragX by animateFloatAsState(
        targetValue = rawDragX,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "card_swipe_offset",
    )

    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "card_flip_rotation",
    )
    val showingBack = rotation > 90f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(card.id, canGoPrev, canGoNext) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        when {
                            rawDragX <= -swipeThresholdPx && canGoNext -> {
                                rawDragX = 0f
                                onNextCard()
                            }
                            rawDragX >= swipeThresholdPx && canGoPrev -> {
                                rawDragX = 0f
                                onPreviousCard()
                            }
                            else -> rawDragX = 0f
                        }
                    },
                    onDragCancel = { rawDragX = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        val nextRaw = rawDragX + dragAmount
                        val resisted = when {
                            nextRaw < 0f && !canGoNext -> rawDragX + dragAmount * 0.22f
                            nextRaw > 0f && !canGoPrev -> rawDragX + dragAmount * 0.22f
                            else -> nextRaw
                        }
                        rawDragX = resisted.coerceIn(-swipeThresholdPx * 1.6f, swipeThresholdPx * 1.6f)
                    },
                )
            }
            .graphicsLayer {
                translationX = dragX
                rotationZ = (dragX / 42f).coerceIn(-5f, 5f)
            },
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 340.dp)
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 14f * this.density
                }
                .clickable(onClick = onFlip)
                .testTag("review_flashcard"),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 0.dp,
        ) {
            if (!showingBack) {
                FlashcardFront(
                    card = card,
                    direction = direction,
                    onToggleBookmark = onToggleBookmark,
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { rotationY = 180f },
                ) {
                    FlashcardBack(
                        card = card,
                        onToggleBookmark = onToggleBookmark,
                        onOpenDetail = onOpenDetail,
                    )
                }
            }
        }
    }
}

@Composable
private fun FlashcardFront(
    card: ReactionCard,
    direction: ReviewDirection,
    onToggleBookmark: () -> Unit,
) {
    val chapter = TextbookChapters.getById(card.chapterId)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
    ) {
        // 顶部标签行
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                BookPageChip(chapterId = card.chapterId, bookPage = card.bookPage)
            }
            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier.testTag("flashcard_bookmark_button"),
            ) {
                Icon(
                    imageVector = if (card.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = stringResource(
                        if (card.isBookmarked) R.string.cd_bookmark_remove else R.string.cd_bookmark_add
                    ),
                    tint = if (card.isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        if (direction == ReviewDirection.NAME_TO_FORMULA) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Text(
                            text = card.type.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    ImportanceStars(importance = card.importance)
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = card.nameZh,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = card.nameEn,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FormulaMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "${chapter.title} · ${card.yearAuthorNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "请看原书化学式回忆人名反应",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                SeamlessReactionBookCard(
                    reactionId = card.id,
                    bookPage = card.bookPage,
                    title = "看式识名 · p.${card.bookPage}",
                    maskTitleHeader = true,
                    maxPreviewSlices = 1,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = card.transformationSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MasteryBadge(stage = card.stage)
            Spacer(Modifier.width(10.dp))
            Text(
                text = "点击翻面 · 左右滑动切卡",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FlashcardBack(
    card: ReactionCard,
    onToggleBookmark: () -> Unit,
    onOpenDetail: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BookPageChip(chapterId = card.chapterId, bookPage = card.bookPage)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = card.nameZh,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = card.nameEn,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FormulaMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier.testTag("flashcard_back_bookmark_button"),
            ) {
                Icon(
                    imageVector = if (card.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = stringResource(
                        if (card.isBookmarked) R.string.cd_bookmark_remove else R.string.cd_bookmark_add
                    ),
                    tint = if (card.isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        SeamlessReactionBookCard(
            reactionId = card.id,
            bookPage = card.bookPage,
            title = "${card.nameZh} (${card.nameEn})",
            maskTitleHeader = false,
        )

        Spacer(Modifier.height(12.dp))

        MnemonicCallout(mnemonic = card.mnemonic)

        Spacer(Modifier.height(10.dp))

        Text(
            text = card.transformationSummary,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "已去参考文献并跨页无缝拼接 · 点击可全屏缩放",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
                onClick = onOpenDetail,
                modifier = Modifier.testTag("open_detail_from_card"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text("详解与笔记")
            }
        }
    }
}

@Composable
private fun RatingActionBar(
    card: ReactionCard,
    previewInterval: (ReactionCard, ReviewRating) -> String,
    onRate: (ReviewRating) -> Unit,
) {
    val ext = OrganicTheme.extendedColors
    val palette = mapOf(
        ReviewRating.AGAIN to (ext.errorContainer to ext.error),
        ReviewRating.HARD to (ext.warningContainer to ext.warning),
        ReviewRating.GOOD to (ext.infoContainer to ext.info),
        ReviewRating.EASY to (ext.successContainer to ext.success),
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "记录掌握程度（也可直接滑动或点“下一张”跳过）",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 2.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ReviewRating.entries.forEach { rating ->
                val (bg, fg) = palette[rating]!!
                Surface(
                    onClick = { onRate(rating) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 58.dp)
                        .testTag("rate_button_${rating.name.lowercase()}"),
                    shape = RoundedCornerShape(14.dp),
                    color = bg,
                    border = BorderStroke(1.dp, fg.copy(alpha = 0.22f)),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = rating.label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = fg,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = previewInterval(card, rating),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = fg.copy(alpha = 0.85f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewCompletedCard(
    filter: ReviewFilter,
    onPracticeMore: () -> Unit,
    onStartQuiz: () -> Unit,
    onResetFilter: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = if (filter == ReviewFilter.DUE_AND_NEW) {
                    stringResource(R.string.review_done_title)
                } else {
                    "「${filter.label}」暂无待刷卡片"
                },
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (filter == ReviewFilter.DUE_AND_NEW) {
                    stringResource(R.string.review_done_subtitle)
                } else {
                    "你可以前往图鉴收藏重点反应，或切换回今日推荐继续学习。"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (filter != ReviewFilter.DUE_AND_NEW) {
                    OutlinedButton(
                        onClick = onResetFilter,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("empty_reset_filter_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("回到今日推荐")
                    }
                } else {
                    OutlinedButton(
                        onClick = onPracticeMore,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("practice_more_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_practice_more))
                    }
                }
                Button(
                    onClick = onStartQuiz,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("go_quiz_from_review_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(stringResource(R.string.action_start_quiz))
                }
            }
        }
    }
}
