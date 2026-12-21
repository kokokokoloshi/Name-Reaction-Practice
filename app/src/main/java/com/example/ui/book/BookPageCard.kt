package com.example.ui.book

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.FormulaMonoFontFamily

// 固定教材纸面纯白底色，确保原书印刷图在浅色与深色模式下都保持锐利高对比
private val PaperWhite = Color(0xFFFFFFFF)
private val PaperBorder = Color(0xFFE4E4E7)
private val InkBlack = Color(0xFF111111)
private val InkMuted = Color(0xFF52525B)

private sealed interface ReactionStripLoadState {
    data object Loading : ReactionStripLoadState
    data class Ready(val slices: List<Bitmap>) : ReactionStripLoadState
    data class Error(val message: String) : ReactionStripLoadState
}

private sealed interface BookPageLoadState {
    data object Loading : BookPageLoadState
    data class Ready(val bitmap: Bitmap) : BookPageLoadState
    data class Error(val message: String) : BookPageLoadState
}

/**
 * 原书《有机人名反应、试剂与规则（第二版）》无缝拼接完整正文卡片。
 * - 自动按本反应精确起止边界裁切，彻底去除上下条反应、页眉页脚与「参考文献」
 * - 跨页反应零间距无缝垂直拼接为完整一页（分片独立渲染，杜绝大图纹理溢出）
 * - 支持「式 → 名」正面仅遮挡首片顶部标题行，完整展示反应式与机理
 * - 点击进入全屏双指缩放 + 滚动阅读器
 */
@Composable
fun SeamlessReactionBookCard(
    reactionId: String,
    bookPage: Int,
    title: String,
    modifier: Modifier = Modifier,
    maskTitleHeader: Boolean = false,
    maxPreviewSlices: Int? = null,
) {
    val context = LocalContext.current
    val safeStartPage = remember(bookPage) { BookPageRenderer.clampBookPage(bookPage) }
    val expectedSliceCount = remember(reactionId, safeStartPage) {
        BookReactionSpans.getSlices(reactionId, safeStartPage).size
    }
    var showFullscreen by remember(reactionId) { mutableStateOf(false) }

    var loadState by remember(reactionId, safeStartPage, maxPreviewSlices) {
        val cached = BookPageRenderer.getCachedReactionStrip(
            reactionId = reactionId,
            fallbackBookPage = safeStartPage,
            highRes = false,
            maxSlices = maxPreviewSlices,
        )
        mutableStateOf<ReactionStripLoadState>(
            if (cached != null) ReactionStripLoadState.Ready(cached) else ReactionStripLoadState.Loading
        )
    }

    LaunchedEffect(reactionId, safeStartPage, maxPreviewSlices) {
        val cached = BookPageRenderer.getCachedReactionStrip(
            reactionId = reactionId,
            fallbackBookPage = safeStartPage,
            highRes = false,
            maxSlices = maxPreviewSlices,
        )
        if (cached != null) {
            loadState = ReactionStripLoadState.Ready(cached)
        } else {
            loadState = ReactionStripLoadState.Loading
            loadState = BookPageRenderer.renderReactionStrip(
                context = context,
                reactionId = reactionId,
                fallbackBookPage = safeStartPage,
                highRes = false,
                maxSlices = maxPreviewSlices,
            ).fold(
                onSuccess = { ReactionStripLoadState.Ready(it) },
                onFailure = { ReactionStripLoadState.Error(it.localizedMessage ?: "原书正文加载失败") },
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showFullscreen = true }
                .testTag("seamless_book_card"),
            shape = RoundedCornerShape(12.dp),
            color = PaperWhite,
            border = BorderStroke(1.dp, PaperBorder),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 220.dp),
                contentAlignment = Alignment.Center,
            ) {
                when (val state = loadState) {
                    ReactionStripLoadState.Loading -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 56.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(26.dp),
                                strokeWidth = 2.5.dp,
                                color = InkBlack,
                            )
                            Text(
                                text = if (expectedSliceCount > 1 && maxPreviewSlices == null) {
                                    "正在无缝拼接原书 $expectedSliceCount 页正文…"
                                } else {
                                    "正在裁切原书 p.$safeStartPage 正文…"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = InkMuted,
                            )
                        }
                    }

                    is ReactionStripLoadState.Error -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "原书正文暂时无法渲染",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = InkBlack,
                            )
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    is ReactionStripLoadState.Ready -> {
                        SeamlessSlicesStack(
                            slices = state.slices,
                            title = title,
                            maskTitleHeader = maskTitleHeader,
                        )
                    }
                }

                // 右下角全屏缩放提示角标
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = InkBlack.copy(alpha = 0.80f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInFull,
                            contentDescription = "点击全屏缩放原书正文",
                            tint = PaperWhite,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = if (expectedSliceCount > 1 && maxPreviewSlices == null) {
                                "${expectedSliceCount}页无缝拼接 · 全屏缩放"
                            } else {
                                "全屏缩放"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = PaperWhite,
                        )
                    }
                }
            }
        }
    }

    if (showFullscreen) {
        FullScreenReactionStripDialog(
            reactionId = reactionId,
            bookPage = safeStartPage,
            title = title,
            maskTitleHeader = maskTitleHeader,
            onDismiss = { showFullscreen = false },
        )
    }
}

