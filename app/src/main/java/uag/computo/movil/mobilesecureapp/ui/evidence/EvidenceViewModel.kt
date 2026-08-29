package uag.computo.movil.mobilesecureapp.ui.evidence

import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.GeoPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import uag.computo.movil.mobilesecureapp.data.model.Evidence
import uag.computo.movil.mobilesecureapp.data.model.EvidenceSyncRequest
import uag.computo.movil.mobilesecureapp.data.model.ExifMetadata
import uag.computo.movil.mobilesecureapp.data.model.SensorData
import uag.computo.movil.mobilesecureapp.data.repository.ApiRepository
import uag.computo.movil.mobilesecureapp.data.repository.AuditRepository
import uag.computo.movil.mobilesecureapp.data.repository.EvidenceRepository
import uag.computo.movil.mobilesecureapp.di.AppModule
import uag.computo.movil.mobilesecureapp.utils.EvidenceSecurityHelper
import uag.computo.movil.mobilesecureapp.utils.RoleUtils
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

data class EvidenceUiState(
    val isLoading: Boolean = false,
    val evidences: List<Evidence> = emptyList(),
    val errorMessage: String? = null,
    val isImageSaved: Boolean = false,
    val isDeleted: Boolean = false,
    val imagePath: String? = null,
    val apiSyncStatus: String? = null,
    val syncInProgress: Boolean = false,
    val verificationStatus: String? = null
)

class EvidenceViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = EvidenceRepository()
    private val apiRepository = AppModule.provideApiRepository()
    private val auditRepository = AuditRepository()
    private val context = application.applicationContext

    private val _uiState = MutableStateFlow(EvidenceUiState())
    val uiState: StateFlow<EvidenceUiState> = _uiState.asStateFlow()

    private val syncingInProgress = mutableSetOf<String>()
    private var isLoading = false

    fun loadEvidences() {
        if (isLoading) {
            android.util.Log.d("EvidenceVM", "⏳ Ya está cargando, ignorando...")
            return
        }

        isLoading = true

        try {
            viewModelScope.launch {
                try {
                    _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

                    val isAdmin = RoleUtils.isCurrentUserAdmin()
                    val result = if (isAdmin) {
                        repository.getAllEvidences()
                    } else {
                        repository.getEvidences()
                    }

                    result.onSuccess { evidences ->
                        android.util.Log.d("EvidenceVM", "📋 Evidencias cargadas: ${evidences.size}")
                        _uiState.value = _uiState.value.copy(isLoading = false, evidences = evidences)
                    }.onFailure { exception ->
                        if (exception.message?.contains("cancelled") == true) {
                            android.util.Log.d("EvidenceVM", "⏹️ Carga cancelada (normal)")
                        } else {
                            android.util.Log.e("EvidenceVM", "❌ Error al cargar: ${exception.message}")
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                errorMessage = exception.message ?: "No fue posible cargar las evidencias."
                            )
                        }
                    }
                } catch (e: Exception) {
                    if (e.message?.contains("cancelled") == true) {
                        android.util.Log.d("EvidenceVM", "⏹️ Carga cancelada (normal)")
                    } else {
                        android.util.Log.e("EvidenceVM", "❌ Error en loadEvidences: ${e.message}")
                    }
                    _uiState.value = _uiState.value.copy(isLoading = false)
                } finally {
                    isLoading = false
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("EvidenceVM", "❌ Error al iniciar carga: ${e.message}")
            isLoading = false
            _uiState.value = _uiState.value.copy(isLoading = false)
        }
    }

    fun saveEvidence(
        imagePath: String,
        location: Location?,
        exifData: ExifMetadata,
        description: String = "",
        sensorData: SensorData = SensorData()
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null,
                apiSyncStatus = null,
                syncInProgress = false
            )

            val imageFile = File(imagePath)
            if (!imageFile.exists()) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "La imagen ya no existe en el dispositivo."
                )
                return@launch
            }

            val currentUser = FirebaseAuth.getInstance().currentUser
            if (currentUser == null) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Usuario no autenticado."
                )
                return@launch
            }

            val geoPoint = location?.let { GeoPoint(it.latitude, it.longitude) }

            var evidence = Evidence(
                id = UUID.randomUUID().toString(),
                userId = currentUser.uid,
                userEmail = currentUser.email ?: "",
                imageLocalPath = imageFile.name,
                location = geoPoint,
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

            val securityResult = EvidenceSecurityHelper.secureEvidence(
                context = context,
                evidence = evidence,
                imageFile = imageFile
            )

            securityResult.onSuccess { securedEvidence ->
                evidence = securedEvidence

                android.util.Log.d("EvidenceVM", "🔐 Evidencia asegurada:")
                android.util.Log.d("EvidenceVM", "   ID: ${evidence.id}")
                android.util.Log.d("EvidenceVM", "   isEncrypted: ${evidence.isEncrypted}")
                android.util.Log.d("EvidenceVM", "   imageHash: ${evidence.imageHash.take(20)}...")
                android.util.Log.d("EvidenceVM", "   evidenceHash: ${evidence.evidenceHash.take(20)}...")
                android.util.Log.d("EvidenceVM", "   signature: ${evidence.signature.take(20)}...")
                android.util.Log.d("EvidenceVM", "   verified: ${evidence.verified}")

                // Última barrera de seguridad antes de guardar la evidencia.
                if (evidence.imageHash.isBlank() ||
                    evidence.evidenceHash.isBlank() ||
                    evidence.signature.isBlank() ||
                    !evidence.verified
                ) {
                    android.util.Log.e(
                        "EvidenceVM",
                        "❌ Evidencia rechazada: información criptográfica incompleta"
                    )

                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "La evidencia no superó la validación de seguridad."
                    )

                    return@onSuccess
                }

                // Verificación criptográfica final antes del almacenamiento.
                val integrityValid =
                    EvidenceSecurityHelper.verifyEvidenceIntegrity(evidence)

                if (!integrityValid) {
                    android.util.Log.e(
                        "EvidenceVM",
                        "❌ Evidencia rechazada: integridad criptográfica inválida"
                    )

                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "La integridad criptográfica de la evidencia no es válida."
                    )

                    return@onSuccess
                }

                android.util.Log.d(
                    "EvidenceVM",
                    "✅ Validación completa de integridad superada"
                )


                val result = repository.saveEvidenceWithSecurity(evidence)

                result.onSuccess { savedEvidence ->
                    android.util.Log.d(
                        "EvidenceVM",
                        "✅ Evidencia guardada localmente"
                    )

                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isImageSaved = true,
                        imagePath = imagePath,
                        syncInProgress = true,
                        apiSyncStatus = "✅ Evidencia guardada localmente"
                    )

                    auditRepository.logEvent(
                        "EVIDENCE_SAVED",
                        "Evidencia guardada localmente: ${savedEvidence.id}"
                    )

                    startSyncInGlobalScope(savedEvidence)

                }.onFailure { exception ->
                    android.util.Log.e(
                        "EvidenceVM",
                        "❌ Error al guardar localmente: ${exception.message}"
                    )

                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "Error al guardar localmente: ${exception.message}"
                    )
                }

            }.onFailure { exception ->
                android.util.Log.e(
                    "EvidenceVM",
                    "❌ Error de seguridad: ${exception.message}"
                )

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Error de seguridad: ${exception.message}"
                )
            }

        }
    }

    private fun startSyncInGlobalScope(evidence: Evidence) {
        val evidenceId = evidence.id

        if (evidence.synced) {
            android.util.Log.d("EvidenceVM", "⏭️ $evidenceId ya está sincronizada, omitiendo...")
            return
        }

        if (syncingInProgress.contains(evidenceId)) {
            android.util.Log.d("EvidenceVM", "⏳ $evidenceId ya está en proceso de sincronización...")
            return
        }

        syncingInProgress.add(evidenceId)

        android.util.Log.d("EvidenceVM", "☁️ INICIANDO SINCRONIZACIÓN PARA: $evidenceId")

        GlobalScope.launch(Dispatchers.IO) {
            var attempts = 0
            val maxAttempts = 3
            var success = false

            while (attempts < maxAttempts && !success) {
                attempts++
                try {
                    android.util.Log.d("EvidenceVM", "📤 Intento $attempts/$maxAttempts para $evidenceId")

                    val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                    val dateStr = dateFormat.format(evidence.timestamp.toDate())

                    val request = EvidenceSyncRequest(
                        userId = 1,
                        title = "Evidencia ${evidence.id.take(8)} - $dateStr",
                        body = buildString {
                            appendLine("📸 EVIDENCIA DIGITAL")
                            appendLine("")
                            appendLine("ID: ${evidence.id}")
                            appendLine("Usuario: ${evidence.userEmail}")
                            appendLine("Fecha: $dateStr")
                            appendLine("Descripción: ${evidence.description}")
                            appendLine("")
                            appendLine("📍 Ubicación:")
                            appendLine("  Latitud: ${evidence.location?.latitude ?: "N/A"}")
                            appendLine("  Longitud: ${evidence.location?.longitude ?: "N/A"}")
                            appendLine("")
                            appendLine("📱 Dispositivo:")
                            appendLine("  Fabricante: ${evidence.deviceInfo.manufacturer}")
                            appendLine("  Modelo: ${evidence.deviceInfo.model}")
                            appendLine("  Android: ${evidence.deviceInfo.androidVersion}")
                            appendLine("")
                            appendLine("📷 EXIF:")
                            appendLine("  Cámara: ${evidence.exifData.make ?: "N/A"} ${evidence.exifData.model ?: ""}")
                            appendLine("  Resolución: ${evidence.exifData.width}x${evidence.exifData.height}")
                            appendLine("  ISO: ${evidence.exifData.isoSpeed ?: "N/A"}")
                            appendLine("")
                            appendLine("📱 Acelerómetro:")
                            appendLine("  Magnitud: ${String.format("%.2f", evidence.sensorData.magnitude)}")
                            appendLine("  Estado: ${evidence.sensorData.status}")
                            appendLine("")
                            appendLine("🔐 Seguridad:")
                            appendLine("  Cifrada: ${if (evidence.isEncrypted) "Sí" else "No"}")
                            appendLine("  Firmada: ${if (evidence.signature.isNotEmpty()) "Sí" else "No"}")
                            appendLine("  Hash: ${evidence.evidenceHash.take(16)}...")
                        }
                    )

                    val response = apiRepository.syncEvidence(request)

                    withContext(Dispatchers.Main) {
                        response.onSuccess { apiResponse ->
                            android.util.Log.d(
                                "EvidenceVM",
                                "✅ API respondió con ID: ${apiResponse.id} para $evidenceId"
                            )

                            val markResult = repository.markEvidenceAsSynced(evidenceId)

                            markResult.onSuccess {
                                android.util.Log.d("EvidenceVM", "✅ $evidenceId MARCADA COMO SINCRONIZADA")
                                success = true

                                loadEvidences()

                                _uiState.value = _uiState.value.copy(
                                    syncInProgress = false,
                                    apiSyncStatus = "✅ $evidenceId sincronizada (ID API: ${apiResponse.id})"
                                )

                                syncingInProgress.remove(evidenceId)

                            }.onFailure { e ->
                                android.util.Log.e("EvidenceVM", "❌ Error al marcar $evidenceId: ${e.message}")
                            }
                        }.onFailure { exception ->
                            android.util.Log.e("EvidenceVM", "❌ Error en API para $evidenceId: ${exception.message}")
                        }
                    }

                } catch (e: Exception) {
                    android.util.Log.e(
                        "EvidenceVM",
                        "❌ Error en sincronización para $evidenceId (intento $attempts): ${e.message}"
                    )
                }

                if (!success && attempts < maxAttempts) {
                    android.util.Log.d("EvidenceVM", "⏳ Reintentando en 3 segundos...")
                    delay(3000)
                }
            }

            if (!success) {
                android.util.Log.e(
                    "EvidenceVM",
                    "❌ $evidenceId NO se pudo sincronizar después de $maxAttempts intentos"
                )
                withContext(Dispatchers.Main) {
                    _uiState.value = _uiState.value.copy(
                        syncInProgress = false,
                        apiSyncStatus = "⚠️ $evidenceId no se pudo sincronizar (${maxAttempts} intentos)"
                    )
                    syncingInProgress.remove(evidenceId)
                }
            }
        }
    }

    fun deleteEvidence(evidenceId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null,
                isDeleted = false
            )

            val result = repository.deleteEvidence(evidenceId)

            result.onSuccess {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isDeleted = true,
                    apiSyncStatus = "🗑️ Evidencia eliminada correctamente"
                )
                auditRepository.logEvent(
                    "EVIDENCE_DELETED",
                    "Evidencia eliminada: $evidenceId"
                )
                loadEvidences()

            }.onFailure { exception ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "❌ Error al eliminar: ${exception.message}",
                    isDeleted = false
                )
            }
        }
    }

    fun clearSaveState() {
        _uiState.value = _uiState.value.copy(
            isImageSaved = false,
            imagePath = null,
            apiSyncStatus = null,
            errorMessage = null,
            syncInProgress = false,
            verificationStatus = null
        )
    }

    fun clearDeleteState() {
        _uiState.value = _uiState.value.copy(isDeleted = false)
    }
}