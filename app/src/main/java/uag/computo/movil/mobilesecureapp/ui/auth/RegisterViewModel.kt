package uag.computo.movil.mobilesecureapp.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import uag.computo.movil.mobilesecureapp.data.model.User
import uag.computo.movil.mobilesecureapp.data.model.UserRole
import uag.computo.movil.mobilesecureapp.data.model.RoleConstants
import uag.computo.movil.mobilesecureapp.data.repository.AuthRepository
import uag.computo.movil.mobilesecureapp.utils.ValidationUtils

data class RegisterUiState(
    val isLoading: Boolean = false,
    val user: User? = null,
    val errorMessage: String? = null
)

class RegisterViewModel : ViewModel() {

    private val repository = AuthRepository()
    private val firestore = FirebaseFirestore.getInstance()

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState

    fun register(email: String, password: String, confirmPassword: String) {
        // Validaciones
        if (!ValidationUtils.isValidEmail(email)) {
            _uiState.value = RegisterUiState(
                errorMessage = "Ingresa un correo electrónico válido."
            )
            return
        }

        if (!ValidationUtils.isValidPassword(password)) {
            _uiState.value = RegisterUiState(
                errorMessage = "La contraseña debe tener al menos 6 caracteres."
            )
            return
        }

        if (!ValidationUtils.passwordsMatch(password, confirmPassword)) {
            _uiState.value = RegisterUiState(
                errorMessage = "Las contraseñas no coinciden."
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = RegisterUiState(isLoading = true)

            val result = repository.register(email, password)

            result.onSuccess { user ->
                // 🔥 GUARDAR ROL EN FIRESTORE
                saveUserRoleToFirestore(user)

                _uiState.value = RegisterUiState(user = user)
            }.onFailure { exception ->
                _uiState.value = RegisterUiState(
                    errorMessage = getFirebaseErrorMessage(exception)
                )
            }
        }
    }

    /**
     * 🔥 Guarda el rol del usuario en Firestore
     *
     * Estructura:
     * user_roles/{uid}
     *   - uid: "usuario123"
     *   - email: "usuario@email.com"
     *   - role: "USER" (por defecto)
     *   - createdAt: Timestamp
     */
    private suspend fun saveUserRoleToFirestore(user: User) {
        try {
            val roleData = mapOf(
                RoleConstants.FIELD_UID to user.uid,
                RoleConstants.FIELD_EMAIL to user.email,
                RoleConstants.FIELD_ROLE to UserRole.USER.name,  // Por defecto USER
                RoleConstants.FIELD_CREATED_AT to com.google.firebase.Timestamp.now()
            )

            firestore.collection(RoleConstants.COLLECTION_ROLES)
                .document(user.uid)
                .set(roleData)
                .await()

            // Log de éxito (opcional)
            android.util.Log.d("RegisterVM", "✅ Rol USER guardado en Firestore para: ${user.email}")
        } catch (e: Exception) {
            // Si falla, registramos pero no mostramos error al usuario
            // porque la cuenta ya fue creada
            android.util.Log.e("RegisterVM", "❌ Error al guardar rol: ${e.message}")
        }
    }

    private fun getFirebaseErrorMessage(exception: Throwable): String {
        return when {
            exception.message?.contains("EMAIL_EXISTS", ignoreCase = true) == true ->
                "Este correo ya está registrado."
            exception.message?.contains("WEAK_PASSWORD", ignoreCase = true) == true ->
                "La contraseña es demasiado débil. Usa al menos 6 caracteres."
            exception.message?.contains("INVALID_EMAIL", ignoreCase = true) == true ->
                "El correo electrónico no es válido."
            exception.message?.contains("NETWORK", ignoreCase = true) == true ->
                "No hay conexión con el servidor."
            else ->
                "No fue posible crear la cuenta. Intenta nuevamente."
        }
    }
}