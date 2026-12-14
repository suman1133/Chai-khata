package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TransactionType {
    ASSIGN_TEA,
    PAYMENT;

    companion object {
        fun fromRaw(raw: String?): TransactionType {
            return entries.firstOrNull { it.name == raw } ?: ASSIGN_TEA
        }
    }
}

@Keep
@IgnoreExtraProperties
data class Creditor(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationLabel: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val hasLocation: Boolean
        get() = latitude != null && longitude != null
}

@Keep
@IgnoreExtraProperties
data class TeaItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val grade: String = "Standard",
    val stockKg: Double = 0.0,
    val defaultRatePerKg: Double = 0.0,
    val defaultBagSizeKg: Double = 25.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creditorId: String = "",
    val teaItemId: String? = null,
    val teaNameSnapshot: String = "",
    val type: String = TransactionType.ASSIGN_TEA.name,
    val bags: Double = 0.0,
    val bagSizeKg: Double = 0.0,
    val looseKg: Double = 0.0,
    val quantityKg: Double = 0.0,
    val ratePerKg: Double = 0.0,
    val amount: Double = 0.0,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val transactionType: TransactionType
        get() = TransactionType.fromRaw(type)
}

data class CreditorSummary(
    val creditor: Creditor,
    val totalAssignedKg: Double,
    val totalBilledAmount: Double,
    val totalPaidAmount: Double,
    val lastActivityAt: Timestamp?
) {
    val id: String get() = creditor.id
    val name: String get() = creditor.name
    val phone: String get() = creditor.phone
    val address: String get() = creditor.address
    val balanceDue: Double get() = (totalBilledAmount - totalPaidAmount).coerceAtLeast(0.0)
    val netBalance: Double get() = totalBilledAmount - totalPaidAmount
}

data class TeaBreakdown(
    val teaName: String,
    val totalKg: Double,
    val totalAmount: Double
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
