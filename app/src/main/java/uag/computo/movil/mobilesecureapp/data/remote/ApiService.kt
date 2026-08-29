package uag.computo.movil.mobilesecureapp.data.remote

import retrofit2.Response
import retrofit2.http.*
import uag.computo.movil.mobilesecureapp.data.model.EvidenceSyncRequest
import uag.computo.movil.mobilesecureapp.data.model.EvidenceSyncResponse

/**
 * Servicio API para sincronización de evidencias
 * Usa JSONPlaceholder como API de demostración
 */
interface ApiService {

    /**
     * POST: Sincroniza una evidencia con el servidor
     * JSONPlaceholder solo acepta: userId, title, body
     * Devuelve: id, userId, title, body
     */
    @POST("posts")
    suspend fun syncEvidence(
        @Body request: EvidenceSyncRequest
    ): Response<EvidenceSyncResponse>

    /**
     * GET: Obtiene todas las evidencias sincronizadas
     * Devuelve lista de posts
     */
    @GET("posts")
    suspend fun getAllEvidencias(): Response<List<EvidenceSyncResponse>>

    /**
     * GET: Obtiene evidencias de un usuario específico
     */
    @GET("posts")
    suspend fun getEvidenciasByUser(
        @Query("userId") userId: Int
    ): Response<List<EvidenceSyncResponse>>
}