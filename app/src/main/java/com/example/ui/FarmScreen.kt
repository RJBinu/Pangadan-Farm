package com.example.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CropPlot
import com.example.data.FarmRole
import com.example.data.FarmSettings
import com.example.data.FarmStrings
import com.example.data.FarmWorkspace
import com.example.data.InventoryCategory
import com.example.data.InventoryItem
import com.example.data.InventoryLog
import com.example.data.InventoryLogType
import com.example.data.InventoryUnit
import com.example.data.PlotStage
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeContainer
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@Composable
fun FarmScreen(
    farm: FarmWorkspace,
    role: FarmRole,
    data: FarmSnapshotData,
    strings: FarmStrings,
    subTab: Int,
    onSubTabChange: (Int) -> Unit,
    fabTrigger: Int,
    viewModel: FarmViewModel,
    settings: FarmSettings = FarmSettings()
) {
    var editingPlot by remember { mutableStateOf<CropPlot?>(null) }
    var showPlotDialog by remember { mutableStateOf(false) }
    var harvestPlot by remember { mutableStateOf<CropPlot?>(null) }
    var editingItem by remember { mutableStateOf<InventoryItem?>(null) }
    var showItemDialog by remember { mutableStateOf(false) }
    var adjustItem by remember { mutableStateOf<InventoryItem?>(null) }
    var deleteTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var inventoryFilter by remember { mutableStateOf<InventoryCategory?>(null) }
    var inventorySearch by remember { mutableStateOf("") }
    var lowStockOnly by remember { mutableStateOf(false) }
    var lastFabSeen by remember { mutableStateOf(fabTrigger) }

    if (fabTrigger != lastFabSeen) {
        lastFabSeen = fabTrigger
        if (subTab == 0) {
            editingPlot = null
            showPlotDialog = true
        } else {
            editingItem = null
            showItemDialog = true
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = subTab) {
            Tab(
                selected = subTab == 0,
                onClick = { onSubTabChange(0) },
                text = { Text(strings.tabPlots) },
                modifier = Modifier.testTag("farm_tab_plots")
            )
            Tab(
                selected = subTab == 1,
                onClick = { onSubTabChange(1) },
                text = { Text(strings.tabInventory) },
                modifier = Modifier.testTag("farm_tab_inventory")
            )
        }

        if (subTab == 0) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (data.plots.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = strings.emptyPlotsTitle,
                            body = strings.emptyPlotsBody,
                            actionLabel = strings.addPlot,
                            onAction = {
                                editingPlot = null
                                showPlotDialog = true
                            },
                            modifier = Modifier.widthIn(max = 680.dp)
                        )
                    }
                } else {
                    items(data.plots, key = { it.id }) { plot ->
                        PlotCard(
                            plot = plot,
                            strings = strings,
                            isOwner = role == FarmRole.OWNER,
                            onEdit = {
                                editingPlot = plot
                                showPlotDialog = true
                            },
                            onHarvest = { harvestPlot = plot },
                            onDelete = {
                                deleteTarget = Triple("plots", plot.id, "Deleted plot '${plot.name}'")
                            },
                            modifier = Modifier.widthIn(max = 680.dp)
                        )
                    }
                }
            }
        } else {
            val filteredItems = remember(data.inventoryItems, inventoryFilter, inventorySearch, lowStockOnly) {
                val q = inventorySearch.trim().lowercase()
                data.inventoryItems.filter { item ->
                    val catOk = inventoryFilter == null || item.categoryEnum == inventoryFilter
                    val lowOk = !lowStockOnly || item.lowStock
                    val searchOk = q.isEmpty() ||
                        item.name.lowercase().contains(q) ||
                        item.notes.lowercase().contains(q)
                    catOk && lowOk && searchOk
                }
            }
            val lowCount = remember(data.inventoryItems) { data.inventoryItems.count { it.lowStock } }
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (data.inventoryItems.isNotEmpty()) {
                    item {
                        OutlinedTextField(
                            value = inventorySearch,
                            onValueChange = { inventorySearch = it },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = if (inventorySearch.isNotEmpty()) {
                                {
                                    IconButton(onClick = { inventorySearch = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = strings.clearDateAction)
                                    }
                                }
                            } else null,
                            label = { Text("${strings.search} (${data.inventoryItems.size})") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .testTag("inventory_search_input")
                        )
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
                            selected = inventoryFilter == null && !lowStockOnly,
                            onClick = {
                                inventoryFilter = null
                                lowStockOnly = false
                            },
                            label = { Text(strings.all) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                        FilterChip(
                            selected = inventoryFilter == InventoryCategory.HARVEST,
                            onClick = { inventoryFilter = InventoryCategory.HARVEST },
                            label = { Text(strings.catHarvest) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                        FilterChip(
                            selected = inventoryFilter == InventoryCategory.INPUT,
                            onClick = { inventoryFilter = InventoryCategory.INPUT },
                            label = { Text(strings.catInput) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                        FilterChip(
                            selected = lowStockOnly,
                            onClick = { lowStockOnly = !lowStockOnly },
                            label = {
                                Text(if (lowCount > 0) "${strings.lowStockFilter} ($lowCount)" else strings.lowStockFilter)
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("inventory_filter_low_stock")
                        )
                    }
                }

                if (filteredItems.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = strings.emptyInventoryTitle,
                            body = strings.emptyInventoryBody,
                            actionLabel = strings.add,
                            onAction = {
                                editingItem = null
                                showItemDialog = true
                            },
                            modifier = Modifier.widthIn(max = 680.dp)
                        )
                    }
                } else {
                    items(filteredItems, key = { it.id }) { item ->
                        InventoryItemCard(
                            item = item,
                            strings = strings,
                            isOwner = role == FarmRole.OWNER,
                            onQuickStep = { delta ->
                                val logType = if (delta > 0) InventoryLogType.IN else InventoryLogType.OUT
                                viewModel.adjustInventory(
                                    farm = farm,
                                    role = role,
                                    item = item,
                                    type = logType,
                                    qty = kotlin.math.abs(delta),
                                    unitPrice = item.avgUnitCost,
                                    date = todayIsoDate(),
                                    reason = if (delta > 0) "Quick +1" else "Quick -1",
                                    successMsg = strings.savedSuccess
                                )
                            },
                            onAdjust = { adjustItem = item },
                            onEdit = {
                                editingItem = item
                                showItemDialog = true
                            },
                            onDelete = {
                                deleteTarget = Triple("inventoryItems", item.id, "Deleted item '${item.name}'")
                            },
                            modifier = Modifier.widthIn(max = 680.dp)
                        )
                    }
                }

                if (data.inventoryLogs.isNotEmpty()) {
                    item {
                        SectionTitle(
                            title = strings.movementHistory,
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .padding(top = 6.dp)
                        )
                    }
                    items(data.inventoryLogs.take(15), key = { it.id }) { log ->
                        InventoryLogRow(log = log, modifier = Modifier.widthIn(max = 680.dp))
                    }
                }
            }
        }
    }

    if (showPlotDialog) {
        PlotFormDialog(
            initial = editingPlot,
            strings = strings,
            onDismiss = { showPlotDialog = false },
            onSave = { plot ->
                viewModel.savePlot(farm, role, plot, strings.savedSuccess)
                showPlotDialog = false
            }
        )
    }

    harvestPlot?.let { plot ->
        HarvestDialog(
            plot = plot,
            items = data.inventoryItems.filter { it.categoryEnum == InventoryCategory.HARVEST },
            strings = strings,
            onDismiss = { harvestPlot = null },
            onSave = { targetItem, qty, date, reason ->
                viewModel.recordHarvest(farm, role, plot, targetItem, qty, date, reason, strings.savedSuccess)
                harvestPlot = null
            }
        )
    }

    if (showItemDialog) {
        InventoryItemDialog(
            initial = editingItem,
            defaultLowStockThreshold = settings.defaultLowStockThreshold,
            strings = strings,
            onDismiss = { showItemDialog = false },
            onSave = { item ->
                viewModel.saveInventoryItem(farm, role, item, strings.savedSuccess)
                showItemDialog = false
            }
        )
    }

    adjustItem?.let { item ->
        AdjustStockDialog(
            item = item,
            strings = strings,
            onDismiss = { adjustItem = null },
            onSave = { type, qty, unitPrice, date, reason ->
                viewModel.adjustInventory(farm, role, item, type, qty, unitPrice, date, reason, strings.savedSuccess)
                adjustItem = null
            }
        )
    }

    deleteTarget?.let { (collection, docId, summary) ->
        ConfirmDeleteDialog(
            strings = strings,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                viewModel.deleteRecord(farm, collection, docId, collection.uppercase(), summary, strings.deletedSuccess)
                deleteTarget = null
            }
        )
    }
}

@Composable
private fun PlotCard(
    plot: CropPlot,
    strings: FarmStrings,
    isOwner: Boolean,
    onEdit: () -> Unit,
    onHarvest: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stageLabel = when (plot.stageEnum) {
        PlotStage.PLANTING -> strings.stagePlanting
        PlotStage.GROWING -> strings.stageGrowing
        PlotStage.FLOWERING -> strings.stageFlowering
        PlotStage.READY -> strings.stageReady
        PlotStage.HARVESTED -> strings.stageHarvested
    }
    val (bg, fg) = when (plot.stageEnum) {
        PlotStage.READY -> WarningContainer to WarningAmber
        PlotStage.HARVESTED -> IncomeContainer to IncomeGreen
        else -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(plot.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${plot.variety} • ${formatCompactNum(plot.areaAcres)} ac",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(label = stageLabel, containerColor = bg, contentColor = fg)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("${strings.bunchCount}: ${plot.bunchCount}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                if (plot.expectedHarvestDate.isNotBlank()) {
                    Text("${strings.expectedHarvest}: ${plot.expectedHarvestDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onHarvest,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Agriculture, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(strings.recordHarvest)
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                    }
                    if (isOwner) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = ExpenseRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InventoryItemCard(
    item: InventoryItem,
    strings: FarmStrings,
    isOwner: Boolean,
    onQuickStep: (Double) -> Unit,
    onAdjust: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val unitLabel = when (item.unitEnum) {
        InventoryUnit.BUNCHES -> strings.unitBunches
        InventoryUnit.KG -> strings.unitKg
        InventoryUnit.BAGS -> strings.unitBags
        InventoryUnit.LITERS -> strings.unitLiters
        InventoryUnit.PIECES -> strings.unitPieces
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        if (item.categoryEnum == InventoryCategory.HARVEST) strings.catHarvest else strings.catInput,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (item.lowStock) {
                    StatusPill(strings.lowStockBadge, WarningContainer, WarningAmber)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "${formatCompactNum(item.currentStock)} $unitLabel",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    if (item.avgUnitCost > 0) {
                        Text(
                            "${formatInr(item.avgUnitCost)} / $unitLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { onQuickStep(-1.0) },
                        enabled = item.currentStock >= 1.0,
                        modifier = Modifier.testTag("stock_dec_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Remove 1 $unitLabel",
                            tint = if (item.currentStock >= 1.0) ExpenseRed else MaterialTheme.colorScheme.outline
                        )
                    }
                    IconButton(
                        onClick = { onQuickStep(1.0) },
                        modifier = Modifier.testTag("stock_inc_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add 1 $unitLabel",
                            tint = IncomeGreen
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onAdjust,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.SwapVert, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(strings.adjustStock)
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                    }
                    if (isOwner) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = ExpenseRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InventoryLogRow(log: InventoryLog, modifier: Modifier = Modifier) {
    val positive = log.typeEnum == InventoryLogType.IN || log.typeEnum == InventoryLogType.HARVEST
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(log.itemName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "${log.date} • ${log.reason.ifBlank { log.type }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusPill(
                label = "${if (positive) "+" else "-"}${formatCompactNum(log.quantity)}",
                containerColor = if (positive) IncomeContainer else ExpenseContainer,
                contentColor = if (positive) IncomeGreen else ExpenseRed
            )
        }
    }
}

@Composable
private fun PlotFormDialog(
    initial: CropPlot?,
    strings: FarmStrings,
    onDismiss: () -> Unit,
    onSave: (CropPlot) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var variety by remember { mutableStateOf(initial?.variety ?: "Nendran") }
    var area by remember { mutableStateOf(initial?.areaAcres?.let { formatCompactNum(it) } ?: "1") }
    var planted by remember { mutableStateOf(initial?.plantedDate?.ifBlank { todayIsoDate() } ?: todayIsoDate()) }
    var expected by remember { mutableStateOf(initial?.expectedHarvestDate ?: "") }
    var bunches by remember { mutableStateOf(initial?.bunchCount?.toString() ?: "0") }
    var stage by remember { mutableStateOf(initial?.stageEnum ?: PlotStage.PLANTING) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.addPlot else strings.edit) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(name, { name = it }, label = { Text(strings.plotName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(variety, { variety = it }, label = { Text(strings.bananaVariety) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(area, { area = it }, label = { Text(strings.areaAcres) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(bunches, { bunches = it }, label = { Text(strings.bunchCount) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                DatePickerField(
                    value = planted,
                    onValueChange = { planted = it },
                    label = strings.plantedDate,
                    strings = strings,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "plot_planted_date_input"
                )
                DatePickerField(
                    value = expected,
                    onValueChange = { expected = it },
                    label = strings.expectedHarvest,
                    strings = strings,
                    allowClear = true,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "plot_expected_date_input"
                )
                Text(strings.growthStage, style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PlotStage.entries.forEach { st ->
                        val lbl = when (st) {
                            PlotStage.PLANTING -> strings.stagePlanting
                            PlotStage.GROWING -> strings.stageGrowing
                            PlotStage.FLOWERING -> strings.stageFlowering
                            PlotStage.READY -> strings.stageReady
                            PlotStage.HARVESTED -> strings.stageHarvested
                        }
                        FilterChip(selected = stage == st, onClick = { stage = st }, label = { Text(lbl) })
                    }
                }
                OutlinedTextField(notes, { notes = it }, label = { Text(strings.notes) }, modifier = Modifier.fillMaxWidth())
                if (err != null) Text(err ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val areaVal = area.toDoubleOrNull()
                val bunchVal = bunches.toLongOrNull()
                if (name.isBlank() || variety.isBlank()) {
                    err = strings.requiredFieldError
                } else if (areaVal == null || areaVal < 0 || bunchVal == null || bunchVal < 0) {
                    err = strings.invalidNumberError
                } else {
                    onSave(
                        (initial ?: CropPlot()).copy(
                            name = name.trim(),
                            variety = variety.trim(),
                            areaAcres = areaVal,
                            plantedDate = planted.trim(),
                            expectedHarvestDate = expected.trim(),
                            bunchCount = bunchVal,
                            stage = stage.name,
                            notes = notes.trim()
                        )
                    )
                }
            }) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
private fun HarvestDialog(
    plot: CropPlot,
    items: List<InventoryItem>,
    strings: FarmStrings,
    onDismiss: () -> Unit,
    onSave: (InventoryItem?, Double, String, String) -> Unit
) {
    var qty by remember { mutableStateOf("10") }
    var date by remember { mutableStateOf(todayIsoDate()) }
    var reason by remember { mutableStateOf("") }
    var selectedItem by remember { mutableStateOf<InventoryItem?>(items.firstOrNull()) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.recordHarvest} • ${plot.name}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(qty, { qty = it }, label = { Text(strings.harvestQty) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                DatePickerField(
                    value = date,
                    onValueChange = { date = it },
                    label = strings.date,
                    strings = strings,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "harvest_date_input"
                )
                if (items.isNotEmpty()) {
                    Text(strings.linkInventoryItem, style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = selectedItem == null, onClick = { selectedItem = null }, label = { Text("+ New") })
                        items.forEach { it ->
                            FilterChip(selected = selectedItem?.id == it.id, onClick = { selectedItem = it }, label = { Text(it.name) })
                        }
                    }
                }
                OutlinedTextField(reason, { reason = it }, label = { Text(strings.reason) }, modifier = Modifier.fillMaxWidth())
                if (err != null) Text(err ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val q = qty.toDoubleOrNull()
                if (q == null || q <= 0) err = strings.invalidNumberError
                else onSave(selectedItem, q, date.trim(), reason.trim())
            }) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
private fun InventoryItemDialog(
    initial: InventoryItem?,
    defaultLowStockThreshold: Double,
    strings: FarmStrings,
    onDismiss: () -> Unit,
    onSave: (InventoryItem) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember { mutableStateOf(initial?.categoryEnum ?: InventoryCategory.HARVEST) }
    var unit by remember { mutableStateOf(initial?.unitEnum ?: InventoryUnit.BUNCHES) }
    var stock by remember { mutableStateOf(initial?.currentStock?.let { formatCompactNum(it) } ?: "0") }
    var lowAt by remember { mutableStateOf(initial?.lowStockThreshold?.let { formatCompactNum(it) } ?: formatCompactNum(defaultLowStockThreshold)) }
    var cost by remember { mutableStateOf(initial?.avgUnitCost?.let { formatCompactNum(it) } ?: "0") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.add else strings.edit) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(name, { name = it }, label = { Text(strings.itemName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(strings.itemCategory, style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = category == InventoryCategory.HARVEST, onClick = { category = InventoryCategory.HARVEST }, label = { Text(strings.catHarvest) })
                    FilterChip(selected = category == InventoryCategory.INPUT, onClick = { category = InventoryCategory.INPUT }, label = { Text(strings.catInput) })
                }
                Text(strings.unitLabel, style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    InventoryUnit.entries.forEach { u ->
                        val lbl = when (u) {
                            InventoryUnit.BUNCHES -> strings.unitBunches
                            InventoryUnit.KG -> strings.unitKg
                            InventoryUnit.BAGS -> strings.unitBags
                            InventoryUnit.LITERS -> strings.unitLiters
                            InventoryUnit.PIECES -> strings.unitPieces
                        }
                        FilterChip(selected = unit == u, onClick = { unit = u }, label = { Text(lbl) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(stock, { stock = it }, label = { Text(strings.currentStock) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(lowAt, { lowAt = it }, label = { Text(strings.lowStockAt) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(cost, { cost = it }, label = { Text(strings.avgUnitCost) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                if (err != null) Text(err ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val s = stock.toDoubleOrNull()
                val l = lowAt.toDoubleOrNull()
                val c = cost.toDoubleOrNull()
                if (name.isBlank()) err = strings.requiredFieldError
                else if (s == null || l == null || c == null || s < 0 || l < 0 || c < 0) err = strings.invalidNumberError
                else onSave(
                    (initial ?: InventoryItem()).copy(
                        name = name.trim(),
                        category = category.name,
                        unit = unit.name,
                        currentStock = s,
                        lowStockThreshold = l,
                        avgUnitCost = c
                    )
                )
            }) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
private fun AdjustStockDialog(
    item: InventoryItem,
    strings: FarmStrings,
    onDismiss: () -> Unit,
    onSave: (InventoryLogType, Double, Double, String, String) -> Unit
) {
    var type by remember { mutableStateOf(InventoryLogType.IN) }
    var qty by remember { mutableStateOf("1") }
    var unitPrice by remember { mutableStateOf(formatCompactNum(item.avgUnitCost)) }
    var date by remember { mutableStateOf(todayIsoDate()) }
    var reason by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.adjustStock} • ${item.name}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        InventoryLogType.IN to strings.stockIn,
                        InventoryLogType.OUT to strings.stockOut,
                        InventoryLogType.HARVEST to strings.logHarvest,
                        InventoryLogType.SPOILAGE to strings.spoilage
                    ).forEach { (t, lbl) ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(lbl) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(qty, { qty = it }, label = { Text(strings.quantity) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(unitPrice, { unitPrice = it }, label = { Text(strings.avgUnitCost) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                DatePickerField(
                    value = date,
                    onValueChange = { date = it },
                    label = strings.date,
                    strings = strings,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "adjust_stock_date_input"
                )
                OutlinedTextField(reason, { reason = it }, label = { Text(strings.reason) }, modifier = Modifier.fillMaxWidth())
                if (err != null) Text(err ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val q = qty.toDoubleOrNull()
                val p = unitPrice.toDoubleOrNull() ?: 0.0
                if (q == null || q <= 0 || p < 0) err = strings.invalidNumberError
                else onSave(type, q, p, date.trim(), reason.trim())
            }) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
