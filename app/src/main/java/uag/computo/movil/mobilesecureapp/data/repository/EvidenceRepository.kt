package uag.computo.movil.mobilesecureapp.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import uag.computo.movil.mobilesecureapp.data.model.Evidence
import uag.computo.movil.mobilesecureapp.utils.IntegrityUtils
import uag.computo.movil.mobilesecureapp.utils.EvidenceSecurityHelper

class EvidenceRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val firebaseAuth = FirebaseAuth.getInstance()
    private val collectionName = "evidences"

    suspend fun saveEvidenceWithSecurity(evidence: Evidence): Result<Evidence> {
        return try {
            android.util.Log.d(
                "EvidenceRepo",
                "💾 VALIDANDO EVIDENCIA ANTES DE GUARDAR"
            )

            // Validar información criptográfica obligatoria.
            if (evidence.imageHash.isBlank()) {
                return Result.failure(
                    IllegalStateException(
                        "No se puede guardar la evidencia sin hash de imagen."
                    )
                )
            }

            if (evidence.evidenceHash.isBlank()) {
                return Result.failure(
                    IllegalStateException(
                        "No se puede guardar la evidencia sin hash de evidencia."
                    )
                )
            }

            if (evidence.signature.isBlank()) {
                return Result.failure(
                    IllegalStateException(
                        "No se puede guardar la evidencia sin firma criptográfica."
                    )
                )
            }

            if (!evidence.verified) {
                return Result.failure(
                    IllegalStateException(
                        "No se puede guardar una evidencia no verificada."
                    )
                )
            }

            val integrityValid =
                EvidenceSecurityHelper.verifyEvidenceIntegrity(evidence)

            if (!integrityValid) {
                android.util.Log.e(
                    "EvidenceRepo",
                    "❌ Integridad criptográfica inválida. Evidencia rechazada."
                )

                return Result.failure(
                    SecurityException(
                        "La integridad criptográfica de la evidencia no es válida."
                    )
                )
            }

            android.util.Log.d(
                "EvidenceRepo",
                "🔐 Validación criptográfica completada"
            )

            android.util.Log.d(
                "EvidenceRepo",
                "   ID: ${evidence.id}"
            )

            android.util.Log.d(
                "EvidenceRepo",
                "   isEncrypted: ${evidence.isEncrypted}"
            )

            android.util.Log.d(
                "EvidenceRepo",
                "   signature: ${evidence.signature.take(30)}..."
            )

            android.util.Log.d(
                "EvidenceRepo",
                "   evidenceHash: ${evidence.evidenceHash.take(16)}..."
            )

            android.util.Log.d(
                "EvidenceRepo",
                "   verified: ${evidence.verified}"
            )

            firestore.collection(collectionName)
                .document(evidence.id)
                .set(evidence)
                .await()

            android.util.Log.d(
                "EvidenceRepo",
                "✅ Evidencia guardada en Firestore después de validación criptográfica"
            )

            // Confirmar que el documento realmente existe.
            val savedDoc = firestore.collection(collectionName)
                .document(evidence.id)
                .get()
                .await()

            if (!savedDoc.exists()) {
                return Result.failure(
                    IllegalStateException(
                        "La evidencia no pudo ser confirmada en Firestore."
                    )
                )
            }

            val savedSignature = savedDoc.getString("signature")

            if (savedSignature.isNullOrBlank()) {
                return Result.failure(
                    SecurityException(
                        "La evidencia fue almacenada sin firma criptográfica."
                    )
                )
            }

            android.util.Log.d(
                "EvidenceRepo",
                "🔍 Firma recuperada de Firestore: ${savedSignature.take(30)}..."
            )

            Result.success(evidence)

        } catch (e: Exception) {
            android.util.Log.e(
                "EvidenceRepo",
                "❌ Error al guardar evidencia segura: ${e.message}",
                e
            )

            Result.failure(e)
        }
    }

    private fun validateEvidenceIntegrity(evidence: Evidence): Boolean {
        return try {
            val valid = EvidenceSecurityHelper.verifyEvidenceIntegrity(evidence)

            if (!valid) {
                android.util.Log.e(
                    "EvidenceRepo",
                    "❌ Evidencia rechazada por integridad comprometida: ${evidence.id}"
                )
            }

            valid
        } catch (e: Exception) {
            android.util.Log.e(
                "EvidenceRepo",
                "❌ Error al validar integridad de ${evidence.id}: ${e.message}",
                e
            )
            false
        }
    }

    suspend fun getEvidences(): Result<List<Evidence>> {
        return try {
            val currentUser = firebaseAuth.currentUser
                ?: return Result.failure(Exception("Usuario no autenticado."))

            val snapshot = firestore.collection(collectionName)
                .whereEqualTo("userId", currentUser.uid)
                .get()
                .await()

            val evidences = snapshot.documents
                .mapNotNull { document ->
                    val evidence = document.toObject(Evidence::class.java)

                    if (evidence != null && validateEvidenceIntegrity(evidence)) {
                        evidence
                    } else {
                        null
                    }
                }
                .sortedByDescending { it.timestamp }

            Result.success(evidences)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAllEvidences(): Result<List<Evidence>> {
        return try {
            val snapshot = firestore.collection(collectionName)
                .get()
                .await()

            val evidences = snapshot.documents
                .mapNotNull { document ->
                    val evidence = document.toObject(Evidence::class.java)

                    if (evidence != null && validateEvidenceIntegrity(evidence)) {
                        evidence
                    } else {
                        null
                    }
                }
                .sortedByDescending { it.timestamp }

            Result.success(evidences)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getEvidenceById(evidenceId: String): Result<Evidence> {
        return try {
            val currentUser = firebaseAuth.currentUser
                ?: return Result.failure(Exception("Usuario no autenticado."))

            val document = firestore.collection(collectionName)
                .document(evidenceId)
                .get()
                .await()

            if (!document.exists()) {
                return Result.failure(Exception("Evidencia no encontrada."))
            }

            val evidence = document.toObject(Evidence::class.java)
                ?: return Result.failure(Exception("No fue posible interpretar la evidencia."))

            val roleDoc = firestore.collection("user_roles")
                .document(currentUser.uid)
                .get()
                .await()

            val isAdmin = roleDoc.getString("role")?.uppercase() == "ADMIN"

            if (!isAdmin && evidence.userId != currentUser.uid) {
                return Result.failure(Exception("No tienes permiso para consultar esta evidencia."))

                if (!validateEvidenceIntegrity(evidence)) {
                    return Result.failure(
                        SecurityException(
                            "La integridad de la evidencia no pudo ser verificada."
                        )
                    )
                }
            }

            Result.success(evidence)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteEvidence(evidenceId: String): Result<Unit> {
        return try {
            val currentUser = firebaseAuth.currentUser
                ?: return Result.failure(Exception("Usuario no autenticado."))

            val document = firestore.collection(collectionName)
                .document(evidenceId)
                .get()
                .await()

            val evidence = document.toObject(Evidence::class.java)
                ?: return Result.failure(Exception("Evidencia no encontrada."))

            val roleDoc = firestore.collection("user_roles")
                .document(currentUser.uid)
                .get()
                .await()

            val isAdmin = roleDoc.getString("role")?.uppercase() == "ADMIN"

            if (!isAdmin && evidence.userId != currentUser.uid) {
                return Result.failure(Exception("No tienes permiso para eliminar esta evidencia."))
            }

            firestore.collection(collectionName)
                .document(evidenceId)
                .delete()
                .await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markEvidenceAsSynced(evidenceId: String): Result<Unit> {
        return try {
            android.util.Log.d("EvidenceRepo", "☁️ Marcando como sincronizada: $evidenceId")

            val result = firestore.collection(collectionName)
                .document(evidenceId)
                .update("synced", true)
                .await()

            android.util.Log.d("EvidenceRepo", "✅ Marcada como sincronizada: $evidenceId")
            Result.success(Unit)
        } catch (e: Exception) {
            android.util.Log.e("EvidenceRepo", "❌ Error al marcar como sincronizada: ${e.message}")
            Result.failure(e)
        }
    }
}