package com.example.data

import android.content.Context
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Date
import java.util.UUID

private data class LocalFarmBundle(
    val farms: List<FarmWorkspace> = emptyList(),
    val plots: Map<String, List<CropPlot>> = emptyMap(),
    val inventoryItems: Map<String, List<InventoryItem>> = emptyMap(),
    val inventoryLogs: Map<String, List<InventoryLog>> = emptyMap(),
    val workers: Map<String, List<Worker>> = emptyMap(),
    val attendance: Map<String, List<AttendanceRecord>> = emptyMap(),
    val payrollRuns: Map<String, List<PayrollRun>> = emptyMap(),
    val vehicles: Map<String, List<Vehicle>> = emptyMap(),
    val vehicleLogs: Map<String, List<VehicleLog>> = emptyMap(),
    val ledgerEntries: Map<String, List<LedgerEntry>> = emptyMap(),
    val auditLogs: Map<String, List<AuditLog>> = emptyMap()
)

class LocalFarmRepository(
    private val context: Context,
    private val session: LocalSession
) : FarmDataSource {
    override val isLocalMode: Boolean = true

    private val mutex = Mutex()
    private val storageFile: File
        get() = File(context.filesDir, "pangadan_local_${session.ownerUid}.json")

    private val state = MutableStateFlow(loadBundle())

    private fun newId(): String = UUID.randomUUID().toString().replace("-", "").take(16)
    private fun nowTs(): Timestamp = Timestamp(Date())

    private suspend fun mutate(block: (LocalFarmBundle) -> LocalFarmBundle) {
        mutex.withLock {
            val updated = block(state.value)
            state.value = updated
            withContext(Dispatchers.IO) {
                persistBundle(updated)
            }
        }
    }

    private fun addAudit(
        bundle: LocalFarmBundle,
        farm: FarmWorkspace,
        role: FarmRole,
        action: AuditAction,
        module: String,
        targetId: String,
        summary: String,
        changes: String
    ): LocalFarmBundle {
        val log = AuditLog(
            id = newId(),
            ownerUid = farm.ownerUid,
            memberUids = farm.memberUids,
            actorUid = session.uid,
            actorName = session.displayName,
            actorEmail = session.pseudoEmail,
            actorRole = role.name,
            action = action.name,
            module = module,
            targetId = targetId,
            summary = summary.take(200),
            changes = changes.take(600),
            timestamp = nowTs()
        )
        val existing = bundle.auditLogs[farm.id].orEmpty()
        return bundle.copy(auditLogs = bundle.auditLogs + (farm.id to (listOf(log) + existing)))
    }

    override fun observeAccessibleFarms(userId: String, userEmail: String?): Flow<List<FarmWorkspace>> =
        state.map { b ->
            b.farms
                .filter { it.ownerUid == session.ownerUid }
                .map { farm ->
                    if (session.uid in farm.memberUids) farm
                    else farm.copy(memberUids = farm.memberUids + session.uid)
                }
        }

    override suspend fun createFarmWorkspace(name: String, defaultLang: AppLanguage): Result<FarmWorkspace> = runCatching {
        val cleanName = name.trim().take(80)
        require(cleanName.isNotEmpty()) { "Farm name is required" }
        val farm = FarmWorkspace(
            id = newId(),
            name = cleanName,
            ownerUid = session.ownerUid,
            ownerEmail = session.pseudoEmail,
            ownerName = session.displayName,
            managerEmails = emptyList(),
            managerUids = emptyList(),
            memberUids = listOf(session.ownerUid),
            currency = "INR",
            defaultLanguage = defaultLang.code,
            lowStockThreshold = 10.0,
            createdAt = nowTs(),
            updatedAt = nowTs()
        )
        mutate { b ->
            addAudit(
                b.copy(farms = b.farms + farm),
                farm, FarmRole.OWNER, AuditAction.CREATE, "WORKSPACE", farm.id,
                "Created local farm workspace '$cleanName'",
                "On-device storage (${session.username})"
            )
        }
        farm
    }

    override suspend fun joinInvitedFarm(farm: FarmWorkspace): Result<Unit> = Result.success(Unit)

    override suspend fun updateFarmSettings(farm: FarmWorkspace, newName: String, language: AppLanguage): Result<Unit> = runCatching {
        val clean = newName.trim().take(80)
        require(clean.isNotEmpty()) { "Farm name is required" }
        mutate { b ->
            val farms = b.farms.map {
                if (it.id == farm.id) it.copy(name = clean, defaultLanguage = language.code, updatedAt = nowTs()) else it
            }
            addAudit(
                b.copy(farms = farms),
                farm, FarmRole.OWNER, AuditAction.UPDATE, "SETTINGS", farm.id,
                "Updated farm settings",
                "name: ${farm.name} -> $clean, lang: ${farm.defaultLanguage} -> ${language.code}"
            )
        }
    }

    override suspend fun addManagerEmail(farm: FarmWorkspace, emailRaw: String): Result<Unit> = Result.success(Unit)
    override suspend fun removeManagerEmail(farm: FarmWorkspace, emailRaw: String): Result<Unit> = Result.success(Unit)

    override fun observePlots(farmId: String, uid: String): Flow<List<CropPlot>> =
        state.map { it.plots[farmId].orEmpty() }

    override fun observeInventoryItems(farmId: String, uid: String): Flow<List<InventoryItem>> =
        state.map { it.inventoryItems[farmId].orEmpty() }

    override fun observeInventoryLogs(farmId: String, uid: String): Flow<List<InventoryLog>> =
        state.map { it.inventoryLogs[farmId].orEmpty() }

    override fun observeWorkers(farmId: String, uid: String): Flow<List<Worker>> =
        state.map { it.workers[farmId].orEmpty() }

    override fun observeAttendance(farmId: String, uid: String): Flow<List<AttendanceRecord>> =
        state.map { it.attendance[farmId].orEmpty() }

    override fun observePayrollRuns(farmId: String, uid: String): Flow<List<PayrollRun>> =
        state.map { it.payrollRuns[farmId].orEmpty() }

    override fun observeVehicles(farmId: String, uid: String): Flow<List<Vehicle>> =
        state.map { it.vehicles[farmId].orEmpty() }

    override fun observeVehicleLogs(farmId: String, uid: String): Flow<List<VehicleLog>> =
        state.map { it.vehicleLogs[farmId].orEmpty() }

    override fun observeLedgerEntries(farmId: String, uid: String): Flow<List<LedgerEntry>> =
        state.map { it.ledgerEntries[farmId].orEmpty() }

    override fun observeAuditLogs(farmId: String, uid: String, isOwner: Boolean): Flow<List<AuditLog>> =
        state.map { b ->
            val logs = b.auditLogs[farmId].orEmpty()
            if (isOwner) logs else logs.filter { it.actorUid == session.uid }
        }

    override suspend fun savePlot(farm: FarmWorkspace, role: FarmRole, plot: CropPlot): Result<Unit> = runCatching {
        val isNew = plot.id.isBlank()
        val id = if (isNew) newId() else plot.id
        val saved = plot.copy(
            id = id, ownerUid = farm.ownerUid, memberUids = farm.memberUids,
            createdAt = plot.createdAt ?: nowTs(), updatedAt = nowTs()
        )
        mutate { b ->
            val list = b.plots[farm.id].orEmpty().filterNot { it.id == id } + saved
            addAudit(
                b.copy(plots = b.plots + (farm.id to list)),
                farm, role, if (isNew) AuditAction.CREATE else AuditAction.UPDATE,
                "PLOTS", id,
                "${if (isNew) "Added" else "Updated"} plot '${saved.name}'",
                "Variety: ${saved.variety}, Bunches: ${saved.bunchCount}, Stage: ${saved.stage}"
            )
        }
    }

    override suspend fun recordHarvestFromPlot(
        farm: FarmWorkspace,
        role: FarmRole,
        plot: CropPlot,
        targetItem: InventoryItem?,
        qty: Double,
        date: String,
        reason: String
    ): Result<Unit> = runCatching {
        require(qty > 0) { "Harvest quantity must be positive" }
        mutate { b ->
            val items = b.inventoryItems[farm.id].orEmpty().toMutableList()
            val itemName = targetItem?.name ?: "${plot.variety} Bunches"
            val itemId = targetItem?.id ?: newId()
            if (targetItem != null) {
                val idx = items.indexOfFirst { it.id == targetItem.id }
                if (idx >= 0) {
                    items[idx] = items[idx].copy(currentStock = items[idx].currentStock + qty, updatedAt = nowTs())
                }
            } else {
                items.add(
                    InventoryItem(
                        id = itemId, ownerUid = farm.ownerUid, memberUids = farm.memberUids,
                        name = itemName, category = InventoryCategory.HARVEST.name,
                        unit = InventoryUnit.BUNCHES.name, currentStock = qty,
                        lowStockThreshold = 10.0, avgUnitCost = 0.0,
                        notes = "Auto-created from plot ${plot.name}",
                        createdAt = nowTs(), updatedAt = nowTs()
                    )
                )
            }
            val log = InventoryLog(
                id = newId(), ownerUid = farm.ownerUid, memberUids = farm.memberUids,
                itemId = itemId, itemName = itemName, type = InventoryLogType.HARVEST.name,
                quantity = qty, unitPrice = targetItem?.avgUnitCost ?: 0.0,
                reason = reason.ifBlank { "Harvest from ${plot.name}" },
                date = date, createdByUid = session.uid, createdAt = nowTs()
            )
            val newBunches = (plot.bunchCount - qty.toLong()).coerceAtLeast(0L)
            val plots = b.plots[farm.id].orEmpty().map {
                if (it.id == plot.id) it.copy(
                    bunchCount = newBunches,
                    stage = if (newBunches == 0L) PlotStage.HARVESTED.name else it.stage,
                    updatedAt = nowTs()
                ) else it
            }
            val updated = b.copy(
                plots = b.plots + (farm.id to plots),
                inventoryItems = b.inventoryItems + (farm.id to items),
                inventoryLogs = b.inventoryLogs + (farm.id to (listOf(log) + b.inventoryLogs[farm.id].orEmpty()))
            )
            addAudit(
                updated, farm, role, AuditAction.CREATE, "HARVEST", log.id,
                "Harvested $qty from '${plot.name}'",
                "Item: $itemName (+$qty), remaining bunches: $newBunches"
            )
        }
    }

    override suspend fun saveInventoryItem(farm: FarmWorkspace, role: FarmRole, item: InventoryItem): Result<Unit> = runCatching {
        val isNew = item.id.isBlank()
        val id = if (isNew) newId() else item.id
        val saved = item.copy(
            id = id, ownerUid = farm.ownerUid, memberUids = farm.memberUids,
            createdAt = item.createdAt ?: nowTs(), updatedAt = nowTs()
        )
        mutate { b ->
            val list = b.inventoryItems[farm.id].orEmpty().filterNot { it.id == id } + saved
            addAudit(
                b.copy(inventoryItems = b.inventoryItems + (farm.id to list)),
                farm, role, if (isNew) AuditAction.CREATE else AuditAction.UPDATE,
                "INVENTORY", id,
                "${if (isNew) "Added" else "Updated"} item '${saved.name}'",
                "Stock: ${saved.currentStock} ${saved.unit}"
            )
        }
    }

    override suspend fun adjustInventoryStock(
        farm: FarmWorkspace,
        role: FarmRole,
        item: InventoryItem,
        type: InventoryLogType,
        qty: Double,
        unitPrice: Double,
        date: String,
        reason: String
    ): Result<Unit> = runCatching {
        require(qty > 0) { "Quantity must be positive" }
        val delta = when (type) {
            InventoryLogType.IN, InventoryLogType.HARVEST -> qty
            InventoryLogType.OUT, InventoryLogType.SALE, InventoryLogType.SPOILAGE -> -qty
        }
        val newStock = (item.currentStock + delta).coerceAtLeast(0.0)
        mutate { b ->
            val items = b.inventoryItems[farm.id].orEmpty().map {
                if (it.id == item.id) it.copy(
                    currentStock = newStock,
                    avgUnitCost = if (unitPrice > 0) unitPrice else it.avgUnitCost,
                    updatedAt = nowTs()
                ) else it
            }
            val log = InventoryLog(
                id = newId(), ownerUid = farm.ownerUid, memberUids = farm.memberUids,
                itemId = item.id, itemName = item.name, type = type.name,
                quantity = qty, unitPrice = unitPrice, reason = reason,
                date = date, createdByUid = session.uid, createdAt = nowTs()
            )
            val updated = b.copy(
                inventoryItems = b.inventoryItems + (farm.id to items),
                inventoryLogs = b.inventoryLogs + (farm.id to (listOf(log) + b.inventoryLogs[farm.id].orEmpty()))
            )
            addAudit(
                updated, farm, role, AuditAction.UPDATE, "INVENTORY", item.id,
                "${type.name} $qty ${item.unit} for '${item.name}'",
                "Stock: ${item.currentStock} -> $newStock"
            )
        }
    }

    override suspend fun saveWorker(farm: FarmWorkspace, role: FarmRole, worker: Worker): Result<Unit> = runCatching {
        val isNew = worker.id.isBlank()
        val id = if (isNew) newId() else worker.id
        val saved = worker.copy(
            id = id, ownerUid = farm.ownerUid, memberUids = farm.memberUids,
            createdAt = worker.createdAt ?: nowTs(), updatedAt = nowTs()
        )
        mutate { b ->
            val list = b.workers[farm.id].orEmpty().filterNot { it.id == id } + saved
            addAudit(
                b.copy(workers = b.workers + (farm.id to list)),
                farm, role, if (isNew) AuditAction.CREATE else AuditAction.UPDATE,
                "WORKERS", id,
                "${if (isNew) "Added" else "Updated"} worker '${saved.name}'",
                "Wage: ₹${saved.dailyWage}/day, Active: ${saved.active}"
            )
        }
    }

    override suspend fun upsertAttendance(
        farm: FarmWorkspace,
        role: FarmRole,
        worker: Worker,
        date: String,
        status: AttendanceStatus,
        task: String,
        overtimeHours: Double,
        advancePaid: Double,
        existing: AttendanceRecord?
    ): Result<Unit> = runCatching {
        val id = "${date.replace("-", "")}_${worker.id}"
        val rec = AttendanceRecord(
            id = id, ownerUid = farm.ownerUid, memberUids = farm.memberUids,
            workerId = worker.id, workerName = worker.name, date = date,
            status = status.name, task = task.trim(),
            overtimeHours = overtimeHours.coerceAtLeast(0.0),
            advancePaid = advancePaid.coerceAtLeast(0.0),
            dailyWageSnapshot = worker.dailyWage.coerceAtLeast(0.0),
            createdAt = existing?.createdAt ?: nowTs(), updatedAt = nowTs()
        )
        mutate { b ->
            val list = b.attendance[farm.id].orEmpty().filterNot { it.id == id } + rec
            addAudit(
                b.copy(attendance = b.attendance + (farm.id to list)),
                farm, role, if (existing == null) AuditAction.CREATE else AuditAction.UPDATE,
                "ATTENDANCE", id,
                "${worker.name}: ${status.name} ($date)",
                "Task: $task, OT: ${overtimeHours}h, Adv: ₹$advancePaid"
            )
        }
    }

    override suspend fun markAllWorkersPresent(
        farm: FarmWorkspace,
        role: FarmRole,
        workers: List<Worker>,
        existingForDate: Map<String, AttendanceRecord>,
        date: String
    ): Result<Unit> = runCatching {
        val active = workers.filter { it.active }
        if (active.isEmpty()) return@runCatching
        mutate { b ->
            val current = b.attendance[farm.id].orEmpty().associateBy { it.id }.toMutableMap()
            active.forEach { w ->
                val id = "${date.replace("-", "")}_${w.id}"
                val ex = existingForDate[w.id]
                current[id] = (ex ?: AttendanceRecord(
                    id = id, ownerUid = farm.ownerUid, memberUids = farm.memberUids,
                    workerId = w.id, workerName = w.name, date = date,
                    dailyWageSnapshot = w.dailyWage, createdAt = nowTs()
                )).copy(status = AttendanceStatus.PRESENT.name, updatedAt = nowTs())
            }
            addAudit(
                b.copy(attendance = b.attendance + (farm.id to current.values.toList())),
                farm, role, AuditAction.UPDATE, "ATTENDANCE", date,
                "Bulk marked ${active.size} workers PRESENT",
                "Date: $date"
            )
        }
    }

    override suspend fun createPayrollRun(farm: FarmWorkspace, role: FarmRole, run: PayrollRun): Result<Unit> = runCatching {
        val id = newId()
        val status = if (role == FarmRole.OWNER) run.statusEnum.name else PayrollStatus.DRAFT.name
        val saved = run.copy(
            id = id, ownerUid = farm.ownerUid, memberUids = farm.memberUids,
            status = status, createdAt = nowTs(), updatedAt = nowTs()
        )
        mutate { b ->
            val list = listOf(saved) + b.payrollRuns[farm.id].orEmpty()
            addAudit(
                b.copy(payrollRuns = b.payrollRuns + (farm.id to list)),
                farm, role, AuditAction.CREATE, "PAYROLL", id,
                "Created payroll '${saved.periodLabel}' (₹${saved.totalNet})",
                "${saved.workerCount} workers, status: $status"
            )
        }
    }

    override suspend fun approveAndPostPayroll(farm: FarmWorkspace, run: PayrollRun, date: String): Result<Unit> = runCatching {
        mutate { b ->
            val runs = b.payrollRuns[farm.id].orEmpty().map {
                if (it.id == run.id) it.copy(status = PayrollStatus.APPROVED.name, updatedAt = nowTs()) else it
            }
            val ledger = LedgerEntry(
                id = newId(), ownerUid = farm.ownerUid, memberUids = farm.memberUids,
                type = LedgerType.EXPENSE.name, category = "Payroll",
                partyName = "Farm Team (${run.workerCount} workers)",
                date = date, subtotal = run.totalNet, taxAmount = 0.0, totalAmount = run.totalNet,
                paymentStatus = PaymentStatus.PAID.name,
                notes = "Posted from payroll run: ${run.periodLabel}",
                createdByUid = session.uid, createdAt = nowTs(), updatedAt = nowTs()
            )
            val updated = b.copy(
                payrollRuns = b.payrollRuns + (farm.id to runs),
                ledgerEntries = b.ledgerEntries + (farm.id to (listOf(ledger) + b.ledgerEntries[farm.id].orEmpty()))
            )
            addAudit(
                updated, farm, FarmRole.OWNER, AuditAction.APPROVE, "PAYROLL", run.id,
                "Approved payroll '${run.periodLabel}' & posted ₹${run.totalNet}",
                "DRAFT -> APPROVED; ledger entry ${ledger.id}"
            )
        }
    }

    override suspend fun saveVehicle(farm: FarmWorkspace, role: FarmRole, vehicle: Vehicle): Result<Unit> = runCatching {
        val isNew = vehicle.id.isBlank()
        val id = if (isNew) newId() else vehicle.id
        val saved = vehicle.copy(
            id = id, ownerUid = farm.ownerUid, memberUids = farm.memberUids,
            createdAt = vehicle.createdAt ?: nowTs(), updatedAt = nowTs()
        )
        mutate { b ->
            val list = b.vehicles[farm.id].orEmpty().filterNot { it.id == id } + saved
            addAudit(
                b.copy(vehicles = b.vehicles + (farm.id to list)),
                farm, role, if (isNew) AuditAction.CREATE else AuditAction.UPDATE,
                "FLEET", id,
                "${if (isNew) "Added" else "Updated"} pickup '${saved.name}'",
                "Plate: ${saved.plateNumber}, Odo: ${saved.odometerKm} km"
            )
        }
    }

    override suspend fun saveVehicleLog(
        farm: FarmWorkspace,
        role: FarmRole,
        vehicle: Vehicle,
        log: VehicleLog,
        alsoPostExpense: Boolean
    ): Result<Unit> = runCatching {
        val id = newId()
        val saved = log.copy(
            id = id, ownerUid = farm.ownerUid, memberUids = farm.memberUids,
            vehicleId = vehicle.id, vehicleName = vehicle.name,
            createdAt = nowTs(), updatedAt = nowTs()
        )
        mutate { b ->
            var vehicles = b.vehicles[farm.id].orEmpty()
            if (saved.odometerKm > vehicle.odometerKm) {
                vehicles = vehicles.map {
                    if (it.id == vehicle.id) it.copy(odometerKm = saved.odometerKm, updatedAt = nowTs()) else it
                }
            }
            var ledgerList = b.ledgerEntries[farm.id].orEmpty()
            if (alsoPostExpense && saved.costAmount > 0) {
                val category = when (saved.typeEnum) {
                    VehicleLogType.FUEL -> "Fleet Fuel"
                    VehicleLogType.MAINTENANCE -> "Fleet Maintenance"
                    VehicleLogType.ROUTE -> "Fleet Route"
                }
                val entry = LedgerEntry(
                    id = newId(), ownerUid = farm.ownerUid, memberUids = farm.memberUids,
                    type = LedgerType.EXPENSE.name, category = category,
                    partyName = vehicle.name, date = saved.date,
                    subtotal = saved.costAmount, taxAmount = 0.0, totalAmount = saved.costAmount,
                    paymentStatus = PaymentStatus.PAID.name,
                    notes = "${saved.typeEnum.name}: ${saved.serviceTitle.ifBlank { "${saved.origin}->${saved.destination}" }}",
                    createdByUid = session.uid, createdAt = nowTs(), updatedAt = nowTs()
                )
                ledgerList = listOf(entry) + ledgerList
            }
            val updated = b.copy(
                vehicles = b.vehicles + (farm.id to vehicles),
                vehicleLogs = b.vehicleLogs + (farm.id to (listOf(saved) + b.vehicleLogs[farm.id].orEmpty())),
                ledgerEntries = b.ledgerEntries + (farm.id to ledgerList)
            )
            addAudit(
                updated, farm, role, AuditAction.CREATE, "FLEET", id,
                "${saved.typeEnum.name} log for '${vehicle.name}' (₹${saved.costAmount})",
                "Odo: ${saved.odometerKm} km, Fuel: ${saved.fuelLiters}L"
            )
        }
    }

    override suspend fun saveLedgerEntry(
        farm: FarmWorkspace,
        role: FarmRole,
        entry: LedgerEntry,
        linkedItem: InventoryItem?
    ): Result<Unit> = runCatching {
        val isNew = entry.id.isBlank()
        val id = if (isNew) newId() else entry.id
        val total = (entry.subtotal + entry.taxAmount).coerceAtLeast(0.0)
        val saved = entry.copy(
            id = id, ownerUid = farm.ownerUid, memberUids = farm.memberUids,
            totalAmount = total,
            linkedItemId = linkedItem?.id ?: entry.linkedItemId,
            linkedItemName = linkedItem?.name ?: entry.linkedItemName,
            createdByUid = entry.createdByUid.ifBlank { session.uid },
            createdAt = entry.createdAt ?: nowTs(), updatedAt = nowTs()
        )
        mutate { b ->
            var items = b.inventoryItems[farm.id].orEmpty()
            var invLogs = b.inventoryLogs[farm.id].orEmpty()
            if (isNew && linkedItem != null && entry.quantity > 0) {
                val delta = when (entry.typeEnum) {
                    LedgerType.SALE -> -entry.quantity
                    LedgerType.PURCHASE -> entry.quantity
                    LedgerType.EXPENSE -> 0.0
                }
                if (delta != 0.0) {
                    items = items.map {
                        if (it.id == linkedItem.id) it.copy(
                            currentStock = (it.currentStock + delta).coerceAtLeast(0.0),
                            updatedAt = nowTs()
                        ) else it
                    }
                    invLogs = listOf(
                        InventoryLog(
                            id = newId(), ownerUid = farm.ownerUid, memberUids = farm.memberUids,
                            itemId = linkedItem.id, itemName = linkedItem.name,
                            type = if (entry.typeEnum == LedgerType.SALE) InventoryLogType.SALE.name else InventoryLogType.IN.name,
                            quantity = entry.quantity,
                            unitPrice = if (entry.quantity > 0) entry.subtotal / entry.quantity else 0.0,
                            reason = "${entry.typeEnum.name}: ${entry.partyName}",
                            date = entry.date, createdByUid = session.uid, createdAt = nowTs()
                        )
                    ) + invLogs
                }
            }
            val list = b.ledgerEntries[farm.id].orEmpty().filterNot { it.id == id } + saved
            val updated = b.copy(
                inventoryItems = b.inventoryItems + (farm.id to items),
                inventoryLogs = b.inventoryLogs + (farm.id to invLogs),
                ledgerEntries = b.ledgerEntries + (farm.id to list)
            )
            addAudit(
                updated, farm, role, if (isNew) AuditAction.CREATE else AuditAction.UPDATE,
                "LEDGER", id,
                "${saved.typeEnum.name} ₹$total (${saved.partyName})",
                "Category: ${saved.category}, Tax: ₹${saved.taxAmount}, Status: ${saved.paymentStatus}"
            )
        }
    }

    override suspend fun deleteDocument(
        farm: FarmWorkspace,
        collection: String,
        docId: String,
        module: String,
        summary: String
    ): Result<Unit> = runCatching {
        mutate { b ->
            val updated = when (collection) {
                "plots" -> b.copy(plots = b.plots + (farm.id to b.plots[farm.id].orEmpty().filterNot { it.id == docId }))
                "inventoryItems" -> b.copy(inventoryItems = b.inventoryItems + (farm.id to b.inventoryItems[farm.id].orEmpty().filterNot { it.id == docId }))
                "workers" -> b.copy(workers = b.workers + (farm.id to b.workers[farm.id].orEmpty().filterNot { it.id == docId }))
                "vehicles" -> b.copy(vehicles = b.vehicles + (farm.id to b.vehicles[farm.id].orEmpty().filterNot { it.id == docId }))
                "vehicleLogs" -> b.copy(vehicleLogs = b.vehicleLogs + (farm.id to b.vehicleLogs[farm.id].orEmpty().filterNot { it.id == docId }))
                "ledgerEntries" -> b.copy(ledgerEntries = b.ledgerEntries + (farm.id to b.ledgerEntries[farm.id].orEmpty().filterNot { it.id == docId }))
                else -> b
            }
            addAudit(updated, farm, FarmRole.OWNER, AuditAction.DELETE, module, docId, summary, "Deleted document")
        }
    }

    // ---- JSON Backup & Restore ----
    suspend fun exportBackupJson(): Result<String> = runCatching {
        withContext(Dispatchers.IO) {
            val root = serializeBundle(state.value)
            root.put("backupVersion", 1)
            root.put("app", "PangadanFarm")
            root.put("exportedAtMillis", System.currentTimeMillis())
            root.toString(2)
        }
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> = runCatching {
        require(rawJson.isNotBlank()) { "Backup file is empty" }
        val root = JSONObject(rawJson)
        require(root.has("farms")) { "Invalid backup file: missing farms data" }
        val parsed = parseBundle(root)
        val ownerUid = session.ownerUid
        val memberList = listOf(ownerUid, session.uid).distinct()
        val rebound = parsed.copy(
            farms = parsed.farms.map { f ->
                f.copy(
                    ownerUid = ownerUid,
                    ownerEmail = f.ownerEmail.ifBlank { session.pseudoEmail },
                    ownerName = f.ownerName.ifBlank { session.displayName },
                    memberUids = (f.memberUids + memberList).distinct()
                )
            },
            plots = parsed.plots.mapValues { (_, list) -> list.map { it.copy(ownerUid = ownerUid, memberUids = memberList) } },
            inventoryItems = parsed.inventoryItems.mapValues { (_, list) -> list.map { it.copy(ownerUid = ownerUid, memberUids = memberList) } },
            inventoryLogs = parsed.inventoryLogs.mapValues { (_, list) -> list.map { it.copy(ownerUid = ownerUid, memberUids = memberList) } },
            workers = parsed.workers.mapValues { (_, list) -> list.map { it.copy(ownerUid = ownerUid, memberUids = memberList) } },
            attendance = parsed.attendance.mapValues { (_, list) -> list.map { it.copy(ownerUid = ownerUid, memberUids = memberList) } },
            payrollRuns = parsed.payrollRuns.mapValues { (_, list) -> list.map { it.copy(ownerUid = ownerUid, memberUids = memberList) } },
            vehicles = parsed.vehicles.mapValues { (_, list) -> list.map { it.copy(ownerUid = ownerUid, memberUids = memberList) } },
            vehicleLogs = parsed.vehicleLogs.mapValues { (_, list) -> list.map { it.copy(ownerUid = ownerUid, memberUids = memberList) } },
            ledgerEntries = parsed.ledgerEntries.mapValues { (_, list) -> list.map { it.copy(ownerUid = ownerUid, memberUids = memberList) } },
            auditLogs = parsed.auditLogs.mapValues { (_, list) -> list.map { it.copy(ownerUid = ownerUid, memberUids = memberList) } }
        )
        mutate { rebound }
        rebound.plots.values.sumOf { it.size } +
            rebound.inventoryItems.values.sumOf { it.size } +
            rebound.workers.values.sumOf { it.size } +
            rebound.attendance.values.sumOf { it.size } +
            rebound.vehicles.values.sumOf { it.size } +
            rebound.ledgerEntries.values.sumOf { it.size }
    }

    // ---- JSON Persistence ----
    private fun loadBundle(): LocalFarmBundle {
        return try {
            if (!storageFile.exists()) return LocalFarmBundle()
            parseBundle(JSONObject(storageFile.readText()))
        } catch (_: Exception) {
            LocalFarmBundle()
        }
    }

    private fun parseBundle(root: JSONObject): LocalFarmBundle {
        return LocalFarmBundle(
                farms = root.optJSONArray("farms").mapObjects { j ->
                    FarmWorkspace(
                        id = j.optString("id"),
                        name = j.optString("name"),
                        ownerUid = j.optString("ownerUid"),
                        ownerEmail = j.optString("ownerEmail"),
                        ownerName = j.optString("ownerName"),
                        memberUids = j.optJSONArray("memberUids").toStringList(),
                        currency = j.optString("currency", "INR"),
                        defaultLanguage = j.optString("defaultLanguage", "en"),
                        lowStockThreshold = j.optDouble("lowStockThreshold", 10.0)
                    )
                },
                plots = root.optJSONObject("plots").toGroupedMap { j ->
                    CropPlot(
                        id = j.optString("id"), ownerUid = j.optString("ownerUid"),
                        memberUids = j.optJSONArray("memberUids").toStringList(),
                        name = j.optString("name"), variety = j.optString("variety"),
                        areaAcres = j.optDouble("areaAcres"), plantedDate = j.optString("plantedDate"),
                        stage = j.optString("stage"), bunchCount = j.optLong("bunchCount"),
                        expectedHarvestDate = j.optString("expectedHarvestDate"), notes = j.optString("notes")
                    )
                },
                inventoryItems = root.optJSONObject("inventoryItems").toGroupedMap { j ->
                    InventoryItem(
                        id = j.optString("id"), ownerUid = j.optString("ownerUid"),
                        memberUids = j.optJSONArray("memberUids").toStringList(),
                        name = j.optString("name"), category = j.optString("category"),
                        unit = j.optString("unit"), currentStock = j.optDouble("currentStock"),
                        lowStockThreshold = j.optDouble("lowStockThreshold"),
                        avgUnitCost = j.optDouble("avgUnitCost"), notes = j.optString("notes")
                    )
                },
                inventoryLogs = root.optJSONObject("inventoryLogs").toGroupedMap { j ->
                    InventoryLog(
                        id = j.optString("id"), ownerUid = j.optString("ownerUid"),
                        memberUids = j.optJSONArray("memberUids").toStringList(),
                        itemId = j.optString("itemId"), itemName = j.optString("itemName"),
                        type = j.optString("type"), quantity = j.optDouble("quantity"),
                        unitPrice = j.optDouble("unitPrice"), reason = j.optString("reason"),
                        date = j.optString("date"), createdByUid = j.optString("createdByUid")
                    )
                },
                workers = root.optJSONObject("workers").toGroupedMap { j ->
                    Worker(
                        id = j.optString("id"), ownerUid = j.optString("ownerUid"),
                        memberUids = j.optJSONArray("memberUids").toStringList(),
                        name = j.optString("name"), phone = j.optString("phone"),
                        roleTitle = j.optString("roleTitle"), dailyWage = j.optDouble("dailyWage"),
                        active = j.optBoolean("active", true), notes = j.optString("notes")
                    )
                },
                attendance = root.optJSONObject("attendance").toGroupedMap { j ->
                    AttendanceRecord(
                        id = j.optString("id"), ownerUid = j.optString("ownerUid"),
                        memberUids = j.optJSONArray("memberUids").toStringList(),
                        workerId = j.optString("workerId"), workerName = j.optString("workerName"),
                        date = j.optString("date"), status = j.optString("status"),
                        task = j.optString("task"), overtimeHours = j.optDouble("overtimeHours"),
                        advancePaid = j.optDouble("advancePaid"), dailyWageSnapshot = j.optDouble("dailyWageSnapshot")
                    )
                },
                payrollRuns = root.optJSONObject("payrollRuns").toGroupedMap { j ->
                    PayrollRun(
                        id = j.optString("id"), ownerUid = j.optString("ownerUid"),
                        memberUids = j.optJSONArray("memberUids").toStringList(),
                        periodLabel = j.optString("periodLabel"), startDate = j.optString("startDate"),
                        endDate = j.optString("endDate"), totalGross = j.optDouble("totalGross"),
                        totalOvertime = j.optDouble("totalOvertime"), totalAdvances = j.optDouble("totalAdvances"),
                        totalNet = j.optDouble("totalNet"), workerCount = j.optLong("workerCount"),
                        status = j.optString("status"), breakdownLines = j.optJSONArray("breakdownLines").toStringList(),
                        notes = j.optString("notes")
                    )
                },
                vehicles = root.optJSONObject("vehicles").toGroupedMap { j ->
                    Vehicle(
                        id = j.optString("id"), ownerUid = j.optString("ownerUid"),
                        memberUids = j.optJSONArray("memberUids").toStringList(),
                        name = j.optString("name"), plateNumber = j.optString("plateNumber"),
                        odometerKm = j.optDouble("odometerKm"), nextServiceKm = j.optDouble("nextServiceKm"),
                        nextServiceDate = j.optString("nextServiceDate"),
                        insuranceDueDate = j.optString("insuranceDueDate"),
                        fitnessDueDate = j.optString("fitnessDueDate"),
                        fuelType = j.optString("fuelType"), notes = j.optString("notes")
                    )
                },
                vehicleLogs = root.optJSONObject("vehicleLogs").toGroupedMap { j ->
                    VehicleLog(
                        id = j.optString("id"), ownerUid = j.optString("ownerUid"),
                        memberUids = j.optJSONArray("memberUids").toStringList(),
                        vehicleId = j.optString("vehicleId"), vehicleName = j.optString("vehicleName"),
                        type = j.optString("type"), date = j.optString("date"),
                        odometerKm = j.optDouble("odometerKm"), distanceKm = j.optDouble("distanceKm"),
                        fuelLiters = j.optDouble("fuelLiters"), costAmount = j.optDouble("costAmount"),
                        origin = j.optString("origin"), destination = j.optString("destination"),
                        driverName = j.optString("driverName"), loadSummary = j.optString("loadSummary"),
                        serviceTitle = j.optString("serviceTitle"), notes = j.optString("notes")
                    )
                },
                ledgerEntries = root.optJSONObject("ledgerEntries").toGroupedMap { j ->
                    LedgerEntry(
                        id = j.optString("id"), ownerUid = j.optString("ownerUid"),
                        memberUids = j.optJSONArray("memberUids").toStringList(),
                        type = j.optString("type"), category = j.optString("category"),
                        partyName = j.optString("partyName"), date = j.optString("date"),
                        subtotal = j.optDouble("subtotal"), taxAmount = j.optDouble("taxAmount"),
                        totalAmount = j.optDouble("totalAmount"), paymentStatus = j.optString("paymentStatus"),
                        linkedItemId = j.optString("linkedItemId"), linkedItemName = j.optString("linkedItemName"),
                        quantity = j.optDouble("quantity"), notes = j.optString("notes"),
                        createdByUid = j.optString("createdByUid")
                    )
                },
                auditLogs = root.optJSONObject("auditLogs").toGroupedMap { j ->
                    AuditLog(
                        id = j.optString("id"), ownerUid = j.optString("ownerUid"),
                        memberUids = j.optJSONArray("memberUids").toStringList(),
                        actorUid = j.optString("actorUid"), actorName = j.optString("actorName"),
                        actorEmail = j.optString("actorEmail"), actorRole = j.optString("actorRole"),
                        action = j.optString("action"), module = j.optString("module"),
                        targetId = j.optString("targetId"), summary = j.optString("summary"),
                        changes = j.optString("changes"),
                        timestamp = Timestamp(Date(j.optLong("tsMillis", System.currentTimeMillis())))
                    )
                }
            )
    }

    private fun persistBundle(b: LocalFarmBundle) {
        val root = serializeBundle(b)
        val tmp = File(storageFile.parentFile, "${storageFile.name}.tmp")
        tmp.writeText(root.toString())
        if (!tmp.renameTo(storageFile)) {
            storageFile.writeText(root.toString())
            tmp.delete()
        }
    }

    private fun serializeBundle(b: LocalFarmBundle): JSONObject {
        val root = JSONObject()
        root.put("farms", JSONArray().apply {
            b.farms.forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id); put("name", f.name); put("ownerUid", f.ownerUid)
                    put("ownerEmail", f.ownerEmail); put("ownerName", f.ownerName)
                    put("memberUids", JSONArray(f.memberUids))
                    put("currency", f.currency); put("defaultLanguage", f.defaultLanguage)
                    put("lowStockThreshold", f.lowStockThreshold)
                })
            }
        })
        root.put("plots", b.plots.toJsonObject { p ->
            JSONObject().apply {
                put("id", p.id); put("ownerUid", p.ownerUid); put("memberUids", JSONArray(p.memberUids))
                put("name", p.name); put("variety", p.variety); put("areaAcres", p.areaAcres)
                put("plantedDate", p.plantedDate); put("stage", p.stage); put("bunchCount", p.bunchCount)
                put("expectedHarvestDate", p.expectedHarvestDate); put("notes", p.notes)
            }
        })
        root.put("inventoryItems", b.inventoryItems.toJsonObject { i ->
            JSONObject().apply {
                put("id", i.id); put("ownerUid", i.ownerUid); put("memberUids", JSONArray(i.memberUids))
                put("name", i.name); put("category", i.category); put("unit", i.unit)
                put("currentStock", i.currentStock); put("lowStockThreshold", i.lowStockThreshold)
                put("avgUnitCost", i.avgUnitCost); put("notes", i.notes)
            }
        })
        root.put("inventoryLogs", b.inventoryLogs.toJsonObject { l ->
            JSONObject().apply {
                put("id", l.id); put("ownerUid", l.ownerUid); put("memberUids", JSONArray(l.memberUids))
                put("itemId", l.itemId); put("itemName", l.itemName); put("type", l.type)
                put("quantity", l.quantity); put("unitPrice", l.unitPrice); put("reason", l.reason)
                put("date", l.date); put("createdByUid", l.createdByUid)
            }
        })
        root.put("workers", b.workers.toJsonObject { w ->
            JSONObject().apply {
                put("id", w.id); put("ownerUid", w.ownerUid); put("memberUids", JSONArray(w.memberUids))
                put("name", w.name); put("phone", w.phone); put("roleTitle", w.roleTitle)
                put("dailyWage", w.dailyWage); put("active", w.active); put("notes", w.notes)
            }
        })
        root.put("attendance", b.attendance.toJsonObject { a ->
            JSONObject().apply {
                put("id", a.id); put("ownerUid", a.ownerUid); put("memberUids", JSONArray(a.memberUids))
                put("workerId", a.workerId); put("workerName", a.workerName); put("date", a.date)
                put("status", a.status); put("task", a.task); put("overtimeHours", a.overtimeHours)
                put("advancePaid", a.advancePaid); put("dailyWageSnapshot", a.dailyWageSnapshot)
            }
        })
        root.put("payrollRuns", b.payrollRuns.toJsonObject { r ->
            JSONObject().apply {
                put("id", r.id); put("ownerUid", r.ownerUid); put("memberUids", JSONArray(r.memberUids))
                put("periodLabel", r.periodLabel); put("startDate", r.startDate); put("endDate", r.endDate)
                put("totalGross", r.totalGross); put("totalOvertime", r.totalOvertime)
                put("totalAdvances", r.totalAdvances); put("totalNet", r.totalNet)
                put("workerCount", r.workerCount); put("status", r.status)
                put("breakdownLines", JSONArray(r.breakdownLines)); put("notes", r.notes)
            }
        })
        root.put("vehicles", b.vehicles.toJsonObject { v ->
            JSONObject().apply {
                put("id", v.id); put("ownerUid", v.ownerUid); put("memberUids", JSONArray(v.memberUids))
                put("name", v.name); put("plateNumber", v.plateNumber); put("odometerKm", v.odometerKm)
                put("nextServiceKm", v.nextServiceKm); put("nextServiceDate", v.nextServiceDate)
                put("insuranceDueDate", v.insuranceDueDate); put("fitnessDueDate", v.fitnessDueDate)
                put("fuelType", v.fuelType); put("notes", v.notes)
            }
        })
        root.put("vehicleLogs", b.vehicleLogs.toJsonObject { v ->
            JSONObject().apply {
                put("id", v.id); put("ownerUid", v.ownerUid); put("memberUids", JSONArray(v.memberUids))
                put("vehicleId", v.vehicleId); put("vehicleName", v.vehicleName); put("type", v.type)
                put("date", v.date); put("odometerKm", v.odometerKm); put("distanceKm", v.distanceKm)
                put("fuelLiters", v.fuelLiters); put("costAmount", v.costAmount)
                put("origin", v.origin); put("destination", v.destination); put("driverName", v.driverName)
                put("loadSummary", v.loadSummary); put("serviceTitle", v.serviceTitle); put("notes", v.notes)
            }
        })
        root.put("ledgerEntries", b.ledgerEntries.toJsonObject { e ->
            JSONObject().apply {
                put("id", e.id); put("ownerUid", e.ownerUid); put("memberUids", JSONArray(e.memberUids))
                put("type", e.type); put("category", e.category); put("partyName", e.partyName)
                put("date", e.date); put("subtotal", e.subtotal); put("taxAmount", e.taxAmount)
                put("totalAmount", e.totalAmount); put("paymentStatus", e.paymentStatus)
                put("linkedItemId", e.linkedItemId); put("linkedItemName", e.linkedItemName)
                put("quantity", e.quantity); put("notes", e.notes); put("createdByUid", e.createdByUid)
            }
        })
        root.put("auditLogs", b.auditLogs.toJsonObject { a ->
            JSONObject().apply {
                put("id", a.id); put("ownerUid", a.ownerUid); put("memberUids", JSONArray(a.memberUids))
                put("actorUid", a.actorUid); put("actorName", a.actorName); put("actorEmail", a.actorEmail)
                put("actorRole", a.actorRole); put("action", a.action); put("module", a.module)
                put("targetId", a.targetId); put("summary", a.summary); put("changes", a.changes)
                put("tsMillis", a.timestamp?.toDate()?.time ?: System.currentTimeMillis())
            }
        })

        return root
    }

    private fun <T> JSONArray?.mapObjects(mapper: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        return buildList { for (i in 0 until length()) add(mapper(getJSONObject(i))) }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList { for (i in 0 until length()) add(optString(i)) }
    }

    private fun <T> JSONObject?.toGroupedMap(mapper: (JSONObject) -> T): Map<String, List<T>> {
        if (this == null) return emptyMap()
        val result = mutableMapOf<String, List<T>>()
        val iter = keys()
        while (iter.hasNext()) {
            val k = iter.next()
            result[k] = optJSONArray(k).mapObjects(mapper)
        }
        return result
    }

    private fun <T> Map<String, List<T>>.toJsonObject(mapper: (T) -> JSONObject): JSONObject {
        val obj = JSONObject()
        forEach { (k, list) ->
            val arr = JSONArray()
            list.forEach { arr.put(mapper(it)) }
            obj.put(k, arr)
        }
        return obj
    }
}
