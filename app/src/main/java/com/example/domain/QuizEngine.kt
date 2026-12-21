package com.example.domain

import com.example.data.model.QuizQuestion
import com.example.data.model.QuizQuestionType
import com.example.data.model.QuizScope
import com.example.data.model.ReactionCard
import com.example.data.seed.TextbookChapters
import kotlin.random.Random

object QuizEngine {

    fun filterPool(allCards: List<ReactionCard>, scope: QuizScope): List<ReactionCard> =
        when (scope) {
            QuizScope.All -> allCards
            is QuizScope.Chapter -> allCards.filter { it.chapterId == scope.chapterId }
            QuizScope.Bookmarked -> allCards.filter { it.isBookmarked }
            QuizScope.WrongBook -> allCards.filter { it.wrongCount > 0 }
        }

    fun generateQuiz(
        allCards: List<ReactionCard>,
        scope: QuizScope,
        questionCount: Int,
        enabledTypes: Set<QuizQuestionType> = QuizQuestionType.entries.toSet(),
        random: Random = Random.Default,
    ): List<QuizQuestion> {
        val pool = filterPool(allCards, scope)
        if (pool.isEmpty() || allCards.size < 4) return emptyList()

        val selectedTargets = pool.shuffled(random).take(questionCount.coerceAtMost(pool.size))
        val types = enabledTypes.ifEmpty { QuizQuestionType.entries.toSet() }.toList()

        return selectedTargets.mapIndexed { idx, target ->
            val qType = types[(idx + random.nextInt(types.size)) % types.size]
            buildQuestion(target, allCards, qType, random)
        }
    }

    fun generateForIds(
        allCards: List<ReactionCard>,
        targetIds: List<String>,
        enabledTypes: Set<QuizQuestionType> = QuizQuestionType.entries.toSet(),
        random: Random = Random.Default,
    ): List<QuizQuestion> {
        if (allCards.size < 4 || targetIds.isEmpty()) return emptyList()
        val idSet = targetIds.toSet()
        val targets = allCards.filter { it.id in idSet }.shuffled(random)
        val types = enabledTypes.ifEmpty { QuizQuestionType.entries.toSet() }.toList()
        return targets.mapIndexed { idx, target ->
            val qType = types[(idx + random.nextInt(types.size)) % types.size]
            buildQuestion(target, allCards, qType, random)
        }
    }

    private fun buildQuestion(
        target: ReactionCard,
        allCards: List<ReactionCard>,
        type: QuizQuestionType,
        random: Random,
    ): QuizQuestion {
        val distractors = pickDistractors(target, allCards, 3, random)
        val chapter = TextbookChapters.getById(target.chapterId)
        val bookRef = "${chapter.numberLabel} · p.${target.bookPage}"

        return when (type) {
            QuizQuestionType.NAME_TO_REAGENT -> {
                val correct = formatReagentOption(target)
                val optionTexts = (listOf(correct) + distractors.map { formatReagentOption(it) })
                    .distinct()
                    .toMutableList()
                while (optionTexts.size < 4) {
                    val extra = allCards.random(random)
                    val opt = formatReagentOption(extra)
                    if (opt !in optionTexts) optionTexts.add(opt)
                }
                val shuffled = optionTexts.take(4).shuffled(random)
                QuizQuestion(
                    reactionId = target.id,
                    type = type,
                    promptTitle = target.nameZh,
                    promptSubtitle = "${target.nameEn} · 请选择最匹配的关键试剂与条件",
                    options = shuffled,
                    correctIndex = shuffled.indexOf(correct),
                    explanation = "${target.transformationSummary}\n口诀：${target.mnemonic}",
                    bookRef = bookRef,
                    chapterId = target.chapterId,
                )
            }

            QuizQuestionType.EQUATION_TO_NAME -> {
                val correct = target.nameZh
                val shuffled = (listOf(target) + distractors).shuffled(random)
                QuizQuestion(
                    reactionId = target.id,
                    type = type,
                    promptTitle = "根据反应通式选择对应人名反应/试剂",
                    promptSubtitle = target.transformationSummary,
                    equationSubstrate = target.substrate,
                    equationReagent = target.reagentTop,
                    equationCondition = target.conditionBottom,
                    equationProduct = target.product,
                    options = shuffled.map { it.nameZh },
                    correctIndex = shuffled.indexOfFirst { it.id == target.id },
                    explanation = "${target.nameEn}（${target.yearAuthorNote}）\n口诀：${target.mnemonic}",
                    bookRef = bookRef,
                    chapterId = target.chapterId,
                )
            }

            QuizQuestionType.FEATURE_MATCH -> {
                val correct = target.nameZh
                val shuffled = (listOf(target) + distractors).shuffled(random)
                QuizQuestion(
                    reactionId = target.id,
                    type = type,
                    promptTitle = "以下口诀与特征最符合哪一项？",
                    promptSubtitle = "「${target.mnemonic}」\n${target.selectivityAndScope.take(68)}…",
                    options = shuffled.map { it.nameZh },
                    correctIndex = shuffled.indexOfFirst { it.id == target.id },
                    explanation = "${target.nameZh}（${target.nameEn}）：${target.reagentTop} / ${target.conditionBottom}",
                    bookRef = bookRef,
                    chapterId = target.chapterId,
                )
            }

            QuizQuestionType.CHAPTER_IDENTIFY -> {
                val correctChapterTitle = "${chapter.numberLabel}：${chapter.title}"
                val otherChapters = TextbookChapters.all
                    .filter { it.id != target.chapterId }
                    .shuffled(random)
                    .take(3)
                    .map { "${it.numberLabel}：${it.title}" }
                val shuffled = (listOf(correctChapterTitle) + otherChapters).shuffled(random)
                QuizQuestion(
                    reactionId = target.id,
                    type = type,
                    promptTitle = "「${target.nameZh}」收录在教材哪一篇？",
                    promptSubtitle = target.nameEn,
                    options = shuffled,
                    correctIndex = shuffled.indexOf(correctChapterTitle),
                    explanation = "原书位于 $bookRef。核心转化：${target.transformationSummary}",
                    bookRef = bookRef,
                    chapterId = target.chapterId,
                )
            }
        }
    }

    private fun pickDistractors(
        target: ReactionCard,
        allCards: List<ReactionCard>,
        count: Int,
        random: Random,
    ): List<ReactionCard> {
        val sameChapter = allCards.filter { it.id != target.id && it.chapterId == target.chapterId }
            .shuffled(random)
        val otherChapters = allCards.filter { it.id != target.id && it.chapterId != target.chapterId }
            .shuffled(random)
        return (sameChapter + otherChapters).take(count)
    }

    private fun formatReagentOption(card: ReactionCard): String {
        val top = card.reagentTop.take(34)
        val bot = card.conditionBottom.take(28)
        return if (bot.isBlank()) top else "$top | $bot"
    }
}
