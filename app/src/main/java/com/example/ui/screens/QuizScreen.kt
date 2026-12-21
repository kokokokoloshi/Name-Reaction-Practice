package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.QuizRecordEntity
import com.example.data.model.OverallStats
import com.example.data.model.QuizQuestionType
import com.example.data.model.QuizScope
import com.example.data.seed.TextbookChapters
import com.example.ui.QuizPhase
import com.example.ui.QuizUiState
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.ui.book.FullScreenReactionStripDialog
import com.example.ui.components.ReactionEquationCard
import com.example.ui.theme.FormulaMonoFontFamily
import com.example.ui.theme.OrganicTheme

@Composable
fun QuizScreen(
    stats: OverallStats,
    quizState: QuizUiState,
    recentRecords: List<QuizRecordEntity>,
    onSelectScope: (QuizScope) -> Unit,
    onSelectCount: (Int) -> Unit,
    onToggleType: (QuizQuestionType) -> Unit,
    onStartQuiz: () -> Unit,
    onSubmitAnswer: (Int) -> Unit,
    onNextQuestion: () -> Unit,
    onBackToSetup: () -> Unit,
    onRetryWrong: () -> Unit,
    onOpenReactionDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp),
        ) {
            AnimatedContent(
                targetState = quizState.phase,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "quiz_phase_transition",
            ) { phase ->
                when (phase) {
                    QuizPhase.SETUP -> QuizSetupContent(
                        stats = stats,
                        quizState = quizState,
                        recentRecords = recentRecords,
                        onSelectScope = onSelectScope,
                        onSelectCount = onSelectCount,
                        onToggleType = onToggleType,
                        onStartQuiz = onStartQuiz,
                    )

                    QuizPhase.ACTIVE -> QuizActiveContent(
                        quizState = quizState,
                        onSubmitAnswer = onSubmitAnswer,
                        onNextQuestion = onNextQuestion,
                        onExit = onBackToSetup,
                        onOpenDetail = onOpenReactionDetail,
                    )

                    QuizPhase.RESULT -> QuizResultContent(
                        quizState = quizState,
                        onRetryWrong = onRetryWrong,
                        onBackToSetup = onBackToSetup,
                        onStartAgain = onStartQuiz,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuizSetupContent(
    stats: OverallStats,
    quizState: QuizUiState,
    recentRecords: List<QuizRecordEntity>,
    onSelectScope: (QuizScope) -> Unit,
    onSelectCount: (Int) -> Unit,
    onToggleType: (QuizQuestionType) -> Unit,
    onStartQuiz: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // 顶部极简黑白标题卡
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Quiz,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "随堂测验",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "错题自动收录并调整 SM-2 复习排期",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // 出题范围
        SectionBlock(title = "出题范围") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val quickScopes = listOf(
                    QuizScope.All to "全书综合 (${stats.totalEntries})",
                    QuizScope.Bookmarked to "收藏夹 (${stats.bookmarkedCount})",
                    QuizScope.WrongBook to "错题本 (${stats.wrongBookCount})",
                )
                quickScopes.forEach { (scope, label) ->
                    val selected = quizState.scope == scope
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectScope(scope) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("quiz_scope_${label.take(4)}"),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "或指定单个篇章突击：",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextbookChapters.all.forEach { ch ->
                    val selected = (quizState.scope as? QuizScope.Chapter)?.chapterId == ch.id
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectScope(QuizScope.Chapter(ch.id, ch.title)) },
                        label = { Text(ch.numberLabel) },
                        modifier = Modifier.testTag("quiz_chapter_${ch.id}"),
                    )
                }
            }
        }

        // 题量选择
        SectionBlock(title = "题目数量") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(5, 10, 20).forEach { count ->
                    val selected = quizState.questionCount == count
                    Surface(
                        onClick = { onSelectCount(count) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("quiz_count_$count"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = if (selected) null else BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "$count 题",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = FormulaMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            }
        }

        // 题型勾选
        SectionBlock(title = "启用题型（可多选）") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                QuizQuestionType.entries.forEach { type ->
                    val selected = type in quizState.enabledTypes
                    FilterChip(
                        selected = selected,
                        onClick = { onToggleType(type) },
                        label = { Text(type.label) },
                        modifier = Modifier.testTag("quiz_type_${type.name.lowercase()}"),
                    )
                }
            }
        }

        // 开始按钮
        Button(
            onClick = onStartQuiz,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("start_quiz_button"),
            shape = RoundedCornerShape(16.dp),
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(
                text = "开始测验",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
        }

        // 最近测验记录
        if (recentRecords.isNotEmpty()) {
            SectionBlock(title = "最近成绩") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentRecords.take(4).forEach { rec ->
                        val acc = if (rec.totalQuestions > 0) {
                            (rec.correctCount * 100f / rec.totalQuestions).toInt()
                        } else 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = rec.scopeLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "${rec.correctCount}/${rec.totalQuestions} 题 · ${rec.durationSeconds}s",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FormulaMonoFontFamily,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "$acc%",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FormulaMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (acc >= 80) {
                                    OrganicTheme.extendedColors.success
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizActiveContent(
    quizState: QuizUiState,
    onSubmitAnswer: (Int) -> Unit,
    onNextQuestion: () -> Unit,
    onExit: () -> Unit,
    onOpenDetail: (String) -> Unit,
) {
    val question = quizState.questions.getOrNull(quizState.currentIndex) ?: return
    val ext = OrganicTheme.extendedColors
    val answered = quizState.selectedOptionIndex != null
    val progress = (quizState.currentIndex + 1).toFloat() / quizState.questions.size.coerceAtLeast(1)
    var showBookPageDialog by remember(question.reactionId, quizState.currentIndex) { mutableStateOf(false) }
    val parsedBookPage = remember(question.bookRef) {
        Regex("p\\.(\\d+)").find(question.bookRef)?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 顶部进度与退出
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = onExit,
                modifier = Modifier.testTag("quiz_exit_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = question.type.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "${quizState.currentIndex + 1} / ${quizState.questions.size}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FormulaMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                )
            }
        }

        // 题干卡片
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = question.promptTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = question.promptSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (question.equationSubstrate != null && question.equationProduct != null) {
                    Spacer(Modifier.height(12.dp))
                    ReactionEquationCard(
                        substrate = question.equationSubstrate,
                        reagentTop = question.equationReagent.orEmpty(),
                        conditionBottom = question.equationCondition.orEmpty(),
                        product = question.equationProduct,
                        compact = true,
                    )
                }
            }
        }

        // 四个选项
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            question.options.forEachIndexed { index, optionText ->
                val isSelected = quizState.selectedOptionIndex == index
                val isCorrectOption = index == question.correctIndex
                val bg = when {
                    !answered -> MaterialTheme.colorScheme.surfaceContainerLowest
                    isCorrectOption -> ext.successContainer
                    isSelected && !isCorrectOption -> ext.errorContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                }
                val borderColor = when {
                    !answered -> MaterialTheme.colorScheme.outlineVariant
                    isCorrectOption -> ext.success
                    isSelected && !isCorrectOption -> ext.error
                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                }
                val textColor = when {
                    !answered -> MaterialTheme.colorScheme.onSurface
                    isCorrectOption -> ext.success
                    isSelected && !isCorrectOption -> ext.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                Surface(
                    onClick = { onSubmitAnswer(index) },
                    enabled = !answered,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("quiz_option_$index"),
                    shape = RoundedCornerShape(16.dp),
                    color = bg,
                    border = BorderStroke(if (answered && (isCorrectOption || isSelected)) 1.5.dp else 1.dp, borderColor),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(borderColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = ('A' + index).toString(),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = FormulaMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = textColor,
                            )
                        }
                        Text(
                            text = optionText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (answered && isCorrectOption) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = textColor,
                            modifier = Modifier.weight(1f),
                        )
                        if (answered && isCorrectOption) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "正确", tint = ext.success)
                        } else if (answered && isSelected && !isCorrectOption) {
                            Icon(Icons.Filled.Cancel, contentDescription = "错误", tint = ext.error)
                        }
                    }
                }
            }
        }

        // 作答后即时解析
        if (answered) {
            val isRight = quizState.selectedOptionIndex == question.correctIndex
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = if (isRight) ext.successContainer.copy(alpha = 0.55f) else ext.warningContainer.copy(alpha = 0.55f),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isRight) "回答正确" else "已加入错题本",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isRight) ext.success else ext.warning,
                        )
                        Text(
                            text = question.bookRef,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FormulaMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = question.explanation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (parsedBookPage != null) {
                            OutlinedButton(
                                onClick = { showBookPageDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("quiz_open_book_page_button"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("原书图页")
                            }
                        }
                        OutlinedButton(
                            onClick = { onOpenDetail(question.reactionId) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("quiz_open_detail_button"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("详情")
                        }
                        Button(
                            onClick = onNextQuestion,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("quiz_next_button"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(
                                if (quizState.currentIndex + 1 < quizState.questions.size) "下一题" else "看成绩",
                            )
                        }
                    }
                }
            }
        }

        if (showBookPageDialog && parsedBookPage != null) {
            FullScreenReactionStripDialog(
                reactionId = question.reactionId,
                bookPage = parsedBookPage,
                title = "原书正文 · ${question.bookRef}",
                onDismiss = { showBookPageDialog = false },
            )
        }
    }
}

