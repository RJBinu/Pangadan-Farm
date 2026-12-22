package com.example.ui

import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.FarmSettings
import com.example.data.InventoryItem
import com.example.data.InventoryLog
import com.example.data.InventoryLogType
import com.example.data.LedgerEntry
import com.example.data.LedgerType
import com.example.data.PaymentStatus
import com.example.data.ReportPeriod
import com.example.data.Worker
import kotlin.math.max

enum class AuditPeriod { WEEKLY, MONTHLY, YEARLY, ALL }

enum class AuditFocus { OVERVIEW, SALES, PURCHASES, STOCK, WORKERS }

data class PartyTotal(
    val name: String,
    val count: Int,
    val amount: Double
)

data class SalesAuditSummary(
    val totalAmount: Double = 0.0,
    val subtotal: Double = 0.0,
    val taxAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val creditAmount: Double = 0.0,
    val entryCount: Int = 0,
    val topBuyers: List<PartyTotal> = emptyList()
)

data class PurchaseAuditSummary(
    val totalAmount: Double = 0.0,
    val subtotal: Double = 0.0,
    val taxAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val creditAmount: Double = 0.0,
    val farmingTotal: Double = 0.0,
    val vehicleTotal: Double = 0.0,
    val generalTotal: Double = 0.0,
    val entryCount: Int = 0,
    val topVendors: List<PartyTotal> = emptyList()
)

data class StockItemAuditRow(
    val item: InventoryItem,
    val periodIn: Double,
    val periodOut: Double,
    val periodSpoilage: Double,
    val estimatedValue: Double
)

data class StockAuditSummary(
    val totalItems: Int = 0,
    val lowStockCount: Int = 0,
    val totalEstimatedValue: Double = 0.0,
    val periodInTotal: Double = 0.0,
    val periodOutTotal: Double = 0.0,
    val periodSpoilageTotal: Double = 0.0,
    val rows: List<StockItemAuditRow> = emptyList()
)

data class WorkerAuditRow(
    val worker: Worker,
    val presentDays: Int,
    val halfDays: Int,
    val leaveDays: Int,
    val absentDays: Int,
    val effectiveDaysWorked: Double,
    val baseSalary: Double,
    val overtimeHours: Double,
    val overtimePay: Double,
    val effectiveOtRate: Double,
    val isCustomOtRate: Boolean,
    val advancesPaid: Double,
    val netSalary: Double,
    val recentTasks: List<String>
)

data class WorkersAuditTotals(
    val activeWorkers: Int = 0,
    val totalDaysWorked: Double = 0.0,
    val totalLeaves: Int = 0,
    val totalAbsences: Int = 0,
    val totalBaseSalary: Double = 0.0,
    val totalOvertimeHours: Double = 0.0,
    val totalOvertimePay: Double = 0.0,
    val totalAdvances: Double = 0.0,
    val totalNetSalary: Double = 0.0
)

data class FullAuditSummary(
    val period: AuditPeriod,
    val sales: SalesAuditSummary,
    val purchases: PurchaseAuditSummary,
    val stock: StockAuditSummary,
    val workers: List<WorkerAuditRow>,
    val workerTotals: WorkersAuditTotals
) {
    val netTradingMargin: Double get() = sales.totalAmount - purchases.totalAmount
    val netAfterLabor: Double get() = sales.totalAmount - purchases.totalAmount - workerTotals.totalNetSalary
}

private fun isDateInAuditPeriod(dateStr: String, period: AuditPeriod): Boolean = when (period) {
    AuditPeriod.WEEKLY -> isDateInPeriod(dateStr, ReportPeriod.WEEKLY)
    AuditPeriod.MONTHLY -> isDateInPeriod(dateStr, ReportPeriod.MONTHLY)
    AuditPeriod.YEARLY -> isDateInPeriod(dateStr, ReportPeriod.YEARLY)
    AuditPeriod.ALL -> true
}

