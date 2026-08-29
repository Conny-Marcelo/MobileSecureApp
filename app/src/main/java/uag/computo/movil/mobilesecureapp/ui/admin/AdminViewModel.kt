package uag.computo.movil.mobilesecureapp.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import uag.computo.movil.mobilesecureapp.data.model.AuditEvent
import uag.computo.movil.mobilesecureapp.data.model.UserManagement
import uag.computo.movil.mobilesecureapp.data.model.UserRole
import uag.computo.movil.mobilesecureapp.data.model.RoleConstants
import uag.computo.movil.mobilesecureapp.data.repository.AuditRepository
import uag.computo.movil.mobilesecureapp.di.AppModule
import uag.computo.movil.mobilesecureapp.utils.RoleUtils

data class AdminUiState(
    val isLoading: Boolean = false,
    val totalEvidences: Int = 0,
    val totalUsers: Int = 0,
    val syncedEvidences: Int = 0,
    val users: List<UserManagement> = emptyList(),
    val auditEvents: List<AuditEvent> = emptyList(), // NUEVO: lista de eventos
    val apiMessage: String? = null,
    val errorMessage: String? = null
)

class AdminViewModel : ViewModel() {

    private val auditRepository = AuditRepository()
    private val firestore = FirebaseFirestore.getInstance()
    private val apiRepository = AppModule.provideApiRepository()

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState

    // ============================================================
    // CARGAR ESTADÍSTICAS
    // ============================================================
    fun loadStatistics() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null
            )

            try {
                val evidencesSnapshot = firestore.collection("evidences").get().await()
                val evidencesCount = evidencesSnapshot.size()

                val syncedCount = evidencesSnapshot.documents.count { doc ->
                    doc.getBoolean("synced") == true
                }

                val usersSnapshot = firestore.collection(RoleConstants.COLLECTION_ROLES).get().await()
                val usersCount = usersSnapshot.size()

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    totalEvidences = evidencesCount,
                    totalUsers = usersCount,
                    syncedEvidences = syncedCount
                )

            } catch (e: Exception) {
                android.util.Log.e("AdminVM", "Error al cargar estadísticas: ${e.message}")
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Error al cargar estadísticas: ${e.message}"
                )
            }
        }
    }

    // ============================================================
    // CARGAR USUARIOS
    // ============================================================
    fun loadUsersFromFirestore() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null
            )

            try {
                val snapshot = firestore.collection(RoleConstants.COLLECTION_ROLES)
                    .get()
                    .await()

                val users = snapshot.documents.mapNotNull { doc ->
                    val uid = doc.getString(RoleConstants.FIELD_UID) ?: return@mapNotNull null
                    val email = doc.getString(RoleConstants.FIELD_EMAIL) ?: ""
                    val role = doc.getString(RoleConstants.FIELD_ROLE) ?: "USER"

                    UserManagement(
                        uid = uid,
                        email = email,
                        role = role,
                        isActive = true
                    )
                }

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    users = users
                )

            } catch (e: Exception) {
                android.util.Log.e("AdminVM", "Error al cargar usuarios: ${e.message}")
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Error al cargar usuarios: ${e.message}"
                )
            }
        }
    }

    // ============================================================
    // CARGAR EVENTOS DE AUDITORÍA - MODIFICADO
    // ============================================================
    fun loadAuditEvents() {
        viewModelScope.launch {
            val result = auditRepository.getAuditEvents(limit = 50)

            result.onSuccess { events ->
                _uiState.value = _uiState.value.copy(
                    auditEvents = events
                )
            }.onFailure { exception ->
                android.util.Log.e("AdminVM", "Error al cargar auditoría: ${exception.message}")
                _uiState.value = _uiState.value.copy(
                    errorMessage = "Error al cargar auditoría: ${exception.message}"
                )
            }
        }
    }

    // ============================================================
    // ACTUALIZAR ROL
    // ============================================================
    fun updateUserRole(uid: String, email: String, newRole: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null,
                apiMessage = null
            )

            try {
                firestore.collection(RoleConstants.COLLECTION_ROLES)
                    .document(uid)
                    .update(RoleConstants.FIELD_ROLE, newRole)
                    .await()

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    apiMessage = "✅ Rol actualizado correctamente: $email → $newRole"
                )

                auditRepository.logEvent(
                    "ROLE_ASSIGNED",
                    "Administrador cambió rol de $email a $newRole"
                )

                loadUsersFromFirestore()
                loadStatistics()
                RoleUtils.clearCache()

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Error al actualizar rol: ${e.message}"
                )
            }
        }
    }

    // ============================================================
    // ELIMINAR USUARIO
    // ============================================================
    fun deleteUser(uid: String, email: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null,
                apiMessage = null
            )

            try {
                firestore.collection(RoleConstants.COLLECTION_ROLES)
                    .document(uid)
                    .delete()
                    .await()

                val evidencesSnapshot = firestore.collection("evidences")
                    .whereEqualTo("userId", uid)
                    .get()
                    .await()

                evidencesSnapshot.documents.forEach { doc ->
                    firestore.collection("evidences")
                        .document(doc.id)
                        .delete()
                        .await()
                }

                val auditSnapshot = firestore.collection("audit_events")
                    .whereEqualTo("userId", uid)
                    .get()
                    .await()

                auditSnapshot.documents.forEach { doc ->
                    firestore.collection("audit_events")
                        .document(doc.id)
                        .delete()
                        .await()
                }

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    apiMessage = "✅ Usuario eliminado: $email"
                )

                auditRepository.logEvent(
                    "USER_DELETED",
                    "Administrador eliminó usuario: $email"
                )

                loadUsersFromFirestore()
                loadStatistics()
                loadAuditEvents()

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Error al eliminar usuario: ${e.message}"
                )
            }
        }
    }

    // ============================================================
    // LIMPIAR ESTADOS
    // ============================================================
    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun clearApiMessage() {
        _uiState.value = _uiState.value.copy(apiMessage = null)
    }
}