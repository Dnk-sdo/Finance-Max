package com.example.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CurrencyFormat
import com.example.data.MonthBudget
import com.example.ui.theme.LocalLedgerColors

@Composable
fun MonthHeroBalanceCard(
    month: MonthBudget,
    modifier: Modifier = Modifier
) {
    val ledger = LocalLedgerColors.current
    val progress = if (month.totalPlannedExpense > 0.0) {
        (month.totalPaidExpense / month.totalPlannedExpense).toFloat().coerceIn(0f, 1f)
    } else 0f
    val pctText = "${(progress * 100).toInt()}% оплачено"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(ledger.heroStart, ledger.heroEnd)
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = ledger.heroAccent.copy(alpha = 0.12f),
                radius = size.height * 0.85f,
                center = Offset(size.width * 0.96f, size.height * 0.06f),
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
                color = ledger.heroContent.copy(alpha = 0.05f),
                radius = size.height * 0.6f,
                center = Offset(size.width * 0.92f, size.height * 0.18f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Остаток на руках",
                        style = MaterialTheme.typography.labelLarge,
                        color = ledger.heroMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = CurrencyFormat.formatRub(month.remainingOnHand),
                        style = MaterialTheme.typography.displaySmall,
                        color = ledger.heroContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Доходы − оплаченные расходы",
                        style = MaterialTheme.typography.labelSmall,
                        color = ledger.heroMuted.copy(alpha = 0.85f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ledger.heroAccent.copy(alpha = 0.18f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "После плана",
                            style = MaterialTheme.typography.labelSmall,
                            color = ledger.heroAccent
                        )
                        Text(
                            text = CurrencyFormat.formatRub(
                                month.remainingIncomeAfterPlan,
                                showSign = true
                            ),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (month.remainingIncomeAfterPlan < 0) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                ledger.heroContent
                            },
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Выполнение плана расходов",
                    style = MaterialTheme.typography.labelMedium,
                    color = ledger.heroMuted
                )
                Text(
                    text = pctText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ledger.heroAccent
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = ledger.heroAccent,
                trackColor = ledger.heroContent.copy(alpha = 0.16f),
                strokeCap = StrokeCap.Round
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = ledger.heroContent.copy(alpha = 0.12f))
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroMetricCell(
                    label = "Доходы",
                    value = CurrencyFormat.formatCompact(month.totalIncome),
                    valueColor = ledger.heroAccent,
                    modifier = Modifier.weight(1f)
                )
                HeroMetricCell(
                    label = "План расх.",
                    value = CurrencyFormat.formatCompact(month.totalPlannedExpense),
                    valueColor = ledger.heroContent,
                    modifier = Modifier.weight(1f)
                )
                HeroMetricCell(
                    label = "Оплачено",
                    value = CurrencyFormat.formatCompact(month.totalPaidExpense),
                    valueColor = ledger.heroContent,
                    modifier = Modifier.weight(1f)
                )
                HeroMetricCell(
                    label = "Ост. расх.",
                    value = CurrencyFormat.formatCompact(month.remainingExpense),
                    valueColor = if (month.remainingExpense < 0) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        ledger.heroContent
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroMetricCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val ledger = LocalLedgerColors.current
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ledger.heroMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "$value ₽",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LedgerTableHeader(
    firstColLabel: String = "Статья",
    secondColLabel: String = "План",
    thirdColLabel: String = "Оплачено",
    fourthColLabel: String = "Остаток"
) {
    val ledger = LocalLedgerColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ledger.tableHeaderBg)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = firstColLabel,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1.7f),
            maxLines = 1
        )
        Text(
            text = secondColLabel,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.95f),
            maxLines = 1
        )
        Text(
            text = thirdColLabel,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.95f),
            maxLines = 1
        )
        Text(
            text = fourthColLabel,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.95f),
            maxLines = 1
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun SummaryStatTile(
    label: String,
    amount: Double,
    accentColor: Color,
    modifier: Modifier = Modifier,
    showSign: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(accentColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = CurrencyFormat.formatRub(amount, showSign = showSign),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
