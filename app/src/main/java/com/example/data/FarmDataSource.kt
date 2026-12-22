package com.example.data

import kotlinx.coroutines.flow.Flow

interface FarmDataSource {
    val isLocalMode: Boolean get() = false

    fun observeAccessibleFarms(userId: String, userEmail: String?): Flow<List<FarmWorkspace>>
    suspend fun createFarmWorkspace(name: String, defaultLang: AppLanguage): Result<FarmWorkspace>
    suspend fun joinInvitedFarm(farm: FarmWorkspace): Result<Unit>
    suspend fun updateFarmSettings(farm: FarmWorkspace, newName: String, language: AppLanguage): Result<Unit>
    suspend fun addManagerEmail(farm: FarmWorkspace, emailRaw: String): Result<Unit>
    suspend fun removeManagerEmail(farm: FarmWorkspace, emailRaw: String): Result<Unit>

    fun observePlots(farmId: String, uid: String): Flow<List<CropPlot>>
    fun observeInventoryItems(farmId: String, uid: String): Flow<List<InventoryItem>>
    fun observeInventoryLogs(farmId: String, uid: String): Flow<List<InventoryLog>>
    fun observeWorkers(farmId: String, uid: String): Flow<List<Worker>>
    fun observeAttendance(farmId: String, uid: String): Flow<List<AttendanceRecord>>
    fun observePayrollRuns(farmId: String, uid: String): Flow<List<PayrollRun>>
    fun observeVehicles(farmId: String, uid: String): Flow<List<Vehicle>>
    fun observeVehicleLogs(farmId: String, uid: String): Flow<List<VehicleLog>>
    fun observeLedgerEntries(farmId: String, uid: String): Flow<List<LedgerEntry>>
    fun observeAuditLogs(farmId: String, uid: String, isOwner: Boolean): Flow<List<AuditLog>>

    suspend fun savePlot(farm: FarmWorkspace, role: FarmRole, plot: CropPlot): Result<Unit>
    suspend fun recordHarvestFromPlot(
        farm: FarmWorkspace,
        role: FarmRole,
        plot: CropPlot,
        targetItem: InventoryItem?,
        qty: Double,
        date: String,
        reason: String
    ): Result<Unit>

    suspend fun saveInventoryItem(farm: FarmWorkspace, role: FarmRole, item: InventoryItem): Result<Unit>
    suspend fun adjustInventoryStock(
        farm: FarmWorkspace,
        role: FarmRole,
        item: InventoryItem,
        type: InventoryLogType,
        qty: Double,
        unitPrice: Double,
        date: String,
        reason: String
    ): Result<Unit>

    suspend fun saveWorker(farm: FarmWorkspace, role: FarmRole, worker: Worker): Result<Unit>
    suspend fun upsertAttendance(
        farm: FarmWorkspace,
        role: FarmRole,
        worker: Worker,
        date: String,
        status: AttendanceStatus,
        task: String,
        overtimeHours: Double,
        advancePaid: Double,
        existing: AttendanceRecord?
    ): Result<Unit>

    suspend fun markAllWorkersPresent(
        farm: FarmWorkspace,
        role: FarmRole,
        workers: List<Worker>,
        existingForDate: Map<String, AttendanceRecord>,
        date: String
    ): Result<Unit>

    suspend fun createPayrollRun(farm: FarmWorkspace, role: FarmRole, run: PayrollRun): Result<Unit>
    suspend fun approveAndPostPayroll(farm: FarmWorkspace, run: PayrollRun, date: String): Result<Unit>

    suspend fun saveVehicle(farm: FarmWorkspace, role: FarmRole, vehicle: Vehicle): Result<Unit>
    suspend fun saveVehicleLog(
        farm: FarmWorkspace,
        role: FarmRole,
        vehicle: Vehicle,
        log: VehicleLog,
        alsoPostExpense: Boolean
    ): Result<Unit>

    suspend fun saveLedgerEntry(
        farm: FarmWorkspace,
        role: FarmRole,
        entry: LedgerEntry,
        linkedItem: InventoryItem?
    ): Result<Unit>

    suspend fun deleteDocument(
        farm: FarmWorkspace,
        collection: String,
        docId: String,
        module: String,
        summary: String
    ): Result<Unit>
}
