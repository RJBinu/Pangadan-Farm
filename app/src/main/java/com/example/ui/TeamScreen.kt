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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreTime
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.FarmRole
import com.example.data.FarmSettings
import com.example.data.FarmStrings
import com.example.data.FarmWorkspace
import com.example.data.PayrollRun
import com.example.data.PayrollStatus
import com.example.data.Worker
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeContainer
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@Composable
fun TeamScreen(
    farm: FarmWorkspace,
    role: FarmRole,
    data: FarmSnapshotData,
    strings: FarmStrings,
    subTab: Int,
    onSubTabChange: (Int) -> Unit,
    fabTrigger: Int,
    viewModel: FarmViewModel,
    settings: FarmSettings = FarmSettings(),
    onSetWorkerOtRate: (String, Double) -> Unit = { _, _ -> },
    onOpenSettings: () -> Unit = {}
) {
    var search by remember { mutableStateOf("") }
    var attDate by remember { mutableStateOf(todayIsoDate()) }
    var editingWorker by remember { mutableStateOf<Worker?>(null) }
    var showWorkerDialog by remember { mutableStateOf(false) }
    var detailWorker by remember { mutableStateOf<Worker?>(null) }
    var attWorker by remember { mutableStateOf<Worker?>(null) }
    var attDialogDate by remember { mutableStateOf<String?>(null) }
    var attDialogExisting by remember { mutableStateOf<AttendanceRecord?>(null) }
    var showAdvanceDialog by remember { mutableStateOf(false) }
    var advanceTargetWorker by remember { mutableStateOf<Worker?>(null) }
    var advanceDefaultDate by remember { mutableStateOf(todayIsoDate()) }
    var showOvertimeDialog by remember { mutableStateOf(false) }
    var overtimeTargetWorker by remember { mutableStateOf<Worker?>(null) }
    var overtimeDefaultDate by remember { mutableStateOf(todayIsoDate()) }
    var showPayrollDialog by remember { mutableStateOf(false) }
    var deleteWorker by remember { mutableStateOf<Worker?>(null) }
    var lastFabSeen by remember { mutableStateOf(fabTrigger) }

    if (fabTrigger != lastFabSeen) {
        lastFabSeen = fabTrigger
        if (subTab == 2) showPayrollDialog = true
        else {
            editingWorker = null
            showWorkerDialog = true
        }
    }

    val filteredWorkers = remember(data.workers, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) data.workers
        else data.workers.filter { it.name.lowercase().contains(q) || it.roleTitle.lowercase().contains(q) }
    }
    val attMapForDate = remember(data.attendance, attDate) {
        data.attendance.filter { it.date == attDate }.associateBy { it.workerId }
    }
    val weeklyAdvances = remember(data.workers, data.attendance) {
        computeWeeklyAdvances(data.workers, data.attendance)
    }
    val weeklyAdvByWorker = remember(weeklyAdvances) {
        weeklyAdvances.associate { it.worker.id to it.totalAdvance }
    }
    val weeklyOtByWorker = remember(data.attendance) {
        computeWeeklyOvertimeHours(data.attendance)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = subTab) {
            Tab(selected = subTab == 0, onClick = { onSubTabChange(0) }, text = { Text(strings.tabWorkers) }, modifier = Modifier.testTag("team_tab_workers"))
            Tab(selected = subTab == 1, onClick = { onSubTabChange(1) }, text = { Text(strings.tabAttendance) }, modifier = Modifier.testTag("team_tab_attendance"))
            Tab(selected = subTab == 2, onClick = { onSubTabChange(2) }, text = { Text(strings.tabPayroll) }, modifier = Modifier.testTag("team_tab_payroll"))
        }

        when (subTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (data.workers.isNotEmpty()) {
                        item {
                            OutlinedTextField(
                                value = search,
                                onValueChange = { search = it },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                label = { Text("${strings.search} (${data.workers.size})") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 680.dp)
                            )
                        }
                    }
                    if (filteredWorkers.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = strings.emptyWorkersTitle,
                                body = strings.emptyWorkersBody,
                                actionLabel = strings.addWorker,
                                onAction = {
                                    editingWorker = null
                                    showWorkerDialog = true
                                },
                                modifier = Modifier.widthIn(max = 680.dp)
                            )
                        }
                    } else {
                        items(filteredWorkers, key = { it.id }) { worker ->
                            WorkerCard(
                                worker = worker,
                                weeklyAdvance = weeklyAdvByWorker[worker.id] ?: 0.0,
                                weeklyOtHours = weeklyOtByWorker[worker.id] ?: 0.0,
                                strings = strings,
                                isOwner = role == FarmRole.OWNER,
                                onOpenDetail = { detailWorker = worker },
                                onAddOvertime = {
                                    overtimeTargetWorker = worker
                                    overtimeDefaultDate = todayIsoDate()
                                    showOvertimeDialog = true
                                },
                                onPayAdvance = {
                                    advanceTargetWorker = worker
                                    advanceDefaultDate = todayIsoDate()
                                    showAdvanceDialog = true
                                },
                                onEdit = {
                                    editingWorker = worker
                                    showWorkerDialog = true
                                },
                                onDelete = { deleteWorker = worker },
                                modifier = Modifier.widthIn(max = 680.dp)
                            )
                        }
                    }
                }
            }

            1 -> {
                val activeWorkers = remember(data.workers) { data.workers.filter { it.active } }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item {
                        val presentCnt = activeWorkers.count { attMapForDate[it.id]?.statusEnum == AttendanceStatus.PRESENT }
                        val halfCnt = activeWorkers.count { attMapForDate[it.id]?.statusEnum == AttendanceStatus.HALF_DAY }
                        val absentCnt = activeWorkers.count { attMapForDate[it.id]?.statusEnum == AttendanceStatus.ABSENT }
                        val leaveCnt = activeWorkers.count { attMapForDate[it.id]?.statusEnum == AttendanceStatus.LEAVE }
                        val unmarkedCnt = activeWorkers.count { attMapForDate[it.id] == null }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = { attDate = shiftIsoDate(attDate, -1) },
                                        modifier = Modifier.testTag("attendance_prev_day")
                                    ) {
                                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous day")
                                    }
                                    DatePickerField(
                                        value = attDate,
                                        onValueChange = { attDate = it },
                                        label = strings.date,
                                        strings = strings,
                                        modifier = Modifier.weight(1f),
                                        testTag = "attendance_date_input"
                                    )
                                    IconButton(
                                        onClick = { attDate = shiftIsoDate(attDate, 1) },
                                        modifier = Modifier.testTag("attendance_next_day")
                                    ) {
                                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next day")
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        StatusPill("${strings.present}: $presentCnt", IncomeContainer, IncomeGreen)
                                        if (halfCnt > 0) StatusPill("${strings.halfDay}: $halfCnt", InfoContainer, InfoBlue)
                                        if (absentCnt > 0) StatusPill("${strings.absent}: $absentCnt", ExpenseContainer, ExpenseRed)
                                        if (leaveCnt > 0) StatusPill("${strings.onLeave}: $leaveCnt", WarningContainer, WarningAmber)
                                        if (unmarkedCnt > 0) StatusPill("${strings.unmarkedLabel}: $unmarkedCnt", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                FilledTonalButton(
                                    onClick = {
                                        viewModel.markAllPresent(farm, role, activeWorkers, attMapForDate, attDate, strings.savedSuccess)
                                    },
                                    enabled = activeWorkers.isNotEmpty(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("mark_all_present_button")
                                ) {
                                    Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(strings.markAllPresent, maxLines = 1)
                                }
                            }
                        }
                    }
                    if (activeWorkers.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = strings.emptyWorkersTitle,
                                body = strings.emptyWorkersBody,
                                actionLabel = strings.addWorker,
                                onAction = {
                                    editingWorker = null
                                    showWorkerDialog = true
                                },
                                modifier = Modifier.widthIn(max = 680.dp)
                            )
                        }
                    } else {
                        items(activeWorkers, key = { it.id }) { worker ->
                            AttendanceWorkerRow(
                                worker = worker,
                                record = attMapForDate[worker.id],
                                strings = strings,
                                onQuickStatus = { status ->
                                    val ex = attMapForDate[worker.id]
                                    viewModel.upsertAttendance(
                                        farm, role, worker, attDate, status,
                                        ex?.task ?: "", ex?.overtimeHours ?: 0.0, ex?.advancePaid ?: 0.0,
                                        ex, strings.savedSuccess
                                    )
                                },
                                onEditDetails = {
                                    attWorker = worker
                                    attDialogDate = attDate
                                    attDialogExisting = attMapForDate[worker.id]
                                },
                                onOpenDetail = { detailWorker = worker },
                                onAddOvertime = {
                                    overtimeTargetWorker = worker
                                    overtimeDefaultDate = attDate
                                    showOvertimeDialog = true
                                },
                                onPayAdvance = {
                                    advanceTargetWorker = worker
                                    advanceDefaultDate = attDate
                                    showAdvanceDialog = true
                                },
                                modifier = Modifier.widthIn(max = 680.dp)
                            )
                        }
                    }
                }
            }

            2 -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showPayrollDialog = true },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("create_payroll_button")
                            ) {
                                Text(strings.createPayrollRun, maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = {
                                    advanceTargetWorker = null
                                    advanceDefaultDate = todayIsoDate()
                                    showAdvanceDialog = true
                                },
                                enabled = data.workers.isNotEmpty(),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("pay_advance_button")
                            ) {
                                Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(strings.recordAdvance, maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = {
                                    overtimeTargetWorker = null
                                    overtimeDefaultDate = todayIsoDate()
                                    showOvertimeDialog = true
                                },
                                enabled = data.workers.isNotEmpty(),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("add_overtime_button")
                            ) {
                                Icon(Icons.Rounded.MoreTime, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(strings.overtimeDialogTitle, maxLines = 1)
                            }
                        }
                    }
                    item {
                        Card(
                            onClick = onOpenSettings,
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = InfoContainer),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .testTag("payroll_ot_settings_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val rateDesc = if (settings.overtimeHourlyRate > 0.0) {
                                    "${strings.effectiveOtRateLabel}: ${formatInr(settings.overtimeHourlyRate)}/hr (${strings.customRateTag}) • ${formatCompactNum(settings.workHoursPerDay)}h"
                                } else {
                                    "${strings.effectiveOtRateLabel}: ${strings.autoRateTag} (÷ ${formatCompactNum(settings.workHoursPerDay)}h)"
                                }
                                Text(
                                    text = rateDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InfoBlue,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Rounded.Settings, contentDescription = strings.openSettingsLabel, tint = InfoBlue, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    if (weeklyAdvances.isNotEmpty()) {
                        item {
                            WeeklyAdvancesSummaryCard(
                                advances = weeklyAdvances,
                                strings = strings,
                                modifier = Modifier.widthIn(max = 680.dp)
                            )
                        }
                    }
                    if (data.payrollRuns.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = strings.emptyPayrollTitle,
                                body = strings.emptyPayrollBody,
                                modifier = Modifier.widthIn(max = 680.dp)
                            )
                        }
                    } else {
                        items(data.payrollRuns, key = { it.id }) { run ->
                            PayrollRunCard(
                                farmName = farm.name,
                                run = run,
                                strings = strings,
                                isOwner = role == FarmRole.OWNER,
                                onApprove = {
                                    viewModel.approvePayroll(farm, run, todayIsoDate(), strings.savedSuccess)
                                },
                                modifier = Modifier.widthIn(max = 680.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showWorkerDialog) {
        WorkerFormDialog(
            initial = editingWorker,
            settings = settings,
            strings = strings,
            onDismiss = { showWorkerDialog = false },
            onSave = { w, customOtRate ->
                viewModel.saveWorker(farm, role, w, strings.savedSuccess)
                if (w.id.isNotBlank() && customOtRate != null) {
                    onSetWorkerOtRate(w.id, customOtRate)
                }
                showWorkerDialog = false
            }
        )
    }

    detailWorker?.let { w ->
        val freshWorker = data.workers.firstOrNull { it.id == w.id } ?: w
        WorkerDetailSheet(
            worker = freshWorker,
            allAttendance = data.attendance,
            settings = settings,
            strings = strings,
            onDismiss = { detailWorker = null },
            onAddOvertime = {
                detailWorker = null
                overtimeTargetWorker = freshWorker
                overtimeDefaultDate = todayIsoDate()
                showOvertimeDialog = true
            },
            onPayAdvance = {
                detailWorker = null
                advanceTargetWorker = freshWorker
                advanceDefaultDate = todayIsoDate()
                showAdvanceDialog = true
            },
            onEditWorker = {
                detailWorker = null
                editingWorker = freshWorker
                showWorkerDialog = true
            },
            onEditAttendance = { rec ->
                detailWorker = null
                attWorker = freshWorker
                attDialogDate = rec.date
                attDialogExisting = rec
            }
        )
    }

    attWorker?.let { w ->
        val targetDate = attDialogDate ?: attDate
        val targetExisting = attDialogExisting ?: attMapForDate[w.id]
        AttendanceDetailDialog(
            worker = w,
            existing = targetExisting,
            date = targetDate,
            strings = strings,
            onDismiss = {
                attWorker = null
                attDialogDate = null
                attDialogExisting = null
            },
            onSave = { status, task, ot, adv ->
                viewModel.upsertAttendance(farm, role, w, targetDate, status, task, ot, adv, targetExisting, strings.savedSuccess)
                attWorker = null
                attDialogDate = null
                attDialogExisting = null
            }
        )
    }

    if (showAdvanceDialog) {
        RecordAdvanceDialog(
            initialWorker = advanceTargetWorker,
            workers = data.workers,
            attendance = data.attendance,
            settings = settings,
            initialDate = advanceDefaultDate,
            strings = strings,
            onDismiss = { showAdvanceDialog = false },
            onSave = { w, date, status, task, ot, newAdvTotal, existing ->
                viewModel.upsertAttendance(
                    farm, role, w, date, status, task, ot, newAdvTotal, existing, strings.savedSuccess
                )
                showAdvanceDialog = false
            }
        )
    }

    if (showOvertimeDialog) {
        RecordOvertimeDialog(
            initialWorker = overtimeTargetWorker,
            workers = data.workers,
            attendance = data.attendance,
            settings = settings,
            initialDate = overtimeDefaultDate,
            strings = strings,
            onDismiss = { showOvertimeDialog = false },
            onSave = { w, date, status, task, newOtTotal, adv, existing, customRate ->
                viewModel.upsertAttendance(
                    farm, role, w, date, status, task, newOtTotal, adv, existing, strings.savedSuccess
                )
                if (customRate != null) {
                    onSetWorkerOtRate(w.id, customRate)
                }
                showOvertimeDialog = false
            }
        )
    }

    if (showPayrollDialog) {
        CreatePayrollDialog(
            workers = data.workers,
            attendance = data.attendance,
            settings = settings,
            strings = strings,
            onDismiss = { showPayrollDialog = false },
            onSave = { run ->
                viewModel.createPayrollRun(farm, role, run, strings.savedSuccess)
                showPayrollDialog = false
            }
        )
    }

    deleteWorker?.let { w ->
        ConfirmDeleteDialog(
            strings = strings,
            onDismiss = { deleteWorker = null },
            onConfirm = {
                viewModel.deleteRecord(farm, "workers", w.id, "WORKERS", "Deleted worker '${w.name}'", strings.deletedSuccess)
                deleteWorker = null
            }
        )
    }
}

@Composable
private fun WorkerCard(
    worker: Worker,
    weeklyAdvance: Double,
    weeklyOtHours: Double,
    strings: FarmStrings,
    isOwner: Boolean,
    onOpenDetail: () -> Unit,
    onAddOvertime: () -> Unit,
    onPayAdvance: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onOpenDetail,
        modifier = modifier
            .fillMaxWidth()
            .testTag("worker_card_${worker.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = if (worker.active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(32.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(worker.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${worker.roleTitle}${if (worker.phone.isNotBlank()) " • ${worker.phone}" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "${formatInr(worker.dailyWage)} / day",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (weeklyOtHours > 0.0) {
                            StatusPill(
                                label = "+${formatCompactNum(weeklyOtHours)}h OT",
                                containerColor = InfoContainer,
                                contentColor = InfoBlue
                            )
                        }
                        if (weeklyAdvance > 0.0) {
                            StatusPill(
                                label = "${strings.advanceShortBadge} ${formatInr(weeklyAdvance)}",
                                containerColor = WarningContainer,
                                contentColor = WarningAmber
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(
                    onClick = onAddOvertime,
                    modifier = Modifier.testTag("worker_ot_${worker.id}")
                ) {
                    Icon(
                        Icons.Rounded.MoreTime,
                        contentDescription = strings.addOvertimeAction,
                        tint = InfoBlue
                    )
                }
                IconButton(
                    onClick = onPayAdvance,
                    modifier = Modifier.testTag("worker_advance_${worker.id}")
                ) {
                    Icon(
                        Icons.Rounded.Payments,
                        contentDescription = strings.recordAdvance,
                        tint = WarningAmber
                    )
                }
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

@Composable
private fun AttendanceWorkerRow(
    worker: Worker,
    record: AttendanceRecord?,
    strings: FarmStrings,
    onQuickStatus: (AttendanceStatus) -> Unit,
    onEditDetails: () -> Unit,
    onOpenDetail: () -> Unit,
    onAddOvertime: () -> Unit,
    onPayAdvance: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentStatus = record?.statusEnum
    Card(
        onClick = onOpenDetail,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(worker.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val sub = buildString {
                        append(formatInr(worker.dailyWage))
                        if (!record?.task.isNullOrBlank()) append(" • ${record?.task}")
                    }
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if ((record?.overtimeHours ?: 0.0) > 0 || (record?.advancePaid ?: 0.0) > 0) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if ((record?.overtimeHours ?: 0.0) > 0) {
                                StatusPill(
                                    label = "+${formatCompactNum(record!!.overtimeHours)}h OT",
                                    containerColor = InfoContainer,
                                    contentColor = InfoBlue
                                )
                            }
                            if ((record?.advancePaid ?: 0.0) > 0) {
                                StatusPill(
                                    label = "${strings.advanceShortBadge} ${formatInr(record!!.advancePaid)}",
                                    containerColor = WarningContainer,
                                    contentColor = WarningAmber
                                )
                            }
                        }
                    }
                }
                Row {
                    IconButton(
                        onClick = onAddOvertime,
                        modifier = Modifier.testTag("att_ot_${worker.id}")
                    ) {
                        Icon(Icons.Rounded.MoreTime, contentDescription = strings.addOvertimeAction, tint = InfoBlue)
                    }
                    IconButton(
                        onClick = onPayAdvance,
                        modifier = Modifier.testTag("att_advance_${worker.id}")
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = strings.recordAdvance, tint = WarningAmber)
                    }
                    IconButton(onClick = onEditDetails) {
                        Icon(Icons.Rounded.Edit, contentDescription = strings.dailyTask)
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    AttendanceStatus.PRESENT to strings.present,
                    AttendanceStatus.HALF_DAY to strings.halfDay,
                    AttendanceStatus.ABSENT to strings.absent,
                    AttendanceStatus.LEAVE to strings.onLeave
                ).forEach { (st, lbl) ->
                    FilterChip(
                        selected = currentStatus == st,
                        onClick = { onQuickStatus(st) },
                        label = { Text(lbl) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun PayrollRunCard(
    farmName: String,
    run: PayrollRun,
    strings: FarmStrings,
    isOwner: Boolean,
    onApprove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val approved = run.statusEnum == PayrollStatus.APPROVED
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
                    Text(run.periodLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${run.startDate} → ${run.endDate} • ${run.workerCount} ${strings.tabWorkers}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    label = if (approved) strings.statusApproved else strings.statusDraft,
                    containerColor = if (approved) IncomeContainer else WarningContainer,
                    contentColor = if (approved) IncomeGreen else WarningAmber
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${strings.grossWages}: ${formatInr(run.totalGross)}", style = MaterialTheme.typography.bodySmall)
                Text("${strings.overtimeTotal}: +${formatInr(run.totalOvertime)}", style = MaterialTheme.typography.bodySmall)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${strings.advancesTotal}: -${formatInr(run.totalAdvances)}", style = MaterialTheme.typography.bodySmall, color = ExpenseRed)
                Text(
                    "${strings.netPayable}: ${formatInr(run.totalNet)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            if (run.breakdownLines.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    run.breakdownLines.take(12).forEach { line ->
                        Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (!approved) {
                if (isOwner) {
                    Button(
                        onClick = onApprove,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("approve_payroll_button")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(strings.approveAndPost)
                    }
                } else {
                    Text(
                        strings.ownerOnlyNotice,
                        style = MaterialTheme.typography.labelSmall,
                        color = InfoBlue
                    )
                }
            }
            ShareReportActionsRow(
                strings = strings,
                onSharePdf = { sharePayrollPdf(context, farmName, run, strings) },
                onShareWhatsApp = {
                    shareTextToWhatsAppOrChooser(
                        context = context,
                        text = buildPayrollShareText(farmName, run, strings),
                        chooserTitle = strings.shareReportTitle,
                        fallbackError = strings.shareFailedMsg
                    )
                },
                pdfTestTag = "payroll_share_pdf_${run.id}",
                whatsappTestTag = "payroll_share_whatsapp_${run.id}"
            )
        }
    }
}

@Composable
private fun WorkerFormDialog(
    initial: Worker?,
    settings: FarmSettings,
    strings: FarmStrings,
    onDismiss: () -> Unit,
    onSave: (Worker, Double?) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var roleTitle by remember { mutableStateOf(initial?.roleTitle ?: "Field Worker") }
    var wage by remember {
        mutableStateOf(
            initial?.dailyWage?.let { formatCompactNum(it) }
                ?: formatCompactNum(settings.defaultDailyWage)
        )
    }
    var customOtRate by remember {
        val existingRate = initial?.id?.let { settings.workerOtRates[it] } ?: 0.0
        mutableStateOf(if (existingRate > 0.0) formatCompactNum(existingRate) else "")
    }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.addWorker else strings.edit) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(name, { name = it }, label = { Text(strings.workerName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(roleTitle, { roleTitle = it }, label = { Text(strings.roleSpecialty) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(phone, { phone = it }, label = { Text(strings.phone) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(wage, { wage = it }, label = { Text(strings.dailyWage) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                if (initial != null) {
                    OutlinedTextField(
                        value = customOtRate,
                        onValueChange = { customOtRate = it },
                        label = { Text(strings.overtimeWageLabel) },
                        placeholder = { Text(strings.workerOtRateHint) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.activeWorker)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                if (err != null) Text(err ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                val wVal = wage.toDoubleOrNull()
                val otVal = if (customOtRate.isBlank()) 0.0 else customOtRate.toDoubleOrNull()
                if (name.isBlank() || roleTitle.isBlank()) err = strings.requiredFieldError
                else if (wVal == null || wVal < 0 || (otVal != null && otVal < 0)) err = strings.invalidNumberError
                else onSave(
                    (initial ?: Worker()).copy(name = name.trim(), phone = phone.trim(), roleTitle = roleTitle.trim(), dailyWage = wVal, active = active),
                    if (initial != null) otVal else null
                )
            }) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
private fun AttendanceDetailDialog(
    worker: Worker,
    existing: AttendanceRecord?,
    date: String,
    strings: FarmStrings,
    onDismiss: () -> Unit,
    onSave: (AttendanceStatus, String, Double, Double) -> Unit
) {
    var status by remember { mutableStateOf(existing?.statusEnum ?: AttendanceStatus.PRESENT) }
    var task by remember { mutableStateOf(existing?.task ?: "") }
    var ot by remember { mutableStateOf(existing?.overtimeHours?.let { formatCompactNum(it) } ?: "0") }
    var adv by remember { mutableStateOf(existing?.advancePaid?.let { formatCompactNum(it) } ?: "0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${worker.name} • $date") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        AttendanceStatus.PRESENT to strings.present,
                        AttendanceStatus.HALF_DAY to strings.halfDay,
                        AttendanceStatus.ABSENT to strings.absent,
                        AttendanceStatus.LEAVE to strings.onLeave
                    ).forEach { (st, lbl) ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(lbl) })
                    }
                }
                OutlinedTextField(task, { task = it }, label = { Text(strings.dailyTask) }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(ot, { ot = it }, label = { Text(strings.overtimeHours) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(adv, { adv = it }, label = { Text(strings.advancePaid) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    status,
                    task.trim(),
                    (ot.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                    (adv.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                )
            }) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
private fun CreatePayrollDialog(
    workers: List<Worker>,
    attendance: List<AttendanceRecord>,
    settings: FarmSettings,
    strings: FarmStrings,
    onDismiss: () -> Unit,
    onSave: (PayrollRun) -> Unit
) {
    var start by remember { mutableStateOf(daysAgoIsoDate(6)) }
    var end by remember { mutableStateOf(todayIsoDate()) }
    var label by remember { mutableStateOf("Week ${daysAgoIsoDate(6)} – ${todayIsoDate()}") }
    val calc = remember(workers, attendance, start, end, settings) {
        calculatePayroll(workers, attendance, start, end, settings)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.createPayrollRun) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(label, { label = it }, label = { Text(strings.periodLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DatePickerField(
                        value = start,
                        onValueChange = { start = it },
                        label = strings.startDate,
                        strings = strings,
                        modifier = Modifier.weight(1f),
                        testTag = "payroll_start_date_input"
                    )
                    DatePickerField(
                        value = end,
                        onValueChange = { end = it },
                        label = strings.endDate,
                        strings = strings,
                        modifier = Modifier.weight(1f),
                        testTag = "payroll_end_date_input"
                    )
                }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${strings.tabWorkers}: ${calc.workerCount}", style = MaterialTheme.typography.labelLarge)
                        Text("${strings.grossWages}: ${formatInr(calc.totalGross)}", style = MaterialTheme.typography.bodySmall)
                        Text("${strings.overtimeTotal}: +${formatInr(calc.totalOvertime)}", style = MaterialTheme.typography.bodySmall)
                        Text("${strings.advancesTotal}: -${formatInr(calc.totalAdvances)}", style = MaterialTheme.typography.bodySmall, color = ExpenseRed)
                        Text("${strings.netPayable}: ${formatInr(calc.totalNet)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
                if (calc.breakdownLines.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(strings.payrollBreakdown, style = MaterialTheme.typography.labelLarge)
                        calc.breakdownLines.take(15).forEach { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        PayrollRun(
                            periodLabel = label.trim().ifBlank { "$start to $end" },
                            startDate = start.trim(),
                            endDate = end.trim(),
                            totalGross = calc.totalGross,
                            totalOvertime = calc.totalOvertime,
                            totalAdvances = calc.totalAdvances,
                            totalNet = calc.totalNet,
                            workerCount = calc.workerCount.toLong(),
                            status = PayrollStatus.DRAFT.name,
                            breakdownLines = calc.breakdownLines
                        )
                    )
                },
                enabled = calc.workerCount > 0
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
