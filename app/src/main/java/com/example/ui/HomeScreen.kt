package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AttendanceStatus
import com.example.data.FarmRole
import com.example.data.FarmSettings
import com.example.data.FarmStrings
import com.example.data.FarmWorkspace
import com.example.data.InventoryCategory
import com.example.data.LedgerType
import com.example.data.PaymentStatus
import com.example.data.ReportPeriod
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeContainer
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@Composable
fun HomeScreen(
    farm: FarmWorkspace,
    role: FarmRole,
    data: FarmSnapshotData,
    strings: FarmStrings,
    settings: FarmSettings = FarmSettings(),
    onNavigateTab: (Int, Int) -> Unit,
    onOpenPurchase: () -> Unit = { onNavigateTab(4, 0) },
    onOpenCreditDues: () -> Unit = { onNavigateTab(4, 0) }
) {
    val today = remember { todayIsoDate() }
    val monthPnl = remember(data.ledgerEntries, data.inventoryLogs) {
        computePnL(data.ledgerEntries, data.inventoryLogs, ReportPeriod.MONTHLY)
    }
    val weeklyChart = remember(data.ledgerEntries) {
        computeWeeklyChart(data.ledgerEntries)
    }
    val presentToday = remember(data.attendance, today) {
        data.attendance.count {
            it.date == today && (it.statusEnum == AttendanceStatus.PRESENT || it.statusEnum == AttendanceStatus.HALF_DAY)
        }
    }
    val activeWorkers = remember(data.workers) { data.workers.count { it.active } }
    val harvestStockTotal = remember(data.inventoryItems) {
        data.inventoryItems.filter { it.categoryEnum == InventoryCategory.HARVEST }.sumOf { it.currentStock }
    }
    val lowStockItems = remember(data.inventoryItems) { data.inventoryItems.filter { it.lowStock } }
    val serviceDueVehicles = remember(data.vehicles, settings.vehicleServiceAlertKm) {
        data.vehicles.filter { it.nextServiceKm > 0 && it.odometerKm >= it.nextServiceKm - settings.vehicleServiceAlertKm }
    }
    val creditEntries = remember(data.ledgerEntries) {
        data.ledgerEntries.filter { it.paymentEnum == PaymentStatus.CREDIT && entryRemainingAmount(it) > 0.0 }
    }
    val creditToCollect = remember(creditEntries) {
        creditEntries.filter { it.typeEnum == LedgerType.SALE }.sumOf { entryRemainingAmount(it) }
    }
    val creditToPay = remember(creditEntries) {
        creditEntries.filter { it.typeEnum != LedgerType.SALE }.sumOf { entryRemainingAmount(it) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .height(148.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_farm_hero),
                    contentDescription = farm.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xD9113B24), Color(0x66113B24))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = strings.greetingMorning,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFFFE59A)
                            )
                            Text(
                                text = farm.name,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        RoleBadge(isOwner = role == FarmRole.OWNER, strings = strings)
                    }
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = formatInr(monthPnl.netProfit),
                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.netProfitThisMonth,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFDCEEE2),
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }
            }
        }

        // KPI Grid
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = strings.salesIncome,
                        value = formatInr(monthPnl.revenue),
                        icon = Icons.AutoMirrored.Rounded.TrendingUp,
                        tint = IncomeGreen,
                        containerTint = IncomeContainer,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(4, 0) }
                    )
                    KpiMetricCard(
                        title = strings.totalExpenses,
                        value = formatInr(monthPnl.totalOutflow),
                        icon = Icons.AutoMirrored.Rounded.TrendingDown,
                        tint = ExpenseRed,
                        containerTint = ExpenseContainer,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(4, 1) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = strings.stockBunches,
                        value = formatCompactNum(harvestStockTotal),
                        icon = Icons.Rounded.Inventory2,
                        tint = MaterialTheme.colorScheme.primary,
                        containerTint = MaterialTheme.colorScheme.primaryContainer,
                        subtitle = "${data.plots.size} ${strings.tabPlots}",
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(1, 1) }
                    )
                    KpiMetricCard(
                        title = strings.workersPresent,
                        value = "$presentToday / $activeWorkers",
                        icon = Icons.Rounded.Groups,
                        tint = InfoBlue,
                        containerTint = InfoContainer,
                        subtitle = today,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(2, 1) }
                    )
                }
            }
        }

        // Quick Actions Strip
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionTitle(title = strings.quickActions)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionChip(strings.addSale, Icons.Rounded.ReceiptLong) { onNavigateTab(4, 0) }
                    QuickActionChip(strings.addPurchase, Icons.Rounded.ShoppingCart, onOpenPurchase)
                    QuickActionChip(strings.markAttendance, Icons.Rounded.Groups) { onNavigateTab(2, 1) }
                    QuickActionChip(strings.logHarvest, Icons.Rounded.Agriculture) { onNavigateTab(1, 0) }
                    QuickActionChip(strings.logFuel, Icons.Rounded.LocalGasStation) { onNavigateTab(3, 1) }
                    QuickActionChip(strings.addExpense, Icons.Rounded.Add) { onNavigateTab(4, 0) }
                }
            }
        }

        // Weekly Chart
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionTitle(title = strings.weeklyOverview)
                WeeklySalesOutflowChart(
                    points = weeklyChart,
                    salesLabel = strings.salesIncome,
                    expenseLabel = strings.totalExpenses
                )
            }
        }

        // Operational Alerts
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionTitle(title = "${strings.lowStockAlerts} & ${strings.fleetAlerts}")
                if (lowStockItems.isEmpty() && serviceDueVehicles.isEmpty() && creditEntries.isEmpty()) {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = IncomeGreen,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(strings.noAlertsTitle, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    strings.noAlertsBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    lowStockItems.forEach { item ->
                        AlertRowCard(
                            icon = Icons.Rounded.WarningAmber,
                            title = item.name,
                            subtitle = "${strings.currentStock}: ${formatCompactNum(item.currentStock)} ${item.unit}",
                            badge = strings.lowStockBadge,
                            onClick = { onNavigateTab(1, 1) }
                        )
                    }
                    serviceDueVehicles.forEach { v ->
                        AlertRowCard(
                            icon = Icons.Rounded.LocalShipping,
                            title = "${v.name} (${v.plateNumber})",
                            subtitle = "${formatCompactNum(v.odometerKm)} / ${formatCompactNum(v.nextServiceKm)} km",
                            badge = strings.serviceDueBadge,
                            onClick = { onNavigateTab(3, 0) }
                        )
                    }
                    if (creditEntries.isNotEmpty()) {
                        AlertRowCard(
                            icon = Icons.Rounded.Payments,
                            title = strings.creditDuesTitle,
                            subtitle = "${strings.toCollectLabel}: ${formatInr(creditToCollect)} • ${strings.toPayLabel}: ${formatInr(creditToPay)}",
                            badge = "${creditEntries.size} ${strings.pendingBillsCount}",
                            onClick = onOpenCreditDues
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
private fun AlertRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = WarningContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(20.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatusPill(label = badge, containerColor = WarningContainer, contentColor = WarningAmber)
        }
    }
}
