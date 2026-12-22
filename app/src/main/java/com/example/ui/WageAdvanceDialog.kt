package com.example.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.FarmSettings
import com.example.data.FarmStrings
import com.example.data.Worker
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer
import kotlin.math.max

data class WeeklyWorkerAdvance(
    val worker: Worker,
    val totalAdvance: Double,
    val latestDate: String
)

fun computeWeeklyAdvances(
    workers: List<Worker>,
    attendance: List<AttendanceRecord>,
    startDate: String = daysAgoIsoDate(6),
    endDate: String = todayIsoDate()
): List<WeeklyWorkerAdvance> {
    val workerById = workers.associateBy { it.id }
    return attendance
        .filter { it.advancePaid > 0.0 && isDateInRange(it.date, startDate, endDate) }
        .groupBy { it.workerId }
        .mapNotNull { (workerId, recs) ->
            val w = workerById[workerId] ?: return@mapNotNull null
            WeeklyWorkerAdvance(
                worker = w,
                totalAdvance = recs.sumOf { it.advancePaid },
                latestDate = recs.maxOfOrNull { it.date } ?: ""
            )
        }
        .sortedByDescending { it.totalAdvance }
}

@Composable
fun WeeklyAdvancesSummaryCard(
    advances: List<WeeklyWorkerAdvance>,
    strings: FarmStrings,
    modifier: Modifier = Modifier
) {
    val total = remember(advances) { advances.sumOf { it.totalAdvance } }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = WarningContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = strings.weeklyAdvancesTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = WarningAmber
                    )
                }
                Text(
                    text = "-${formatInr(total)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = ExpenseRed
                )
            }
            HorizontalDivider(color = WarningAmber.copy(alpha = 0.25f))
            advances.take(10).forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${item.worker.name} (${item.latestDate})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "-${formatInr(item.totalAdvance)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = ExpenseRed
                    )
                }
            }
        }
    }
}

