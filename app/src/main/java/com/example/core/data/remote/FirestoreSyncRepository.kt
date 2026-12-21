package com.example.core.data.remote

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class RemoteUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RemoteSectionLayout(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sectionId: String = "",
    val layoutJson: String = "{}",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class FirestoreSyncRepository(private val db: FirebaseFirestore?) {

    constructor(context: Context) : this(
        try {
            FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
        } catch (_: Exception) {
            null
        }
    )

    private val auth
        get() = safeFirebaseAuthOrNull()

    private fun requireUserId(): String {
        return auth?.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun ensureUserProfile(displayName: String, email: String?): Result<Unit> {
        val firestore = db ?: return Result.failure(IllegalStateException("Firebase is not configured"))
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docRef = firestore.collection("users").document(uid)
        return try {
            val snap = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "Sandeep Sir" }.take(80)
            val safeEmail = email?.trim()?.takeIf { it.isNotEmpty() }?.take(120)
            if (!snap.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeEmail != null) payload["email"] = safeEmail
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeEmail != null) updates["email"] = safeEmail
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeLayouts(): Flow<List<RemoteSectionLayout>> = flow {
        val firestore = db ?: run {
            emit(emptyList())
            return@flow
        }
        val uid = requireUserId()
        val path = "users/$uid/layouts"
        emitAll(
            firestore.collection("users").document(uid).collection("layouts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RemoteSectionLayout::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveSectionLayout(sectionId: String, layoutJson: String): Result<Unit> {
        val firestore = db ?: return Result.failure(IllegalStateException("Firebase is not configured"))
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docRef = firestore.collection("users").document(uid).collection("layouts").document(sectionId)
        return try {
            require(sectionId.matches(Regex("^[a-zA-Z0-9_\\-]{1,40}$"))) { "Invalid sectionId" }
            require(layoutJson.length in 2..50000) { "Layout JSON out of bounds" }
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "sectionId" to sectionId,
                        "layoutJson" to layoutJson,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "layoutJson" to layoutJson,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }
}
