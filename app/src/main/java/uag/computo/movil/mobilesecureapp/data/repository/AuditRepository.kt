package uag.computo.movil.mobilesecureapp.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import uag.computo.movil.mobilesecureapp.data.model.AuditEvent
import uag.computo.movil.mobilesecureapp.data.model.AuditConstants
import uag.computo.movil.mobilesecureapp.data.model.Severity
import java.util.UUID

class AuditRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val firebaseAuth = FirebaseAuth.getInstance()

    suspend fun logEvent(
        eventType: String,
        description: String,
        severity: Severity = Severity.INFO,
        metadata: Map<String, String> = emptyMap()
    ): Result<AuditEvent> {
        return try {
            val currentUser = firebaseAuth.currentUser

            val event = AuditEvent(
                id = UUID.randomUUID().toString(),
                eventType = eventType,
                userId = currentUser?.uid ?: "unknown",
                userEmail = currentUser?.email ?: "unknown",
                description = description,
                timestamp = Timestamp.now(),
                severity = severity,
                metadata = metadata
            )

            firestore.collection(AuditConstants.COLLECTION_AUDIT)
                .document(event.id)
                .set(event)
                .await()

            Result.success(event)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAuditEvents(limit: Int = 100): Result<List<AuditEvent>> {
        return try {
            val result = firestore.collection(AuditConstants.COLLECTION_AUDIT)
                .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(limit.toLong())
                .get()
                .await()

            val events = result.documents.mapNotNull { it.toObject(AuditEvent::class.java) }
            Result.success(events)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}