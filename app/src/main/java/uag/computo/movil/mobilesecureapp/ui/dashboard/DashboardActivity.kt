package uag.computo.movil.mobilesecureapp.ui.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import uag.computo.movil.mobilesecureapp.R
import uag.computo.movil.mobilesecureapp.databinding.ActivityDashboardBinding
import uag.computo.movil.mobilesecureapp.ui.admin.AdminActivity
import uag.computo.movil.mobilesecureapp.ui.auth.LoginActivity
import uag.computo.movil.mobilesecureapp.ui.evidence.EvidenceListActivity
import uag.computo.movil.mobilesecureapp.data.model.UserRole
import uag.computo.movil.mobilesecureapp.utils.RoleUtils
import uag.computo.movil.mobilesecureapp.data.repository.AuditRepository
import uag.computo.movil.mobilesecureapp.data.model.Severity
import com.google.firebase.firestore.FirebaseFirestore

class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding
    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private var currentUserRole: UserRole = UserRole.USER

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseAuth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        setupToolbar()
        loadUserInfo()
        loadUserRole()
        setupListeners()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = null
    }

    private fun loadUserInfo() {
        val currentUser = firebaseAuth.currentUser

        if (currentUser == null) {
            navigateToLogin()
            return
        }

        binding.tvUserEmail.text = currentUser.email ?: "Usuario"
    }

    private fun loadUserRole() {
        lifecycleScope.launch {
            val role = RoleUtils.getCurrentUserRole()
            currentUserRole = role

            val roleText = when (role) {
                UserRole.ADMIN -> "🔑 Administrador"
                UserRole.USER -> "👤 Usuario"
            }

            val email = firebaseAuth.currentUser?.email ?: "Usuario"
            binding.tvUserEmail.text = "$email • $roleText"

            if (role == UserRole.ADMIN) {
                binding.cardAdmin.visibility = View.VISIBLE
            } else {
                binding.cardAdmin.visibility = View.GONE
            }
        }
    }

    private fun setupListeners() {
        binding.btnLogout.setOnClickListener {
            performLogout()
        }

        binding.cardEvidence.setOnClickListener {
            logEvent("EVIDENCE_VIEWED", "Usuario accedió a lista de evidencias")
            val intent = Intent(this, EvidenceListActivity::class.java)
            startActivity(intent)
        }

        // 🔥 ELIMINADO: cardApi ya no existe o se comenta su listener
        // binding.cardApi.setOnClickListener { ... }

        binding.cardAdmin.setOnClickListener {
            if (currentUserRole == UserRole.ADMIN) {
                logEvent("ADMIN_ACCESS", "Administrador accedió al panel de control")
                val intent = Intent(this, AdminActivity::class.java)
                startActivity(intent)
            } else {
                Toast.makeText(
                    this,
                    "Acceso denegado. Se requiere rol de administrador.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun logEvent(eventType: String, description: String) {
        lifecycleScope.launch {
            try {
                val auditRepo = AuditRepository()
                auditRepo.logEvent(
                    eventType = eventType,
                    description = description,
                    severity = Severity.INFO
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun performLogout() {
        logEvent("LOGOUT", "Usuario cerró sesión")
        RoleUtils.clearCache()
        firebaseAuth.signOut()
        Toast.makeText(this, getString(R.string.logout_success), Toast.LENGTH_SHORT).show()
        navigateToLogin()
    }

    private fun navigateToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    override fun onStart() {
        super.onStart()
        if (::firebaseAuth.isInitialized && firebaseAuth.currentUser == null) {
            navigateToLogin()
        }
    }
}