fun computeFullAuditSummary(
    data: FarmSnapshotData,
    settings: FarmSettings,
    period: AuditPeriod
): FullAuditSummary {
    val ledgerInPeriod = data.ledgerEntries.filter { isDateInAuditPeriod(it.date, period) }

    // 1. Sales summary
    val saleEntries = ledgerInPeriod.filter { it.typeEnum == LedgerType.SALE }
    val salesTopBuyers = saleEntries
        .groupBy { it.partyName.ifBlank { "—" } }
        .map { (name, list) -> PartyTotal(name = name, count = list.size, amount = list.sumOf { it.totalAmount }) }
        .sortedByDescending { it.amount }
        .take(5)
    val salesSummary = SalesAuditSummary(
        totalAmount = saleEntries.sumOf { it.totalAmount },
        subtotal = saleEntries.sumOf { it.subtotal },
        taxAmount = saleEntries.sumOf { it.taxAmount },
        paidAmount = saleEntries.filter { it.paymentEnum == PaymentStatus.PAID }.sumOf { it.totalAmount },
        creditAmount = saleEntries.filter { it.paymentEnum == PaymentStatus.CREDIT }.sumOf { it.totalAmount },
        entryCount = saleEntries.size,
        topBuyers = salesTopBuyers
    )

    // 2. Purchases summary
    val purchaseEntries = ledgerInPeriod.filter { it.typeEnum == LedgerType.PURCHASE }
    var farmingTotal = 0.0
    var vehicleTotal = 0.0
    var generalTotal = 0.0
    purchaseEntries.forEach { entry ->
        when (parsePurchaseArea(entry.category)) {
            PurchaseArea.FARMING -> farmingTotal += entry.totalAmount
            PurchaseArea.VEHICLE -> vehicleTotal += entry.totalAmount
            PurchaseArea.GENERAL, null -> generalTotal += entry.totalAmount
        }
    }
    val topVendors = purchaseEntries
        .groupBy { it.partyName.ifBlank { "—" } }
        .map { (name, list) -> PartyTotal(name = name, count = list.size, amount = list.sumOf { it.totalAmount }) }
        .sortedByDescending { it.amount }
        .take(5)
    val purchaseSummary = PurchaseAuditSummary(
        totalAmount = purchaseEntries.sumOf { it.totalAmount },
        subtotal = purchaseEntries.sumOf { it.subtotal },
        taxAmount = purchaseEntries.sumOf { it.taxAmount },
        paidAmount = purchaseEntries.filter { it.paymentEnum == PaymentStatus.PAID }.sumOf { it.totalAmount },
        creditAmount = purchaseEntries.filter { it.paymentEnum == PaymentStatus.CREDIT }.sumOf { it.totalAmount },
        farmingTotal = farmingTotal,
        vehicleTotal = vehicleTotal,
        generalTotal = generalTotal,
        entryCount = purchaseEntries.size,
        topVendors = topVendors
    )

    // 3. Stock summary
    val invLogsInPeriod = data.inventoryLogs.filter { isDateInAuditPeriod(it.date, period) }
    val logsByItem = invLogsInPeriod.groupBy { it.itemId }
    var periodInAll = 0.0
    var periodOutAll = 0.0
    var periodSpoilageAll = 0.0
    val stockRows = data.inventoryItems
        .sortedWith(compareByDescending<InventoryItem> { it.lowStock }.thenBy { it.name.lowercase() })
        .map { item ->
            val logs = logsByItem[item.id].orEmpty()
            var itemIn = 0.0
            var itemOut = 0.0
            var itemSpoil = 0.0
            logs.forEach { log ->
                when (log.typeEnum) {
                    InventoryLogType.IN, InventoryLogType.HARVEST -> itemIn += log.quantity
                    InventoryLogType.OUT, InventoryLogType.SALE -> itemOut += log.quantity
                    InventoryLogType.SPOILAGE -> itemSpoil += log.quantity
                }
            }
            periodInAll += itemIn
            periodOutAll += itemOut
            periodSpoilageAll += itemSpoil
            StockItemAuditRow(
                item = item,
                periodIn = itemIn,
                periodOut = itemOut,
                periodSpoilage = itemSpoil,
                estimatedValue = item.currentStock * item.avgUnitCost
            )
        }
    val stockSummary = StockAuditSummary(
        totalItems = data.inventoryItems.size,
        lowStockCount = data.inventoryItems.count { it.lowStock },
        totalEstimatedValue = stockRows.sumOf { it.estimatedValue },
        periodInTotal = periodInAll,
        periodOutTotal = periodOutAll,
        periodSpoilageTotal = periodSpoilageAll,
        rows = stockRows
    )

    // 4. Individual workers audit
    val attInPeriod = data.attendance.filter { isDateInAuditPeriod(it.date, period) }
    val attByWorker = attInPeriod.groupBy { it.workerId }
    val workerRows = data.workers
        .map { worker -> buildWorkerAuditRow(worker, attByWorker[worker.id].orEmpty(), settings) }
        .sortedWith(compareByDescending<WorkerAuditRow> { it.netSalary }.thenByDescending { it.effectiveDaysWorked }.thenBy { it.worker.name.lowercase() })

    val workerTotals = WorkersAuditTotals(
        activeWorkers = data.workers.count { it.active },
        totalDaysWorked = workerRows.sumOf { it.effectiveDaysWorked },
        totalLeaves = workerRows.sumOf { it.leaveDays },
        totalAbsences = workerRows.sumOf { it.absentDays },
        totalBaseSalary = workerRows.sumOf { it.baseSalary },
        totalOvertimeHours = workerRows.sumOf { it.overtimeHours },
        totalOvertimePay = workerRows.sumOf { it.overtimePay },
        totalAdvances = workerRows.sumOf { it.advancesPaid },
        totalNetSalary = workerRows.sumOf { it.netSalary }
    )

    return FullAuditSummary(
        period = period,
        sales = salesSummary,
        purchases = purchaseSummary,
        stock = stockSummary,
        workers = workerRows,
        workerTotals = workerTotals
    )
}

