package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MasteryStage
import com.example.data.seed.TextbookChapters
import com.example.ui.theme.ChapterPalette
import com.example.ui.theme.FormulaMonoFontFamily
import com.example.ui.theme.OrganicTheme

/**
 * 极简 Tokyo 蓝反应通式卡片：底物 → [试剂 / 条件] → 产物
 * 去除嵌套框噪点，采用清爽冷灰底 + 清晰线条箭头 + 柔和蓝色产物高亮。
 */
@Composable
fun ReactionEquationCard(
    substrate: String,
    reagentTop: String,
    conditionBottom: String,
    product: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val ext = OrganicTheme.extendedColors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = ext.formulaCardBackground,
        border = BorderStroke(1.dp, ext.formulaBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 14.dp else 18.dp, vertical = if (compact) 14.dp else 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EquationNode(
                label = "底物",
                formula = substrate,
                tint = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .height(44.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val arrowColor = MaterialTheme.colorScheme.primary
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val cx = size.width / 2f
                        drawLine(
                            color = arrowColor,
                            start = Offset(cx, 2.dp.toPx()),
                            end = Offset(cx, size.height - 5.dp.toPx()),
                            strokeWidth = 1.8.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        val head = Path().apply {
                            moveTo(cx - 5.5.dp.toPx(), size.height - 11.dp.toPx())
                            lineTo(cx, size.height - 2.5.dp.toPx())
                            lineTo(cx + 5.5.dp.toPx(), size.height - 11.dp.toPx())
                        }
                        drawPath(
                            path = head,
                            color = arrowColor,
                            style = Stroke(
                                width = 1.8.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = reagentTop,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FormulaMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = if (compact) 12.sp else 13.sp,
                            lineHeight = 18.sp,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (conditionBottom.isNotBlank()) {
                        Text(
                            text = conditionBottom,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FormulaMonoFontFamily,
                                fontSize = 11.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            EquationNode(
                label = "产物",
                formula = product,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                highlighted = true,
            )
        }
    }
}

@Composable
private fun EquationNode(
    label: String,
    formula: String,
    tint: Color,
    highlighted: Boolean = false,
) {
    val bg = if (highlighted) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = bg,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = tint.copy(alpha = 0.56f),
            )
            Text(
                text = formula,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FormulaMonoFontFamily,
                    fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                    lineHeight = 20.sp,
                ),
                color = tint,
                textAlign = TextAlign.Start,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun MasteryBadge(stage: MasteryStage, modifier: Modifier = Modifier) {
    val ext = OrganicTheme.extendedColors
    val (bg, fg) = when (stage) {
        MasteryStage.NEW -> MaterialTheme.colorScheme.surfaceContainer to MaterialTheme.colorScheme.onSurfaceVariant
        MasteryStage.LEARNING -> ext.warningContainer to ext.warning
        MasteryStage.REVIEWING -> ext.infoContainer to ext.info
        MasteryStage.MASTERED -> ext.successContainer to ext.success
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bg,
    ) {
        Text(
            text = stage.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = fg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun BookPageChip(chapterId: Int, bookPage: Int, modifier: Modifier = Modifier) {
    val chapter = TextbookChapters.getById(chapterId)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
            Text(
                text = "${chapter.numberLabel} · p.$bookPage",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FormulaMonoFontFamily,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun ImportanceStars(importance: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
        repeat(3) { index ->
            Icon(
                imageVector = if (index < importance) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = if (index < importance) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
            )
        }
    }
}

/**
 * 极简黑白左强调线口诀提示块
 */
@Composable
fun MnemonicCallout(
    mnemonic: String,
    summary: String? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(if (summary.isNullOrBlank()) 34.dp else 54.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "记忆口诀",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = mnemonic,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!summary.isNullOrBlank()) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
