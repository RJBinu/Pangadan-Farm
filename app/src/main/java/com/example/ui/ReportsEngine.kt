package com.example.ui

import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.InventoryLog
import com.example.data.InventoryLogType
import com.example.data.LedgerEntry
import com.example.data.LedgerType
import com.example.data.ReportPeriod
import com.example.data.VehicleLog
import com.example.data.VehicleLogType
import com.example.data.Worker
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private val isoDateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)

fun todayIsoDate(): String = synchronized(isoDateFormatter) {
    isoDateFormatter.format(Date())
}

fun daysAgoIsoDate(days: Int): String = synchronized(isoDateFormatter) {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -days)
    isoDateFormatter.format(cal.time)
}

fun shiftIsoDate(dateStr: String, daysDelta: Int): String = synchronized(isoDateFormatter) {
    val base = try {
        isoDateFormatter.parse(dateStr.trim()) ?: Date()
    } catch (_: Exception) {
        Date()
    }
    val cal = Calendar.getInstance().apply {
        time = base
        add(Calendar.DAY_OF_YEAR, daysDelta)
    }
    isoDateFormatter.format(cal.time)
}

fun parseIsoDate(raw: String): Date? = synchronized(isoDateFormatter) {
    try {
        isoDateFormatter.parse(raw.trim())
    } catch (_: Exception) {
        null
    }
}

fun formatInr(amount: Double): String {
    val nf = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    nf.maximumFractionDigits = if (abs(amount - amount.roundToInt()) < 0.01) 0 else 2
    return nf.format(amount)
}

fun formatCompactNum(value: Double): String {
    return if (abs(value - value.roundToInt()) < 0.01) {
        value.roundToInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}

fun isDateInPeriod(dateStr: String, period: ReportPeriod): Boolean {
    val target = parseIsoDate(dateStr) ?: return false
    val cal = Calendar.getInstance()
    val nowYear = cal.get(Calendar.YEAR)
    val nowMonth = cal.get(Calendar.MONTH)
    val weekStart = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, -6)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.time

    val targetCal = Calendar.getInstance().apply { time = target }
    return when (period) {
        ReportPeriod.WEEKLY -> !target.before(weekStart)
        ReportPeriod.MONTHLY ->
            targetCal.get(Calendar.YEAR) == nowYear && targetCal.get(Calendar.MONTH) == nowMonth
        ReportPeriod.YEARLY ->
            targetCal.get(Calendar.YEAR) == nowYear
    }
}

fun isDateInRange(dateStr: String, startIso: String, endIso: String): Boolean {
    val t = dateStr.trim()
    return t >= startIso.trim() && t <= endIso.trim()
}

data class PnLSummary(
    val revenue: Double = 0.0,
    val purchases: Double = 0.0,
    val farmingPurchases: Double = 0.0,
    val vehiclePurchases: Double = 0.0,
    val generalPurchases: Double = 0.0,
    val operatingExpenses: Double = 0.0,
    val payrollExpenses: Double = 0.0,
    val fleetExpenses: Double = 0.0,
    val outputTax: Double = 0.0,
    val inputTax: Double = 0.0,
    val unitsIn: Double = 0.0,
    val unitsOut: Double = 0.0
) {
    val totalOutflow: Double get() = purchases + operatingExpenses + payrollExpenses + fleetExpenses
    val netProfit: Double get() = revenue - totalOutflow
    val netTax: Double get() = outputTax - inputTax
}

fun computePnL(
    ledger: List<LedgerEntry>,
    inventoryLogs: List<InventoryLog>,
    period: ReportPeriod
): PnLSummary {
    var revenue = 0.0
    var purchases = 0.0
    var farmingPurchases = 0.0
    var vehiclePurchases = 0.0
    var generalPurchases = 0.0
    var opExpenses = 0.0
    var payroll = 0.0
    var fleet = 0.0
    var outputTax = 0.0
    var inputTax = 0.0

    ledger.filter { isDateInPeriod(it.date, period) }.forEach { entry ->
        when (entry.typeEnum) {
            LedgerType.SALE -> {
                revenue += entry.subtotal
                outputTax += entry.taxAmount
            }
            LedgerType.PURCHASE -> {
                purchases += entry.subtotal
                inputTax += entry.taxAmount
                when (parsePurchaseArea(entry.category)) {
                    PurchaseArea.FARMING -> farmingPurchases += entry.subtotal
                    PurchaseArea.VEHICLE -> vehiclePurchases += entry.subtotal
                    PurchaseArea.GENERAL, null -> generalPurchases += entry.subtotal
                }
            }
            LedgerType.EXPENSE -> {
                inputTax += entry.taxAmount
                val catLower = entry.category.lowercase(Locale.US)
                when {
                    catLower.contains("payroll") || catLower.contains("wage") || catLower.contains("salary") ->
                        payroll += entry.subtotal
                    catLower.contains("fuel") || catLower.contains("diesel") ||
                        catLower.contains("maint") || catLower.contains("pickup") ||
                        catLower.contains("fleet") || catLower.contains("repair") ->
                        fleet += entry.subtotal
                    else -> opExpenses += entry.subtotal
                }
            }
        }
    }

    var unitsIn = 0.0
    var unitsOut = 0.0
    inventoryLogs.filter { isDateInPeriod(it.date, period) }.forEach { log ->
        when (log.typeEnum) {
            InventoryLogType.IN, InventoryLogType.HARVEST -> unitsIn += log.quantity
            InventoryLogType.OUT, InventoryLogType.SALE, InventoryLogType.SPOILAGE -> unitsOut += log.quantity
        }
    }

    return PnLSummary(
        revenue = revenue,
        purchases = purchases,
        farmingPurchases = farmingPurchases,
        vehiclePurchases = vehiclePurchases,
        generalPurchases = generalPurchases,
        operatingExpenses = opExpenses,
        payrollExpenses = payroll,
        fleetExpenses = fleet,
        outputTax = outputTax,
        inputTax = inputTax,
        unitsIn = unitsIn,
        unitsOut = unitsOut
    )
}

