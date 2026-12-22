package com.example.ui

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.FarmStrings
import com.example.data.PayrollRun
import com.example.data.ReportPeriod
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val PAGE_W = 595
private const val PAGE_H = 842
private const val MARGIN = 40f

private class PdfWriter(
    private val document: PdfDocument,
    private val headerTitle: String,
    private val subtitle: String
) {
    private var pageNumber = 0
    private lateinit var page: PdfDocument.Page
    private lateinit var canvas: Canvas
    private var y = MARGIN

    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(27, 94, 58)
        textSize = 18f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(90, 98, 92)
        textSize = 10f
    }
    private val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(27, 94, 58)
        textSize = 13f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(24, 29, 24)
        textSize = 10.5f
    }
    private val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(24, 29, 24)
        textSize = 10.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(100, 108, 102)
        textSize = 9.5f
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(210, 218, 212)
        strokeWidth = 1f
    }

    init {
        startNewPage()
    }

    private fun startNewPage() {
        if (pageNumber > 0) {
            document.finishPage(page)
        }
        pageNumber++
        val info = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create()
        page = document.startPage(info)
        canvas = page.canvas
        y = MARGIN
        canvas.drawText(headerTitle, MARGIN, y, titlePaint)
        y += 16f
        canvas.drawText(subtitle, MARGIN, y, subPaint)
        y += 10f
        canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, linePaint)
        y += 18f
    }

    private fun ensureSpace(needed: Float) {
        if (y + needed > PAGE_H - MARGIN) {
            startNewPage()
        }
    }

    fun section(title: String) {
        ensureSpace(32f)
        y += 6f
        canvas.drawText(title, MARGIN, y, sectionPaint)
        y += 6f
        canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, linePaint)
        y += 14f
    }

    fun keyValue(label: String, value: String, bold: Boolean = false) {
        ensureSpace(18f)
        val p = if (bold) boldBodyPaint else bodyPaint
        canvas.drawText(label.take(54), MARGIN, y, p)
        val w = p.measureText(value)
        canvas.drawText(value, (PAGE_W - MARGIN - w).coerceAtLeast(MARGIN + 220f), y, p)
        y += 16f
    }

    fun textLine(text: String, muted: Boolean = false) {
        ensureSpace(16f)
        val p = if (muted) mutedPaint else bodyPaint
        canvas.drawText(text.take(88), MARGIN, y, p)
        y += 15f
    }

    fun spacer(dp: Float = 8f) {
        y += dp
    }

    fun finish() {
        document.finishPage(page)
    }
}

private fun auditPeriodLabel(period: AuditPeriod, strings: FarmStrings): String = when (period) {
    AuditPeriod.WEEKLY -> strings.periodWeekly
    AuditPeriod.MONTHLY -> strings.periodMonthly
    AuditPeriod.YEARLY -> strings.periodYearly
    AuditPeriod.ALL -> strings.auditAllTime
}

private fun reportPeriodLabel(period: ReportPeriod, strings: FarmStrings): String = when (period) {
    ReportPeriod.WEEKLY -> strings.periodWeekly
    ReportPeriod.MONTHLY -> strings.periodMonthly
    ReportPeriod.YEARLY -> strings.periodYearly
}

