package uag.computo.movil.mobilesecureapp.utils

import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.Signature
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.PublicKey
import java.security.Signature as JavaSignature
import java.util.Base64
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties

object IntegrityUtils {

    private const val KEY_ALIAS = "MobileSecureApp_SigningKey"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val SIGNATURE_ALGORITHM = "SHA256withRSA"

    private val keyStore: KeyStore? = try {
        KeyStore.getInstance(ANDROID_KEYSTORE).apply {
            load(null)
        }
    } catch (e: Exception) {
        android.util.Log.e("IntegrityUtils", "Error al inicializar KeyStore: ${e.message}")
        null
    }

    private fun getOrCreateSigningKey(): PrivateKey? {
        return try {
            if (keyStore == null) {
                android.util.Log.e(
                    "IntegrityUtils",
                    "❌ Android Keystore no disponible"
                )
                return null
            }

            if (keyStore.containsAlias(KEY_ALIAS)) {
                val entry = keyStore.getEntry(KEY_ALIAS, null)

                if (entry is KeyStore.PrivateKeyEntry) {
                    android.util.Log.d(
                        "IntegrityUtils",
                        "✅ Clave RSA existente encontrada en Keystore"
                    )
                    return entry.privateKey
                }
            }

            android.util.Log.d(
                "IntegrityUtils",
                "🔐 Generando nueva clave RSA en Android Keystore..."
            )

            val keyPairGenerator = KeyPairGenerator.getInstance(
                "RSA",
                ANDROID_KEYSTORE
            )

            keyPairGenerator.initialize(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
                )
                    .setKeySize(2048)
                    .setDigests(KeyProperties.DIGEST_SHA256)
                    .setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1)
                    .build()
            )

            val keyPair = keyPairGenerator.generateKeyPair()

            android.util.Log.d(
                "IntegrityUtils",
                "✅ Clave RSA generada correctamente en Keystore"
            )

