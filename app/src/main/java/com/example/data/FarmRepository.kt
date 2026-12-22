package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class FarmRepository(
    private val db: FirebaseFirestore
) : FarmDataSource {
    private val auth get() = Firebase.auth

    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun actorInfo(role: FarmRole): Triple<String, String, String> {
        val u = auth.currentUser
        val name = (u?.displayName?.takeIf { it.isNotBlank() }
            ?: u?.email?.substringBefore("@")
            ?: if (role == FarmRole.OWNER) "Owner" else "Manager").take(80)
        val email = (u?.email ?: "unknown@farm.local").lowercase(Locale.US).take(120)
        return Triple(requireUid(), name, email)
    }

    private fun appendAudit(
        batch: WriteBatch,
        farm: FarmWorkspace,
        role: FarmRole,
        action: AuditAction,
        module: String,
        targetId: String,
        summary: String,
        changes: String
    ) {
        val (uid, name, email) = actorInfo(role)
        val auditRef = db.collection("farms").document(farm.id).collection("auditLogs").document()
        val data = mapOf(
            "ownerUid" to farm.ownerUid,
            "memberUids" to farm.memberUids.ifEmpty { listOf(farm.ownerUid) },
            "actorUid" to uid,
            "actorName" to name,
            "actorEmail" to email,
            "actorRole" to role.name,
            "action" to action.name,
            "module" to module.take(40),
            "targetId" to targetId.take(128),
            "summary" to summary.take(200),
            "changes" to changes.take(600),
            "timestamp" to FieldValue.serverTimestamp()
        )
        batch.set(auditRef, data)
    }

    // ---- Farm Workspace Discovery & RBAC ----
    override fun observeAccessibleFarms(userId: String, userEmail: String?): Flow<List<FarmWorkspace>> {
        val memberFlow = db.collection("farms")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snap -> snap.toObjects(FarmWorkspace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                logIfFirestoreError(error, OperationType.LIST, "farms")
                throw error
            }

        val emailLower = userEmail?.trim()?.lowercase(Locale.US).orEmpty()
        val emailVerified = auth.currentUser?.isEmailVerified == true
        if (emailLower.isBlank() || !emailVerified) return memberFlow

        val invitedFlow = db.collection("farms")
            .whereArrayContains("managerEmails", emailLower)
            .snapshots()
            .map { snap -> snap.toObjects(FarmWorkspace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch {
                emit(emptyList())
            }

        return combine(memberFlow, invitedFlow) { memberFarms, invitedFarms ->
            (memberFarms + invitedFarms).distinctBy { it.id }
        }
    }

    override suspend fun createFarmWorkspace(name: String, defaultLang: AppLanguage): Result<FarmWorkspace> {
        val path = "farms"
        return try {
            val uid = requireUid()
            val user = auth.currentUser
            val email = (user?.email ?: "").lowercase(Locale.US).ifBlank { "owner@pangadan.farm" }
            val ownerName = (user?.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore("@")).take(80)
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Farm name is required" }

            val docRef = db.collection("farms").document()
            val payload = mapOf(
                "name" to cleanName,
                "ownerUid" to uid,
                "ownerEmail" to email.take(120),
                "ownerName" to ownerName,
                "managerEmails" to emptyList<String>(),
                "managerUids" to emptyList<String>(),
                "memberUids" to listOf(uid),
                "currency" to "INR",
                "defaultLanguage" to defaultLang.code,
                "lowStockThreshold" to 10.0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            batch.set(docRef, payload)
            val createdFarm = FarmWorkspace(
                id = docRef.id,
                name = cleanName,
                ownerUid = uid,
                ownerEmail = email,
                ownerName = ownerName,
                memberUids = listOf(uid),
                defaultLanguage = defaultLang.code
            )
            appendAudit(
                batch = batch,
                farm = createdFarm,
                role = FarmRole.OWNER,
                action = AuditAction.CREATE,
                module = "WORKSPACE",
                targetId = docRef.id,
                summary = "Created farm workspace '$cleanName'",
                changes = "Owner: $ownerName ($email)"
            )
            batch.commit().await()
            Result.success(createdFarm)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun joinInvitedFarm(farm: FarmWorkspace): Result<Unit> {
        val path = "farms/${farm.id}"
        return try {
            val uid = requireUid()
            val newManagers = (farm.managerUids + uid).distinct()
            val newMembers = (farm.memberUids + uid).distinct()
            db.collection("farms").document(farm.id).update(
                mapOf(
                    "managerUids" to newManagers,
                    "memberUids" to newMembers,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val updatedFarm = farm.copy(managerUids = newManagers, memberUids = newMembers)
            val batch = db.batch()
            appendAudit(
                batch = batch,
                farm = updatedFarm,
                role = FarmRole.MANAGER,
                action = AuditAction.ROLE_CHANGE,
                module = "ACCESS",
                targetId = uid,
                summary = "Manager joined workspace '${farm.name}'",
                changes = "Joined memberUids"
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateFarmSettings(farm: FarmWorkspace, newName: String, language: AppLanguage): Result<Unit> {
        val path = "farms/${farm.id}"
        return try {
            val clean = newName.trim().take(80)
            require(clean.isNotEmpty()) { "Farm name required" }
            val batch = db.batch()
            val ref = db.collection("farms").document(farm.id)
            batch.update(
                ref,
                mapOf(
                    "name" to clean,
                    "defaultLanguage" to language.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            appendAudit(
                batch, farm, FarmRole.OWNER, AuditAction.UPDATE, "SETTINGS", farm.id,
                "Updated farm settings",
                "name: ${farm.name} -> $clean, lang: ${farm.defaultLanguage} -> ${language.code}"
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun addManagerEmail(farm: FarmWorkspace, emailRaw: String): Result<Unit> {
        val path = "farms/${farm.id}"
        return try {
            val clean = emailRaw.trim().lowercase(Locale.US)
            require(clean.contains("@") && clean.contains(".") && clean.length <= 120) { "Enter a valid email address" }
            val updated = (farm.managerEmails + clean).distinct().take(10)
            val batch = db.batch()
            batch.update(
                db.collection("farms").document(farm.id),
                mapOf(
                    "managerEmails" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            appendAudit(
                batch, farm, FarmRole.OWNER, AuditAction.ROLE_CHANGE, "ACCESS", farm.id,
                "Added manager invite: $clean",
                "managerEmails -> ${updated.joinToString()}"
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun removeManagerEmail(farm: FarmWorkspace, emailRaw: String): Result<Unit> {
        val path = "farms/${farm.id}"
        return try {
            val clean = emailRaw.trim().lowercase(Locale.US)
            val updated = farm.managerEmails.filterNot { it.equals(clean, ignoreCase = true) }
            val batch = db.batch()
            batch.update(
                db.collection("farms").document(farm.id),
                mapOf(
                    "managerEmails" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            appendAudit(
                batch, farm, FarmRole.OWNER, AuditAction.ROLE_CHANGE, "ACCESS", farm.id,
                "Removed manager invite: $clean",
                "managerEmails -> ${updated.joinToString()}"
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Real-time Subcollection Observers ----
    private inline fun <reified T> observeSubcollection(
        farmId: String,
        collection: String,
        userId: String
    ): Flow<List<T>> = db.collection("farms").document(farmId).collection(collection)
        .whereArrayContains("memberUids", userId)
        .snapshots()
        .map { snap -> snap.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
            logIfFirestoreError(error, OperationType.LIST, "farms/$farmId/$collection")
            throw error
        }

    override fun observePlots(farmId: String, uid: String): Flow<List<CropPlot>> =
        observeSubcollection(farmId, "plots", uid)

    override fun observeInventoryItems(farmId: String, uid: String): Flow<List<InventoryItem>> =
        observeSubcollection(farmId, "inventoryItems", uid)

    override fun observeInventoryLogs(farmId: String, uid: String): Flow<List<InventoryLog>> =
        observeSubcollection(farmId, "inventoryLogs", uid)

    override fun observeWorkers(farmId: String, uid: String): Flow<List<Worker>> =
        observeSubcollection(farmId, "workers", uid)

    override fun observeAttendance(farmId: String, uid: String): Flow<List<AttendanceRecord>> =
        observeSubcollection(farmId, "attendance", uid)

    override fun observePayrollRuns(farmId: String, uid: String): Flow<List<PayrollRun>> =
        observeSubcollection(farmId, "payrollRuns", uid)

    override fun observeVehicles(farmId: String, uid: String): Flow<List<Vehicle>> =
        observeSubcollection(farmId, "vehicles", uid)

    override fun observeVehicleLogs(farmId: String, uid: String): Flow<List<VehicleLog>> =
        observeSubcollection(farmId, "vehicleLogs", uid)

    override fun observeLedgerEntries(farmId: String, uid: String): Flow<List<LedgerEntry>> =
        observeSubcollection(farmId, "ledgerEntries", uid)

    override fun observeAuditLogs(farmId: String, uid: String, isOwner: Boolean): Flow<List<AuditLog>> {
        val field = if (isOwner) "ownerUid" else "actorUid"
        return db.collection("farms").document(farmId).collection("auditLogs")
            .whereEqualTo(field, uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.timestamp?.seconds ?: 0L }
            }
            .catch { error ->
                logIfFirestoreError(error, OperationType.LIST, "farms/$farmId/auditLogs")
                throw error
            }
    }

    // ---- Plots CRUD + Atomic Harvest ----
    override suspend fun savePlot(farm: FarmWorkspace, role: FarmRole, plot: CropPlot): Result<Unit> {
        val path = "farms/${farm.id}/plots"
        return try {
            val isNew = plot.id.isBlank()
            val ref = if (isNew) db.collection("farms").document(farm.id).collection("plots").document()
            else db.collection("farms").document(farm.id).collection("plots").document(plot.id)
            val batch = db.batch()
            if (isNew) {
                val payload = mapOf(
                    "ownerUid" to farm.ownerUid,
                    "memberUids" to farm.memberUids,
                    "name" to plot.name.trim().take(80),
                    "variety" to plot.variety.trim().take(60),
                    "areaAcres" to plot.areaAcres.coerceAtLeast(0.0),
                    "plantedDate" to plot.plantedDate.trim().take(20),
                    "stage" to plot.stageEnum.name,
                    "bunchCount" to plot.bunchCount.coerceAtLeast(0L),
                    "expectedHarvestDate" to plot.expectedHarvestDate.trim().take(20),
                    "notes" to plot.notes.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(ref, payload)
                appendAudit(
                    batch, farm, role, AuditAction.CREATE, "PLOTS", ref.id,
                    "Added plot '${plot.name}'",
                    "Variety: ${plot.variety}, Bunches: ${plot.bunchCount}, Stage: ${plot.stage}"
                )
            } else {
                batch.update(
                    ref,
                    mapOf(
                        "name" to plot.name.trim().take(80),
                        "variety" to plot.variety.trim().take(60),
                        "areaAcres" to plot.areaAcres.coerceAtLeast(0.0),
                        "plantedDate" to plot.plantedDate.trim().take(20),
                        "stage" to plot.stageEnum.name,
                        "bunchCount" to plot.bunchCount.coerceAtLeast(0L),
                        "expectedHarvestDate" to plot.expectedHarvestDate.trim().take(20),
                        "notes" to plot.notes.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                appendAudit(
                    batch, farm, role, AuditAction.UPDATE, "PLOTS", ref.id,
                    "Updated plot '${plot.name}'",
                    "Stage: ${plot.stage}, Bunches: ${plot.bunchCount}"
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteDocument(
        farm: FarmWorkspace,
        collection: String,
        docId: String,
        module: String,
        summary: String
    ): Result<Unit> {
        val path = "farms/${farm.id}/$collection/$docId"
        return try {
            val batch = db.batch()
            batch.delete(db.collection("farms").document(farm.id).collection(collection).document(docId))
            appendAudit(batch, farm, FarmRole.OWNER, AuditAction.DELETE, module, docId, summary, "Deleted document")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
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
    ): Result<Unit> {
        val path = "farms/${farm.id}/plots/${plot.id}"
        return try {
            val uid = requireUid()
            require(qty > 0) { "Harvest quantity must be positive" }
            val batch = db.batch()
            val itemRef = if (targetItem != null) {
                db.collection("farms").document(farm.id).collection("inventoryItems").document(targetItem.id)
            } else {
                db.collection("farms").document(farm.id).collection("inventoryItems").document()
            }
            val itemName = targetItem?.name ?: "${plot.variety} Bunches".take(80)
            if (targetItem != null) {
                batch.update(
                    itemRef,
                    mapOf(
                        "currentStock" to (targetItem.currentStock + qty).coerceAtLeast(0.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    itemRef,
                    mapOf(
                        "ownerUid" to farm.ownerUid,
                        "memberUids" to farm.memberUids,
                        "name" to itemName,
                        "category" to InventoryCategory.HARVEST.name,
                        "unit" to InventoryUnit.BUNCHES.name,
                        "currentStock" to qty,
                        "lowStockThreshold" to 10.0,
                        "avgUnitCost" to 0.0,
                        "notes" to "Auto-created from plot ${plot.name}",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val logRef = db.collection("farms").document(farm.id).collection("inventoryLogs").document()
            batch.set(
                logRef,
                mapOf(
                    "ownerUid" to farm.ownerUid,
                    "memberUids" to farm.memberUids,
                    "itemId" to itemRef.id,
                    "itemName" to itemName,
                    "type" to InventoryLogType.HARVEST.name,
                    "quantity" to qty,
                    "unitPrice" to (targetItem?.avgUnitCost ?: 0.0),
                    "reason" to reason.ifBlank { "Harvest from ${plot.name}" }.take(300),
                    "date" to date.take(20),
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            val newBunches = (plot.bunchCount - qty.toLong()).coerceAtLeast(0L)
            batch.update(
                db.collection("farms").document(farm.id).collection("plots").document(plot.id),
                mapOf(
                    "bunchCount" to newBunches,
                    "stage" to if (newBunches == 0L) PlotStage.HARVESTED.name else plot.stageEnum.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            appendAudit(
                batch, farm, role, AuditAction.CREATE, "HARVEST", logRef.id,
                "Harvested $qty from '${plot.name}'",
                "Item: $itemName (+$qty), remaining bunches: $newBunches"
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- Inventory CRUD + Stock Movement ----
    override suspend fun saveInventoryItem(farm: FarmWorkspace, role: FarmRole, item: InventoryItem): Result<Unit> {
        val path = "farms/${farm.id}/inventoryItems"
        return try {
            val isNew = item.id.isBlank()
            val ref = if (isNew) db.collection("farms").document(farm.id).collection("inventoryItems").document()
            else db.collection("farms").document(farm.id).collection("inventoryItems").document(item.id)
            val batch = db.batch()
            if (isNew) {
                batch.set(
                    ref,
                    mapOf(
                        "ownerUid" to farm.ownerUid,
                        "memberUids" to farm.memberUids,
                        "name" to item.name.trim().take(80),
                        "category" to item.categoryEnum.name,
                        "unit" to item.unitEnum.name,
                        "currentStock" to item.currentStock.coerceAtLeast(0.0),
                        "lowStockThreshold" to item.lowStockThreshold.coerceAtLeast(0.0),
                        "avgUnitCost" to item.avgUnitCost.coerceAtLeast(0.0),
                        "notes" to item.notes.trim().take(500),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                appendAudit(
                    batch, farm, role, AuditAction.CREATE, "INVENTORY", ref.id,
                    "Added item '${item.name}'",
                    "Category: ${item.category}, Stock: ${item.currentStock} ${item.unit}"
                )
            } else {
                batch.update(
                    ref,
                    mapOf(
                        "name" to item.name.trim().take(80),
                        "category" to item.categoryEnum.name,
                        "unit" to item.unitEnum.name,
                        "currentStock" to item.currentStock.coerceAtLeast(0.0),
                        "lowStockThreshold" to item.lowStockThreshold.coerceAtLeast(0.0),
                        "avgUnitCost" to item.avgUnitCost.coerceAtLeast(0.0),
                        "notes" to item.notes.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                appendAudit(
                    batch, farm, role, AuditAction.UPDATE, "INVENTORY", ref.id,
                    "Updated item '${item.name}'",
                    "Stock: ${item.currentStock} ${item.unit}"
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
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
    ): Result<Unit> {
        val path = "farms/${farm.id}/inventoryItems/${item.id}"
        return try {
            val uid = requireUid()
            require(qty > 0) { "Quantity must be positive" }
            val delta = when (type) {
                InventoryLogType.IN, InventoryLogType.HARVEST -> qty
                InventoryLogType.OUT, InventoryLogType.SALE, InventoryLogType.SPOILAGE -> -qty
            }
            val newStock = (item.currentStock + delta).coerceAtLeast(0.0)
            val batch = db.batch()
            val itemRef = db.collection("farms").document(farm.id).collection("inventoryItems").document(item.id)
            batch.update(
                itemRef,
                mapOf(
                    "currentStock" to newStock,
                    "avgUnitCost" to if (unitPrice > 0) unitPrice else item.avgUnitCost,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val logRef = db.collection("farms").document(farm.id).collection("inventoryLogs").document()
            batch.set(
                logRef,
                mapOf(
                    "ownerUid" to farm.ownerUid,
                    "memberUids" to farm.memberUids,
                    "itemId" to item.id,
                    "itemName" to item.name.take(80),
                    "type" to type.name,
                    "quantity" to qty,
                    "unitPrice" to unitPrice.coerceAtLeast(0.0),
                    "reason" to reason.trim().take(300),
                    "date" to date.take(20),
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            appendAudit(
                batch, farm, role, AuditAction.UPDATE, "INVENTORY", item.id,
                "${type.name} ${qty} ${item.unit} for '${item.name}'",
                "Stock: ${item.currentStock} -> $newStock"
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- Workers & Daily Attendance ----
    override suspend fun saveWorker(farm: FarmWorkspace, role: FarmRole, worker: Worker): Result<Unit> {
        val path = "farms/${farm.id}/workers"
        return try {
            val isNew = worker.id.isBlank()
            val ref = if (isNew) db.collection("farms").document(farm.id).collection("workers").document()
            else db.collection("farms").document(farm.id).collection("workers").document(worker.id)
            val batch = db.batch()
            if (isNew) {
                batch.set(
                    ref,
                    mapOf(
                        "ownerUid" to farm.ownerUid,
                        "memberUids" to farm.memberUids,
                        "name" to worker.name.trim().take(80),
                        "phone" to worker.phone.trim().take(30),
                        "roleTitle" to worker.roleTitle.trim().take(60),
                        "dailyWage" to worker.dailyWage.coerceAtLeast(0.0),
                        "active" to worker.active,
                        "notes" to worker.notes.trim().take(500),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                appendAudit(
                    batch, farm, role, AuditAction.CREATE, "WORKERS", ref.id,
                    "Added worker '${worker.name}'",
                    "Role: ${worker.roleTitle}, Wage: ₹${worker.dailyWage}/day"
                )
            } else {
                batch.update(
                    ref,
                    mapOf(
                        "name" to worker.name.trim().take(80),
                        "phone" to worker.phone.trim().take(30),
                        "roleTitle" to worker.roleTitle.trim().take(60),
                        "dailyWage" to worker.dailyWage.coerceAtLeast(0.0),
                        "active" to worker.active,
                        "notes" to worker.notes.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                appendAudit(
                    batch, farm, role, AuditAction.UPDATE, "WORKERS", ref.id,
                    "Updated worker '${worker.name}'",
                    "Wage: ₹${worker.dailyWage}/day, Active: ${worker.active}"
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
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
    ): Result<Unit> {
        val docId = "${date.replace("-", "")}_${worker.id}"
        val path = "farms/${farm.id}/attendance/$docId"
        return try {
            val ref = db.collection("farms").document(farm.id).collection("attendance").document(docId)
            val batch = db.batch()
            if (existing == null) {
                batch.set(
                    ref,
                    mapOf(
                        "ownerUid" to farm.ownerUid,
                        "memberUids" to farm.memberUids,
                        "workerId" to worker.id,
                        "workerName" to worker.name.take(80),
                        "date" to date.take(20),
                        "status" to status.name,
                        "task" to task.trim().take(200),
                        "overtimeHours" to overtimeHours.coerceAtLeast(0.0),
                        "advancePaid" to advancePaid.coerceAtLeast(0.0),
                        "dailyWageSnapshot" to worker.dailyWage.coerceAtLeast(0.0),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    ref,
                    mapOf(
                        "workerName" to worker.name.take(80),
                        "status" to status.name,
                        "task" to task.trim().take(200),
                        "overtimeHours" to overtimeHours.coerceAtLeast(0.0),
                        "advancePaid" to advancePaid.coerceAtLeast(0.0),
                        "dailyWageSnapshot" to worker.dailyWage.coerceAtLeast(0.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            appendAudit(
                batch, farm, role,
                if (existing == null) AuditAction.CREATE else AuditAction.UPDATE,
                "ATTENDANCE", docId,
                "${worker.name}: ${status.name} ($date)",
                "Task: $task, OT: ${overtimeHours}h, Adv: ₹$advancePaid"
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun markAllWorkersPresent(
        farm: FarmWorkspace,
        role: FarmRole,
        workers: List<Worker>,
        existingForDate: Map<String, AttendanceRecord>,
        date: String
    ): Result<Unit> {
        val path = "farms/${farm.id}/attendance"
        return try {
            val active = workers.filter { it.active }
            if (active.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            active.forEach { w ->
                val docId = "${date.replace("-", "")}_${w.id}"
                val ref = db.collection("farms").document(farm.id).collection("attendance").document(docId)
                val ex = existingForDate[w.id]
                if (ex == null) {
                    batch.set(
                        ref,
                        mapOf(
                            "ownerUid" to farm.ownerUid,
                            "memberUids" to farm.memberUids,
                            "workerId" to w.id,
                            "workerName" to w.name.take(80),
                            "date" to date.take(20),
                            "status" to AttendanceStatus.PRESENT.name,
                            "task" to "",
                            "overtimeHours" to 0.0,
                            "advancePaid" to 0.0,
                            "dailyWageSnapshot" to w.dailyWage.coerceAtLeast(0.0),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.update(
                        ref,
                        mapOf(
                            "status" to AttendanceStatus.PRESENT.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            appendAudit(
                batch, farm, role, AuditAction.UPDATE, "ATTENDANCE", date,
                "Bulk marked ${active.size} workers PRESENT",
                "Date: $date"
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- Payroll ----
    override suspend fun createPayrollRun(farm: FarmWorkspace, role: FarmRole, run: PayrollRun): Result<Unit> {
        val path = "farms/${farm.id}/payrollRuns"
        return try {
            val ref = db.collection("farms").document(farm.id).collection("payrollRuns").document()
            val status = if (role == FarmRole.OWNER) run.statusEnum.name else PayrollStatus.DRAFT.name
            val batch = db.batch()
            batch.set(
                ref,
                mapOf(
                    "ownerUid" to farm.ownerUid,
                    "memberUids" to farm.memberUids,
                    "periodLabel" to run.periodLabel.trim().take(80),
                    "startDate" to run.startDate.trim().take(20),
                    "endDate" to run.endDate.trim().take(20),
                    "totalGross" to run.totalGross.coerceAtLeast(0.0),
                    "totalOvertime" to run.totalOvertime.coerceAtLeast(0.0),
                    "totalAdvances" to run.totalAdvances.coerceAtLeast(0.0),
                    "totalNet" to run.totalNet.coerceAtLeast(0.0),
                    "workerCount" to run.workerCount.coerceAtLeast(0L),
                    "status" to status,
                    "breakdownLines" to run.breakdownLines.take(200),
                    "notes" to run.notes.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            appendAudit(
                batch, farm, role, AuditAction.CREATE, "PAYROLL", ref.id,
                "Created payroll '${run.periodLabel}' (₹${run.totalNet})",
                "${run.workerCount} workers, status: $status"
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun approveAndPostPayroll(farm: FarmWorkspace, run: PayrollRun, date: String): Result<Unit> {
        val path = "farms/${farm.id}/payrollRuns/${run.id}"
        return try {
            val uid = requireUid()
            val batch = db.batch()
            batch.update(
                db.collection("farms").document(farm.id).collection("payrollRuns").document(run.id),
                mapOf(
                    "status" to PayrollStatus.APPROVED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val ledgerRef = db.collection("farms").document(farm.id).collection("ledgerEntries").document()
            batch.set(
                ledgerRef,
                mapOf(
                    "ownerUid" to farm.ownerUid,
                    "memberUids" to farm.memberUids,
                    "type" to LedgerType.EXPENSE.name,
                    "category" to "Payroll",
                    "partyName" to "Farm Team (${run.workerCount} workers)",
                    "date" to date.take(20),
                    "subtotal" to run.totalNet.coerceAtLeast(0.0),
                    "taxAmount" to 0.0,
                    "totalAmount" to run.totalNet.coerceAtLeast(0.0),
                    "paymentStatus" to PaymentStatus.PAID.name,
                    "linkedItemId" to "",
                    "linkedItemName" to "",
                    "quantity" to 0.0,
                    "notes" to "Posted from payroll run: ${run.periodLabel}",
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            appendAudit(
                batch, farm, FarmRole.OWNER, AuditAction.APPROVE, "PAYROLL", run.id,
                "Approved payroll '${run.periodLabel}' & posted ₹${run.totalNet}",
                "DRAFT -> APPROVED; ledger entry ${ledgerRef.id}"
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Vehicles & Logs ----
    override suspend fun saveVehicle(farm: FarmWorkspace, role: FarmRole, vehicle: Vehicle): Result<Unit> {
        val path = "farms/${farm.id}/vehicles"
        return try {
            val isNew = vehicle.id.isBlank()
            val ref = if (isNew) db.collection("farms").document(farm.id).collection("vehicles").document()
            else db.collection("farms").document(farm.id).collection("vehicles").document(vehicle.id)
            val batch = db.batch()
            if (isNew) {
                batch.set(
                    ref,
                    mapOf(
                        "ownerUid" to farm.ownerUid,
                        "memberUids" to farm.memberUids,
                        "name" to vehicle.name.trim().take(60),
                        "plateNumber" to vehicle.plateNumber.trim().uppercase(Locale.US).take(30),
                        "odometerKm" to vehicle.odometerKm.coerceAtLeast(0.0),
                        "nextServiceKm" to vehicle.nextServiceKm.coerceAtLeast(0.0),
                        "nextServiceDate" to vehicle.nextServiceDate.trim().take(20),
                        "insuranceDueDate" to vehicle.insuranceDueDate.trim().take(20),
                        "fitnessDueDate" to vehicle.fitnessDueDate.trim().take(20),
                        "fuelType" to vehicle.fuelTypeEnum.name,
                        "notes" to vehicle.notes.trim().take(500),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                appendAudit(
                    batch, farm, role, AuditAction.CREATE, "FLEET", ref.id,
                    "Added pickup '${vehicle.name}'",
                    "Plate: ${vehicle.plateNumber}, Odo: ${vehicle.odometerKm} km"
                )
            } else {
                batch.update(
                    ref,
                    mapOf(
                        "name" to vehicle.name.trim().take(60),
                        "plateNumber" to vehicle.plateNumber.trim().uppercase(Locale.US).take(30),
                        "odometerKm" to vehicle.odometerKm.coerceAtLeast(0.0),
                        "nextServiceKm" to vehicle.nextServiceKm.coerceAtLeast(0.0),
                        "nextServiceDate" to vehicle.nextServiceDate.trim().take(20),
                        "insuranceDueDate" to vehicle.insuranceDueDate.trim().take(20),
                        "fitnessDueDate" to vehicle.fitnessDueDate.trim().take(20),
                        "fuelType" to vehicle.fuelTypeEnum.name,
                        "notes" to vehicle.notes.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                appendAudit(
                    batch, farm, role, AuditAction.UPDATE, "FLEET", ref.id,
                    "Updated pickup '${vehicle.name}'",
                    "Odo: ${vehicle.odometerKm} km, Next service: ${vehicle.nextServiceKm} km"
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveVehicleLog(
        farm: FarmWorkspace,
        role: FarmRole,
        vehicle: Vehicle,
        log: VehicleLog,
        alsoPostExpense: Boolean
    ): Result<Unit> {
        val path = "farms/${farm.id}/vehicleLogs"
        return try {
            val uid = requireUid()
            val ref = db.collection("farms").document(farm.id).collection("vehicleLogs").document()
            val batch = db.batch()
            batch.set(
                ref,
                mapOf(
                    "ownerUid" to farm.ownerUid,
                    "memberUids" to farm.memberUids,
                    "vehicleId" to vehicle.id,
                    "vehicleName" to vehicle.name.take(60),
                    "type" to log.typeEnum.name,
                    "date" to log.date.trim().take(20),
                    "odometerKm" to log.odometerKm.coerceAtLeast(0.0),
                    "distanceKm" to log.distanceKm.coerceAtLeast(0.0),
                    "fuelLiters" to log.fuelLiters.coerceAtLeast(0.0),
                    "costAmount" to log.costAmount.coerceAtLeast(0.0),
                    "origin" to log.origin.trim().take(100),
                    "destination" to log.destination.trim().take(100),
                    "driverName" to log.driverName.trim().take(80),
                    "loadSummary" to log.loadSummary.trim().take(120),
                    "serviceTitle" to log.serviceTitle.trim().take(120),
                    "notes" to log.notes.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (log.odometerKm > vehicle.odometerKm) {
                batch.update(
                    db.collection("farms").document(farm.id).collection("vehicles").document(vehicle.id),
                    mapOf(
                        "odometerKm" to log.odometerKm,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (alsoPostExpense && log.costAmount > 0) {
                val category = when (log.typeEnum) {
                    VehicleLogType.FUEL -> "Fleet Fuel"
                    VehicleLogType.MAINTENANCE -> "Fleet Maintenance"
                    VehicleLogType.ROUTE -> "Fleet Route"
                }
                val ledgerRef = db.collection("farms").document(farm.id).collection("ledgerEntries").document()
                batch.set(
                    ledgerRef,
                    mapOf(
                        "ownerUid" to farm.ownerUid,
                        "memberUids" to farm.memberUids,
                        "type" to LedgerType.EXPENSE.name,
                        "category" to category,
                        "partyName" to vehicle.name.take(100),
                        "date" to log.date.trim().take(20),
                        "subtotal" to log.costAmount,
                        "taxAmount" to 0.0,
                        "totalAmount" to log.costAmount,
                        "paymentStatus" to PaymentStatus.PAID.name,
                        "linkedItemId" to "",
                        "linkedItemName" to "",
                        "quantity" to 0.0,
                        "notes" to "${log.typeEnum.name}: ${log.serviceTitle.ifBlank { "${log.origin}->${log.destination}" }}".take(500),
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            appendAudit(
                batch, farm, role, AuditAction.CREATE, "FLEET", ref.id,
                "${log.typeEnum.name} log for '${vehicle.name}' (₹${log.costAmount})",
                "Odo: ${log.odometerKm} km, Fuel: ${log.fuelLiters}L, Route: ${log.origin}->${log.destination}"
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- Accounting Ledger ----
    override suspend fun saveLedgerEntry(
        farm: FarmWorkspace,
        role: FarmRole,
        entry: LedgerEntry,
        linkedItem: InventoryItem?
    ): Result<Unit> {
        val path = "farms/${farm.id}/ledgerEntries"
        return try {
            val uid = requireUid()
            val isNew = entry.id.isBlank()
            val ref = if (isNew) db.collection("farms").document(farm.id).collection("ledgerEntries").document()
            else db.collection("farms").document(farm.id).collection("ledgerEntries").document(entry.id)
            val total = (entry.subtotal + entry.taxAmount).coerceAtLeast(0.0)
            val batch = db.batch()
            if (isNew) {
                batch.set(
                    ref,
                    mapOf(
                        "ownerUid" to farm.ownerUid,
                        "memberUids" to farm.memberUids,
                        "type" to entry.typeEnum.name,
                        "category" to entry.category.trim().take(60),
                        "partyName" to entry.partyName.trim().take(100),
                        "date" to entry.date.trim().take(20),
                        "subtotal" to entry.subtotal.coerceAtLeast(0.0),
                        "taxAmount" to entry.taxAmount.coerceAtLeast(0.0),
                        "totalAmount" to total,
                        "paymentStatus" to entry.paymentEnum.name,
                        "linkedItemId" to (linkedItem?.id ?: "").take(128),
                        "linkedItemName" to (linkedItem?.name ?: "").take(80),
                        "quantity" to entry.quantity.coerceAtLeast(0.0),
                        "notes" to entry.notes.trim().take(500),
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (linkedItem != null && entry.quantity > 0) {
                    val delta = when (entry.typeEnum) {
                        LedgerType.SALE -> -entry.quantity
                        LedgerType.PURCHASE -> entry.quantity
                        LedgerType.EXPENSE -> 0.0
                    }
                    if (delta != 0.0) {
                        val newStock = (linkedItem.currentStock + delta).coerceAtLeast(0.0)
                        batch.update(
                            db.collection("farms").document(farm.id).collection("inventoryItems").document(linkedItem.id),
                            mapOf(
                                "currentStock" to newStock,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        val logRef = db.collection("farms").document(farm.id).collection("inventoryLogs").document()
                        batch.set(
                            logRef,
                            mapOf(
                                "ownerUid" to farm.ownerUid,
                                "memberUids" to farm.memberUids,
                                "itemId" to linkedItem.id,
                                "itemName" to linkedItem.name.take(80),
                                "type" to if (entry.typeEnum == LedgerType.SALE) InventoryLogType.SALE.name else InventoryLogType.IN.name,
                                "quantity" to entry.quantity,
                                "unitPrice" to if (entry.quantity > 0) entry.subtotal / entry.quantity else 0.0,
                                "reason" to "${entry.typeEnum.name}: ${entry.partyName}".take(300),
                                "date" to entry.date.trim().take(20),
                                "createdByUid" to uid,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                appendAudit(
                    batch, farm, role, AuditAction.CREATE, "LEDGER", ref.id,
                    "${entry.typeEnum.name} ₹$total (${entry.partyName})",
                    "Category: ${entry.category}, Tax: ₹${entry.taxAmount}, Status: ${entry.paymentStatus}"
                )
            } else {
                batch.update(
                    ref,
                    mapOf(
                        "category" to entry.category.trim().take(60),
                        "partyName" to entry.partyName.trim().take(100),
                        "date" to entry.date.trim().take(20),
                        "subtotal" to entry.subtotal.coerceAtLeast(0.0),
                        "taxAmount" to entry.taxAmount.coerceAtLeast(0.0),
                        "totalAmount" to total,
                        "paymentStatus" to entry.paymentEnum.name,
                        "notes" to entry.notes.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                appendAudit(
                    batch, farm, role, AuditAction.UPDATE, "LEDGER", ref.id,
                    "Updated ${entry.typeEnum.name} ₹$total (${entry.partyName})",
                    "Status: ${entry.paymentStatus}, Tax: ₹${entry.taxAmount}"
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun logIfFirestoreError(error: Throwable, op: OperationType, path: String) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) return
        if (auth.currentUser != null) {
            handleFirestoreError(fsError ?: error, op, path)
        }
    }
}
