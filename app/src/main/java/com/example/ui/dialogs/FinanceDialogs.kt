package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CurrencyFormat
import com.example.data.ExpenseEntry
import com.example.data.ExpenseKind
import com.example.data.ExpenseSubItem
import com.example.data.IncomeEntry
import com.example.data.MonthBudget
import com.example.data.RUSSIAN_MONTHS

@Composable
fun CreateMonthDialog(
    existingMonths: List<MonthBudget>,
    sourceMonth: MonthBudget?,
    onDismiss: () -> Unit,
    onCreate: (year: Int, monthNumber: Int, copyFromMonthId: String?) -> Unit
) {
    val defaultYear = sourceMonth?.let {
        if (it.monthNumber >= 12L) it.year.toInt() + 1 else it.year.toInt()
    } ?: 2027
    val defaultMonth = sourceMonth?.let {
        if (it.monthNumber >= 12L) 1 else it.monthNumber.toInt() + 1
    } ?: 1

    var selectedYear by remember { mutableIntStateOf(defaultYear) }
    var selectedMonth by remember { mutableIntStateOf(defaultMonth) }
    var copyTemplate by remember { mutableStateOf(sourceMonth != null) }

    val existsAlready = existingMonths.any {
        it.year.toInt() == selectedYear && it.monthNumber.toInt() == selectedMonth
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новый месяц") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Год",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(2026, 2027, 2028).forEach { yr ->
                        FilterChip(
                            selected = selectedYear == yr,
                            onClick = { selectedYear = yr },
                            label = { Text(yr.toString()) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(
                    text = "Месяц",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items((1..12).toList()) { num ->
                        FilterChip(
                            selected = selectedMonth == num,
                            onClick = { selectedMonth = num },
                            label = { Text(RUSSIAN_MONTHS[num - 1]) }
                        )
                    }
                }

                if (sourceMonth != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { copyTemplate = !copyTemplate }
                            .padding(vertical = 4.dp)
                    ) {
                        Checkbox(
                            checked = copyTemplate,
                            onCheckedChange = { copyTemplate = it }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Скопировать статьи из «${sourceMonth.title}» (оплачено сбросится на 0)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                if (existsAlready) {
                    Text(
                        text = "Такой месяц уже есть в списке",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        selectedYear,
                        selectedMonth,
                        if (copyTemplate) sourceMonth?.id else null
                    )
                },
                enabled = !existsAlready,
                modifier = Modifier.testTag("confirm_create_month_button")
            ) {
                Text("Создать")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
fun IncomeEditorDialog(
    existing: IncomeEntry?,
    onDismiss: () -> Unit,
    onSave: (title: String, amount: Double) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var amountText by remember { mutableStateOf(existing?.let { CurrencyFormat.formatEditable(it.amount) } ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Новая статья дохода" else "Редактировать доход") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100); error = null },
                    label = { Text("Наименование (напр. Зарплата)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("income_title_input")
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null },
                    label = { Text("Сумма, ₽") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("income_amount_input")
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                if (onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Удалить статью")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = title.trim()
                    val amt = CurrencyFormat.parseAmount(amountText)
                    when {
                        clean.isEmpty() -> error = "Введите название"
                        amt == null -> error = "Введите корректную сумму"
                        else -> onSave(clean, amt)
                    }
                },
                modifier = Modifier.testTag("save_income_button")
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
fun ExpenseEditorDialog(
    existing: ExpenseEntry?,
    onDismiss: () -> Unit,
    onCreate: (title: String, kind: ExpenseKind, planned: Double, paid: Double, weekCount: Int, weeklyBudget: Double) -> Unit,
    onUpdateSimple: (title: String, planned: Double, paid: Double) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val isEdit = existing != null
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var selectedKind by remember { mutableStateOf(existing?.expenseKind ?: ExpenseKind.SIMPLE) }
    var plannedText by remember { mutableStateOf(existing?.let { CurrencyFormat.formatEditable(it.plannedAmount) } ?: "") }
    var paidText by remember { mutableStateOf(existing?.let { CurrencyFormat.formatEditable(it.paidAmount) } ?: "") }
    var weekCountText by remember { mutableStateOf((existing?.weekCount?.takeIf { it > 0 } ?: 4L).toString()) }
    var weeklyBudgetText by remember { mutableStateOf(existing?.let { CurrencyFormat.formatEditable(it.weeklyBudget) } ?: "5000") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Редактировать расход" else "Новая статья расхода") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (!isEdit) {
                    Text(
                        text = "Тип расхода",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ExpenseKindOption(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "Простой расход",
                        subtitle = "Одна строка: план и оплачено",
                        selected = selectedKind == ExpenseKind.SIMPLE,
                        onClick = { selectedKind = ExpenseKind.SIMPLE; error = null }
                    )
                    ExpenseKindOption(
                        icon = Icons.Rounded.ShoppingBag,
                        title = "Групповой список",
                        subtitle = "Как «Озон покупки» со списком товаров",
                        selected = selectedKind == ExpenseKind.ITEMIZED,
                        onClick = { selectedKind = ExpenseKind.ITEMIZED; error = null }
                    )
                    ExpenseKindOption(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "Еженедельные расходы",
                        subtitle = "Бюджет на каждую неделю и покупки",
                        selected = selectedKind == ExpenseKind.WEEKLY,
                        onClick = { selectedKind = ExpenseKind.WEEKLY; error = null }
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120); error = null },
                    label = {
                        Text(
                            when (selectedKind) {
                                ExpenseKind.ITEMIZED -> "Название группы (напр. Озон)"
                                ExpenseKind.WEEKLY -> "Название (напр. Еженедельные)"
                                ExpenseKind.SIMPLE -> "Название статьи"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_title_input")
                )

                when (selectedKind) {
                    ExpenseKind.SIMPLE -> {
                        OutlinedTextField(
                            value = plannedText,
                            onValueChange = { plannedText = it; error = null },
                            label = { Text("Плановая сумма, ₽") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("expense_planned_input")
                        )
                        OutlinedTextField(
                            value = paidText,
                            onValueChange = { paidText = it; error = null },
                            label = { Text("Оплачено, ₽") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("expense_paid_input")
                        )
                        val p = CurrencyFormat.parseAmount(plannedText) ?: 0.0
                        val pd = CurrencyFormat.parseAmount(paidText) ?: 0.0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Остаток: ${CurrencyFormat.formatRub(p - pd)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(
                                onClick = { paidText = CurrencyFormat.formatEditable(p) }
                            ) {
                                Text("Оплатить всё")
                            }
                        }
                    }

                    ExpenseKind.ITEMIZED -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "После создания откроется отдельная таблица группы, где вы добавите товары, их плановую стоимость и оплаты.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    ExpenseKind.WEEKLY -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = weekCountText,
                                onValueChange = { weekCountText = it.filter(Char::isDigit).take(2); error = null },
                                label = { Text("Недель") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(0.8f)
                            )
                            OutlinedTextField(
                                value = weeklyBudgetText,
                                onValueChange = { weeklyBudgetText = it; error = null },
                                label = { Text("Бюджет / нед., ₽") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1.2f)
                            )
                        }
                        val wc = weekCountText.toIntOrNull()?.coerceIn(1, 12) ?: 0
                        val wb = CurrencyFormat.parseAmount(weeklyBudgetText) ?: 0.0
                        Text(
                            text = "Общий бюджет: ${CurrencyFormat.formatRub(wc * wb)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                if (onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Удалить статью")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = title.trim()
                    if (clean.isEmpty()) {
                        error = "Введите название"
                        return@Button
                    }
                    if (isEdit) {
                        val p = CurrencyFormat.parseAmount(plannedText)
                        val pd = CurrencyFormat.parseAmount(paidText)
                        if (p == null || pd == null) {
                            error = "Введите корректные суммы"
                            return@Button
                        }
                        onUpdateSimple(clean, p, pd)
                    } else {
                        when (selectedKind) {
                            ExpenseKind.SIMPLE -> {
                                val p = CurrencyFormat.parseAmount(plannedText)
                                val pd = CurrencyFormat.parseAmount(paidText)
                                if (p == null || pd == null) {
                                    error = "Введите корректные суммы"
                                    return@Button
                                }
                                onCreate(clean, ExpenseKind.SIMPLE, p, pd, 0, 0.0)
                            }
                            ExpenseKind.ITEMIZED -> {
                                onCreate(clean, ExpenseKind.ITEMIZED, 0.0, 0.0, 0, 0.0)
                            }
                            ExpenseKind.WEEKLY -> {
                                val wc = weekCountText.toIntOrNull()
                                val wb = CurrencyFormat.parseAmount(weeklyBudgetText)
                                if (wc == null || wc !in 1..12 || wb == null) {
                                    error = "Укажите от 1 до 12 недель и сумму бюджета"
                                    return@Button
                                }
                                onCreate(clean, ExpenseKind.WEEKLY, wc * wb, 0.0, wc, wb)
                            }
                        }
                    }
                },
                modifier = Modifier.testTag("save_expense_button")
            ) {
                Text(if (isEdit) "Сохранить" else "Добавить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
private fun ExpenseKindOption(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = if (selected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun SubItemEditorDialog(
    existing: ExpenseSubItem?,
    onDismiss: () -> Unit,
    onSave: (title: String, planned: Double, paid: Double) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var plannedText by remember { mutableStateOf(existing?.let { CurrencyFormat.formatEditable(it.plannedAmount) } ?: "") }
    var paidText by remember { mutableStateOf(existing?.let { CurrencyFormat.formatEditable(it.paidAmount) } ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Новый пункт группы" else "Редактировать пункт") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120); error = null },
                    label = { Text("Наименование") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subitem_title_input")
                )
                OutlinedTextField(
                    value = plannedText,
                    onValueChange = { plannedText = it; error = null },
                    label = { Text("Плановая стоимость (Всего), ₽") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subitem_planned_input")
                )
                OutlinedTextField(
                    value = paidText,
                    onValueChange = { paidText = it; error = null },
                    label = { Text("Уже оплачено, ₽") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subitem_paid_input")
                )
                val p = CurrencyFormat.parseAmount(plannedText) ?: 0.0
                val pd = CurrencyFormat.parseAmount(paidText) ?: 0.0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Осталось: ${CurrencyFormat.formatRub(p - pd)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(
                        onClick = { paidText = CurrencyFormat.formatEditable(p) }
                    ) {
                        Text("Оплачено всё")
                    }
                }
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                if (onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Удалить пункт")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = title.trim()
                    val p = CurrencyFormat.parseAmount(plannedText)
                    val pd = CurrencyFormat.parseAmount(paidText)
                    when {
                        clean.isEmpty() -> error = "Введите наименование"
                        p == null || pd == null -> error = "Введите корректные суммы"
                        else -> onSave(clean, p, pd)
                    }
                },
                modifier = Modifier.testTag("save_subitem_button")
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
fun WeeklyPurchaseDialog(
    existing: ExpenseSubItem?,
    weekCount: Int,
    defaultWeek: Int,
    onDismiss: () -> Unit,
    onSave: (title: String, amount: Double, weekNumber: Int) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var amountText by remember { mutableStateOf(existing?.let { CurrencyFormat.formatEditable(it.plannedAmount) } ?: "") }
    var weekNumber by remember { mutableIntStateOf(existing?.weekNumber?.toInt()?.coerceIn(1, weekCount) ?: defaultWeek) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Новая покупка" else "Редактировать покупку") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Неделя",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items((1..weekCount).toList()) { wk ->
                        FilterChip(
                            selected = weekNumber == wk,
                            onClick = { weekNumber = wk },
                            label = { Text("Нед. $wk") }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120); error = null },
                    label = { Text("Наименование (напр. Продукты)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weekly_title_input")
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null },
                    label = { Text("Сумма, ₽") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weekly_amount_input")
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                if (onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Удалить покупку")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = title.trim()
                    val amt = CurrencyFormat.parseAmount(amountText)
                    when {
                        clean.isEmpty() -> error = "Введите наименование"
                        amt == null -> error = "Введите корректную сумму"
                        else -> onSave(clean, amt, weekNumber)
                    }
                },
                modifier = Modifier.testTag("save_weekly_item_button")
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
fun WeeklyConfigDialog(
    expense: ExpenseEntry,
    onDismiss: () -> Unit,
    onSave: (title: String, weekCount: Int, weeklyBudget: Double) -> Unit,
    onDelete: () -> Unit
) {
    var title by remember { mutableStateOf(expense.title) }
    var weekCountText by remember { mutableStateOf(expense.weekCount.coerceIn(1L, 12L).toString()) }
    var weeklyBudgetText by remember { mutableStateOf(CurrencyFormat.formatEditable(expense.weeklyBudget)) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Настройки бюджета недель") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120); error = null },
                    label = { Text("Название статьи") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weekCountText,
                        onValueChange = { weekCountText = it.filter(Char::isDigit).take(2); error = null },
                        label = { Text("Недель") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.8f)
                    )
                    OutlinedTextField(
                        value = weeklyBudgetText,
                        onValueChange = { weeklyBudgetText = it; error = null },
                        label = { Text("В неделю, ₽") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1.2f)
                    )
                }
                val wc = weekCountText.toIntOrNull()?.coerceIn(1, 12) ?: 0
                val wb = CurrencyFormat.parseAmount(weeklyBudgetText) ?: 0.0
                Text(
                    text = "Общий бюджет: ${CurrencyFormat.formatRub(wc * wb)}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(2.dp))
                OutlinedButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Удалить всю группу")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = title.trim()
                    val wc = weekCountText.toIntOrNull()
                    val wb = CurrencyFormat.parseAmount(weeklyBudgetText)
                    when {
                        clean.isEmpty() -> error = "Введите название"
                        wc == null || wc !in 1..12 || wb == null -> error = "Укажите от 1 до 12 недель и бюджет"
                        else -> onSave(clean, wc, wb)
                    }
                }
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
fun GroupTitleDialog(
    expense: ExpenseEntry,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onDelete: () -> Unit
) {
    var title by remember { mutableStateOf(expense.title) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Настройки группы") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120); error = null },
                    label = { Text("Название группы") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Удалить всю группу")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = title.trim()
                    if (clean.isEmpty()) error = "Введите название" else onSave(clean)
                }
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Удалить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