@Composable
private fun QuizResultContent(
    quizState: QuizUiState,
    onRetryWrong: () -> Unit,
    onBackToSetup: () -> Unit,
    onStartAgain: () -> Unit,
) {
    val total = quizState.questions.size.coerceAtLeast(1)
    val correct = quizState.answers.count { it }
    val acc = (correct * 100f / total).toInt()
    val ext = OrganicTheme.extendedColors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = when {
                    acc >= 90 -> "反应熟稔于心"
                    acc >= 70 -> "稳步进阶中"
                    else -> "再刷错题更牢靠"
                },
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "$acc%",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = FormulaMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = if (acc >= 75) ext.success else MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "答对 $correct / $total 题",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    Icons.Filled.Timer,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "用时 ${quizState.durationSeconds} 秒 · 错题 ${quizState.wrongReactionIds.size} 道",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(24.dp))

            if (quizState.wrongReactionIds.isNotEmpty()) {
                Button(
                    onClick = onRetryWrong,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("quiz_retry_wrong_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("重练本次错题 (${quizState.wrongReactionIds.size})")
                }
                Spacer(Modifier.height(10.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onBackToSetup,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quiz_result_setup_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("调整范围")
                }
                Button(
                    onClick = onStartAgain,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quiz_result_again_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("再来一组")
                }
            }
        }
    }
}

@Composable
private fun SectionBlock(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}
