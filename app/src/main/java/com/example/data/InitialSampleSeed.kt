package com.example.data

/**
 * Exact example data parsed from the user's uploaded Excel sheet (Январь 2027).
 * Seeded exactly once per new user account via atomic WriteBatch.
 */
object InitialSampleSeed {
    const val MONTH_ID = "2027-01"
    const val MONTH_TITLE = "Январь 2027"
    const val YEAR = 2027L
    const val MONTH_NUMBER = 1L
    const val SORT_ORDER = 202701L

    data class SeedIncome(val id: String, val title: String, val amount: Double, val order: Long)
    data class SeedExpense(
        val id: String,
        val title: String,
        val kind: ExpenseKind,
        val planned: Double,
        val paid: Double,
        val weekCount: Long = 0L,
        val weeklyBudget: Double = 0.0,
        val order: Long
    )
    data class SeedSubItem(
        val id: String,
        val expenseId: String,
        val title: String,
        val planned: Double,
        val paid: Double,
        val weekNumber: Long,
        val order: Long
    )

    val incomes = listOf(
        SeedIncome("inc_salary", "ЗП за ноябрь", 119000.0, 0L),
        SeedIncome("inc_bonus", "Премия", 75000.0, 1L),
        SeedIncome("inc_advance", "Аванс за декабрь", 0.0, 2L)
    )

    val ozonItems = listOf(
        SeedSubItem("ozon_album", "exp_ozon", "Альбом", 1556.0, 0.0, 0L, 0L),
        SeedSubItem("ozon_sheets", "exp_ozon", "Листы", 1296.0, 1296.0, 0L, 1L),
        SeedSubItem("ozon_tray", "exp_ozon", "Противень", 2300.0, 0.0, 0L, 2L),
        SeedSubItem("ozon_lamps", "exp_ozon", "Лампы", 500.0, 0.0, 0L, 3L),
        SeedSubItem("ozon_holder", "exp_ozon", "Фиксатор", 180.0, 0.0, 0L, 4L),
        SeedSubItem("ozon_giftwrap", "exp_ozon", "Под. упаковка", 319.0, 0.0, 0L, 5L)
    )

    val weeklyItems = listOf(
        SeedSubItem("wk1_wings", "exp_weekly", "Крылышки", 500.0, 500.0, 1L, 0L),
        SeedSubItem("wk1_sweets", "exp_weekly", "Сладости", 270.0, 270.0, 1L, 1L)
    )

    val expenses = listOf(
        SeedExpense("exp_gifts", "Подарки Алёна Даша", ExpenseKind.SIMPLE, 20000.0, 15000.0, order = 0L),
        SeedExpense("exp_ozon", "Озон покупки", ExpenseKind.ITEMIZED, 6151.0, 1296.0, order = 1L),
        SeedExpense("exp_banya", "Баня", ExpenseKind.SIMPLE, 6000.0, 2000.0, order = 2L),
        SeedExpense("exp_ticket", "Билет в Свободный", ExpenseKind.SIMPLE, 3154.0, 3154.0, order = 3L),
        SeedExpense("exp_alena", "Алёнке 10 тысяч", ExpenseKind.SIMPLE, 10000.0, 10000.0, order = 4L),
        SeedExpense("exp_game", "Покупка игры", ExpenseKind.SIMPLE, 700.0, 700.0, order = 5L),
        SeedExpense("exp_debt", "Долг Сергей", ExpenseKind.SIMPLE, 5000.0, 5000.0, order = 6L),
        SeedExpense("exp_week1_extra", "Расходы на 1 неделю", ExpenseKind.SIMPLE, 5000.0, 0.0, order = 7L),
        SeedExpense("exp_gym", "Абонемент в зал", ExpenseKind.SIMPLE, 3500.0, 0.0, order = 8L),
        SeedExpense("exp_protein", "Протеин", ExpenseKind.SIMPLE, 4300.0, 0.0, order = 9L),
        SeedExpense(
            id = "exp_weekly",
            title = "Еженедельные расходы на 4 недели",
            kind = ExpenseKind.WEEKLY,
            planned = 20000.0,
            paid = 770.0,
            weekCount = 4L,
            weeklyBudget = 5000.0,
            order = 10L
        ),
        SeedExpense("exp_rent", "Квартплата", ExpenseKind.SIMPLE, 10000.0, 0.0, order = 11L),
        SeedExpense("exp_utilities", "Платёж за ЖКХ", ExpenseKind.SIMPLE, 78000.0, 0.0, order = 12L)
    )

    val totalIncome: Double = incomes.sumOf { it.amount }                 // 194 000
    val totalPlannedExpense: Double = expenses.sumOf { it.planned }       // 171 805
    val totalPaidExpense: Double = expenses.sumOf { it.paid }             // 37 920
}
