package uag.computo.movil.mobilesecureapp.utils

import android.content.Context
import java.io.File

object EvidenceStorage {

    private const val DIRECTORY_NAME = "evidences"

    fun getEvidenceDirectory(context: Context): File {
        val directory = File(context.filesDir, DIRECTORY_NAME)
        if (!directory.exists()) {
            directory.mkdirs()
        }
        return directory
    }

    fun createEvidenceFile(context: Context): File {
        val timestamp = System.currentTimeMillis()
        return File(getEvidenceDirectory(context), "EVIDENCIA_$timestamp.jpg")
    }

    fun resolveEvidenceFile(
        context: Context,
        storedPath: String
    ): File? {

        if (storedPath.isBlank()) return null

        val evidenceDir = getEvidenceDirectory(context)

        // 1. Intentar como ruta absoluta.
        val absoluteFile = File(storedPath)

        if (absoluteFile.isAbsolute && absoluteFile.exists()) {
            return absoluteFile
        }

        // 2. Trabajar únicamente con el nombre del archivo.
        val fileName = absoluteFile.name

        // 3. Buscar exactamente el archivo almacenado.
        val storedFile = File(evidenceDir, fileName)

        if (storedFile.exists()) {
            return storedFile
        }

        // 4. Si Firestore guarda el nombre JPG,
        //    buscar su versión cifrada.
        if (fileName.endsWith(".jpg", ignoreCase = true)) {

            val encryptedName =
                fileName.substringBeforeLast(".") + ".enc"

            val encryptedFile =
                File(evidenceDir, encryptedName)

            if (encryptedFile.exists()) {
                return encryptedFile
            }

            // 5. Buscar una copia descifrada temporal,
            //    solamente como compatibilidad.
            val decryptedName =
                fileName.substringBeforeLast(".") + "_decrypted.jpg"

            val decryptedFile =
                File(evidenceDir, decryptedName)

            if (decryptedFile.exists()) {
                return decryptedFile
            }
        }

        // 6. Si Firestore ya contiene .enc,
        //    localizar opcionalmente el temporal correspondiente.
        if (fileName.endsWith(".enc", ignoreCase = true)) {

            val baseName =
                fileName.substringBeforeLast(".")

            val decryptedFile =
                File(evidenceDir, "${baseName}_decrypted.jpg")

            if (decryptedFile.exists()) {
                return decryptedFile
            }
        }

        android.util.Log.e(
            "EvidenceStorage",
            "❌ Archivo no encontrado: $storedPath"
        )

        android.util.Log.e(
            "EvidenceStorage",
            "   Buscado en: ${evidenceDir.absolutePath}"
        )

        return null
    }

    fun deleteLocalImage(context: Context, storedPath: String): Boolean {
        val file = resolveEvidenceFile(context, storedPath) ?: return false
        return try {
            file.delete()
        } catch (e: Exception) {
            false
        }
    }
}