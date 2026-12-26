package com.example.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.local.AppMetaEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.ExpenseSubItemEntity
import com.example.data.local.FinLedgerDatabase
import com.example.data.local.IncomeEntity
import com.example.data.local.MonthEntity
import com.example.data.local.WaterMeterReadingEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupSummary(
    val exportedAt: Long,
    val schemaVersion: Int,
    val monthsCount: Int,
    val incomesCount: Int,
    val expensesCount: Int,
    val subItemsCount: Int,
    val meterReadingsCount: Int
)

data class ParsedBackup(
    val summary: BackupSummary,
    val appMeta: List<AppMetaEntity>,
    val months: List<MonthEntity>,
    val incomes: List<IncomeEntity>,
    val expenses: List<ExpenseEntity>,
    val subItems: List<ExpenseSubItemEntity>,
    val meterReadings: List<WaterMeterReadingEntity>
)

class LocalBackupManager(
    private val context: Context,
    private val db: FinLedgerDatabase
) {
    private val dao = db.financeDao()

    fun suggestedFileName(): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return "finledger_backup_$stamp.json"
    }

    suspend fun exportToUri(uri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        safeCall {
            val snapshot = db.withTransaction {
                BackupSnapshot(
                    appMeta = dao.getAllMetaOnce(),
                    months = dao.getAllMonthsOnce(),
                    incomes = dao.getAllIncomesOnce(),
                    expenses = dao.getAllExpensesOnce(),
                    subItems = dao.getAllSubItemsOnce(),
                    meterReadings = dao.getAllMeterReadingsOnce()
                )
            }

            val exportedAt = System.currentTimeMillis()
            val json = serializeSnapshot(snapshot, exportedAt)

            val output = context.contentResolver.openOutputStream(uri, "wt")
                ?: throw IOException("Не удалось открыть файл для записи")
            output.use { stream ->
                stream.write(json.toString(2).toByteArray(Charsets.UTF_8))
                stream.flush()
            }

            BackupSummary(
                exportedAt = exportedAt,
                schemaVersion = BACKUP_SCHEMA_VERSION,
                monthsCount = snapshot.months.size,
                incomesCount = snapshot.incomes.size,
                expensesCount = snapshot.expenses.size,
                subItemsCount = snapshot.subItems.size,
                meterReadingsCount = snapshot.meterReadings.size
            )
        }
    }

    suspend fun readAndValidateBackup(uri: Uri): Result<ParsedBackup> = withContext(Dispatchers.IO) {
        safeCall {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IOException("Не удалось открыть выбранный файл")
            val rawText = input.use { stream ->
                val bytes = stream.readBytes()
                if (bytes.size > MAX_BACKUP_BYTES) {
                    throw IllegalArgumentException("Файл резервной копии слишком большой")
                }
                bytes.toString(Charsets.UTF_8)
            }
            if (rawText.isBlank()) {
                throw IllegalArgumentException("Выбранный файл пуст")
            }

            parseBackupJson(rawText)
        }
    }

    suspend fun restoreBackup(backup: ParsedBackup): Result<BackupSummary> = withContext(Dispatchers.IO) {
        safeCall {
            val validMonthIds = backup.months.map { it.id }.toSet()
            val validExpenseIds = backup.expenses.filter { it.monthId in validMonthIds }.map { it.id }.toSet()

            val safeIncomes = backup.incomes.filter { it.monthId in validMonthIds }
            val safeExpenses = backup.expenses.filter { it.monthId in validMonthIds }
            val safeSubItems = backup.subItems.filter {
                it.monthId in validMonthIds && it.expenseId in validExpenseIds
            }

            val metaMap = backup.appMeta.associateBy { it.key }.toMutableMap()
            metaMap["sample_seeded"] = AppMetaEntity("sample_seeded", "true")
            metaMap["meters_seeded"] = AppMetaEntity("meters_seeded", "true")

            db.withTransaction {
                dao.clearAllSubItems()
                dao.clearAllExpenses()
                dao.clearAllIncomes()
                dao.clearAllMonths()
                dao.clearAllMeterReadings()
                dao.clearAllMeta()

                dao.insertMetaList(metaMap.values.toList())
                if (backup.months.isNotEmpty()) {
                    dao.insertMonths(backup.months)
                }
                if (safeIncomes.isNotEmpty()) {
                    dao.insertIncomes(safeIncomes)
                }
                if (safeExpenses.isNotEmpty()) {
                    dao.insertExpenses(safeExpenses)
                }
                if (safeSubItems.isNotEmpty()) {
                    dao.insertSubItems(safeSubItems)
                }
                if (backup.meterReadings.isNotEmpty()) {
                    dao.insertMeterReadings(backup.meterReadings)
                }
            }

            backup.summary.copy(
                incomesCount = safeIncomes.size,
                expensesCount = safeExpenses.size,
                subItemsCount = safeSubItems.size
            )
        }
    }

    private fun serializeSnapshot(snapshot: BackupSnapshot, exportedAt: Long): JSONObject {
        return JSONObject().apply {
            put("app", BACKUP_APP_MARKER)
            put("schemaVersion", BACKUP_SCHEMA_VERSION)
            put("exportedAt", exportedAt)

            put("appMeta", JSONArray().apply {
                snapshot.appMeta.forEach { m ->
                    put(JSONObject().apply {
                        put("key", m.key)
                        put("value", m.value)
                    })
                }
            })

            put("months", JSONArray().apply {
                snapshot.months.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("title", m.title)
                        put("year", m.year)
                        put("monthNumber", m.monthNumber)
                        put("sortOrder", m.sortOrder)
                        put("totalIncome", m.totalIncome)
                        put("totalPlannedExpense", m.totalPlannedExpense)
                        put("totalPaidExpense", m.totalPaidExpense)
                        put("createdAt", m.createdAt)
                        put("updatedAt", m.updatedAt)
                    })
                }
            })

            put("incomes", JSONArray().apply {
                snapshot.incomes.forEach { inc ->
                    put(JSONObject().apply {
                        put("id", inc.id)
                        put("monthId", inc.monthId)
                        put("title", inc.title)
                        put("amount", inc.amount)
                        put("orderIndex", inc.orderIndex)
                        put("createdAt", inc.createdAt)
                        put("updatedAt", inc.updatedAt)
                    })
                }
            })

            put("expenses", JSONArray().apply {
                snapshot.expenses.forEach { exp ->
                    put(JSONObject().apply {
                        put("id", exp.id)
                        put("monthId", exp.monthId)
                        put("title", exp.title)
                        put("kind", exp.kind)
                        put("plannedAmount", exp.plannedAmount)
                        put("paidAmount", exp.paidAmount)
                        put("weekCount", exp.weekCount)
                        put("weeklyBudget", exp.weeklyBudget)
                        put("orderIndex", exp.orderIndex)
                        put("createdAt", exp.createdAt)
                        put("updatedAt", exp.updatedAt)
                    })
                }
            })

            put("expenseSubItems", JSONArray().apply {
                snapshot.subItems.forEach { sub ->
                    put(JSONObject().apply {
                        put("id", sub.id)
                        put("monthId", sub.monthId)
                        put("expenseId", sub.expenseId)
                        put("title", sub.title)
                        put("plannedAmount", sub.plannedAmount)
                        put("paidAmount", sub.paidAmount)
                        put("weekNumber", sub.weekNumber)
                        put("orderIndex", sub.orderIndex)
                        put("createdAt", sub.createdAt)
                        put("updatedAt", sub.updatedAt)
                    })
                }
            })

            put("waterMeterReadings", JSONArray().apply {
                snapshot.meterReadings.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("title", r.title)
                        put("year", r.year)
                        put("monthNumber", r.monthNumber)
                        put("sortOrder", r.sortOrder)
                        put("coldReading", r.coldReading)
                        put("hotReading", r.hotReading)
                        put("createdAt", r.createdAt)
                        put("updatedAt", r.updatedAt)
                    })
                }
            })
        }
    }

    private fun parseBackupJson(rawText: String): ParsedBackup {
        val root = try {
            JSONObject(rawText)
        } catch (e: Exception) {
            throw IllegalArgumentException("Файл не является корректной резервной копией JSON")
        }

        val appMarker = root.optString("app")
        if (appMarker != BACKUP_APP_MARKER) {
            throw IllegalArgumentException("Этот файл создан другим приложением")
        }
        val schemaVersion = root.optInt("schemaVersion", -1)
        if (schemaVersion !in 1..BACKUP_SCHEMA_VERSION) {
            throw IllegalArgumentException("Неподдерживаемая версия формата резервной копии")
        }

        val exportedAt = root.optLong("exportedAt", 0L)

        val metaArr = root.optJSONArray("appMeta") ?: JSONArray()
        val appMeta = buildList {
            for (i in 0 until metaArr.length()) {
                val obj = metaArr.getJSONObject(i)
                val key = obj.optString("key")
                if (key.isNotBlank()) {
                    add(AppMetaEntity(key = key, value = obj.optString("value")))
                }
            }
        }

        val monthsArr = root.optJSONArray("months") ?: JSONArray()
        val months = buildList {
            for (i in 0 until monthsArr.length()) {
                val obj = monthsArr.getJSONObject(i)
                val id = obj.getString("id")
                add(
                    MonthEntity(
                        id = id,
                        title = obj.getString("title"),
                        year = obj.getLong("year"),
                        monthNumber = obj.getLong("monthNumber"),
                        sortOrder = obj.getLong("sortOrder"),
                        totalIncome = obj.optDouble("totalIncome", 0.0),
                        totalPlannedExpense = obj.optDouble("totalPlannedExpense", 0.0),
                        totalPaidExpense = obj.optDouble("totalPaidExpense", 0.0),
                        createdAt = obj.optLong("createdAt", 0L),
                        updatedAt = obj.optLong("updatedAt", 0L)
                    )
                )
            }
        }

        val incomesArr = root.optJSONArray("incomes") ?: JSONArray()
        val incomes = buildList {
            for (i in 0 until incomesArr.length()) {
                val obj = incomesArr.getJSONObject(i)
                add(
                    IncomeEntity(
                        id = obj.getString("id"),
                        monthId = obj.getString("monthId"),
                        title = obj.getString("title"),
                        amount = obj.optDouble("amount", 0.0),
                        orderIndex = obj.optLong("orderIndex", i.toLong()),
                        createdAt = obj.optLong("createdAt", 0L),
                        updatedAt = obj.optLong("updatedAt", 0L)
                    )
                )
            }
        }

        val expensesArr = root.optJSONArray("expenses") ?: JSONArray()
        val expenses = buildList {
            for (i in 0 until expensesArr.length()) {
                val obj = expensesArr.getJSONObject(i)
                add(
                    ExpenseEntity(
                        id = obj.getString("id"),
                        monthId = obj.getString("monthId"),
                        title = obj.getString("title"),
                        kind = obj.optString("kind", ExpenseKind.SIMPLE.name),
                        plannedAmount = obj.optDouble("plannedAmount", 0.0),
                        paidAmount = obj.optDouble("paidAmount", 0.0),
                        weekCount = obj.optLong("weekCount", 0L),
                        weeklyBudget = obj.optDouble("weeklyBudget", 0.0),
                        orderIndex = obj.optLong("orderIndex", i.toLong()),
                        createdAt = obj.optLong("createdAt", 0L),
                        updatedAt = obj.optLong("updatedAt", 0L)
                    )
                )
            }
        }

        val subArr = root.optJSONArray("expenseSubItems") ?: JSONArray()
        val subItems = buildList {
            for (i in 0 until subArr.length()) {
                val obj = subArr.getJSONObject(i)
                add(
                    ExpenseSubItemEntity(
                        id = obj.getString("id"),
                        monthId = obj.getString("monthId"),
                        expenseId = obj.getString("expenseId"),
                        title = obj.optString("title", ""),
                        plannedAmount = obj.optDouble("plannedAmount", 0.0),
                        paidAmount = obj.optDouble("paidAmount", 0.0),
                        weekNumber = obj.optLong("weekNumber", 0L),
                        orderIndex = obj.optLong("orderIndex", i.toLong()),
                        createdAt = obj.optLong("createdAt", 0L),
                        updatedAt = obj.optLong("updatedAt", 0L)
                    )
                )
            }
        }

        val metersArr = root.optJSONArray("waterMeterReadings") ?: JSONArray()
        val meterReadings = buildList {
            for (i in 0 until metersArr.length()) {
                val obj = metersArr.getJSONObject(i)
                add(
                    WaterMeterReadingEntity(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        year = obj.getInt("year"),
                        monthNumber = obj.getInt("monthNumber"),
                        sortOrder = obj.getInt("sortOrder"),
                        coldReading = obj.optDouble("coldReading", 0.0),
                        hotReading = obj.optDouble("hotReading", 0.0),
                        createdAt = obj.optLong("createdAt", 0L),
                        updatedAt = obj.optLong("updatedAt", 0L)
                    )
                )
            }
        }

        return ParsedBackup(
            summary = BackupSummary(
                exportedAt = exportedAt,
                schemaVersion = schemaVersion,
                monthsCount = months.size,
                incomesCount = incomes.size,
                expensesCount = expenses.size,
                subItemsCount = subItems.size,
                meterReadingsCount = meterReadings.size
            ),
            appMeta = appMeta,
            months = months,
            incomes = incomes,
            expenses = expenses,
            subItems = subItems,
            meterReadings = meterReadings
        )
    }

    private data class BackupSnapshot(
        val appMeta: List<AppMetaEntity>,
        val months: List<MonthEntity>,
        val incomes: List<IncomeEntity>,
        val expenses: List<ExpenseEntity>,
        val subItems: List<ExpenseSubItemEntity>,
        val meterReadings: List<WaterMeterReadingEntity>
    )

    private inline fun <T> safeCall(block: () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }

    companion object {
        const val BACKUP_APP_MARKER = "FinLedger"
        const val BACKUP_SCHEMA_VERSION = 1
        private const val MAX_BACKUP_BYTES = 20 * 1024 * 1024
    }
}
