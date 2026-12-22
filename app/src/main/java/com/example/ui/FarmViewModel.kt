package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.AuditLog
import com.example.data.CropPlot
import com.example.data.FarmDataSource
import com.example.data.FarmRole
import com.example.data.FarmWorkspace
import com.example.data.InventoryItem
import com.example.data.InventoryLog
import com.example.data.InventoryLogType
import com.example.data.LedgerEntry
import com.example.data.LocalFarmRepository
import com.example.data.PayrollRun
import com.example.data.Vehicle
import com.example.data.VehicleLog
import com.example.data.Worker
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class FarmSnapshotData(
    val plots: List<CropPlot> = emptyList(),
    val inventoryItems: List<InventoryItem> = emptyList(),
    val inventoryLogs: List<InventoryLog> = emptyList(),
    val workers: List<Worker> = emptyList(),
    val attendance: List<AttendanceRecord> = emptyList(),
    val payrollRuns: List<PayrollRun> = emptyList(),
    val vehicles: List<Vehicle> = emptyList(),
    val vehicleLogs: List<VehicleLog> = emptyList(),
    val ledgerEntries: List<LedgerEntry> = emptyList(),
    val auditLogs: List<AuditLog> = emptyList()
)

sealed interface UiEvent {
    data class Message(val text: String, val isError: Boolean = false) : UiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class FarmViewModel(
    private val repository: FarmDataSource,
    val currentUserId: String,
    val currentUserEmail: String?
) : ViewModel() {

    val isLocalMode: Boolean get() = repository.isLocalMode

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _selectedFarmId = MutableStateFlow<String?>(null)

    val farmsState: StateFlow<UiState<List<FarmWorkspace>>> =
        repository.observeAccessibleFarms(currentUserId, currentUserEmail)
            .map<List<FarmWorkspace>, UiState<List<FarmWorkspace>>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = extractFirestoreException(error)
                if (fsErr == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing farms", fsErr ?: error)
                emit(UiState.Error((fsErr ?: error).message ?: "Failed to load farm workspace"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeFarm: StateFlow<FarmWorkspace?> = combine(farmsState, _selectedFarmId) { state, selected ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        val chosen = list.firstOrNull { it.id == selected }
        chosen ?: list.firstOrNull { currentUserId in it.memberUids }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val invitedPendingFarm: StateFlow<FarmWorkspace?> = farmsState.map { state ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        list.firstOrNull { currentUserId !in it.memberUids }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val currentRole: StateFlow<FarmRole> = activeFarm.map { farm ->
        if (farm != null && farm.ownerUid == currentUserId) FarmRole.OWNER else FarmRole.MANAGER
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FarmRole.OWNER)

    val farmData: StateFlow<UiState<FarmSnapshotData>> = activeFarm
        .flatMapLatest { farm ->
            if (farm == null) {
                flowOf(UiState.Success(FarmSnapshotData()))
            } else {
                val isOwner = farm.ownerUid == currentUserId
                val g1 = combine(
                    safeListFlow(repository.observePlots(farm.id, currentUserId)),
                    safeListFlow(repository.observeInventoryItems(farm.id, currentUserId)),
                    safeListFlow(repository.observeInventoryLogs(farm.id, currentUserId)),
                    safeListFlow(repository.observeWorkers(farm.id, currentUserId)),
                    safeListFlow(repository.observeAttendance(farm.id, currentUserId))
                ) { plots, items, logs, workers, att ->
                    Triple(plots to items, logs to workers, att)
                }
                val g2 = combine(
                    safeListFlow(repository.observePayrollRuns(farm.id, currentUserId)),
                    safeListFlow(repository.observeVehicles(farm.id, currentUserId)),
                    safeListFlow(repository.observeVehicleLogs(farm.id, currentUserId)),
                    safeListFlow(repository.observeLedgerEntries(farm.id, currentUserId)),
                    safeListFlow(repository.observeAuditLogs(farm.id, currentUserId, isOwner))
                ) { payroll, vehicles, vLogs, ledger, audit ->
                    Triple(payroll to vehicles, vLogs to ledger, audit)
                }
                combine(g1, g2) { a, b ->
                    val data: UiState<FarmSnapshotData> = UiState.Success(
                        FarmSnapshotData(
                            plots = a.first.first.sortedBy { it.name.lowercase() },
                            inventoryItems = a.first.second.sortedBy { it.name.lowercase() },
                            inventoryLogs = a.second.first.sortedByDescending { it.date },
                            workers = a.second.second.sortedBy { it.name.lowercase() },
                            attendance = a.third,
                            payrollRuns = b.first.first.sortedByDescending { it.endDate },
                            vehicles = b.first.second.sortedBy { it.name.lowercase() },
                            vehicleLogs = b.second.first.sortedByDescending { it.date },
                            ledgerEntries = b.second.second.sortedByDescending { it.date },
                            auditLogs = b.third
                        )
                    )
                    data
                }.catch { error ->
                    val fsErr = extractFirestoreException(error)
                    if (fsErr == null && error is CancellationException) throw error
                    emit(UiState.Error((fsErr ?: error).message ?: "Failed to sync farm data"))
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun selectFarm(farmId: String) {
        _selectedFarmId.value = farmId
    }

    private fun <T> safeListFlow(source: Flow<List<T>>): Flow<List<T>> = source.catch { error ->
        val fsErr = extractFirestoreException(error)
        if (fsErr == null && error is CancellationException) throw error
        Log.w(TAG, "Stream error recovered with empty list", fsErr ?: error)
        emit(emptyList())
    }

    private fun extractFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private fun runMutation(
        successMsg: String,
        action: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _busy.value = true
            try {
                val res = action()
                if (res.isSuccess) {
                    _events.emit(UiEvent.Message(successMsg, isError = false))
                } else {
                    _events.emit(UiEvent.Message(res.exceptionOrNull()?.localizedMessage ?: "Action failed", isError = true))
                }
            } finally {
                _busy.value = false
            }
        }
    }

    // ---- Workspace & Access ----
    fun createFarm(name: String, defaultLang: AppLanguage, successMsg: String) {
        viewModelScope.launch {
            _busy.value = true
            try {
                val res = repository.createFarmWorkspace(name, defaultLang)
                res.onSuccess {
                    _selectedFarmId.value = it.id
                    _events.emit(UiEvent.Message(successMsg))
                }.onFailure { e ->
                    _events.emit(UiEvent.Message(e.localizedMessage ?: "Could not create farm", isError = true))
                }
            } finally {
                _busy.value = false
            }
        }
    }

    fun joinInvitedFarm(farm: FarmWorkspace, successMsg: String) =
        runMutation(successMsg) {
            val res = repository.joinInvitedFarm(farm)
            if (res.isSuccess) _selectedFarmId.value = farm.id
            res
        }

    fun updateFarmSettings(farm: FarmWorkspace, name: String, language: AppLanguage, successMsg: String) =
        runMutation(successMsg) { repository.updateFarmSettings(farm, name, language) }

    fun addManagerEmail(farm: FarmWorkspace, email: String, successMsg: String) =
        runMutation(successMsg) { repository.addManagerEmail(farm, email) }

    fun removeManagerEmail(farm: FarmWorkspace, email: String, successMsg: String) =
        runMutation(successMsg) { repository.removeManagerEmail(farm, email) }

    // ---- Plots & Harvest ----
    fun savePlot(farm: FarmWorkspace, role: FarmRole, plot: CropPlot, successMsg: String) =
        runMutation(successMsg) { repository.savePlot(farm, role, plot) }

    fun recordHarvest(
        farm: FarmWorkspace,
        role: FarmRole,
        plot: CropPlot,
        targetItem: InventoryItem?,
        qty: Double,
        date: String,
        reason: String,
        successMsg: String
    ) = runMutation(successMsg) { repository.recordHarvestFromPlot(farm, role, plot, targetItem, qty, date, reason) }

    // ---- Inventory ----
    fun saveInventoryItem(farm: FarmWorkspace, role: FarmRole, item: InventoryItem, successMsg: String) =
        runMutation(successMsg) { repository.saveInventoryItem(farm, role, item) }

    fun adjustInventory(
        farm: FarmWorkspace,
        role: FarmRole,
        item: InventoryItem,
        type: InventoryLogType,
        qty: Double,
        unitPrice: Double,
        date: String,
        reason: String,
        successMsg: String
    ) = runMutation(successMsg) {
        repository.adjustInventoryStock(farm, role, item, type, qty, unitPrice, date, reason)
    }

    // ---- Workers, Attendance, Payroll ----
    fun saveWorker(farm: FarmWorkspace, role: FarmRole, worker: Worker, successMsg: String) =
        runMutation(successMsg) { repository.saveWorker(farm, role, worker) }

    fun upsertAttendance(
        farm: FarmWorkspace,
        role: FarmRole,
        worker: Worker,
        date: String,
        status: AttendanceStatus,
        task: String,
        overtimeHours: Double,
        advancePaid: Double,
        existing: AttendanceRecord?,
        successMsg: String
    ) = runMutation(successMsg) {
        repository.upsertAttendance(farm, role, worker, date, status, task, overtimeHours, advancePaid, existing)
    }

    fun markAllPresent(
        farm: FarmWorkspace,
        role: FarmRole,
        workers: List<Worker>,
        existingForDate: Map<String, AttendanceRecord>,
        date: String,
        successMsg: String
    ) = runMutation(successMsg) {
        repository.markAllWorkersPresent(farm, role, workers, existingForDate, date)
    }

    fun createPayrollRun(farm: FarmWorkspace, role: FarmRole, run: PayrollRun, successMsg: String) =
        runMutation(successMsg) { repository.createPayrollRun(farm, role, run) }

    fun approvePayroll(farm: FarmWorkspace, run: PayrollRun, date: String, successMsg: String) =
        runMutation(successMsg) { repository.approveAndPostPayroll(farm, run, date) }

    // ---- Fleet ----
    fun saveVehicle(farm: FarmWorkspace, role: FarmRole, vehicle: Vehicle, successMsg: String) =
        runMutation(successMsg) { repository.saveVehicle(farm, role, vehicle) }

    fun saveVehicleLog(
        farm: FarmWorkspace,
        role: FarmRole,
        vehicle: Vehicle,
        log: VehicleLog,
        alsoPostExpense: Boolean,
        successMsg: String
    ) = runMutation(successMsg) {
        repository.saveVehicleLog(farm, role, vehicle, log, alsoPostExpense)
    }

    // ---- Ledger ----
    fun saveLedgerEntry(
        farm: FarmWorkspace,
        role: FarmRole,
        entry: LedgerEntry,
        linkedItem: InventoryItem?,
        successMsg: String
    ) = runMutation(successMsg) {
        repository.saveLedgerEntry(farm, role, entry, linkedItem)
    }

    // ---- Owner Delete ----
    fun deleteRecord(
        farm: FarmWorkspace,
        collection: String,
        docId: String,
        module: String,
        summary: String,
        successMsg: String
    ) = runMutation(successMsg) {
        repository.deleteDocument(farm, collection, docId, module, summary)
    }

    // ---- Local Mode JSON Backup & Restore ----
    suspend fun exportLocalBackupJson(): Result<String> {
        val localRepo = repository as? LocalFarmRepository
            ?: return Result.failure(IllegalStateException("Backup is available in Local Mode only"))
        return localRepo.exportBackupJson()
    }

    fun restoreLocalBackupJson(rawJson: String, successPrefix: String, errorPrefix: String) {
        viewModelScope.launch {
            _busy.value = true
            try {
                val localRepo = repository as? LocalFarmRepository
                if (localRepo == null) {
                    _events.emit(UiEvent.Message(errorPrefix, isError = true))
                    return@launch
                }
                val res = localRepo.importBackupJson(rawJson)
                res.onSuccess { count ->
                    _events.emit(UiEvent.Message("$successPrefix ($count)", isError = false))
                }.onFailure { err ->
                    _events.emit(UiEvent.Message("$errorPrefix: ${err.localizedMessage ?: ""}", isError = true))
                }
            } finally {
                _busy.value = false
            }
        }
    }

    private companion object {
        const val TAG = "FarmVM"
    }
}
