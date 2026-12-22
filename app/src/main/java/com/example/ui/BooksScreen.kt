package com.example.ui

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.AuditLog
import com.example.data.CropPlot
import com.example.data.FarmRole
import com.example.data.FarmSettings
import com.example.data.FarmStrings
import com.example.data.FarmWorkspace
import com.example.data.InventoryItem
import com.example.data.LedgerEntry
import com.example.data.LedgerType
import com.example.data.LocalAccountStore
import com.example.data.PaymentStatus
import com.example.data.ReportPeriod
import com.example.data.Vehicle
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeContainer
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun BooksScreen(
    farm: FarmWorkspace,
    role: FarmRole,
    language: AppLanguage,
    data: FarmSnapshotData,
    strings: FarmStrings,
    subTab: Int,
    onSubTabChange: (Int) -> Unit,
    fabTrigger: Int,
    openPurchasePending: Boolean = false,
    onPurchaseHandled: () -> Unit = {},
    openCreditDuesPending: Boolean = false,
    onCreditDuesHandled: () -> Unit = {},
    userEmail: String?,
    viewModel: FarmViewModel,
    settings: FarmSettings = FarmSettings(),
    onOpenSettings: () -> Unit = {},
    onToggleLanguage: () -> Unit,
    onSignOut: () -> Unit
) {
    var editingEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    var dialogInitialType by remember { mutableStateOf(LedgerType.SALE) }
    var showEntryDialog by remember { mutableStateOf(false) }
    var ledgerFilter by remember { mutableStateOf<LedgerType?>(null) }
    var creditOnlyFilter by remember { mutableStateOf(false) }
    var purchaseAreaFilter by remember { mutableStateOf<PurchaseArea?>(null) }
    var ledgerSearch by remember { mutableStateOf("") }
    var ledgerFromDate by remember { mutableStateOf("") }
    var ledgerToDate by remember { mutableStateOf("") }
    var showLedgerDateFilter by remember { mutableStateOf(false) }
    var period by remember { mutableStateOf(ReportPeriod.MONTHLY) }
    var auditModuleFilter by remember { mutableStateOf<String?>(null) }
    var auditShowSummary by remember { mutableStateOf(true) }
    var deleteEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    var settlingEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    var lastFabSeen by remember { mutableStateOf(fabTrigger) }

    if (fabTrigger != lastFabSeen) {
        lastFabSeen = fabTrigger
        editingEntry = null
        dialogInitialType = ledgerFilter ?: LedgerType.SALE
        showEntryDialog = true
    }

    LaunchedEffect(openPurchasePending) {
        if (openPurchasePending) {
            editingEntry = null
            dialogInitialType = LedgerType.PURCHASE
            ledgerFilter = LedgerType.PURCHASE
            creditOnlyFilter = false
            showEntryDialog = true
            onPurchaseHandled()
        }
    }

    LaunchedEffect(openCreditDuesPending) {
        if (openCreditDuesPending) {
            ledgerFilter = null
            purchaseAreaFilter = null
            creditOnlyFilter = true
            onCreditDuesHandled()
        }
    }

    val isOwner = role == FarmRole.OWNER

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = subTab) {
            Tab(selected = subTab == 0, onClick = { onSubTabChange(0) }, text = { Text(strings.tabLedger, maxLines = 1) }, modifier = Modifier.testTag("books_tab_ledger"))
            Tab(selected = subTab == 1, onClick = { onSubTabChange(1) }, text = { Text(strings.tabReports, maxLines = 1) }, modifier = Modifier.testTag("books_tab_reports"))
            Tab(selected = subTab == 2, onClick = { onSubTabChange(2) }, text = { Text(strings.tabAudit, maxLines = 1) }, modifier = Modifier.testTag("books_tab_audit"))
            Tab(selected = subTab == 3, onClick = { onSubTabChange(3) }, text = { Text(strings.tabAccess, maxLines = 1) }, modifier = Modifier.testTag("books_tab_access"))
        }

        when (subTab) {
            // ---- Sales / Purchases / Expenses Ledger ----
            0 -> {
                val creditSalesTotal = remember(data.ledgerEntries) {
                    data.ledgerEntries
                        .filter { it.paymentEnum == PaymentStatus.CREDIT && it.typeEnum == LedgerType.SALE }
                        .sumOf { entryRemainingAmount(it) }
                }
                val creditPayablesTotal = remember(data.ledgerEntries) {
                    data.ledgerEntries
                        .filter { it.paymentEnum == PaymentStatus.CREDIT && it.typeEnum != LedgerType.SALE }
                        .sumOf { entryRemainingAmount(it) }
                }
                val pendingCreditCount = remember(data.ledgerEntries) {
                    data.ledgerEntries.count { it.paymentEnum == PaymentStatus.CREDIT && entryRemainingAmount(it) > 0.0 }
                }
                val partyBalances = remember(data.ledgerEntries) {
                    computePartyBalances(data.ledgerEntries)
                }
                val filtered = remember(
                    data.ledgerEntries,
                    ledgerFilter,
                    purchaseAreaFilter,
                    creditOnlyFilter,
                    ledgerSearch,
                    ledgerFromDate,
                    ledgerToDate
                ) {
                    val q = ledgerSearch.trim().lowercase(Locale.US)
                    data.ledgerEntries.filter { entry ->
                        val typeOk = ledgerFilter == null || entry.typeEnum == ledgerFilter
                        val areaOk = ledgerFilter != LedgerType.PURCHASE || purchaseAreaFilter == null ||
                            parsePurchaseArea(entry.category) == purchaseAreaFilter
                        val creditOk = !creditOnlyFilter ||
                            (entry.paymentEnum == PaymentStatus.CREDIT && entryRemainingAmount(entry) > 0.0)
                        val fromOk = ledgerFromDate.isBlank() || entry.date >= ledgerFromDate
                        val toOk = ledgerToDate.isBlank() || entry.date <= ledgerToDate
                        val searchOk = q.isEmpty() ||
                            entry.partyName.lowercase(Locale.US).contains(q) ||
                            entry.category.lowercase(Locale.US).contains(q) ||
                            entry.linkedItemName.lowercase(Locale.US).contains(q) ||
                            stripPaymentTags(entry.notes).lowercase(Locale.US).contains(q)
                        typeOk && areaOk && creditOk && fromOk && toOk && searchOk
                    }
                }
                val hasActiveSearchOrDate = ledgerSearch.isNotBlank() || ledgerFromDate.isNotBlank() || ledgerToDate.isNotBlank()
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item {
                        FilledTonalButton(
                            onClick = {
                                editingEntry = null
                                dialogInitialType = LedgerType.PURCHASE
                                showEntryDialog = true
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .height(48.dp)
                                .testTag("record_purchase_button")
                        ) {
                            Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text("${strings.add} ${strings.entryPurchase}", maxLines = 1)
                        }
                    }
                    if (pendingCreditCount > 0) {
                        item {
                            CreditDuesSummaryCard(
                                toCollect = creditSalesTotal,
                                toPay = creditPayablesTotal,
                                pendingCount = pendingCreditCount,
                                activeFilter = creditOnlyFilter,
                                strings = strings,
                                onToggleFilter = { creditOnlyFilter = !creditOnlyFilter },
                                modifier = Modifier.widthIn(max = 680.dp)
                            )
                        }
                    }
                    if (creditOnlyFilter && partyBalances.isNotEmpty()) {
                        item {
                            PartyBalancesCard(
                                balances = partyBalances,
                                activeParty = ledgerSearch,
                                strings = strings,
                                onSelectParty = { partyName ->
                                    ledgerSearch = if (ledgerSearch.equals(partyName, ignoreCase = true)) "" else partyName
                                },
                                modifier = Modifier.widthIn(max = 680.dp)
                            )
                        }
                    }
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = ledgerSearch,
                                    onValueChange = { ledgerSearch = it },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    trailingIcon = if (ledgerSearch.isNotEmpty()) {
                                        {
                                            IconButton(onClick = { ledgerSearch = "" }) {
                                                Icon(Icons.Rounded.Close, contentDescription = strings.clearDateAction)
                                            }
                                        }
                                    } else null,
                                    label = { Text(strings.search) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("ledger_search_input")
                                )
                                FilledTonalButton(
                                    onClick = { showLedgerDateFilter = !showLedgerDateFilter },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("ledger_date_filter_toggle")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FilterList,
                                        contentDescription = strings.filterDateLabel,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (showLedgerDateFilter || ledgerFromDate.isNotBlank() || ledgerToDate.isNotBlank()) {
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            FilterChip(
                                                selected = ledgerFromDate.isBlank() && ledgerToDate.isBlank(),
                                                onClick = {
                                                    ledgerFromDate = ""
                                                    ledgerToDate = ""
                                                },
                                                label = { Text(strings.all) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            )
                                            FilterChip(
                                                selected = ledgerFromDate == todayIsoDate() && ledgerToDate == todayIsoDate(),
                                                onClick = {
                                                    val today = todayIsoDate()
                                                    ledgerFromDate = today
                                                    ledgerToDate = today
                                                },
                                                label = { Text(strings.today) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            )
                                            FilterChip(
                                                selected = ledgerFromDate == daysAgoIsoDate(6) && ledgerToDate == todayIsoDate(),
                                                onClick = {
                                                    ledgerFromDate = daysAgoIsoDate(6)
                                                    ledgerToDate = todayIsoDate()
                                                },
                                                label = { Text(strings.dateRangeLast7Days) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            )
                                            FilterChip(
                                                selected = ledgerFromDate == daysAgoIsoDate(29) && ledgerToDate == todayIsoDate(),
                                                onClick = {
                                                    ledgerFromDate = daysAgoIsoDate(29)
                                                    ledgerToDate = todayIsoDate()
                                                },
                                                label = { Text(strings.dateRangeLast30Days) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            DatePickerField(
                                                value = ledgerFromDate,
                                                onValueChange = { ledgerFromDate = it },
                                                label = strings.fromDateLabel,
                                                strings = strings,
                                                allowClear = true,
                                                modifier = Modifier.weight(1f),
                                                testTag = "ledger_from_date"
                                            )
                                            DatePickerField(
                                                value = ledgerToDate,
                                                onValueChange = { ledgerToDate = it },
                                                label = strings.toDateLabel,
                                                strings = strings,
                                                allowClear = true,
                                                modifier = Modifier.weight(1f),
                                                testTag = "ledger_to_date"
                                            )
                                        }
                                    }
                                }
                            }
                            if (hasActiveSearchOrDate) {
                                val filteredSum = remember(filtered) {
                                    filtered.sumOf {
                                        if (it.typeEnum == LedgerType.SALE) it.totalAmount else -it.totalAmount
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${strings.matchedCountPrefix}: ${filtered.size} (${formatInr(filteredSum)})",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    TextButton(
                                        onClick = {
                                            ledgerSearch = ""
                                            ledgerFromDate = ""
                                            ledgerToDate = ""
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text(strings.clearFiltersAction)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = ledgerFilter == null && !creditOnlyFilter,
                                onClick = {
                                    ledgerFilter = null
                                    purchaseAreaFilter = null
                                    creditOnlyFilter = false
                                },
                                label = { Text(strings.all) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                            FilterChip(
                                selected = creditOnlyFilter,
                                onClick = { creditOnlyFilter = !creditOnlyFilter },
                                label = {
                                    Text(
                                        if (pendingCreditCount > 0) "${strings.creditDuesFilter} ($pendingCreditCount)"
                                        else strings.creditDuesFilter
                                    )
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("ledger_filter_credit")
                            )
                            FilterChip(
                                selected = ledgerFilter == LedgerType.SALE,
                                onClick = {
                                    ledgerFilter = LedgerType.SALE
                                    purchaseAreaFilter = null
                                },
                                label = { Text(strings.entrySale) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                            FilterChip(
                                selected = ledgerFilter == LedgerType.PURCHASE,
                                onClick = { ledgerFilter = LedgerType.PURCHASE },
                                label = { Text(strings.entryPurchase) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                            FilterChip(
                                selected = ledgerFilter == LedgerType.EXPENSE,
                                onClick = {
                                    ledgerFilter = LedgerType.EXPENSE
                                    purchaseAreaFilter = null
                                },
                                label = { Text(strings.entryExpense) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                    if (ledgerFilter == LedgerType.PURCHASE) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 680.dp)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = purchaseAreaFilter == null,
                                    onClick = { purchaseAreaFilter = null },
                                    label = { Text(strings.all) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                                PurchaseArea.entries.forEach { area ->
                                    FilterChip(
                                        selected = purchaseAreaFilter == area,
                                        onClick = { purchaseAreaFilter = area },
                                        label = { Text(area.label(strings)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = when (area) {
                                                    PurchaseArea.FARMING -> Icons.Rounded.Agriculture
                                                    PurchaseArea.VEHICLE -> Icons.Rounded.LocalShipping
                                                    PurchaseArea.GENERAL -> Icons.Rounded.Handyman
                                                },
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }
                    }
                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = strings.emptyLedgerTitle,
                                body = strings.emptyLedgerBody,
                                actionLabel = if (ledgerFilter == LedgerType.PURCHASE) "${strings.add} ${strings.entryPurchase}" else strings.add,
                                onAction = {
                                    editingEntry = null
                                    dialogInitialType = ledgerFilter ?: LedgerType.SALE
                                    showEntryDialog = true
                                },
                                modifier = Modifier.widthIn(max = 680.dp)
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { entry ->
                            LedgerEntryCard(
                                entry = entry,
                                language = language,
                                strings = strings,
                                isOwner = isOwner,
                                onMarkPaid = { settlingEntry = entry },
                                onEdit = {
                                    editingEntry = entry
                                    dialogInitialType = entry.typeEnum
                                    showEntryDialog = true
                                },
                                onDelete = { deleteEntry = entry },
                                modifier = Modifier.widthIn(max = 680.dp)
                            )
                        }
                    }
                }
            }

            // ---- Reports: P&L + Simple Tax + Inventory Summary (W / M / Y) ----
            1 -> {
                val reportContext = LocalContext.current
                val pnl = remember(data.ledgerEntries, data.inventoryLogs, period) {
                    computePnL(data.ledgerEntries, data.inventoryLogs, period)
                }
                val weeklyChart = remember(data.ledgerEntries) {
                    computeWeeklyChart(data.ledgerEntries)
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
                        PeriodSelectorRow(
                            selected = period,
                            strings = strings,
                            onSelect = { period = it },
                            modifier = Modifier.widthIn(max = 680.dp)
                        )
                    }

                    item {
                        ShareReportActionsRow(
                            strings = strings,
                            onSharePdf = { sharePnLPdf(reportContext, farm.name, period, pnl, strings) },
                            onShareWhatsApp = {
                                shareTextToWhatsAppOrChooser(
                                    context = reportContext,
                                    text = buildPnLShareText(farm.name, period, pnl, strings),
                                    chooserTitle = strings.shareReportTitle,
                                    fallbackError = strings.shareFailedMsg
                                )
                            },
                            modifier = Modifier.widthIn(max = 680.dp),
                            pdfTestTag = "reports_share_pdf",
                            whatsappTestTag = "reports_share_whatsapp"
                        )
                    }

                    // P&L Card
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(strings.profitAndLoss, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                ReportLine(strings.revenueLabel, formatInr(pnl.revenue), IncomeGreen)
                                HorizontalDivider()
                                ReportLine(strings.purchasesLabel, "-${formatInr(pnl.purchases)}", ExpenseRed)
                                if (pnl.farmingPurchases > 0.0) {
                                    ReportSubLine(strings.areaFarming, "-${formatInr(pnl.farmingPurchases)}")
                                }
                                if (pnl.vehiclePurchases > 0.0) {
                                    ReportSubLine(strings.areaVehicle, "-${formatInr(pnl.vehiclePurchases)}")
                                }
                                if (pnl.generalPurchases > 0.0) {
                                    ReportSubLine(strings.areaGeneral, "-${formatInr(pnl.generalPurchases)}")
                                }
                                ReportLine(strings.payrollCostLabel, "-${formatInr(pnl.payrollExpenses)}", ExpenseRed)
                                ReportLine(strings.fuelMaintLabel, "-${formatInr(pnl.fleetExpenses)}", ExpenseRed)
                                ReportLine(strings.expensesLabel, "-${formatInr(pnl.operatingExpenses)}", ExpenseRed)
                                HorizontalDivider(thickness = 1.5.dp)
                                ReportLine(
                                    strings.netProfitLabel,
                                    formatInr(pnl.netProfit),
                                    if (pnl.netProfit >= 0) IncomeGreen else ExpenseRed,
                                    bold = true
                                )
                            }
                        }
                    }

                    // Simple Tax Summary Card
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(strings.taxSummaryTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                ReportLine(strings.outputTax, formatInr(pnl.outputTax), MaterialTheme.colorScheme.onSurface)
                                ReportLine(strings.inputTax, formatInr(pnl.inputTax), MaterialTheme.colorScheme.onSurface)
                                HorizontalDivider()
                                ReportLine(strings.netTaxLabel, formatInr(pnl.netTax), InfoBlue, bold = true)
                                Text(
                                    strings.taxNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Inventory Movement Summary
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(strings.inventorySummaryTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                ReportLine(strings.stockUnitsIn, "+${formatCompactNum(pnl.unitsIn)}", IncomeGreen)
                                ReportLine(strings.stockUnitsOut, "-${formatCompactNum(pnl.unitsOut)}", ExpenseRed)
                            }
                        }
                    }

                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SectionTitle(strings.weeklyOverview)
                            WeeklySalesOutflowChart(weeklyChart, strings.salesIncome, strings.totalExpenses)
                        }
                    }
                }
            }

            // ---- Audit Summary & Immutable Activity Log ----
            2 -> {
                val modeHeader: @Composable () -> Unit = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = auditShowSummary,
                            onClick = { auditShowSummary = true },
                            label = { Text(strings.auditSummaryTab) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("audit_mode_summary")
                        )
                        FilterChip(
                            selected = !auditShowSummary,
                            onClick = { auditShowSummary = false },
                            label = { Text(strings.auditLogTab) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("audit_mode_log")
                        )
                    }
                }

                if (auditShowSummary) {
                    AuditSummaryView(
                        farmName = farm.name,
                        data = data,
                        settings = settings,
                        strings = strings,
                        headerContent = modeHeader
                    )
                } else {
                    val modules = remember(data.auditLogs) {
                        data.auditLogs.map { it.module }.distinct().sorted()
                    }
                    val filteredAudit = remember(data.auditLogs, auditModuleFilter) {
                        if (auditModuleFilter == null) data.auditLogs
                        else data.auditLogs.filter { it.module == auditModuleFilter }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                                modeHeader()
                            }
                        }
                        if (modules.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 680.dp)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = auditModuleFilter == null,
                                        onClick = { auditModuleFilter = null },
                                        label = { Text(strings.auditModuleAll) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                    modules.forEach { mod ->
                                        FilterChip(
                                            selected = auditModuleFilter == mod,
                                            onClick = { auditModuleFilter = mod },
                                            label = { Text(mod) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        )
                                    }
                                }
                            }
                        }
                        if (filteredAudit.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = strings.emptyAuditTitle,
                                    body = strings.emptyAuditBody,
                                    showArtwork = false,
                                    modifier = Modifier.widthIn(max = 680.dp)
                                )
                            }
                        } else {
                            items(filteredAudit, key = { it.id }) { log ->
                                AuditLogCard(log = log, modifier = Modifier.widthIn(max = 680.dp))
                            }
                        }
                    }
                }
            }

            // ---- Team Access (RBAC) & Settings ----
            3 -> {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val isLocal = viewModel.isLocalMode
                val localAccountStore = remember(context) { LocalAccountStore(context.applicationContext) }
                var localAccountsVersion by remember { mutableIntStateOf(0) }
                val localManagers = remember(isLocal, farm.ownerUid, localAccountsVersion) {
                    if (isLocal) localAccountStore.getManagedAccounts(farm.ownerUid) else emptyList()
                }
                var newManagerEmail by remember { mutableStateOf("") }
                var localMgrName by remember { mutableStateOf("") }
                var localMgrUser by remember { mutableStateOf("") }
                var localMgrPass by remember { mutableStateOf("") }
                var showMgrPass by remember { mutableStateOf(false) }
                var localMgrFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
                var editedFarmName by remember(farm.name) { mutableStateOf(farm.name) }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Profile & Role Card
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(strings.settingsTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    RoleBadge(isOwner = isOwner, strings = strings)
                                }
                                if (isLocal) {
                                    StatusPill(
                                        label = strings.localModeBadge,
                                        containerColor = InfoContainer,
                                        contentColor = InfoBlue
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = InfoContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = InfoBlue, modifier = Modifier.size(16.dp))
                                            Text(strings.localModeNotice, style = MaterialTheme.typography.bodySmall, color = InfoBlue)
                                        }
                                    }
                                }
                                if (!userEmail.isNullOrBlank()) {
                                    Text("${strings.signedInAs}: $userEmail", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("${strings.currencyLabel}: INR (₹)", style = MaterialTheme.typography.bodyMedium)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(strings.defaultLangLabel, style = MaterialTheme.typography.bodyMedium)
                                    LanguageTogglePill(current = language, onToggle = onToggleLanguage)
                                }
                                if (isOwner) {
                                    OutlinedTextField(
                                        value = editedFarmName,
                                        onValueChange = { editedFarmName = it },
                                        label = { Text(strings.farmNameLabel) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = { viewModel.updateFarmSettings(farm, editedFarmName, language, strings.savedSuccess) },
                                        enabled = editedFarmName.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) { Text(strings.save) }
                                }
                            }
                        }
                    }

                    // Owner / Manager RBAC Card
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(strings.teamAccessTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Text("${strings.ownerRole}: ${farm.ownerName} (${farm.ownerEmail})", style = MaterialTheme.typography.bodyMedium)
                                HorizontalDivider()

                                if (isLocal) {
                                    Text(strings.localManagersTitle, style = MaterialTheme.typography.labelLarge)
                                    if (localManagers.isEmpty()) {
                                        Text(strings.noLocalManagersYet, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        localManagers.forEach { mgr ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(mgr.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                                    Text("@${mgr.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                if (isOwner) {
                                                    IconButton(
                                                        onClick = {
                                                            localAccountStore.removeManagerAccount(farm.ownerUid, mgr.uid)
                                                            localAccountsVersion++
                                                            localMgrFeedback = strings.deletedSuccess to false
                                                        },
                                                        modifier = Modifier.testTag("remove_local_manager_${mgr.username}")
                                                    ) {
                                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = ExpenseRed)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (isOwner) {
                                        HorizontalDivider()
                                        Text(strings.addLocalManager, style = MaterialTheme.typography.labelLarge)
                                        OutlinedTextField(
                                            value = localMgrName,
                                            onValueChange = { localMgrName = it },
                                            label = { Text(strings.fullNameLabel) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth().testTag("local_manager_name_input")
                                        )
                                        OutlinedTextField(
                                            value = localMgrUser,
                                            onValueChange = { localMgrUser = it },
                                            label = { Text(strings.usernameLabel) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth().testTag("local_manager_username_input")
                                        )
                                        OutlinedTextField(
                                            value = localMgrPass,
                                            onValueChange = { localMgrPass = it },
                                            label = { Text(strings.passwordPinLabel) },
                                            singleLine = true,
                                            visualTransformation = if (showMgrPass) VisualTransformation.None else PasswordVisualTransformation(),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                            trailingIcon = {
                                                IconButton(onClick = { showMgrPass = !showMgrPass }) {
                                                    Icon(
                                                        imageVector = if (showMgrPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                        contentDescription = if (showMgrPass) "Hide password" else "Show password"
                                                    )
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth().testTag("local_manager_password_input")
                                        )
                                        localMgrFeedback?.let { (msg, isErr) ->
                                            Text(
                                                text = msg,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isErr) MaterialTheme.colorScheme.error else IncomeGreen
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                scope.launch {
                                                    val res = withContext(Dispatchers.IO) {
                                                        localAccountStore.registerManagerAccount(
                                                            ownerUid = farm.ownerUid,
                                                            displayName = localMgrName,
                                                            usernameRaw = localMgrUser,
                                                            password = localMgrPass
                                                        )
                                                    }
                                                    res.onSuccess {
                                                        localMgrName = ""
                                                        localMgrUser = ""
                                                        localMgrPass = ""
                                                        localAccountsVersion++
                                                        localMgrFeedback = strings.savedSuccess to false
                                                    }.onFailure { err ->
                                                        localMgrFeedback = (err.message ?: strings.requiredFieldError) to true
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_local_manager_button")
                                        ) {
                                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.size(8.dp))
                                            Text(strings.addLocalManager)
                                        }
                                    } else {
                                        Text(strings.ownerOnlyNotice, style = MaterialTheme.typography.labelSmall, color = InfoBlue)
                                    }
                                } else {
                                    Text(strings.invitedManagers, style = MaterialTheme.typography.labelLarge)
                                    if (farm.managerEmails.isEmpty()) {
                                        Text(strings.noManagersYet, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        farm.managerEmails.forEach { email ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(email, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                                if (isOwner) {
                                                    IconButton(onClick = { viewModel.removeManagerEmail(farm, email, strings.savedSuccess) }) {
                                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = ExpenseRed)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (isOwner) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = newManagerEmail,
                                                onValueChange = { newManagerEmail = it },
                                                label = { Text(strings.addManagerEmail) },
                                                placeholder = { Text(strings.managerEmailHint) },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Button(
                                                onClick = {
                                                    if (newManagerEmail.contains("@")) {
                                                        viewModel.addManagerEmail(farm, newManagerEmail, strings.savedSuccess)
                                                        newManagerEmail = ""
                                                    }
                                                },
                                                modifier = Modifier.height(52.dp).testTag("add_manager_button")
                                            ) {
                                                Icon(Icons.Rounded.PersonAdd, contentDescription = strings.add)
                                            }
                                        }
                                    } else {
                                        Text(strings.ownerOnlyNotice, style = MaterialTheme.typography.labelSmall, color = InfoBlue)
                                    }
                                }
                            }
                        }
                    }

                    // Open Settings Shortcut
                    item {
                        OutlinedButton(
                            onClick = onOpenSettings,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .height(50.dp)
                                .testTag("books_open_settings_button")
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(strings.openSettingsLabel)
                        }
                    }

                    // Sign Out Button
                    item {
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .height(50.dp)
                                .testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(strings.signOut)
                        }
                    }
                }
            }
        }
    }

    if (showEntryDialog) {
        LedgerFormDialog(
            initial = editingEntry,
            initialType = dialogInitialType,
            language = language,
            inventoryItems = data.inventoryItems,
            vehicles = data.vehicles,
            plots = data.plots,
            settings = settings,
            strings = strings,
            onDismiss = { showEntryDialog = false },
            onSave = { entry, linked ->
                viewModel.saveLedgerEntry(farm, role, entry, linked, strings.savedSuccess)
                showEntryDialog = false
            }
        )
    }

    deleteEntry?.let { entry ->
        ConfirmDeleteDialog(
            strings = strings,
            onDismiss = { deleteEntry = null },
            onConfirm = {
                viewModel.deleteRecord(farm, "ledgerEntries", entry.id, "LEDGER", "Deleted ${entry.type} ₹${entry.totalAmount}", strings.deletedSuccess)
                deleteEntry = null
            }
        )
    }

    settlingEntry?.let { entry ->
        SettleCreditDialog(
            entry = entry,
            strings = strings,
            onDismiss = { settlingEntry = null },
            onConfirm = { paidAmount, settledDate, note ->
                val remainingBefore = entryRemainingAmount(entry)
                val isFullySettled = paidAmount >= remainingBefore - 0.01
                val mergedNotes = appendCreditPaymentToNotes(
                    existingNotes = entry.notes,
                    amount = paidAmount,
                    date = settledDate,
                    note = note,
                    settledPrefix = strings.settledOnPrefix,
                    isFullySettled = isFullySettled
                )
                viewModel.saveLedgerEntry(
                    farm = farm,
                    role = role,
                    entry = entry.copy(
                        paymentStatus = if (isFullySettled) PaymentStatus.PAID.name else PaymentStatus.CREDIT.name,
                        notes = mergedNotes
                    ),
                    linkedItem = null,
                    successMsg = strings.savedSuccess
                )
                settlingEntry = null
            }
        )
    }
}

@Composable
private fun CreditDuesSummaryCard(
    toCollect: Double,
    toPay: Double,
    pendingCount: Int,
    activeFilter: Boolean,
    strings: FarmStrings,
    onToggleFilter: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onToggleFilter,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (activeFilter) MaterialTheme.colorScheme.primaryContainer else WarningContainer
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("credit_dues_summary_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.creditDuesTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (activeFilter) MaterialTheme.colorScheme.onPrimaryContainer else WarningAmber
                )
                StatusPill(
                    label = "$pendingCount ${strings.pendingBillsCount}",
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = WarningAmber
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(strings.toCollectLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = formatInr(toCollect),
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = IncomeGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(strings.toPayLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = formatInr(toPay),
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = ExpenseRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PartyBalancesCard(
    balances: List<PartyBalance>,
    activeParty: String,
    strings: FarmStrings,
    onSelectParty: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .fillMaxWidth()
            .testTag("party_balances_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = strings.partyBalancesTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            balances.forEachIndexed { idx, pb ->
                val isSelected = activeParty.equals(pb.partyName, ignoreCase = true)
                Surface(
                    onClick = { onSelectParty(pb.partyName) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("party_balance_${idx}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pb.partyName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${pb.billCount} ${strings.billsCountSuffix}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            if (pb.receivable > 0.0) {
                                Text(
                                    text = "+${formatInr(pb.receivable)}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    color = IncomeGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (pb.payable > 0.0) {
                                Text(
                                    text = "-${formatInr(pb.payable)}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    color = ExpenseRed,
                                    fontWeight = FontWeight.Bold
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
private fun SettleCreditDialog(
    entry: LedgerEntry,
    strings: FarmStrings,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, settledDate: String, note: String) -> Unit
) {
    val paidSoFar = remember(entry) { entryPaidAmount(entry) }
    val remaining = remember(entry) { entryRemainingAmount(entry) }
    val history = remember(entry.notes) { parseCreditPayments(entry.notes) }
    var isPartial by remember { mutableStateOf(false) }
    var amountText by remember(remaining) { mutableStateOf(formatCompactNum(remaining)) }
    var settledDate by remember { mutableStateOf(todayIsoDate()) }
    var note by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.recordPaymentTitle) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${entry.partyName} • ${formatInr(entry.totalAmount)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = WarningContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(strings.paidSoFarLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatInr(paidSoFar), style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"), color = IncomeGreen, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(strings.remainingDueLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatInr(remaining), style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"), color = WarningAmber, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isPartial,
                        onClick = {
                            isPartial = false
                            amountText = formatCompactNum(remaining)
                            err = null
                        },
                        label = { Text(strings.fullBalanceLabel) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                    FilterChip(
                        selected = isPartial,
                        onClick = {
                            isPartial = true
                            amountText = ""
                            err = null
                        },
                        label = { Text(strings.partialPaymentLabel) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        err = null
                    },
                    enabled = isPartial,
                    label = { Text(strings.paymentAmountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settle_credit_amount_input")
                )
                DatePickerField(
                    value = settledDate,
                    onValueChange = { settledDate = it },
                    label = strings.settledDateLabel,
                    strings = strings,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "settle_credit_date_input"
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(strings.settlementNoteLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (err != null) {
                    Text(err ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                if (history.isNotEmpty()) {
                    HorizontalDivider()
                    Text(strings.paymentHistoryTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    history.forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${p.date}${if (p.note.isNotBlank()) " • ${p.note}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatInr(p.amount),
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = IncomeGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = if (!isPartial) remaining else (amountText.toDoubleOrNull() ?: 0.0)
                    if (amt <= 0.0 || amt > remaining + 0.01) {
                        err = strings.invalidAmountError
                    } else {
                        onConfirm(amt.coerceAtMost(remaining), settledDate.trim(), note.trim())
                    }
                },
                modifier = Modifier.testTag("confirm_settle_credit_button")
            ) {
                Text(if (!isPartial) strings.markPaidAction else strings.recordPaymentAction)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun ReportLine(label: String, value: String, color: Color, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            style = (if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium)
                .copy(fontFeatureSettings = "tnum"),
            color = color,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}

@Composable
private fun ReportSubLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "• $label",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LedgerEntryCard(
    entry: LedgerEntry,
    language: AppLanguage,
    strings: FarmStrings,
    isOwner: Boolean,
    onMarkPaid: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSale = entry.typeEnum == LedgerType.SALE
    val isPurchase = entry.typeEnum == LedgerType.PURCHASE
    val isCredit = entry.paymentEnum == PaymentStatus.CREDIT
    val paidSoFar = remember(entry) { entryPaidAmount(entry) }
    val remaining = remember(entry) { entryRemainingAmount(entry) }
    val hasPartial = isCredit && paidSoFar > 0.0 && remaining > 0.0
    val cleanNotes = remember(entry.notes) { stripPaymentTags(entry.notes) }
    val purchaseArea = remember(entry.type, entry.category) {
        if (isPurchase) parsePurchaseArea(entry.category) else null
    }
    val displayCategory = remember(entry.category, language) {
        localizedCategoryDisplay(entry.category, language)
    }
    val typeLabel = when (entry.typeEnum) {
        LedgerType.SALE -> strings.entrySale
        LedgerType.PURCHASE -> strings.entryPurchase
        LedgerType.EXPENSE -> strings.entryExpense
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = typeLabel,
                            containerColor = if (isSale) IncomeContainer else ExpenseContainer,
                            contentColor = if (isSale) IncomeGreen else ExpenseRed
                        )
                        if (purchaseArea != null) {
                            StatusPill(
                                label = purchaseArea.label(strings),
                                containerColor = when (purchaseArea) {
                                    PurchaseArea.FARMING -> IncomeContainer
                                    PurchaseArea.VEHICLE -> InfoContainer
                                    PurchaseArea.GENERAL -> WarningContainer
                                },
                                contentColor = when (purchaseArea) {
                                    PurchaseArea.FARMING -> IncomeGreen
                                    PurchaseArea.VEHICLE -> InfoBlue
                                    PurchaseArea.GENERAL -> WarningAmber
                                }
                            )
                        }
                        StatusPill(
                            label = when {
                                hasPartial -> strings.partiallyPaidBadge
                                isCredit -> strings.statusCredit
                                else -> strings.statusPaid
                            },
                            containerColor = if (isCredit) WarningContainer else InfoContainer,
                            contentColor = if (isCredit) WarningAmber else InfoBlue
                        )
                    }
                    Text(entry.partyName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${entry.date} • $displayCategory" + if (entry.taxAmount > 0) " • Tax ${formatInr(entry.taxAmount)}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (cleanNotes.isNotBlank()) {
                        Text(
                            cleanNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${if (isSale) "+" else "-"}${formatInr(entry.totalAmount)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = if (isSale) IncomeGreen else ExpenseRed,
                        fontWeight = FontWeight.Bold
                    )
                    Row {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Rounded.Edit, contentDescription = strings.edit, modifier = Modifier.size(18.dp))
                        }
                        if (isOwner) {
                            IconButton(onClick = onDelete) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = ExpenseRed, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            if (hasPartial && entry.totalAmount > 0.0) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "${strings.paidSoFarLabel}: ${formatInr(paidSoFar)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = IncomeGreen
                        )
                        Text(
                            "${strings.remainingDueLabel}: ${formatInr(remaining)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = WarningAmber,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (paidSoFar / entry.totalAmount).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = IncomeGreen,
                        trackColor = WarningContainer
                    )
                }
            }
            if (isCredit) {
                FilledTonalButton(
                    onClick = onMarkPaid,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("mark_paid_${entry.id}")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = IncomeGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(if (hasPartial) strings.recordPaymentAction else "${strings.markPaidAction} / ${strings.partialPaymentLabel}")
                }
            }
        }
    }
}

@Composable
private fun AuditLogCard(log: AuditLog, modifier: Modifier = Modifier) {
    val timeText = remember(log.timestamp) {
        val ts = log.timestamp?.toDate()
        if (ts != null) SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(ts) else "Just now"
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(log.module, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                    StatusPill(log.action, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                }
                Text(log.summary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                if (log.changes.isNotBlank()) {
                    Text(log.changes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    "${log.actorName} (${log.actorRole}) • $timeText",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@Composable
private fun LedgerFormDialog(
    initial: LedgerEntry?,
    initialType: LedgerType,
    language: AppLanguage,
    inventoryItems: List<InventoryItem>,
    vehicles: List<Vehicle>,
    plots: List<CropPlot>,
    settings: FarmSettings = FarmSettings(),
    strings: FarmStrings,
    onDismiss: () -> Unit,
    onSave: (LedgerEntry, InventoryItem?) -> Unit
) {
    val startType = initial?.typeEnum ?: initialType
    val existingMatch = remember(initial?.category) {
        initial?.let { findSubCategoryMatch(it.category) }
    }
    var type by remember { mutableStateOf(startType) }
    var purchaseArea by remember { mutableStateOf(existingMatch?.area ?: PurchaseArea.FARMING) }
    var selectedSubCat by remember {
        mutableStateOf(existingMatch ?: subCategoriesFor(PurchaseArea.FARMING).first())
    }
    var itemBought by remember { mutableStateOf("") }
    var selectedTargetVehicle by remember { mutableStateOf<Vehicle?>(null) }
    var selectedTargetPlot by remember { mutableStateOf<CropPlot?>(null) }
    var category by remember {
        mutableStateOf(
            initial?.category ?: when (startType) {
                LedgerType.SALE -> "Banana Sales"
                LedgerType.PURCHASE -> subCategoriesFor(PurchaseArea.FARMING).first().storageCategory
                LedgerType.EXPENSE -> "Operations"
            }
        )
    }
    var party by remember { mutableStateOf(initial?.partyName ?: "") }
    var date by remember { mutableStateOf(initial?.date?.ifBlank { todayIsoDate() } ?: todayIsoDate()) }
    var subtotal by remember { mutableStateOf(initial?.subtotal?.let { formatCompactNum(it) } ?: "") }
    var tax by remember { mutableStateOf(initial?.taxAmount?.let { formatCompactNum(it) } ?: "0") }
    var payment by remember { mutableStateOf(initial?.paymentEnum ?: PaymentStatus.PAID) }
    var linkedItem by remember { mutableStateOf<InventoryItem?>(null) }
    var qty by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    initial != null -> strings.edit
                    type == LedgerType.PURCHASE -> "${strings.add} ${strings.entryPurchase}"
                    type == LedgerType.SALE -> strings.addSale
                    else -> strings.addExpense
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (initial == null) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            LedgerType.SALE to strings.entrySale,
                            LedgerType.PURCHASE to strings.entryPurchase,
                            LedgerType.EXPENSE to strings.entryExpense
                        ).forEach { (t, lbl) ->
                            FilterChip(
                                selected = type == t,
                                onClick = {
                                    type = t
                                    category = when (t) {
                                        LedgerType.SALE -> "Banana Sales"
                                        LedgerType.PURCHASE -> selectedSubCat.storageCategory
                                        LedgerType.EXPENSE -> "Operations"
                                    }
                                },
                                label = { Text(lbl) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }

                if (type == LedgerType.PURCHASE) {
                    Text(strings.purchaseAreaLabel, style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PurchaseArea.entries.forEach { area ->
                            FilterChip(
                                selected = purchaseArea == area,
                                onClick = {
                                    purchaseArea = area
                                    val first = subCategoriesFor(area).first()
                                    selectedSubCat = first
                                    category = first.storageCategory
                                    selectedTargetVehicle = null
                                    selectedTargetPlot = null
                                },
                                label = { Text(area.label(strings)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = when (area) {
                                            PurchaseArea.FARMING -> Icons.Rounded.Agriculture
                                            PurchaseArea.VEHICLE -> Icons.Rounded.LocalShipping
                                            PurchaseArea.GENERAL -> Icons.Rounded.Handyman
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("purchase_area_${area.name.lowercase()}")
                            )
                        }
                    }

                    Text(strings.subCategoryLabel, style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        subCategoriesFor(purchaseArea).forEach { sub ->
                            FilterChip(
                                selected = selectedSubCat.storageCategory == sub.storageCategory,
                                onClick = {
                                    selectedSubCat = sub
                                    category = sub.storageCategory
                                },
                                label = { Text(sub.label(language)) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }

                    OutlinedTextField(
                        value = itemBought,
                        onValueChange = { itemBought = it },
                        label = { Text(strings.itemBoughtLabel) },
                        placeholder = {
                            Text(
                                when (purchaseArea) {
                                    PurchaseArea.FARMING -> "e.g. Urea 50kg / Potash"
                                    PurchaseArea.VEHICLE -> "e.g. Castrol Engine Oil 4L"
                                    PurchaseArea.GENERAL -> "e.g. Harvest Knife / Rope"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("purchase_item_input")
                    )

                    if (purchaseArea == PurchaseArea.VEHICLE && vehicles.isNotEmpty()) {
                        Text(strings.forVehicleOptional, style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedTargetVehicle == null,
                                onClick = { selectedTargetVehicle = null },
                                label = { Text(strings.noneOption) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                            vehicles.forEach { v ->
                                FilterChip(
                                    selected = selectedTargetVehicle?.id == v.id,
                                    onClick = { selectedTargetVehicle = v },
                                    label = { Text(v.name) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    } else if (purchaseArea == PurchaseArea.FARMING && plots.isNotEmpty()) {
                        Text(strings.forPlotOptional, style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedTargetPlot == null,
                                onClick = { selectedTargetPlot = null },
                                label = { Text(strings.noneOption) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                            plots.forEach { p ->
                                FilterChip(
                                    selected = selectedTargetPlot?.id == p.id,
                                    onClick = { selectedTargetPlot = p },
                                    label = { Text(p.name) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(category, { category = it }, label = { Text(strings.category) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }

                OutlinedTextField(
                    value = party,
                    onValueChange = { party = it },
                    label = { Text(if (type == LedgerType.PURCHASE) strings.shopVendorLabel else strings.partyBuyerVendor) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DatePickerField(
                    value = date,
                    onValueChange = { date = it },
                    label = strings.date,
                    strings = strings,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "ledger_date_input"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(subtotal, { subtotal = it }, label = { Text(strings.subtotal) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(tax, { tax = it }, label = { Text(strings.taxAmount) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                if (settings.defaultTaxPercent > 0.0) {
                    val subDouble = subtotal.toDoubleOrNull() ?: 0.0
                    val computedTax = subDouble * settings.defaultTaxPercent / 100.0
                    FilterChip(
                        selected = false,
                        onClick = {
                            tax = formatCompactNum(computedTax)
                        },
                        label = {
                            Text("${strings.applyTaxLabel} ${formatCompactNum(settings.defaultTaxPercent)}%")
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("apply_default_tax_chip")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = payment == PaymentStatus.PAID, onClick = { payment = PaymentStatus.PAID }, label = { Text(strings.statusPaid) }, modifier = Modifier.minimumInteractiveComponentSize())
                    FilterChip(selected = payment == PaymentStatus.CREDIT, onClick = { payment = PaymentStatus.CREDIT }, label = { Text(strings.statusCredit) }, modifier = Modifier.minimumInteractiveComponentSize())
                }
                if (initial == null && type != LedgerType.EXPENSE && inventoryItems.isNotEmpty()) {
                    Text(strings.linkInventoryItem, style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = linkedItem == null, onClick = { linkedItem = null }, label = { Text(strings.noneOption) }, modifier = Modifier.minimumInteractiveComponentSize())
                        inventoryItems.forEach { it ->
                            FilterChip(selected = linkedItem?.id == it.id, onClick = { linkedItem = it }, label = { Text(it.name) }, modifier = Modifier.minimumInteractiveComponentSize())
                        }
                    }
                    if (linkedItem != null) {
                        OutlinedTextField(qty, { qty = it }, label = { Text(strings.quantity) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
                OutlinedTextField(notes, { notes = it }, label = { Text(strings.notes) }, modifier = Modifier.fillMaxWidth())
                if (err != null) Text(err ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                modifier = Modifier.testTag("ledger_save_button"),
                onClick = {
                    val subVal = subtotal.toDoubleOrNull()
                    val taxVal = tax.toDoubleOrNull() ?: 0.0
                    val qtyVal = qty.toDoubleOrNull() ?: 0.0
                    val finalCategory = if (type == LedgerType.PURCHASE) selectedSubCat.storageCategory else category.trim()
                    if (party.isBlank() || finalCategory.isBlank()) err = strings.requiredFieldError
                    else if (subVal == null || subVal < 0 || taxVal < 0 || qtyVal < 0) err = strings.invalidNumberError
                    else {
                        val mergedNotes = if (type == LedgerType.PURCHASE) {
                            buildString {
                                val cleanItem = itemBought.trim()
                                val cleanNotes = notes.trim()
                                if (cleanItem.isNotEmpty()) {
                                    append("Item: ")
                                    append(cleanItem)
                                }
                                selectedTargetVehicle?.let { v ->
                                    if (isNotEmpty()) append(" • ")
                                    append("Vehicle: ${v.name}")
                                }
                                selectedTargetPlot?.let { p ->
                                    if (isNotEmpty()) append(" • ")
                                    append("Plot: ${p.name}")
                                }
                                if (cleanNotes.isNotEmpty()) {
                                    if (isNotEmpty()) append(" • ")
                                    append(cleanNotes)
                                }
                            }.take(500)
                        } else {
                            notes.trim().take(500)
                        }
                        onSave(
                            (initial ?: LedgerEntry()).copy(
                                type = type.name,
                                category = finalCategory.take(60),
                                partyName = party.trim(),
                                date = date.trim(),
                                subtotal = subVal,
                                taxAmount = taxVal,
                                totalAmount = subVal + taxVal,
                                paymentStatus = payment.name,
                                quantity = qtyVal,
                                notes = mergedNotes
                            ),
                            linkedItem
                        )
                    }
                }
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
