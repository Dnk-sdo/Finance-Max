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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LedgerTableHeader
import com.example.ui.theme.LocalLedgerColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemizedGroupScreen(
    monthTitle: String,
    expense: ExpenseEntry,
    subItemsState: UiState<List<ExpenseSubItem>>,
    onBack: () -> Unit,
    onEditGroupClick: () -> Unit,
    onAddItemClick: () -> Unit,
    onEditItemClick: (ExpenseSubItem) -> Unit,
    onTogglePaid: (ExpenseSubItem) -> Unit
) {
    BackHandler(onBack = onBack)
    val ledger = LocalLedgerColors.current

    val items = (subItemsState as? UiState.Success)?.data.orEmpty()
    val totalPlanned = items.sumOf { it.plannedAmount }
    val totalPaid = items.sumOf { it.paidAmount }
    val totalRemaining = totalPlanned - totalPaid
    val progress = if (totalPlanned > 0.0) (totalPaid / totalPlanned).toFloat().coerceIn(0f, 1f) else 0f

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
                        onClick = onEditGroupClick,
                        modifier = Modifier.testTag("group_settings_button")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Настройки группы")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddItemClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_subitem_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Добавить пункт")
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
                // Summary emerald card
                item(key = "group_summary") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Brush.linearGradient(listOf(ledger.heroStart, ledger.heroEnd)))
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                GroupStat("Всего", totalPlanned, ledger.heroContent)
                                GroupStat("Оплачено", totalPaid, ledger.heroAccent, Alignment.CenterHorizontally)
                                GroupStat("Осталось", totalRemaining, ledger.heroContent, Alignment.End)
                            }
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
                            Text(
                                text = "Итоги автоматически синхронизируются с общим списком расходов месяца.",
                                style = MaterialTheme.typography.labelSmall,
                                color = ledger.heroMuted
                            )
                        }
                    }
                }

                // Editable table
                item(key = "items_table") {
                    when (subItemsState) {
                        is UiState.Loading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) { CircularProgressIndicator() }
                        }
                        is UiState.Error -> {
                            EmptyStateCard(
                                icon = Icons.Rounded.ShoppingBag,
                                title = "Ошибка загрузки",
                                message = subItemsState.message
                            )
                        }
                        is UiState.Success -> {
                            if (items.isEmpty()) {
                                EmptyStateCard(
                                    icon = Icons.Rounded.ShoppingBag,
                                    title = "Список пока пуст",
                                    message = "Добавьте покупки в эту группу — плановая и оплаченная суммы посчитаются автоматически.",
                                    actionLabel = "Добавить пункт",
                                    onAction = onAddItemClick
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        LedgerTableHeader(
                                            firstColLabel = "Позиция",
                                            secondColLabel = "Всего",
                                            thirdColLabel = "Оплачено",
                                            fourthColLabel = "Осталось"
                                        )
                                        items.forEachIndexed { idx, item ->
                                            val isPaid = item.paidAmount >= item.plannedAmount && item.plannedAmount > 0.0
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(
                                                        if (idx % 2 == 1) ledger.tableZebraRow
                                                        else MaterialTheme.colorScheme.surface
                                                    )
                                                    .clickable { onEditItemClick(item) }
                                                    .padding(end = 14.dp, top = 4.dp, bottom = 4.dp)
                                                    .testTag("subitem_row_${item.id}"),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                IconButton(
                                                    onClick = { onTogglePaid(item) },
                                                    modifier = Modifier.testTag("toggle_paid_${item.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = if (isPaid) Icons.Rounded.CheckCircle
                                                        else Icons.Rounded.RadioButtonUnchecked,
                                                        contentDescription = if (isPaid) "Отметить неоплаченным" else "Отметить оплаченным",
                                                        tint = if (isPaid) ledger.positive
                                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = item.title,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = if (isPaid) MaterialTheme.colorScheme.onSurfaceVariant
                                                        else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1.5f).padding(end = 4.dp)
                                                    )
                                                    Text(
                                                        text = CurrencyFormat.formatCompact(item.plannedAmount),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        textAlign = TextAlign.End,
                                                        maxLines = 1,
                                                        modifier = Modifier.weight(0.9f)
                                                    )
                                                    Text(
                                                        text = CurrencyFormat.formatCompact(item.paidAmount),
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontWeight = if (item.paidAmount > 0) FontWeight.SemiBold else FontWeight.Normal
                                                        ),
                                                        color = if (item.paidAmount > 0) ledger.positive
                                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        textAlign = TextAlign.End,
                                                        maxLines = 1,
                                                        modifier = Modifier.weight(0.9f)
                                                    )
                                                    Text(
                                                        text = CurrencyFormat.formatCompact(item.remainingAmount),
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = when {
                                                            item.remainingAmount < 0 -> MaterialTheme.colorScheme.error
                                                            item.remainingAmount == 0.0 -> ledger.positive
                                                            else -> MaterialTheme.colorScheme.onSurface
                                                        },
                                                        textAlign = TextAlign.End,
                                                        maxLines = 1,
                                                        modifier = Modifier.weight(0.9f)
                                                    )
                                                }
                                            }
                                            if (idx < items.lastIndex) {
                                                HorizontalDivider(
                                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                                )
                                            }
                                        }

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(ledger.tableHeaderBg.copy(alpha = 0.8f))
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Всего (${items.size})",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                modifier = Modifier.weight(1.7f)
                                            )
                                            Text(
                                                text = CurrencyFormat.formatCompact(totalPlanned),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                textAlign = TextAlign.End,
                                                modifier = Modifier.weight(0.95f)
                                            )
                                            Text(
                                                text = CurrencyFormat.formatCompact(totalPaid),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = ledger.positive,
                                                textAlign = TextAlign.End,
                                                modifier = Modifier.weight(0.95f)
                                            )
                                            Text(
                                                text = CurrencyFormat.formatCompact(totalRemaining),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = if (totalRemaining < 0) MaterialTheme.colorScheme.error
                                                else MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.End,
                                                modifier = Modifier.weight(0.95f)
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
    }
}

@Composable
private fun GroupStat(
    label: String,
    amount: Double,
    color: androidx.compose.ui.graphics.Color,
    alignment: Alignment.Horizontal = Alignment.Start
) {
    val ledger = LocalLedgerColors.current
    Column(horizontalAlignment = alignment) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = ledger.heroMuted)
        Spacer(Modifier.height(2.dp))
        Text(
            text = CurrencyFormat.formatRub(amount),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = color
        )
    }
}
