package uag.computo.movil.mobilesecureapp.ui.auth

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AnimationUtils
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import uag.computo.movil.mobilesecureapp.R
import uag.computo.movil.mobilesecureapp.databinding.ActivitySplashBinding
import uag.computo.movil.mobilesecureapp.ui.dashboard.DashboardActivity

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private lateinit var firebaseAuth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseAuth = FirebaseAuth.getInstance()

        // ✅ Animación de entrada
        startEnterAnimation()

        // ✅ Verificar autenticación después del delay
        Handler(Looper.getMainLooper()).postDelayed({
            checkAuthentication()
        }, SPLASH_DELAY)
    }

    // ============================================================
    // ANIMACIONES
    // ============================================================

    private fun startEnterAnimation() {
        // ✅ Animación de escala para el logo
        val scaleAnimation = AnimationUtils.loadAnimation(this, R.anim.splash_scale)
        binding.ivLogo.startAnimation(scaleAnimation)

        // ✅ Animación de desvanecimiento para los textos
        val fadeAnimation = AnimationUtils.loadAnimation(this, R.anim.splash_fade)
        binding.appName.startAnimation(fadeAnimation)
        binding.subtitleContainer.startAnimation(fadeAnimation)
        binding.progressBar.startAnimation(fadeAnimation)
        binding.tvVersion.startAnimation(fadeAnimation)
        binding.securityLabel.startAnimation(fadeAnimation)
    }

    // ============================================================
    // VERIFICACIÓN
    // ============================================================

    private fun checkAuthentication() {
        val currentUser = firebaseAuth.currentUser

        if (currentUser != null) {
            navigateToDashboard()
        } else {
            navigateToLogin()
        }
    }

    // ============================================================
    // NAVEGACIÓN
    // ============================================================

    private fun navigateToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }

    private fun navigateToDashboard() {
        val intent = Intent(this, DashboardActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }

    companion object {
        private const val SPLASH_DELAY = 2000L
    }
}