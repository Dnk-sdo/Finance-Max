package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.CurrencyFormat
import com.example.data.ExpenseEntry
import com.example.data.ExpenseKind
import com.example.data.ExpenseSubItem
import com.example.data.IncomeEntry
import com.example.data.MonthBudget
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LedgerTableHeader
import com.example.ui.components.MonthHeroBalanceCard
import com.example.ui.theme.LocalLedgerColors

@Composable
fun MonthDashboardScreen(
    monthsState: UiState<List<MonthBudget>>,
    activeMonth: MonthBudget?,
    incomesState: UiState<List<IncomeEntry>>,
    expensesState: UiState<List<ExpenseEntry>>,
    monthSubItemsByExpense: Map<String, List<ExpenseSubItem>>,
    onSelectMonth: (String) -> Unit,
    onCreateMonthClick: () -> Unit,
    onDeleteMonthClick: (MonthBudget) -> Unit,
    onAddIncomeClick: () -> Unit,
    onEditIncomeClick: (IncomeEntry) -> Unit,
    onAddExpenseClick: () -> Unit,
    onExpenseClick: (ExpenseEntry) -> Unit,
    onOpenGroupDetail: (ExpenseEntry) -> Unit,
    onAddInlineSubItem: (ExpenseEntry) -> Unit,
    onEditInlineSubItem: (ExpenseEntry, ExpenseSubItem) -> Unit,
    onReorderExpenses: (List<String>) -> Unit,
    onMergeExpensesRequest: (selectedIds: List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val ledger = LocalLedgerColors.current
    val haptics = LocalHapticFeedback.current
    var isReorderMode by remember(activeMonth?.id) { mutableStateOf(false) }
    var isMergeMode by remember(activeMonth?.id) { mutableStateOf(false) }
    var selectedForMerge by remember(activeMonth?.id) { mutableStateOf<Set<String>>(emptySet()) }
    var expandedGroupIds by remember(activeMonth?.id) { mutableStateOf<Set<String>>(emptySet()) }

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
                    icon = Icons.Rounded.CalendarMonth,
                    title = "Не удалось загрузить данные",
                    message = monthsState.message
                )
            }
        }
        is UiState.Success -> {
            val months = monthsState.data
            if (months.isEmpty() || activeMonth == null) {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateCard(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "Добавьте первый месяц",
                        message = "Создайте бюджет месяца, чтобы вести учёт доходов, расходов и недельного лимита.",
                        actionLabel = "Создать месяц",
                        onAction = onCreateMonthClick,
                        modifier = Modifier.widthIn(max = 460.dp)
                    )
                }
                return
            }

            val incomes = (incomesState as? UiState.Success)?.data.orEmpty()
            val expenses = (expensesState as? UiState.Success)?.data.orEmpty()

            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Month switcher strip
                    item(key = "month_strip") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                items(months, key = { it.id }) { m ->
                                    FilterChip(
                                        selected = m.id == activeMonth.id,
                                        onClick = { onSelectMonth(m.id) },
                                        label = {
                                            Text(
                                                text = m.title,
                                                maxLines = 1
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier.testTag("month_chip_${m.id}")
                                    )
                                }
                            }
                            IconButton(
                                onClick = onCreateMonthClick,
                                modifier = Modifier.testTag("add_month_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Новый месяц",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Hero Balance Card
                    item(key = "hero_card") {
                        MonthHeroBalanceCard(month = activeMonth)
                    }

                    // Expenses Table Section
                    item(key = "expenses_section") {
                        var localOrder by remember(activeMonth.id) { mutableStateOf(expenses) }
                        var draggedExpenseId by remember { mutableStateOf<String?>(null) }
                        var dragOffsetY by remember { mutableFloatStateOf(0f) }
                        val rowHeights = remember { mutableStateMapOf<String, Int>() }
                        val latestOnReorder by rememberUpdatedState(onReorderExpenses)

                        LaunchedEffect(expenses, draggedExpenseId) {
                            if (draggedExpenseId == null) {
                                localOrder = expenses
                            }
                        }
                        LaunchedEffect(expenses.size) {
                            if (expenses.size < 2 && isReorderMode) {
                                isReorderMode = false
                            }
                        }

                        LaunchedEffect(expenses) {
                            val validIds = expenses
                                .filter { it.expenseKind != ExpenseKind.WEEKLY }
                                .map { it.id }
                                .toSet()
                            selectedForMerge = selectedForMerge.intersect(validIds)
                            if (validIds.size < 2 && isMergeMode) {
                                isMergeMode = false
                                selectedForMerge = emptySet()
                            }
                        }

                        val mergeableCount = expenses.count { it.expenseKind != ExpenseKind.WEEKLY }
                        val hasUnselectedItemized = expenses.any {
                            it.expenseKind == ExpenseKind.ITEMIZED && it.id !in selectedForMerge
                        }
                        val canConfirmMerge = selectedForMerge.size >= 2 ||
                            (selectedForMerge.size == 1 && hasUnselectedItemized)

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
                                        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Расходы",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isMergeMode) {
                                            TextButton(
                                                onClick = {
                                                    isMergeMode = false
                                                    selectedForMerge = emptySet()
                                                },
                                                modifier = Modifier.testTag("cancel_merge_mode_button")
                                            ) {
                                                Text("Отмена")
                                            }
                                        } else if (isReorderMode) {
                                            TextButton(
                                                onClick = { isReorderMode = false },
                                                modifier = Modifier.testTag("toggle_reorder_expenses_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text("Готово")
                                            }
                                        } else {
                                            if (mergeableCount >= 2) {
                                                IconButton(
                                                    onClick = {
                                                        selectedForMerge = emptySet()
                                                        isMergeMode = true
                                                    },
                                                    modifier = Modifier.testTag("toggle_merge_expenses_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CreateNewFolder,
                                                        contentDescription = "Объединить в группу",
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                            if (expenses.size >= 2) {
                                                IconButton(
                                                    onClick = { isReorderMode = true },
                                                    modifier = Modifier.testTag("toggle_reorder_expenses_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.SwapVert,
                                                        contentDescription = "Изменить порядок",
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                            TextButton(
                                                onClick = onAddExpenseClick,
                                                modifier = Modifier.testTag("add_expense_inline_button")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Add,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text("Добавить")
                                            }
                                        }
                                    }
                                }

                                if (isMergeMode) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                                            .padding(horizontal = 16.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = "Выберите статьи для объединения (выбрано: ${selectedForMerge.size})",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                } else if (isReorderMode) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                                            .padding(horizontal = 16.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = "Потяните за значок слева или используйте стрелки, чтобы изменить порядок",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                } else {
                                    LedgerTableHeader(
                                        firstColLabel = "Статья",
                                        secondColLabel = "План",
                                        thirdColLabel = "Оплачено",
                                        fourthColLabel = "Остаток"
                                    )
                                }

                                if (expenses.isEmpty()) {
                                    Text(
                                        text = "Пока нет статей расходов. Нажмите «Добавить».",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp)
                                    )
                                } else if (isMergeMode) {
                                    expenses.forEachIndexed { index, exp ->
                                        val isWeekly = exp.expenseKind == ExpenseKind.WEEKLY
                                        val isSelected = exp.id in selectedForMerge
                                        SelectableExpenseRow(
                                            expense = exp,
                                            zebra = index % 2 == 1,
                                            checked = isSelected,
                                            enabled = !isWeekly,
                                            onToggle = {
                                                selectedForMerge = if (isSelected) {
                                                    selectedForMerge - exp.id
                                                } else {
                                                    selectedForMerge + exp.id
                                                }
                                            }
                                        )
                                        if (index < expenses.lastIndex) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                            )
                                        }
                                    }
                                } else if (isReorderMode) {
                                    localOrder.forEachIndexed { index, exp ->
                                        key(exp.id) {
                                            val isDragging = draggedExpenseId == exp.id
                                            ReorderableExpenseRow(
                                                expense = exp,
                                                zebra = index % 2 == 1,
                                                isDragging = isDragging,
                                                dragOffsetY = if (isDragging) dragOffsetY else 0f,
                                                canMoveUp = index > 0,
                                                canMoveDown = index < localOrder.lastIndex,
                                                onRowMeasured = { h -> rowHeights[exp.id] = h },
                                                onMoveUp = {
                                                    val curIdx = localOrder.indexOfFirst { it.id == exp.id }
                                                    if (curIdx > 0) {
                                                        val updated = localOrder.toMutableList()
                                                        val item = updated.removeAt(curIdx)
                                                        updated.add(curIdx - 1, item)
                                                        localOrder = updated
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        latestOnReorder(updated.map { it.id })
                                                    }
                                                },
                                                onMoveDown = {
                                                    val curIdx = localOrder.indexOfFirst { it.id == exp.id }
                                                    if (curIdx in 0 until localOrder.lastIndex) {
                                                        val updated = localOrder.toMutableList()
                                                        val item = updated.removeAt(curIdx)
                                                        updated.add(curIdx + 1, item)
                                                        localOrder = updated
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        latestOnReorder(updated.map { it.id })
                                                    }
                                                },
                                                onDragStart = {
                                                    draggedExpenseId = exp.id
                                                    dragOffsetY = 0f
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                },
                                                onVerticalDrag = { deltaY ->
                                                    if (draggedExpenseId != exp.id) return@ReorderableExpenseRow
                                                    dragOffsetY += deltaY
                                                    val curIdx = localOrder.indexOfFirst { it.id == exp.id }
                                                    if (curIdx < 0) return@ReorderableExpenseRow

                                                    if (dragOffsetY > 0f && curIdx < localOrder.lastIndex) {
                                                        val nextId = localOrder[curIdx + 1].id
                                                        val nextHeight = (rowHeights[nextId] ?: 140).toFloat()
                                                        if (dragOffsetY >= nextHeight * 0.55f) {
                                                            val updated = localOrder.toMutableList()
                                                            val item = updated.removeAt(curIdx)
                                                            updated.add(curIdx + 1, item)
                                                            localOrder = updated
                                                            dragOffsetY -= nextHeight
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                    } else if (dragOffsetY < 0f && curIdx > 0) {
                                                        val prevId = localOrder[curIdx - 1].id
                                                        val prevHeight = (rowHeights[prevId] ?: 140).toFloat()
                                                        if (-dragOffsetY >= prevHeight * 0.55f) {
                                                            val updated = localOrder.toMutableList()
                                                            val item = updated.removeAt(curIdx)
                                                            updated.add(curIdx - 1, item)
                                                            localOrder = updated
                                                            dragOffsetY += prevHeight
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                    }
                                                },
                                                onDragEnd = {
                                                    if (draggedExpenseId == exp.id) {
                                                        val finalIds = localOrder.map { it.id }
                                                        draggedExpenseId = null
                                                        dragOffsetY = 0f
                                                        latestOnReorder(finalIds)
                                                    }
                                                }
                                            )
                                        }
                                        if (index < localOrder.lastIndex) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                            )
                                        }
                                    }
                                } else {
                                    expenses.forEachIndexed { index, exp ->
                                        val isGroup = exp.expenseKind != ExpenseKind.SIMPLE
                                        val isExpanded = isGroup && exp.id in expandedGroupIds
                                        val subItems = if (isGroup) monthSubItemsByExpense[exp.id].orEmpty() else emptyList()

                                        ExpenseLedgerRow(
                                            expense = exp,
                                            zebra = index % 2 == 1,
                                            subItemsCount = subItems.size,
                                            isExpanded = isExpanded,
                                            onClick = { onExpenseClick(exp) },
                                            onToggleExpand = {
                                                expandedGroupIds = if (isExpanded) {
                                                    expandedGroupIds - exp.id
                                                } else {
                                                    expandedGroupIds + exp.id
                                                }
                                            }
                                        )
                                        if (isGroup) {
                                            AnimatedVisibility(
                                                visible = isExpanded,
                                                enter = expandVertically(),
                                                exit = shrinkVertically()
                                            ) {
                                                ExpandedGroupSubItems(
                                                    expense = exp,
                                                    subItems = subItems,
                                                    onSubItemClick = { item -> onEditInlineSubItem(exp, item) },
                                                    onAddClick = { onAddInlineSubItem(exp) },
                                                    onOpenGroupClick = { onOpenGroupDetail(exp) }
                                                )
                                            }
                                        }
                                        if (index < expenses.lastIndex) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                            )
                                        }
                                    }
                                }

                                // Expenses total row (or merge action bar)
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                if (isMergeMode) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(ledger.tableHeaderBg.copy(alpha = 0.8f))
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                isMergeMode = false
                                                selectedForMerge = emptySet()
                                            },
                                            modifier = Modifier.weight(0.9f)
                                        ) {
                                            Text("Отмена", maxLines = 1)
                                        }
                                        Button(
                                            onClick = {
                                                val ids = selectedForMerge.toList()
                                                onMergeExpensesRequest(ids)
                                                isMergeMode = false
                                                selectedForMerge = emptySet()
                                            },
                                            enabled = canConfirmMerge,
                                            modifier = Modifier
                                                .weight(1.3f)
                                                .testTag("open_merge_dialog_button")
                                        ) {
                                            Text("Объединить (${selectedForMerge.size})", maxLines = 1)
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(ledger.tableHeaderBg.copy(alpha = 0.8f))
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Итого расходы",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1.7f)
                                        )
                                        Text(
                                            text = CurrencyFormat.formatCompact(activeMonth.totalPlannedExpense),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.End,
                                            maxLines = 1,
                                            modifier = Modifier.weight(0.95f)
                                        )
                                        Text(
                                            text = CurrencyFormat.formatCompact(activeMonth.totalPaidExpense),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = ledger.positive,
                                            textAlign = TextAlign.End,
                                            maxLines = 1,
                                            modifier = Modifier.weight(0.95f)
                                        )
                                        Text(
                                            text = CurrencyFormat.formatCompact(activeMonth.remainingExpense),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (activeMonth.remainingExpense < 0) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            textAlign = TextAlign.End,
                                            maxLines = 1,
                                            modifier = Modifier.weight(0.95f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Incomes Section
                    item(key = "incomes_section") {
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
                                        .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.TrendingUp,
                                            contentDescription = null,
                                            tint = ledger.positive,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Доходы",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    TextButton(
                                        onClick = onAddIncomeClick,
                                        modifier = Modifier.testTag("add_income_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Добавить")
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                if (incomes.isEmpty()) {
                                    Text(
                                        text = "Добавьте источники дохода вручную.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp)
                                    )
                                } else {
                                    incomes.forEachIndexed { idx, inc ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    if (idx % 2 == 1) ledger.tableZebraRow
                                                    else MaterialTheme.colorScheme.surface
                                                )
                                                .clickable { onEditIncomeClick(inc) }
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = inc.title,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = CurrencyFormat.formatRub(inc.amount),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (inc.amount > 0) ledger.positive
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (idx < incomes.lastIndex) {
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
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Итого доходы",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = CurrencyFormat.formatRub(activeMonth.totalIncome),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ledger.positive
                                    )
                                }
                            }
                        }
                    }

                    // Final Excel-equivalent calculation breakdown card
                    item(key = "final_summary_card") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Итоговый расчёт месяца",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                SummaryFormulaRow(
                                    title = "Сумма доходов",
                                    formula = null,
                                    amount = activeMonth.totalIncome,
                                    valueColor = ledger.positive
                                )
                                SummaryFormulaRow(
                                    title = "Оплачено расходов",
                                    formula = "Фактические траты",
                                    amount = activeMonth.totalPaidExpense,
                                    valueColor = MaterialTheme.colorScheme.onSurface
                                )
                                SummaryFormulaRow(
                                    title = "Остаток расходов",
                                    formula = "План − фактические",
                                    amount = activeMonth.remainingExpense,
                                    valueColor = if (activeMonth.remainingExpense < 0) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                SummaryFormulaRow(
                                    title = "Остаток доходов",
                                    formula = "Доходы − плановые расходы",
                                    amount = activeMonth.remainingIncomeAfterPlan,
                                    valueColor = if (activeMonth.remainingIncomeAfterPlan < 0) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        ledger.positive
                                    },
                                    bold = true
                                )
                                SummaryFormulaRow(
                                    title = "Остаток на руках",
                                    formula = "Доходы − фактические расходы",
                                    amount = activeMonth.remainingOnHand,
                                    valueColor = if (activeMonth.remainingOnHand < 0) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    bold = true
                                )
                            }
                        }
                    }

                    // Month management footer
                    item(key = "delete_month_footer") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            TextButton(
                                onClick = { onDeleteMonthClick(activeMonth) }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Удалить «${activeMonth.title}»",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseLedgerRow(
    expense: ExpenseEntry,
    zebra: Boolean,
    subItemsCount: Int,
    isExpanded: Boolean,
    onClick: () -> Unit,
    onToggleExpand: () -> Unit
) {
    val ledger = LocalLedgerColors.current
    val kind = expense.expenseKind
    val isGroup = kind != ExpenseKind.SIMPLE
    val rowBg = when {
        isExpanded -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
        zebra -> ledger.tableZebraRow
        else -> MaterialTheme.colorScheme.surface
    }
    val remaining = expense.remainingAmount
    val remColor = when {
        remaining < 0 -> MaterialTheme.colorScheme.error
        remaining == 0.0 && expense.plannedAmount > 0 -> ledger.positive
        else -> MaterialTheme.colorScheme.onSurface
    }
    val arrowRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "group_expand_arrow"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .clickable(onClick = onClick)
            .padding(
                start = 14.dp,
                end = 14.dp,
                top = if (isGroup) 10.dp else 12.dp,
                bottom = if (isGroup) 2.dp else 12.dp
            )
            .testTag("expense_row_${expense.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1.7f).padding(end = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isGroup) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Icon(
                            imageVector = when (kind) {
                                ExpenseKind.ITEMIZED -> Icons.Rounded.ShoppingBag
                                ExpenseKind.AMOUNTS -> Icons.Rounded.Payments
                                else -> Icons.Rounded.DateRange
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = expense.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isGroup) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            if (isGroup) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onToggleExpand)
                        .testTag("toggle_expand_group_${expense.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isExpanded) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
                            )
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        val countSuffix = if (subItemsCount > 0) " ($subItemsCount)" else ""
                        Text(
                            text = when (kind) {
                                ExpenseKind.ITEMIZED -> "Список группы$countSuffix"
                                ExpenseKind.AMOUNTS -> "Список сумм$countSuffix"
                                else -> "${expense.weekCount} нед. × ${CurrencyFormat.formatCompact(expense.weeklyBudget)}$countSuffix"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = if (isExpanded) "Свернуть группу" else "Раскрыть группу",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(16.dp)
                                .rotate(arrowRotation)
                        )
                    }
                }
            }
        }

        Text(
            text = CurrencyFormat.formatCompact(expense.plannedAmount),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.weight(0.95f)
        )
        Text(
            text = CurrencyFormat.formatCompact(expense.paidAmount),
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (expense.paidAmount > 0) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (expense.paidAmount > 0) ledger.positive else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.weight(0.95f)
        )
        Text(
            text = CurrencyFormat.formatCompact(remaining),
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = remColor,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.weight(0.95f)
        )
    }
}