fun buildAuditShareText(
    farmName: String,
    summary: FullAuditSummary,
    strings: FarmStrings
): String = buildString {
    val pLabel = auditPeriodLabel(summary.period, strings)
    appendLine("*$farmName — ${strings.auditSummaryTab} ($pLabel)*")
    appendLine("${strings.date}: ${todayIsoDate()}")
    appendLine()
    appendLine("*${strings.auditSalesSummary}* (${summary.sales.entryCount})")
    appendLine("${strings.totalAmount}: ${formatInr(summary.sales.totalAmount)}")
    appendLine("${strings.auditPaidLabel}: ${formatInr(summary.sales.paidAmount)} | ${strings.auditCreditLabel}: ${formatInr(summary.sales.creditAmount)}")
    if (summary.sales.taxAmount > 0) {
        appendLine("${strings.auditTaxCollected}: ${formatInr(summary.sales.taxAmount)}")
    }
    appendLine()
    appendLine("*${strings.auditPurchaseSummary}* (${summary.purchases.entryCount})")
    appendLine("${strings.totalAmount}: ${formatInr(summary.purchases.totalAmount)}")
    appendLine("${strings.areaFarming}: ${formatInr(summary.purchases.farmingTotal)} | ${strings.areaVehicle}: ${formatInr(summary.purchases.vehicleTotal)} | ${strings.areaGeneral}: ${formatInr(summary.purchases.generalTotal)}")
    appendLine()
    appendLine("*${strings.auditStockSummary}* (${summary.stock.totalItems} items, ${summary.stock.lowStockCount} ${strings.lowStockBadge})")
    appendLine("${strings.stockIn}: +${formatCompactNum(summary.stock.periodInTotal)} | ${strings.stockOut}: -${formatCompactNum(summary.stock.periodOutTotal)}")
    if (summary.stock.totalEstimatedValue > 0) {
        appendLine("${strings.auditStockValue}: ${formatInr(summary.stock.totalEstimatedValue)}")
    }
    appendLine()
    appendLine("*${strings.auditWorkersSummary}* (${summary.workerTotals.activeWorkers} ${strings.activeWorker})")
    appendLine("${strings.auditDaysWorked}: ${formatCompactNum(summary.workerTotals.totalDaysWorked)}d | ${strings.overtimeTotal}: ${formatCompactNum(summary.workerTotals.totalOvertimeHours)}h (${formatInr(summary.workerTotals.totalOvertimePay)})")
    appendLine("${strings.auditLeavesLabel}: ${summary.workerTotals.totalLeaves} | ${strings.auditAbsentLabel}: ${summary.workerTotals.totalAbsences} | ${strings.auditNetSalary}: ${formatInr(summary.workerTotals.totalNetSalary)}")
    if (summary.workers.isNotEmpty()) {
        appendLine()
        summary.workers.take(25).forEach { w ->
            appendLine("• ${w.worker.name}: ${formatCompactNum(w.effectiveDaysWorked)}d, ${strings.auditBaseSalary} ${formatInr(w.baseSalary)}, OT ${formatCompactNum(w.overtimeHours)}h (${formatInr(w.overtimePay)}), ${strings.auditLeavesLabel} ${w.leaveDays}, ${strings.auditNetSalary} *${formatInr(w.netSalary)}*")
        }
    }
}

fun buildPnLShareText(
    farmName: String,
    period: ReportPeriod,
    pnl: PnLSummary,
    strings: FarmStrings
): String = buildString {
    appendLine("*$farmName — ${strings.profitAndLoss} (${reportPeriodLabel(period, strings)})*")
    appendLine("${strings.date}: ${todayIsoDate()}")
    appendLine()
    appendLine("${strings.revenueLabel}: ${formatInr(pnl.revenue)}")
    appendLine("${strings.purchasesLabel}: -${formatInr(pnl.purchases)}")
    if (pnl.farmingPurchases > 0) appendLine("  • ${strings.areaFarming}: -${formatInr(pnl.farmingPurchases)}")
    if (pnl.vehiclePurchases > 0) appendLine("  • ${strings.areaVehicle}: -${formatInr(pnl.vehiclePurchases)}")
    if (pnl.generalPurchases > 0) appendLine("  • ${strings.areaGeneral}: -${formatInr(pnl.generalPurchases)}")
    appendLine("${strings.payrollCostLabel}: -${formatInr(pnl.payrollExpenses)}")
    appendLine("${strings.fuelMaintLabel}: -${formatInr(pnl.fleetExpenses)}")
    appendLine("${strings.expensesLabel}: -${formatInr(pnl.operatingExpenses)}")
    appendLine("*${strings.netProfitLabel}: ${formatInr(pnl.netProfit)}*")
    appendLine()
    appendLine("*${strings.taxSummaryTitle}*")
    appendLine("${strings.outputTax}: ${formatInr(pnl.outputTax)} | ${strings.inputTax}: ${formatInr(pnl.inputTax)} | ${strings.netTaxLabel}: ${formatInr(pnl.netTax)}")
    appendLine()
    appendLine("*${strings.inventorySummaryTitle}*")
    appendLine("${strings.stockUnitsIn}: +${formatCompactNum(pnl.unitsIn)} | ${strings.stockUnitsOut}: -${formatCompactNum(pnl.unitsOut)}")
}

fun buildPayrollShareText(
    farmName: String,
    run: PayrollRun,
    strings: FarmStrings
): String = buildString {
    appendLine("*$farmName — ${strings.payrollRun}: ${run.periodLabel}*")
    appendLine("${run.startDate} → ${run.endDate} (${run.workerCount} ${strings.tabWorkers})")
    appendLine("${strings.grossWages}: ${formatInr(run.totalGross)}")
    appendLine("${strings.overtimeTotal}: +${formatInr(run.totalOvertime)}")
    appendLine("${strings.advancesTotal}: -${formatInr(run.totalAdvances)}")
    appendLine("*${strings.netPayable}: ${formatInr(run.totalNet)}*")
    if (run.breakdownLines.isNotEmpty()) {
        appendLine()
        run.breakdownLines.forEach { line -> appendLine("• $line") }
    }
}

