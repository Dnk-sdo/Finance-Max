package com.example.data

import androidx.room.withTransaction
import com.example.data.local.AppMetaEntity
import com.example.data.local.FinLedgerDatabase
import com.example.data.local.WaterMeterReadingEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

class WaterMetersRepository(
    private val db: FinLedgerDatabase
) {
    private val dao = db.financeDao()
    private val _config = MutableStateFlow(MeterConfig())
    val config: StateFlow<MeterConfig> = _config.asStateFlow()

    fun observeReadings(): Flow<List<WaterMeterReading>> =
        dao.observeMeterReadings().map { list -> list.map { it.toModel() } }

    suspend fun loadConfig(): MeterConfig {
        val loaded = MeterConfig(
            coldOffset = dao.getMeta(KEY_COLD_OFFSET)?.toDoubleOrNull()
                ?: MeterConfig.DEFAULT_COLD_OFFSET,
            hotOffset = dao.getMeta(KEY_HOT_OFFSET)?.toDoubleOrNull()
                ?: MeterConfig.DEFAULT_HOT_OFFSET,
            coldAccount = dao.getMeta(KEY_COLD_ACCOUNT)?.takeIf { it.isNotBlank() }
                ?: MeterConfig.DEFAULT_COLD_ACCOUNT,
            hotAccount = dao.getMeta(KEY_HOT_ACCOUNT)?.takeIf { it.isNotBlank() }
                ?: MeterConfig.DEFAULT_HOT_ACCOUNT,
            dekAccount = dao.getMeta(KEY_DEK_ACCOUNT)?.takeIf { it.isNotBlank() }
                ?: MeterConfig.DEFAULT_DEK_ACCOUNT,
            baselineCold = dao.getMeta(KEY_BASELINE_COLD)?.toDoubleOrNull()
                ?: MeterConfig.DEFAULT_BASELINE_COLD,
            baselineHot = dao.getMeta(KEY_BASELINE_HOT)?.toDoubleOrNull()
                ?: MeterConfig.DEFAULT_BASELINE_HOT
        )
        _config.value = loaded
        return loaded
    }

    suspend fun ensureInitialSeeded(): Result<String?> = safeCall {
        val now = System.currentTimeMillis()
        var seededLatestId: String? = null
        db.withTransaction {
            val alreadySeeded = dao.getMeta(KEY_SEEDED) == "true"
            if (!alreadySeeded) {
                persistConfigInternal(MeterConfig())
                val seedEntities = WaterMeterSeed.initialReadings(now).map { it.toEntity() }
                dao.insertMeterReadings(seedEntities)
                dao.setMeta(AppMetaEntity(KEY_SEEDED, "true"))
                seededLatestId = seedEntities.maxByOrNull { it.sortOrder }?.id
            }
        }
        loadConfig()
        seededLatestId
    }

    suspend fun saveReading(
        year: Int,
        monthNumber: Int,
        coldReading: Double,
        hotReading: Double
    ): Result<String> = safeCall {
        require(year in 2000..2100) { "Некорректный год" }
        require(monthNumber in 1..12) { "Некорректный месяц" }
        val cleanCold = WaterFormat.round3(coldReading)
        val cleanHot = WaterFormat.round3(hotReading)
        require(cleanCold >= 0.0 && cleanCold <= 1_000_000.0) { "Некорректное показание ХВС" }
        require(cleanHot >= 0.0 && cleanHot <= 1_000_000.0) { "Некорректное показание ГВС" }

        val id = buildMeterMonthId(year, monthNumber)
        val now = System.currentTimeMillis()
        val existing = dao.getMeterReadingById(id)
        val entity = WaterMeterReadingEntity(
            id = id,
            title = monthTitle(year, monthNumber),
            year = year,
            monthNumber = monthNumber,
            sortOrder = year * 100 + monthNumber,
            coldReading = cleanCold,
            hotReading = cleanHot,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        dao.upsertMeterReading(entity)
        id
    }

    suspend fun deleteReading(id: String): Result<Unit> = safeCall {
        dao.deleteMeterReadingById(id)
    }

    suspend fun saveConfig(config: MeterConfig): Result<Unit> = safeCall {
        val sanitized = MeterConfig(
            coldOffset = WaterFormat.round3(config.coldOffset.coerceIn(0.0, 1_000_000.0)),
            hotOffset = WaterFormat.round3(config.hotOffset.coerceIn(0.0, 1_000_000.0)),
            coldAccount = config.coldAccount.trim().take(40),
            hotAccount = config.hotAccount.trim().take(40),
            dekAccount = config.dekAccount.trim().take(40),
            baselineCold = WaterFormat.round3(config.baselineCold.coerceIn(0.0, 1_000_000.0)),
            baselineHot = WaterFormat.round3(config.baselineHot.coerceIn(0.0, 1_000_000.0))
        )
        db.withTransaction {
            persistConfigInternal(sanitized)
        }
        _config.value = sanitized
    }

    private suspend fun persistConfigInternal(config: MeterConfig) {
        dao.setMeta(AppMetaEntity(KEY_COLD_OFFSET, WaterFormat.formatEditable(config.coldOffset)))
        dao.setMeta(AppMetaEntity(KEY_HOT_OFFSET, WaterFormat.formatEditable(config.hotOffset)))
        dao.setMeta(AppMetaEntity(KEY_COLD_ACCOUNT, config.coldAccount))
        dao.setMeta(AppMetaEntity(KEY_HOT_ACCOUNT, config.hotAccount))
        dao.setMeta(AppMetaEntity(KEY_DEK_ACCOUNT, config.dekAccount))
        dao.setMeta(AppMetaEntity(KEY_BASELINE_COLD, WaterFormat.formatEditable(config.baselineCold)))
        dao.setMeta(AppMetaEntity(KEY_BASELINE_HOT, WaterFormat.formatEditable(config.baselineHot)))
    }

    private inline fun <T> safeCall(block: () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun WaterMeterReadingEntity.toModel() = WaterMeterReading(
        id = id,
        title = title,
        year = year,
        monthNumber = monthNumber,
        sortOrder = sortOrder,
        coldReading = coldReading,
        hotReading = hotReading,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun WaterMeterReading.toEntity() = WaterMeterReadingEntity(
        id = id,
        title = title,
        year = year,
        monthNumber = monthNumber,
        sortOrder = sortOrder,
        coldReading = coldReading,
        hotReading = hotReading,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        private const val KEY_SEEDED = "meters_seeded"
        private const val KEY_COLD_OFFSET = "meters_cold_offset"
        private const val KEY_HOT_OFFSET = "meters_hot_offset"
        private const val KEY_COLD_ACCOUNT = "meters_cold_account"
        private const val KEY_HOT_ACCOUNT = "meters_hot_account"
        private const val KEY_DEK_ACCOUNT = "meters_dek_account"
        private const val KEY_BASELINE_COLD = "meters_baseline_cold"
        private const val KEY_BASELINE_HOT = "meters_baseline_hot"
    }
}
