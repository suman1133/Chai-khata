package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class TeaLedgerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access your ledger.")
        if (expectedUid != null && uid != expectedUid) {
            throw IllegalStateException("Signed-in account changed; cancelling request.")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeCreditors(userId: String): Flow<List<Creditor>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/creditors"
        emitAll(
            userDoc(uid).collection("creditors")
                .orderBy("name", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Creditor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeTeaItems(userId: String): Flow<List<TeaItem>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/teaItems"
        emitAll(
            userDoc(uid).collection("teaItems")
                .orderBy("name", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TeaItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<LedgerTransaction>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/transactions"
        emitAll(
            userDoc(uid).collection("transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LedgerTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, expectedUid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    suspend fun saveCreditor(
        userId: String,
        creditorId: String? = null,
        name: String,
        phone: String,
        address: String,
        latitude: Double? = null,
        longitude: Double? = null,
        locationLabel: String? = null
    ): Result<Unit> {
        var docPath = "users/$userId/creditors"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 80) {
                "Creditor name must be 1 to 80 characters."
            }
            val cleanPhone = phone.trim().take(24)
            val cleanAddress = address.trim().take(160)
            val cleanLabel = locationLabel?.trim()?.take(160)?.takeIf { it.isNotEmpty() }

            if (latitude != null || longitude != null) {
                require(latitude != null && longitude != null) { "Both latitude and longitude are required." }
                require(latitude in -90.0..90.0 && longitude in -180.0..180.0) { "Coordinates out of range." }
            }

            val collection = userDoc(uid).collection("creditors")
            if (creditorId.isNullOrBlank()) {
                val docRef = collection.document()
                docPath = docRef.path
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("name", cleanName)
                    put("phone", cleanPhone)
                    put("address", cleanAddress)
                    if (latitude != null && longitude != null) {
                        put("latitude", latitude)
                        put("longitude", longitude)
                        if (cleanLabel != null) put("locationLabel", cleanLabel)
                    }
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val docRef = collection.document(creditorId)
                docPath = docRef.path
                val updates = buildMap<String, Any> {
                    put("name", cleanName)
                    put("phone", cleanPhone)
                    put("address", cleanAddress)
                    if (latitude != null && longitude != null) {
                        put("latitude", latitude)
                        put("longitude", longitude)
                        if (cleanLabel != null) {
                            put("locationLabel", cleanLabel)
                        } else {
                            put("locationLabel", FieldValue.delete())
                        }
                    } else {
                        put("latitude", FieldValue.delete())
                        put("longitude", FieldValue.delete())
                        put("locationLabel", FieldValue.delete())
                    }
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCreditor(userId: String, creditorId: String): Result<Unit> {
        var docPath = "users/$userId/creditors/$creditorId"
        return try {
            val uid = requireUserId(userId)
            require(creditorId.isNotBlank()) { "Creditor ID is required." }
            val txQuerySnapshot = userDoc(uid).collection("transactions")
                .whereEqualTo("creditorId", creditorId)
                .get()
                .await()

            val txRefs = txQuerySnapshot.documents.map { it.reference }
            val creditorRef = userDoc(uid).collection("creditors").document(creditorId)
            docPath = creditorRef.path
            val allToDelete = txRefs + creditorRef
            allToDelete.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveTeaItem(
        userId: String,
        teaItemId: String? = null,
        name: String,
        grade: String,
        stockKg: Double,
        defaultRatePerKg: Double,
        defaultBagSizeKg: Double
    ): Result<Unit> {
        var docPath = "users/$userId/teaItems"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim()
            val cleanGrade = grade.trim().ifBlank { "Standard" }.take(40)
            require(cleanName.isNotEmpty() && cleanName.length <= 80) {
                "Tea name must be 1 to 80 characters."
            }
            require(stockKg in 0.0..1_000_000.0) { "Stock kg must be between 0 and 1,000,000." }
            require(defaultRatePerKg in 0.0..1_000_000.0) { "Rate per kg must be non-negative." }
            require(defaultBagSizeKg > 0.0 && defaultBagSizeKg <= 500.0) {
                "Default bag size must be between 0.1 and 500 kg."
            }

            val collection = userDoc(uid).collection("teaItems")
            if (teaItemId.isNullOrBlank()) {
                val docRef = collection.document()
                docPath = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to cleanName,
                        "grade" to cleanGrade,
                        "stockKg" to stockKg,
                        "defaultRatePerKg" to defaultRatePerKg,
                        "defaultBagSizeKg" to defaultBagSizeKg,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = collection.document(teaItemId)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "grade" to cleanGrade,
                        "stockKg" to stockKg,
                        "defaultRatePerKg" to defaultRatePerKg,
                        "defaultBagSizeKg" to defaultBagSizeKg,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun restockTea(userId: String, teaItemId: String, addedKg: Double): Result<Unit> {
        val docPath = "users/$userId/teaItems/$teaItemId"
        return try {
            val uid = requireUserId(userId)
            require(teaItemId.isNotBlank()) { "Tea item ID is required." }
            require(addedKg > 0.0 && addedKg <= 1_000_000.0) { "Added stock must be positive." }

            val teaRef = userDoc(uid).collection("teaItems").document(teaItemId)
            db.runTransaction { tx ->
                val snap = tx.get(teaRef)
                if (!snap.exists()) throw IllegalStateException("Tea item no longer exists.")
                val currentStock = snap.getDouble("stockKg") ?: 0.0
                val nextStock = (currentStock + addedKg).coerceAtMost(1_000_000.0)
                tx.update(
                    teaRef,
                    mapOf(
                        "stockKg" to nextStock,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun assignTeaToCreditor(
        userId: String,
        creditorId: String,
        teaItemId: String,
        bags: Double,
        bagSizeKg: Double,
        looseKg: Double,
        ratePerKg: Double,
        note: String
    ): Result<Unit> {
        var docPath = "users/$userId/transactions"
        return try {
            val uid = requireUserId(userId)
            require(creditorId.isNotBlank() && teaItemId.isNotBlank()) { "Invalid creditor or tea item." }
            require(bags >= 0.0 && bagSizeKg >= 0.0 && looseKg >= 0.0) { "Quantities cannot be negative." }
            val totalKg = (bags * bagSizeKg) + looseKg
            require(totalKg > 0.0 && totalKg <= 1_000_000.0) { "Total quantity must be greater than 0 kg." }
            require(ratePerKg in 0.0..1_000_000.0) { "Rate per kg must be valid." }

            val totalAmount = totalKg * ratePerKg
            require(totalAmount in 0.0..100_000_000.0) { "Total amount exceeds supported maximum." }

            val cleanNote = note.trim().take(200)
            val teaRef = userDoc(uid).collection("teaItems").document(teaItemId)
            val txRef = userDoc(uid).collection("transactions").document()
            docPath = txRef.path

            db.runTransaction { transaction ->
                val teaSnap = transaction.get(teaRef)
                if (!teaSnap.exists()) {
                    throw IllegalStateException("Selected tea variety was not found.")
                }
                val currentStock = teaSnap.getDouble("stockKg") ?: 0.0
                if (currentStock + 1e-6 < totalKg) {
                    throw IllegalStateException(
                        "Insufficient stock: only ${String.format(Locale.US, "%.2f", currentStock)} kg available."
                    )
                }
                val teaName = teaSnap.getString("name")?.ifBlank { "Tea" } ?: "Tea"
                val remainingStock = (currentStock - totalKg).coerceAtLeast(0.0)

                transaction.update(
                    teaRef,
                    mapOf(
                        "stockKg" to remainingStock,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "creditorId" to creditorId,
                        "teaItemId" to teaItemId,
                        "teaNameSnapshot" to teaName.take(80),
                        "type" to TransactionType.ASSIGN_TEA.name,
                        "bags" to bags,
                        "bagSizeKg" to bagSizeKg,
                        "looseKg" to looseKg,
                        "quantityKg" to totalKg,
                        "ratePerKg" to ratePerKg,
                        "amount" to totalAmount,
                        "note" to cleanNote,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordPayment(
        userId: String,
        creditorId: String,
        amount: Double,
        note: String
    ): Result<Unit> {
        var docPath = "users/$userId/transactions"
        return try {
            val uid = requireUserId(userId)
            require(creditorId.isNotBlank()) { "Creditor ID is required." }
            require(amount > 0.0 && amount <= 100_000_000.0) { "Enter a valid payment amount." }

            val txRef = userDoc(uid).collection("transactions").document()
            docPath = txRef.path
            txRef.set(
                mapOf(
                    "userId" to uid,
                    "creditorId" to creditorId,
                    "teaNameSnapshot" to "",
                    "type" to TransactionType.PAYMENT.name,
                    "bags" to 0.0,
                    "bagSizeKg" to 0.0,
                    "looseKg" to 0.0,
                    "quantityKg" to 0.0,
                    "ratePerKg" to 0.0,
                    "amount" to amount,
                    "note" to note.trim().take(200),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTransactionAndRestoreStock(
        userId: String,
        tx: LedgerTransaction
    ): Result<Unit> {
        val docPath = "users/$userId/transactions/${tx.id}"
        return try {
            val uid = requireUserId(userId)
            require(tx.id.isNotBlank()) { "Transaction ID is required." }
            val txRef = userDoc(uid).collection("transactions").document(tx.id)
            val teaItemId = tx.teaItemId

            if (tx.transactionType == TransactionType.ASSIGN_TEA && !teaItemId.isNullOrBlank()) {
                val teaRef = userDoc(uid).collection("teaItems").document(teaItemId)
                db.runTransaction { transaction ->
                    val teaSnap = transaction.get(teaRef)
                    if (teaSnap.exists()) {
                        val currentStock = teaSnap.getDouble("stockKg") ?: 0.0
                        val restored = (currentStock + tx.quantityKg).coerceAtMost(1_000_000.0)
                        transaction.update(
                            teaRef,
                            mapOf(
                                "stockKg" to restored,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    transaction.delete(txRef)
                }.await()
            } else {
                txRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