@Composable
fun RecordAdvanceDialog(
    initialWorker: Worker?,
    workers: List<Worker>,
    attendance: List<AttendanceRecord>,
    settings: FarmSettings = FarmSettings(),
    initialDate: String,
    strings: FarmStrings,
    onDismiss: () -> Unit,
    onSave: (
        worker: Worker,
        date: String,
        status: AttendanceStatus,
        task: String,
        overtimeHours: Double,
        newAdvanceTotal: Double,
        existing: AttendanceRecord?
    ) -> Unit
) {
    val selectableWorkers = remember(workers, initialWorker) {
        val active = workers.filter { it.active }
        when {
            initialWorker != null && active.none { it.id == initialWorker.id } -> listOf(initialWorker) + active
            active.isNotEmpty() -> active
            else -> workers
        }
    }
    var selectedWorker by remember(initialWorker, selectableWorkers) {
        mutableStateOf(initialWorker ?: selectableWorkers.firstOrNull())
    }
    var date by remember(initialDate) { mutableStateOf(initialDate) }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var addMode by remember { mutableStateOf(true) }
    var newDayStatus by remember { mutableStateOf(AttendanceStatus.LEAVE) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val cleanDate = date.trim()
    val existing = remember(attendance, selectedWorker?.id, cleanDate) {
        val wId = selectedWorker?.id ?: return@remember null
        attendance.firstOrNull { it.workerId == wId && it.date == cleanDate }
    }
    val existingAdv = existing?.advancePaid ?: 0.0
    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val resultingDayAdv = when {
        existingAdv > 0.0 && addMode -> existingAdv + parsedAmount.coerceAtLeast(0.0)
        else -> parsedAmount.coerceAtLeast(0.0)
    }

    val weekStart = remember { daysAgoIsoDate(6) }
    val weekEnd = remember { todayIsoDate() }
    val inCurrentWeek = isDateInRange(cleanDate, weekStart, weekEnd)

    val previewCalc = remember(selectedWorker, attendance, cleanDate, resultingDayAdv, existing, newDayStatus, weekStart, weekEnd) {
        val w = selectedWorker ?: return@remember null
        val otherRecords = attendance.filter {
            it.workerId == w.id && it.date != cleanDate && isDateInRange(it.date, weekStart, weekEnd)
        }
        val simulatedRecord = (existing ?: AttendanceRecord(
            workerId = w.id,
            workerName = w.name,
            date = cleanDate,
            status = newDayStatus.name,
            dailyWageSnapshot = w.dailyWage
        )).copy(advancePaid = resultingDayAdv)
        val combined = if (inCurrentWeek) otherRecords + simulatedRecord else otherRecords
        val wageLogs = combined.filter { isDateInRange(it.date, weekStart, weekEnd) }
        var gross = 0.0
        var ot = 0.0
        var adv = 0.0
        wageLogs.forEach { rec ->
            val wage = if (rec.dailyWageSnapshot > 0) rec.dailyWageSnapshot else w.dailyWage
            val mult = when (rec.statusEnum) {
                AttendanceStatus.PRESENT -> 1.0
                AttendanceStatus.HALF_DAY -> 0.5
                AttendanceStatus.ABSENT, AttendanceStatus.LEAVE -> 0.0
            }
            gross += wage * mult
            ot += settings.effectiveOvertimeRate(w.id, wage) * rec.overtimeHours
            adv += rec.advancePaid
        }
        Triple(gross + ot, adv, max(0.0, gross + ot - adv))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Payments,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(strings.wageAdvanceTitle, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (initialWorker == null && selectableWorkers.isNotEmpty()) {
                    Text(strings.selectWorkerLabel, style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        selectableWorkers.forEach { w ->
                            FilterChip(
                                selected = selectedWorker?.id == w.id,
                                onClick = { selectedWorker = w },
                                label = { Text(w.name, maxLines = 1) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                } else if (selectedWorker != null) {
                    Text(
                        text = "${selectedWorker!!.name} • ${formatInr(selectedWorker!!.dailyWage)}/day",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                DatePickerField(
                    value = date,
                    onValueChange = { date = it },
                    label = strings.date,
                    strings = strings,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "advance_date_input"
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorMsg = null
                    },
                    label = { Text(strings.advanceAmountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("advance_amount_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(200, 500, 1000, 2000).forEach { quick ->
                        FilterChip(
                            selected = parsedAmount == quick.toDouble(),
                            onClick = {
                                amountText = quick.toString()
                                errorMsg = null
                            },
                            label = { Text("₹$quick") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                if (existingAdv > 0.0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = WarningContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${strings.existingAdvanceOnDate}: ${formatInr(existingAdv)} → ${strings.newAdvanceTotal}: ${formatInr(resultingDayAdv)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarningAmber,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = addMode,
                                    onClick = { addMode = true },
                                    label = { Text(strings.addToExistingAdvance) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                                FilterChip(
                                    selected = !addMode,
                                    onClick = { addMode = false },
                                    label = { Text(strings.replaceAdvance) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }
                }

                if (existing == null) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                AttendanceStatus.LEAVE to strings.onLeave,
                                AttendanceStatus.ABSENT to strings.absent,
                                AttendanceStatus.HALF_DAY to strings.halfDay,
                                AttendanceStatus.PRESENT to strings.present
                            ).forEach { (st, lbl) ->
                                FilterChip(
                                    selected = newDayStatus == st,
                                    onClick = { newDayStatus = st },
                                    label = { Text(lbl) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                        if (newDayStatus == AttendanceStatus.LEAVE || newDayStatus == AttendanceStatus.ABSENT) {
                            Text(
                                text = strings.noWageUntilPresent,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(strings.reason) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("advance_note_input")
                )

                if (previewCalc != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = InfoContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${strings.weeklyPayrollImpact} ($weekStart – $weekEnd)",
                                style = MaterialTheme.typography.labelLarge,
                                color = InfoBlue,
                                fontWeight = FontWeight.Bold
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${strings.grossWages} + OT", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    formatInr(previewCalc.first),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = IncomeGreen
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(strings.advancesTotal, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "-${formatInr(previewCalc.second)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = ExpenseRed
                                )
                            }
                            HorizontalDivider(color = InfoBlue.copy(alpha = 0.25f))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(strings.netPayable, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    formatInr(previewCalc.third),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = InfoBlue
                                )
                            }
                            if (!inCurrentWeek) {
                                Text(
                                    text = strings.outsideWeekRangeHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarningAmber
                                )
                            }
                        }
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedWorker != null,
                modifier = Modifier.testTag("save_advance_button"),
                onClick = {
                    val w = selectedWorker ?: return@Button
                    val amt = amountText.toDoubleOrNull()
                    if (cleanDate.isBlank()) {
                        errorMsg = strings.requiredFieldError
                    } else if (amt == null || amt <= 0.0) {
                        errorMsg = strings.invalidNumberError
                    } else {
                        val mergedTask = buildString {
                            val base = existing?.task?.trim().orEmpty()
                            val cleanNote = note.trim()
                            if (base.isNotEmpty()) append(base)
                            if (cleanNote.isNotEmpty()) {
                                if (isNotEmpty()) append(" • ")
                                append("Adv: ")
                                append(cleanNote)
                            }
                        }.take(200)
                        onSave(
                            w,
                            cleanDate,
                            existing?.statusEnum ?: newDayStatus,
                            mergedTask,
                            existing?.overtimeHours ?: 0.0,
                            resultingDayAdv,
                            existing
                        )
                    }
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
