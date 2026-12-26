package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {
    // Metadata
    @Query("SELECT value FROM app_meta WHERE `key` = :key LIMIT 1")
    suspend fun getMeta(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setMeta(meta: AppMetaEntity)

    // Months
    @Query("SELECT * FROM months ORDER BY sortOrder DESC")
    fun observeMonths(): Flow<List<MonthEntity>>

    @Query("SELECT * FROM months WHERE id = :monthId LIMIT 1")
    suspend fun getMonthById(monthId: String): MonthEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMonth(month: MonthEntity)

    @Query(
        "UPDATE months SET totalIncome = :totalIncome, totalPlannedExpense = :totalPlanned, " +
            "totalPaidExpense = :totalPaid, updatedAt = :updatedAt WHERE id = :monthId"
    )
    suspend fun updateMonthTotals(
        monthId: String,
        totalIncome: Double,
        totalPlanned: Double,
        totalPaid: Double,
        updatedAt: Long
    )

    @Query("DELETE FROM months WHERE id = :monthId")
    suspend fun deleteMonthById(monthId: String)

    // Incomes
    @Query("SELECT * FROM incomes WHERE monthId = :monthId ORDER BY orderIndex ASC, createdAt ASC")
    fun observeIncomes(monthId: String): Flow<List<IncomeEntity>>

    @Query("SELECT * FROM incomes WHERE monthId = :monthId ORDER BY orderIndex ASC, createdAt ASC")
    suspend fun getIncomesOnce(monthId: String): List<IncomeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIncome(income: IncomeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIncomes(incomes: List<IncomeEntity>)

    @Query("UPDATE incomes SET title = :title, amount = :amount, updatedAt = :updatedAt WHERE id = :incomeId")
    suspend fun updateIncome(incomeId: String, title: String, amount: Double, updatedAt: Long)

    @Query("DELETE FROM incomes WHERE id = :incomeId")
    suspend fun deleteIncomeById(incomeId: String)

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM incomes WHERE monthId = :monthId")
    suspend fun sumIncomes(monthId: String): Double

    // Expenses
    @Query("SELECT * FROM expenses WHERE monthId = :monthId ORDER BY orderIndex ASC, createdAt ASC")
    fun observeExpenses(monthId: String): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE monthId = :monthId ORDER BY orderIndex ASC, createdAt ASC")
    suspend fun getExpensesOnce(monthId: String): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE id = :expenseId LIMIT 1")
    suspend fun getExpenseById(expenseId: String): ExpenseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(expenses: List<ExpenseEntity>)

    @Query(
        "UPDATE expenses SET title = :title, plannedAmount = :plannedAmount, " +
            "paidAmount = :paidAmount, updatedAt = :updatedAt WHERE id = :expenseId"
    )
    suspend fun updateSimpleExpense(
        expenseId: String,
        title: String,
        plannedAmount: Double,
        paidAmount: Double,
        updatedAt: Long
    )

    @Query("UPDATE expenses SET title = :title, updatedAt = :updatedAt WHERE id = :expenseId")
    suspend fun updateExpenseTitle(expenseId: String, title: String, updatedAt: Long)

    @Query(
        "UPDATE expenses SET title = :title, weekCount = :weekCount, weeklyBudget = :weeklyBudget, " +
            "plannedAmount = :plannedAmount, updatedAt = :updatedAt WHERE id = :expenseId"
    )
    suspend fun updateWeeklyConfig(
        expenseId: String,
        title: String,
        weekCount: Long,
        weeklyBudget: Double,
        plannedAmount: Double,
        updatedAt: Long
    )

    @Query(
        "UPDATE expenses SET plannedAmount = :plannedAmount, paidAmount = :paidAmount, " +
            "updatedAt = :updatedAt WHERE id = :expenseId"
    )
    suspend fun updateExpenseTotals(
        expenseId: String,
        plannedAmount: Double,
        paidAmount: Double,
        updatedAt: Long
    )

    @Query("UPDATE expenses SET orderIndex = :orderIndex, updatedAt = :updatedAt WHERE id = :expenseId")
    suspend fun updateExpenseOrder(expenseId: String, orderIndex: Long, updatedAt: Long)

    @Query("DELETE FROM expenses WHERE id = :expenseId")
    suspend fun deleteExpenseById(expenseId: String)

    @Query("SELECT COALESCE(SUM(plannedAmount), 0.0) FROM expenses WHERE monthId = :monthId")
    suspend fun sumPlannedExpenses(monthId: String): Double

    @Query("SELECT COALESCE(SUM(paidAmount), 0.0) FROM expenses WHERE monthId = :monthId")
    suspend fun sumPaidExpenses(monthId: String): Double

    // Sub-items
    @Query("SELECT * FROM expense_sub_items WHERE expenseId = :expenseId ORDER BY orderIndex ASC, createdAt ASC")
    fun observeSubItems(expenseId: String): Flow<List<ExpenseSubItemEntity>>

    @Query("SELECT * FROM expense_sub_items WHERE expenseId = :expenseId ORDER BY orderIndex ASC, createdAt ASC")
    suspend fun getSubItemsOnce(expenseId: String): List<ExpenseSubItemEntity>

    @Query("SELECT * FROM expense_sub_items WHERE monthId = :monthId ORDER BY orderIndex ASC, createdAt ASC")
    fun observeMonthSubItems(monthId: String): Flow<List<ExpenseSubItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubItem(item: ExpenseSubItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubItems(items: List<ExpenseSubItemEntity>)

    @Query(
        "UPDATE expense_sub_items SET title = :title, plannedAmount = :plannedAmount, " +
            "paidAmount = :paidAmount, weekNumber = :weekNumber, updatedAt = :updatedAt WHERE id = :itemId"
    )
    suspend fun updateSubItem(
        itemId: String,
        title: String,
        plannedAmount: Double,
        paidAmount: Double,
        weekNumber: Long,
        updatedAt: Long
    )

    @Query("DELETE FROM expense_sub_items WHERE id = :itemId")
    suspend fun deleteSubItemById(itemId: String)

    @Query("SELECT COALESCE(SUM(plannedAmount), 0.0) FROM expense_sub_items WHERE expenseId = :expenseId")
    suspend fun sumSubItemPlanned(expenseId: String): Double

    @Query("SELECT COALESCE(SUM(paidAmount), 0.0) FROM expense_sub_items WHERE expenseId = :expenseId")
    suspend fun sumSubItemPaid(expenseId: String): Double

    // Water meter readings
    @Query("SELECT * FROM water_meter_readings ORDER BY sortOrder DESC")
    fun observeMeterReadings(): Flow<List<WaterMeterReadingEntity>>

    @Query("SELECT * FROM water_meter_readings WHERE id = :readingId LIMIT 1")
    suspend fun getMeterReadingById(readingId: String): WaterMeterReadingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeterReading(reading: WaterMeterReadingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeterReadings(readings: List<WaterMeterReadingEntity>)

    @Query("DELETE FROM water_meter_readings WHERE id = :readingId")
    suspend fun deleteMeterReadingById(readingId: String)

    // Backup & restore helpers
    @Query("SELECT * FROM app_meta ORDER BY `key` ASC")
    suspend fun getAllMetaOnce(): List<AppMetaEntity>

    @Query("SELECT * FROM months ORDER BY sortOrder ASC")
    suspend fun getAllMonthsOnce(): List<MonthEntity>

    @Query("SELECT * FROM incomes ORDER BY orderIndex ASC, createdAt ASC")
    suspend fun getAllIncomesOnce(): List<IncomeEntity>

    @Query("SELECT * FROM expenses ORDER BY orderIndex ASC, createdAt ASC")
    suspend fun getAllExpensesOnce(): List<ExpenseEntity>

    @Query("SELECT * FROM expense_sub_items ORDER BY orderIndex ASC, createdAt ASC")
    suspend fun getAllSubItemsOnce(): List<ExpenseSubItemEntity>

    @Query("SELECT * FROM water_meter_readings ORDER BY sortOrder ASC")
    suspend fun getAllMeterReadingsOnce(): List<WaterMeterReadingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMetaList(items: List<AppMetaEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMonths(months: List<MonthEntity>)

    @Query("DELETE FROM expense_sub_items")
    suspend fun clearAllSubItems()

    @Query("DELETE FROM expenses")
    suspend fun clearAllExpenses()

    @Query("DELETE FROM incomes")
    suspend fun clearAllIncomes()

    @Query("DELETE FROM months")
    suspend fun clearAllMonths()

    @Query("DELETE FROM water_meter_readings")
    suspend fun clearAllMeterReadings()

    @Query("DELETE FROM app_meta")
    suspend fun clearAllMeta()
}

