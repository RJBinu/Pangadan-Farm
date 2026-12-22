package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class FarmRole { OWNER, MANAGER }

enum class PlotStage { PLANTING, GROWING, FLOWERING, READY, HARVESTED }

enum class InventoryCategory { HARVEST, INPUT }

enum class InventoryUnit { BUNCHES, KG, BAGS, LITERS, PIECES }

enum class InventoryLogType { IN, OUT, HARVEST, SALE, SPOILAGE }

enum class AttendanceStatus { PRESENT, HALF_DAY, ABSENT, LEAVE }

enum class PayrollStatus { DRAFT, APPROVED }

enum class FuelType { DIESEL, PETROL, CNG }

enum class VehicleLogType { FUEL, MAINTENANCE, ROUTE }

enum class LedgerType { SALE, PURCHASE, EXPENSE }

enum class PaymentStatus { PAID, CREDIT }

enum class AuditAction { CREATE, UPDATE, DELETE, APPROVE, ROLE_CHANGE }

enum class ReportPeriod { WEEKLY, MONTHLY, YEARLY }

inline fun <reified T : Enum<T>> safeEnum(raw: String, fallback: T): T =
    enumValues<T>().firstOrNull { it.name == raw } ?: fallback

@Keep
@IgnoreExtraProperties
data class FarmWorkspace(
    @DocumentId val id: String = "",
    val name: String = "",
    val ownerUid: String = "",
    val ownerEmail: String = "",
    val ownerName: String = "",
    val managerEmails: List<String> = emptyList(),
    val managerUids: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    val currency: String = "INR",
    val defaultLanguage: String = "en",
    val lowStockThreshold: Double = 10.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CropPlot(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val variety: String = "",
    val areaAcres: Double = 0.0,
    val plantedDate: String = "",
    val stage: String = PlotStage.PLANTING.name,
    val bunchCount: Long = 0L,
    val expectedHarvestDate: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val stageEnum: PlotStage get() = safeEnum(stage, PlotStage.PLANTING)
}

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val category: String = InventoryCategory.HARVEST.name,
    val unit: String = InventoryUnit.BUNCHES.name,
    val currentStock: Double = 0.0,
    val lowStockThreshold: Double = 5.0,
    val avgUnitCost: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: InventoryCategory get() = safeEnum(category, InventoryCategory.HARVEST)
    val unitEnum: InventoryUnit get() = safeEnum(unit, InventoryUnit.BUNCHES)
    val lowStock: Boolean get() = currentStock <= lowStockThreshold
}

@Keep
@IgnoreExtraProperties
data class InventoryLog(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val itemId: String = "",
    val itemName: String = "",
    val type: String = InventoryLogType.IN.name,
    val quantity: Double = 0.0,
    val unitPrice: Double = 0.0,
    val reason: String = "",
    val date: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val typeEnum: InventoryLogType get() = safeEnum(type, InventoryLogType.IN)
}

@Keep
@IgnoreExtraProperties
data class Worker(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val phone: String = "",
    val roleTitle: String = "",
    val dailyWage: Double = 0.0,
    val active: Boolean = true,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val workerId: String = "",
    val workerName: String = "",
    val date: String = "",
    val status: String = AttendanceStatus.PRESENT.name,
    val task: String = "",
    val overtimeHours: Double = 0.0,
    val advancePaid: Double = 0.0,
    val dailyWageSnapshot: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: AttendanceStatus get() = safeEnum(status, AttendanceStatus.PRESENT)
}

@Keep
@IgnoreExtraProperties
data class PayrollRun(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val periodLabel: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val totalGross: Double = 0.0,
    val totalOvertime: Double = 0.0,
    val totalAdvances: Double = 0.0,
    val totalNet: Double = 0.0,
    val workerCount: Long = 0L,
    val status: String = PayrollStatus.DRAFT.name,
    val breakdownLines: List<String> = emptyList(),
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: PayrollStatus get() = safeEnum(status, PayrollStatus.DRAFT)
}

@Keep
@IgnoreExtraProperties
data class Vehicle(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val plateNumber: String = "",
    val odometerKm: Double = 0.0,
    val nextServiceKm: Double = 0.0,
    val nextServiceDate: String = "",
    val insuranceDueDate: String = "",
    val fitnessDueDate: String = "",
    val fuelType: String = FuelType.DIESEL.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val fuelTypeEnum: FuelType get() = safeEnum(fuelType, FuelType.DIESEL)
    val serviceDueSoon: Boolean get() = nextServiceKm > 0 && odometerKm >= nextServiceKm - 500
}

@Keep
@IgnoreExtraProperties
data class VehicleLog(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val vehicleId: String = "",
    val vehicleName: String = "",
    val type: String = VehicleLogType.FUEL.name,
    val date: String = "",
    val odometerKm: Double = 0.0,
    val distanceKm: Double = 0.0,
    val fuelLiters: Double = 0.0,
    val costAmount: Double = 0.0,
    val origin: String = "",
    val destination: String = "",
    val driverName: String = "",
    val loadSummary: String = "",
    val serviceTitle: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: VehicleLogType get() = safeEnum(type, VehicleLogType.FUEL)
}

@Keep
@IgnoreExtraProperties
data class LedgerEntry(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val type: String = LedgerType.SALE.name,
    val category: String = "",
    val partyName: String = "",
    val date: String = "",
    val subtotal: Double = 0.0,
    val taxAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paymentStatus: String = PaymentStatus.PAID.name,
    val linkedItemId: String = "",
    val linkedItemName: String = "",
    val quantity: Double = 0.0,
    val notes: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: LedgerType get() = safeEnum(type, LedgerType.SALE)
    val paymentEnum: PaymentStatus get() = safeEnum(paymentStatus, PaymentStatus.PAID)
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val actorUid: String = "",
    val actorName: String = "",
    val actorEmail: String = "",
    val actorRole: String = FarmRole.OWNER.name,
    val action: String = AuditAction.CREATE.name,
    val module: String = "",
    val targetId: String = "",
    val summary: String = "",
    val changes: String = "",
    @ServerTimestamp val timestamp: Timestamp? = null
) {
    val actionEnum: AuditAction get() = safeEnum(action, AuditAction.CREATE)
    val roleEnum: FarmRole get() = safeEnum(actorRole, FarmRole.OWNER)
}
