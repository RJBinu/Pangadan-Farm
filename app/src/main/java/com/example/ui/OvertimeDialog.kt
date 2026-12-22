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
import androidx.compose.material.icons.rounded.MoreTime
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

fun computeWeeklyOvertimeHours(
    attendance: List<AttendanceRecord>,
    startDate: String = daysAgoIsoDate(6),
    endDate: String = todayIsoDate()
): Map<String, Double> = attendance
    .filter { it.overtimeHours > 0.0 && isDateInRange(it.date, startDate, endDate) }
    .groupBy { it.workerId }
    .mapValues { (_, recs) -> recs.sumOf { it.overtimeHours } }

@Composable
fun RecordOvertimeDialog(
    initialWorker: Worker?,
    workers: List<Worker>,
    attendance: List<AttendanceRecord>,
    settings: FarmSettings,
    initialDate: String,
    strings: FarmStrings,
    onDismiss: () -> Unit,
    onSave: (
        worker: Worker,
        date: String,
        status: AttendanceStatus,
        task: String,
        newOvertimeTotal: Double,
        advancePaid: Double,
        existing: AttendanceRecord?,
        customHourlyRate: Double?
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
    var hoursText by remember { mutableStateOf("") }
    var addMode by remember { mutableStateOf(true) }
    var newDayStatus by remember { mutableStateOf(AttendanceStatus.PRESENT) }
    var customRateText by remember(selectedWorker?.id, settings.workerOtRates) {
        val existingRate = selectedWorker?.id?.let { settings.workerOtRates[it] } ?: 0.0
        mutableStateOf(if (existingRate > 0.0) formatCompactNum(existingRate) else "")
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val cleanDate = date.trim()
    val existing = remember(attendance, selectedWorker?.id, cleanDate) {
        val wId = selectedWorker?.id ?: return@remember null
        attendance.firstOrNull { it.workerId == wId && it.date == cleanDate }
    }
    val existingOt = existing?.overtimeHours ?: 0.0
    val parsedHours = hoursText.toDoubleOrNull() ?: 0.0
    val resultingDayOt = when {
        existingOt > 0.0 && addMode -> existingOt + parsedHours.coerceAtLeast(0.0)
        else -> parsedHours.coerceAtLeast(0.0)
    }

    val typedCustomRate = customRateText.toDoubleOrNull()
    val effectiveHourlyRate = remember(selectedWorker, settings, typedCustomRate) {
        val w = selectedWorker ?: return@remember 0.0
        when {
            typedCustomRate != null && typedCustomRate > 0.0 -> typedCustomRate
            settings.overtimeHourlyRate > 0.0 -> settings.overtimeHourlyRate
            else -> w.dailyWage / settings.workHoursPerDay.coerceAtLeast(1.0)
        }
    }
    val isCustom = (typedCustomRate ?: 0.0) > 0.0 || settings.overtimeHourlyRate > 0.0
    val dayOtPay = resultingDayOt * effectiveHourlyRate

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreTime,
                    contentDescription = null,
                    tint = InfoBlue
                )
                Text(strings.overtimeDialogTitle, style = MaterialTheme.typography.titleLarge)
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
                    testTag = "overtime_date_input"
                )

                OutlinedTextField(
                    value = hoursText,
                    onValueChange = {
                        hoursText = it
                        errorMsg = null
                    },
                    label = { Text(strings.overtimeHours) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("overtime_hours_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0.5, 1.0, 1.5, 2.0, 3.0, 4.0).forEach { hrs ->
                        FilterChip(
                            selected = parsedHours == hrs,
                            onClick = {
                                hoursText = formatCompactNum(hrs)
                                errorMsg = null
                            },
                            label = { Text("+${formatCompactNum(hrs)}h") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                if (existingOt > 0.0) {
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
                                text = "${formatCompactNum(existingOt)}h → ${formatCompactNum(resultingDayOt)}h OT",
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            AttendanceStatus.PRESENT to strings.present,
                            AttendanceStatus.HALF_DAY to strings.halfDay,
                            AttendanceStatus.LEAVE to strings.onLeave
                        ).forEach { (st, lbl) ->
                            FilterChip(
                                selected = newDayStatus == st,
                                onClick = { newDayStatus = st },
                                label = { Text(lbl) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = customRateText,
                    onValueChange = { customRateText = it },
                    label = { Text(strings.overtimeWageLabel) },
                    placeholder = { Text(strings.workerOtRateHint) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("overtime_custom_rate_input")
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = InfoContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = "${strings.effectiveOtRateLabel} (${if (isCustom) strings.customRateTag else strings.autoRateTag})",
                                style = MaterialTheme.typography.bodySmall,
                                color = InfoBlue
                            )
                            Text(
                                text = "${formatInr(effectiveHourlyRate)}/hr",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = InfoBlue
                            )
                        }
                        HorizontalDivider(color = InfoBlue.copy(alpha = 0.25f))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.otPayPreviewLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "+${formatInr(dayOtPay)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = IncomeGreen
                            )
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
                modifier = Modifier.testTag("save_overtime_button"),
                onClick = {
                    val w = selectedWorker ?: return@Button
                    val hrs = hoursText.toDoubleOrNull()
                    if (cleanDate.isBlank()) {
                        errorMsg = strings.requiredFieldError
                    } else if (hrs == null || hrs <= 0.0) {
                        errorMsg = strings.invalidNumberError
                    } else {
                        val customRateToSave = if (customRateText.isBlank()) 0.0 else customRateText.toDoubleOrNull()
                        onSave(
                            w,
                            cleanDate,
                            existing?.statusEnum ?: newDayStatus,
                            existing?.task ?: "",
                            resultingDayOt,
                            existing?.advancePaid ?: 0.0,
                            existing,
                            customRateToSave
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
