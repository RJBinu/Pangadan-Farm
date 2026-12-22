package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.FarmRole
import com.example.data.FarmSettings
import com.example.data.FarmStrings
import com.example.data.FarmWorkspace
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    farm: FarmWorkspace,
    role: FarmRole,
    language: AppLanguage,
    settings: FarmSettings,
    strings: FarmStrings,
    userEmail: String?,
    isLocalMode: Boolean,
    onBack: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSaveFarmName: (String) -> Unit,
    onSaveSettings: (FarmSettings) -> Unit,
    onExportLocalBackup: suspend () -> Result<String> = { Result.failure(IllegalStateException()) },
    onRestoreLocalBackup: (String) -> Unit = {},
    onBackupFeedback: (String) -> Unit = {},
    onOpenTeamAccess: () -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = onExportLocalBackup()
                res.onSuccess { jsonText ->
                    val wrote = withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver.openOutputStream(uri)?.use { out ->
                                out.write(jsonText.toByteArray(Charsets.UTF_8))
                            } ?: error("Cannot open output stream")
                        }
                    }
                    if (wrote.isSuccess) {
                        onBackupFeedback(strings.backupExportedMsg)
                    } else {
                        onBackupFeedback(strings.backupFailedMsg)
                    }
                }.onFailure {
                    onBackupFeedback(strings.backupFailedMsg)
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                            ?: error("Cannot read file")
                    }.getOrNull()
                }
                if (text.isNullOrBlank()) {
                    onBackupFeedback(strings.backupFailedMsg)
                } else {
                    pendingRestoreJson = text
                }
            }
        }
    }

    val isOwner = role == FarmRole.OWNER
    var farmName by remember(farm.name) { mutableStateOf(farm.name) }
    var otRateText by remember(settings.overtimeHourlyRate) {
        mutableStateOf(if (settings.overtimeHourlyRate > 0.0) formatCompactNum(settings.overtimeHourlyRate) else "0")
    }
    var shiftHoursText by remember(settings.workHoursPerDay) {
        mutableStateOf(formatCompactNum(settings.workHoursPerDay))
    }
    var defaultWageText by remember(settings.defaultDailyWage) {
        mutableStateOf(formatCompactNum(settings.defaultDailyWage))
    }
    var lowStockText by remember(settings.defaultLowStockThreshold) {
        mutableStateOf(formatCompactNum(settings.defaultLowStockThreshold))
    }
    var serviceKmText by remember(settings.vehicleServiceAlertKm) {
        mutableStateOf(formatCompactNum(settings.vehicleServiceAlertKm))
    }
    var taxPctText by remember(settings.defaultTaxPercent) {
        mutableStateOf(formatCompactNum(settings.defaultTaxPercent))
    }
    var errMsg by remember { mutableStateOf<String?>(null) }

    val parsedOtRate = otRateText.toDoubleOrNull() ?: 0.0
    val parsedShift = (shiftHoursText.toDoubleOrNull() ?: 8.0).coerceIn(1.0, 24.0)
    val parsedWage = (defaultWageText.toDoubleOrNull() ?: 700.0).coerceAtLeast(0.0)
    val exampleOt = if (parsedOtRate > 0.0) parsedOtRate else parsedWage / parsedShift

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.settingsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.close)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Profile, Farm Name & Language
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(farm.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            RoleBadge(isOwner = isOwner, strings = strings)
                        }
                        if (isLocalMode) {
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
                            Text(
                                text = "${strings.signedInAs}: $userEmail",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                                value = farmName,
                                onValueChange = { farmName = it },
                                label = { Text(strings.farmNameLabel) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_farm_name_input")
                            )
                        }
                    }
                }
            }

            // 2. Wages & Overtime Rules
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = InfoBlue)
                            Text(strings.wagesOvertimeSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        OutlinedTextField(
                            value = otRateText,
                            onValueChange = {
                                otRateText = it
                                errMsg = null
                            },
                            label = { Text(strings.overtimeWageLabel) },
                            supportingText = { Text(strings.workerOtRateHint) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_ot_rate_input")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0, 80, 100, 120, 150, 200).forEach { rate ->
                                FilterChip(
                                    selected = parsedOtRate == rate.toDouble(),
                                    onClick = { otRateText = rate.toString() },
                                    label = { Text(if (rate == 0) strings.autoRateTag else "₹$rate/hr") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }

                        OutlinedTextField(
                            value = shiftHoursText,
                            onValueChange = {
                                shiftHoursText = it
                                errMsg = null
                            },
                            label = { Text(strings.shiftHoursLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_shift_hours_input")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(6, 7, 8, 9, 10).forEach { hrs ->
                                FilterChip(
                                    selected = parsedShift == hrs.toDouble(),
                                    onClick = { shiftHoursText = hrs.toString() },
                                    label = { Text("${hrs}h") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }

                        OutlinedTextField(
                            value = defaultWageText,
                            onValueChange = {
                                defaultWageText = it
                                errMsg = null
                            },
                            label = { Text(strings.defaultDailyWageLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_default_wage_input")
                        )

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = InfoContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${strings.effectiveOtRateLabel} (${if (parsedOtRate > 0) strings.customRateTag else strings.autoRateTag})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InfoBlue
                                )
                                Text(
                                    text = "${formatInr(exampleOt)}/hr",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    color = InfoBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 3. Alerts & Defaults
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(strings.alertsDefaultsSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        OutlinedTextField(
                            value = lowStockText,
                            onValueChange = { lowStockText = it },
                            label = { Text(strings.defaultLowStockLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_low_stock_input")
                        )

                        OutlinedTextField(
                            value = serviceKmText,
                            onValueChange = { serviceKmText = it },
                            label = { Text(strings.serviceAlertKmLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_service_km_input")
                        )

                        OutlinedTextField(
                            value = taxPctText,
                            onValueChange = { taxPctText = it },
                            label = { Text(strings.defaultTaxPercentLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_tax_pct_input")
                        )
                    }
                }
            }

            if (errMsg != null) {
                item {
                    Text(
                        text = errMsg ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.widthIn(max = 680.dp)
                    )
                }
            }

            // Save Button
            item {
                Button(
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .height(52.dp)
                        .testTag("settings_save_button"),
                    onClick = {
                        val otVal = otRateText.toDoubleOrNull()
                        val shiftVal = shiftHoursText.toDoubleOrNull()
                        val wageVal = defaultWageText.toDoubleOrNull()
                        val lowVal = lowStockText.toDoubleOrNull()
                        val kmVal = serviceKmText.toDoubleOrNull()
                        val taxVal = taxPctText.toDoubleOrNull()
                        if (otVal == null || otVal < 0.0 ||
                            shiftVal == null || shiftVal !in 1.0..24.0 ||
                            wageVal == null || wageVal < 0.0 ||
                            lowVal == null || lowVal < 0.0 ||
                            kmVal == null || kmVal < 0.0 ||
                            taxVal == null || taxVal !in 0.0..100.0
                        ) {
                            errMsg = strings.invalidNumberError
                        } else {
                            if (isOwner && farmName.isNotBlank() && farmName.trim() != farm.name) {
                                onSaveFarmName(farmName.trim())
                            }
                            onSaveSettings(
                                settings.copy(
                                    overtimeHourlyRate = otVal,
                                    workHoursPerDay = shiftVal,
                                    defaultDailyWage = wageVal,
                                    defaultLowStockThreshold = lowVal,
                                    vehicleServiceAlertKm = kmVal,
                                    defaultTaxPercent = taxVal
                                )
                            )
                        }
                    }
                ) {
                    Text(strings.save)
                }
            }

            // 4. Local Mode JSON Backup & Restore
            if (isLocalMode && isOwner) {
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = InfoBlue)
                                Text(strings.backupRestoreTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = strings.backupRestoreDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { exportLauncher.launch("pangadan_farm_backup_${todayIsoDate()}.json") },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_export_backup_button")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(strings.exportBackupAction, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_restore_backup_button")
                                ) {
                                    Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(strings.restoreBackupAction, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // Team Access Shortcut + Sign Out
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    OutlinedButton(
                        onClick = onOpenTeamAccess,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_team_access_button")
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(strings.manageTeamAccess)
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(strings.signOut)
                    }
                }
            }
        }
    }

    pendingRestoreJson?.let { rawJson ->
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            title = { Text(strings.restoreConfirmTitle) },
            text = { Text(strings.restoreConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        onRestoreLocalBackup(rawJson)
                        pendingRestoreJson = null
                    },
                    modifier = Modifier.testTag("confirm_restore_backup_button")
                ) {
                    Text(strings.restoreBackupAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreJson = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
