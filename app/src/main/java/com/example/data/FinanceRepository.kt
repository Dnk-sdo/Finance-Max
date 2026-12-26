package com.example.data

import androidx.room.withTransaction
import com.example.data.local.AppMetaEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.ExpenseSubItemEntity
import com.example.data.local.FinLedgerDatabase
import com.example.data.local.FinanceDao
import com.example.data.local.IncomeEntity
import com.example.data.local.MonthEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import kotlin.math.max

class FinanceRepository(
    private val db: FinLedgerDatabase,
    private val dao: FinanceDao = db.financeDao()
) {
    // ---- Reactive local streams ----
    fun observeMonths(): Flow<List<MonthBudget>> =
        dao.observeMonths().map { list -> list.map { it.toDomain() } }

    fun observeIncomes(monthId: String): Flow<List<IncomeEntry>> =
        dao.observeIncomes(monthId).map { list -> list.map { it.toDomain() } }

    fun observeExpenses(monthId: String): Flow<List<ExpenseEntry>> =
        dao.observeExpenses(monthId).map { list -> list.map { it.toDomain() } }

    fun observeSubItems(expenseId: String): Flow<List<ExpenseSubItem>> =
        dao.observeSubItems(expenseId).map { list -> list.map { it.toDomain() } }

    fun observeMonthSubItems(monthId: String): Flow<List<ExpenseSubItem>> =
        dao.observeMonthSubItems(monthId).map { list -> list.map { it.toDomain() } }

    // ---- One-time local sample seeding ----
    suspend fun ensureInitialSampleSeeded(): Result<String?> = safeCall {
        val seeded = dao.getMeta(KEY_SAMPLE_SEEDED)
        if (seeded == "true") return@safeCall null

        val now = System.currentTimeMillis()
        db.withTransaction {
            if (dao.getMeta(KEY_SAMPLE_SEEDED) == "true") return@withTransaction

            dao.insertMonth(
                MonthEntity(
                    id = InitialSampleSeed.MONTH_ID,
                    title = InitialSampleSeed.MONTH_TITLE,
                    year = InitialSampleSeed.YEAR,
                    monthNumber = InitialSampleSeed.MONTH_NUMBER,
                    sortOrder = InitialSampleSeed.SORT_ORDER,
                    totalIncome = InitialSampleSeed.totalIncome,
                    totalPlannedExpense = InitialSampleSeed.totalPlannedExpense,
                    totalPaidExpense = InitialSampleSeed.totalPaidExpense,
                    createdAt = now,
                    updatedAt = now
                )
            )

            dao.insertIncomes(
                InitialSampleSeed.incomes.map { inc ->
                    IncomeEntity(
                        id = inc.id,
                        monthId = InitialSampleSeed.MONTH_ID,
                        title = inc.title,
                        amount = inc.amount,
                        orderIndex = inc.order,
                        createdAt = now,
                        updatedAt = now
                    )
                }
            )

            dao.insertExpenses(
                InitialSampleSeed.expenses.map { exp ->
                    ExpenseEntity(
                        id = exp.id,
                        monthId = InitialSampleSeed.MONTH_ID,
                        title = exp.title,
                        kind = exp.kind.name,
                        plannedAmount = exp.planned,
                        paidAmount = exp.paid,
                        weekCount = exp.weekCount,
                        weeklyBudget = exp.weeklyBudget,
                        orderIndex = exp.order,
                        createdAt = now,
                        updatedAt = now
                    )
                }
            )

            dao.insertSubItems(
                (InitialSampleSeed.ozonItems + InitialSampleSeed.weeklyItems).map { item ->
                    ExpenseSubItemEntity(
                        id = item.id,
                        monthId = InitialSampleSeed.MONTH_ID,
                        expenseId = item.expenseId,
                        title = item.title,
                        plannedAmount = item.planned,
                        paidAmount = item.paid,
                        weekNumber = item.weekNumber,
                        orderIndex = item.order,
                        createdAt = now,
                        updatedAt = now
                    )
                }
            )

            dao.setMeta(AppMetaEntity(KEY_SAMPLE_SEEDED, "true"))
        }
        InitialSampleSeed.MONTH_ID
    }

    // ---- Month CRUD ----
    suspend fun createMonth(
        year: Int,
        monthNumber: Int,
        copyFromMonthId: String? = null
    ): Result<String> = safeCall {
        require(year in 2000..2100) { "Некорректный год" }
        require(monthNumber in 1..12) { "Некорректный месяц" }

        val monthId = "${year}-${monthNumber.toString().padStart(2, '0')}"
        if (dao.getMonthById(monthId) != null) {
            throw IllegalStateException("Этот месяц уже создан")
        }

        val now = System.currentTimeMillis()
        db.withTransaction {
            val sourceIncomes = if (!copyFromMonthId.isNullOrBlank()) {
                dao.getIncomesOnce(copyFromMonthId)
            } else emptyList()

            val sourceExpenses = if (!copyFromMonthId.isNullOrBlank()) {
                dao.getExpensesOnce(copyFromMonthId)
            } else emptyList()

            val totalIncome = sourceIncomes.sumOf { it.amount }
            val totalPlanned = sourceExpenses.sumOf { exp ->
                when (ExpenseKind.safeParse(exp.kind)) {
                    ExpenseKind.WEEKLY -> exp.weekCount * exp.weeklyBudget
                    ExpenseKind.ITEMIZED, ExpenseKind.AMOUNTS -> 0.0
                    ExpenseKind.SIMPLE -> exp.plannedAmount
                }
            }

            dao.insertMonth(
                MonthEntity(
                    id = monthId,
                    title = monthTitle(year, monthNumber),
                    year = year.toLong(),
                    monthNumber = monthNumber.toLong(),
                    sortOrder = year.toLong() * 100L + monthNumber.toLong(),
                    totalIncome = totalIncome,
                    totalPlannedExpense = totalPlanned,
                    totalPaidExpense = 0.0,
                    createdAt = now,
                    updatedAt = now
                )
            )

            if (sourceIncomes.isNotEmpty()) {
                dao.insertIncomes(
                    sourceIncomes.mapIndexed { idx, inc ->
                        IncomeEntity(
                            id = newId("inc"),
                            monthId = monthId,
                            title = inc.title,
                            amount = inc.amount,
                            orderIndex = idx.toLong(),
                            createdAt = now,
                            updatedAt = now
                        )
                    }
                )
            }

            if (sourceExpenses.isNotEmpty()) {
                dao.insertExpenses(
                    sourceExpenses.mapIndexed { idx, exp ->
                        val kind = ExpenseKind.safeParse(exp.kind)
                        val plannedCopy = when (kind) {
                            ExpenseKind.WEEKLY -> exp.weekCount * exp.weeklyBudget
                            ExpenseKind.ITEMIZED, ExpenseKind.AMOUNTS -> 0.0
                            ExpenseKind.SIMPLE -> exp.plannedAmount
                        }
                        ExpenseEntity(
                            id = newId("exp"),
                            monthId = monthId,
                            title = exp.title,
                            kind = kind.name,
                            plannedAmount = plannedCopy,
                            paidAmount = 0.0,
                            weekCount = exp.weekCount,
                            weeklyBudget = exp.weeklyBudget,
                            orderIndex = idx.toLong(),
                            createdAt = now,
                            updatedAt = now
                        )
                    }
                )
            }
        }
        monthId
    }

    suspend fun deleteMonth(monthId: String): Result<Unit> = safeCall {
        dao.deleteMonthById(monthId)
    }

    // ---- Income CRUD ----
    suspend fun addIncome(
        monthId: String,
        title: String,
        amount: Double,
        nextOrderIndex: Long
    ): Result<Unit> = safeCall {
        val cleanTitle = title.trim().take(100)
        require(cleanTitle.isNotEmpty()) { "Введите название дохода" }
        require(amount in 0.0..1_000_000_000.0) { "Некорректная сумма" }

        val now = System.currentTimeMillis()
        db.withTransaction {
            dao.insertIncome(
                IncomeEntity(
                    id = newId("inc"),
                    monthId = monthId,
                    title = cleanTitle,
                    amount = amount,
                    orderIndex = max(0L, nextOrderIndex),
                    createdAt = now,
                    updatedAt = now
                )
            )
            recalculateMonthTotals(monthId, now)
        }
    }

    suspend fun updateIncome(
        monthId: String,
        incomeId: String,
        title: String,
        amount: Double
    ): Result<Unit> = safeCall {
        val cleanTitle = title.trim().take(100)
        require(cleanTitle.isNotEmpty()) { "Введите название дохода" }
        require(amount in 0.0..1_000_000_000.0) { "Некорректная сумма" }

        val now = System.currentTimeMillis()
        db.withTransaction {
            dao.updateIncome(incomeId, cleanTitle, amount, now)
            recalculateMonthTotals(monthId, now)
        }
    }

    suspend fun deleteIncome(monthId: String, incomeId: String): Result<Unit> = safeCall {
        val now = System.currentTimeMillis()
        db.withTransaction {
            dao.deleteIncomeById(incomeId)
            recalculateMonthTotals(monthId, now)
        }
    }

    // ---- Expense CRUD ----
    suspend fun addExpense(
        monthId: String,
        title: String,
        kind: ExpenseKind,
        plannedAmount: Double,
        paidAmount: Double,
        weekCount: Int,
        weeklyBudget: Double,
        nextOrderIndex: Long
    ): Result<String> = safeCall {
        val cleanTitle = title.trim().take(120)
        require(cleanTitle.isNotEmpty()) { "Введите название расхода" }

        val safeWeekCount = if (kind == ExpenseKind.WEEKLY) weekCount.coerceIn(1, 12) else 0
        val safeWeeklyBudget = if (kind == ExpenseKind.WEEKLY) weeklyBudget.coerceIn(0.0, 1_000_000_000.0) else 0.0
        val safePlanned = when (kind) {
            ExpenseKind.WEEKLY -> safeWeekCount * safeWeeklyBudget
            ExpenseKind.ITEMIZED, ExpenseKind.AMOUNTS -> 0.0
            ExpenseKind.SIMPLE -> plannedAmount.coerceIn(0.0, 1_000_000_000.0)
        }
        val safePaid = if (kind == ExpenseKind.SIMPLE) paidAmount.coerceIn(0.0, 1_000_000_000.0) else 0.0

        val id = newId("exp")
        val now = System.currentTimeMillis()
        db.withTransaction {
            dao.insertExpense(
                ExpenseEntity(
                    id = id,
                    monthId = monthId,
                    title = cleanTitle,
                    kind = kind.name,
                    plannedAmount = safePlanned,
                    paidAmount = safePaid,
                    weekCount = safeWeekCount.toLong(),
                    weeklyBudget = safeWeeklyBudget,
                    orderIndex = max(0L, nextOrderIndex),
                    createdAt = now,
                    updatedAt = now
                )
            )
            recalculateMonthTotals(monthId, now)
        }
        id
    }

    suspend fun updateSimpleExpense(
        monthId: String,
        expenseId: String,
        title: String,
        plannedAmount: Double,
        paidAmount: Double
    ): Result<Unit> = safeCall {
        val cleanTitle = title.trim().take(120)
        require(cleanTitle.isNotEmpty()) { "Введите название расхода" }
        require(plannedAmount in 0.0..1_000_000_000.0 && paidAmount in 0.0..1_000_000_000.0) {
            "Некорректная сумма"
        }

        val now = System.currentTimeMillis()
        db.withTransaction {
            dao.updateSimpleExpense(expenseId, cleanTitle, plannedAmount, paidAmount, now)
            recalculateMonthTotals(monthId, now)
        }
    }

    suspend fun updateGroupTitle(
        expenseId: String,
        title: String
    ): Result<Unit> = safeCall {
        val cleanTitle = title.trim().take(120)
        require(cleanTitle.isNotEmpty()) { "Введите название" }
        dao.updateExpenseTitle(expenseId, cleanTitle, System.currentTimeMillis())
    }

    suspend fun updateWeeklyConfig(
        monthId: String,
        expenseId: String,
        title: String,
        weekCount: Int,
        weeklyBudget: Double
    ): Result<Unit> = safeCall {
        val cleanTitle = title.trim().take(120)
        require(cleanTitle.isNotEmpty()) { "Введите название" }
        val safeWeeks = weekCount.coerceIn(1, 12)
        val safeBudget = weeklyBudget.coerceIn(0.0, 1_000_000_000.0)
        val now = System.currentTimeMillis()

        db.withTransaction {
            dao.updateWeeklyConfig(
                expenseId = expenseId,
                title = cleanTitle,
                weekCount = safeWeeks.toLong(),
                weeklyBudget = safeBudget,
                plannedAmount = safeWeeks * safeBudget,
                updatedAt = now
            )
            recalculateMonthTotals(monthId, now)
        }
    }

    suspend fun deleteExpense(monthId: String, expenseId: String): Result<Unit> = safeCall {
        val now = System.currentTimeMillis()
        db.withTransaction {
            dao.deleteExpenseById(expenseId)
            recalculateMonthTotals(monthId, now)
        }
    }

    suspend fun reorderExpenses(orderedIds: List<String>): Result<Unit> = safeCall {
        if (orderedIds.isEmpty()) return@safeCall
        val now = System.currentTimeMillis()
        db.withTransaction {
            orderedIds.forEachIndexed { index, expenseId ->
                dao.updateExpenseOrder(expenseId, index.toLong(), now)
            }
        }
    }

    suspend fun mergeExpensesIntoGroup(
        monthId: String,
        expenseIds: List<String>,
        newGroupTitle: String?,
        targetGroupId: String?
    ): Result<String> = safeCall {
        val uniqueIds = expenseIds.distinct()
        require(uniqueIds.isNotEmpty()) { "Выберите статьи для объединения" }
        val isIntoExisting = !targetGroupId.isNullOrBlank()
        if (!isIntoExisting) {
            require(uniqueIds.size >= 2) { "Выберите хотя бы 2 статьи" }
            require(!newGroupTitle.isNullOrBlank()) { "Введите название группы" }
        } else {
            require(targetGroupId !in uniqueIds) { "Нельзя объединить группу саму в себя" }
        }

        val now = System.currentTimeMillis()
        var resultGroupId = ""

        db.withTransaction {
            val allMonthExpenses = dao.getExpensesOnce(monthId)
            val selected = allMonthExpenses.filter { it.id in uniqueIds }
            require(selected.isNotEmpty()) { "Выбранные статьи не найдены" }
            require(selected.none { ExpenseKind.safeParse(it.kind) == ExpenseKind.WEEKLY }) {
                "Еженедельные группы нельзя объединить"
            }
            if (!isIntoExisting) {
                require(selected.size >= 2) { "Выберите хотя бы 2 статьи" }
            }

            val existingTarget = if (isIntoExisting) {
                val target = dao.getExpenseById(targetGroupId!!)
                    ?: throw IllegalStateException("Целевая группа не найдена")
                require(target.monthId == monthId && ExpenseKind.safeParse(target.kind) == ExpenseKind.ITEMIZED) {
                    "Выбранная группа недоступна"
                }
                target
            } else null

            val finalGroupId = if (existingTarget != null) {
                existingTarget.id
            } else {
                val createdId = newId("exp")
                val insertOrder = selected.minOf { it.orderIndex }
                dao.insertExpense(
                    ExpenseEntity(
                        id = createdId,
                        monthId = monthId,
                        title = newGroupTitle!!.trim().take(120),
                        kind = ExpenseKind.ITEMIZED.name,
                        plannedAmount = 0.0,
                        paidAmount = 0.0,
                        weekCount = 0L,
                        weeklyBudget = 0.0,
                        orderIndex = insertOrder,
                        createdAt = now,
                        updatedAt = now
                    )
                )
                createdId
            }

            val startingOrder = if (existingTarget != null) {
                (dao.getSubItemsOnce(existingTarget.id).maxOfOrNull { it.orderIndex } ?: -1L) + 1L
            } else 0L

            val newSubItems = mutableListOf<ExpenseSubItemEntity>()
            var nextOrder = startingOrder

            selected.forEach { exp ->
                when (ExpenseKind.safeParse(exp.kind)) {
                    ExpenseKind.SIMPLE -> {
                        newSubItems += ExpenseSubItemEntity(
                            id = newId("itm"),
                            monthId = monthId,
                            expenseId = finalGroupId,
                            title = exp.title.trim().take(120),
                            plannedAmount = exp.plannedAmount,
                            paidAmount = exp.paidAmount,
                            weekNumber = 0L,
                            orderIndex = nextOrder++,
                            createdAt = now,
                            updatedAt = now
                        )
                    }
                    ExpenseKind.ITEMIZED -> {
                        val children = dao.getSubItemsOnce(exp.id)
                        children.forEach { child ->
                            newSubItems += ExpenseSubItemEntity(
                                id = newId("itm"),
                                monthId = monthId,
                                expenseId = finalGroupId,
                                title = child.title.trim().take(120).ifEmpty { exp.title.trim().take(120) },
                                plannedAmount = child.plannedAmount,
                                paidAmount = child.paidAmount,
                                weekNumber = 0L,
                                orderIndex = nextOrder++,
                                createdAt = now,
                                updatedAt = now
                            )
                        }
                    }
                    ExpenseKind.AMOUNTS -> {
                        val children = dao.getSubItemsOnce(exp.id)
                        children.forEachIndexed { idx, child ->
                            val label = "${exp.title.trim()} #${idx + 1}".take(120)
                            newSubItems += ExpenseSubItemEntity(
                                id = newId("itm"),
                                monthId = monthId,
                                expenseId = finalGroupId,
                                title = label,
                                plannedAmount = child.plannedAmount,
                                paidAmount = child.paidAmount,
                                weekNumber = 0L,
                                orderIndex = nextOrder++,
                                createdAt = now,
                                updatedAt = now
                            )
                        }
                    }
                    ExpenseKind.WEEKLY -> Unit
                }
            }

            if (newSubItems.isNotEmpty()) {
                dao.insertSubItems(newSubItems)
            }

            selected.forEach { exp ->
                dao.deleteExpenseById(exp.id)
            }

            val remainingExpenses = dao.getExpensesOnce(monthId)
            remainingExpenses.forEachIndexed { index, entity ->
                if (entity.orderIndex != index.toLong()) {
                    dao.updateExpenseOrder(entity.id, index.toLong(), now)
                }
            }

            recalculateExpenseAndMonthTotals(monthId, finalGroupId, now)
            resultGroupId = finalGroupId
        }

        resultGroupId
    }

    // ---- Sub-item CRUD (ITEMIZED & WEEKLY) ----
    suspend fun addSubItem(
        monthId: String,
        expenseId: String,
        kind: ExpenseKind,
        title: String,
        plannedAmount: Double,
        paidAmount: Double,
        weekNumber: Int,
        nextOrderIndex: Long
    ): Result<Unit> = safeCall {
        val cleanTitle = if (kind == ExpenseKind.AMOUNTS) {
            title.trim().take(120)
        } else {
            title.trim().take(120).also { require(it.isNotEmpty()) { "Введите наименование" } }
        }
        val safePlanned = plannedAmount.coerceIn(0.0, 1_000_000_000.0)
        val safePaid = when (kind) {
            ExpenseKind.WEEKLY, ExpenseKind.AMOUNTS -> safePlanned
            else -> paidAmount.coerceIn(0.0, 1_000_000_000.0)
        }
        val safeWeek = if (kind == ExpenseKind.WEEKLY) weekNumber.coerceIn(1, 12) else 0
        val now = System.currentTimeMillis()

        db.withTransaction {
            dao.insertSubItem(
                ExpenseSubItemEntity(
                    id = newId("itm"),
                    monthId = monthId,
                    expenseId = expenseId,
                    title = cleanTitle,
                    plannedAmount = safePlanned,
                    paidAmount = safePaid,
                    weekNumber = safeWeek.toLong(),
                    orderIndex = max(0L, nextOrderIndex),
                    createdAt = now,
                    updatedAt = now
                )
            )
            recalculateExpenseAndMonthTotals(monthId, expenseId, now)
        }
    }

    suspend fun updateSubItem(
        monthId: String,
        expenseId: String,
        itemId: String,
        kind: ExpenseKind,
        title: String,
        plannedAmount: Double,
        paidAmount: Double,
        weekNumber: Int
    ): Result<Unit> = safeCall {
        val cleanTitle = if (kind == ExpenseKind.AMOUNTS) {
            title.trim().take(120)
        } else {
            title.trim().take(120).also { require(it.isNotEmpty()) { "Введите наименование" } }
        }
        val safePlanned = plannedAmount.coerceIn(0.0, 1_000_000_000.0)
        val safePaid = when (kind) {
            ExpenseKind.WEEKLY, ExpenseKind.AMOUNTS -> safePlanned
            else -> paidAmount.coerceIn(0.0, 1_000_000_000.0)
        }
        val safeWeek = if (kind == ExpenseKind.WEEKLY) weekNumber.coerceIn(1, 12) else 0
        val now = System.currentTimeMillis()

        db.withTransaction {
            dao.updateSubItem(itemId, cleanTitle, safePlanned, safePaid, safeWeek.toLong(), now)
            recalculateExpenseAndMonthTotals(monthId, expenseId, now)
        }
    }

    suspend fun deleteSubItem(
        monthId: String,
        expenseId: String,
        itemId: String
    ): Result<Unit> = safeCall {
        val now = System.currentTimeMillis()
        db.withTransaction {
            dao.deleteSubItemById(itemId)
            recalculateExpenseAndMonthTotals(monthId, expenseId, now)
        }
    }

    suspend fun extractSubItemToExpense(
        monthId: String,
        expenseId: String,
        itemId: String
    ): Result<String> = safeCall {
        val now = System.currentTimeMillis()
        var newExpenseId = ""
        db.withTransaction {
            val group = dao.getExpenseById(expenseId)
                ?: throw IllegalStateException("Группа не найдена")
            val item = dao.getSubItemsOnce(expenseId).firstOrNull { it.id == itemId }
                ?: throw IllegalStateException("Пункт не найден")
            val groupKind = ExpenseKind.safeParse(group.kind)

            val extractedTitle = item.title.trim().take(120).ifEmpty {
                group.title.trim().take(120).ifEmpty { "Расход" }
            }
            val extractedPlanned = item.plannedAmount.coerceIn(0.0, 1_000_000_000.0)
            val extractedPaid = when (groupKind) {
                ExpenseKind.WEEKLY, ExpenseKind.AMOUNTS -> extractedPlanned
                else -> item.paidAmount.coerceIn(0.0, 1_000_000_000.0)
            }

            val allExpenses = dao.getExpensesOnce(monthId).toMutableList()
            val groupIndex = allExpenses.indexOfFirst { it.id == expenseId }
            val createdId = newId("exp")
            val newEntity = ExpenseEntity(
                id = createdId,
                monthId = monthId,
                title = extractedTitle,
                kind = ExpenseKind.SIMPLE.name,
                plannedAmount = extractedPlanned,
                paidAmount = extractedPaid,
                weekCount = 0L,
                weeklyBudget = 0.0,
                orderIndex = if (groupIndex >= 0) groupIndex + 1L else allExpenses.size.toLong(),
                createdAt = now,
                updatedAt = now
            )

            dao.deleteSubItemById(itemId)
            dao.insertExpense(newEntity)

            val insertAt = if (groupIndex >= 0) groupIndex + 1 else allExpenses.size
            allExpenses.add(insertAt, newEntity)
            allExpenses.forEachIndexed { idx, entity ->
                if (entity.orderIndex != idx.toLong()) {
                    dao.updateExpenseOrder(entity.id, idx.toLong(), now)
                }
            }

            recalculateExpenseAndMonthTotals(monthId, expenseId, now)
            newExpenseId = createdId
        }
        newExpenseId
    }

    // ---- Rollup helpers ----
    private suspend fun recalculateExpenseAndMonthTotals(
        monthId: String,
        expenseId: String,
        now: Long
    ) {
        val exp = dao.getExpenseById(expenseId) ?: return
        when (ExpenseKind.safeParse(exp.kind)) {
            ExpenseKind.ITEMIZED -> {
                val planned = dao.sumSubItemPlanned(expenseId)
                val paid = dao.sumSubItemPaid(expenseId)
                dao.updateExpenseTotals(expenseId, planned, paid, now)
            }
            ExpenseKind.WEEKLY -> {
                val planned = exp.weekCount * exp.weeklyBudget
                val paid = dao.sumSubItemPlanned(expenseId)
                dao.updateExpenseTotals(expenseId, planned, paid, now)
            }
            ExpenseKind.AMOUNTS -> {
                val total = dao.sumSubItemPlanned(expenseId)
                dao.updateExpenseTotals(expenseId, total, total, now)
            }
            ExpenseKind.SIMPLE -> Unit
        }
        recalculateMonthTotals(monthId, now)
    }

    private suspend fun recalculateMonthTotals(monthId: String, now: Long) {
        val totalIncome = dao.sumIncomes(monthId)
        val totalPlanned = dao.sumPlannedExpenses(monthId)
        val totalPaid = dao.sumPaidExpenses(monthId)
        dao.updateMonthTotals(monthId, totalIncome, totalPlanned, totalPaid, now)
    }

    private suspend fun <T> safeCall(block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    private fun newId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    private fun MonthEntity.toDomain() = MonthBudget(
        id = id,
        title = title,
        year = year,
        monthNumber = monthNumber,
        sortOrder = sortOrder,
        totalIncome = totalIncome,
        totalPlannedExpense = totalPlannedExpense,
        totalPaidExpense = totalPaidExpense,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun IncomeEntity.toDomain() = IncomeEntry(
        id = id,
        title = title,
        amount = amount,
        orderIndex = orderIndex,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun ExpenseEntity.toDomain() = ExpenseEntry(
        id = id,
        title = title,
        kind = kind,
        plannedAmount = plannedAmount,
        paidAmount = paidAmount,
        weekCount = weekCount,
        weeklyBudget = weeklyBudget,
        orderIndex = orderIndex,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun ExpenseSubItemEntity.toDomain() = ExpenseSubItem(
        id = id,
        expenseId = expenseId,
        title = title,
        plannedAmount = plannedAmount,
        paidAmount = paidAmount,
        weekNumber = weekNumber,
        orderIndex = orderIndex,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private companion object {
        const val KEY_SAMPLE_SEEDED = "sample_seeded"
    }
}
