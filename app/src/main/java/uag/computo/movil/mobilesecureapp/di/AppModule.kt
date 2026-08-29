package uag.computo.movil.mobilesecureapp.di

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import uag.computo.movil.mobilesecureapp.data.remote.ApiService
import uag.computo.movil.mobilesecureapp.data.repository.ApiRepository
import uag.computo.movil.mobilesecureapp.data.repository.AuditRepository
import uag.computo.movil.mobilesecureapp.data.repository.AuthRepository
import uag.computo.movil.mobilesecureapp.data.repository.EvidenceRepository

object AppModule {

    private const val BASE_URL = "https://jsonplaceholder.typicode.com/"

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    private val apiService: ApiService by lazy {
        retrofit.create(ApiService::class.java)
    }

    fun provideApiRepository(): ApiRepository {
        return ApiRepository(apiService)
    }

    fun provideAuthRepository(): AuthRepository {
        return AuthRepository()
    }

    fun provideAuditRepository(): AuditRepository {
        return AuditRepository()
    }

    fun provideEvidenceRepository(): EvidenceRepository {
        return EvidenceRepository()
    }
}