@Composable
private fun ExpandedGroupSubItems(
    expense: ExpenseEntry,
    subItems: List<ExpenseSubItem>,
    onSubItemClick: (ExpenseSubItem) -> Unit,
    onAddClick: () -> Unit,
    onOpenGroupClick: () -> Unit
) {
    val ledger = LocalLedgerColors.current
    val kind = expense.expenseKind

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        if (subItems.isEmpty()) {
            Text(
                text = "В группе пока нет пунктов",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 26.dp, end = 14.dp, top = 10.dp, bottom = 6.dp)
            )
        } else {
            subItems.forEachIndexed { idx, item ->
                val label = when (kind) {
                    ExpenseKind.AMOUNTS -> "Сумма №${idx + 1}"
                    ExpenseKind.WEEKLY -> if (item.weekNumber > 0) "Нед. ${item.weekNumber} • ${item.title}" else item.title
                    else -> item.title
                }
                val rem = item.remainingAmount

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSubItemClick(item) }
                        .padding(start = 14.dp, end = 14.dp, top = 9.dp, bottom = 9.dp)
                        .testTag("inline_subitem_${item.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1.7f).padding(end = 6.dp)
                    )
                    Text(
                        text = if (kind == ExpenseKind.ITEMIZED) CurrencyFormat.formatCompact(item.plannedAmount) else "—",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        modifier = Modifier.weight(0.95f)
                    )
                    Text(
                        text = CurrencyFormat.formatCompact(item.paidAmount),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (item.paidAmount > 0) FontWeight.Medium else FontWeight.Normal
                        ),
                        color = if (item.paidAmount > 0) ledger.positive else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        modifier = Modifier.weight(0.95f)
                    )
                    Text(
                        text = if (kind == ExpenseKind.ITEMIZED) CurrencyFormat.formatCompact(rem) else "—",
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            kind != ExpenseKind.ITEMIZED -> MaterialTheme.colorScheme.onSurfaceVariant
                            rem < 0 -> MaterialTheme.colorScheme.error
                            rem == 0.0 && item.plannedAmount > 0 -> ledger.positive
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        modifier = Modifier.weight(0.95f)
                    )
                }
                if (idx < subItems.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        modifier = Modifier.padding(start = 26.dp, end = 14.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onAddClick,
                modifier = Modifier.testTag("inline_add_subitem_${expense.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (kind == ExpenseKind.AMOUNTS) "Добавить сумму" else "Добавить пункт",
                    style = MaterialTheme.typography.labelMedium
                )
            }
            TextButton(
                onClick = onOpenGroupClick,
                modifier = Modifier.testTag("inline_open_group_${expense.id}")
            ) {
                Text(
                    text = "Открыть группу",
                    style = MaterialTheme.typography.labelMedium
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun SelectableExpenseRow(
    expense: ExpenseEntry,
    zebra: Boolean,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    val ledger = LocalLedgerColors.current
    val bgColor = when {
        checked -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        zebra -> ledger.tableZebraRow
        else -> MaterialTheme.colorScheme.surface
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor)
            .clickable(enabled = enabled, onClick = onToggle)
            .padding(start = 4.dp, end = 14.dp, top = 6.dp, bottom = 6.dp)
            .testTag("merge_select_row_${expense.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            enabled = enabled,
            onCheckedChange = if (enabled) { { onToggle() } } else null,
            modifier = Modifier.testTag("merge_checkbox_${expense.id}")
        )
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = expense.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!enabled) {
                Text(
                    text = "Еженедельную группу нельзя объединить",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            } else if (expense.expenseKind != ExpenseKind.SIMPLE) {
                Text(
                    text = if (expense.expenseKind == ExpenseKind.AMOUNTS) "Список сумм" else "Список группы",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = CurrencyFormat.formatRub(expense.plannedAmount),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
            if (expense.paidAmount > 0.0) {
                Text(
                    text = "опл. ${CurrencyFormat.formatCompact(expense.paidAmount)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (enabled) ledger.positive else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
private fun ReorderableExpenseRow(
    expense: ExpenseEntry,
    zebra: Boolean,
    isDragging: Boolean,
    dragOffsetY: Float,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onRowMeasured: (Int) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDragStart: () -> Unit,
    onVerticalDrag: (Float) -> Unit,
    onDragEnd: () -> Unit
) {
    val ledger = LocalLedgerColors.current
    val kind = expense.expenseKind
    val isGroup = kind != ExpenseKind.SIMPLE
    val bgColor = when {
        isDragging -> MaterialTheme.colorScheme.primaryContainer
        zebra -> ledger.tableZebraRow
        else -> MaterialTheme.colorScheme.surface
    }

    val latestDragStart by rememberUpdatedState(onDragStart)
    val latestVerticalDrag by rememberUpdatedState(onVerticalDrag)
    val latestDragEnd by rememberUpdatedState(onDragEnd)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 1f else 0f)
            .onSizeChanged { onRowMeasured(it.height) }
            .graphicsLayer {
                translationY = dragOffsetY
                shadowElevation = if (isDragging) 12f else 0f
            }
            .background(bgColor)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag("reorder_expense_row_${expense.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Drag handle with 48dp touch target
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .pointerInput(expense.id) {
                    detectVerticalDragGestures(
                        onDragStart = { latestDragStart() },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            latestVerticalDrag(dragAmount)
                        },
                        onDragEnd = { latestDragEnd() },
                        onDragCancel = { latestDragEnd() }
                    )
                }
                .testTag("drag_handle_${expense.id}")
        ) {
            Icon(
                imageVector = Icons.Rounded.DragHandle,
                contentDescription = "Перетащить «${expense.title}»",
                tint = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }

        Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isGroup) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Icon(
                            imageVector = when (kind) {
                                ExpenseKind.ITEMIZED -> Icons.Rounded.ShoppingBag
                                ExpenseKind.AMOUNTS -> Icons.Rounded.Payments
                                else -> Icons.Rounded.DateRange
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = expense.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isGroup || isDragging) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "План ${CurrencyFormat.formatRub(expense.plannedAmount)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        IconButton(
            onClick = onMoveUp,
            enabled = canMoveUp,
            modifier = Modifier.testTag("move_up_${expense.id}")
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowUp,
                contentDescription = "Переместить выше"
            )
        }
        IconButton(
            onClick = onMoveDown,
            enabled = canMoveDown,
            modifier = Modifier.testTag("move_down_${expense.id}")
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Переместить ниже"
            )
        }
    }
}

@Composable
private fun SummaryFormulaRow(
    title: String,
    formula: String?,
    amount: Double,
    valueColor: androidx.compose.ui.graphics.Color,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = if (bold) {
                    MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                } else {
                    MaterialTheme.typography.bodyMedium
                },
                color = MaterialTheme.colorScheme.onSurface
            )
            if (formula != null) {
                Text(
                    text = formula,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = CurrencyFormat.formatRub(amount),
            style = if (bold) {
                MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            } else {
                MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
            },
            color = valueColor
        )
    }
}
