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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CurrencyFormat
import com.example.data.ExpenseEntry
import com.example.data.ExpenseSubItem
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.LocalLedgerColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmountsListGroupScreen(
    monthTitle: String,
    expense: ExpenseEntry,
    subItemsState: UiState<List<ExpenseSubItem>>,
    onBack: () -> Unit,
    onEditGroupClick: () -> Unit,
    onQuickAddAmount: (Double) -> Unit,
    onAddDialogClick: () -> Unit,
    onEditAmountClick: (ExpenseSubItem) -> Unit,
    onDeleteAmountClick: (ExpenseSubItem) -> Unit
) {
    BackHandler(onBack = onBack)
    val ledger = LocalLedgerColors.current

    val items = (subItemsState as? UiState.Success)?.data.orEmpty()
    val totalAmount = items.sumOf { it.paidAmount }

    var quickAmountText by remember(expense.id) { mutableStateOf("") }
    var quickError by remember(expense.id) { mutableStateOf<String?>(null) }

    fun submitQuickAdd() {
        val raw = quickAmountText.trim()
        val parsed = if (raw.isEmpty()) null else CurrencyFormat.parseAmount(raw)
        if (parsed == null || parsed <= 0.0) {
            quickError = "Введите сумму больше 0"
            return
        }
        onQuickAddAmount(parsed)
        quickAmountText = ""
        quickError = null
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
                onClick = onAddDialogClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_amount_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Добавить сумму")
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
                item(key = "amounts_summary") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Brush.linearGradient(listOf(ledger.heroStart, ledger.heroEnd)))
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Итого по списку",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ledger.heroMuted
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = CurrencyFormat.formatRub(totalAmount),
                                        style = MaterialTheme.typography.displaySmall,
                                        color = ledger.heroContent
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = ledger.heroContent.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "Записей: ${items.size}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = ledger.heroAccent,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Только суммы, без плана и названий — итог автоматически добавляется в расходы месяца.",
                                style = MaterialTheme.typography.labelSmall,
                                color = ledger.heroMuted
                            )
                        }
                    }
                }

                // Inline quick-add card
                item(key = "quick_add_amount") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = quickAmountText,
                                    onValueChange = {
                                        quickAmountText = it
                                        quickError = null
                                    },
                                    label = { Text("Новая сумма, ₽") },
                                    singleLine = true,
                                    isError = quickError != null,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Decimal,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { submitQuickAdd() }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_amount_input")
                                )
                                Button(
                                    onClick = ::submitQuickAdd,
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("quick_add_amount_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Добавить")
                                }
                            }
                            if (quickError != null) {
                                Text(
                                    text = quickError!!,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Amounts list
                item(key = "amounts_list") {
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
                                icon = Icons.Rounded.Payments,
                                title = "Ошибка загрузки",
                                message = subItemsState.message
                            )
                        }

                        is UiState.Success -> {
                            if (items.isEmpty()) {
                                EmptyStateCard(
                                    icon = Icons.Rounded.Payments,
                                    title = "Список сумм пуст",
                                    message = "Введите первую сумму выше — она сразу прибавится к общему итогу группы."
                                )
                            } else {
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
                                                text = "№",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "Сумма",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(end = 36.dp)
                                            )
                                        }

                                        items.forEachIndexed { idx, item ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(
                                                        if (idx % 2 == 1) ledger.tableZebraRow
                                                        else MaterialTheme.colorScheme.surface
                                                    )
                                                    .clickable { onEditAmountClick(item) }
                                                    .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                                    .testTag("amount_row_${item.id}"),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                                ) {
                                                    Text(
                                                        text = "${idx + 1}",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                    )
                                                }
                                                Spacer(Modifier.width(12.dp))
                                                Text(
                                                    text = CurrencyFormat.formatRub(item.paidAmount),
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(
                                                    onClick = { onDeleteAmountClick(item) },
                                                    modifier = Modifier.testTag("delete_amount_${item.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Удалить сумму",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(20.dp)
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
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Всего (${items.size})",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = CurrencyFormat.formatRub(totalAmount),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = ledger.positive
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
