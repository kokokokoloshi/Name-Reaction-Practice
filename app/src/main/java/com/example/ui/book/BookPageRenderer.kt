package com.example.ui.book

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * 原书《有机人名反应、试剂与规则（第二版）》高清 PDF 离线渲染引擎。
 *
 * 支持两种渲染模式：
 * 1. [renderReactionStrip]：按每条反应的精确起止坐标裁切正文（严格去除页眉页脚、上下条反应与「参考文献」），
 *    并自动进行像素级上下留白收紧与对称左右留白裁剪，供卡片背面与详情页无缝拼接展示。
 * 2. [renderBookPage]：原始整页高清渲染，供全屏模式下切换查看原书相邻页与完整版面。
 */
object BookPageRenderer {
    const val ASSET_PDF_NAME = "organic_book.pdf"
    private const val CACHED_PDF_FILENAME = "organic_book_2nd_ed.pdf"
    const val BOOK_TO_PDF_OFFSET = 10
    const val MIN_BOOK_PAGE = 1
    const val MAX_BOOK_PAGE = 846
    const val TOTAL_PDF_PAGES = 857

    private const val PREVIEW_TARGET_WIDTH_PX = 1080
    private const val FULLSCREEN_TARGET_WIDTH_PX = 1600
    private const val SLICE_SIDE_CROP_FRAC = 0.048f

    private val renderMutex = Mutex()
    private var fileDescriptor: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null

