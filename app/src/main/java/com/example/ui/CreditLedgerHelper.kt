package com.example.ui

import com.example.data.LedgerEntry
import com.example.data.LedgerType
import com.example.data.PaymentStatus
import java.util.Locale
import kotlin.math.abs

data class CreditPayment(
    val amount: Double,
    val date: String,
    val note: String
)

data class PartyBalance(
    val partyName: String,
    val receivable: Double,
    val payable: Double,
    val billCount: Int
) {
    val netBalance: Double get() = receivable - payable
    val totalOpen: Double get() = receivable + payable
}

// Encodes installment payments inside LedgerEntry.notes so partial payments
// work with both Local Mode and existing deployed Firestore rules without schema drift.
private val PARTIAL_TAG_REGEX = Regex("""\[PMT:([0-9]+(?:\.[0-9]+)?)\|([^\]|]*)\|([^\]]*)]""")

fun parseCreditPayments(notes: String): List<CreditPayment> {
    if (notes.isBlank()) return emptyList()
    return PARTIAL_TAG_REGEX.findAll(notes).mapNotNull { m ->
        val amt = m.groupValues[1].toDoubleOrNull() ?: return@mapNotNull null
        if (amt <= 0.0) return@mapNotNull null
        CreditPayment(
            amount = amt,
            date = m.groupValues[2].trim(),
            note = m.groupValues[3].trim()
        )
    }.toList()
}

fun stripPaymentTags(notes: String): String {
    if (notes.isBlank()) return ""
    return PARTIAL_TAG_REGEX.replace(notes, "")
        .split("•")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString(" • ")
}

fun entryPaidAmount(entry: LedgerEntry): Double {
    if (entry.paymentEnum == PaymentStatus.PAID) return entry.totalAmount
    return parseCreditPayments(entry.notes)
        .sumOf { it.amount }
        .coerceIn(0.0, entry.totalAmount)
}

fun entryRemainingAmount(entry: LedgerEntry): Double {
    if (entry.paymentEnum == PaymentStatus.PAID) return 0.0
    val rem = (entry.totalAmount - entryPaidAmount(entry)).coerceAtLeast(0.0)
    return if (rem < 0.01) 0.0 else rem
}

fun appendCreditPaymentToNotes(
    existingNotes: String,
    amount: Double,
    date: String,
    note: String,
    settledPrefix: String,
    isFullySettled: Boolean
): String {
    val cleanNote = note
        .replace("[", "(")
        .replace("]", ")")
        .replace("|", "/")
        .replace("•", ",")
        .trim()
        .take(60)
    val cleanDate = date.trim().take(12)
    val amtStr = if (abs(amount - amount.toLong()) < 0.01) {
        amount.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", amount)
    }
    val tag = "[PMT:$amtStr|$cleanDate|$cleanNote]"
    val parts = buildList {
        val base = existingNotes.trim()
        if (base.isNotEmpty()) add(base)
        add(tag)
        if (isFullySettled) {
            val label = buildString {
                append("$settledPrefix $cleanDate")
                if (cleanNote.isNotEmpty()) append(" ($cleanNote)")
            }
            add(label)
        }
    }
    var merged = parts.joinToString(" • ")
    if (merged.length > 500) {
        // Keep all [PMT:...] tags intact if total approaches Firestore's 500-char limit.
        val allTags = PARTIAL_TAG_REGEX.findAll(merged).map { it.value }.toList()
        val tail = if (isFullySettled) "$settledPrefix $cleanDate" else ""
        val fallback = (allTags + listOfNotNull(tail.takeIf { it.isNotEmpty() })).joinToString(" • ")
        merged = fallback.take(500)
    }
    return merged
}

fun computePartyBalances(entries: List<LedgerEntry>): List<PartyBalance> {
    val creditEntries = entries.filter {
        it.paymentEnum == PaymentStatus.CREDIT && entryRemainingAmount(it) > 0.0
    }
    if (creditEntries.isEmpty()) return emptyList()
    return creditEntries
        .groupBy { it.partyName.trim().ifBlank { "Party" }.lowercase(Locale.US) }
        .values
        .map { group ->
            val display = group.first().partyName.trim().ifBlank { "Party" }
            val receivable = group
                .filter { it.typeEnum == LedgerType.SALE }
                .sumOf { entryRemainingAmount(it) }
            val payable = group
                .filter { it.typeEnum != LedgerType.SALE }
                .sumOf { entryRemainingAmount(it) }
            PartyBalance(
                partyName = display,
                receivable = receivable,
                payable = payable,
                billCount = group.size
            )
        }
        .sortedByDescending { it.totalOpen }
}