@Composable
private fun SeamlessSlicesStack(
    slices: List<Bitmap>,
    title: String,
    maskTitleHeader: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(PaperWhite),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        slices.forEachIndexed { index, bmp ->
            val aspect = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat())
                .coerceAtLeast(0.25f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspect),
            ) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = if (index == 0) {
                        "$title 原书正文"
                    } else {
                        "$title 原书正文续页 ${index + 1}"
                    },
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxSize(),
                )

                // 「式 → 名」正面防剧透：仅遮挡首片最顶部的反应标题行，完整保留下方反应式与机理
                if (maskTitleHeader && index == 0) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .align(Alignment.TopCenter),
                        color = InkBlack,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VisibilityOff,
                                contentDescription = null,
                                tint = PaperWhite,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "原书反应名称已遮挡 · 点击卡片翻面揭晓",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = PaperWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 全屏高清无缝拼接正文阅读器：
 * - 默认展示裁切去文献、跨页无缝拼接后的完整高清长图，支持 1× 顺滑上下滚动与双指无级缩放（1.0×–4.0×）
 * - 右上角支持随时切换至「原始整页」模式，翻看原书未裁切版面与相邻页
 */
@Composable
fun FullScreenReactionStripDialog(
    reactionId: String,
    bookPage: Int,
    title: String,
    maskTitleHeader: Boolean = false,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val safeStartPage = remember(bookPage) { BookPageRenderer.clampBookPage(bookPage) }
    var rawPageMode by remember(reactionId) { mutableStateOf(false) }

    if (rawPageMode) {
        FullScreenBookPageDialog(
            title = title,
            initialBookPage = safeStartPage,
            currentBookPage = safeStartPage,
            maskTitleHeader = maskTitleHeader,
            onSwitchToSeamless = { rawPageMode = false },
            onDismiss = onDismiss,
        )
        return
    }

    var scale by remember(reactionId) { mutableFloatStateOf(1f) }
    var offsetX by remember(reactionId) { mutableFloatStateOf(0f) }
    var offsetY by remember(reactionId) { mutableFloatStateOf(0f) }
    val scrollState = rememberScrollState()

    var loadState by remember(reactionId, safeStartPage) {
        val hi = BookPageRenderer.getCachedReactionStrip(reactionId, safeStartPage, highRes = true)
            ?: BookPageRenderer.getCachedReactionStrip(reactionId, safeStartPage, highRes = false)
        mutableStateOf<ReactionStripLoadState>(
            if (hi != null) ReactionStripLoadState.Ready(hi) else ReactionStripLoadState.Loading
        )
    }

    LaunchedEffect(reactionId, safeStartPage) {
        val hiCached = BookPageRenderer.getCachedReactionStrip(reactionId, safeStartPage, highRes = true)
        if (hiCached != null) {
            loadState = ReactionStripLoadState.Ready(hiCached)
        } else {
            val preview = BookPageRenderer.getCachedReactionStrip(reactionId, safeStartPage, highRes = false)
            loadState = if (preview != null) ReactionStripLoadState.Ready(preview) else ReactionStripLoadState.Loading
            BookPageRenderer.renderReactionStrip(
                context = context,
                reactionId = reactionId,
                fallbackBookPage = safeStartPage,
                highRes = true,
            ).fold(
                onSuccess = { loadState = ReactionStripLoadState.Ready(it) },
                onFailure = {
                    if (preview == null) {
                        loadState = ReactionStripLoadState.Error(it.localizedMessage ?: "高清拼接正文加载失败")
                    }
                },
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BackHandler(onBack = onDismiss)
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = PaperWhite,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
            ) {
                // 顶部工具栏
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 8.dp),
                    ) {
                        Text(
                            text = if (maskTitleHeader) "看式识名 · 原书正文" else title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = InkBlack,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "无缝拼接正文（已去参考文献）· 双指缩放 / 双击放大",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!maskTitleHeader) {
                        Surface(
                            onClick = { rawPageMode = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("fullscreen_switch_raw_pages"),
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFF4F4F5),
                            border = BorderStroke(1.dp, PaperBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                    contentDescription = "切换原始整页翻看",
                                    tint = InkBlack,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "原书整页",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = InkBlack,
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            scale = 1f
                            offsetX = 0f
                            offsetY = 0f
                        },
                        modifier = Modifier.testTag("fullscreen_strip_reset_zoom"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RestartAlt,
                            contentDescription = "重置缩放",
                            tint = InkBlack,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("fullscreen_strip_close"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "关闭全屏原书正文",
                            tint = InkBlack,
                        )
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = PaperBorder)

                // 中央支持 1× 顺滑垂直滚动 + 双指无级缩放 + 放大拖拽平移
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(0.dp))
                        .background(PaperWhite)
                        .pointerInput(reactionId) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.2f) {
                                        scale = 1f
                                        offsetX = 0f
                                        offsetY = 0f
                                    } else {
                                        scale = 2.2f
                                    }
                                },
                            )
                        }
                        .pointerInput(reactionId) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                do {
                                    val event = awaitPointerEvent()
                                    val pressedCount = event.changes.count { it.pressed }
                                    if (pressedCount >= 2 || scale > 1.02f) {
                                        val zoomChange = event.calculateZoom()
                                        val panChange = event.calculatePan()
                                        val nextScale = (scale * zoomChange).coerceIn(1f, 4.0f)
                                        scale = nextScale
                                        if (nextScale > 1.02f) {
                                            offsetX += panChange.x
                                            offsetY += panChange.y
                                        } else {
                                            offsetX = 0f
                                            offsetY = 0f
                                        }
                                        event.changes.forEach { change ->
                                            if (change.positionChanged()) {
                                                change.consume()
                                            }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        },
                    contentAlignment = Alignment.TopCenter,
                ) {
                    when (val state = loadState) {
                        ReactionStripLoadState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CircularProgressIndicator(color = InkBlack, strokeWidth = 2.5.dp)
                                    Text(
                                        text = "正在生成高清无缝拼接正文…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted,
                                    )
                                }
                            }
                        }

                        is ReactionStripLoadState.Error -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkMuted,
                                    modifier = Modifier.padding(24.dp),
                                )
                            }
                        }

                        is ReactionStripLoadState.Ready -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(scrollState, enabled = scale <= 1.02f)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        translationX = offsetX
                                        translationY = offsetY
                                    }
                                    .padding(vertical = 8.dp),
                            ) {
                                SeamlessSlicesStack(
                                    slices = state.slices,
                                    title = title,
                                    maskTitleHeader = maskTitleHeader,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 全屏原始整页阅读器（支持相邻页翻看与双指缩放），供用户从无缝正文视图按需切入核对原书完整版面。
 */
@Composable
fun FullScreenBookPageDialog(
    title: String,
    initialBookPage: Int,
    currentBookPage: Int = initialBookPage,
    maskTitleHeader: Boolean = false,
    onPageChanged: (Int) -> Unit = {},
    onSwitchToSeamless: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var activePage by remember(currentBookPage) {
        mutableIntStateOf(BookPageRenderer.clampBookPage(currentBookPage))
    }
    var scale by remember(activePage) { mutableFloatStateOf(1f) }
    var offsetX by remember(activePage) { mutableFloatStateOf(0f) }
    var offsetY by remember(activePage) { mutableFloatStateOf(0f) }

    var loadState by remember(activePage) {
        val hi = BookPageRenderer.getCachedPage(activePage, highRes = true)
            ?: BookPageRenderer.getCachedPage(activePage, highRes = false)
        mutableStateOf<BookPageLoadState>(
            if (hi != null) BookPageLoadState.Ready(hi) else BookPageLoadState.Loading
        )
    }

    LaunchedEffect(activePage) {
        onPageChanged(activePage)
        val hiCached = BookPageRenderer.getCachedPage(activePage, highRes = true)
        if (hiCached != null) {
            loadState = BookPageLoadState.Ready(hiCached)
        } else {
            val preview = BookPageRenderer.getCachedPage(activePage, highRes = false)
            loadState = if (preview != null) BookPageLoadState.Ready(preview) else BookPageLoadState.Loading
            BookPageRenderer.renderBookPage(context, activePage, highRes = true).fold(
                onSuccess = { loadState = BookPageLoadState.Ready(it) },
                onFailure = {
                    if (preview == null) {
                        loadState = BookPageLoadState.Error(it.localizedMessage ?: "高清页加载失败")
                    }
                },
            )
        }
        BookPageRenderer.prefetchNextPage(context, activePage)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BackHandler(onBack = onDismiss)
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = PaperWhite,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 8.dp),
                    ) {
                        Text(
                            text = if (maskTitleHeader) "看式识名 · 原书 p.$activePage" else title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = InkBlack,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "原书整页模式 · 双指缩放 / 底部翻页",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted,
                        )
                    }
                    if (onSwitchToSeamless != null) {
                        Surface(
                            onClick = onSwitchToSeamless,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("fullscreen_switch_seamless"),
                            shape = RoundedCornerShape(8.dp),
                            color = InkBlack,
                        ) {
                            Text(
                                text = "返回无缝正文",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = PaperWhite,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            scale = 1f
                            offsetX = 0f
                            offsetY = 0f
                        },
                        modifier = Modifier.testTag("fullscreen_book_reset_zoom"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RestartAlt,
                            contentDescription = "重置缩放",
                            tint = InkBlack,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("fullscreen_book_close"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "关闭全屏原书页",
                            tint = InkBlack,
                        )
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = PaperBorder)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(0.dp))
                        .background(PaperWhite)
                        .pointerInput(activePage) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(0.8f, 4.5f)
                                scale = nextScale
                                if (nextScale > 1.02f) {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        }
                        .pointerInput(activePage) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.2f) {
                                        scale = 1f
                                        offsetX = 0f
                                        offsetY = 0f
                                    } else {
                                        scale = 2.2f
                                    }
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    when (val state = loadState) {
                        BookPageLoadState.Loading -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(color = InkBlack, strokeWidth = 2.5.dp)
                                Text(
                                    text = "正在渲染高清原书第 p.$activePage 页…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted,
                                )
                            }
                        }

                        is BookPageLoadState.Error -> {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkMuted,
                                modifier = Modifier.padding(24.dp),
                            )
                        }

                        is BookPageLoadState.Ready -> {
                            val bmp = state.bitmap
                            val aspect = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat())
                                .coerceIn(0.55f, 1.0f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(aspect)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        translationX = offsetX
                                        translationY = offsetY
                                    },
                            ) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "原书第 $activePage 页高清大图",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = PaperBorder)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val canPrev = activePage > BookPageRenderer.MIN_BOOK_PAGE
                    val canNext = activePage < BookPageRenderer.MAX_BOOK_PAGE
                    Surface(
                        onClick = { if (canPrev) activePage -= 1 },
                        enabled = canPrev,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("fullscreen_book_prev"),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF4F4F5),
                        border = BorderStroke(1.dp, PaperBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "上一页",
                                tint = if (canPrev) InkBlack else InkMuted.copy(alpha = 0.35f),
                            )
                            Text(
                                text = "上一页",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (canPrev) InkBlack else InkMuted.copy(alpha = 0.35f),
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.widthIn(min = 84.dp),
                    ) {
                        Text(
                            text = "p.$activePage",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = FormulaMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = InkBlack,
                        )
                        if (activePage != initialBookPage) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { activePage = BookPageRenderer.clampBookPage(initialBookPage) }
                                    .testTag("fullscreen_book_reset_page"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "回 p.$initialBookPage",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = InkMuted,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = { if (canNext) activePage += 1 },
                        enabled = canNext,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("fullscreen_book_next"),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF4F4F5),
                        border = BorderStroke(1.dp, PaperBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = "下一页",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (canNext) InkBlack else InkMuted.copy(alpha = 0.35f),
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "下一页",
                                tint = if (canNext) InkBlack else InkMuted.copy(alpha = 0.35f),
                            )
                        }
                    }
                }
            }
        }
    }
}
