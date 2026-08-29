package uag.computo.movil.mobilesecureapp.data.repository

import retrofit2.Response
import uag.computo.movil.mobilesecureapp.data.model.EvidenceSyncRequest
import uag.computo.movil.mobilesecureapp.data.model.EvidenceSyncResponse
import uag.computo.movil.mobilesecureapp.data.remote.ApiService
import kotlinx.coroutines.withTimeout

class ApiRepository(
    private val apiService: ApiService
) {

    suspend fun syncEvidence(request: EvidenceSyncRequest): Result<EvidenceSyncResponse> {
        return try {
            android.util.Log.d("ApiRepository", "📡 syncEvidence - Iniciando llamada API")
            android.util.Log.d("ApiRepository", "📡 syncEvidence - userId: ${request.userId}")
            android.util.Log.d("ApiRepository", "📡 syncEvidence - title: ${request.title}")

            val response = withTimeout(15000L) {
                apiService.syncEvidence(request)
            }

            android.util.Log.d("ApiRepository", "📡 syncEvidence - Código HTTP: ${response.code()}")

            if (response.isSuccessful) {
                val body = response.body()
                android.util.Log.d("ApiRepository", "✅ syncEvidence - Éxito HTTP ${response.code()}")
                if (body != null) {
                    android.util.Log.d("ApiRepository", "✅ syncEvidence - ID recibido: ${body.id}")
                    Result.success(body)
                } else {
                    android.util.Log.e("ApiRepository", "❌ syncEvidence - Cuerpo vacío")
                    Result.failure(IllegalStateException("El servidor no devolvió datos."))
                }
            } else {
                val errorBody = response.errorBody()?.string()
                android.util.Log.e("ApiRepository", "❌ syncEvidence - Error HTTP ${response.code()}: ${response.message()}")
                android.util.Log.e("ApiRepository", "❌ syncEvidence - Error Body: $errorBody")
                Result.failure(IllegalStateException("Error HTTP ${response.code()}: ${response.message()}"))
            }
        } catch (e: java.util.concurrent.TimeoutException) {
            android.util.Log.e("ApiRepository", "❌ syncEvidence - Timeout")
            Result.failure(Exception("Tiempo de espera agotado"))
        } catch (exception: Exception) {
            android.util.Log.e("ApiRepository", "❌ syncEvidence - Excepción: ${exception.message}")
            exception.printStackTrace()
            Result.failure(exception)
        }
    }

    suspend fun getAllEvidencias(): Result<List<EvidenceSyncResponse>> {
        return try {
            android.util.Log.d("ApiRepository", "📡 getAllEvidencias - Iniciando llamada API")

            val response = withTimeout(15000L) {
                apiService.getAllEvidencias()
            }

            android.util.Log.d("ApiRepository", "📡 getAllEvidencias - Código HTTP: ${response.code()}")

            if (response.isSuccessful) {
                val body = response.body()
                android.util.Log.d("ApiRepository", "✅ getAllEvidencias - Éxito HTTP ${response.code()}")
                if (body != null) {
                    android.util.Log.d("ApiRepository", "✅ getAllEvidencias - Elementos: ${body.size}")
                    Result.success(body)
                } else {
                    android.util.Log.e("ApiRepository", "❌ getAllEvidencias - Cuerpo vacío")
                    Result.failure(IllegalStateException("El servidor no devolvió datos."))
                }
            } else {
                val errorBody = response.errorBody()?.string()
                android.util.Log.e("ApiRepository", "❌ getAllEvidencias - Error HTTP ${response.code()}: ${response.message()}")
                Result.failure(IllegalStateException("Error HTTP ${response.code()}: ${response.message()}"))
            }
        } catch (e: java.util.concurrent.TimeoutException) {
            android.util.Log.e("ApiRepository", "❌ getAllEvidencias - Timeout")
            Result.failure(Exception("Tiempo de espera agotado"))
        } catch (exception: Exception) {
            android.util.Log.e("ApiRepository", "❌ getAllEvidencias - Excepción: ${exception.message}")
            Result.failure(exception)
        }
    }

    suspend fun getEvidenciasByUser(userId: Int): Result<List<EvidenceSyncResponse>> {
        return try {
            android.util.Log.d("ApiRepository", "📡 getEvidenciasByUser - Iniciando llamada API")
            android.util.Log.d("ApiRepository", "📡 getEvidenciasByUser - userId: $userId")

            val response = withTimeout(15000L) {
                apiService.getEvidenciasByUser(userId)
            }

            android.util.Log.d("ApiRepository", "📡 getEvidenciasByUser - Código HTTP: ${response.code()}")

            if (response.isSuccessful) {
                val body = response.body()
                android.util.Log.d("ApiRepository", "✅ getEvidenciasByUser - Éxito HTTP ${response.code()}")
                if (body != null) {
                    android.util.Log.d("ApiRepository", "✅ getEvidenciasByUser - Elementos: ${body.size}")
                    Result.success(body)
                } else {
                    android.util.Log.e("ApiRepository", "❌ getEvidenciasByUser - Cuerpo vacío")
                    Result.failure(IllegalStateException("El servidor no devolvió datos."))
                }
            } else {
                val errorBody = response.errorBody()?.string()
                android.util.Log.e("ApiRepository", "❌ getEvidenciasByUser - Error HTTP ${response.code()}: ${response.message()}")
                Result.failure(IllegalStateException("Error HTTP ${response.code()}: ${response.message()}"))
            }
        } catch (e: java.util.concurrent.TimeoutException) {
            android.util.Log.e("ApiRepository", "❌ getEvidenciasByUser - Timeout")
            Result.failure(Exception("Tiempo de espera agotado"))
        } catch (exception: Exception) {
            android.util.Log.e("ApiRepository", "❌ getEvidenciasByUser - Excepción: ${exception.message}")
            Result.failure(exception)
        }
    }
}