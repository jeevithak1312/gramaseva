package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.ADMIN_EMAIL
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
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
import java.security.SecureRandom
import java.util.Calendar

class ComplaintRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val random = SecureRandom()

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access GramConnect records.")

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    fun generateRegistrationId(): String {
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val suffix = 100000 + random.nextInt(900000)
        return "GC-$year-$suffix"
    }

    fun observeMyComplaints(uid: String): Flow<List<Complaint>> = flow {
        require(uid.isNotBlank()) { "Authenticated user ID required." }
        val path = "complaints"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Complaint::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllComplaintsForAdmin(uid: String): Flow<List<Complaint>> = flow {
        require(uid.isNotBlank()) { "Admin user ID required." }
        val path = "complaints"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Complaint::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitComplaint(draft: ComplaintDraft): Result<Complaint> {
        var docPath = "complaints"
        return try {
            val uid = requireUserId()
            val fullName = draft.fullName.trim()
            val mobile = draft.mobileNumber.trim()
            val village = draft.village.trim()
            val gp = draft.gramPanchayat.trim()
            val district = draft.district.trim()
            val taluk = draft.taluk.trim()
            val description = draft.description.trim()

            require(fullName.length in 2..100) { "Full name must be between 2 and 100 characters." }
            require(mobile.matches(Regex("^[0-9]{10}$"))) { "Mobile number must be exactly 10 digits." }
            require(village.length in 2..100) { "Village name must be between 2 and 100 characters." }
            require(gp.length in 2..100) { "Gram Panchayat name must be between 2 and 100 characters." }
            require(district.length in 2..100) { "District name must be between 2 and 100 characters." }
            require(taluk.length in 2..100) { "Taluk name must be between 2 and 100 characters." }
            require(description.length in 10..2000) { "Description must be at least 10 characters." }

            val regId = generateRegistrationId()
            val docRef = db.collection("complaints").document()
            docPath = docRef.path

            val payload = linkedMapOf<String, Any?>(
                "userId" to uid,
                "registrationId" to regId,
                "fullName" to fullName,
                "mobileNumber" to mobile,
                "village" to village,
                "gramPanchayat" to gp,
                "district" to district,
                "taluk" to taluk,
                "category" to draft.category.key,
                "description" to description,
                "status" to ComplaintStatus.SUBMITTED.key,
                "photoBase64" to draft.photoBase64,
                "photoName" to draft.photoName?.take(150),
                "photoMimeType" to draft.photoMimeType,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()

            Result.success(
                Complaint(
                    id = docRef.id,
                    userId = uid,
                    registrationId = regId,
                    fullName = fullName,
                    mobileNumber = mobile,
                    village = village,
                    gramPanchayat = gp,
                    district = district,
                    taluk = taluk,
                    category = draft.category.key,
                    description = description,
                    status = ComplaintStatus.SUBMITTED.key,
                    photoBase64 = draft.photoBase64,
                    photoName = draft.photoName,
                    photoMimeType = draft.photoMimeType
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun trackComplaint(registrationId: String, mobileNumber: String): Result<Complaint?> {
        val path = "complaints"
        return try {
            val uid = requireUserId()
            val cleanId = registrationId.trim().uppercase()
            val cleanMobile = mobileNumber.trim()
            require(cleanId.isNotEmpty()) { "Enter a valid Complaint Registration ID." }
            require(cleanMobile.matches(Regex("^[0-9]{10}$"))) { "Enter a valid 10-digit mobile number." }

            val baseQuery = db.collection(path)
            val query = if (isCurrentUserAdmin()) {
                baseQuery
                    .whereEqualTo("registrationId", cleanId)
                    .whereEqualTo("mobileNumber", cleanMobile)
            } else {
                baseQuery
                    .whereEqualTo("userId", uid)
                    .whereEqualTo("registrationId", cleanId)
                    .whereEqualTo("mobileNumber", cleanMobile)
            }

            val snapshot = query.get().await()
            val complaint = snapshot.documents.firstOrNull()?.toObject(
                Complaint::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(complaint)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun updateComplaintStatus(
        complaintDocId: String,
        newStatus: ComplaintStatus,
        remarks: String
    ): Result<Unit> {
        var docPath = "complaints/$complaintDocId"
        return try {
            requireUserId()
            require(complaintDocId.isNotBlank()) { "Complaint document ID cannot be blank." }
            val trimmedRemarks = remarks.trim().take(1000)
            val docRef = db.collection("complaints").document(complaintDocId)
            docPath = docRef.path

            val updates = linkedMapOf<String, Any>(
                "status" to newStatus.key,
                "adminRemarks" to trimmedRemarks,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
