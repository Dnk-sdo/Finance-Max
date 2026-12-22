package com.example.data

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

data class MeterConfig(
    val coldOffset: Double = DEFAULT_COLD_OFFSET,
    val hotOffset: Double = DEFAULT_HOT_OFFSET,
    val coldAccount: String = DEFAULT_COLD_ACCOUNT,
    val hotAccount: String = DEFAULT_HOT_ACCOUNT,
    val dekAccount: String = DEFAULT_DEK_ACCOUNT,
    val baselineCold: Double = DEFAULT_BASELINE_COLD,
    val baselineHot: Double = DEFAULT_BASELINE_HOT
) {
    companion object {
        const val DEFAULT_COLD_OFFSET = 1085.0
        const val DEFAULT_HOT_OFFSET = 461.0
        const val DEFAULT_COLD_ACCOUNT = "115379481"
        const val DEFAULT_HOT_ACCOUNT = "115379481"
        const val DEFAULT_DEK_ACCOUNT = "300026769"
        // Previous readings prior to seeded November 2026 so consumption matches CSV exactly:
        // 27.697 - 22.392 = 5.305 and 11.41 - 9.097 = 2.313
        const val DEFAULT_BASELINE_COLD = 22.392
        const val DEFAULT_BASELINE_HOT = 9.097
    }
}

data class WaterMeterReading(
    val id: String,
    val title: String,
    val year: Int,
    val monthNumber: Int,
    val sortOrder: Int,
    val coldReading: Double,
    val hotReading: Double,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class WaterMeterComputedRow(
    val reading: WaterMeterReading,
    val previousCold: Double,
    val previousHot: Double,
    val coldSubmit: Double,
    val hotSubmit: Double,
    val hotDekSubmit: Double,
    val coldConsumption: Double,
    val hotConsumption: Double,
    val totalConsumption: Double,
    val isFirstMonth: Boolean
)

object WaterFormat {
    private val ruSymbols = DecimalFormatSymbols(Locale.forLanguageTag("ru-RU")).apply {
        groupingSeparator = ' '
        decimalSeparator = ','
    }
    private val displayFormatter = DecimalFormat("#,##0.###", ruSymbols)
    private val copyFormatter = DecimalFormat("0.###", ruSymbols).apply {
        isGroupingUsed = false
    }
    private val editableFormatter = DecimalFormat("0.###", DecimalFormatSymbols(Locale.US)).apply {
        isGroupingUsed = false
    }

    fun round3(value: Double): Double {
        if (!value.isFinite()) return 0.0
        return BigDecimal.valueOf(value)
            .setScale(3, RoundingMode.HALF_UP)
            .toDouble()
    }

    fun formatDisplay(value: Double): String {
        val rounded = round3(value)
        val clean = if (abs(rounded) < 0.0005) 0.0 else rounded
        val body = displayFormatter.format(abs(clean))
        return if (clean < 0) "−$body" else body
    }

    fun formatCubic(value: Double): String = "${formatDisplay(value)} м³"

    fun formatCopy(value: Double): String {
        val rounded = round3(value)
        val clean = if (abs(rounded) < 0.0005) 0.0 else rounded
        return copyFormatter.format(clean)
    }

    fun formatEditable(value: Double): String {
        val rounded = round3(value)
        if (abs(rounded) < 0.0005) return "0"
        return editableFormatter.format(rounded)
    }

    fun formatOffsetBadge(offset: Double): String {
        val rounded = round3(offset)
        return if (abs(rounded) < 0.0005) "без сдвига" else "+${formatDisplay(rounded)}"
    }

    fun parseReading(input: String): Double? {
        val normalized = input
            .replace("\u00A0", "")
            .replace(" ", "")
            .replace(",", ".")
            .trim()
        if (normalized.isEmpty()) return null
        val parsed = normalized.toDoubleOrNull() ?: return null
        if (!parsed.isFinite() || parsed < 0.0 || parsed > 1_000_000.0) return null
        return round3(parsed)
    }
}

fun computeMeterHistory(
    readingsDesc: List<WaterMeterReading>,
    config: MeterConfig
): List<WaterMeterComputedRow> {
    if (readingsDesc.isEmpty()) return emptyList()
    val chrono = readingsDesc.sortedBy { it.sortOrder }
    val computed = mutableListOf<WaterMeterComputedRow>()
    var prevCold = config.baselineCold
    var prevHot = config.baselineHot

    chrono.forEachIndexed { index, r ->
        val coldSubmit = WaterFormat.round3(r.coldReading + config.coldOffset)
        val hotSubmit = WaterFormat.round3(r.hotReading + config.hotOffset)
        val hotDekSubmit = WaterFormat.round3(r.hotReading)
        val coldConsumption = WaterFormat.round3(r.coldReading - prevCold)
        val hotConsumption = WaterFormat.round3(r.hotReading - prevHot)
        val totalConsumption = WaterFormat.round3(coldConsumption + hotConsumption)

        computed += WaterMeterComputedRow(
            reading = r,
            previousCold = prevCold,
            previousHot = prevHot,
            coldSubmit = coldSubmit,
            hotSubmit = hotSubmit,
            hotDekSubmit = hotDekSubmit,
            coldConsumption = coldConsumption,
            hotConsumption = hotConsumption,
            totalConsumption = totalConsumption,
            isFirstMonth = index == 0
        )

        prevCold = r.coldReading
        prevHot = r.hotReading
    }

    return computed.sortedByDescending { it.reading.sortOrder }
}

fun buildMeterMonthId(year: Int, monthNumber: Int): String =
    "%04d-%02d".format(Locale.US, year, monthNumber)

object WaterMeterSeed {
    fun initialReadings(nowMs: Long): List<WaterMeterReading> = listOf(
        WaterMeterReading(
            id = "2026-11",
            title = monthTitle(2026, 11),
            year = 2026,
            monthNumber = 11,
            sortOrder = 202611,
            coldReading = 27.697,
            hotReading = 11.41,
            createdAt = nowMs,
            updatedAt = nowMs
        ),
        WaterMeterReading(
            id = "2026-12",
            title = monthTitle(2026, 12),
            year = 2026,
            monthNumber = 12,
            sortOrder = 202612,
            coldReading = 32.766,
            hotReading = 14.083,
            createdAt = nowMs,
            updatedAt = nowMs
        )
    )
}