            keyPair.private

        } catch (e: Exception) {
            android.util.Log.e(
                "IntegrityUtils",
                "❌ Error al obtener/generar clave de firma: ${e.message}",
                e
            )
            null
        }
    }


    /**
     * Obtiene la clave pública para verificar
     */
    private fun getPublicKey(): PublicKey? {
        try {
            if (keyStore != null && keyStore.containsAlias(KEY_ALIAS)) {
                val entry = keyStore.getEntry(KEY_ALIAS, null)
                if (entry is KeyStore.PrivateKeyEntry) {
                    return entry.certificate.publicKey
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("IntegrityUtils", "Error al obtener clave pública: ${e.message}")
        }
        return null
    }

    fun calculateFileHash(file: File): String {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { inputStream ->
                val buffer = ByteArray(8192)
                var bytesRead: Int
                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                    digest.update(buffer, 0, bytesRead)
                }
            }
            val hashBytes = digest.digest()
            Base64.getEncoder().encodeToString(hashBytes)
        } catch (e: Exception) {
            android.util.Log.e("IntegrityUtils", "Error al calcular hash: ${e.message}")
            ""
        }
    }

    fun calculateEvidenceHash(
        userId: String,
        timestamp: Long,
        latitude: Double?,
        longitude: Double?,
        description: String,
        imageHash: String
    ): String {
        return try {
            val data = buildString {
                append(userId)
                append("|")
                append(timestamp)
                append("|")
                append(latitude ?: "null")
                append("|")
                append(longitude ?: "null")
                append("|")
                append(description)
                append("|")
                append(imageHash)
            }

            val digest = MessageDigest.getInstance("SHA-256")
            val hashBytes = digest.digest(data.toByteArray())
            Base64.getEncoder().encodeToString(hashBytes)
        } catch (e: Exception) {
            android.util.Log.e("IntegrityUtils", "Error al calcular hash de evidencia: ${e.message}")
            ""
        }
    }

    /**
     * Genera una firma digital RSA para una evidencia.
     *
     * La clave privada se mantiene exclusivamente en Android Keystore.
     * Si la firma no puede generarse, se devuelve una cadena vacía.
     */
    fun signEvidence(evidenceHash: String): String {
        if (evidenceHash.isBlank()) {
            android.util.Log.e(
                "IntegrityUtils",
                "❌ No se puede firmar un hash vacío"
            )
            return ""
        }

        return try {
            val privateKey = getOrCreateSigningKey()

            if (privateKey == null) {
                android.util.Log.e(
                    "IntegrityUtils",
                    "❌ No se pudo obtener la clave privada del Keystore"
                )
                return ""
            }

            val signature = JavaSignature.getInstance(SIGNATURE_ALGORITHM)

            signature.initSign(privateKey)
            signature.update(evidenceHash.toByteArray(Charsets.UTF_8))

            val signatureBytes = signature.sign()
            val encodedSignature =
                Base64.getEncoder().encodeToString(signatureBytes)

            android.util.Log.d(
                "IntegrityUtils",
                "✅ Firma RSA generada correctamente"
            )

            encodedSignature

        } catch (e: Exception) {
            android.util.Log.e(
                "IntegrityUtils",
                "❌ Error al generar firma RSA: ${e.message}",
                e
            )
            ""
        }
    }


    fun verifySignature(
        evidenceHash: String,
        signature: String
    ): Boolean {
        if (evidenceHash.isBlank()) {
            android.util.Log.e(
                "IntegrityUtils",
                "❌ Hash de evidencia vacío"
            )
            return false
        }

        if (signature.isBlank()) {
            android.util.Log.e(
                "IntegrityUtils",
                "❌ Firma vacía"
            )
            return false
        }

        // Las firmas simuladas ya no son consideradas válidas.
        if (signature.startsWith("SIM_") ||
            signature.startsWith("SIN_FIRMA_")
        ) {
            android.util.Log.w(
                "IntegrityUtils",
                "⚠️ Firma no criptográfica detectada"
            )
            return false
        }

        return try {
            val publicKey = getPublicKey()

            if (publicKey == null) {
                android.util.Log.e(
                    "IntegrityUtils",
                    "❌ No se pudo obtener la clave pública del Keystore"
                )
                return false
            }

            val signatureBytes = Base64.getDecoder().decode(signature)

            val signatureVerifier =
                JavaSignature.getInstance(SIGNATURE_ALGORITHM)

            signatureVerifier.initVerify(publicKey)

            signatureVerifier.update(
                evidenceHash.toByteArray(Charsets.UTF_8)
            )

            val result = signatureVerifier.verify(signatureBytes)

            android.util.Log.d(
                "IntegrityUtils",
                "🔐 Verificación criptográfica: $result"
            )

            result

        } catch (e: Exception) {
            android.util.Log.e(
                "IntegrityUtils",
                "❌ Error al verificar firma: ${e.message}",
                e
            )
            false
        }
    }

    fun verifyAppIntegrity(context: Context): Boolean {
        return try {
            val packageInfo = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
            } else {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                )
            }

            val signatures = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                packageInfo.signingInfo?.apkContentsSigners
            } else {
                packageInfo.signatures
            }

            if (signatures != null && signatures.isNotEmpty()) {
                signatures.forEach { signature ->
                    val sigHash = calculateSignatureHash(signature)
                    android.util.Log.d("IntegrityUtils", "Firma APK hash: $sigHash")
                }
                true
            } else {
                android.util.Log.e("IntegrityUtils", "No se encontraron firmas")
                false
            }
        } catch (e: Exception) {
            android.util.Log.e("IntegrityUtils", "Error al verificar integridad: ${e.message}")
            false
        }
    }

    private fun calculateSignatureHash(signature: Signature): String {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            val hashBytes = digest.digest(signature.toByteArray())
            Base64.getEncoder().encodeToString(hashBytes)
        } catch (e: Exception) {
            android.util.Log.e("IntegrityUtils", "Error al calcular hash de firma: ${e.message}")
            ""
        }
    }
}