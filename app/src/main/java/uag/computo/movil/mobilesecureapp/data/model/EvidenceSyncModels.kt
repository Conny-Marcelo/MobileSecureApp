package uag.computo.movil.mobilesecureapp.data.model

/**
 * Solicitud para sincronizar una evidencia con la API
 * JSONPlaceholder solo usa: userId, title, body
 */
data class EvidenceSyncRequest(
    val userId: Int,
    val title: String,
    val body: String
)

/**
 * Respuesta de la API al sincronizar una evidencia
 * JSONPlaceholder devuelve: id, userId, title, body
 */
data class EvidenceSyncResponse(
    val id: Int,
    val userId: Int,
    val title: String,
    val body: String
)

/**
 * Respuesta genérica de la API
 */
data class ApiResponse(
    val success: Boolean,
    val message: String,
    val data: Map<String, Any>? = null
)