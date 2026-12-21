package com.example

import com.example.data.model.EntryType
import com.example.data.model.MasteryStage
import com.example.data.model.QuizScope
import com.example.data.model.ReactionCard
import com.example.data.model.ReviewRating
import com.example.data.seed.SeedReactionsCatalog
import com.example.domain.QuizEngine
import com.example.domain.Sm2Scheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrganicLogicTest {

    @Test
    fun seedCatalogHasAll266CompleteEntriesAndValidLinks() {
        val entries = SeedReactionsCatalog.allEntries()
        assertEquals("总条目数应精确为 266", 266, entries.size)

        val expectedByChapter = mapOf(
            1 to 51,
            2 to 33,
            3 to 24,
            4 to 29,
            5 to 18,
            6 to 34,
            7 to 37,
            8 to 14,
            9 to 26,
        )
        val actualByChapter = entries.groupingBy { it.chapterId }.eachCount()
        assertEquals("各章条目数需与规划一致", expectedByChapter, actualByChapter)

        val ids = entries.map { it.id }
        val duplicates = ids.groupingBy { it }.eachCount().filter { it.value > 1 }
        assertTrue("存在重复 ID: $duplicates", duplicates.isEmpty())

        val idSet = ids.toSet()
        val brokenLinks = mutableListOf<String>()
        entries.forEach { e ->
            assertTrue("${e.id} 缺少中文名", e.nameZh.isNotBlank())
            assertTrue("${e.id} 缺少英文名", e.nameEn.isNotBlank())
            assertTrue("${e.id} 缺少底物", e.substrate.isNotBlank())
            assertTrue("${e.id} 缺少试剂", e.reagentTop.isNotBlank())
            assertTrue("${e.id} 缺少产物", e.product.isNotBlank())
            assertTrue("${e.id} 缺少口诀", e.mnemonic.isNotBlank())
            assertTrue("${e.id} 缺少转化总结", e.transformationSummary.isNotBlank())
            assertTrue("${e.id} 缺少应用说明", e.application.isNotBlank())
            assertTrue("${e.id} 缺少选择性与适用范围", e.selectivityAndScope.isNotBlank())
            assertTrue("${e.id} 页码应为正数", e.bookPage > 0)
            val steps = e.mechanismStepsPacked.split("||").filter { it.isNotBlank() }
            assertTrue("${e.id} 机理步骤少于 2 步", steps.size >= 2)
            val related = e.relatedIdsPacked.split(",").filter { it.isNotBlank() }
            related.forEach { target ->
                if (target !in idSet) {
                    brokenLinks += "${e.id} -> $target"
                }
            }
        }
        assertTrue("存在失效关联 ID: $brokenLinks", brokenLinks.isEmpty())
    }

    @Test
    fun sm2SchedulerSchedulesProgressionAndResetsOnAgain() {
        val now = 1_000_000_000L
        val firstGood = Sm2Scheduler.nextProgress("suzuki", null, ReviewRating.GOOD, now)
        assertEquals(1, firstGood.intervalDays)
        assertEquals(MasteryStage.LEARNING.name, firstGood.stage)

        val secondGood = Sm2Scheduler.nextProgress("suzuki", firstGood, ReviewRating.GOOD, now)
        assertEquals(6, secondGood.intervalDays)
        assertEquals(MasteryStage.REVIEWING.name, secondGood.stage)

        val thirdGood = Sm2Scheduler.nextProgress("suzuki", secondGood, ReviewRating.GOOD, now)
        assertTrue(thirdGood.intervalDays >= 14)
        assertEquals(MasteryStage.MASTERED.name, thirdGood.stage)

        val forgot = Sm2Scheduler.nextProgress("suzuki", thirdGood, ReviewRating.AGAIN, now)
        assertEquals(0, forgot.intervalDays)
        assertEquals(0, forgot.repetitions)
        assertEquals(1, forgot.wrongCount)
    }

    @Test
    fun quizEngineGeneratesUniqueValidQuestions() {
        val sampleCards = SeedReactionsCatalog.allEntries().map {
            ReactionCard(
                id = it.id,
                chapterId = it.chapterId,
                nameZh = it.nameZh,
                nameEn = it.nameEn,
                pinyinInitial = it.pinyinInitial,
                bookPage = it.bookPage,
                type = EntryType.valueOf(it.type),
                yearAuthorNote = it.yearAuthorNote,
                isChineseContribution = it.isChineseContribution,
                substrate = it.substrate,
                reagentTop = it.reagentTop,
                conditionBottom = it.conditionBottom,
                product = it.product,
                transformationSummary = it.transformationSummary,
                mechanismSteps = it.mechanismStepsPacked.split("||"),
                selectivityAndScope = it.selectivityAndScope,
                mnemonic = it.mnemonic,
                application = it.application,
                improvementNote = it.improvementNote,
                relatedIds = it.relatedIdsPacked.split(",").filter { s -> s.isNotBlank() },
                importance = it.importance,
            )
        }
        val quiz = QuizEngine.generateQuiz(
            allCards = sampleCards,
            scope = QuizScope.All,
            questionCount = 8,
        )
        assertEquals(8, quiz.size)
        quiz.forEach { q ->
            assertEquals(4, q.options.size)
            assertTrue(q.correctIndex in 0..3)
        }
    }

    @Test
    fun all266ReactionsMapToValidTextbookPdfPages() {
        val entries = SeedReactionsCatalog.allEntries()
        assertEquals(266, entries.size)

        entries.forEach { entry ->
            assertTrue(
                "${entry.id} 原书页码超出范围: ${entry.bookPage}",
                entry.bookPage in com.example.ui.book.BookPageRenderer.MIN_BOOK_PAGE..com.example.ui.book.BookPageRenderer.MAX_BOOK_PAGE,
            )
            val pdfIdx = com.example.ui.book.BookPageRenderer.bookPageToPdfIndex(entry.bookPage)
            assertTrue(
                "${entry.id} PDF 索引越界: $pdfIdx",
                pdfIdx in 0 until com.example.ui.book.BookPageRenderer.TOTAL_PDF_PAGES,
            )
        }

        // 校验代表性反应与原书目录精确页码一致
        val byId = entries.associateBy { it.id }
        assertEquals(2, byId["alder_ene"]?.bookPage)
        assertEquals(25, byId["claisen_cond"]?.bookPage)
        assertEquals(556, byId["paal_knorr"]?.bookPage)
        assertEquals(607, byId["ireland_claisen"]?.bookPage)
        assertEquals(638, byId["meyer_schuster"]?.bookPage)
        assertEquals(756, byId["eschenmoser_hydrazone"]?.bookPage)
        assertEquals(808, byId["zhou_spiro"]?.bookPage)
    }

    @Test
    fun all266ReactionsHaveCleanCroppedSeamlessBookSpans() {
        val entries = SeedReactionsCatalog.allEntries()
        assertEquals(266, entries.size)
        assertEquals(266, com.example.ui.book.BookReactionSpans.spansByReactionId.size)

        entries.forEach { entry ->
            val slices = com.example.ui.book.BookReactionSpans.spansByReactionId[entry.id]
            assertTrue("${entry.id} 缺少精确裁切坐标", !slices.isNullOrEmpty())
            slices!!.forEach { slice ->
                assertTrue(
                    "${entry.id} PDF 索引越界: ${slice.pdfIndex}",
                    slice.pdfIndex in 0 until com.example.ui.book.BookPageRenderer.TOTAL_PDF_PAGES,
                )
                assertTrue(
                    "${entry.id} 裁切纵坐标非法: ${slice.topFrac}..${slice.bottomFrac}",
                    slice.topFrac in 0f..1f && slice.bottomFrac in 0f..1f && (slice.bottomFrac - slice.topFrac) >= 0.03f,
                )
            }
            // 不含任何“华人贡献”残留文案
            assertTrue("${entry.id} yearAuthorNote 不应含华人贡献标签", !entry.yearAuthorNote.contains("华人贡献"))
        }

        // 抽检同页混排的典型反应，确保前一条反应的参考文献已被精准裁除
        val negishiFirst = com.example.ui.book.BookReactionSpans.getSlices("negishi", 89).first()
        assertEquals(99, negishiFirst.pdfIndex)
        assertTrue("Negishi 首片应从页面下半部开始，裁除上方 Mukaiyama 文献", negishiFirst.topFrac > 0.70f)

        val claisenLast = com.example.ui.book.BookReactionSpans.getSlices("claisen_cond", 25).last()
        assertTrue("Claisen 末片应在参考文献之前结束", claisenLast.bottomFrac < 0.50f)

        val stobbeFirst = com.example.ui.book.BookReactionSpans.getSlices("stobbe", 249).first()
        assertEquals(259, stobbeFirst.pdfIndex)
        assertTrue("Stobbe 首片应裁除上方 Shapiro 参考文献", stobbeFirst.topFrac > 0.25f)

        val chenFirst = com.example.ui.book.BookReactionSpans.getSlices("chen_qingyun", 739).first()
        assertEquals(749, chenFirst.pdfIndex)
        assertTrue("陈庆云试剂首片应裁除上方 Cannizzaro 参考文献", chenFirst.topFrac > 0.50f)
    }
}
