package com.example.data

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

enum class ExpenseKind(val labelRu: String) {
    SIMPLE("Простой расход"),
    ITEMIZED("Группа (список покупок)"),
    WEEKLY("Еженедельные расходы"),
    AMOUNTS("Список сумм");

    companion object {
        fun safeParse(raw: String): ExpenseKind =
            entries.firstOrNull { it.name == raw } ?: SIMPLE
    }
}

data class MonthBudget(
    val id: String = "",
    val title: String = "",
    val year: Long = 2027L,
    val monthNumber: Long = 1L,
    val sortOrder: Long = 202701L,
    val totalIncome: Double = 0.0,
    val totalPlannedExpense: Double = 0.0,
    val totalPaidExpense: Double = 0.0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    // Остаток расходов = Плановые расходы − Фактически оплаченные
    val remainingExpense: Double get() = totalPlannedExpense - totalPaidExpense

    // Остаток доходов (после плановых расходов) = Сумма доходов − Плановые расходы
    val remainingIncomeAfterPlan: Double get() = totalIncome - totalPlannedExpense

    // Остаток на руках (на данный момент) = Сумма доходов − Фактические расходы
    val remainingOnHand: Double get() = totalIncome - totalPaidExpense
}

data class IncomeEntry(
    val id: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val orderIndex: Long = 0L,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class ExpenseEntry(
    val id: String = "",
    val title: String = "",
    val kind: String = ExpenseKind.SIMPLE.name,
    val plannedAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val weekCount: Long = 0L,
    val weeklyBudget: Double = 0.0,
    val orderIndex: Long = 0L,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val expenseKind: ExpenseKind get() = ExpenseKind.safeParse(kind)
    val remainingAmount: Double get() = plannedAmount - paidAmount
}

data class ExpenseSubItem(
    val id: String = "",
    val expenseId: String = "",
    val title: String = "",
    val plannedAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val weekNumber: Long = 0L,
    val orderIndex: Long = 0L,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val remainingAmount: Double get() = plannedAmount - paidAmount
}

data class WeekSummary(
    val weekNumber: Int,
    val budget: Double,
    val spent: Double,
    val remainingWeek: Double,
    val cumulativeRemaining: Double,
    val items: List<ExpenseSubItem>
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

object CurrencyFormat {
    private val ruSymbols = DecimalFormatSymbols(Locale.forLanguageTag("ru-RU")).apply {
        groupingSeparator = ' '
        decimalSeparator = ','
    }
    private val wholeFormatter = DecimalFormat("#,##0", ruSymbols)
    private val fracFormatter = DecimalFormat("#,##0.##", ruSymbols)

    fun formatRub(amount: Double, showSign: Boolean = false): String {
        val rounded = if (abs(amount) < 0.005) 0.0 else amount
        val hasFraction = abs(rounded - rounded.toLong().toDouble()) >= 0.01
        val body = if (hasFraction) fracFormatter.format(abs(rounded)) else wholeFormatter.format(abs(rounded))
        val prefix = when {
            rounded < 0 -> "−"
            showSign && rounded > 0 -> "+"
            else -> ""
        }
        return "$prefix$body ₽"
    }

    fun formatCompact(amount: Double): String {
        val rounded = if (abs(amount) < 0.005) 0.0 else amount
        val hasFraction = abs(rounded - rounded.toLong().toDouble()) >= 0.01
        val body = if (hasFraction) fracFormatter.format(abs(rounded)) else wholeFormatter.format(abs(rounded))
        val prefix = if (rounded < 0) "−" else ""
        return "$prefix$body"
    }

    fun parseAmount(input: String): Double? {
        val normalized = input
            .replace("\u00A0", "")
            .replace(" ", "")
            .replace(",", ".")
            .trim()
        if (normalized.isEmpty()) return 0.0
        val value = normalized.toDoubleOrNull() ?: return null
        if (value < 0 || value > 1_000_000_000.0) return null
        return value
    }

    fun formatEditable(amount: Double): String {
        if (abs(amount) < 0.005) return ""
        return if (abs(amount - amount.toLong().toDouble()) < 0.01) {
            amount.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", amount).trimEnd('0').trimEnd('.')
        }
    }
}

val RUSSIAN_MONTHS = listOf(
    "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
    "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
)

fun monthTitle(year: Int, monthNumber: Int): String {
    val name = RUSSIAN_MONTHS.getOrElse(monthNumber - 1) { "Месяц" }
    return "$name $year"
}

fun shortMonthLabel(year: Long, monthNumber: Long): String {
    val shortNames = listOf(
        "Янв", "Фев", "Мар", "Апр", "Май", "Июн",
        "Июл", "Авг", "Сен", "Окт", "Ноя", "Дек"
    )
    val label = shortNames.getOrElse(monthNumber.toInt() - 1) { "Мес" }
    val yy = (year % 100).toString().padStart(2, '0')
    return "$label $yy"
}
