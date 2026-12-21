package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppPreferences
import com.example.data.model.ChapterProgressSummary
import com.example.data.model.DailyLogPoint
import com.example.data.model.OverallStats
import com.example.data.model.ReactionCard
import com.example.data.model.ReviewDirection
import com.example.ui.theme.ChapterPalette
import com.example.ui.theme.FormulaMonoFontFamily
import com.example.ui.theme.OrganicTheme
import com.example.ui.theme.ThemeMode

@Composable
fun ProfileScreen(
    stats: OverallStats,
    chapterSummaries: List<ChapterProgressSummary>,
    dailyLogs: List<DailyLogPoint>,
    notedCards: List<ReactionCard>,
    preferences: AppPreferences,
    themeMode: ThemeMode,
    onJumpBookmarks: () -> Unit,
    onJumpWrongBook: () -> Unit,
    onOpenReaction: (String) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDailyGoalChange: (Int) -> Unit,
    onDefaultDirectionChange: (ReviewDirection) -> Unit,
    onResetProgress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showResetDialog by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "学习进度与设置",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
            )

            // 整体掌握分段条卡
            MasteryOverviewCard(stats = stats)

            // 快捷入口：收藏 / 错题 / 笔记
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickStatTile(
                    icon = Icons.Filled.Bookmark,
                    label = "收藏夹",
                    value = "${stats.bookmarkedCount}",
                    tint = MaterialTheme.colorScheme.tertiary,
                    onClick = onJumpBookmarks,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_bookmarks_tile"),
                )
                QuickStatTile(
                    icon = Icons.Filled.ErrorOutline,
                    label = "错题本",
                    value = "${stats.wrongBookCount}",
                    tint = OrganicTheme.extendedColors.error,
                    onClick = onJumpWrongBook,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_wrongbook_tile"),
                )
                QuickStatTile(
                    icon = Icons.Filled.EditNote,
                    label = "个人笔记",
                    value = "${stats.notesCount}",
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = {
                        notedCards.firstOrNull()?.let { onOpenReaction(it.id) }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_notes_tile"),
                )
            }

            // 28 天学习热力图
            StudyHeatmapCard(dailyLogs = dailyLogs, streakDays = stats.streakDays)

            // 九大篇章掌握对比
            ChapterMasteryCard(summaries = chapterSummaries)

            // 我的笔记摘录（最多显示 5 条）
            if (notedCards.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "我的记忆笔记",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Spacer(Modifier.height(10.dp))
                        notedCards.take(5).forEachIndexed { idx, card ->
                            Surface(
                                onClick = { onOpenReaction(card.id) },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = card.nameZh,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = card.userNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                    )
                                }
                            }
                            if (idx != notedCards.take(5).lastIndex) {
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }

            // 偏好设置
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "学习偏好",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Spacer(Modifier.height(12.dp))

                    // 每日新卡目标
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("每日新卡目标", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "决定每日推荐队列的新词上限",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onDailyGoalChange(preferences.dailyNewGoal - 5) },
                                enabled = preferences.dailyNewGoal > 5,
                                modifier = Modifier.testTag("goal_minus_button"),
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "减少每日目标")
                            }
                            Text(
                                text = "${preferences.dailyNewGoal}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FormulaMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            IconButton(
                                onClick = { onDailyGoalChange(preferences.dailyNewGoal + 5) },
                                enabled = preferences.dailyNewGoal < 50,
                                modifier = Modifier.testTag("goal_plus_button"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "增加每日目标")
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                    // 默认翻卡方向
                    Text("默认复习方向", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    val curDir = runCatching { ReviewDirection.valueOf(preferences.defaultDirectionName) }
                        .getOrDefault(ReviewDirection.NAME_TO_FORMULA)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ReviewDirection.entries.forEachIndexed { idx, dir ->
                            SegmentedButton(
                                selected = curDir == dir,
                                onClick = { onDefaultDirectionChange(dir) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = idx,
                                    count = ReviewDirection.entries.size,
                                ),
                                label = {
                                    Text(
                                        if (dir == ReviewDirection.NAME_TO_FORMULA) "名 → 式" else "式 → 名",
                                        maxLines = 1,
                                    )
                                },
                                modifier = Modifier.testTag("pref_dir_${dir.name.lowercase()}"),
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    // 主题外观
                    Text("外观主题", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    val modes = listOf(
                        ThemeMode.SYSTEM to "跟随系统",
                        ThemeMode.LIGHT to "浅色",
                        ThemeMode.DARK to "深色",
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        modes.forEachIndexed { idx, (mode, label) ->
                            SegmentedButton(
                                selected = themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("pref_theme_${mode.name.lowercase()}"),
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    // 重置本地进度
                    OutlinedButton(
                        onClick = { showResetDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reset_progress_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = OrganicTheme.extendedColors.error,
                        ),
                        border = BorderStroke(1.dp, OrganicTheme.extendedColors.error.copy(alpha = 0.4f)),
                    ) {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("重置所有学习进度与笔记")
                    }
                }
            }

            // 教材出处与离线说明
            Text(
                text = "${stringResource(R.string.book_reference_caption)}（黄培强主编，化学工业出版社，2019）· 所有学习进度、收藏与笔记均安全保存在本机离线数据库。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            )
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("确认重置进度？") },
            text = { Text("这将清空本机的 SM-2 记忆排期、收藏夹、错题本、测验记录与个人笔记，并恢复为初始未学习状态。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                    },
                    modifier = Modifier.testTag("confirm_reset_button"),
                ) {
                    Text("确认清空", color = OrganicTheme.extendedColors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("取消")
                }
            },
        )
    }
}

@Composable
private fun MasteryOverviewCard(stats: OverallStats) {
    val ext = OrganicTheme.extendedColors
    val total = stats.totalEntries.coerceAtLeast(1).toFloat()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "整体掌握分布",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                if (stats.totalQuizzesTaken > 0) {
                    Text(
                        text = "测验均分 ${(stats.averageQuizAccuracy * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FormulaMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer),
            ) {
                val masteredW = stats.masteredCount / total
                val reviewingW = stats.reviewingCount / total
                val learningW = stats.learningCount / total
                if (masteredW > 0f) {
                    Box(Modifier.weight(masteredW).fillMaxSize().background(ext.success))
                }
                if (reviewingW > 0f) {
                    Box(Modifier.weight(reviewingW).fillMaxSize().background(ext.info))
                }
                if (learningW > 0f) {
                    Box(Modifier.weight(learningW).fillMaxSize().background(ext.warning))
                }
                val remain = (1f - masteredW - reviewingW - learningW).coerceAtLeast(0f)
                if (remain > 0f) {
                    Box(Modifier.weight(remain).fillMaxSize())
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                LegendChip("已熟记", stats.masteredCount, ext.success)
                LegendChip("复习中", stats.reviewingCount, ext.info)
                LegendChip("学习中", stats.learningCount, ext.warning)
                LegendChip("未开始", stats.newCount, MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@Composable
private fun LegendChip(label: String, count: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = "$label $count",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FormulaMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun QuickStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FormulaMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StudyHeatmapCard(dailyLogs: List<DailyLogPoint>, streakDays: Int) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "近 28 天学习热力",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        Icons.Filled.LocalFireDepartment,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.tertiary,
                    )
                    Text(
                        text = "连续 $streakDays 天",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            val rows = dailyLogs.chunked(7)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        week.forEach { day ->
                            val alpha = when {
                                day.totalActions == 0 -> 0.08f
                                day.totalActions < 5 -> 0.28f
                                day.totalActions < 15 -> 0.56f
                                else -> 0.92f
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.45f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (day.totalActions == 0) {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        } else {
                                            MaterialTheme.colorScheme.primary.copy(alpha = alpha)
                                        }
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (day.totalActions > 0) {
                                    Text(
                                        text = "${day.totalActions}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FormulaMonoFontFamily,
                                        ),
                                        color = if (alpha > 0.5f) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChapterMasteryCard(summaries: List<ChapterProgressSummary>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "九大篇章掌握度",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            summaries.forEach { summary ->
                val ch = summary.chapter
                val ratio = if (summary.totalCount > 0) {
                    summary.masteredCount.toFloat() / summary.totalCount
                } else 0f
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${ch.numberLabel} ${ch.title}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${summary.masteredCount}/${summary.totalCount}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FormulaMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainer,
                    )
                }
            }
        }
    }
}
