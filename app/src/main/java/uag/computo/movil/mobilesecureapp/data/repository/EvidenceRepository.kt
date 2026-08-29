package uag.computo.movil.mobilesecureapp.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.GeoPoint
import kotlinx.coroutines.tasks.await
import uag.computo.movil.mobilesecureapp.data.model.Evidence
import uag.computo.movil.mobilesecureapp.data.model.ExifMetadata
import uag.computo.movil.mobilesecureapp.data.model.SensorData
import java.io.File
import java.util.UUID

class EvidenceRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val firebaseAuth = FirebaseAuth.getInstance()
    private val collectionName = "evidences"

    suspend fun saveEvidence(
        imageLocalPath: String,
        location: GeoPoint?,
        exifData: ExifMetadata,
        sensorData: SensorData,
        description: String = ""
    ): Result<Evidence> {
        return try {
            val currentUser = firebaseAuth.currentUser
                ?: return Result.failure(Exception("Usuario no autenticado."))

            val imageFile = File(imageLocalPath)
            if (!imageFile.exists()) {
                return Result.failure(Exception("La imagen no existe en el dispositivo."))
            }

            if (imageFile.length() <= 0L) {
                return Result.failure(Exception("La imagen está vacía."))
            }

            val localFileName = imageFile.name

            val evidence = Evidence(
                id = UUID.randomUUID().toString(),
                userId = currentUser.uid,
                userEmail = currentUser.email ?: "",
                imageLocalPath = localFileName,
                location = location,
                exifData = exifData,
                sensorData = sensorData,
                description = description,
                synced = false,
                isEncrypted = false,
                imageHash = "",
                evidenceHash = "",
                signature = "",
                verified = false
            )

            firestore.collection(collectionName)
                .document(evidence.id)
                .set(evidence)
                .await()

            Result.success(evidence)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveEvidenceWithSecurity(evidence: Evidence): Result<Evidence> {
        return try {
            android.util.Log.d("EvidenceRepo", "💾 GUARDANDO EVIDENCIA CON SEGURIDAD")
            android.util.Log.d("EvidenceRepo", "   ID: ${evidence.id}")
            android.util.Log.d("EvidenceRepo", "   isEncrypted: ${evidence.isEncrypted}")
            android.util.Log.d("EvidenceRepo", "   signature: ${evidence.signature.take(30)}...")
            android.util.Log.d("EvidenceRepo", "   evidenceHash: ${evidence.evidenceHash.take(16)}...")
            android.util.Log.d("EvidenceRepo", "   verified: ${evidence.verified}")

            firestore.collection(collectionName)
                .document(evidence.id)
                .set(evidence)
                .await()

            android.util.Log.d("EvidenceRepo", "✅ Evidencia guardada en Firestore")

            // Verificar que se guardó correctamente
            val savedDoc = firestore.collection(collectionName)
                .document(evidence.id)
                .get()
                .await()

            val savedSignature = savedDoc.getString("signature")
            android.util.Log.d("EvidenceRepo", "🔍 Firma recuperada de Firestore: ${savedSignature?.take(30)}...")

            Result.success(evidence)
        } catch (e: Exception) {
            android.util.Log.e("EvidenceRepo", "❌ Error al guardar: ${e.message}")
            Result.failure(e)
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
                .mapNotNull { it.toObject(Evidence::class.java) }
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
                .mapNotNull { it.toObject(Evidence::class.java) }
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