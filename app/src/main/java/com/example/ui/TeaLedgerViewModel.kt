package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Creditor
import com.example.data.CreditorSummary
import com.example.data.LedgerTransaction
import com.example.data.TeaBreakdown
import com.example.data.TeaItem
import com.example.data.TeaLedgerRepository
import com.example.data.TransactionType
import com.example.data.UiState
import com.example.util.formatKg
import com.example.util.formatNepaliRupees
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LedgerDashboardData(
    val creditors: List<CreditorSummary>,
    val filteredCreditors: List<CreditorSummary>,
    val teaItems: List<TeaItem>,
    val allTransactions: List<LedgerTransaction>,
    val totalReceivable: Double,
    val totalAssignedKg: Double,
    val totalStockKg: Double
)

class TeaLedgerViewModel(
    private val repository: TeaLedgerRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _pendingOnly = MutableStateFlow(false)
    val pendingOnly: StateFlow<Boolean> = _pendingOnly.asStateFlow()

    private val _selectedCreditorId = MutableStateFlow<String?>(null)
    val selectedCreditorId: StateFlow<String?> = _selectedCreditorId.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>()
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val rawDataFlow = combine(
        repository.observeCreditors(currentUserId),
        repository.observeTeaItems(currentUserId),
        repository.observeTransactions(currentUserId)
    ) { creditors, teaItems, transactions ->
        Triple(creditors, teaItems, transactions)
    }

    val dashboardState: StateFlow<UiState<LedgerDashboardData>> = combine(
        rawDataFlow,
        _searchQuery,
        _pendingOnly
    ) { (creditors, teaItems, transactions), query, onlyPending ->
        val txByCreditor = transactions.groupBy { it.creditorId }
        val summaries = creditors.map { creditor ->
            val list = txByCreditor[creditor.id].orEmpty()
            var assignedKg = 0.0
            var billed = 0.0
            var paid = 0.0
            var lastAt: Timestamp? = creditor.updatedAt ?: creditor.createdAt

            list.forEach { tx ->
                when (tx.transactionType) {
                    TransactionType.ASSIGN_TEA -> {
                        assignedKg += tx.quantityKg
                        billed += tx.amount
                    }
                    TransactionType.PAYMENT -> {
                        paid += tx.amount
                    }
                }
                val txTs = tx.createdAt
                if (txTs != null && (lastAt == null || txTs > lastAt!!)) {
                    lastAt = txTs
                }
            }
            CreditorSummary(
                creditor = creditor,
                totalAssignedKg = assignedKg,
                totalBilledAmount = billed,
                totalPaidAmount = paid,
                lastActivityAt = lastAt
            )
        }.sortedWith(compareByDescending<CreditorSummary> { it.balanceDue }.thenBy { it.name.lowercase() })

        val filtered = summaries.filter { summary ->
            val matchesQuery = query.isBlank() ||
                summary.name.contains(query, ignoreCase = true) ||
                summary.phone.contains(query, ignoreCase = true) ||
                summary.address.contains(query, ignoreCase = true)
            val matchesPending = !onlyPending || summary.balanceDue > 0.01
            matchesQuery && matchesPending
        }

        LedgerDashboardData(
            creditors = summaries,
            filteredCreditors = filtered,
            teaItems = teaItems,
            allTransactions = transactions,
            totalReceivable = summaries.sumOf { it.balanceDue },
            totalAssignedKg = summaries.sumOf { it.totalAssignedKg },
            totalStockKg = teaItems.sumOf { it.stockKg }
        )
    }
        .map<LedgerDashboardData, UiState<LedgerDashboardData>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing tea ledger", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load tea ledger"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val selectedCreditorSummary: StateFlow<CreditorSummary?> = combine(
        dashboardState,
        _selectedCreditorId
    ) { state, selectedId ->
        if (state is UiState.Success && selectedId != null) {
            state.data.creditors.firstOrNull { it.id == selectedId }
        } else {
            null
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val selectedCreditorTransactions: StateFlow<List<LedgerTransaction>> = combine(
        dashboardState,
        _selectedCreditorId
    ) { state, selectedId ->
        if (state is UiState.Success && selectedId != null) {
            state.data.allTransactions.filter { it.creditorId == selectedId }
        } else {
            emptyList()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val selectedCreditorBreakdown: StateFlow<List<TeaBreakdown>> = selectedCreditorTransactions
        .map { transactions ->
            transactions
                .filter { it.transactionType == TransactionType.ASSIGN_TEA }
                .groupBy { it.teaNameSnapshot.ifBlank { "Tea" } }
                .map { (teaName, txs) ->
                    TeaBreakdown(
                        teaName = teaName,
                        totalKg = txs.sumOf { it.quantityKg },
                        totalAmount = txs.sumOf { it.amount }
                    )
                }
                .sortedByDescending { it.totalKg }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun togglePendingOnly() {
        _pendingOnly.value = !_pendingOnly.value
    }

    fun openCreditor(creditorId: String?) {
        _selectedCreditorId.value = creditorId
    }

    fun saveCreditor(
        creditorId: String? = null,
        name: String,
        phone: String,
        address: String,
        latitude: Double? = null,
        longitude: Double? = null,
        locationLabel: String? = null
    ) {
        viewModelScope.launch {
            val result = repository.saveCreditor(
                userId = currentUserId,
                creditorId = creditorId,
                name = name,
                phone = phone,
                address = address,
                latitude = latitude,
                longitude = longitude,
                locationLabel = locationLabel
            )
            result.onSuccess {
                _snackbarMessage.emit(if (creditorId == null) "Creditor added" else "Creditor updated")
            }.onFailure { err ->
                _snackbarMessage.emit(err.localizedMessage ?: "Unable to save creditor")
            }
        }
    }

    fun deleteCreditor(creditorId: String) {
        viewModelScope.launch {
            val result = repository.deleteCreditor(currentUserId, creditorId)
            result.onSuccess {
                _selectedCreditorId.value = null
                _snackbarMessage.emit("Creditor removed")
            }.onFailure { err ->
                _snackbarMessage.emit(err.localizedMessage ?: "Unable to delete creditor")
            }
        }
    }

    fun saveTeaItem(
        teaItemId: String? = null,
        name: String,
        grade: String,
        stockKg: Double,
        ratePerKg: Double,
        bagSizeKg: Double
    ) {
        viewModelScope.launch {
            val result = repository.saveTeaItem(
                userId = currentUserId,
                teaItemId = teaItemId,
                name = name,
                grade = grade,
                stockKg = stockKg,
                defaultRatePerKg = ratePerKg,
                defaultBagSizeKg = bagSizeKg
            )
            result.onSuccess {
                _snackbarMessage.emit(if (teaItemId == null) "Tea variety added" else "Tea variety updated")
            }.onFailure { err ->
                _snackbarMessage.emit(err.localizedMessage ?: "Unable to save tea variety")
            }
        }
    }

    fun restockTea(teaItemId: String, addedKg: Double) {
        viewModelScope.launch {
            val result = repository.restockTea(currentUserId, teaItemId, addedKg)
            result.onSuccess {
                _snackbarMessage.emit("Added ${formatKg(addedKg)} to stock")
            }.onFailure { err ->
                _snackbarMessage.emit(err.localizedMessage ?: "Unable to restock tea")
            }
        }
    }

    fun assignTea(
        creditorId: String,
        teaItem: TeaItem,
        bags: Double,
        bagSizeKg: Double,
        looseKg: Double,
        ratePerKg: Double,
        note: String
    ) {
        viewModelScope.launch {
            val result = repository.assignTeaToCreditor(
                userId = currentUserId,
                creditorId = creditorId,
                teaItemId = teaItem.id,
                bags = bags,
                bagSizeKg = bagSizeKg,
                looseKg = looseKg,
                ratePerKg = ratePerKg,
                note = note
            )
            val totalKg = (bags * bagSizeKg) + looseKg
            result.onSuccess {
                _snackbarMessage.emit("Assigned ${formatKg(totalKg)} of ${teaItem.name}")
            }.onFailure { err ->
                _snackbarMessage.emit(err.localizedMessage ?: "Could not assign tea")
            }
        }
    }

    fun recordPayment(creditorId: String, amount: Double, note: String) {
        viewModelScope.launch {
            val result = repository.recordPayment(currentUserId, creditorId, amount, note)
            result.onSuccess {
                _snackbarMessage.emit("Recorded ${formatNepaliRupees(amount)}")
            }.onFailure { err ->
                _snackbarMessage.emit(err.localizedMessage ?: "Could not record payment")
            }
        }
    }

    fun deleteTransaction(tx: LedgerTransaction) {
        viewModelScope.launch {
            val result = repository.deleteTransactionAndRestoreStock(currentUserId, tx)
            result.onSuccess {
                val msg = if (tx.transactionType == TransactionType.ASSIGN_TEA) {
                    "Entry deleted & ${formatKg(tx.quantityKg)} restored to stock"
                } else {
                    "Payment entry deleted"
                }
                _snackbarMessage.emit(msg)
            }.onFailure { err ->
                _snackbarMessage.emit(err.localizedMessage ?: "Could not delete entry")
            }
        }
    }

    private companion object {
        const val TAG = "TeaLedgerVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
