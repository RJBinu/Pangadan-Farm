package com.example.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreTime
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.FarmSettings
import com.example.data.FarmStrings
import com.example.data.ReportPeriod
import com.example.data.Worker
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeContainer
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerDetailSheet(
    worker: Worker,
    allAttendance: List<AttendanceRecord>,
    settings: FarmSettings,
    strings: FarmStrings,
    onDismiss: () -> Unit,
    onAddOvertime: () -> Unit,
    onPayAdvance: () -> Unit,
    onEditWorker: () -> Unit,
    onEditAttendance: (AttendanceRecord) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var period by remember { mutableStateOf(AuditPeriod.MONTHLY) }

    val workerRecords = remember(allAttendance, worker.id, period) {
        allAttendance
            .filter { it.workerId == worker.id }
            .filter { rec ->
                when (period) {
                    AuditPeriod.WEEKLY -> isDateInPeriod(rec.date, ReportPeriod.WEEKLY)
                    AuditPeriod.MONTHLY -> isDateInPeriod(rec.date, ReportPeriod.MONTHLY)
                    AuditPeriod.YEARLY -> isDateInPeriod(rec.date, ReportPeriod.YEARLY)
                    AuditPeriod.ALL -> true
                }
            }
            .sortedByDescending { it.date }
    }

    val summary = remember(worker, workerRecords, settings) {
        buildWorkerAuditRow(worker, workerRecords, settings)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("worker_detail_sheet")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = worker.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(
                                label = if (worker.active) strings.activeStatusBadge else strings.inactiveStatusBadge,
                                containerColor = if (worker.active) IncomeContainer else ExpenseContainer,
                                contentColor = if (worker.active) IncomeGreen else ExpenseRed
                            )
                        }
                        Text(
                            text = "${worker.roleTitle} • ${formatInr(worker.dailyWage)}/day • OT ${formatInr(summary.effectiveOtRate)}/hr",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (worker.phone.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Phone,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = worker.phone,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Quick actions
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onAddOvertime,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sheet_add_ot_button")
                    ) {
                        Icon(Icons.Rounded.MoreTime, contentDescription = null, modifier = Modifier.size(18.dp), tint = InfoBlue)
                        Spacer(Modifier.size(6.dp))
                        Text(strings.addOvertimeAction, maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onPayAdvance,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sheet_pay_advance_button")
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp), tint = WarningAmber)
                        Spacer(Modifier.size(6.dp))
                        Text(strings.recordAdvance, maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onEditWorker,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sheet_edit_worker_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(strings.edit, maxLines = 1)
                    }
                }
            }

            // Period filter
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        AuditPeriod.WEEKLY to strings.periodWeekly,
                        AuditPeriod.MONTHLY to strings.periodMonthly,
                        AuditPeriod.ALL to strings.allTimeLabel
                    ).forEach { (p, label) ->
                        FilterChip(
                            selected = period == p,
                            onClick = { period = p },
                            label = { Text(label) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }

            // Summary metrics card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MiniStatTile(strings.auditDaysWorked, formatCompactNum(summary.effectiveDaysWorked), IncomeGreen, Modifier.weight(1f))
                            MiniStatTile(strings.auditLeavesLabel, "${summary.leaveDays}", WarningAmber, Modifier.weight(1f))
                            MiniStatTile(strings.auditAbsentLabel, "${summary.absentDays}", ExpenseRed, Modifier.weight(1f))
                            MiniStatTile("OT", "${formatCompactNum(summary.overtimeHours)}h", InfoBlue, Modifier.weight(1f))
                        }
                        HorizontalDivider()
                        SheetMoneyRow(strings.auditBaseSalary, formatInr(summary.baseSalary), MaterialTheme.colorScheme.onSurface)
                        SheetMoneyRow(strings.otPayPreviewLabel, "+${formatInr(summary.overtimePay)}", InfoBlue)
                        SheetMoneyRow(strings.advancesTotal, "-${formatInr(summary.advancesPaid)}", ExpenseRed)
                        HorizontalDivider()
                        SheetMoneyRow(strings.netPayable, formatInr(summary.netSalary), MaterialTheme.colorScheme.primary, bold = true)
                    }
                }
            }

            item {
                Text(
                    text = "${strings.attendanceHistoryTitle} (${workerRecords.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (workerRecords.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.noAttendanceHistory,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(workerRecords, key = { it.id }) { rec ->
                    val (bg, fg, statusLabel) = when (rec.statusEnum) {
                        AttendanceStatus.PRESENT -> Triple(IncomeContainer, IncomeGreen, strings.present)
                        AttendanceStatus.HALF_DAY -> Triple(InfoContainer, InfoBlue, strings.halfDay)
                        AttendanceStatus.ABSENT -> Triple(ExpenseContainer, ExpenseRed, strings.absent)
                        AttendanceStatus.LEAVE -> Triple(WarningContainer, WarningAmber, strings.onLeave)
                    }
                    Card(
                        onClick = { onEditAttendance(rec) },
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(rec.date, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    StatusPill(statusLabel, bg, fg)
                                }
                                if (rec.task.isNotBlank()) {
                                    Text(
                                        text = rec.task,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (rec.overtimeHours > 0.0) {
                                        Text(
                                            text = "+${formatCompactNum(rec.overtimeHours)}h OT",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InfoBlue,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (rec.advancePaid > 0.0) {
                                        Text(
                                            text = "${strings.advanceShortBadge} ${formatInr(rec.advancePaid)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarningAmber,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = strings.edit,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SheetMoneyRow(
    label: String,
    value: String,
    color: Color,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            style = (if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall)
                .copy(fontFeatureSettings = "tnum"),
            color = color,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}
