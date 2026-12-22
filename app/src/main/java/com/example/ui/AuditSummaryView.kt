package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FarmSettings
import com.example.data.FarmStrings
import com.example.data.InventoryUnit
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeContainer
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@Composable
fun AuditSummaryView(
    farmName: String,
    data: FarmSnapshotData,
    settings: FarmSettings,
    strings: FarmStrings,
    headerContent: @Composable () -> Unit = {}
) {
    val context = LocalContext.current
    var period by remember { mutableStateOf(AuditPeriod.MONTHLY) }
    var focus by remember { mutableStateOf(AuditFocus.OVERVIEW) }
    var workerQuery by remember { mutableStateOf("") }
    var expandedWorkerId by remember { mutableStateOf<String?>(null) }

    val summary = remember(data, settings, period) {
        computeFullAuditSummary(data = data, settings = settings, period = period)
    }

    val filteredWorkers = remember(summary.workers, workerQuery) {
        val q = workerQuery.trim().lowercase()
        if (q.isEmpty()) summary.workers
        else summary.workers.filter {
            it.worker.name.lowercase().contains(q) || it.worker.roleTitle.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Box(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                headerContent()
            }
        }

        // Period selector
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    AuditPeriod.WEEKLY to strings.periodWeekly,
                    AuditPeriod.MONTHLY to strings.periodMonthly,
                    AuditPeriod.YEARLY to strings.periodYearly,
                    AuditPeriod.ALL to strings.auditAllTime
                ).forEach { (p, label) ->
                    FilterChip(
                        selected = period == p,
                        onClick = { period = p },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("audit_period_${p.name.lowercase()}")
                    )
                }
            }
        }

        // Executive Snapshot Hero Card
        item {
            AuditHeroBanner(
                summary = summary,
                strings = strings,
                modifier = Modifier.widthIn(max = 680.dp)
            )
        }

        // Share PDF / WhatsApp Summary Actions
        item {
            ShareReportActionsRow(
                strings = strings,
                onSharePdf = { shareAuditPdf(context, farmName, summary, strings) },
                onShareWhatsApp = {
                    shareTextToWhatsAppOrChooser(
                        context = context,
                        text = buildAuditShareText(farmName, summary, strings),
                        chooserTitle = strings.shareReportTitle,
                        fallbackError = strings.shareFailedMsg
                    )
                },
                modifier = Modifier.widthIn(max = 680.dp),
                pdfTestTag = "audit_share_pdf",
                whatsappTestTag = "audit_share_whatsapp"
            )
        }

        // Focus section selector
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    AuditFocus.OVERVIEW to strings.auditSectionOverview,
                    AuditFocus.SALES to strings.auditSectionSales,
                    AuditFocus.PURCHASES to strings.auditSectionPurchases,
                    AuditFocus.STOCK to strings.auditSectionStock,
                    AuditFocus.WORKERS to strings.auditSectionWorkers
                ).forEach { (f, label) ->
                    FilterChip(
                        selected = focus == f,
                        onClick = { focus = f },
                        label = { Text(label) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("audit_focus_${f.name.lowercase()}")
                    )
                }
            }
        }

        // Sales Audit Card
        if (focus == AuditFocus.OVERVIEW || focus == AuditFocus.SALES) {
            item {
                SalesAuditCard(
                    sales = summary.sales,
                    strings = strings,
                    modifier = Modifier.widthIn(max = 680.dp)
                )
            }
        }

        // Purchase Audit Card
        if (focus == AuditFocus.OVERVIEW || focus == AuditFocus.PURCHASES) {
            item {
                PurchaseAuditCard(
                    purchases = summary.purchases,
                    strings = strings,
                    modifier = Modifier.widthIn(max = 680.dp)
                )
            }
        }

        // Stock Audit Card
        if (focus == AuditFocus.OVERVIEW || focus == AuditFocus.STOCK) {
            item {
                StockAuditCard(
                    stock = summary.stock,
                    strings = strings,
                    modifier = Modifier.widthIn(max = 680.dp)
                )
            }
        }

        // Workers Audit Section
        if (focus == AuditFocus.OVERVIEW || focus == AuditFocus.WORKERS) {
            item {
                WorkersTotalsCard(
                    totals = summary.workerTotals,
                    strings = strings,
                    modifier = Modifier.widthIn(max = 680.dp)
                )
            }
            if (summary.workers.size > 3) {
                item {
                    OutlinedTextField(
                        value = workerQuery,
                        onValueChange = { workerQuery = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        placeholder = { Text("${strings.search} ${strings.tabWorkers.lowercase()}") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .testTag("audit_worker_search")
                    )
                }
            }
            if (filteredWorkers.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            text = strings.auditNoWorkersData,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(filteredWorkers, key = { it.worker.id }) { row ->
                    WorkerAuditCard(
                        row = row,
                        strings = strings,
                        expanded = expandedWorkerId == row.worker.id,
                        onToggleExpand = {
                            expandedWorkerId = if (expandedWorkerId == row.worker.id) null else row.worker.id
                        },
                        modifier = Modifier.widthIn(max = 680.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AuditHeroBanner(
    summary: FullAuditSummary,
    strings: FarmStrings,
    modifier: Modifier = Modifier
) {
    val startColor = MaterialTheme.colorScheme.primary
    val endColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.84f)
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(startColor, endColor)))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.auditSummaryTab,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = formatInr(summary.netAfterLabor),
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroMiniStat(
                    label = strings.auditSectionSales,
                    value = formatInr(summary.sales.totalAmount),
                    modifier = Modifier.weight(1f)
                )
                HeroMiniStat(
                    label = strings.auditSectionPurchases,
                    value = formatInr(summary.purchases.totalAmount),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroMiniStat(
                    label = strings.auditNetSalary,
                    value = formatInr(summary.workerTotals.totalNetSalary),
                    modifier = Modifier.weight(1f)
                )
                HeroMiniStat(
                    label = strings.auditLowStockItems,
                    value = "${summary.stock.lowStockCount} / ${summary.stock.totalItems}",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroMiniStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SalesAuditCard(
    sales: SalesAuditSummary,
    strings: FarmStrings,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AuditCardHeader(
                icon = Icons.Rounded.TrendingUp,
                title = strings.auditSalesSummary,
                badge = "${sales.entryCount} ${strings.auditEntriesCount}",
                tint = IncomeGreen,
                containerTint = IncomeContainer
            )
            Text(
                text = formatInr(sales.totalAmount),
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                color = IncomeGreen,
                fontWeight = FontWeight.Bold
            )
            if (sales.entryCount == 0) {
                Text(
                    text = strings.auditNoSalesData,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                SplitProgressBar(
                    leftLabel = "${strings.auditPaidLabel} ${formatInr(sales.paidAmount)}",
                    rightLabel = "${strings.auditCreditLabel} ${formatInr(sales.creditAmount)}",
                    leftAmount = sales.paidAmount,
                    rightAmount = sales.creditAmount,
                    leftColor = IncomeGreen,
                    rightColor = WarningAmber
                )
                HorizontalDivider()
                AuditKeyValueRow(strings.subtotal, formatInr(sales.subtotal), MaterialTheme.colorScheme.onSurface)
                AuditKeyValueRow(strings.auditTaxCollected, formatInr(sales.taxAmount), InfoBlue)
                if (sales.topBuyers.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = strings.auditTopBuyers,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    sales.topBuyers.forEach { buyer ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${buyer.name} (${buyer.count})",
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatInr(buyer.amount),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = IncomeGreen
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PurchaseAuditCard(
    purchases: PurchaseAuditSummary,
    strings: FarmStrings,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AuditCardHeader(
                icon = Icons.Rounded.ShoppingCart,
                title = strings.auditPurchaseSummary,
                badge = "${purchases.entryCount} ${strings.auditEntriesCount}",
                tint = ExpenseRed,
                containerTint = ExpenseContainer
            )
            Text(
                text = formatInr(purchases.totalAmount),
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                color = ExpenseRed,
                fontWeight = FontWeight.Bold
            )
            if (purchases.entryCount == 0) {
                Text(
                    text = strings.auditNoPurchasesData,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                SplitProgressBar(
                    leftLabel = "${strings.auditPaidLabel} ${formatInr(purchases.paidAmount)}",
                    rightLabel = "${strings.auditCreditLabel} ${formatInr(purchases.creditAmount)}",
                    leftAmount = purchases.paidAmount,
                    rightAmount = purchases.creditAmount,
                    leftColor = InfoBlue,
                    rightColor = WarningAmber
                )
                HorizontalDivider()
                val denom = purchases.totalAmount.coerceAtLeast(1.0)
                AreaBarRow(Icons.Rounded.Agriculture, strings.areaFarming, purchases.farmingTotal, (purchases.farmingTotal / denom).toFloat(), IncomeGreen)
                AreaBarRow(Icons.Rounded.LocalShipping, strings.areaVehicle, purchases.vehicleTotal, (purchases.vehicleTotal / denom).toFloat(), InfoBlue)
                AreaBarRow(Icons.Rounded.Handyman, strings.areaGeneral, purchases.generalTotal, (purchases.generalTotal / denom).toFloat(), WarningAmber)
                HorizontalDivider()
                AuditKeyValueRow(strings.auditInputTax, formatInr(purchases.taxAmount), InfoBlue)
                if (purchases.topVendors.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = strings.auditTopVendors,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    purchases.topVendors.forEach { vendor ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${vendor.name} (${vendor.count})",
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatInr(vendor.amount),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = ExpenseRed
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StockAuditCard(
    stock: StockAuditSummary,
    strings: FarmStrings,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AuditCardHeader(
                icon = Icons.Rounded.Inventory2,
                title = strings.auditStockSummary,
                badge = "${stock.totalItems} items",
                tint = InfoBlue,
                containerTint = InfoContainer
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    label = strings.auditStockValue,
                    value = formatInr(stock.totalEstimatedValue),
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = strings.auditLowStockItems,
                    value = stock.lowStockCount.toString(),
                    accent = if (stock.lowStockCount > 0) WarningAmber else IncomeGreen,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    label = "+${formatCompactNum(stock.periodInTotal)} ${strings.stockIn}",
                    containerColor = IncomeContainer,
                    contentColor = IncomeGreen
                )
                StatusPill(
                    label = "-${formatCompactNum(stock.periodOutTotal)} ${strings.stockOut}",
                    containerColor = InfoContainer,
                    contentColor = InfoBlue
                )
                if (stock.periodSpoilageTotal > 0.0) {
                    StatusPill(
                        label = "-${formatCompactNum(stock.periodSpoilageTotal)} ${strings.spoilage}",
                        containerColor = ExpenseContainer,
                        contentColor = ExpenseRed
                    )
                }
            }
            if (stock.rows.isEmpty()) {
                Text(
                    text = strings.auditNoStockData,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                HorizontalDivider()
                stock.rows.forEach { row ->
                    val unitLabel = when (row.item.unitEnum) {
                        InventoryUnit.BUNCHES -> strings.unitBunches
                        InventoryUnit.KG -> strings.unitKg
                        InventoryUnit.BAGS -> strings.unitBags
                        InventoryUnit.LITERS -> strings.unitLiters
                        InventoryUnit.PIECES -> strings.unitPieces
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = row.item.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (row.item.lowStock) {
                                    StatusPill(strings.lowStockBadge, WarningContainer, WarningAmber)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "+${formatCompactNum(row.periodIn)} / -${formatCompactNum(row.periodOut + row.periodSpoilage)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (row.estimatedValue > 0.0) {
                                    Text(
                                        text = "• ${formatInr(row.estimatedValue)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${formatCompactNum(row.item.currentStock)} $unitLabel",
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            color = if (row.item.lowStock) WarningAmber else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkersTotalsCard(
    totals: WorkersAuditTotals,
    strings: FarmStrings,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AuditCardHeader(
                icon = Icons.Rounded.Groups,
                title = strings.auditTotalPayroll,
                badge = "${totals.activeWorkers} ${strings.activeWorker.lowercase()}",
                tint = MaterialTheme.colorScheme.primary,
                containerTint = MaterialTheme.colorScheme.primaryContainer
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    label = strings.auditDaysWorked,
                    value = "${formatCompactNum(totals.totalDaysWorked)}d",
                    accent = IncomeGreen,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = strings.auditLeavesLabel,
                    value = "${totals.totalLeaves} / ${totals.totalAbsences} abs",
                    accent = WarningAmber,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    label = strings.overtimeTotal,
                    value = "${formatCompactNum(totals.totalOvertimeHours)}h • ${formatInr(totals.totalOvertimePay)}",
                    accent = InfoBlue,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = strings.auditNetSalary,
                    value = formatInr(totals.totalNetSalary),
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
            AuditKeyValueRow(strings.auditBaseSalary, formatInr(totals.totalBaseSalary), MaterialTheme.colorScheme.onSurface)
            if (totals.totalAdvances > 0.0) {
                AuditKeyValueRow(strings.advancesTotal, "-${formatInr(totals.totalAdvances)}", ExpenseRed)
            }
            Text(
                text = strings.auditTapForDetails,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WorkerAuditCard(
    row: WorkerAuditRow,
    strings: FarmStrings,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand)
            .testTag("audit_worker_card_${row.worker.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = row.worker.name.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.worker.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = row.worker.roleTitle.ifBlank { strings.tabWorkers },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatInr(row.netSalary),
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.auditNetSalary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) strings.close else strings.auditTapForDetails,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Key 4 Metrics Always Visible: Days Worked, Salary, Overtime, Leaves
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WorkerStatChip(
                    label = strings.auditDaysWorked,
                    value = "${formatCompactNum(row.effectiveDaysWorked)}d",
                    color = IncomeGreen,
                    bg = IncomeContainer,
                    modifier = Modifier.weight(1f)
                )
                WorkerStatChip(
                    label = strings.auditBaseSalary,
                    value = formatInr(row.baseSalary),
                    color = MaterialTheme.colorScheme.onSurface,
                    bg = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WorkerStatChip(
                    label = strings.overtimeTotal,
                    value = "${formatCompactNum(row.overtimeHours)}h • ${formatInr(row.overtimePay)}",
                    color = InfoBlue,
                    bg = InfoContainer,
                    modifier = Modifier.weight(1f)
                )
                WorkerStatChip(
                    label = strings.auditLeavesLabel,
                    value = if (row.absentDays > 0) "${row.leaveDays} (${row.absentDays} abs)" else "${row.leaveDays}",
                    color = if (row.leaveDays + row.absentDays > 0) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                    bg = if (row.leaveDays + row.absentDays > 0) WarningContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider()
                    AuditKeyValueRow(strings.present, "${row.presentDays}", IncomeGreen)
                    AuditKeyValueRow(strings.auditHalfDayLabel, "${row.halfDays}", MaterialTheme.colorScheme.onSurface)
                    AuditKeyValueRow(strings.auditLeavesLabel, "${row.leaveDays}", WarningAmber)
                    AuditKeyValueRow(strings.auditAbsentLabel, "${row.absentDays}", ExpenseRed)
                    AuditKeyValueRow(strings.dailyWage, formatInr(row.worker.dailyWage), MaterialTheme.colorScheme.onSurface)
                    AuditKeyValueRow(
                        label = "${strings.effectiveOtRateLabel} (${if (row.isCustomOtRate) strings.customRateTag else strings.autoRateTag})",
                        value = "${formatInr(row.effectiveOtRate)}/hr",
                        color = InfoBlue
                    )
                    if (row.advancesPaid > 0.0) {
                        AuditKeyValueRow(strings.advancesTotal, "-${formatInr(row.advancesPaid)}", ExpenseRed)
                    }
                    if (row.recentTasks.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            row.recentTasks.forEach { task ->
                                StatusPill(
                                    label = task,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditCardHeader(
    icon: ImageVector,
    title: String,
    badge: String,
    tint: Color,
    containerTint: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(containerTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        StatusPill(badge, containerTint, tint)
    }
}

@Composable
private fun SplitProgressBar(
    leftLabel: String,
    rightLabel: String,
    leftAmount: Double,
    rightAmount: Double,
    leftColor: Color,
    rightColor: Color
) {
    val total = (leftAmount + rightAmount).coerceAtLeast(1.0)
    val leftFraction = (leftAmount / total).toFloat().coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            if (leftFraction > 0f) {
                Box(
                    modifier = Modifier
                        .weight(leftFraction)
                        .height(8.dp)
                        .background(leftColor)
                )
            }
            if (1f - leftFraction > 0f) {
                Box(
                    modifier = Modifier
                        .weight(1f - leftFraction)
                        .height(8.dp)
                        .background(rightColor)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(leftLabel, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = leftColor)
            Text(rightLabel, style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = rightColor)
        }
    }
}

@Composable
private fun AreaBarRow(
    icon: ImageVector,
    label: String,
    amount: Double,
    fraction: Float,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            }
            Text(
                text = formatInr(amount),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = color
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0.03f, 1f))
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(color)
                )
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WorkerStatChip(
    label: String,
    value: String,
    color: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg.copy(alpha = 0.72f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = color,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AuditKeyValueRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = color,
            fontWeight = FontWeight.SemiBold
        )
    }
}
