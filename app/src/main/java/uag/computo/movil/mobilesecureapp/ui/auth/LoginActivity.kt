package uag.computo.movil.mobilesecureapp.ui.auth

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import uag.computo.movil.mobilesecureapp.R
import uag.computo.movil.mobilesecureapp.databinding.ActivityLoginBinding
import uag.computo.movil.mobilesecureapp.ui.dashboard.DashboardActivity
import uag.computo.movil.mobilesecureapp.utils.SecurityUtils
import java.util.concurrent.Executor

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: LoginViewModel by viewModels()

    private lateinit var executor: Executor
    private var biometricPrompt: BiometricPrompt? = null
    private var promptInfo: BiometricPrompt.PromptInfo? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupBiometric()
        setupListeners()
        observeUiState()
        checkSavedCredentials()
    }

    // ============================================================
    // CONFIGURACIÓN BIOMÉTRICA
    // ============================================================

    private fun setupBiometric() {
        try {
            val biometricManager = BiometricManager.from(this)
            val canAuthenticate = biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )

            if (canAuthenticate != BiometricManager.BIOMETRIC_SUCCESS) {
                binding.btnBiometricLogin.visibility = View.GONE
                binding.tvBiometricHint.visibility = View.GONE
                return
            }

            executor = ContextCompat.getMainExecutor(this)

            biometricPrompt = BiometricPrompt(
                this,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        super.onAuthenticationError(errorCode, errString)
                        if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                            showError("Error biométrico: $errString")
                        }
                    }

                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        super.onAuthenticationSucceeded(result)
                        Toast.makeText(
                            this@LoginActivity,
                            "🔐 Autenticación biométrica exitosa",
                            Toast.LENGTH_SHORT
                        ).show()
                        performAutoLogin()
                    }

                    override fun onAuthenticationFailed() {
                        super.onAuthenticationFailed()
                        showError("🔴 Autenticación biométrica fallida. Intenta de nuevo.")
                    }
                }
            )

            promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle("🔐 Autenticación biométrica")
                .setSubtitle("Verifica tu identidad para acceder a MobileSecureApp")
                .setDescription("Usa tu huella digital, reconocimiento facial o PIN")
                .setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
                .build()

        } catch (e: Exception) {
            android.util.Log.e("LoginActivity", "Error al configurar biometría: ${e.message}")
            binding.btnBiometricLogin.visibility = View.GONE
            binding.tvBiometricHint.visibility = View.GONE
        }
    }

    // ============================================================
    // CREDENCIALES GUARDADAS
    // ============================================================

    private fun checkSavedCredentials() {
        try {
            val savedEmail = SecurityUtils.getString("saved_email")
            val savedPassword = SecurityUtils.getString("saved_password")

            if (!savedEmail.isNullOrBlank() && !savedPassword.isNullOrBlank()) {
                binding.tvBiometricHint.visibility = View.VISIBLE
                binding.btnBiometricLogin.visibility = View.VISIBLE
                binding.tvBiometricHint.text = "👤 ${savedEmail.take(20)}"
            } else {
                binding.tvBiometricHint.visibility = View.GONE
                binding.btnBiometricLogin.visibility = View.GONE
            }
        } catch (e: Exception) {
            binding.tvBiometricHint.visibility = View.GONE
            binding.btnBiometricLogin.visibility = View.GONE
        }
    }

    private fun performAutoLogin() {
        try {
            val savedEmail = SecurityUtils.getString("saved_email")
            val savedPassword = SecurityUtils.getString("saved_password")

            if (!savedEmail.isNullOrBlank() && !savedPassword.isNullOrBlank()) {
                binding.etEmail.setText(savedEmail)
                binding.etPassword.setText(savedPassword)
                performLogin()
            } else {
                showError("No hay credenciales guardadas.")
            }
        } catch (e: Exception) {
            showError("Error al recuperar credenciales")
        }
    }

    // ============================================================
    // LISTENERS
    // ============================================================

    private fun setupListeners() {
        binding.btnLogin.setOnClickListener {
            performLogin()
        }

        binding.btnBiometricLogin.setOnClickListener {
            try {
                if (biometricPrompt != null && promptInfo != null) {
                    biometricPrompt?.authenticate(promptInfo!!)
                } else {
                    showError("La autenticación biométrica no está disponible.")
                }
            } catch (e: Exception) {
                showError("Error al iniciar biometría")
            }
        }

        binding.tvRegister.setOnClickListener {
            navigateToRegister()
        }

        binding.etEmail.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                binding.tvError.visibility = View.GONE
            }
        }

        binding.etPassword.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                binding.tvError.visibility = View.GONE
            }
        }
    }

    // ============================================================
    // LOGIN
    // ============================================================

 private fun performLogin() {
    val email = binding.etEmail.text?.toString()?.trim().orEmpty()
    val password = binding.etPassword.text?.toString().orEmpty()

    viewModel.login(email, password)
}

    // ============================================================
    // UI STATE
    // ============================================================

    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.progressBar.visibility = if (state.isLoading) View.VISIBLE else View.GONE
                    binding.btnLogin.isEnabled = !state.isLoading
                    binding.btnBiometricLogin.isEnabled = !state.isLoading
                    binding.tvRegister.isEnabled = !state.isLoading

                    if (state.errorMessage != null) {
                        binding.tvError.text = state.errorMessage
                        binding.tvError.visibility = View.VISIBLE
                    } else {
                        binding.tvError.visibility = View.GONE
                    }
                    if (state.user != null) {
                        try {
                            val email = binding.etEmail.text?.toString()?.trim().orEmpty()
                            val password = binding.etPassword.text?.toString().orEmpty()

                            SecurityUtils.putString("saved_email", email)
                            SecurityUtils.putString("saved_password", password)
                        } catch (e: Exception) {
                            android.util.Log.e(
                                "LoginActivity",
                                "Error al guardar credenciales seguras: ${e.message}"
                            )
                        }

                        Toast.makeText(
                            this@LoginActivity,
                            "Rol: ${state.user.role.name}",
                            Toast.LENGTH_SHORT
                        ).show()

                        navigateToDashboard()
                    }
                }
            }
        }
    }

    // ============================================================
    // NAVEGACIÓN
    // ============================================================

    private fun showError(message: String) {
        binding.tvError.text = message
        binding.tvError.visibility = View.VISIBLE
        Handler(Looper.getMainLooper()).postDelayed({
            binding.tvError.visibility = View.GONE
        }, 4000)
    }

    private fun navigateToRegister() {
        val intent = Intent(this, RegisterActivity::class.java)
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    private fun navigateToDashboard() {
        val intent = Intent(this, DashboardActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }
}