fun buildWorkerAuditRow(
    worker: Worker,
    records: List<AttendanceRecord>,
    settings: FarmSettings
): WorkerAuditRow {
    var presentDays = 0
    var halfDays = 0
    var leaveDays = 0
    var absentDays = 0
    var baseSalary = 0.0
    var otHours = 0.0
    var otPay = 0.0
    var advances = 0.0

    records.forEach { rec ->
        val wage = if (rec.dailyWageSnapshot > 0.0) rec.dailyWageSnapshot else worker.dailyWage
        val mult = when (rec.statusEnum) {
            AttendanceStatus.PRESENT -> {
                presentDays++
                1.0
            }
            AttendanceStatus.HALF_DAY -> {
                halfDays++
                0.5
            }
            AttendanceStatus.LEAVE -> {
                leaveDays++
                0.0
            }
            AttendanceStatus.ABSENT -> {
                absentDays++
                0.0
            }
        }
        baseSalary += wage * mult
        val rate = settings.effectiveOvertimeRate(worker.id, wage)
        otHours += rec.overtimeHours
        otPay += rate * rec.overtimeHours
        advances += rec.advancePaid
    }

    val recentTasks = records
        .sortedByDescending { it.date }
        .map { it.task.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .take(3)

    val effDays = presentDays + halfDays * 0.5
    val net = max(0.0, baseSalary + otPay - advances)

    return WorkerAuditRow(
        worker = worker,
        presentDays = presentDays,
        halfDays = halfDays,
        leaveDays = leaveDays,
        absentDays = absentDays,
        effectiveDaysWorked = effDays,
        baseSalary = baseSalary,
        overtimeHours = otHours,
        overtimePay = otPay,
        effectiveOtRate = settings.effectiveOvertimeRate(worker.id, worker.dailyWage),
        isCustomOtRate = settings.isCustomRateFor(worker.id),
        advancesPaid = advances,
        netSalary = net,
        recentTasks = recentTasks
    )
}
