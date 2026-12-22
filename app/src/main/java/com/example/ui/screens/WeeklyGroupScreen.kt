package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CurrencyFormat
import com.example.data.ExpenseEntry
import com.example.data.ExpenseSubItem
import com.example.data.UiState
import com.example.data.WeekSummary
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SummaryStatTile
import com.example.ui.theme.LocalLedgerColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeeklyGroupScreen(
    monthTitle: String,
    expense: ExpenseEntry,
    subItemsState: UiState<List<ExpenseSubItem>>,
    onBack: () -> Unit,
    onEditConfigClick: () -> Unit,
    onAddPurchaseClick: (weekNumber: Int) -> Unit,
    onEditPurchaseClick: (ExpenseSubItem) -> Unit
) {
    BackHandler(onBack = onBack)
    val ledger = LocalLedgerColors.current

    val weekCount = expense.weekCount.toInt().coerceIn(1, 12)
    val weeklyBudget = expense.weeklyBudget
    val totalBudget = weekCount * weeklyBudget

    var selectedWeek by remember(weekCount) { mutableIntStateOf(1) }
    val safeSelectedWeek = selectedWeek.coerceIn(1, weekCount)

    val allItems = (subItemsState as? UiState.Success)?.data.orEmpty()
    val totalSpent = allItems.sumOf { it.plannedAmount }
    val totalRemaining = totalBudget - totalSpent
    val overallProgress = if (totalBudget > 0.0) (totalSpent / totalBudget).toFloat().coerceIn(0f, 1f) else 0f

    // Build exact Excel cumulative breakdown:
    // Расходы, Остаток за неделю (= budget - spent), Остаток всего (cumulative sum)
    val weekSummaries = remember(allItems, weekCount, weeklyBudget) {
        var running = 0.0
        (1..weekCount).map { wk ->
            val wkItems = allItems.filter { it.weekNumber.toInt() == wk }
            val spent = wkItems.sumOf { it.plannedAmount }
            val remWeek = weeklyBudget - spent
            running += remWeek
            WeekSummary(
                weekNumber = wk,
                budget = weeklyBudget,
                spent = spent,
                remainingWeek = remWeek,
                cumulativeRemaining = running,
                items = wkItems
            )
        }
    }

    val currentWeek = weekSummaries.getOrElse(safeSelectedWeek - 1) {
        WeekSummary(safeSelectedWeek, weeklyBudget, 0.0, weeklyBudget, weeklyBudget, emptyList())
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = expense.title,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = monthTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onEditConfigClick,
                        modifier = Modifier.testTag("weekly_settings_button")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Настройки бюджета")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onAddPurchaseClick(safeSelectedWeek) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_weekly_purchase_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Добавить трату")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Overall weekly budget card
                item(key = "weekly_hero") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Brush.linearGradient(listOf(ledger.heroStart, ledger.heroEnd)))
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column {
                                    Text(
                                        text = "Остаток из бюджета",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ledger.heroMuted
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = CurrencyFormat.formatRub(totalRemaining),
                                        style = MaterialTheme.typography.displaySmall,
                                        color = if (totalRemaining < 0) MaterialTheme.colorScheme.errorContainer
                                        else ledger.heroContent
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ledger.heroAccent.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = "${CurrencyFormat.formatCompact(weeklyBudget)} ₽ / нед.",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ledger.heroAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { overallProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = ledger.heroAccent,
                                trackColor = ledger.heroContent.copy(alpha = 0.16f),
                                strokeCap = StrokeCap.Round
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Бюджет всего: ${CurrencyFormat.formatRub(totalBudget)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ledger.heroMuted
                                )
                                Text(
                                    text = "Потрачено: ${CurrencyFormat.formatRub(totalSpent)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = ledger.heroAccent
                                )
                            }
                        }
                    }
                }

                // Week selector tabs
                item(key = "week_selector") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items((1..weekCount).toList()) { wk ->
                            FilterChip(
                                selected = wk == safeSelectedWeek,
                                onClick = { selectedWeek = wk },
                                label = { Text("Неделя $wk") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("week_chip_$wk")
                            )
                        }
                    }
                }

                // Selected week KPI tiles
                item(key = "week_kpi_row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryStatTile(
                            label = "Расходы",
                            amount = currentWeek.spent,
                            accentColor = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatTile(
                            label = "Ост. недели",
                            amount = currentWeek.remainingWeek,
                            accentColor = if (currentWeek.remainingWeek < 0) MaterialTheme.colorScheme.error else ledger.positive,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatTile(
                            label = "Ост. всего",
                            amount = currentWeek.cumulativeRemaining,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Selected week purchases table
                item(key = "week_items_table") {
                    when (subItemsState) {
                        is UiState.Loading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) { CircularProgressIndicator() }
                        }
                        is UiState.Error -> {
                            EmptyStateCard(
                                icon = Icons.Rounded.DateRange,
                                title = "Ошибка загрузки",
                                message = subItemsState.message
                            )
                        }
                        is UiState.Success -> {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(ledger.tableHeaderBg)
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Неделя $safeSelectedWeek — Наименование",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Сумма",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (currentWeek.items.isEmpty()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "В этой неделе пока нет покупок",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "Остаток ${CurrencyFormat.formatRub(currentWeek.remainingWeek)} переходит дальше.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ledger.positive
                                            )
                                        }
                                    } else {
                                        currentWeek.items.forEachIndexed { idx, item ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(
                                                        if (idx % 2 == 1) ledger.tableZebraRow
                                                        else MaterialTheme.colorScheme.surface
                                                    )
                                                    .clickable { onEditPurchaseClick(item) }
                                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                                    .testTag("weekly_item_${item.id}"),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = item.title,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = CurrencyFormat.formatRub(item.plannedAmount),
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            if (idx < currentWeek.items.lastIndex) {
                                                HorizontalDivider(
                                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                                )
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(ledger.tableHeaderBg.copy(alpha = 0.8f))
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Расходы за неделю $safeSelectedWeek",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = CurrencyFormat.formatRub(currentWeek.spent),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // All weeks overview table (matches Excel rows 22-24)
                item(key = "all_weeks_overview") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text(
                                text = "Свод по всем неделям",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ledger.tableHeaderBg)
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "Неделя",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Расходы",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Ост. нед.",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Ост. всего",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            weekSummaries.forEachIndexed { idx, wk ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            when {
                                                wk.weekNumber == safeSelectedWeek -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                                idx % 2 == 1 -> ledger.tableZebraRow
                                                else -> MaterialTheme.colorScheme.surface
                                            }
                                        )
                                        .clickable { selectedWeek = wk.weekNumber }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Неделя ${wk.weekNumber}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = if (wk.weekNumber == safeSelectedWeek) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = CurrencyFormat.formatCompact(wk.spent),
                                        style = MaterialTheme.typography.bodySmall,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = CurrencyFormat.formatCompact(wk.remainingWeek),
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (wk.remainingWeek < 0) MaterialTheme.colorScheme.error else ledger.positive,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = CurrencyFormat.formatCompact(wk.cumulativeRemaining),
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (wk.cumulativeRemaining < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (idx < weekSummaries.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
