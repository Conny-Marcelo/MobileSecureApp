package uag.computo.movil.mobilesecureapp.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import uag.computo.movil.mobilesecureapp.data.model.User
import uag.computo.movil.mobilesecureapp.data.repository.AuthRepository
import uag.computo.movil.mobilesecureapp.utils.ValidationUtils

data class LoginUiState(
    val isLoading: Boolean = false,
    val user: User? = null,
    val errorMessage: String? = null
)

class LoginViewModel : ViewModel() {

    private val repository = AuthRepository()
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState

    fun login(email: String, password: String) {
        // Validaciones
        if (!ValidationUtils.isValidEmail(email)) {
            _uiState.value = LoginUiState(
                errorMessage = "Ingresa un correo electrónico válido."
            )
            return
        }

        if (!ValidationUtils.isValidPassword(password)) {
            _uiState.value = LoginUiState(
                errorMessage = "La contraseña debe tener al menos 6 caracteres."
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = LoginUiState(isLoading = true)

            val result = repository.login(email, password)

            result.onSuccess { user ->
                _uiState.value = LoginUiState(user = user)
            }.onFailure { exception ->
                _uiState.value = LoginUiState(
                    errorMessage = getFirebaseErrorMessage(exception)
                )
            }
        }
    }

    private fun getFirebaseErrorMessage(exception: Throwable): String {
        return when {
            exception.message?.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true) == true ->
                "Correo o contraseña incorrectos."
            exception.message?.contains("INVALID_EMAIL", ignoreCase = true) == true ->
                "El correo electrónico no es válido."
            exception.message?.contains("TOO_MANY_ATTEMPTS", ignoreCase = true) == true ->
                "Demasiados intentos. Intenta nuevamente más tarde."
            exception.message?.contains("NETWORK", ignoreCase = true) == true ->
                "No hay conexión con el servidor."
            else ->
                "No fue posible iniciar sesión. Verifica tus credenciales."
        }
    }
}