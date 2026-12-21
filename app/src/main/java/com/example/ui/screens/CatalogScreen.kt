package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CatalogViewMode
import com.example.data.model.ChapterProgressSummary
import com.example.data.model.ReactionCard
import com.example.data.seed.TextbookChapters
import com.example.ui.CatalogUiState
import com.example.ui.components.BookPageChip
import com.example.ui.components.ImportanceStars
import com.example.ui.components.MasteryBadge
import com.example.ui.theme.ChapterPalette
import com.example.ui.theme.FormulaMonoFontFamily
import kotlinx.coroutines.launch

@Composable
fun CatalogScreen(
    allCards: List<ReactionCard>,
    chapterSummaries: List<ChapterProgressSummary>,
    catalogState: CatalogUiState,
    onSearchQueryChange: (String) -> Unit,
    onViewModeChange: (CatalogViewMode) -> Unit,
    onSelectChapter: (Int?) -> Unit,
    onToggleBookmarkedOnly: () -> Unit,
    onToggleWrongOnly: () -> Unit,
    onToggleBookmark: (String) -> Unit,
    onOpenReaction: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filteredCards = remember(allCards, catalogState) {
        val q = catalogState.searchQuery.trim().lowercase()
        allCards.filter { card ->
            if (catalogState.onlyBookmarked && !card.isBookmarked) return@filter false
            if (catalogState.onlyWrong && card.wrongCount <= 0) return@filter false
            if (catalogState.selectedChapterId != null && card.chapterId != catalogState.selectedChapterId) {
                return@filter false
            }
            if (q.isNotEmpty()) {
                val hay = "${card.nameZh} ${card.nameEn} ${card.pinyinInitial} ${card.reagentTop} ${card.conditionBottom} ${card.transformationSummary} ${card.mnemonic}".lowercase()
                if (!hay.contains(q)) return@filter false
            }
            true
        }
    }

    val showingChapterGrid = catalogState.viewMode == CatalogViewMode.CHAPTERS &&
        catalogState.selectedChapterId == null &&
        catalogState.searchQuery.isBlank() &&
        !catalogState.onlyBookmarked &&
        !catalogState.onlyWrong

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(10.dp))

        // 搜索框
        OutlinedTextField(
            value = catalogState.searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("catalog_search_input"),
            placeholder = {
                Text(
                    text = stringResource(R.string.search_placeholder),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null)
            },
            trailingIcon = {
                if (catalogState.searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.testTag("catalog_search_clear"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
        )

        Spacer(Modifier.height(10.dp))

        // 视图模式切换：按篇章 / 英文索引 / 中文索引
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("catalog_view_mode_row"),
        ) {
            CatalogViewMode.entries.forEachIndexed { idx, mode ->
                SegmentedButton(
                    selected = catalogState.viewMode == mode,
                    onClick = {
                        onViewModeChange(mode)
                        if (mode != CatalogViewMode.CHAPTERS) {
                            onSelectChapter(null)
                        }
                    },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = idx,
                        count = CatalogViewMode.entries.size,
                    ),
                    label = { Text(mode.label, maxLines = 1) },
                    modifier = Modifier.testTag("catalog_mode_${mode.name.lowercase()}"),
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // 快捷筛选芯片
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = catalogState.onlyBookmarked,
                onClick = onToggleBookmarkedOnly,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Bookmark,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                },
                label = { Text("收藏") },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = catalogState.onlyBookmarked,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    selectedBorderColor = Color.Transparent,
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("catalog_chip_bookmarked"),
            )
            FilterChip(
                selected = catalogState.onlyWrong,
                onClick = onToggleWrongOnly,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                },
                label = { Text("错题本") },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = catalogState.onlyWrong,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    selectedBorderColor = Color.Transparent,
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("catalog_chip_wrong"),
            )
        }

        // 若当前选中了某个篇章，显示返回条
        if (catalogState.selectedChapterId != null) {
            val ch = TextbookChapters.getById(catalogState.selectedChapterId)
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { onSelectChapter(null) },
                    modifier = Modifier.testTag("chapter_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${ch.numberLabel} · ${ch.title}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${ch.pageRange} · 共 ${filteredCards.size} 项核心条目",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        when {
            showingChapterGrid -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(chapterSummaries, key = { it.chapter.id }) { summary ->
                        ChapterSummaryCard(
                            summary = summary,
                            onClick = { onSelectChapter(summary.chapter.id) },
                        )
                    }
                }
            }

            catalogState.viewMode != CatalogViewMode.CHAPTERS -> {
                DualIndexReactionList(
                    cards = filteredCards,
                    isEnglish = catalogState.viewMode == CatalogViewMode.ENGLISH_INDEX,
                    onToggleBookmark = onToggleBookmark,
                    onOpenReaction = onOpenReaction,
                )
            }

            else -> {
                if (filteredCards.isEmpty()) {
                    EmptyFilterPlaceholder(
                        text = "未找到匹配的反应条目，请调整筛选或搜索关键词。",
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(filteredCards, key = { it.id }) { card ->
                            ReactionListCard(
                                card = card,
                                onToggleBookmark = { onToggleBookmark(card.id) },
                                onClick = { onOpenReaction(card.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChapterSummaryCard(
    summary: ChapterProgressSummary,
    onClick: () -> Unit,
) {
    val ch = summary.chapter
    val progress = if (summary.totalCount > 0) {
        (summary.masteredCount + summary.learningCount * 0.4f) / summary.totalCount
    } else {
        0f
    }.coerceIn(0f, 1f)

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chapter_card_${ch.id}"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = ch.id.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FormulaMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = ch.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${summary.masteredCount}/${summary.totalCount}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FormulaMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${ch.pageRange} · ${ch.description}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainer,
                )
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
            )
        }
    }
}

@Composable
private fun DualIndexReactionList(
    cards: List<ReactionCard>,
    isEnglish: Boolean,
    onToggleBookmark: (String) -> Unit,
    onOpenReaction: (String) -> Unit,
) {
    if (cards.isEmpty()) {
        EmptyFilterPlaceholder(text = "暂无匹配索引条目")
        return
    }
    val grouped = remember(cards, isEnglish) {
        val sorted = if (isEnglish) {
            cards.sortedBy { it.nameEn.lowercase() }
        } else {
            cards.sortedWith(compareBy({ it.pinyinInitial }, { it.nameZh }))
        }
        sorted.groupBy { card ->
            if (isEnglish) {
                card.nameEn.firstOrNull { it.isLetter() }?.uppercaseChar()?.toString() ?: "#"
            } else {
                card.pinyinInitial.ifBlank { "#" }
            }
        }.toSortedMap()
    }
    val letters = remember(grouped) { grouped.keys.toList() }
    val letterPositions = remember(grouped) {
        val map = mutableMapOf<String, Int>()
        var idx = 0
        grouped.forEach { (letter, list) ->
            map[letter] = idx
            idx += 1 + list.size
        }
        map
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize()) {
        // 横向可滚动字母快跳条（满足 48dp 无障碍触控热区）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            letters.forEach { letter ->
                Surface(
                    onClick = {
                        val target = letterPositions[letter] ?: return@Surface
                        scope.launch { listState.animateScrollToItem(target) }
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.testTag("index_letter_$letter"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 48.dp, height = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = FormulaMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            grouped.forEach { (letter, itemsInLetter) ->
                item(key = "hdr_$letter") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = letter,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FormulaMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Text(
                            text = "${itemsInLetter.size} 项",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(itemsInLetter, key = { it.id }) { card ->
                    ReactionListCard(
                        card = card,
                        emphasizeEnglish = isEnglish,
                        onToggleBookmark = { onToggleBookmark(card.id) },
                        onClick = { onOpenReaction(card.id) },
                    )
                }
            }
        }
    }
}

@Composable
fun ReactionListCard(
    card: ReactionCard,
    onToggleBookmark: () -> Unit,
    onClick: () -> Unit,
    emphasizeEnglish: Boolean = false,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reaction_item_${card.id}"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BookPageChip(chapterId = card.chapterId, bookPage = card.bookPage)
                    MasteryBadge(stage = card.stage)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (emphasizeEnglish) card.nameEn else card.nameZh,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (emphasizeEnglish) card.nameZh else card.nameEn,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = if (emphasizeEnglish) MaterialTheme.typography.bodySmall.fontFamily else FormulaMonoFontFamily,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ImportanceStars(importance = card.importance)
                    Text(
                        text = card.reagentTop,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FormulaMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier.testTag("list_bookmark_${card.id}"),
            ) {
                Icon(
                    imageVector = if (card.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = stringResource(
                        if (card.isBookmarked) R.string.cd_bookmark_remove else R.string.cd_bookmark_add
                    ),
                    tint = if (card.isBookmarked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EmptyFilterPlaceholder(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
