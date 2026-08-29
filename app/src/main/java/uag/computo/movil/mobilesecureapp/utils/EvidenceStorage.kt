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

    fun resolveEvidenceFile(context: Context, storedPath: String): File? {
        if (storedPath.isBlank()) return null

        val evidenceDir = getEvidenceDirectory(context)

        // 1. Intentar como ruta absoluta
        val absoluteFile = File(storedPath)
        if (absoluteFile.isAbsolute && absoluteFile.exists()) {
            return absoluteFile
        }

        // 2. Obtener solo el nombre del archivo
        val fileName = File(storedPath).name

        // 3. Buscar archivo .jpg
        val jpgFile = File(evidenceDir, fileName)
        if (jpgFile.exists()) {
            return jpgFile
        }

        // 4. Buscar archivo .enc (cifrado)
        val encFile = File(evidenceDir, fileName.replace(".jpg", ".enc"))
        if (encFile.exists()) {
            return encFile
        }

        // 5. Buscar archivo decrypted temporal
        val decryptedFile = File(evidenceDir, fileName.replace(".jpg", "_decrypted.jpg"))
        if (decryptedFile.exists()) {
            return decryptedFile
        }

        android.util.Log.e("EvidenceStorage", "❌ Archivo no encontrado: $storedPath")
        android.util.Log.e("EvidenceStorage", "   Buscado en: ${evidenceDir.absolutePath}")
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