data class DailyChartPoint(
    val label: String,
    val sales: Double,
    val outflow: Double
)

fun computeWeeklyChart(ledger: List<LedgerEntry>): List<DailyChartPoint> {
    val shortDay = SimpleDateFormat("EEE", Locale.US)
    val points = mutableListOf<DailyChartPoint>()
    for (i in 6 downTo 0) {
        val iso = daysAgoIsoDate(i)
        val parsed = parseIsoDate(iso)
        val label = if (parsed != null) shortDay.format(parsed) else iso.takeLast(2)
        val dayEntries = ledger.filter { it.date == iso }
        val sales = dayEntries.filter { it.typeEnum == LedgerType.SALE }.sumOf { it.totalAmount }
        val outflow = dayEntries.filter { it.typeEnum != LedgerType.SALE }.sumOf { it.totalAmount }
        points.add(DailyChartPoint(label = label, sales = sales, outflow = outflow))
    }
    return points
}

fun computeFleetMileageKmPerLiter(logs: List<VehicleLog>, vehicleId: String): Double? {
    val fuelLogs = logs
        .filter { it.vehicleId == vehicleId && it.typeEnum == VehicleLogType.FUEL && it.fuelLiters > 0 }
        .sortedBy { it.odometerKm }
    if (fuelLogs.size < 2) {
        val withDistance = fuelLogs.filter { it.distanceKm > 0 }
        if (withDistance.isEmpty()) return null
        val totalDist = withDistance.sumOf { it.distanceKm }
        val totalLiters = withDistance.sumOf { it.fuelLiters }
        return if (totalLiters > 0) totalDist / totalLiters else null
    }
    val dist = fuelLogs.last().odometerKm - fuelLogs.first().odometerKm
    val liters = fuelLogs.drop(1).sumOf { it.fuelLiters }
    return if (dist > 0 && liters > 0) dist / liters else null
}

data class PayrollCalculation(
    val totalGross: Double,
    val totalOvertime: Double,
    val totalAdvances: Double,
    val totalNet: Double,
    val workerCount: Int,
    val breakdownLines: List<String>
)

fun calculatePayroll(
    workers: List<Worker>,
    attendance: List<AttendanceRecord>,
    startDate: String,
    endDate: String,
    settings: com.example.data.FarmSettings = com.example.data.FarmSettings()
): PayrollCalculation {
    val recordsInRange = attendance.filter { isDateInRange(it.date, startDate, endDate) }
    val grouped = recordsInRange.groupBy { it.workerId }
    var grossAll = 0.0
    var otAll = 0.0
    var advAll = 0.0
    val lines = mutableListOf<String>()

    workers.forEach { worker ->
        val logs = grouped[worker.id].orEmpty()
        if (logs.isEmpty()) return@forEach
        var daysWorked = 0.0
        var workerGross = 0.0
        var workerOtHours = 0.0
        var workerOt = 0.0
        var workerAdv = 0.0
        logs.forEach { rec ->
            val wage = if (rec.dailyWageSnapshot > 0) rec.dailyWageSnapshot else worker.dailyWage
            val mult = when (rec.statusEnum) {
                AttendanceStatus.PRESENT -> 1.0
                AttendanceStatus.HALF_DAY -> 0.5
                AttendanceStatus.ABSENT, AttendanceStatus.LEAVE -> 0.0
            }
            daysWorked += mult
            workerGross += wage * mult
            val hourly = settings.effectiveOvertimeRate(worker.id, wage)
            workerOtHours += rec.overtimeHours
            workerOt += hourly * rec.overtimeHours
            workerAdv += rec.advancePaid
        }
        val net = max(0.0, workerGross + workerOt - workerAdv)
        grossAll += workerGross
        otAll += workerOt
        advAll += workerAdv
        val otText = if (workerOtHours > 0) "${formatCompactNum(workerOtHours)}h OT (+${formatInr(workerOt)})" else "+${formatInr(workerOt)} OT"
        lines.add(
            "${worker.name}: ${formatCompactNum(daysWorked)}d | $otText | -${formatInr(workerAdv)} adv = ${formatInr(net)}"
        )
    }
    val totalNet = max(0.0, grossAll + otAll - advAll)
    return PayrollCalculation(
        totalGross = grossAll,
        totalOvertime = otAll,
        totalAdvances = advAll,
        totalNet = totalNet,
        workerCount = lines.size,
        breakdownLines = lines
    )
}
