package uag.computo.movil.mobilesecureapp.utils

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uag.computo.movil.mobilesecureapp.data.model.Evidence
import java.io.File

object EvidenceSecurityHelper {

    suspend fun secureEvidence(
        context: Context,
        evidence: Evidence,
        imageFile: File
    ): Result<Evidence> = withContext(Dispatchers.IO) {
        try {
            var securedEvidence = evidence

            android.util.Log.d(
                "EvidenceSecurity",
                "🔐 INICIANDO SEGURIDAD PARA EVIDENCIA"
            )

            // 1. Calcular hash de la imagen
            val imageHash = IntegrityUtils.calculateFileHash(imageFile)

            if (imageHash.isBlank()) {
                android.util.Log.e(
                    "EvidenceSecurity",
                    "❌ No se pudo calcular el hash de la imagen"
                )

                return@withContext Result.failure(
                    IllegalStateException(
                        "No se pudo calcular el hash de la imagen"
                    )
                )
            }

            securedEvidence = securedEvidence.copy(
                imageHash = imageHash
            )

            android.util.Log.d(
                "EvidenceSecurity",
                "🔐 Hash de imagen: ${imageHash.take(16)}..."
            )

            // 2. Cifrar la imagen
            if (!securedEvidence.isEncrypted) {
                val encryptResult = EncryptionUtils.encryptImageFile(imageFile)

                encryptResult.onSuccess { encryptedFile ->
                    securedEvidence = securedEvidence.copy(
                        isEncrypted = true,
                        imageLocalPath = encryptedFile.name
                    )

                    android.util.Log.d(
                        "EvidenceSecurity",
                        "🔐 Imagen cifrada: ${encryptedFile.name}"
                    )
                }.onFailure { e ->
                    android.util.Log.e(
                        "EvidenceSecurity",
                        "❌ Error al cifrar: ${e.message}"
                    )

                    return@withContext Result.failure(e)
                }
            }

            // 3. Calcular hash de la evidencia completa
            val timestamp = evidence.timestamp.toDate().time

            val evidenceHash = IntegrityUtils.calculateEvidenceHash(
                userId = evidence.userId,
                timestamp = timestamp,
                latitude = evidence.location?.latitude,
                longitude = evidence.location?.longitude,
                description = evidence.description,
                imageHash = imageHash
            )

            if (evidenceHash.isBlank()) {
                android.util.Log.e(
                    "EvidenceSecurity",
                    "❌ No se pudo calcular el hash de la evidencia"
                )

                return@withContext Result.failure(
                    IllegalStateException(
                        "No se pudo calcular el hash de la evidencia"
                    )
                )
            }

            securedEvidence = securedEvidence.copy(
                evidenceHash = evidenceHash
            )

            android.util.Log.d(
                "EvidenceSecurity",
                "🔐 Hash de evidencia: ${evidenceHash.take(16)}..."
            )

            // 4. Generar firma digital mediante Android Keystore
            val signature = IntegrityUtils.signEvidence(evidenceHash)

            if (signature.isBlank()) {
                android.util.Log.e(
                    "EvidenceSecurity",
                    "❌ No se pudo generar la firma criptográfica"
                )

                return@withContext Result.failure(
                    IllegalStateException(
                        "No se pudo generar la firma criptográfica mediante Android Keystore"
                    )
                )
            }

            securedEvidence = securedEvidence.copy(
                signature = signature,
                verified = true
            )

            android.util.Log.d(
                "EvidenceSecurity",
                "✅ FIRMA RSA GENERADA: ${signature.take(30)}..."
            )

            android.util.Log.d(
                "EvidenceSecurity",
                "   Longitud de firma: ${signature.length}"
            )

            // 5. Verificar inmediatamente la firma generada
            val signatureValid = IntegrityUtils.verifySignature(
                evidenceHash = evidenceHash,
                signature = signature
            )

            if (!signatureValid) {
                android.util.Log.e(
                    "EvidenceSecurity",
                    "❌ La firma generada no pudo ser verificada"
                )

                return@withContext Result.failure(
                    IllegalStateException(
                        "La firma criptográfica generada no pudo ser verificada"
                    )
                )
            }

            android.util.Log.d(
                "EvidenceSecurity",
                "✅ FIRMA VERIFICADA CORRECTAMENTE"
            )

            android.util.Log.d(
                "EvidenceSecurity",
                "✅ EVIDENCIA ASEGURADA:"
            )

            android.util.Log.d(
                "EvidenceSecurity",
                "   ID: ${securedEvidence.id}"
            )

            android.util.Log.d(
                "EvidenceSecurity",
                "   isEncrypted: ${securedEvidence.isEncrypted}"
            )

            android.util.Log.d(
                "EvidenceSecurity",
                "   signature: ${securedEvidence.signature.take(30)}..."
            )

            android.util.Log.d(
                "EvidenceSecurity",
                "   verified: ${securedEvidence.verified}"
            )

            Result.success(securedEvidence)

        } catch (e: Exception) {
            android.util.Log.e(
                "EvidenceSecurity",
                "❌ Error en secureEvidence: ${e.message}",
                e
            )

            Result.failure(e)
        }
    }

    fun verifyEvidenceIntegrity(evidence: Evidence): Boolean {
        if (evidence.signature.isBlank()) {
            android.util.Log.d(
                "EvidenceSecurity",
                "⚠️ Sin firma criptográfica: ${evidence.id}"
            )
            return false
        }

        if (evidence.evidenceHash.isBlank()) {
            android.util.Log.d(
                "EvidenceSecurity",
                "⚠️ Sin hash de evidencia: ${evidence.id}"
            )
            return false
        }

        val isValid = IntegrityUtils.verifySignature(
            evidenceHash = evidence.evidenceHash,
            signature = evidence.signature
        )

        android.util.Log.d(
            "EvidenceSecurity",
            "🔍 Verificación criptográfica ${evidence.id}: $isValid"
        )

        return isValid
    }
}