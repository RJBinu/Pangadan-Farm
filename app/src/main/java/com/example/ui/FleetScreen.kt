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
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import com.example.data.FarmRole
import com.example.data.FarmSettings
import com.example.data.FarmStrings
import com.example.data.FarmWorkspace
import com.example.data.FuelType
import com.example.data.Vehicle
import com.example.data.VehicleLog
import com.example.data.VehicleLogType
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer
import java.util.Locale

@Composable
fun FleetScreen(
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
    var editingVehicle by remember { mutableStateOf<Vehicle?>(null) }
    var showVehicleDialog by remember { mutableStateOf(false) }
    var logForVehicle by remember { mutableStateOf<Pair<Vehicle, VehicleLogType>?>(null) }
    var logFilter by remember { mutableStateOf<VehicleLogType?>(null) }
    var vehicleFilterId by remember { mutableStateOf<String?>(null) }
    var logSearch by remember { mutableStateOf("") }
    var logFromDate by remember { mutableStateOf("") }
    var logToDate by remember { mutableStateOf("") }
    var showLogDateFilter by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var lastFabSeen by remember { mutableStateOf(fabTrigger) }

    if (fabTrigger != lastFabSeen) {
        lastFabSeen = fabTrigger
        if (subTab == 0 || data.vehicles.isEmpty()) {
            editingVehicle = null
            showVehicleDialog = true
        } else {
            logForVehicle = data.vehicles.first() to VehicleLogType.FUEL
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = subTab) {
            Tab(selected = subTab == 0, onClick = { onSubTabChange(0) }, text = { Text(strings.tabVehicles) }, modifier = Modifier.testTag("fleet_tab_vehicles"))
            Tab(selected = subTab == 1, onClick = { onSubTabChange(1) }, text = { Text(strings.tabFleetLogs) }, modifier = Modifier.testTag("fleet_tab_logs"))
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
                if (data.vehicles.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = strings.emptyFleetTitle,
                            body = strings.emptyFleetBody,
                            actionLabel = strings.addVehicle,
                            onAction = {
                                editingVehicle = null
                                showVehicleDialog = true
                            },
                            modifier = Modifier.widthIn(max = 680.dp)
                        )
                    }
                } else {
                    items(data.vehicles, key = { it.id }) { vehicle ->
                        val mileage = remember(data.vehicleLogs, vehicle.id) {
                            computeFleetMileageKmPerLiter(data.vehicleLogs, vehicle.id)
                        }
                        VehicleCard(
                            vehicle = vehicle,
                            mileageKmPerL = mileage,
                            serviceAlertKm = settings.vehicleServiceAlertKm,
                            strings = strings,
                            isOwner = role == FarmRole.OWNER,
                            onLogFuel = { logForVehicle = vehicle to VehicleLogType.FUEL },
                            onLogService = { logForVehicle = vehicle to VehicleLogType.MAINTENANCE },
                            onLogRoute = { logForVehicle = vehicle to VehicleLogType.ROUTE },
                            onEdit = {
                                editingVehicle = vehicle
                                showVehicleDialog = true
                            },
                            onDelete = {
                                deleteTarget = Triple("vehicles", vehicle.id, "Deleted pickup '${vehicle.name}'")
                            },
                            modifier = Modifier.widthIn(max = 680.dp)
                        )
                    }
                }
            }
        } else {
            val filtered = remember(data.vehicleLogs, logFilter, vehicleFilterId, logSearch, logFromDate, logToDate) {
                val q = logSearch.trim().lowercase(Locale.US)
                data.vehicleLogs.filter { log ->
                    val typeOk = logFilter == null || log.typeEnum == logFilter
                    val vehOk = vehicleFilterId == null || log.vehicleId == vehicleFilterId
                    val fromOk = logFromDate.isBlank() || log.date >= logFromDate
                    val toOk = logToDate.isBlank() || log.date <= logToDate
                    val searchOk = q.isEmpty() ||
                        log.vehicleName.lowercase(Locale.US).contains(q) ||
                        log.driverName.lowercase(Locale.US).contains(q) ||
                        log.origin.lowercase(Locale.US).contains(q) ||
                        log.destination.lowercase(Locale.US).contains(q) ||
                        log.serviceTitle.lowercase(Locale.US).contains(q) ||
                        log.loadSummary.lowercase(Locale.US).contains(q) ||
                        log.notes.lowercase(Locale.US).contains(q)
                    typeOk && vehOk && fromOk && toOk && searchOk
                }
            }
            val hasFilters = logSearch.isNotBlank() || logFromDate.isNotBlank() || logToDate.isNotBlank() || vehicleFilterId != null
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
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
                                value = logSearch,
                                onValueChange = { logSearch = it },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = if (logSearch.isNotEmpty()) {
                                    {
                                        IconButton(onClick = { logSearch = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = strings.clearDateAction)
                                        }
                                    }
                                } else null,
                                label = { Text(strings.search) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("fleet_search_input")
                            )
                            FilledTonalButton(
                                onClick = { showLogDateFilter = !showLogDateFilter },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("fleet_date_filter_toggle")
                            ) {
                                Icon(Icons.Rounded.FilterList, contentDescription = strings.filterDateLabel, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (showLogDateFilter || logFromDate.isNotBlank() || logToDate.isNotBlank()) {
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
                                            selected = logFromDate.isBlank() && logToDate.isBlank(),
                                            onClick = { logFromDate = ""; logToDate = "" },
                                            label = { Text(strings.all) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        )
                                        FilterChip(
                                            selected = logFromDate == todayIsoDate() && logToDate == todayIsoDate(),
                                            onClick = { val t = todayIsoDate(); logFromDate = t; logToDate = t },
                                            label = { Text(strings.today) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        )
                                        FilterChip(
                                            selected = logFromDate == daysAgoIsoDate(6) && logToDate == todayIsoDate(),
                                            onClick = { logFromDate = daysAgoIsoDate(6); logToDate = todayIsoDate() },
                                            label = { Text(strings.dateRangeLast7Days) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        )
                                        FilterChip(
                                            selected = logFromDate == daysAgoIsoDate(29) && logToDate == todayIsoDate(),
                                            onClick = { logFromDate = daysAgoIsoDate(29); logToDate = todayIsoDate() },
                                            label = { Text(strings.dateRangeLast30Days) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        DatePickerField(
                                            value = logFromDate,
                                            onValueChange = { logFromDate = it },
                                            label = strings.fromDateLabel,
                                            strings = strings,
                                            allowClear = true,
                                            modifier = Modifier.weight(1f),
                                            testTag = "fleet_from_date"
                                        )
                                        DatePickerField(
                                            value = logToDate,
                                            onValueChange = { logToDate = it },
                                            label = strings.toDateLabel,
                                            strings = strings,
                                            allowClear = true,
                                            modifier = Modifier.weight(1f),
                                            testTag = "fleet_to_date"
                                        )
                                    }
                                }
                            }
                        }
                        if (hasFilters) {
                            val totalCost = remember(filtered) { filtered.sumOf { it.costAmount } }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${strings.matchedCountPrefix}: ${filtered.size} (${formatInr(totalCost)})",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(
                                    onClick = {
                                        logSearch = ""
                                        logFromDate = ""
                                        logToDate = ""
                                        vehicleFilterId = null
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
                        FilterChip(selected = logFilter == null, onClick = { logFilter = null }, label = { Text(strings.all) }, modifier = Modifier.minimumInteractiveComponentSize())
                        FilterChip(selected = logFilter == VehicleLogType.FUEL, onClick = { logFilter = VehicleLogType.FUEL }, label = { Text(strings.logTypeFuel) }, modifier = Modifier.minimumInteractiveComponentSize())
                        FilterChip(selected = logFilter == VehicleLogType.MAINTENANCE, onClick = { logFilter = VehicleLogType.MAINTENANCE }, label = { Text(strings.logTypeMaintenance) }, modifier = Modifier.minimumInteractiveComponentSize())
                        FilterChip(selected = logFilter == VehicleLogType.ROUTE, onClick = { logFilter = VehicleLogType.ROUTE }, label = { Text(strings.logTypeRoute) }, modifier = Modifier.minimumInteractiveComponentSize())
                    }
                }
                if (data.vehicles.size > 1) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = vehicleFilterId == null,
                                onClick = { vehicleFilterId = null },
                                label = { Text(strings.all) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                            data.vehicles.forEach { v ->
                                FilterChip(
                                    selected = vehicleFilterId == v.id,
                                    onClick = { vehicleFilterId = if (vehicleFilterId == v.id) null else v.id },
                                    label = { Text(v.name) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = strings.emptyLogsTitle,
                            body = strings.emptyLogsBody,
                            actionLabel = if (data.vehicles.isNotEmpty()) strings.logFuel else strings.addVehicle,
                            onAction = {
                                if (data.vehicles.isNotEmpty()) {
                                    logForVehicle = data.vehicles.first() to VehicleLogType.FUEL
                                } else {
                                    showVehicleDialog = true
                                }
                            },
                            modifier = Modifier.widthIn(max = 680.dp)
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { log ->
                        VehicleLogCard(
                            log = log,
                            strings = strings,
                            isOwner = role == FarmRole.OWNER,
                            onDelete = {
                                deleteTarget = Triple("vehicleLogs", log.id, "Deleted vehicle log (${log.vehicleName})")
                            },
                            modifier = Modifier.widthIn(max = 680.dp)
                        )
                    }
                }
            }
        }
    }

    if (showVehicleDialog) {
        VehicleFormDialog(
            initial = editingVehicle,
            strings = strings,
            onDismiss = { showVehicleDialog = false },
            onSave = { v ->
                viewModel.saveVehicle(farm, role, v, strings.savedSuccess)
                showVehicleDialog = false
            }
        )
    }

    logForVehicle?.let { (vehicle, initialType) ->
        VehicleLogFormDialog(
            vehicles = data.vehicles,
            initialVehicle = vehicle,
            initialType = initialType,
            strings = strings,
            onDismiss = { logForVehicle = null },
            onSave = { chosen, log, postExpense ->
                viewModel.saveVehicleLog(farm, role, chosen, log, postExpense, strings.savedSuccess)
                logForVehicle = null
            }
        )
    }

    deleteTarget?.let { (col, id, summary) ->
        ConfirmDeleteDialog(
            strings = strings,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                viewModel.deleteRecord(farm, col, id, "FLEET", summary, strings.deletedSuccess)
                deleteTarget = null
            }
        )
    }
}

@Composable
private fun VehicleCard(
    vehicle: Vehicle,
    mileageKmPerL: Double?,
    serviceAlertKm: Double,
    strings: FarmStrings,
    isOwner: Boolean,
    onLogFuel: () -> Unit,
    onLogService: () -> Unit,
    onLogRoute: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isServiceDue = vehicle.nextServiceKm > 0.0 && (vehicle.nextServiceKm - vehicle.odometerKm) <= serviceAlertKm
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                    Column {
                        Text(vehicle.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${vehicle.plateNumber} • ${vehicle.fuelType}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (isServiceDue) {
                    StatusPill(strings.serviceDueBadge, WarningContainer, WarningAmber)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${strings.odometerKm}: ${formatCompactNum(vehicle.odometerKm)} km", style = MaterialTheme.typography.bodyMedium)
                val mileText = if (mileageKmPerL != null) String.format(Locale.US, "%.1f km/L", mileageKmPerL) else "—"
                Text("${strings.fuelEfficiency}: $mileText", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
            }
            Text(
                "${strings.nextServiceKm}: ${formatCompactNum(vehicle.nextServiceKm)} km" +
                    if (vehicle.insuranceDueDate.isNotBlank()) " • Ins: ${vehicle.insuranceDueDate}" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilledTonalButton(onClick = onLogFuel, shape = RoundedCornerShape(10.dp), modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.LocalGasStation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(strings.logTypeFuel)
                }
                FilledTonalButton(onClick = onLogService, shape = RoundedCornerShape(10.dp), modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(strings.logTypeMaintenance)
                }
                FilledTonalButton(onClick = onLogRoute, shape = RoundedCornerShape(10.dp), modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Route, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(strings.logTypeRoute)
                }
                IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, contentDescription = strings.edit) }
                if (isOwner) IconButton(onClick = onDelete) { Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = ExpenseRed) }
            }
        }
    }
}