    // 以 KB 为单位的线程安全位图 LRU 缓存（上限 36 MB，兼顾跨页无缝拼接缓存与内存安全）
    private val bitmapCache = object : LruCache<String, Bitmap>(36 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.byteCount / 1024).coerceAtLeast(1)
    }

    fun bookPageToPdfIndex(bookPage: Int): Int =
        (bookPage + BOOK_TO_PDF_OFFSET).coerceIn(0, TOTAL_PDF_PAGES - 1)

    fun clampBookPage(bookPage: Int): Int =
        bookPage.coerceIn(MIN_BOOK_PAGE, MAX_BOOK_PAGE)

    fun getCachedPage(bookPage: Int, highRes: Boolean): Bitmap? {
        val clamped = clampBookPage(bookPage)
        val key = pageCacheKey(clamped, highRes)
        return bitmapCache.get(key)?.takeIf { !it.isRecycled }
    }

    fun getCachedReactionStrip(
        reactionId: String,
        fallbackBookPage: Int,
        highRes: Boolean = false,
        maxSlices: Int? = null,
    ): List<Bitmap>? {
        val allSlices = BookReactionSpans.getSlices(reactionId, fallbackBookPage)
        val slices = if (maxSlices != null) allSlices.take(maxSlices) else allSlices
        if (slices.isEmpty()) return null
        val bitmaps = ArrayList<Bitmap>(slices.size)
        for (idx in slices.indices) {
            val slice = slices[idx]
            val key = sliceCacheKey(
                slice = slice,
                highRes = highRes,
                isFirst = idx == 0,
                isLast = idx == slices.lastIndex,
            )
            val bmp = bitmapCache.get(key)?.takeIf { !it.isRecycled } ?: return null
            bitmaps.add(bmp)
        }
        return bitmaps
    }

    suspend fun renderReactionStrip(
        context: Context,
        reactionId: String,
        fallbackBookPage: Int,
        highRes: Boolean = false,
        maxSlices: Int? = null,
    ): Result<List<Bitmap>> = withContext(Dispatchers.IO) {
        getCachedReactionStrip(reactionId, fallbackBookPage, highRes, maxSlices)?.let { cached ->
            return@withContext Result.success(cached)
        }

        runCatching {
            val allSlices = BookReactionSpans.getSlices(reactionId, fallbackBookPage)
            val slices = if (maxSlices != null) allSlices.take(maxSlices) else allSlices
            val result = ArrayList<Bitmap>(slices.size)

            for (idx in slices.indices) {
                val slice = slices[idx]
                val isFirst = idx == 0
                val isLast = idx == slices.lastIndex
                val bmp = renderSliceInternal(
                    context = context.applicationContext,
                    slice = slice,
                    highRes = highRes,
                    isFirst = isFirst,
                    isLast = isLast,
                )
                if (bmp != null) {
                    result.add(bmp)
                }
            }

            if (result.isEmpty()) {
                // 极端情况兜底：若精确切片全为空白，退回该页去页眉正文区
                val fallbackSlice = PdfPageSlice(
                    pdfIndex = bookPageToPdfIndex(clampBookPage(fallbackBookPage)),
                    topFrac = BookReactionSpans.DEFAULT_TOP_FRAC,
                    bottomFrac = BookReactionSpans.DEFAULT_BOTTOM_FRAC,
                )
                renderSliceInternal(
                    context = context.applicationContext,
                    slice = fallbackSlice,
                    highRes = highRes,
                    isFirst = true,
                    isLast = true,
                )?.let { result.add(it) }
            }

            require(result.isNotEmpty()) { "未能提取到该反应的原书正文图像" }
            result
        }
    }

    suspend fun renderBookPage(
        context: Context,
        bookPage: Int,
        highRes: Boolean = false,
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        val clamped = clampBookPage(bookPage)
        val key = pageCacheKey(clamped, highRes)

        bitmapCache.get(key)?.takeIf { !it.isRecycled }?.let { cached ->
            return@withContext Result.success(cached)
        }

        runCatching {
            renderMutex.withLock {
                bitmapCache.get(key)?.takeIf { !it.isRecycled }?.let { return@withLock it }

                val renderer = ensureRendererLocked(context.applicationContext)
                val pdfIndex = bookPageToPdfIndex(clamped).coerceIn(0, renderer.pageCount - 1)

                renderer.openPage(pdfIndex).use { page ->
                    val targetWidth = if (highRes) FULLSCREEN_TARGET_WIDTH_PX else PREVIEW_TARGET_WIDTH_PX
                    val scale = targetWidth.toFloat() / page.width.coerceAtLeast(1).toFloat()
                    val widthPx = targetWidth
                    val heightPx = (page.height * scale).toInt().coerceAtLeast(1)

                    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmapCache.put(key, bitmap)
                    bitmap
                }
            }
        }
    }

    suspend fun prefetchNextPage(context: Context, currentBookPage: Int) {
        val next = currentBookPage + 1
        if (next <= MAX_BOOK_PAGE && getCachedPage(next, highRes = false) == null) {
            renderBookPage(context, next, highRes = false)
        }
    }

    private suspend fun renderSliceInternal(
        context: Context,
        slice: PdfPageSlice,
        highRes: Boolean,
        isFirst: Boolean,
        isLast: Boolean,
    ): Bitmap? {
        val key = sliceCacheKey(slice, highRes, isFirst, isLast)
        bitmapCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }

        return renderMutex.withLock {
            bitmapCache.get(key)?.takeIf { !it.isRecycled }?.let { return@withLock it }

            val renderer = ensureRendererLocked(context)
            val pdfIndex = slice.pdfIndex.coerceIn(0, renderer.pageCount - 1)
            val fullBitmap = renderer.openPage(pdfIndex).use { page ->
                val targetWidth = if (highRes) FULLSCREEN_TARGET_WIDTH_PX else PREVIEW_TARGET_WIDTH_PX
                val scale = targetWidth.toFloat() / page.width.coerceAtLeast(1).toFloat()
                val heightPx = (page.height * scale).toInt().coerceAtLeast(1)
                val bmp = Bitmap.createBitmap(targetWidth, heightPx, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bmp
            }

            try {
                val cropped = cropAndTrimWhiteMargins(
                    source = fullBitmap,
                    topFrac = slice.topFrac,
                    bottomFrac = slice.bottomFrac,
                    padTopPx = if (isFirst) (if (highRes) 26 else 18) else (if (highRes) 10 else 7),
                    padBottomPx = if (isLast) (if (highRes) 26 else 18) else (if (highRes) 10 else 7),
                )
                if (cropped != null) {
                    bitmapCache.put(key, cropped)
                }
                cropped
            } finally {
                if (!fullBitmap.isRecycled) {
                    fullBitmap.recycle()
                }
            }
        }
    }

    /**
     * 按起止比例裁切正文区，并快速扫描像素行收紧上下多余纯白空白，同时对左右外边距做统一对称裁剪，
     * 使跨页切片垂直零间距拼接后如同浑然一体的完整教材长页。
     */
    private fun cropAndTrimWhiteMargins(
        source: Bitmap,
        topFrac: Float,
        bottomFrac: Float,
        padTopPx: Int,
        padBottomPx: Int,
    ): Bitmap? {
        val width = source.width
        val height = source.height
        val leftPx = (width * SLICE_SIDE_CROP_FRAC).toInt().coerceIn(0, width / 5)
        val cropW = (width - leftPx * 2).coerceAtLeast(1)

        val rawTop = (height * topFrac).toInt().coerceIn(0, height - 1)
        val rawBottom = (height * bottomFrac).toInt().coerceIn(rawTop + 1, height)
        val bandH = rawBottom - rawTop
        if (bandH < 8) return null

        val rowPixels = IntArray(cropW)

        var firstInk = -1
        var y = rawTop
        while (y < rawBottom) {
            source.getPixels(rowPixels, 0, cropW, leftPx, y, cropW, 1)
            if (rowHasInk(rowPixels)) {
                firstInk = y
                break
            }
            y += 2
        }
        if (firstInk == -1) return null

        var lastInk = firstInk
        y = rawBottom - 1
        while (y >= firstInk) {
            source.getPixels(rowPixels, 0, cropW, leftPx, y, cropW, 1)
            if (rowHasInk(rowPixels)) {
                lastInk = y
                break
            }
            y -= 2
        }

        val finalTop = (firstInk - padTopPx).coerceAtLeast(rawTop)
        val finalBottom = (lastInk + padBottomPx + 1).coerceAtMost(rawBottom)
        val finalHeight = (finalBottom - finalTop).coerceAtLeast(1)
        if (finalHeight < 8) return null

        return Bitmap.createBitmap(source, leftPx, finalTop, cropW, finalHeight)
    }

    private fun rowHasInk(row: IntArray): Boolean {
        var x = 0
        val len = row.size
        while (x < len) {
            val pixel = row[x]
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF
            if (r < 244 || g < 244 || b < 244) {
                return true
            }
            x += 3
        }
        return false
    }

    private fun ensureRendererLocked(appContext: Context): PdfRenderer {
        pdfRenderer?.let { return it }

        val targetFile = File(appContext.filesDir, CACHED_PDF_FILENAME)
        if (!targetFile.exists() || targetFile.length() < 1_000_000L) {
            val tmpFile = File(appContext.filesDir, "$CACHED_PDF_FILENAME.tmp")
            appContext.assets.open(ASSET_PDF_NAME).use { input ->
                FileOutputStream(tmpFile).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            }
            if (targetFile.exists()) {
                targetFile.delete()
            }
            tmpFile.renameTo(targetFile)
        }

        val pfd = ParcelFileDescriptor.open(targetFile, ParcelFileDescriptor.MODE_READ_ONLY)
        val renderer = PdfRenderer(pfd)
        fileDescriptor = pfd
        pdfRenderer = renderer
        return renderer
    }

    private fun pageCacheKey(bookPage: Int, highRes: Boolean): String =
        "p_${bookPage}_${if (highRes) "hi" else "lo"}"

    private fun sliceCacheKey(
        slice: PdfPageSlice,
        highRes: Boolean,
        isFirst: Boolean,
        isLast: Boolean,
    ): String {
        val t = (slice.topFrac * 10000).toInt()
        val b = (slice.bottomFrac * 10000).toInt()
        val flags = (if (isFirst) 1 else 0) + (if (isLast) 2 else 0)
        return "s_${slice.pdfIndex}_${t}_${b}_${flags}_${if (highRes) "hi" else "lo"}"
    }
}
