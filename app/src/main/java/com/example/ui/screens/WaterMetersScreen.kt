package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MeterConfig
import com.example.data.UiState
import com.example.data.WaterFormat
import com.example.data.WaterMeterComputedRow
import com.example.data.shortMonthLabel
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.LocalLedgerColors
import kotlin.math.max

@Composable
fun WaterMetersScreen(
    readingsState: UiState<List<WaterMeterComputedRow>>,
    activeRow: WaterMeterComputedRow?,
    config: MeterConfig,
    onSelectMonth: (String) -> Unit,
    onSaveCurrentReading: (year: Int, monthNumber: Int, cold: Double, hot: Double) -> Unit,
    onAddMonthClick: () -> Unit,
    onDeleteReadingClick: (WaterMeterComputedRow) -> Unit,
    onCopiedValue: (label: String, valueText: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ledger = LocalLedgerColors.current
    val context = LocalContext.current

    fun copyToClipboard(label: String, value: Double) {
        val text = WaterFormat.formatCopy(value)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        onCopiedValue(label, text)
    }

    when (readingsState) {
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
                    icon = Icons.Rounded.WaterDrop,
                    title = "Не удалось загрузить счётчики",
                    message = readingsState.message
                )
            }
        }

        is UiState.Success -> {
            val rowsDesc = readingsState.data
            if (rowsDesc.isEmpty()) {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateCard(
                        icon = Icons.Rounded.WaterDrop,
                        title = "Пока нет показаний",
                        message = "Добавьте первый месяц со счётчиков ХВС и ГВС — приложение автоматически рассчитает значения для передачи и расход.",
                        actionLabel = "Добавить месяц",
                        onAction = onAddMonthClick,
                        modifier = Modifier.widthIn(max = 460.dp)
                    )
                }
                return
            }

            val current = activeRow ?: rowsDesc.first()
            val chronoChartRows = rowsDesc.sortedBy { it.reading.sortOrder }.takeLast(6)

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
                    // Month switcher chips
                    item(key = "meter_month_strip") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(rowsDesc, key = { it.reading.id }) { row ->
                                FilterChip(
                                    selected = row.reading.id == current.reading.id,
                                    onClick = { onSelectMonth(row.reading.id) },
                                    label = {
                                        Text(
                                            text = shortMonthLabel(
                                                row.reading.year.toLong(),
                                                row.reading.monthNumber.toLong()
                                            ),
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier.testTag("meter_month_chip_${row.reading.id}")
                                )
                            }
                            item(key = "meter_add_chip") {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier
                                        .clickable(onClick = onAddMonthClick)
                                        .testTag("add_meter_month_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Добавить месяц",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Месяц",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Hero card — Calculated submission values
                    item(key = "meter_hero_card") {
                        SubmissionHeroCard(
                            row = current,
                            config = config,
                            onCopy = ::copyToClipboard
                        )
                    }

                    // Consumption KPIs
                    item(key = "meter_consumption_kpis") {
                        ConsumptionKpiSection(row = current)
                    }

                    // Editable input card for current month
                    item(key = "meter_input_card") {
                        MeterInputCard(
                            row = current,
                            config = config,
                            onSave = { cold, hot ->
                                onSaveCurrentReading(
                                    current.reading.year,
                                    current.reading.monthNumber,
                                    cold,
                                    hot
                                )
                            }
                        )
                    }

                    // Monthly consumption chart
                    item(key = "meter_chart") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Расход воды по месяцам",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    WaterLegendDot(stringResource(R.string.meters_cold), MaterialTheme.colorScheme.tertiary)
                                    WaterLegendDot(stringResource(R.string.meters_hot), MaterialTheme.colorScheme.secondary)
                                }
                                Spacer(Modifier.height(14.dp))
                                WaterConsumptionBarChart(
                                    rows = chronoChartRows,
                                    coldColor = MaterialTheme.colorScheme.tertiary,
                                    hotColor = MaterialTheme.colorScheme.secondary,
                                    gridColor = MaterialTheme.colorScheme.outlineVariant
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceAround
                                ) {
                                    chronoChartRows.forEach { r ->
                                        Text(
                                            text = shortMonthLabel(
                                                r.reading.year.toLong(),
                                                r.reading.monthNumber.toLong()
                                            ),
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

                    // History section header
                    item(key = "meter_history_header") {
                        Text(
                            text = "История по месяцам (${rowsDesc.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    // Per-month history cards
                    items(rowsDesc, key = { "hist_${it.reading.id}" }) { row ->
                        MeterHistoryCard(
                            row = row,
                            config = config,
                            isSelected = row.reading.id == current.reading.id,
                            onSelect = { onSelectMonth(row.reading.id) },
                            onDelete = { onDeleteReadingClick(row) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubmissionHeroCard(
    row: WaterMeterComputedRow,
    config: MeterConfig,
    onCopy: (label: String, value: Double) -> Unit
) {
    val ledger = LocalLedgerColors.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(ledger.heroStart, ledger.heroEnd)))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = ledger.heroAccent.copy(alpha = 0.09f),
                radius = size.minDimension * 0.62f,
                center = Offset(size.width * 0.94f, size.height * 0.14f),
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = ledger.heroContent.copy(alpha = 0.05f),
                radius = size.minDimension * 0.42f,
                center = Offset(size.width * 0.94f, size.height * 0.14f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Показания для передачи",
                        style = MaterialTheme.typography.labelLarge,
                        color = ledger.heroMuted
                    )
                    Text(
                        text = row.reading.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = ledger.heroContent
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ledger.heroContent.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "Всего: ${WaterFormat.formatCubic(row.totalConsumption)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ledger.heroAccent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        maxLines = 1
                    )
                }
            }

            HorizontalDivider(color = ledger.heroContent.copy(alpha = 0.14f))

            SubmissionHeroRow(
                label = stringResource(R.string.meters_cold),
                account = config.coldAccount,
                offsetBadge = WaterFormat.formatOffsetBadge(config.coldOffset),
                submitValue = row.coldSubmit,
                accentDotColor = ledger.heroMuted,
                onCopy = { onCopy("ХВС", row.coldSubmit) },
                copyTag = "copy_cold_submit_button"
            )
            SubmissionHeroRow(
                label = stringResource(R.string.meters_hot),
                account = config.hotAccount,
                offsetBadge = WaterFormat.formatOffsetBadge(config.hotOffset),
                submitValue = row.hotSubmit,
                accentDotColor = ledger.heroAccent,
                onCopy = { onCopy("ГВС", row.hotSubmit) },
                copyTag = "copy_hot_submit_button"
            )
            SubmissionHeroRow(
                label = stringResource(R.string.meters_hot_dek),
                account = config.dekAccount,
                offsetBadge = WaterFormat.formatOffsetBadge(0.0),
                submitValue = row.hotDekSubmit,
                accentDotColor = ledger.heroAccent.copy(alpha = 0.72f),
                onCopy = { onCopy("ГВС ДЭК", row.hotDekSubmit) },
                copyTag = "copy_hot_dek_submit_button"
            )
        }
    }
}

@Composable
private fun SubmissionHeroRow(
    label: String,
    account: String,
    offsetBadge: String,
    submitValue: Double,
    accentDotColor: Color,
    onCopy: () -> Unit,
    copyTag: String
) {
    val ledger = LocalLedgerColors.current

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ledger.heroContent.copy(alpha = 0.08f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accentDotColor)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = ledger.heroContent,
                        maxLines = 1
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ledger.heroContent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = offsetBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = ledger.heroAccent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            maxLines = 1
                        )
                    }
                }
                if (account.isNotBlank()) {
                    Text(
                        text = "№ $account",
                        style = MaterialTheme.typography.labelSmall,
                        color = ledger.heroMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = WaterFormat.formatDisplay(submitValue),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = ledger.heroContent,
                maxLines = 1
            )
            IconButton(
                onClick = onCopy,
                modifier = Modifier.testTag(copyTag)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Скопировать $label",
                    tint = ledger.heroMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ConsumptionKpiSection(row: WaterMeterComputedRow) {
    val ledger = LocalLedgerColors.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            WaterStatTile(
                label = "Расход ХВС",
                value = row.coldConsumption,
                accentColor = MaterialTheme.colorScheme.tertiary,
                isNegativeWarning = row.coldConsumption < 0,
                modifier = Modifier.weight(1f)
            )
            WaterStatTile(
                label = "Расход ГВС",
                value = row.hotConsumption,
                accentColor = MaterialTheme.colorScheme.secondary,
                isNegativeWarning = row.hotConsumption < 0,
                modifier = Modifier.weight(1f)
            )
        }
        Text(
            text = "Общий расход за ${row.reading.title.lowercase()}: ${WaterFormat.formatCubic(row.totalConsumption)}",
            style = MaterialTheme.typography.labelMedium,
            color = ledger.positive,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun WaterStatTile(
    label: String,
    value: Double,
    accentColor: Color,
    isNegativeWarning: Boolean,
    modifier: Modifier = Modifier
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
                        .clip(CircleShape)
                        .background(if (isNegativeWarning) MaterialTheme.colorScheme.error else accentColor)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = WaterFormat.formatCubic(value),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = if (isNegativeWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MeterInputCard(
    row: WaterMeterComputedRow,
    config: MeterConfig,
    onSave: (cold: Double, hot: Double) -> Unit
) {
    var coldText by remember(row.reading.id) {
        mutableStateOf(WaterFormat.formatEditable(row.reading.coldReading))
    }
    var hotText by remember(row.reading.id) {
        mutableStateOf(WaterFormat.formatEditable(row.reading.hotReading))
    }
    var error by remember(row.reading.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(row.reading.coldReading, row.reading.hotReading) {
        coldText = WaterFormat.formatEditable(row.reading.coldReading)
        hotText = WaterFormat.formatEditable(row.reading.hotReading)
        error = null
    }

    val parsedCold = WaterFormat.parseReading(coldText)
    val parsedHot = WaterFormat.parseReading(hotText)
    val hasChanges = (parsedCold != null && WaterFormat.round3(parsedCold) != WaterFormat.round3(row.reading.coldReading)) ||
        (parsedHot != null && WaterFormat.round3(parsedHot) != WaterFormat.round3(row.reading.hotReading))

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Ввод показаний со счётчиков",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Укажите фактические цифры с табло за ${row.reading.title.lowercase()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = coldText,
                    onValueChange = { coldText = it; error = null },
                    label = { Text(stringResource(R.string.meters_cold)) },
                    supportingText = {
                        Text(
                            text = "Пред.: ${WaterFormat.formatDisplay(row.previousCold)}",
                            maxLines = 1
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("meter_cold_input")
                )
                OutlinedTextField(
                    value = hotText,
                    onValueChange = { hotText = it; error = null },
                    label = { Text(stringResource(R.string.meters_hot)) },
                    supportingText = {
                        Text(
                            text = "Пред.: ${WaterFormat.formatDisplay(row.previousHot)}",
                            maxLines = 1
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("meter_hot_input")
                )
            }

            if (hasChanges && parsedCold != null && parsedHot != null) {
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
                            text = "После сохранения к передаче:",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "ХВС: ${WaterFormat.formatDisplay(parsedCold + config.coldOffset)}  •  расход ${WaterFormat.formatCubic(parsedCold - row.previousCold)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "ГВС: ${WaterFormat.formatDisplay(parsedHot + config.hotOffset)}  •  ДЭК: ${WaterFormat.formatDisplay(parsedHot)}  •  расход ${WaterFormat.formatCubic(parsedHot - row.previousHot)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (parsedCold != null && parsedCold < row.previousCold || parsedHot != null && parsedHot < row.previousHot) {
                Text(
                    text = "Внимание: новое показание меньше предыдущего месяца — расход будет отрицательным.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (error != null) {
                Text(
                    text = error!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val cold = WaterFormat.parseReading(coldText)
                    val hot = WaterFormat.parseReading(hotText)
                    when {
                        cold == null -> error = "Введите корректное показание ХВС"
                        hot == null -> error = "Введите корректное показание ГВС"
                        else -> onSave(cold, hot)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_meter_readings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(if (hasChanges) "Сохранить изменения" else "Сохранить показания")
            }
        }
    }
}

@Composable
private fun WaterConsumptionBarChart(
    rows: List<WaterMeterComputedRow>,
    coldColor: Color,
    hotColor: Color,
    gridColor: Color
) {
    val maxVal = rows.maxOfOrNull {
        max(it.coldConsumption.coerceAtLeast(0.0), it.hotConsumption.coerceAtLeast(0.0))
    }?.takeIf { it > 0.0 } ?: 1.0

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
    ) {
        val h = size.height
        val w = size.width
        for (i in 0..3) {
            val y = h * (i / 3f)
            drawLine(
                color = gridColor.copy(alpha = 0.6f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val groupCount = rows.size.coerceAtLeast(1)
        val groupWidth = w / groupCount
        val barWidth = (groupWidth * 0.24f).coerceAtMost(24.dp.toPx())
        val gap = (barWidth * 0.28f).coerceAtLeast(3.dp.toPx())
        val totalBarsWidth = barWidth * 2 + gap

        rows.forEachIndexed { idx, r ->
            val groupStart = idx * groupWidth + (groupWidth - totalBarsWidth) / 2f
            val values = listOf(
                r.coldConsumption.coerceAtLeast(0.0) to coldColor,
                r.hotConsumption.coerceAtLeast(0.0) to hotColor
            )
            values.forEachIndexed { bIdx, (v, color) ->
                val ratio = (v / maxVal).toFloat().coerceIn(0f, 1f)
                val barH = (h * ratio).coerceAtLeast(if (v > 0.0) 4.dp.toPx() else 0f)
                if (barH > 0f) {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(groupStart + bIdx * (barWidth + gap), h - barH),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
private fun WaterLegendDot(label: String, color: Color) {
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
private fun MeterHistoryCard(
    row: WaterMeterComputedRow,
    config: MeterConfig,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val ledger = LocalLedgerColors.current

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        tonalElevation = if (isSelected) 2.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("meter_history_card_${row.reading.id}")
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = row.reading.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ledger.positiveContainer
                    ) {
                        Text(
                            text = WaterFormat.formatCubic(row.totalConsumption),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ledger.positive,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            maxLines = 1
                        )
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_meter_month_${row.reading.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Удалить ${row.reading.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                // Header row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ledger.tableHeaderBg)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    TableHeaderCell("Счётчик", TextAlign.Start, Modifier.weight(1.1f))
                    TableHeaderCell("Факт", TextAlign.End, Modifier.weight(0.85f))
                    TableHeaderCell("К передаче", TextAlign.End, Modifier.weight(1.0f))
                    TableHeaderCell("Расход", TextAlign.End, Modifier.weight(0.85f))
                }
                HistoryTableRow(
                    label = stringResource(R.string.meters_cold),
                    subLabel = if (config.coldOffset > 0) "+${WaterFormat.formatDisplay(config.coldOffset)}" else null,
                    rawReading = row.reading.coldReading,
                    submitReading = row.coldSubmit,
                    consumption = row.coldConsumption,
                    zebra = false
                )
                HistoryTableRow(
                    label = stringResource(R.string.meters_hot),
                    subLabel = if (config.hotOffset > 0) "+${WaterFormat.formatDisplay(config.hotOffset)}" else null,
                    rawReading = row.reading.hotReading,
                    submitReading = row.hotSubmit,
                    consumption = row.hotConsumption,
                    zebra = true
                )
                HistoryTableRow(
                    label = stringResource(R.string.meters_hot_dek),
                    subLabel = null,
                    rawReading = row.reading.hotReading,
                    submitReading = row.hotDekSubmit,
                    consumption = row.hotConsumption,
                    zebra = false
                )
            }
        }
    }
}

@Composable
private fun TableHeaderCell(
    text: String,
    align: TextAlign,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = align,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
private fun HistoryTableRow(
    label: String,
    subLabel: String?,
    rawReading: Double,
    submitReading: Double,
    consumption: Double,
    zebra: Boolean
) {
    val ledger = LocalLedgerColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (zebra) ledger.tableZebraRow else Color.Transparent)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1.1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            if (subLabel != null) {
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
        Text(
            text = WaterFormat.formatDisplay(rawReading),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.weight(0.85f)
        )
        Text(
            text = WaterFormat.formatDisplay(submitReading),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.weight(1.0f)
        )
        Text(
            text = WaterFormat.formatDisplay(consumption),
            style = MaterialTheme.typography.labelMedium,
            color = if (consumption < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.weight(0.85f)
        )
    }
}
