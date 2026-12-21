package com.example.data.seed

import com.example.data.model.ChapterInfo

object TextbookChapters {
    val all: List<ChapterInfo> = listOf(
        ChapterInfo(
            id = 1,
            numberLabel = "第1篇",
            title = "碳-碳单键形成反应",
            englishSubtitle = "C–C Single Bond Formation",
            pageRange = "p.1–166",
            colorIndex = 0,
            description = "涵盖交叉偶联、羟醛/迈克尔加成、金属有机亲核加成等有机合成最核心的骨架构建方法。",
        ),
        ChapterInfo(
            id = 2,
            numberLabel = "第2篇",
            title = "碳-碳双键与三键形成",
            englishSubtitle = "C=C & C≡C Bond Formation",
            pageRange = "p.167–264",
            colorIndex = 1,
            description = "聚焦烯烃/炔烃/联烯构筑：Wittig 系列、Julia、复分解、消除及醛酮直接炔化策略。",
        ),
        ChapterInfo(
            id = 3,
            numberLabel = "第3篇",
            title = "碳-杂原子键形成反应",
            englishSubtitle = "C–Heteroatom Bond Formation",
            pageRange = "p.265–335",
            colorIndex = 2,
            description = "涵盖 C–N、C–O、C–B、C–S 及酰胺键偶联试剂与固相多肽合成等药物化学高频反应。",
        ),
        ChapterInfo(
            id = 4,
            numberLabel = "第4篇",
            title = "氧化反应",
            englishSubtitle = "Oxidation Reactions",
            pageRange = "p.337–418",
            colorIndex = 3,
            description = "从温和醇氧化（Swern/DMP）到不对称环氧化、双羟基化及 Baeyer-Villiger 扩环氧化。",
        ),
        ChapterInfo(
            id = 5,
            numberLabel = "第5篇",
            title = "还原反应",
            englishSubtitle = "Reduction Reactions",
            pageRange = "p.419–477",
            colorIndex = 4,
            description = "涵盖脱氧、羰基还原（含黄鸣龙改良）、化学选择性还原及不对称催化氢化工具箱。",
        ),
        ChapterInfo(
            id = 6,
            numberLabel = "第6篇",
            title = "环化反应",
            englishSubtitle = "Cyclization Reactions",
            pageRange = "p.479–579",
            colorIndex = 5,
            description = "聚焦周环反应、多组分杂环合成、吲哚/喹啉构筑及不对称有机催化环化。",
        ),
        ChapterInfo(
            id = 7,
            numberLabel = "第7篇",
            title = "重排反应",
            englishSubtitle = "Rearrangement Reactions",
            pageRange = "p.581–688",
            colorIndex = 6,
            description = "包含 [3,3]-σ 迁移、缺电子碳/氮迁移、环氧化重排及碳负离子重排等经典重排。",
        ),
        ChapterInfo(
            id = 8,
            numberLabel = "第8篇",
            title = "规则和模型",
            englishSubtitle = "Rules & Stereochemical Models",
            pageRange = "p.689–731",
            colorIndex = 7,
            description = "串联 Baldwin 成环规则、Felkin-Anh、Zimmerman-Traxler 等解释选择性的理论基石。",
        ),
        ChapterInfo(
            id = 9,
            numberLabel = "第9篇",
            title = "其它反应、试剂与配体",
            englishSubtitle = "Other Reactions, Reagents & Ligands",
            pageRange = "p.733–836",
            colorIndex = 8,
            description = "汇聚多组分反应、碎裂化、键能方程及多项国际影响深远的中国原创手性配体与试剂。",
        ),
    )

    private val byId = all.associateBy { it.id }

    fun getById(id: Int): ChapterInfo = byId[id] ?: all.first()
}
