package com.example.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.MeterConfig
import com.example.data.RUSSIAN_MONTHS
import com.example.data.WaterFormat
import com.example.data.WaterMeterComputedRow
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun YearDropdownField(
    selectedYear: Int,
    onYearSelected: (Int) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val years = remember(selectedYear) {
        (minOf(2025, selectedYear)..maxOf(2040, selectedYear)).toList()
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedYear.toString(),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text("Год") },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .testTag("${testTagPrefix}_dropdown")
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 280.dp)
        ) {
            years.forEach { yr ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = yr.toString(),
                            fontWeight = if (yr == selectedYear) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        onYearSelected(yr)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    modifier = Modifier.testTag("${testTagPrefix}_option_$yr")
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MonthDropdownField(
    selectedMonth: Int,
    onMonthSelected: (Int) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = RUSSIAN_MONTHS.getOrElse(selectedMonth - 1) { RUSSIAN_MONTHS.first() }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text("Месяц") },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .testTag("${testTagPrefix}_dropdown")
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 280.dp)
        ) {
            RUSSIAN_MONTHS.forEachIndexed { index, monthName ->
                val monthNumber = index + 1
                DropdownMenuItem(
                    text = {
                        Text(
                            text = monthName,
                            fontWeight = if (monthNumber == selectedMonth) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        onMonthSelected(monthNumber)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    modifier = Modifier.testTag("${testTagPrefix}_option_$monthNumber")
                )
            }
        }
    }
}