fun shareTextToWhatsAppOrChooser(context: Context, text: String, chooserTitle: String, fallbackError: String) {
    val pm = context.packageManager
    val waIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
        setPackage("com.whatsapp")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        if (waIntent.resolveActivity(pm) != null) {
            context.startActivity(waIntent)
            return
        }
    } catch (_: Exception) {
    }
    val generic = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    try {
        context.startActivity(Intent.createChooser(generic, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    } catch (_: Exception) {
        Toast.makeText(context, fallbackError, Toast.LENGTH_SHORT).show()
    }
}

private fun saveAndSharePdf(
    context: Context,
    filePrefix: String,
    chooserTitle: String,
    fallbackError: String,
    build: (PdfDocument) -> Unit
) {
    val document = PdfDocument()
    try {
        build(document)
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outFile = File(dir, "${filePrefix}_$stamp.pdf")
        FileOutputStream(outFile).use { stream ->
            document.writeTo(stream)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    } catch (_: Exception) {
        Toast.makeText(context, fallbackError, Toast.LENGTH_SHORT).show()
    } finally {
        document.close()
    }
}

fun shareAuditPdf(
    context: Context,
    farmName: String,
    summary: FullAuditSummary,
    strings: FarmStrings
) {
    val periodTxt = auditPeriodLabel(summary.period, strings)
    saveAndSharePdf(
        context = context,
        filePrefix = "pangadan_audit",
        chooserTitle = strings.shareReportTitle,
        fallbackError = strings.shareFailedMsg
    ) { doc ->
        val w = PdfWriter(doc, "$farmName — Audit Summary", "$periodTxt • Generated ${todayIsoDate()}")

        w.section("1. Sales Summary (${summary.sales.entryCount} entries)")
        w.keyValue("Total Sales", formatInr(summary.sales.totalAmount), bold = true)
        w.keyValue("Paid / Received", formatInr(summary.sales.paidAmount))
        w.keyValue("Credit (Pending)", formatInr(summary.sales.creditAmount))
        w.keyValue("Output Tax", formatInr(summary.sales.taxAmount))
        if (summary.sales.topBuyers.isNotEmpty()) {
            w.textLine("Top Buyers:", muted = true)
            summary.sales.topBuyers.forEach { b ->
                w.keyValue("  • ${b.name} (${b.count})", formatInr(b.amount))
            }
        }

        w.section("2. Purchase Summary (${summary.purchases.entryCount} entries)")
        w.keyValue("Total Purchases", formatInr(summary.purchases.totalAmount), bold = true)
        w.keyValue("Paid / Settled", formatInr(summary.purchases.paidAmount))
        w.keyValue("Credit (Vendor Dues)", formatInr(summary.purchases.creditAmount))
        w.keyValue("Farming / Vehicle / General", "${formatInr(summary.purchases.farmingTotal)} / ${formatInr(summary.purchases.vehicleTotal)} / ${formatInr(summary.purchases.generalTotal)}")
        w.keyValue("Input Tax", formatInr(summary.purchases.taxAmount))

        w.section("3. Stock Summary (${summary.stock.totalItems} items)")
        w.keyValue("Low Stock Items", "${summary.stock.lowStockCount}", bold = true)
        w.keyValue("Estimated Stock Value", formatInr(summary.stock.totalEstimatedValue))
        w.keyValue("Period Movement (In / Out / Spoil)", "+${formatCompactNum(summary.stock.periodInTotal)} / -${formatCompactNum(summary.stock.periodOutTotal)} / -${formatCompactNum(summary.stock.periodSpoilageTotal)}")
        summary.stock.rows.forEach { row ->
            val lowFlag = if (row.item.lowStock) " [LOW]" else ""
            w.keyValue(
                "  • ${row.item.name}$lowFlag",
                "${formatCompactNum(row.item.currentStock)} ${row.item.unit} (+${formatCompactNum(row.periodIn)} / -${formatCompactNum(row.periodOut + row.periodSpoilage)})"
            )
        }

        w.section("4. Workers Audit (${summary.workerTotals.activeWorkers} active)")
        w.keyValue("Total Days Worked", "${formatCompactNum(summary.workerTotals.totalDaysWorked)} days")
        w.keyValue("Leaves / Absent", "${summary.workerTotals.totalLeaves} leaves / ${summary.workerTotals.totalAbsences} absent")
        w.keyValue("Base Salary", formatInr(summary.workerTotals.totalBaseSalary))
        w.keyValue("Overtime (${formatCompactNum(summary.workerTotals.totalOvertimeHours)} hrs)", formatInr(summary.workerTotals.totalOvertimePay))
        w.keyValue("Advances Deducted", "-${formatInr(summary.workerTotals.totalAdvances)}")
        w.keyValue("Total Net Salary", formatInr(summary.workerTotals.totalNetSalary), bold = true)
        w.spacer(4f)
        summary.workers.forEach { row ->
            w.keyValue(
                "${row.worker.name} (${formatCompactNum(row.effectiveDaysWorked)}d, L:${row.leaveDays}/A:${row.absentDays})",
                "Base ${formatInr(row.baseSalary)} + OT ${formatCompactNum(row.overtimeHours)}h (${formatInr(row.overtimePay)}) = Net ${formatInr(row.netSalary)}"
            )
        }
        w.finish()
    }
}

fun sharePnLPdf(
    context: Context,
    farmName: String,
    period: ReportPeriod,
    pnl: PnLSummary,
    strings: FarmStrings
) {
    val periodTxt = reportPeriodLabel(period, strings)
    saveAndSharePdf(
        context = context,
        filePrefix = "pangadan_pnl",
        chooserTitle = strings.shareReportTitle,
        fallbackError = strings.shareFailedMsg
    ) { doc ->
        val w = PdfWriter(doc, "$farmName — Profit & Loss", "$periodTxt • Generated ${todayIsoDate()}")
        w.section("Profit & Loss Statement")
        w.keyValue("Sales Revenue", formatInr(pnl.revenue))
        w.keyValue("Purchases & Inputs", "-${formatInr(pnl.purchases)}")
        if (pnl.farmingPurchases > 0) w.keyValue("  • Farming", "-${formatInr(pnl.farmingPurchases)}")
        if (pnl.vehiclePurchases > 0) w.keyValue("  • Vehicle", "-${formatInr(pnl.vehiclePurchases)}")
        if (pnl.generalPurchases > 0) w.keyValue("  • General", "-${formatInr(pnl.generalPurchases)}")
        w.keyValue("Payroll Posted", "-${formatInr(pnl.payrollExpenses)}")
        w.keyValue("Fleet Fuel & Service", "-${formatInr(pnl.fleetExpenses)}")
        w.keyValue("Operating Expenses", "-${formatInr(pnl.operatingExpenses)}")
        w.keyValue("Net Profit", formatInr(pnl.netProfit), bold = true)

        w.section("Simple Tax Summary")
        w.keyValue("Output Tax (Sales)", formatInr(pnl.outputTax))
        w.keyValue("Input Tax (Purchases)", formatInr(pnl.inputTax))
        w.keyValue("Net Tax Payable", formatInr(pnl.netTax), bold = true)

        w.section("Inventory Movement Summary")
        w.keyValue("Stock In / Harvest", "+${formatCompactNum(pnl.unitsIn)}")
        w.keyValue("Sales / Out / Spoilage", "-${formatCompactNum(pnl.unitsOut)}")
        w.finish()
    }
}

fun sharePayrollPdf(
    context: Context,
    farmName: String,
    run: PayrollRun,
    strings: FarmStrings
) {
    saveAndSharePdf(
        context = context,
        filePrefix = "pangadan_payroll",
        chooserTitle = strings.shareReportTitle,
        fallbackError = strings.shareFailedMsg
    ) { doc ->
        val w = PdfWriter(doc, "$farmName — Payroll Run", "${run.periodLabel} (${run.startDate} to ${run.endDate})")
        w.section("Payroll Summary (${run.workerCount} workers)")
        w.keyValue("Status", run.status)
        w.keyValue("Gross Wages", formatInr(run.totalGross))
        w.keyValue("Overtime", "+${formatInr(run.totalOvertime)}")
        w.keyValue("Advances Deducted", "-${formatInr(run.totalAdvances)}")
        w.keyValue("Net Payable", formatInr(run.totalNet), bold = true)
        if (run.breakdownLines.isNotEmpty()) {
            w.section("Worker Breakdown")
            run.breakdownLines.forEach { line ->
                w.textLine("• $line")
            }
        }
        w.finish()
    }
}
