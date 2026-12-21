package com.example.data.seed

import com.example.data.local.ReactionEntity
import com.example.data.model.EntryType

internal fun reaction(
    id: String,
    chapterId: Int,
    nameZh: String,
    nameEn: String,
    pinyinInitial: String,
    bookPage: Int,
    type: EntryType = EntryType.REACTION,
    yearAuthorNote: String,
    isChineseContribution: Boolean = false,
    substrate: String,
    reagentTop: String,
    conditionBottom: String,
    product: String,
    transformationSummary: String,
    mechanismSteps: List<String>,
    selectivityAndScope: String,
    mnemonic: String,
    application: String,
    improvementNote: String = "经典条件成熟，可依底物电子效应微调配体与溶剂。",
    relatedIds: List<String> = emptyList(),
    importance: Int = 3,
): ReactionEntity = ReactionEntity(
    id = id,
    chapterId = chapterId,
    nameZh = nameZh,
    nameEn = nameEn,
    pinyinInitial = pinyinInitial.uppercase(),
    bookPage = bookPage,
    type = type.name,
    yearAuthorNote = yearAuthorNote,
    isChineseContribution = isChineseContribution,
    substrate = substrate,
    reagentTop = reagentTop,
    conditionBottom = conditionBottom,
    product = product,
    transformationSummary = transformationSummary,
    mechanismStepsPacked = mechanismSteps.joinToString("||"),
    selectivityAndScope = selectivityAndScope,
    mnemonic = mnemonic,
    application = application,
    improvementNote = improvementNote,
    relatedIdsPacked = relatedIds.joinToString(","),
    importance = importance,
)

object SeedReactionsCatalog {
    const val CURRENT_SEED_VERSION = 4

    fun allEntries(): List<ReactionEntity> =
        seedPart1Chapters1To3() +
            seedPart2Chapters4To6() +
            seedPart3Chapters7To9() +
            seedBonusEntries() +
            seedCh1Ext() +
            seedCh2Ext() +
            seedCh3Ext() +
            seedCh4Ext() +
            seedCh5Ch6Ext() +
            seedCh7Ext() +
            seedCh8Ch9Ext()
}
