package uag.computo.movil.mobilesecureapp.data.model

import com.google.firebase.Timestamp

data class AuditEvent(
    val id: String = "",
    val eventType: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val description: String = "",
    val timestamp: Timestamp = Timestamp.now(),
    val severity: Severity = Severity.INFO,
    val metadata: Map<String, String> = emptyMap()
)

enum class Severity {
    INFO,
    WARNING,
    ERROR,
    CRITICAL
}

object EventTypes {
    const val LOGIN_SUCCESS = "LOGIN_SUCCESS"
    const val LOGIN_FAILED = "LOGIN_FAILED"
    const val LOGOUT = "LOGOUT"
    const val PHOTO_CAPTURED = "PHOTO_CAPTURED"
    const val EVIDENCE_SAVED = "EVIDENCE_SAVED"
    const val EVIDENCE_DELETED = "EVIDENCE_DELETED"
    const val EVIDENCE_VIEWED = "EVIDENCE_VIEWED"
    const val ADMIN_ACCESS = "ADMIN_ACCESS"
    const val UNAUTHORIZED_ACCESS = "UNAUTHORIZED_ACCESS"
    const val API_CALL = "API_CALL"
    const val PERMISSION_DENIED = "PERMISSION_DENIED"
    const val ROLE_ASSIGNED = "ROLE_ASSIGNED"
}

object AuditConstants {
    const val COLLECTION_AUDIT = "audit_events"
}