@Composable
private fun VehicleLogCard(
    log: VehicleLog,
    strings: FarmStrings,
    isOwner: Boolean,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badge = when (log.typeEnum) {
        VehicleLogType.FUEL -> strings.logTypeFuel
        VehicleLogType.MAINTENANCE -> strings.logTypeMaintenance
        VehicleLogType.ROUTE -> strings.logTypeRoute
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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(badge, InfoContainer, InfoBlue)
                    Text("${log.vehicleName} • ${log.date}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                val detail = when (log.typeEnum) {
                    VehicleLogType.FUEL -> "${formatCompactNum(log.fuelLiters)} L • Odo ${formatCompactNum(log.odometerKm)} km"
                    VehicleLogType.MAINTENANCE -> "${log.serviceTitle} • Odo ${formatCompactNum(log.odometerKm)} km"
                    VehicleLogType.ROUTE -> "${log.origin} → ${log.destination} (${formatCompactNum(log.distanceKm)} km) ${log.loadSummary}"
                }
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (log.costAmount > 0) {
                Text(formatInr(log.costAmount), style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold)
            }
            if (isOwner) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = ExpenseRed)
                }
            }
        }
    }
}

@Composable
private fun VehicleFormDialog(
    initial: Vehicle?,
    strings: FarmStrings,
    onDismiss: () -> Unit,
    onSave: (Vehicle) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var plate by remember { mutableStateOf(initial?.plateNumber ?: "") }
    var odo by remember { mutableStateOf(initial?.odometerKm?.let { formatCompactNum(it) } ?: "0") }
    var nextKm by remember { mutableStateOf(initial?.nextServiceKm?.let { formatCompactNum(it) } ?: "5000") }
    var insDue by remember { mutableStateOf(initial?.insuranceDueDate ?: "") }
    var fitDue by remember { mutableStateOf(initial?.fitnessDueDate ?: "") }
    var fuel by remember { mutableStateOf(initial?.fuelTypeEnum ?: FuelType.DIESEL) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.addVehicle else strings.edit) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text(strings.vehicleName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(plate, { plate = it }, label = { Text(strings.plateNumber) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(odo, { odo = it }, label = { Text(strings.odometerKm) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(nextKm, { nextKm = it }, label = { Text(strings.nextServiceKm) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FuelType.entries.forEach { ft ->
                        FilterChip(selected = fuel == ft, onClick = { fuel = ft }, label = { Text(ft.name) })
                    }
                }
                DatePickerField(
                    value = insDue,
                    onValueChange = { insDue = it },
                    label = strings.insuranceDue,
                    strings = strings,
                    allowClear = true,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "vehicle_ins_date_input"
                )
                DatePickerField(
                    value = fitDue,
                    onValueChange = { fitDue = it },
                    label = strings.fitnessDue,
                    strings = strings,
                    allowClear = true,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "vehicle_fit_date_input"
                )
                if (err != null) Text(err ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val oVal = odo.toDoubleOrNull()
                val nVal = nextKm.toDoubleOrNull()
                if (name.isBlank() || plate.isBlank()) err = strings.requiredFieldError
                else if (oVal == null || nVal == null || oVal < 0 || nVal < 0) err = strings.invalidNumberError
                else onSave(
                    (initial ?: Vehicle()).copy(
                        name = name.trim(),
                        plateNumber = plate.trim().uppercase(Locale.US),
                        odometerKm = oVal,
                        nextServiceKm = nVal,
                        insuranceDueDate = insDue.trim(),
                        fitnessDueDate = fitDue.trim(),
                        fuelType = fuel.name
                    )
                )
            }) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
private fun VehicleLogFormDialog(
    vehicles: List<Vehicle>,
    initialVehicle: Vehicle,
    initialType: VehicleLogType,
    strings: FarmStrings,
    onDismiss: () -> Unit,
    onSave: (Vehicle, VehicleLog, Boolean) -> Unit
) {
    var selected by remember { mutableStateOf(initialVehicle) }
    var type by remember { mutableStateOf(initialType) }
    var date by remember { mutableStateOf(todayIsoDate()) }
    var odo by remember { mutableStateOf(formatCompactNum(initialVehicle.odometerKm)) }
    var distance by remember { mutableStateOf("0") }
    var liters by remember { mutableStateOf("0") }
    var cost by remember { mutableStateOf("0") }
    var origin by remember { mutableStateOf("") }
    var destination by remember { mutableStateOf("") }
    var driver by remember { mutableStateOf("") }
    var load by remember { mutableStateOf("") }
    var serviceTitle by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var postExpense by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${selected.name} • ${strings.tabFleetLogs}") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (vehicles.size > 1) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        vehicles.forEach { v ->
                            FilterChip(selected = selected.id == v.id, onClick = { selected = v; odo = formatCompactNum(v.odometerKm) }, label = { Text(v.name) })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = type == VehicleLogType.FUEL, onClick = { type = VehicleLogType.FUEL }, label = { Text(strings.logTypeFuel) })
                    FilterChip(selected = type == VehicleLogType.MAINTENANCE, onClick = { type = VehicleLogType.MAINTENANCE }, label = { Text(strings.logTypeMaintenance) })
                    FilterChip(selected = type == VehicleLogType.ROUTE, onClick = { type = VehicleLogType.ROUTE }, label = { Text(strings.logTypeRoute) })
                }
                DatePickerField(
                    value = date,
                    onValueChange = { date = it },
                    label = strings.date,
                    strings = strings,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "fleet_log_date_input"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(odo, { odo = it }, label = { Text(strings.odometerKm) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(cost, { cost = it }, label = { Text(strings.costAmount) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                when (type) {
                    VehicleLogType.FUEL -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(liters, { liters = it }, label = { Text(strings.fuelLiters) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(distance, { distance = it }, label = { Text(strings.distanceKm) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        }
                    }
                    VehicleLogType.MAINTENANCE -> {
                        OutlinedTextField(serviceTitle, { serviceTitle = it }, label = { Text(strings.serviceTitle) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    VehicleLogType.ROUTE -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(origin, { origin = it }, label = { Text(strings.origin) }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(destination, { destination = it }, label = { Text(strings.destination) }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(distance, { distance = it }, label = { Text(strings.distanceKm) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(driver, { driver = it }, label = { Text(strings.driverName) }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(load, { load = it }, label = { Text(strings.loadSummary) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
                OutlinedTextField(notes, { notes = it }, label = { Text(strings.notes) }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = postExpense, onCheckedChange = { postExpense = it })
                    Text(strings.postToExpensesLabel, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    selected,
                    VehicleLog(
                        vehicleId = selected.id,
                        vehicleName = selected.name,
                        type = type.name,
                        date = date.trim(),
                        odometerKm = (odo.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                        distanceKm = (distance.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                        fuelLiters = (liters.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                        costAmount = (cost.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                        origin = origin.trim(),
                        destination = destination.trim(),
                        driverName = driver.trim(),
                        loadSummary = load.trim(),
                        serviceTitle = serviceTitle.trim(),
                        notes = notes.trim()
                    ),
                    postExpense
                )
            }) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