@Composable
fun AddMeterMonthDialog(
    existingRows: List<WaterMeterComputedRow>,
    config: MeterConfig,
    onDismiss: () -> Unit,
    onSave: (year: Int, monthNumber: Int, coldReading: Double, hotReading: Double) -> Unit
) {
    val latest = existingRows.maxByOrNull { it.reading.sortOrder }?.reading
    val defaultYear = latest?.year ?: Calendar.getInstance().get(Calendar.YEAR)
    val defaultMonth = latest?.let {
        if (it.monthNumber >= 12) 1 else it.monthNumber + 1
    } ?: 1

    var selectedYear by remember { mutableIntStateOf(defaultYear) }
    var selectedMonth by remember { mutableIntStateOf(defaultMonth) }
    var coldText by remember { mutableStateOf("") }
    var hotText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val selectedSortOrder = selectedYear * 100 + selectedMonth
    val existingForMonth = existingRows.firstOrNull {
        it.reading.year == selectedYear && it.reading.monthNumber == selectedMonth
    }
    val previousRow = existingRows
        .sortedBy { it.reading.sortOrder }
        .lastOrNull { it.reading.sortOrder < selectedSortOrder }
    val prevCold = previousRow?.reading?.coldReading ?: config.baselineCold
    val prevHot = previousRow?.reading?.hotReading ?: config.baselineHot

    val parsedCold = WaterFormat.parseReading(coldText)
    val parsedHot = WaterFormat.parseReading(hotText)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Добавить показания") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                YearDropdownField(
                    selectedYear = selectedYear,
                    onYearSelected = { selectedYear = it },
                    testTagPrefix = "dialog_meter_year"
                )
                MonthDropdownField(
                    selectedMonth = selectedMonth,
                    onMonthSelected = { selectedMonth = it },
                    testTagPrefix = "dialog_meter_month"
                )

                if (existingForMonth != null) {
                    Text(
                        text = "Запись за этот месяц уже есть — сохранение обновит её.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                OutlinedTextField(
                    value = coldText,
                    onValueChange = { coldText = it; error = null },
                    label = { Text("ХВС (со счётчика)") },
                    supportingText = { Text("Пред.: ${WaterFormat.formatDisplay(prevCold)} м³") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_meter_cold_input")
                )

                OutlinedTextField(
                    value = hotText,
                    onValueChange = { hotText = it; error = null },
                    label = { Text("ГВС (со счётчика)") },
                    supportingText = { Text("Пред.: ${WaterFormat.formatDisplay(prevHot)} м³") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_meter_hot_input")
                )

                if (parsedCold != null || parsedHot != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Предпросмотр к передаче",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (parsedCold != null) {
                                val submit = parsedCold + config.coldOffset
                                val usage = parsedCold - prevCold
                                Text(
                                    text = "ХВС: ${WaterFormat.formatDisplay(submit)} (расход ${WaterFormat.formatCubic(usage)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            if (parsedHot != null) {
                                val submit = parsedHot + config.hotOffset
                                val usage = parsedHot - prevHot
                                Text(
                                    text = "ГВС: ${WaterFormat.formatDisplay(submit)} (расход ${WaterFormat.formatCubic(usage)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "ГВС ДЭК: ${WaterFormat.formatDisplay(parsedHot)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                if (error != null) {
                    Text(
                        text = error!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cold = WaterFormat.parseReading(coldText)
                    val hot = WaterFormat.parseReading(hotText)
                    when {
                        cold == null -> error = "Введите корректное показание ХВС"
                        hot == null -> error = "Введите корректное показание ГВС"
                        else -> onSave(selectedYear, selectedMonth, cold, hot)
                    }
                },
                modifier = Modifier.testTag("confirm_add_meter_month_button")
            ) {
                Text(if (existingForMonth != null) "Обновить" else "Добавить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
fun MeterSettingsDialog(
    config: MeterConfig,
    onDismiss: () -> Unit,
    onSave: (MeterConfig) -> Unit
) {
    var coldOffsetText by remember { mutableStateOf(WaterFormat.formatEditable(config.coldOffset)) }
    var hotOffsetText by remember { mutableStateOf(WaterFormat.formatEditable(config.hotOffset)) }
    var coldAccount by remember { mutableStateOf(config.coldAccount) }
    var hotAccount by remember { mutableStateOf(config.hotAccount) }
    var dekAccount by remember { mutableStateOf(config.dekAccount) }
    var baselineColdText by remember { mutableStateOf(WaterFormat.formatEditable(config.baselineCold)) }
    var baselineHotText by remember { mutableStateOf(WaterFormat.formatEditable(config.baselineHot)) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Настройки счётчиков") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Поправки (прибавляются к показаниям)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = coldOffsetText,
                        onValueChange = { coldOffsetText = it; error = null },
                        label = { Text("Поправка ХВС") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_cold_offset_input")
                    )
                    OutlinedTextField(
                        value = hotOffsetText,
                        onValueChange = { hotOffsetText = it; error = null },
                        label = { Text("Поправка ГВС") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_hot_offset_input")
                    )
                }

                Text(
                    text = "Номера счётчиков / лицевых счетов",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = coldAccount,
                    onValueChange = { coldAccount = it.take(40) },
                    label = { Text("Номер ХВС") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hotAccount,
                    onValueChange = { hotAccount = it.take(40) },
                    label = { Text("Номер ГВС") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dekAccount,
                    onValueChange = { dekAccount = it.take(40) },
                    label = { Text("Номер ГВС ДЭК") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "База для расхода первого месяца",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = baselineColdText,
                        onValueChange = { baselineColdText = it; error = null },
                        label = { Text("База ХВС") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = baselineHotText,
                        onValueChange = { baselineHotText = it; error = null },
                        label = { Text("База ГВС") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (error != null) {
                    Text(
                        text = error!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val coldOff = WaterFormat.parseReading(coldOffsetText)
                    val hotOff = WaterFormat.parseReading(hotOffsetText)
                    val baseCold = WaterFormat.parseReading(baselineColdText)
                    val baseHot = WaterFormat.parseReading(baselineHotText)
                    when {
                        coldOff == null || hotOff == null -> error = "Проверьте поправки ХВС и ГВС"
                        baseCold == null || baseHot == null -> error = "Проверьте базовые показания"
                        else -> onSave(
                            MeterConfig(
                                coldOffset = coldOff,
                                hotOffset = hotOff,
                                coldAccount = coldAccount.trim(),
                                hotAccount = hotAccount.trim(),
                                dekAccount = dekAccount.trim(),
                                baselineCold = baseCold,
                                baselineHot = baseHot
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_meter_settings_button")
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
