package uag.computo.movil.mobilesecureapp.utils

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object EncryptionUtils {

    private const val KEY_ALIAS = "MobileSecureApp_EncryptionKey"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_LENGTH = 128
    private const val GCM_IV_LENGTH = 12

    private val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply {
        load(null)
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val existingKey = keyStore.getKey(KEY_ALIAS, null)
        if (existingKey != null) {
            return existingKey as SecretKey
        }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )

        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(false)
            .build()

        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    suspend fun encryptImageFile(inputFile: File): Result<File> = withContext(Dispatchers.IO) {
        try {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)

            val iv = cipher.iv
            val ivBytes = iv.copyOf()

            val outputFile = File(inputFile.parent, "${inputFile.nameWithoutExtension}.enc")

            FileOutputStream(outputFile).use { outputStream ->
                outputStream.write(ivBytes)

                FileInputStream(inputFile).use { inputStream ->
                    val buffer = ByteArray(8192)
                    var bytesRead: Int
                    while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                        val encryptedBytes = cipher.update(buffer, 0, bytesRead)
                        if (encryptedBytes != null) {
                            outputStream.write(encryptedBytes)
                        }
                    }
                    val finalBytes = cipher.doFinal()
                    if (finalBytes.isNotEmpty()) {
                        outputStream.write(finalBytes)
                    }
                }
            }

            if (inputFile.exists()) {
                inputFile.delete()
            }

            Result.success(outputFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

suspend fun decryptImageFile(
    encryptedFile: File
): Result<File> = withContext(Dispatchers.IO) {

    try {
        if (!encryptedFile.exists()) {
            return@withContext Result.failure(
                Exception("Archivo cifrado no encontrado")
            )
        }

        val secretKey = getOrCreateSecretKey()

        // El archivo descifrado se utiliza únicamente como archivo temporal.
        val outputFile = File(
            encryptedFile.parent,
            "${encryptedFile.nameWithoutExtension}_decrypted_${System.currentTimeMillis()}.jpg"
        )

        FileInputStream(encryptedFile).use { inputStream ->

            val ivBytes = ByteArray(GCM_IV_LENGTH)

            val bytesRead = inputStream.read(ivBytes)

            if (bytesRead != GCM_IV_LENGTH) {
                return@withContext Result.failure(
                    Exception("Archivo corrupto: IV inválido")
                )
            }

            val cipher = Cipher.getInstance(TRANSFORMATION)

            val gcmSpec = GCMParameterSpec(
                GCM_TAG_LENGTH,
                ivBytes
            )

            cipher.init(
                Cipher.DECRYPT_MODE,
                secretKey,
                gcmSpec
            )

            FileOutputStream(outputFile).use { outputStream ->

                val buffer = ByteArray(8192)

                var bytesRead2: Int

                while (
                    inputStream.read(buffer)
                        .also { bytesRead2 = it } != -1
                ) {

                    val decryptedBytes =
                        cipher.update(
                            buffer,
                            0,
                            bytesRead2
                        )

                    if (decryptedBytes != null) {
                        outputStream.write(decryptedBytes)
                    }
                }

                val finalBytes = cipher.doFinal()

                if (finalBytes.isNotEmpty()) {
                    outputStream.write(finalBytes)
                }
            }
        }

        Result.success(outputFile)

    } catch (e: Exception) {

        android.util.Log.e(
            "EncryptionUtils",
            "❌ Error al descifrar imagen: ${e.message}",
            e
        )

        Result.failure(e)
    }
}

}