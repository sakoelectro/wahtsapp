package com.example.data.subscription

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SubscriptionRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    suspend fun syncUserProfile(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Non connecté"))
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to user.uid,
                    "email" to (user.email ?: ""),
                    "displayName" to (user.displayName ?: "").take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "email" to (user.email ?: ""),
                        "displayName" to (user.displayName ?: "").take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeSubscription(uid: String): Flow<SubscriptionState> = flow {
        if (uid.isBlank()) {
            emit(SubscriptionState())
            return@flow
        }
        val path = "subscriptions/$uid"
        emitAll(
            db.collection("subscriptions").document(uid)
                .snapshots()
                .map { snapshot -> snapshot.toSubscriptionState() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    emit(
                        SubscriptionState(
                            errorMessage = firestoreError?.message ?: "Impossible de vérifier l'abonnement."
                        )
                    )
                }
        )
    }

    suspend fun refreshSubscription(uid: String): Result<SubscriptionState> {
        if (uid.isBlank()) return Result.success(SubscriptionState())
        val path = "subscriptions/$uid"
        return try {
            val snapshot = db.collection("subscriptions").document(uid).get().await()
            Result.success(snapshot.toSubscriptionState())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    private fun DocumentSnapshot.toSubscriptionState(): SubscriptionState {
        if (!exists()) return SubscriptionState()
        val doc = toObject(
            SubscriptionDoc::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        )
        val rawStatus = SubscriptionStatus.fromRaw(doc?.status)
        val expiresMs = doc?.expiresAt?.toDate()?.time ?: 0L
        val effectiveStatus = when {
            rawStatus == SubscriptionStatus.ACTIVE && expiresMs <= System.currentTimeMillis() ->
                SubscriptionStatus.EXPIRED
            else -> rawStatus
        }
        return SubscriptionState(
            status = effectiveStatus,
            planId = doc?.planId ?: "none",
            expiresAtMillis = expiresMs,
            currency = doc?.currency ?: SubscriptionPlan.CURRENCY
        )
    }
}
