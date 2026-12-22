package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.StackedBarChart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CurrencyFormat
import com.example.data.MonthBudget
import com.example.data.UiState
import com.example.data.shortMonthLabel
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SummaryStatTile
import com.example.ui.theme.LocalLedgerColors
import kotlin.math.max

@Composable
fun SummaryScreen(
    monthsState: UiState<List<MonthBudget>>,
    onOpenMonth: (String) -> Unit,
    onCreateMonthClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ledger = LocalLedgerColors.current

    when (monthsState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Rounded.StackedBarChart,
                    title = "Не удалось загрузить свод",
                    message = monthsState.message
                )
            }
        }
        is UiState.Success -> {
            val monthsDesc = monthsState.data
            if (monthsDesc.isEmpty()) {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateCard(
                        icon = Icons.Rounded.StackedBarChart,
                        title = "Пока нет данных для свода",
                        message = "Добавьте хотя бы один месяц, чтобы видеть общие доходы, расходы и остаток.",
                        actionLabel = "Создать месяц",
                        onAction = onCreateMonthClick,
                        modifier = Modifier.widthIn(max = 460.dp)
                    )
                }
                return
            }

            val totalIncome = monthsDesc.sumOf { it.totalIncome }
            val totalPlanned = monthsDesc.sumOf { it.totalPlannedExpense }
            val totalPaid = monthsDesc.sumOf { it.totalPaidExpense }
            val totalAfterPlan = totalIncome - totalPlanned
            val totalOnHand = totalIncome - totalPaid
            val monthsChrono = monthsDesc.sortedBy { it.sortOrder }.takeLast(6)

            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Grand total hero banner
                    item(key = "summary_hero") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(Brush.linearGradient(listOf(ledger.heroStart, ledger.heroEnd)))
                                .padding(20.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Свод за все месяцы (${monthsDesc.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ledger.heroMuted
                                )
                                Text(
                                    text = CurrencyFormat.formatRub(totalOnHand),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = ledger.heroContent
                                )
                                Text(
                                    text = "Общий остаток на руках (доходы − оплаченные расходы)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ledger.heroMuted
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Остаток после плана:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ledger.heroMuted
                                    )
                                    Text(
                                        text = CurrencyFormat.formatRub(totalAfterPlan, showSign = true),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (totalAfterPlan < 0) MaterialTheme.colorScheme.errorContainer
                                        else ledger.heroAccent
                                    )
                                }
                            }
                        }
                    }

                    // Aggregate KPI grid
                    item(key = "summary_kpis") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SummaryStatTile(
                                label = "Всего доходов",
                                amount = totalIncome,
                                accentColor = ledger.positive,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryStatTile(
                                label = "План расходов",
                                amount = totalPlanned,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SummaryStatTile(
                                label = "Оплачено",
                                amount = totalPaid,
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryStatTile(
                                label = "Остаток расходов",
                                amount = totalPlanned - totalPaid,
                                accentColor = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Custom Canvas bar chart comparing Income / Planned / Paid across months
                    item(key = "summary_chart") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Сравнение по месяцам",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    LegendDot("Доходы", ledger.positive)
                                    LegendDot("План", MaterialTheme.colorScheme.secondary)
                                    LegendDot("Оплачено", MaterialTheme.colorScheme.primary)
                                }
                                Spacer(Modifier.height(14.dp))
                                MonthlyComparisonBarChart(
                                    months = monthsChrono,
                                    incomeColor = ledger.positive,
                                    plannedColor = MaterialTheme.colorScheme.secondary,
                                    paidColor = MaterialTheme.colorScheme.primary,
                                    gridColor = MaterialTheme.colorScheme.outlineVariant
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceAround
                                ) {
                                    monthsChrono.forEach { m ->
                                        Text(
                                            text = shortMonthLabel(m.year, m.monthNumber),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Per-month table header
                    item(key = "summary_table_header") {
                        Text(
                            text = "Таблица по месяцам",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    items(monthsDesc, key = { it.id }) { m ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenMonth(m.id) }
                                .testTag("summary_month_${m.id}")
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = m.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = CurrencyFormat.formatRub(m.remainingOnHand),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (m.remainingOnHand < 0) MaterialTheme.colorScheme.error
                                            else MaterialTheme.colorScheme.primary
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = "Открыть месяц",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MonthCell("Доходы", m.totalIncome, ledger.positive, Modifier.weight(1f))
                                    MonthCell("План расх.", m.totalPlannedExpense, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                                    MonthCell("Оплачено", m.totalPaidExpense, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                                    MonthCell(
                                        "Ост. плана",
                                        m.remainingIncomeAfterPlan,
                                        if (m.remainingIncomeAfterPlan < 0) MaterialTheme.colorScheme.error else ledger.positive,
                                        Modifier.weight(1f)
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
private fun MonthlyComparisonBarChart(
    months: List<MonthBudget>,
    incomeColor: Color,
    plannedColor: Color,
    paidColor: Color,
    gridColor: Color
) {
    val maxVal = months.maxOfOrNull {
        max(it.totalIncome, max(it.totalPlannedExpense, it.totalPaidExpense))
    }?.takeIf { it > 0.0 } ?: 1.0

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
    ) {
        val h = size.height
        val w = size.width
        // Horizontal guide lines
        for (i in 0..3) {
            val y = h * (i / 3f)
            drawLine(
                color = gridColor.copy(alpha = 0.6f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val groupCount = months.size.coerceAtLeast(1)
        val groupWidth = w / groupCount
        val barWidth = (groupWidth * 0.2f).coerceAtMost(22.dp.toPx())
        val gap = (barWidth * 0.25f).coerceAtLeast(2.dp.toPx())
        val totalBarsWidth = barWidth * 3 + gap * 2

        months.forEachIndexed { idx, m ->
            val groupStart = idx * groupWidth + (groupWidth - totalBarsWidth) / 2f
            val values = listOf(
                m.totalIncome to incomeColor,
                m.totalPlannedExpense to plannedColor,
                m.totalPaidExpense to paidColor
            )
            values.forEachIndexed { bIdx, (v, color) ->
                val ratio = (v / maxVal).toFloat().coerceIn(0f, 1f)
                val barH = (h * ratio).coerceAtLeast(if (v > 0) 4.dp.toPx() else 0f)
                if (barH > 0f) {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(groupStart + bIdx * (barWidth + gap), h - barH),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MonthCell(
    label: String,
    value: Double,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = CurrencyFormat.formatCompact(value),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
