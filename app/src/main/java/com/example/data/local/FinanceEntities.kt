package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "app_meta")
data class AppMetaEntity(
    @PrimaryKey val key: String,
    val value: String
)

@Entity(tableName = "months")
data class MonthEntity(
    @PrimaryKey val id: String,
    val title: String,
    val year: Long,
    val monthNumber: Long,
    val sortOrder: Long,
    val totalIncome: Double,
    val totalPlannedExpense: Double,
    val totalPaidExpense: Double,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "incomes",
    foreignKeys = [
        ForeignKey(
            entity = MonthEntity::class,
            parentColumns = ["id"],
            childColumns = ["monthId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("monthId")]
)
data class IncomeEntity(
    @PrimaryKey val id: String,
    val monthId: String,
    val title: String,
    val amount: Double,
    val orderIndex: Long,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = MonthEntity::class,
            parentColumns = ["id"],
            childColumns = ["monthId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("monthId")]
)
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val monthId: String,
    val title: String,
    val kind: String,
    val plannedAmount: Double,
    val paidAmount: Double,
    val weekCount: Long,
    val weeklyBudget: Double,
    val orderIndex: Long,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "expense_sub_items",
    foreignKeys = [
        ForeignKey(
            entity = MonthEntity::class,
            parentColumns = ["id"],
            childColumns = ["monthId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExpenseEntity::class,
            parentColumns = ["id"],
            childColumns = ["expenseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("monthId"), Index("expenseId")]
)
data class ExpenseSubItemEntity(
    @PrimaryKey val id: String,
    val monthId: String,
    val expenseId: String,
    val title: String,
    val plannedAmount: Double,
    val paidAmount: Double,
    val weekNumber: Long,
    val orderIndex: Long,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "water_meter_readings")
data class WaterMeterReadingEntity(
    @PrimaryKey val id: String,
    val title: String,
    val year: Int,
    val monthNumber: Int,
    val sortOrder: Int,
    val coldReading: Double,
    val hotReading: Double,
    val createdAt: Long,
    val updatedAt: Long
)

